package ru.bars33.diary.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.bars33.diary.data.ApiException
import ru.bars33.diary.data.AppPrefs
import ru.bars33.diary.data.BarsApi
import ru.bars33.diary.data.AvatarStore
import ru.bars33.diary.data.DemoData
import ru.bars33.diary.data.DiaryDay
import ru.bars33.diary.data.FontStore
import ru.bars33.diary.data.GradeNotifier
import ru.bars33.diary.data.MarkEvent
import ru.bars33.diary.data.PeriodMark
import ru.bars33.diary.data.UpdateChecker
import ru.bars33.diary.data.UpdateInfo
import ru.bars33.diary.data.WeekData
import ru.bars33.diary.data.collectMarkEvents
import ru.bars33.diary.data.coerceVisibleDay
import ru.bars33.diary.data.colorToHex
import ru.bars33.diary.data.endOfWeek
import ru.bars33.diary.data.isNewerVersion
import ru.bars33.diary.data.parseHexColor
import ru.bars33.diary.data.periodStart
import ru.bars33.diary.data.startOfWeek
import ru.bars33.diary.ui.components.SnowShape
import ru.bars33.diary.util.AppIconManager
import ru.bars33.diary.util.AppIconOption
import java.io.File
import java.time.LocalDate

enum class Phase { CHECKING, LOGIN, ESIA, MAIN }

enum class ThemeMode(val storageKey: String, val label: String) {
    SYSTEM("system", "Система"), LIGHT("light", "Светлая"), DARK("dark", "Тёмная");

    companion object {
        fun from(value: String): ThemeMode = entries.firstOrNull { it.storageKey == value } ?: SYSTEM
    }
}

enum class MainTab(val label: String) {
    DIARY("Главное меню"),
    PROGRESS("Успеваемость"),
    HOMEWORK("Задания"),
    PROFILE("Профиль")
}

/** Вкладки нижней панели из сохранённой строки; минимум две, по умолчанию все. */
fun parseDockTabs(raw: String): List<MainTab> {
    val parsed = raw.split(',').mapNotNull { key -> MainTab.entries.firstOrNull { it.name == key } }.distinct()
    val result = if (parsed.size >= 1) parsed else MainTab.entries
    return if (result.size == 1) MainTab.entries else result
}

/** Режим вкладки «Успеваемость»: средние баллы по предметам или итоговые оценки за периоды. */
enum class ProgressMode(val label: String) {
    AVERAGES("Успеваемость"),
    TOTALS("Итоговые оценки")
}

data class UiState(
    val phase: Phase = Phase.CHECKING,
    val isDemo: Boolean = false,
    val user: ru.bars33.diary.data.UserInfo? = null,
    val selectedChild: Int = 0,
    val tab: MainTab = MainTab.DIARY,
    val weekStart: LocalDate = LocalDate.now().startOfWeek(),
    val selectedDay: LocalDate = LocalDate.now(),
    val data: WeekData = WeekData(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val loginBusy: Boolean = false,
    val loginError: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val homeworkDone: Set<String> = emptySet(),
    val homeworkEdits: Map<String, String> = emptyMap(),
    val progressMode: ProgressMode = ProgressMode.AVERAGES,
    val appearance: AppearanceSettings = AppearanceSettings(),
    /** Предвыбранные предмет и день для диалога редактирования Д/З. */
    val editHomeworkSubject: String? = null,
    val editHomeworkDate: String? = null,
    // ---- Автообновление через GitHub Releases ----
    // ---- Цвета предметов, аватарка, секции профиля, период для оценок ----
    val subjectColors: Map<String, Int> = emptyMap(),
    val avatarPath: String? = null,
    val appearanceExpanded: Boolean = false,
    val extraExpanded: Boolean = false,
    val gradeNotifications: Boolean = false,
    val periodDays: List<DiaryDay> = emptyList(),
    /** Все оценки текущего периода (триместра/четверти) из `/rest/lessons_scores`. */
    val periodMarks: List<PeriodMark> = emptyList(),
    val periodLoading: Boolean = false,
    val periodError: String? = null,
    /** Урок для подсветки после перехода из «Успеваемости». */
    val highlightLessonDate: LocalDate? = null,
    val highlightLessonId: String? = null,
    val autoUpdateCheck: Boolean = true,
    val showUpdateDialog: Boolean = false,
    val updateChecking: Boolean = false,
    val updateInfo: UpdateInfo? = null,
    val updateDownloading: Boolean = false,
    val updateProgress: Int = 0,
    val updateReady: Boolean = false,
    val updateApkPath: String? = null,
    val updateError: String? = null,
    val updateMessage: String? = null,
    /** Приветственный онбординг с подсказками по жестам. */
    val showOnboarding: Boolean = false
)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPrefs(application)
    private val api = BarsApi(prefs)
    private val updateChecker = UpdateChecker()
    private val today = LocalDate.now()

    private val _uiState = MutableStateFlow(
        UiState(
            weekStart = today.startOfWeek(),
            selectedDay = today.coerceVisibleDay(!prefs.hideWeekends),
            themeMode = ThemeMode.from(prefs.themeMode),
            dynamicColor = prefs.dynamicColor,
            homeworkDone = prefs.homeworkDone,
            homeworkEdits = prefs.homeworkEdits,
            subjectColors = prefs.subjectColors.mapNotNull { (subject, hex) ->
                parseHexColor(hex)?.let { subject to it }
            }.toMap(),
            avatarPath = prefs.avatarPath.takeIf { it.isNotBlank() },
            appearanceExpanded = prefs.appearanceExpanded,
            extraExpanded = prefs.extraExpanded,
            gradeNotifications = prefs.gradeNotifications,
            autoUpdateCheck = prefs.autoUpdateCheck,
            showOnboarding = !prefs.onboardingShown,
            appearance = loadAppearance()
        )
    )

    private fun loadAppearance(): AppearanceSettings = AppearanceSettings(
        hideWeekends = prefs.hideWeekends,
        fontScale = prefs.fontScale,
        compactCards = prefs.compactCards,
        cornerRadiusDp = prefs.cornerRadiusDp,
        showLessonTopics = prefs.showLessonTopics,
        animationSpeed = AnimationSpeed.from(prefs.animationSpeed),
        hideImportantTalk = prefs.hideImportantTalk,
        floatingNavBar = prefs.floatingNavBar,
        showWeekAverage = prefs.showWeekAverage,
        accentId = prefs.accentId,
        customAccentArgb = prefs.customAccentArgb,
        amoledBlack = prefs.amoledBlack,
        themeReveal = prefs.themeReveal,
        wallpaperPath = prefs.wallpaperPath.takeIf { it.isNotBlank() },
        wallpaperDarken = prefs.wallpaperDarken,
        wallpaperBlur = prefs.wallpaperBlur,
        cardOpacity = prefs.cardOpacity,
        dockOpacity = prefs.dockOpacity,
        liquidGlass = prefs.liquidGlass,
        fontId = prefs.fontId,
        fontBoldness = prefs.fontBoldness,
        customFontPath = prefs.customFontPath.takeIf { it.isNotBlank() },
        customFontName = prefs.customFontName,
        dockStyle = DockStyle.from(prefs.dockStyle),
        dockAction = DockAction.from(prefs.dockAction),
        dockTabs = parseDockTabs(prefs.dockTabs),
        startTab = MainTab.entries.firstOrNull { it.name == prefs.startTab } ?: MainTab.DIARY,
        showTopMenu = prefs.showTopMenu,
        snowMode = SnowSetting.from(prefs.snowMode),
        snowShape = SnowShape.fromKey(prefs.snowShape),
        snowCount = prefs.snowCount,
        snowSpeed = prefs.snowSpeed,
        snowWind = prefs.snowWind,
        snowSize = prefs.snowSize,
        snowOverCards = prefs.snowOverCards,
        springPhysics = prefs.springPhysics,
        haptics = prefs.hapticsEnabled,
        privacyEnabled = prefs.privacyEnabled,
        privacyHideName = prefs.privacyHideName,
        privacyHideSchool = prefs.privacyHideSchool,
        privacyHideLessons = prefs.privacyHideLessons,
        privacyHideHomework = prefs.privacyHideHomework,
        privacyHideMarks = prefs.privacyHideMarks,
        appIconId = prefs.appIconId,
        diaryBlocks = DiaryBlock.fromList(prefs.diaryBlocks)
    )

    private fun visibleDay(date: LocalDate): LocalDate =
        date.coerceVisibleDay(!prefs.hideWeekends)
    private var periodKey: String? = null
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        restoreSession()
    }

    private fun restoreSession() {
        viewModelScope.launch {
            val now = LocalDate.now()
            when {
                prefs.demoMode -> enterDemo()
                api.hasSession() -> {
                    try {
                        val user = withContext(Dispatchers.IO) { api.currentUser() }
                        _uiState.update {
                            it.copy(
                                phase = Phase.MAIN,
                                isDemo = false,
                                user = user,
                                selectedChild = 0,
                                tab = _uiState.value.appearance.startTab,
                                weekStart = now.startOfWeek(),
                                selectedDay = visibleDay(now),
                                data = WeekData(),
                                periodDays = emptyList(),
                                periodMarks = emptyList(),
                                periodLoading = false,
                                periodError = null,
                                loginBusy = false,
                                loginError = null
                            )
                        }
                        periodKey = null
                        loadWeek()
                    } catch (e: Exception) {
                        // Без сети сессию не сбрасываем: приложение откроется и обновится, когда появится интернет.
                        if (e is ApiException && e.code == 401) {
                            api.clearCookies()
                            _uiState.update { it.copy(phase = Phase.LOGIN, isLoading = false) }
                        } else {
                            _uiState.update {
                                it.copy(
                                    phase = Phase.LOGIN,
                                    isLoading = false,
                                    loginError = stateMessage(e)
                                )
                            }
                        }
                    }
                }
                else -> _uiState.update { it.copy(phase = Phase.LOGIN) }
            }
        }
    }

    private fun stateMessage(e: Exception): String = when (e) {
        is ApiException -> e.message
        is java.net.SocketTimeoutException -> "Сервер дневника не отвечает. Проверьте интернет и попробуйте ещё раз."
        is java.io.IOException -> "Нет соединения с сервером. Проверьте интернет и попробуйте ещё раз."
        else -> "Не удалось войти. Попробуйте ещё раз."
    }

    fun clearLoginError() {
        _uiState.update { it.copy(loginError = null) }
    }

    fun login(login: String, password: String) {
        val current = _uiState.value
        if (current.loginBusy) return
        if (login.isBlank() || password.isEmpty()) {
            _uiState.update { it.copy(loginError = "Введите логин и пароль") }
            return
        }
        _uiState.update { it.copy(loginBusy = true, loginError = null) }
        viewModelScope.launch {
            try {
                val user = withContext(Dispatchers.IO) { api.login(login, password) }
                prefs.demoMode = false
                val now = LocalDate.now()
                _uiState.update {
                    it.copy(
                        phase = Phase.MAIN,
                        isDemo = false,
                        user = user,
                        selectedChild = 0,
                        tab = _uiState.value.appearance.startTab,
                        weekStart = now.startOfWeek(),
                        selectedDay = visibleDay(now),
                        data = WeekData(),
                        periodDays = emptyList(),
                        periodMarks = emptyList(),
                        periodLoading = false,
                        periodError = null,
                        isLoading = true,
                        isRefreshing = false,
                        error = null,
                        loginBusy = false,
                        loginError = null
                    )
                }
                periodKey = null
                loadWeek()
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(
                        loginBusy = false,
                        loginError = when (e.code) {
                            0, 401 -> "Неверный логин или пароль"
                            else -> e.message.ifBlank { "Не удалось войти. Попробуйте ещё раз." }
                        }
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        loginBusy = false,
                        loginError = "Нет соединения с сервером. Проверьте интернет и попробуйте ещё раз."
                    )
                }
            }
        }
    }

    fun enterDemo() {
        prefs.demoMode = true
        api.clearCookies()
        periodKey = null
        val now = LocalDate.now()
        val weekStart = now.startOfWeek()
        val demoData = DemoData.weekData(weekStart)
        _uiState.update {
            it.copy(
                phase = Phase.MAIN,
                isDemo = true,
                user = DemoData.user,
                selectedChild = 0,
                tab = _uiState.value.appearance.startTab,
                weekStart = weekStart,
                selectedDay = visibleDay(now),
                data = demoData,
                periodDays = emptyList(),
                periodMarks = emptyList(),
                periodLoading = false,
                periodError = null,
                isLoading = false,
                isRefreshing = false,
                error = null,
                loginBusy = false,
                loginError = null
            )
        }
    }

    fun openEsia() {
        _uiState.update {
            it.copy(phase = Phase.ESIA, loginError = null, loginBusy = false)
        }
    }

    fun closeEsia() {
        _uiState.update { it.copy(phase = Phase.LOGIN, loginBusy = false) }
    }

    fun onEsiaCookie(rawCookie: String) {
        val current = _uiState.value
        if (current.phase != Phase.ESIA || current.loginBusy) return
        if (!rawCookie.contains("sessionid=")) return
        api.saveWebViewCookies(rawCookie)
        if (!api.hasSession()) return
        _uiState.update { it.copy(loginBusy = true, loginError = null) }
        viewModelScope.launch {
            try {
                val user = withContext(Dispatchers.IO) { api.currentUser("esia") }
                prefs.demoMode = false
                val now = LocalDate.now()
                _uiState.update {
                    it.copy(
                        phase = Phase.MAIN,
                        isDemo = false,
                        user = user,
                        selectedChild = 0,
                        tab = _uiState.value.appearance.startTab,
                        weekStart = now.startOfWeek(),
                        selectedDay = visibleDay(now),
                        data = WeekData(),
                        periodDays = emptyList(),
                        periodMarks = emptyList(),
                        periodLoading = false,
                        periodError = null,
                        isLoading = true,
                        isRefreshing = false,
                        error = null,
                        loginBusy = false,
                        loginError = null
                    )
                }
                periodKey = null
                loadWeek()
            } catch (e: Exception) {
                api.clearCookies()
                val message = if (e is ApiException) {
                    "Госуслуги не подтвердили вход. Нажмите «Повторить» и попробуйте ещё раз."
                } else {
                    stateMessage(e)
                }
                _uiState.update {
                    it.copy(
                        loginBusy = false,
                        loginError = message
                    )
                }
            }
        }
    }

    fun loadWeek() {
        val current = _uiState.value
        val user = current.user ?: return
        if (current.phase != Phase.MAIN) return

        if (current.isDemo) {
            val demoData = DemoData.weekData(current.weekStart)
            _uiState.update {
                it.copy(
                    data = demoData,
                    isLoading = false,
                    isRefreshing = false,
                    error = null
                )
            }
            return
        }

        val child = user.children.getOrNull(current.selectedChild)
            ?: user.children.firstOrNull()
            ?: return
        val weekStart = current.weekStart
        val weekEnd = weekStart.endOfWeek()
        val requestChild = current.selectedChild
        val now = LocalDate.now()
        val hasData = current.data.days.isNotEmpty() || current.data.averages != null
        _uiState.update {
            it.copy(
                isLoading = !hasData,
                isRefreshing = hasData,
                error = null
            )
        }

        viewModelScope.launch {
            try {
                val data = withContext(Dispatchers.IO) {
                    val diaryDeferred = async { api.diary(child.id, weekStart, weekEnd) }
                    val averageDeferred = async {
                        runCatching { api.progressAverage(child.id, now) }.getOrNull()
                    }
                    val totalsDeferred = async {
                        runCatching { api.totals(child.id, now) }.getOrNull()
                    }
                    WeekData(
                        days = diaryDeferred.await(),
                        averages = averageDeferred.await(),
                        totals = totalsDeferred.await()
                    )
                }
                _uiState.update { state ->
                    if (state.phase == Phase.MAIN && !state.isDemo &&
                        state.weekStart == weekStart && state.selectedChild == requestChild
                    ) {
                        state.copy(
                            data = data,
                            isLoading = false,
                            isRefreshing = false,
                            error = null
                        )
                    } else {
                        state
                    }
                }
                val updated = _uiState.value
                // Уведомляем только по текущей неделе, чтобы не слать «новые» оценки при листании архива.
                if (updated.phase == Phase.MAIN && !updated.isDemo &&
                    updated.weekStart == weekStart && updated.selectedChild == requestChild &&
                    weekStart == LocalDate.now().startOfWeek()
                ) {
                    trackNewMarks(child.id, data.days)
                }
            } catch (e: ApiException) {
                if (e.code == 401) {
                    onSessionExpired()
                } else {
                    _uiState.update { state ->
                        if (state.weekStart == weekStart) {
                            state.copy(
                                isLoading = false,
                                isRefreshing = false,
                                error = e.message.ifBlank { "Не удалось загрузить данные" }
                            )
                        } else {
                            state
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update { state ->
                    if (state.weekStart == weekStart) {
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = stateMessage(e)
                        )
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun refresh() {
        // При явном обновлении перезагружаем и оценки периода.
        periodKey = null
        loadWeek()
    }

    fun changeWeek(delta: Long) {
        val current = _uiState.value
        val newStart = current.weekStart.plusWeeks(delta)
        val now = LocalDate.now()
        val newSelectedDay = if (!now.isBefore(newStart) && !now.isAfter(newStart.endOfWeek())) {
            now
        } else {
            newStart
        }
        _uiState.update {
            it.copy(
                weekStart = newStart,
                selectedDay = visibleDay(newSelectedDay),
                data = WeekData(),
                error = null
            )
        }
        loadWeek()
    }

    fun goToCurrentWeek() {
        val now = LocalDate.now()
        val currentStart = now.startOfWeek()
        if (_uiState.value.weekStart == currentStart) return
        _uiState.update {
            it.copy(
                weekStart = currentStart,
                selectedDay = visibleDay(now),
                data = WeekData(),
                error = null
            )
        }
        loadWeek()
    }

    fun selectDay(date: LocalDate) {
        _uiState.update { it.copy(selectedDay = date) }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(tab = tab) }
    }

    fun selectChild(index: Int) {
        val current = _uiState.value
        if (index == current.selectedChild) return
        val children = current.user?.children.orEmpty()
        if (index !in children.indices) return
        periodKey = null
        _uiState.update {
            it.copy(
                selectedChild = index,
                data = WeekData(),
                periodDays = emptyList(),
                periodMarks = emptyList(),
                periodLoading = false,
                periodError = null,
                error = null
            )
        }
        loadWeek()
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.themeMode = mode.storageKey
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        prefs.dynamicColor = enabled
        if (enabled) prefs.accentId = "MONET"
        _uiState.update {
            it.copy(
                dynamicColor = enabled,
                appearance = if (enabled) it.appearance.copy(accentId = "MONET") else it.appearance
            )
        }
    }

    // ---- Дополнительные настройки оформления ----

    fun setHideWeekends(enabled: Boolean) {
        prefs.hideWeekends = enabled
        _uiState.update {
            it.copy(
                appearance = it.appearance.copy(hideWeekends = enabled),
                selectedDay = it.selectedDay.coerceVisibleDay(!enabled)
            )
        }
    }

    fun setFontScale(scale: Float) {
        val value = scale.coerceIn(0.85f, 1.3f)
        prefs.fontScale = value
        _uiState.update { it.copy(appearance = it.appearance.copy(fontScale = value)) }
    }

    fun setCompactCards(enabled: Boolean) {
        prefs.compactCards = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(compactCards = enabled)) }
    }

    fun setCornerRadius(radiusDp: Float) {
        val value = radiusDp.coerceIn(8f, 28f)
        prefs.cornerRadiusDp = value
        _uiState.update { it.copy(appearance = it.appearance.copy(cornerRadiusDp = value)) }
    }

    fun setShowLessonTopics(enabled: Boolean) {
        prefs.showLessonTopics = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(showLessonTopics = enabled)) }
    }

    fun setAnimationSpeed(speed: AnimationSpeed) {
        prefs.animationSpeed = speed.storageKey
        _uiState.update { it.copy(appearance = it.appearance.copy(animationSpeed = speed)) }
    }

    fun setHideImportantTalk(enabled: Boolean) {
        prefs.hideImportantTalk = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(hideImportantTalk = enabled)) }
    }

    fun setFloatingNavBar(enabled: Boolean) {
        prefs.floatingNavBar = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(floatingNavBar = enabled)) }
    }

    fun setShowWeekAverage(enabled: Boolean) {
        prefs.showWeekAverage = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(showWeekAverage = enabled)) }
    }

    // ---- Цвет, тема, обои ----

    fun setAccent(accentId: String) {
        prefs.accentId = accentId
        _uiState.update { it.copy(appearance = it.appearance.copy(accentId = accentId)) }
    }

    fun setCustomAccent(argb: Int) {
        prefs.customAccentArgb = argb
        prefs.accentId = "CUSTOM"
        _uiState.update {
            it.copy(appearance = it.appearance.copy(customAccentArgb = argb, accentId = "CUSTOM"))
        }
    }

    fun setAmoledBlack(enabled: Boolean) {
        prefs.amoledBlack = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(amoledBlack = enabled)) }
    }

    fun setThemeReveal(enabled: Boolean) {
        prefs.themeReveal = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(themeReveal = enabled)) }
    }

    fun setWallpaperFromUri(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val saved = withContext(Dispatchers.IO) {
                runCatching { ru.bars33.diary.data.WallpaperStore.save(app, uri) }.getOrNull()
            }
            if (saved != null) {
                prefs.wallpaperPath = saved.absolutePath
                _uiState.update {
                    it.copy(
                        appearance = it.appearance.copy(
                            wallpaperPath = saved.absolutePath,
                            accentId = if (it.appearance.accentId == "WALLPAPER") "WALLPAPER" else it.appearance.accentId
                        )
                    )
                }
            }
        }
    }

    fun removeWallpaper() {
        val app = getApplication<Application>()
        ru.bars33.diary.data.WallpaperStore.remove(app)
        prefs.wallpaperPath = ""
        _uiState.update {
            val next = if (it.appearance.accentId == "WALLPAPER") "MONET" else it.appearance.accentId
            if (next != it.appearance.accentId) prefs.accentId = next
            it.copy(appearance = it.appearance.copy(wallpaperPath = null, accentId = next))
        }
    }

    fun setWallpaperDarken(value: Float) {
        val v = value.coerceIn(0f, 0.85f)
        prefs.wallpaperDarken = v
        _uiState.update { it.copy(appearance = it.appearance.copy(wallpaperDarken = v)) }
    }

    fun setWallpaperBlur(value: Float) {
        val v = value.coerceIn(0f, 30f)
        prefs.wallpaperBlur = v
        _uiState.update { it.copy(appearance = it.appearance.copy(wallpaperBlur = v)) }
    }

    fun setCardOpacity(value: Float) {
        val v = value.coerceIn(0.35f, 1f)
        prefs.cardOpacity = v
        _uiState.update { it.copy(appearance = it.appearance.copy(cardOpacity = v)) }
    }

    fun setDockOpacity(value: Float) {
        val v = value.coerceIn(0.35f, 1f)
        prefs.dockOpacity = v
        _uiState.update { it.copy(appearance = it.appearance.copy(dockOpacity = v)) }
    }

    fun setLiquidGlass(enabled: Boolean) {
        prefs.liquidGlass = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(liquidGlass = enabled)) }
    }

    // ---- Типографика ----

    fun setFontId(id: String) {
        prefs.fontId = id
        _uiState.update { it.copy(appearance = it.appearance.copy(fontId = id)) }
    }

    fun setFontBoldness(level: Int) {
        val v = level.coerceIn(0, 2)
        prefs.fontBoldness = v
        _uiState.update { it.copy(appearance = it.appearance.copy(fontBoldness = v)) }
    }

    /** Копирует выбранный пользователем TTF/OTF во внутреннюю память и применяет как шрифт. */
    fun setCustomFontFromUri(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val saved = withContext(Dispatchers.IO) {
                runCatching { FontStore.save(app, uri) }.getOrNull()
            }
            if (saved == null) {
                android.widget.Toast.makeText(
                    app,
                    "Не удалось открыть файл шрифта. Выберите TTF или OTF.",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
                return@launch
            }
            prefs.customFontPath = saved.file.absolutePath
            prefs.customFontName = saved.displayName
            prefs.fontId = "custom"
            _uiState.update {
                it.copy(
                    appearance = it.appearance.copy(
                        fontId = "custom",
                        customFontPath = saved.file.absolutePath,
                        customFontName = saved.displayName
                    )
                )
            }
        }
    }

    fun removeCustomFont() {
        val app = getApplication<Application>()
        FontStore.remove(app)
        prefs.customFontPath = ""
        prefs.customFontName = ""
        val nextFont = if (prefs.fontId == "custom") "system" else prefs.fontId
        prefs.fontId = nextFont
        _uiState.update {
            it.copy(
                appearance = it.appearance.copy(
                    fontId = nextFont,
                    customFontPath = null,
                    customFontName = ""
                )
            )
        }
    }

    // ---- Уведомления об оценках ----

    fun setGradeNotifications(enabled: Boolean) {
        prefs.gradeNotifications = enabled
        _uiState.update { it.copy(gradeNotifications = enabled) }
    }

    /**
     * Сравнивает оценки с сохранённым снимком. При первом запуске для ребёнка
     * снимок только запоминается (без уведомлений), затем о новых оценках приходит уведомление.
     */
    private fun trackNewMarks(childId: String, days: List<DiaryDay>): List<MarkEvent> {
        val events = collectMarkEvents(childId, days)
        val seeded = prefs.marksSeededChildren
        val known = prefs.knownMarkKeys
        if (childId !in seeded) {
            prefs.marksSeededChildren = seeded + childId
            if (events.isNotEmpty()) prefs.knownMarkKeys = known + events.map { it.key }
            return emptyList()
        }
        if (events.isEmpty()) return emptyList()
        val currentKeys = events.map { it.key }.toSet()
        val newEvents = events.filter { it.key !in known }
        if (newEvents.isEmpty()) {
            // Подчистим ключи, если сервер изменил нумерацию/значения, чтобы не было дублей.
            if (!known.containsAll(currentKeys)) prefs.knownMarkKeys = known + currentKeys
            return emptyList()
        }
        prefs.knownMarkKeys = known + currentKeys
        if (prefs.gradeNotifications) {
            GradeNotifier.notifyNewMarks(
                context = getApplication(),
                events = newEvents,
                hideDetails = _uiState.value.appearance.hideMarks
            )
        }
        return newEvents
    }

    // ---- Навигация ----

    fun setDockStyle(style: DockStyle) {
        prefs.dockStyle = style.storageKey
        _uiState.update { it.copy(appearance = it.appearance.copy(dockStyle = style)) }
    }

    fun setDockAction(action: DockAction) {
        prefs.dockAction = action.storageKey
        _uiState.update { it.copy(appearance = it.appearance.copy(dockAction = action)) }
    }

    fun toggleDockTab(tab: MainTab) {
        val current = _uiState.value.appearance.dockTabs
        val next = if (tab in current) current - tab else current + tab
        // На панели всегда остаётся минимум две вкладки.
        if (next.size < 2) return
        prefs.dockTabs = next.joinToString(",") { it.name }
        _uiState.update { it.copy(appearance = it.appearance.copy(dockTabs = next)) }
    }

    fun setStartTab(tab: MainTab) {
        prefs.startTab = tab.name
        _uiState.update { it.copy(appearance = it.appearance.copy(startTab = tab)) }
    }

    fun setShowTopMenu(enabled: Boolean) {
        prefs.showTopMenu = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(showTopMenu = enabled)) }
    }

    // ---- Снег и атмосфера ----

    fun setSnowMode(mode: SnowSetting) {
        prefs.snowMode = mode.storageKey
        _uiState.update { it.copy(appearance = it.appearance.copy(snowMode = mode)) }
    }

    fun setSnowShape(shape: SnowShape) {
        prefs.snowShape = shape.key
        _uiState.update { it.copy(appearance = it.appearance.copy(snowShape = shape)) }
    }

    fun setSnowCount(value: Int) {
        val v = value.coerceIn(10, 150)
        prefs.snowCount = v
        _uiState.update { it.copy(appearance = it.appearance.copy(snowCount = v)) }
    }

    fun setSnowSpeed(value: Float) {
        val v = value.coerceIn(15f, 180f)
        prefs.snowSpeed = v
        _uiState.update { it.copy(appearance = it.appearance.copy(snowSpeed = v)) }
    }

    fun setSnowWind(value: Float) {
        val v = value.coerceIn(-80f, 120f)
        prefs.snowWind = v
        _uiState.update { it.copy(appearance = it.appearance.copy(snowWind = v)) }
    }

    fun setSnowSize(value: Float) {
        val v = value.coerceIn(0.5f, 2f)
        prefs.snowSize = v
        _uiState.update { it.copy(appearance = it.appearance.copy(snowSize = v)) }
    }

    fun setSnowOverCards(enabled: Boolean) {
        prefs.snowOverCards = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(snowOverCards = enabled)) }
    }

    // ---- Анимации и тактильность ----

    fun setSpringPhysics(enabled: Boolean) {
        prefs.springPhysics = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(springPhysics = enabled)) }
    }

    fun setHaptics(enabled: Boolean) {
        prefs.hapticsEnabled = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(haptics = enabled)) }
    }

    // ---- Приватность ----

    fun setPrivacyEnabled(enabled: Boolean) {
        prefs.privacyEnabled = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(privacyEnabled = enabled)) }
    }

    fun setPrivacyHideName(enabled: Boolean) {
        prefs.privacyHideName = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(privacyHideName = enabled)) }
    }

    fun setPrivacyHideSchool(enabled: Boolean) {
        prefs.privacyHideSchool = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(privacyHideSchool = enabled)) }
    }

    fun setPrivacyHideLessons(enabled: Boolean) {
        prefs.privacyHideLessons = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(privacyHideLessons = enabled)) }
    }

    fun setPrivacyHideHomework(enabled: Boolean) {
        prefs.privacyHideHomework = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(privacyHideHomework = enabled)) }
    }

    fun setPrivacyHideMarks(enabled: Boolean) {
        prefs.privacyHideMarks = enabled
        _uiState.update { it.copy(appearance = it.appearance.copy(privacyHideMarks = enabled)) }
    }

    /** Применяет один из быстрых пресетов приватности. */
    fun applyPrivacyPreset(preset: PrivacyPreset) {
        val enabled = preset != PrivacyPreset.OFF
        val hideAll = preset == PrivacyPreset.HIDE_ALL
        val hideMarks = preset == PrivacyPreset.HIDE_MARKS || hideAll
        val hideName = enabled
        val hideSchool = enabled
        prefs.privacyEnabled = enabled
        prefs.privacyHideName = hideName
        prefs.privacyHideSchool = hideSchool
        prefs.privacyHideMarks = hideMarks
        prefs.privacyHideLessons = hideAll
        prefs.privacyHideHomework = hideAll
        _uiState.update {
            it.copy(
                appearance = it.appearance.copy(
                    privacyEnabled = enabled,
                    privacyHideName = hideName,
                    privacyHideSchool = hideSchool,
                    privacyHideMarks = hideMarks,
                    privacyHideLessons = hideAll,
                    privacyHideHomework = hideAll
                )
            )
        }
    }

    // ---- Иконка и блоки главной ----

    fun setAppIcon(option: AppIconOption) {
        val app = getApplication<Application>()
        AppIconManager.setAppIcon(app, option)
        prefs.appIconId = option.id
        _uiState.update { it.copy(appearance = it.appearance.copy(appIconId = option.id)) }
    }

    fun moveDiaryBlock(from: Int, to: Int) {
        val list = _uiState.value.appearance.diaryBlocks.toMutableList()
        if (from !in list.indices || to !in list.indices || from == to) return
        val item = list.removeAt(from)
        list.add(to, item)
        prefs.diaryBlocks = DiaryBlock.encode(list)
        _uiState.update { it.copy(appearance = it.appearance.copy(diaryBlocks = list)) }
    }

    fun resetDiaryBlocks() {
        prefs.diaryBlocks = DiaryBlock.encode(DiaryBlock.defaultOrder)
        _uiState.update { it.copy(appearance = it.appearance.copy(diaryBlocks = DiaryBlock.defaultOrder)) }
    }

    fun dismissOnboarding() {
        prefs.onboardingShown = true
        _uiState.update { it.copy(showOnboarding = false) }
    }

    /** Открывает диалог редактирования Д/З с предвыбранным предметом и днём. */
    fun selectLessonForEdit(date: LocalDate, lessonId: String) {
        val day = _uiState.value.data.days.firstOrNull { it.date == date }
        val lesson = day?.lessons?.firstOrNull { it.id == lessonId }
        _uiState.update {
            it.copy(
                editHomeworkSubject = lesson?.discipline,
                editHomeworkDate = date.toString()
            )
        }
    }

    fun clearEditHomeworkTarget() {
        _uiState.update {
            it.copy(
                editHomeworkSubject = null,
                editHomeworkDate = null
            )
        }
    }

    fun toggleHomeworkDone(key: String) {
        val done = _uiState.value.homeworkDone.toMutableSet()
        if (!done.add(key)) done.remove(key)
        prefs.homeworkDone = done
        _uiState.update { it.copy(homeworkDone = done) }
    }

    /** Отмечает все задания дня выполненными или снимает отметки со всех сразу. */
    fun setHomeworkDone(keys: Collection<String>, done: Boolean) {
        if (keys.isEmpty()) return
        val current = _uiState.value.homeworkDone.toMutableSet()
        val changed = if (done) current.addAll(keys) else current.removeAll(keys.toSet())
        if (!changed) return
        prefs.homeworkDone = current
        _uiState.update { it.copy(homeworkDone = current) }
    }

    /**
     * Сохраняет пользовательскую правку домашнего задания (только на устройстве).
     * Пустой текст удаляет правку и возвращает исходное задание с сервера.
     */
    fun setHomeworkEdit(key: String, text: String) {
        val current = _uiState.value.homeworkEdits.toMutableMap()
        if (text.isBlank()) {
            if (current.remove(key) == null) return
        } else {
            if (current[key] == text) return
            current[key] = text
        }
        prefs.homeworkEdits = current
        _uiState.update { it.copy(homeworkEdits = current) }
    }

    fun clearHomeworkEdit(key: String) = setHomeworkEdit(key, "")

    fun setProgressMode(mode: ProgressMode) {
        _uiState.update { it.copy(progressMode = mode) }
    }

    /** Переключатель режима «Успеваемость» / «Итоговые оценки» одной кнопкой. */
    fun toggleProgressMode() {
        _uiState.update {
            it.copy(
                progressMode = if (it.progressMode == ProgressMode.AVERAGES) {
                    ProgressMode.TOTALS
                } else {
                    ProgressMode.AVERAGES
                }
            )
        }
    }

    // ---------------------------------------------------------------------
    // Цвета предметов, аватарка, секции профиля
    // ---------------------------------------------------------------------

    fun setSubjectColor(subject: String, color: Int) {
        if (subject.isBlank()) return
        val map = _uiState.value.subjectColors + (subject to color)
        prefs.subjectColors = map.mapValues { colorToHex(it.value) }
        _uiState.update { it.copy(subjectColors = map) }
    }

    fun resetSubjectColor(subject: String) {
        val map = _uiState.value.subjectColors - subject
        prefs.subjectColors = map.mapValues { colorToHex(it.value) }
        _uiState.update { it.copy(subjectColors = map) }
    }

    fun resetAllSubjectColors() {
        prefs.subjectColors = emptyMap()
        _uiState.update { it.copy(subjectColors = emptyMap()) }
    }

    fun setAvatarFromUri(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val saved = withContext(Dispatchers.IO) {
                runCatching { AvatarStore.save(app, uri) }.getOrNull()
            }
            if (saved != null) {
                prefs.avatarPath = saved.absolutePath
                _uiState.update { it.copy(avatarPath = saved.absolutePath) }
            }
        }
    }

    fun removeAvatar() {
        val app = getApplication<Application>()
        AvatarStore.remove(app)
        prefs.avatarPath = ""
        _uiState.update { it.copy(avatarPath = null) }
    }

    fun setAppearanceExpanded(expanded: Boolean) {
        prefs.appearanceExpanded = expanded
        _uiState.update { it.copy(appearanceExpanded = expanded) }
    }

    fun setExtraExpanded(expanded: Boolean) {
        prefs.extraExpanded = expanded
        _uiState.update { it.copy(extraExpanded = expanded) }
    }

    fun clearAllHomeworkEdits() {
        prefs.homeworkEdits = emptyMap()
        _uiState.update { it.copy(homeworkEdits = emptyMap()) }
    }

    // ---------------------------------------------------------------------
    // Оценки предмета за период и переход в дневник
    // ---------------------------------------------------------------------

    /**
     * Загружает все оценки текущего учебного периода (триместра/четверти).
     *
     * Основной источник — `POST /rest/lessons_scores` с сегодняшней датой: он возвращает
     * оценки за весь текущий подпериод по всем предметам (с датами и описаниями), а не
     * только за неделю. Если сервер не вернул оценки, как запасной вариант запрашивается
     * дневник за период. Дробление на недели не используется — слишком много запросов (429).
     */
    fun ensurePeriodLoaded() {
        val state = _uiState.value
        if (state.isDemo) return
        val user = state.user ?: return
        val child = user.children.getOrNull(state.selectedChild)
            ?: user.children.firstOrNull()
            ?: return
        val today = LocalDate.now()
        val start = periodStart(today, state.data.averages?.subPeriod.orEmpty())
        val key = "${child.id}|$today|$start"
        if (key == periodKey || state.periodLoading) return
        val requestChild = state.selectedChild
        periodKey = key
        _uiState.update { it.copy(periodLoading = true, periodError = null) }
        viewModelScope.launch {
            try {
                val (marks, days) = withContext(Dispatchers.IO) {
                    val scores = runCatching { api.lessonsScores(child.id, today) }.getOrNull()
                    if (!scores.isNullOrEmpty()) {
                        scores to emptyList<DiaryDay>()
                    } else {
                        val diaryDays = api.diary(child.id, start, today)
                        emptyList<PeriodMark>() to diaryDays
                    }
                }
                val merged = days.associateBy { it.date }.values.sortedBy { it.date }
                _uiState.update { current ->
                    if (current.selectedChild == requestChild) {
                        current.copy(
                            periodMarks = marks,
                            periodDays = merged,
                            periodLoading = false,
                            periodError = null
                        )
                    } else {
                        current
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                if (e.code == 401) {
                    periodKey = null
                    onSessionExpired()
                } else {
                    periodKey = null
                    _uiState.update { current ->
                        if (current.selectedChild == requestChild) {
                            current.copy(periodLoading = false, periodError = stateMessage(e))
                        } else {
                            current
                        }
                    }
                }
            } catch (e: Exception) {
                periodKey = null
                _uiState.update { current ->
                    if (current.selectedChild == requestChild) {
                        current.copy(periodLoading = false, periodError = stateMessage(e))
                    } else {
                        current
                    }
                }
            }
        }
    }

    /** Открывает «Главное меню» на нужном дне и подсвечивает урок. */
    fun openDiaryForLesson(date: LocalDate, lessonId: String) {
        _uiState.update {
            it.copy(
                tab = MainTab.DIARY,
                weekStart = date.startOfWeek(),
                selectedDay = date,
                highlightLessonDate = date,
                highlightLessonId = lessonId,
                error = null
            )
        }
    }

    fun clearHighlight() {
        _uiState.update {
            it.copy(highlightLessonDate = null, highlightLessonId = null)
        }
    }

    fun logout() {
        val wasDemo = _uiState.value.isDemo
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                if (wasDemo) api.clearCookies() else api.logout()
            }
            prefs.demoMode = false
            periodKey = null
            _uiState.update {
                it.copy(
                    phase = Phase.LOGIN,
                    isDemo = false,
                    user = null,
                    selectedChild = 0,
                    tab = MainTab.DIARY,
                    data = WeekData(),
                    periodDays = emptyList(),
                    periodMarks = emptyList(),
                    periodLoading = false,
                    periodError = null,
                    isLoading = false,
                    isRefreshing = false,
                    error = null,
                    loginBusy = false,
                    loginError = null
                )
            }
        }
    }

    private fun onSessionExpired() {
        api.clearCookies()
        prefs.demoMode = false
        periodKey = null
        _uiState.update {
            it.copy(
                phase = Phase.LOGIN,
                isDemo = false,
                user = null,
                selectedChild = 0,
                tab = MainTab.DIARY,
                data = WeekData(),
                periodDays = emptyList(),
                periodMarks = emptyList(),
                periodLoading = false,
                periodError = null,
                isLoading = false,
                isRefreshing = false,
                error = null,
                loginBusy = false,
                loginError = "Сессия истекла. Войдите снова."
            )
        }
    }

    // ---------------------------------------------------------------------
    // Автообновление через GitHub Releases
    // ---------------------------------------------------------------------

    fun setAutoUpdateCheck(enabled: Boolean) {
        prefs.autoUpdateCheck = enabled
        _uiState.update { it.copy(autoUpdateCheck = enabled) }
    }

    /** Автоматическая проверка при запуске (не чаще раза в 6 часов). */
    fun autoCheckUpdates() {
        if (!prefs.autoUpdateCheck) return
        if (_uiState.value.updateChecking || _uiState.value.updateDownloading) return
        val last = prefs.lastUpdateCheckAt
        val now = System.currentTimeMillis()
        if (last != 0L && now - last < AUTO_UPDATE_INTERVAL_MS) return
        checkForUpdates(manual = false)
    }

    fun checkForUpdates(manual: Boolean) {
        val current = _uiState.value
        if (current.updateChecking || current.updateDownloading) return
        // Уже скачанное обновление просто показываем снова.
        if (manual && current.updateReady && current.updateInfo != null) {
            _uiState.update {
                it.copy(showUpdateDialog = true, updateError = null, updateMessage = null)
            }
            return
        }
        _uiState.update {
            it.copy(
                updateChecking = true,
                updateError = null,
                updateMessage = null,
                showUpdateDialog = manual
            )
        }
        viewModelScope.launch {
            try {
                val info = withContext(Dispatchers.IO) { updateChecker.latestRelease() }
                prefs.lastUpdateCheckAt = System.currentTimeMillis()
                val currentVersion = currentVersionName()
                if (info != null && isNewerVersion(info.versionName, currentVersion)) {
                    val alreadyReady = _uiState.value.updateReady &&
                        _uiState.value.updateInfo?.tag == info.tag
                    _uiState.update {
                        it.copy(
                            updateChecking = false,
                            updateInfo = info,
                            updateReady = alreadyReady,
                            updateError = null,
                            updateMessage = null,
                            showUpdateDialog = true
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            updateChecking = false,
                            updateInfo = null,
                            updateReady = false,
                            updateApkPath = null,
                            updateMessage = if (manual) {
                                "У вас последняя версия: $currentVersion"
                            } else {
                                null
                            },
                            updateError = null,
                            showUpdateDialog = manual
                        )
                    }
                }
            } catch (e: Exception) {
                prefs.lastUpdateCheckAt = System.currentTimeMillis()
                _uiState.update {
                    it.copy(
                        updateChecking = false,
                        updateError = if (manual) {
                            "Не удалось проверить обновления: ${stateMessage(e)}"
                        } else {
                            null
                        },
                        updateMessage = null,
                        showUpdateDialog = manual
                    )
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        if (_uiState.value.updateDownloading) return
        _uiState.update { it.copy(showUpdateDialog = false) }
    }

    fun downloadUpdate() {
        val info = _uiState.value.updateInfo ?: return
        if (_uiState.value.updateDownloading) return
        _uiState.update {
            it.copy(
                updateDownloading = true,
                updateProgress = 0,
                updateError = null,
                updateMessage = null,
                showUpdateDialog = true
            )
        }
        viewModelScope.launch {
            try {
                val app = getApplication<Application>()
                val dir = File(app.filesDir, "updates").apply { mkdirs() }
                val dest = File(dir, "md-expressive-${info.versionName}.apk")
                withContext(Dispatchers.IO) {
                    updateChecker.download(info.apkUrl, dest) { percent ->
                        _uiState.update { it.copy(updateProgress = percent) }
                    }
                }
                _uiState.update {
                    it.copy(
                        updateDownloading = false,
                        updateReady = true,
                        updateProgress = 100,
                        updateApkPath = dest.absolutePath
                    )
                }
                installUpdate()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        updateDownloading = false,
                        updateError = "Не удалось скачать обновление: ${stateMessage(e)}"
                    )
                }
            }
        }
    }

    /** Запускает системную установку скачанного APK. */
    fun installUpdate() {
        val path = _uiState.value.updateApkPath ?: return
        val app = getApplication<Application>()
        val file = File(path)
        if (!file.exists()) {
            _uiState.update {
                it.copy(
                    updateReady = false,
                    updateError = "Файл обновления не найден. Скачайте его заново."
                )
            }
            return
        }
        if (!app.packageManager.canRequestPackageInstalls()) {
            _uiState.update {
                it.copy(
                    updateMessage = "Разрешите установку приложений из этого источника, затем нажмите «Установить» ещё раз."
                )
            }
            runCatching {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${app.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                app.startActivity(intent)
            }
            return
        }
        try {
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            app.startActivity(intent)
        } catch (e: Exception) {
            _uiState.update {
                it.copy(updateError = "Не удалось запустить установку: ${e.message ?: "ошибка"}")
            }
        }
    }

    private fun currentVersionName(): String = try {
        val app = getApplication<Application>()
        @Suppress("DEPRECATION")
        app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: "0"
    } catch (_: Exception) {
        "0"
    }

    private companion object {
        const val AUTO_UPDATE_INTERVAL_MS = 6 * 60 * 60 * 1000L
    }
}
