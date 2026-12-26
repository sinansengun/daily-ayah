package com.cufica.dailyayah.ui.quran

import com.cufica.dailyayah.data.model.SurahSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class SurahSearchTest {
    private val surahs = listOf(
        SurahSummary(3, "Âl-i İmrân", 200),
        SurahSummary(36, "Yâsîn", 83),
        SurahSummary(75, "Kıyâmet", 40),
        SurahSummary(91, "Şems", 15)
    )

    @Test
    fun ignoresTurkishDiacriticsCaseAndPunctuation() {
        assertEquals(listOf(3), numbers("ali imran"))
        assertEquals(listOf(36), numbers("YASİN"))
        assertEquals(listOf(75), numbers("kiyamet"))
        assertEquals(listOf(91), numbers("sems"))
    }

    @Test
    fun matchesSurahNumberPrefix() {
        assertEquals(listOf(3, 36), numbers("3"))
    }

    @Test
    fun blankQueryReturnsAll() {
        assertEquals(surahs, surahs.search("  "))
    }

    private fun numbers(query: String) = surahs.search(query).map { it.surahNumber }
}
