package ru.bars33.diary.data

private val URL_REGEX = Regex("(?i)\\bhttps?://[^\\s<>\"']+")
private val TRAILING = charArrayOf('.', ',', ';', ':', ')', ']', '}', '»', '”')

/** Ссылки из текста (тема, домашнее задание, комментарий). */
fun extractUrls(text: String): List<String> =
    URL_REGEX.findAll(text)
        .map { it.value.trimEnd(*TRAILING) }
        .filter { it.length > "https://".length }
        .distinct()
        .toList()
