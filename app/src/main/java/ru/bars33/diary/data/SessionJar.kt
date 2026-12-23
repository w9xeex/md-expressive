package ru.bars33.diary.data

/**
 * Хранилище cookie активной сессии сайта дневника в формате строки заголовка Cookie.
 * Вынесено отдельно от сетевого клиента, чтобы его можно было покрыть unit-тестами.
 */
class SessionJar(initialHeader: String = "") {

    private data class Stored(
        val value: String,
        val expiresAt: Long? = null,
        /** Cookie сессии живёт до закрытия браузера: её не должна затирать временная копия. */
        val persistent: Boolean = false
    )

    private val cookies = LinkedHashMap<String, Stored>().apply {
        parseCookieMap(initialHeader).forEach { (name, value) -> put(name, Stored(value)) }
    }

    val header: String
        get() = cookies.entries
            .filter { !isExpired(it.value) }
            .joinToString("; ") { "${it.key}=${it.value.value}" }

    val isBlank: Boolean
        get() = cookies.values.none { !isExpired(it) }

    /** Есть ли сессия дневника: cookie с именем вроде `sessionid`, `sessionid_ss` или `sessionId`. */
    val hasSession: Boolean
        get() = cookies.entries.any { (name, stored) ->
            name.contains("session", ignoreCase = true) &&
                stored.value.isNotBlank() &&
                !isExpired(stored)
        }

    fun get(name: String): String? = cookies[name]?.takeIf { !isExpired(it) }?.value

    /** Добавляет cookie из заголовка `Cookie: a=1; b=2` (например, собранного WebView). */
    fun putAll(rawHeader: String) {
        parseCookieMap(rawHeader).forEach { (name, value) ->
            if (name.isBlank()) return@forEach
            if (value.isBlank()) {
                cookies.remove(name)
            } else {
                val persistent = cookies[name]?.persistent ?: false
                cookies[name] = Stored(value, expiresAt = null, persistent = persistent)
            }
        }
    }

    /** Применяет заголовки `Set-Cookie` ответа сервера в порядке получения. */
    fun mergeSetCookies(setCookies: List<String>) {
        for (raw in setCookies) {
            val pieces = raw.split(";").map { it.trim() }.filter { it.isNotEmpty() }
            val first = pieces.firstOrNull() ?: continue
            val name = first.substringBefore("=").trim()
            val value = first.substringAfter("=", "").trim()
            if (name.isBlank()) continue

            val maxAgeSeconds = pieces.firstNotNullOfOrNull { attribute ->
                val lower = attribute.lowercase()
                if (lower.startsWith("max-age=")) attribute.substringAfter("=").trim().toLongOrNull() else null
            }
            val expiresAt = expiresAtMillis(pieces)
            val deleted = value.isEmpty() ||
                (maxAgeSeconds != null && maxAgeSeconds <= 0L) ||
                (maxAgeSeconds == null && expiresAt != null && expiresAt <= System.currentTimeMillis())
            if (deleted) {
                cookies.remove(name)
                continue
            }

            val existing = cookies[name]
            val incomingPersistent = maxAgeSeconds != null || expiresAt != null
            if (existing != null && !isExpired(existing)) {
                if (existing.value == value) continue
                if (existing.persistent && !incomingPersistent) {
                    // Временная копия не должна затирать долгую cookie сессии.
                    continue
                }
            }
            cookies[name] = Stored(
                value = value,
                expiresAt = expiresAt,
                persistent = incomingPersistent
            )
        }
    }

    private fun isExpired(stored: Stored): Boolean {
        val expiresAt = stored.expiresAt ?: return false
        return expiresAt <= System.currentTimeMillis()
    }

    private fun expiresAtMillis(pieces: List<String>): Long? {
        pieces.forEach { attribute ->
            val lower = attribute.lowercase()
            when {
                lower.startsWith("max-age=") -> {
                    val seconds = attribute.substringAfter("=").trim().toLongOrNull()
                    if (seconds != null) return System.currentTimeMillis() + seconds * 1000L
                }
                lower.startsWith("expires=") -> {
                    parseExpires(attribute.substringAfter("=").trim())?.let { return it }
                }
            }
        }
        return null
    }

    private fun parseExpires(value: String): Long? = runCatching {
        val cleaned = value.trim()
        val legacy = java.time.format.DateTimeFormatterBuilder()
            .parseCaseInsensitive()
            .appendPattern("d MMM yyyy HH:mm:ss")
            .optionalStart()
            .appendLiteral(' ')
            .appendZoneOrOffsetId()
            .optionalEnd()
            .toFormatter(java.util.Locale.ENGLISH)
            .withZone(java.time.ZoneOffset.UTC)
        val withoutWeekday = cleaned.replace(Regex("^[A-Za-z]{3},\\s*"), "")
        try {
            legacy.parse(withoutWeekday, java.time.Instant::from).toEpochMilli()
        } catch (_: Exception) {
            // Некоторые серверы присылают несогласованный день недели — пробуем без него.
            val noWeekday = withoutWeekday.replace(Regex("^[A-Za-z]{3}\\s+"), "")
            legacy.parse(noWeekday, java.time.Instant::from).toEpochMilli()
        }
    }.getOrNull()

    companion object {
        fun parseCookieMap(header: String): LinkedHashMap<String, String> {
            val map = linkedMapOf<String, String>()
            header.split(";").forEach { part ->
                val piece = part.trim()
                val eq = piece.indexOf('=')
                if (eq > 0) {
                    val name = piece.substring(0, eq).trim()
                    val value = piece.substring(eq + 1).trim()
                    if (name.isNotBlank()) map[name] = value
                }
            }
            return map
        }
    }
}
