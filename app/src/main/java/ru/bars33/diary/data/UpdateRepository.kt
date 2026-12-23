package ru.bars33.diary.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/** Настройки GitHub-репозитория, из которого приложение забирает обновления. */
object UpdateConfig {
    const val OWNER = "w9xeex"
    const val REPO = "md-expressive"
    const val RELEASES_API = "https://api.github.com/repos/$OWNER/$REPO/releases/latest"
    const val RELEASES_PAGE = "https://github.com/$OWNER/$REPO/releases"
    private const val USER_AGENT = "MD-Expressive-Android"
    internal const val HTTP_USER_AGENT = USER_AGENT
}

data class UpdateInfo(
    val versionName: String,
    val tag: String,
    val notes: String,
    val apkUrl: String,
    val apkSize: Long,
    val publishedAt: String
)

/**
 * Проверяет последний релиз на GitHub и скачивает APK.
 * Токен не нужен: репозиторий публичный.
 */
class UpdateChecker {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /** Возвращает информацию о последнем релизе или null, если релизов ещё нет. */
    fun latestRelease(): UpdateInfo? {
        val request = Request.Builder()
            .url(UpdateConfig.RELEASES_API)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", UpdateConfig.HTTP_USER_AGENT)
            .build()
        client.newCall(request).execute().use { response ->
            if (response.code == 404) return null
            if (!response.isSuccessful) {
                throw ApiException(response.code, "GitHub вернул ошибку ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            val root = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull()
                ?: return null
            val tag = root["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
            val notes = root["body"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val publishedAt = root["published_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val assets = (root["assets"] as? JsonArray).orEmpty()
            val apkAsset = assets
                .mapNotNull { it as? JsonObject }
                .firstOrNull { asset ->
                    val name = asset["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    name.endsWith(".apk", ignoreCase = true)
                }
                ?: return null
            val url = apkAsset["browser_download_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (tag.isBlank() || url.isBlank()) return null
            return UpdateInfo(
                versionName = normalizeVersion(tag),
                tag = tag,
                notes = notes,
                apkUrl = url,
                apkSize = apkAsset["size"]?.jsonPrimitive?.longOrNull ?: 0L,
                publishedAt = publishedAt
            )
        }
    }

    /** Скачивает APK в [dest], сообщая прогресс 0..100. */
    fun download(url: String, dest: File, onProgress: (Int) -> Unit) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", UpdateConfig.HTTP_USER_AGENT)
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw ApiException(response.code, "Не удалось скачать обновление (${response.code})")
            }
            val body = response.body ?: throw ApiException(0, "Пустой ответ сервера")
            val total = body.contentLength()
            dest.parentFile?.mkdirs()
            body.byteStream().use { input ->
                dest.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var downloaded = 0L
                    var lastPercent = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) {
                            val percent = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                    }
                }
            }
            onProgress(100)
        }
    }
}

/** "v1.5.0" → "1.5.0". */
fun normalizeVersion(tag: String): String = tag.trim().removePrefix("v").removePrefix("V")

/** Сравнивает версии по числовым частям: 1.10.0 новее 1.9.1. */
fun isNewerVersion(latest: String, current: String): Boolean {
    val a = versionParts(latest)
    val b = versionParts(current)
    val size = maxOf(a.size, b.size)
    for (i in 0 until size) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}

private fun versionParts(value: String): List<Int> =
    Regex("\\d+").findAll(value).mapNotNull { it.value.toIntOrNull() }.toList()
