package com.cufica.dailyayah.ui.quran

import com.cufica.dailyayah.data.model.SurahSummary
import java.text.Normalizer
import java.util.Locale

fun List<SurahSummary>.search(query: String): List<SurahSummary> {
    val normalizedQuery = normalize(query)
    if (normalizedQuery.isEmpty()) return this
    return filter {
        normalize(it.name).contains(normalizedQuery) || it.surahNumber.toString().startsWith(normalizedQuery)
    }
}

private fun normalize(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFD)
    .replace('ı', 'i')
    .filter(Char::isLetterOrDigit)
    .lowercase(Locale.ROOT)
