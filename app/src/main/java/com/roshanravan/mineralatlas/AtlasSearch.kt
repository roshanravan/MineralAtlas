package com.roshanravan.mineralatlas

private val searchWord = Regex("[\\p{L}\\p{N}]+")

internal fun prefixQuery(text: String): String? {
    val words = searchWord.findAll(text.take(160)).take(12).map { "\"${it.value}*\"" }.toList()
    return words.takeIf { it.isNotEmpty() }?.joinToString(" AND ")
}
