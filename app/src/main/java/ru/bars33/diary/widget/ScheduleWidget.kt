package ru.bars33.diary.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProviders
import androidx.glance.color.colorProviders
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import ru.bars33.diary.MainActivity
import ru.bars33.diary.data.AppPrefs
import ru.bars33.diary.data.WidgetLesson
import ru.bars33.diary.data.WidgetPhase
import ru.bars33.diary.data.WidgetState
import ru.bars33.diary.data.WidgetStore
import ru.bars33.diary.data.computeWidgetState
import ru.bars33.diary.data.formatRoom
import ru.bars33.diary.data.parseHexColor
import ru.bars33.diary.data.parseLessonTime
import ru.bars33.diary.ui.ThemeMode
import ru.bars33.diary.ui.theme.barsColorScheme
import java.time.LocalDateTime
import java.util.Locale

/**
 * Виджет расписания на рабочем столе (Jetpack Glance).
 *
 * Показывает текущий урок (предмет, кабинет, время окончания) и следующий
 * (предмет, кабинет, время начала). Состояния: до уроков / идёт урок / перемена /
 * уроки кончились / выходной. Тап открывает приложение на сегодняшнем дне.
 * Цвета берутся из той же схемы, что и в приложении (Material You или собственная),
 * а свой цвет предмета применяется к бейджу урока.
 */
class ScheduleWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext
        val prefs = AppPrefs(app)
        val snapshot = WidgetStore.load(prefs)
        val now = LocalDateTime.now()
        val widgetState = computeWidgetState(snapshot, now)
        val darkTheme = resolveDarkTheme(app, prefs.themeMode)
        val colors = barsColorScheme(app, darkTheme, prefs.dynamicColor).toGlanceColors()
        val subjectColors = prefs.subjectColors.mapNotNull { (subject, hex) ->
            parseHexColor(hex)?.let { subject to it }
        }.toMap()
        val afterSchool = prefs.widgetAfterSchoolText.ifBlank { DEFAULT_AFTER_SCHOOL }
        val weekend = prefs.widgetWeekendText.ifBlank { DEFAULT_WEEKEND }
        val view = buildWidgetView(widgetState, afterSchool, weekend)
        // Тап по виджету открывает MainActivity с action OPEN_TODAY → «Дневник» на сегодня.
        val openToday: Action = actionStartActivity(
            Intent(app, MainActivity::class.java)
                .setAction(MainActivity.ACTION_OPEN_TODAY)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
        )

        provideContent {
            GlanceTheme(colors = colors) {
                ScheduleWidgetContent(
                    view = view,
                    subjectColors = subjectColors,
                    onClick = openToday
                )
            }
        }
    }

    companion object {
        const val DEFAULT_AFTER_SCHOOL = "Уроки закончились"
        const val DEFAULT_WEEKEND = "Выходной"
    }
}

/** Готовое к отображению содержимое виджета (отделено от Glance для тестируемости). */
internal data class WidgetView(
    val label: String,
    val lesson: WidgetLesson? = null,
    val detail: String = "",
    val next: WidgetLesson? = null,
    val nextDetail: String = ""
)

internal fun buildWidgetView(
    state: WidgetState,
    afterSchoolText: String,
    weekendText: String
): WidgetView = when (state.phase) {
    WidgetPhase.BEFORE -> WidgetView(
        label = "До уроков",
        lesson = state.next,
        detail = lessonDetail(state.next, "начало в", useEnd = false)
    )

    WidgetPhase.LESSON -> WidgetView(
        label = "Идёт урок",
        lesson = state.current,
        detail = lessonDetail(state.current, "до", useEnd = true),
        next = state.next,
        nextDetail = lessonDetail(state.next, "в", useEnd = false)
    )

    WidgetPhase.BREAK -> WidgetView(
        label = "Перемена",
        lesson = state.next,
        detail = lessonDetail(state.next, "начало в", useEnd = false)
    )

    WidgetPhase.FINISHED -> WidgetView(
        label = afterSchoolText.ifBlank { ScheduleWidget.DEFAULT_AFTER_SCHOOL }
    )

    WidgetPhase.WEEKEND -> WidgetView(
        label = weekendText.ifBlank { ScheduleWidget.DEFAULT_WEEKEND }
    )
}

private fun shortTime(value: String?): String {
    val time = parseLessonTime(value.orEmpty()) ?: return value.orEmpty().trim()
    return String.format(Locale.ROOT, "%02d:%02d", time.hour, time.minute)
}

/** Например: «до 09:15 · каб. 305» или «начало в 09:25 · каб. 12». */
private fun lessonDetail(lesson: WidgetLesson?, prefix: String, useEnd: Boolean): String {
    if (lesson == null) return ""
    val time = shortTime(if (useEnd) lesson.end else lesson.start)
    val parts = mutableListOf<String>()
    val head = listOf(prefix, time).filter { it.isNotBlank() }.joinToString(" ")
    if (head.isNotBlank()) parts.add(head)
    formatRoom(lesson.room).takeIf { it.isNotBlank() }?.let(parts::add)
    return parts.joinToString(" · ")
}

private fun resolveDarkTheme(context: Context, themeMode: String): Boolean =
    when (ThemeMode.from(themeMode)) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> (context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

private fun ColorScheme.toGlanceColors(): ColorProviders = colorProviders(
    ColorProvider(primary),
    ColorProvider(onPrimary),
    ColorProvider(primaryContainer),
    ColorProvider(onPrimaryContainer),
    ColorProvider(secondary),
    ColorProvider(onSecondary),
    ColorProvider(secondaryContainer),
    ColorProvider(onSecondaryContainer),
    ColorProvider(tertiary),
    ColorProvider(onTertiary),
    ColorProvider(tertiaryContainer),
    ColorProvider(onTertiaryContainer),
    ColorProvider(error),
    ColorProvider(errorContainer),
    ColorProvider(onError),
    ColorProvider(onErrorContainer),
    ColorProvider(background),
    ColorProvider(onBackground),
    ColorProvider(surface),
    ColorProvider(onSurface),
    ColorProvider(surfaceVariant),
    ColorProvider(onSurfaceVariant),
    ColorProvider(outline),
    ColorProvider(inverseOnSurface),
    ColorProvider(inverseSurface),
    ColorProvider(inversePrimary),
    ColorProvider(surfaceContainerHigh)
)

private data class WidgetTone(val container: ColorProvider, val content: ColorProvider)

private fun widgetSubjectTone(
    subject: String,
    subjectColors: Map<String, Int>,
    colors: ColorProviders
): WidgetTone {
    val custom = subjectColors[subject] ?: return WidgetTone(colors.primaryContainer, colors.onPrimaryContainer)
    val base = Color(custom)
    val content = if (base.luminance() > 0.55f) Color(0xFF1B1B1F) else Color.White
    return WidgetTone(ColorProvider(base), ColorProvider(content))
}

private fun widgetSubjectAccent(
    subject: String,
    subjectColors: Map<String, Int>,
    colors: ColorProviders
): ColorProvider {
    val custom = subjectColors[subject] ?: return colors.primary
    return ColorProvider(Color(custom))
}

@Composable
private fun ScheduleWidgetContent(
    view: WidgetView,
    subjectColors: Map<String, Int>,
    onClick: Action
) {
    val colors = GlanceTheme.colors
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(colors.widgetBackground)
            .appWidgetBackground()
            .cornerRadius(24.dp)
            .padding(16.dp)
            .clickable(onClick),
        verticalAlignment = Alignment.Top
    ) {
        val lesson = view.lesson
        if (lesson == null) {
            Spacer(GlanceModifier.height(6.dp))
            Text(
                text = view.label,
                style = TextStyle(
                    color = colors.onBackground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 2
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(
                    GlanceModifier.size(8.dp)
                        .cornerRadius(4.dp)
                        .background(colors.primary)
                )
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    text = view.label,
                    style = TextStyle(
                        color = colors.onBackground,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }
            Spacer(GlanceModifier.height(8.dp))

            val tone = widgetSubjectTone(lesson.discipline, subjectColors, colors)
            Row(
                modifier = GlanceModifier.fillMaxWidth()
                    .background(colors.surface)
                    .cornerRadius(16.dp)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier.size(36.dp)
                        .cornerRadius(12.dp)
                        .background(tone.container),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = lesson.number.toString(),
                        style = TextStyle(
                            color = tone.content,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
                Spacer(GlanceModifier.width(10.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = lesson.discipline,
                        style = TextStyle(
                            color = colors.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    if (view.detail.isNotBlank()) {
                        Spacer(GlanceModifier.height(2.dp))
                        Text(
                            text = view.detail,
                            style = TextStyle(
                                color = colors.onSurfaceVariant,
                                fontSize = 12.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            val next = view.next
            if (next != null) {
                Spacer(GlanceModifier.height(8.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth()
                        .background(colors.secondaryContainer)
                        .cornerRadius(14.dp)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val accent = widgetSubjectAccent(next.discipline, subjectColors, colors)
                    Spacer(
                        GlanceModifier.size(8.dp)
                            .cornerRadius(4.dp)
                            .background(accent)
                    )
                    Spacer(GlanceModifier.width(8.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = listOf("Следующий", view.nextDetail)
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                            style = TextStyle(
                                color = colors.onSecondaryContainer,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = next.discipline,
                            style = TextStyle(
                                color = colors.onSecondaryContainer,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
