package ru.bars33.diary.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class ApiException(
    val code: Int,
    override val message: String
) : Exception(message)

/**
 * Клиент официального REST API «БАРС.Web-Образование» (Владимирская область).
 *
 * Поддерживаются два способа входа:
 *  - по логину и паролю: POST /rest/login (form-urlencoded), сервер выдаёт cookie активной сессии;
 *  - через Госуслуги (ЕСИА): пользователь входит на сайте в WebView, приложение забирает cookie
 *    сессии и дальше общается с сервером через REST API.
 */
class BarsApi(private val prefs: AppPrefs) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .callTimeout(50, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun hasSession(): Boolean = SessionJar(prefs.cookieHeader).hasSession

    /**
     * Сохраняет cookie, собранные WebView после входа через ЕСИА.
     * Уже установленные cookie (например, от входа по паролю) не затираются временными cookie из WebView.
     */
    @Synchronized
    fun saveWebViewCookies(rawCookie: String) {
        if (rawCookie.isBlank()) return
        val jar = SessionJar(prefs.cookieHeader)
        val webView = SessionJar()
        webView.putAll(rawCookie)
        jar.mergeSetCookies(webView.header.split("; ").map { "$it; Max-Age=604800" })
        prefs.cookieHeader = jar.header
    }

    @Synchronized
    fun clearCookies() {
        prefs.cookieHeader = ""
        prefs.csrfToken = ""
    }

    fun login(login: String, password: String): UserInfo {
        clearCookies()
        val form = FormBody.Builder()
            .add("login", login.trim())
            .add("password", password)
            .build()
        val root = execute(
            Request.Builder()
                .url("$BASE_URL/rest/login")
                .post(form)
        )
        if (root["success"].asBool() != true) {
            throw ApiException(0, "Неверный логин или пароль")
        }
        if (!hasSession()) {
            throw ApiException(0, "Сервер не выдал сессию. Попробуйте войти ещё раз.")
        }
        return BarsParser.parseUser(root, "password")
    }

    /**
     * Определяет пользователя по уже установленной cookie (например, после входа через ЕСИА в WebView).
     * Сначала пробуем REST API, затем при необходимости — пользовательский API личного кабинета.
     */
    fun currentUser(loginMethod: String = "esia"): UserInfo {
        if (!hasSession()) throw ApiException(401, "Нет активной сессии")

        runCatching {
            val getRoot = execute(Request.Builder().url("$BASE_URL/rest/login").get())
            if (getRoot["success"].asBool() == true) return BarsParser.parseUser(getRoot, loginMethod)
        }
        runCatching {
            val postRoot = execute(
                Request.Builder()
                    .url("$BASE_URL/rest/login")
                    .post(FormBody.Builder().build())
            )
            if (postRoot["success"].asBool() == true) return BarsParser.parseUser(postRoot, loginMethod)
        }

        // Пользовательский API личного кабинета (используется новым веб-интерфейсом).
        val personData = apiGetOrNull("$BASE_URL/api/ProfileService/GetPersonData")
        if (personData != null) {
            val user = BarsParser.parseUser(personData, loginMethod)
            if (user.fio.isNotBlank() && user.fio != "0") return user
        }

        // REST API не дал 401, но и профиля не вернул — сессия, вероятно, ещё живая.
        return UserInfo(
            fio = "Пользователь",
            children = listOf(Child(id = "self", name = "Профиль")),
            loginMethod = loginMethod
        )
    }

    fun diary(pupilId: String, from: LocalDate, to: LocalDate): List<DiaryDay> {
        val form = FormBody.Builder()
            .add("pupil_id", pupilId)
            .add("from_date", from.toApiDate())
            .add("to_date", to.toApiDate())
            .build()
        val root = execute(
            Request.Builder()
                .url("$BASE_URL/rest/diary")
                .post(form)
        )
        ensureSuccess(root, "Не удалось загрузить дневник")
        return BarsParser.parseDiary(root)
    }

    fun progressAverage(pupilId: String, date: LocalDate): ProgressInfo {
        val form = FormBody.Builder()
            .add("pupil_id", pupilId)
            .add("date", date.toApiDate())
            .build()
        val root = execute(
            Request.Builder()
                .url("$BASE_URL/rest/progress_average")
                .post(form)
        )
        ensureSuccess(root, "Не удалось загрузить средние баллы")
        return BarsParser.parseProgress(root)
    }

    /** Все оценки текущего учебного периода по предметам (REST `/rest/lessons_scores`). */
    fun lessonsScores(pupilId: String, date: LocalDate, subject: String = ""): List<PeriodMark> {
        val form = FormBody.Builder()
            .add("pupil_id", pupilId)
            .add("date", date.toApiDate())
            .add("subject", subject)
            .build()
        val root = execute(
            Request.Builder()
                .url("$BASE_URL/rest/lessons_scores")
                .post(form)
        )
        ensureSuccess(root, "Не удалось загрузить оценки за период")
        return BarsParser.parseLessonsScores(root)
    }

    fun totals(pupilId: String, date: LocalDate): TotalsInfo {
        val form = FormBody.Builder()
            .add("pupil_id", pupilId)
            .add("date", date.toApiDate())
            .build()
        val root = execute(
            Request.Builder()
                .url("$BASE_URL/rest/totals")
                .post(form)
        )
        ensureSuccess(root, "Не удалось загрузить итоговые оценки")
        return BarsParser.parseTotals(root)
    }

    fun logout() {
        try {
            if (hasSession()) {
                val request = Request.Builder()
                    .url("$BASE_URL/rest/logout")
                    .post(FormBody.Builder().build())
                    .build()
                client.newCall(request).execute().close()
            }
        } catch (_: Exception) {
            // Выход из локальной сессии всё равно должен произойти.
        } finally {
            clearCookies()
        }
    }

    // ---------------------------------------------------------------------
    // Сеть
    // ---------------------------------------------------------------------

    /**
     * Выполняет запрос и возвращает JSON-объект. При HTTP 429 (слишком много запросов)
     * делает несколько повторов с паузой, чтобы не показывать пользователю ошибку из-за
     * кратковременного ограничения частоты.
     */
    private fun execute(builder: Request.Builder): JsonObject {
        builder.header("User-Agent", USER_AGENT)
        builder.header("Accept", "application/json, text/plain, */*")
        builder.header("Accept-Language", "ru-RU,ru;q=0.9,en;q=0.8")

        val cookie = prefs.cookieHeader
        if (cookie.isNotBlank()) builder.header("Cookie", cookie)
        val csrf = prefs.csrfToken
        if (csrf.isNotBlank()) builder.header("X-CSRFToken", csrf)

        val request = builder.build()
        var attempt = 0
        while (true) {
            var retryDelayMs: Long? = null
            client.newCall(request).execute().use { response ->
                mergeCookies(response)
                if (response.code == 429 && attempt < MAX_RATE_LIMIT_RETRIES) {
                    retryDelayMs = rateLimitDelayMs(response.header("Retry-After"), attempt)
                } else {
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val message = if (response.code == 429) {
                            "Сервер временно ограничил запросы (429). Подождите немного и повторите."
                        } else {
                            "Сервер вернул ошибку ${response.code}"
                        }
                        throw ApiException(response.code, message)
                    }
                    val element = try {
                        json.parseToJsonElement(body)
                    } catch (_: Exception) {
                        throw ApiException(response.code, "Некорректный ответ сервера")
                    }
                    return element as? JsonObject
                        ?: throw ApiException(response.code, "Некорректный ответ сервера")
                }
            }
            val delay = retryDelayMs
                ?: throw ApiException(429, "Сервер временно ограничил запросы (429). Подождите немного и повторите.")
            attempt++
            Thread.sleep(delay)
        }
    }

    private fun rateLimitDelayMs(retryAfterHeader: String?, attempt: Int): Long {
        val fromHeader = retryAfterHeader?.trim()?.toLongOrNull()?.let { seconds ->
            (seconds * 1000L).coerceIn(500L, 5000L)
        }
        return fromHeader ?: (1200L * (attempt + 1)).coerceAtMost(5000L)
    }

    /** GET пользовательского API личного кабинета; при неуспешном ответе — null. */
    private fun apiGetOrNull(url: String): JsonObject? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json, text/plain, */*")
            .header("Accept-Language", "ru-RU,ru;q=0.9,en;q=0.8")
            .header("X-Requested-With", "XMLHttpRequest")
            .apply {
                val cookie = prefs.cookieHeader
                if (cookie.isNotBlank()) header("Cookie", cookie)
                val csrf = prefs.csrfToken
                if (csrf.isNotBlank()) header("X-CSRFToken", csrf)
            }
            .build()
        return try {
            client.newCall(request).execute().use { response ->
                mergeCookies(response)
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return null
                val element = json.parseToJsonElement(body) as? JsonObject ?: return null
                if (element["success"].asBool() == false) return null
                element
            }
        } catch (_: Exception) {
            null
        }
    }

    @Synchronized
    private fun mergeCookies(response: Response) {
        val setCookies = response.headers("Set-Cookie")
        val header = response.header("X-CSRFToken")
        if (setCookies.isEmpty() && header.isNullOrBlank()) return
        val jar = SessionJar(prefs.cookieHeader)
        jar.mergeSetCookies(setCookies)
        prefs.cookieHeader = jar.header
        val csrf = header?.takeIf { it.isNotBlank() } ?: jar.get("csrftoken").orEmpty()
        if (csrf.isNotBlank()) prefs.csrfToken = csrf
    }

    private fun ensureSuccess(root: JsonObject, fallbackMessage: String) {
        if (root["success"].asBool() == true) return
        val code = root["error_code"].asInt() ?: 0
        val name = root["error_name"].text().ifBlank { root["error"].text() }
        if (code == 401) throw ApiException(401, "Сессия истекла. Войдите снова.")
        throw ApiException(code, name.ifBlank { fallbackMessage })
    }

    // ---------------------------------------------------------------------
    // JSON helpers
    // ---------------------------------------------------------------------

    private fun JsonElement?.text(): String = when (this) {
        null, is JsonNull -> ""
        is JsonPrimitive -> content
        is JsonObject -> this["name"].text().ifBlank { this["value"].text() }
        is JsonArray -> joinToString(", ") { it.text() }
    }

    private fun JsonElement?.asBool(): Boolean? = (this as? JsonPrimitive)?.booleanOrNull

    private fun JsonElement?.asInt(): Int? =
        (this as? JsonPrimitive)?.content?.trim()?.toIntOrNull()

    companion object {
        private const val MAX_RATE_LIMIT_RETRIES = 3
        // дневник.образование33.рф в punycode
        const val BASE_URL = "https://xn--80atdl2c.xn--33-6kcadhwnl3cfdx.xn--p1ai"
        const val HUMAN_BASE_URL = "https://дневник.образование33.рф"
        const val ESIA_START_URL = "$BASE_URL/auth/esia/send-authn-request"
        private const val USER_AGENT = "Bars33MD3/1.0 (Android)"
    }
}

/** Человекочитаемое описание сетевой ошибки для экранов входа и загрузки. */
fun Throwable.toUserMessage(): String = when (this) {
    is ApiException -> message
    is SocketTimeoutException -> "Сервер дневника не отвечает. Проверьте интернет и попробуйте ещё раз."
    is IOException -> "Нет соединения с сервером. Проверьте интернет и попробуйте ещё раз."
    else -> "Не удалось загрузить данные. Попробуйте ещё раз."
}
