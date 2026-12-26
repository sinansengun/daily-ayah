package com.cufica.dailyayah.ui.quran

import com.cufica.dailyayah.data.model.AyahText
import org.junit.Assert.assertEquals
import org.junit.Test

class AyahGroupTest {
    private val groups = listOf(
        AyahText(1, "a", "x"),
        AyahText(2, "b", "shared"),
        AyahText(3, "c", "shared"),
        AyahText(4, "d", "shared"),
        AyahText(5, "e", "x")
    ).groupBySharedMeal()

    @Test
    fun mergesOnlyConsecutiveAyahsWithTheSameMeal() {
        assertEquals(listOf("1", "2-4", "5"), groups.map { it.label })
    }

    @Test
    fun keepsAyahsThatAreRepeatedInTheArabicText() {
        val repeated = listOf(AyahText(1, "a", "x"), AyahText(2, "a", "x"))
        assertEquals(listOf("1", "2"), repeated.groupBySharedMeal().map { it.label })
    }

    @Test
    fun findsTheGroupContainingAnAyah() {
        assertEquals(listOf(0, 1, 1, 1, 2), (1..5).map(groups::indexOfAyah))
    }
}
