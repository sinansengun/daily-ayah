package com.cufica.dailyayah.ui.quran

import com.cufica.dailyayah.data.model.AyahText

data class AyahGroup(val firstAyah: Int, val lastAyah: Int, val mealText: String) {
    val label: String
        get() = if (firstAyah == lastAyah) "$firstAyah" else "$firstAyah-$lastAyah"
}

/** The meal translates some consecutive ayahs together and repeats that text for each of them. */
fun List<AyahText>.groupBySharedMeal(): List<AyahGroup> {
    val groups = mutableListOf<AyahGroup>()
    forEachIndexed { index, ayah ->
        val previous = getOrNull(index - 1)
        val sharesMeal = previous != null &&
            previous.mealText == ayah.mealText &&
            previous.arabicText != ayah.arabicText
        if (sharesMeal) {
            groups[groups.lastIndex] = groups.last().copy(lastAyah = ayah.ayahNumber)
        } else {
            groups += AyahGroup(ayah.ayahNumber, ayah.ayahNumber, ayah.mealText)
        }
    }
    return groups
}

fun List<AyahGroup>.indexOfAyah(ayahNumber: Int): Int =
    indexOfFirst { ayahNumber in it.firstAyah..it.lastAyah }.coerceAtLeast(0)
