package com.cufica.dailyayah.data

import android.content.Context
import com.cufica.dailyayah.data.local.DailyAyahDao
import com.cufica.dailyayah.data.local.SurahCacheEntity
import com.cufica.dailyayah.data.model.LastReadAyah
import com.cufica.dailyayah.data.model.SurahDetail
import com.cufica.dailyayah.data.model.SurahListResponse
import com.cufica.dailyayah.data.model.SurahSummary
import com.cufica.dailyayah.data.remote.DailyAyahClient
import com.cufica.dailyayah.data.remote.NetworkResult
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

@Singleton
class QuranRepository @Inject constructor(
    private val client: DailyAyahClient,
    private val dao: DailyAyahDao,
    private val json: Json,
    @ApplicationContext context: Context
) {
    private val preferences = context.getSharedPreferences("quran_reading", Context.MODE_PRIVATE)
    private val mutableLastRead = MutableStateFlow(readLastRead())
    val lastRead = mutableLastRead.asStateFlow()

    suspend fun loadSurahs(): List<SurahSummary>? =
        load("surahs", SurahListResponse.serializer()) { client.fetchSurahs() }?.items

    suspend fun loadSurah(surahNumber: Int): SurahDetail? =
        load("surah-$surahNumber", SurahDetail.serializer()) { client.fetchSurah(surahNumber) }

    fun saveLastRead(ayah: LastReadAyah) {
        if (ayah == mutableLastRead.value) return
        preferences.edit()
            .putInt("surah_number", ayah.surahNumber)
            .putString("surah_name", ayah.surahName)
            .putInt("ayah_number", ayah.ayahNumber)
            .apply()
        mutableLastRead.value = ayah
    }

    private fun readLastRead(): LastReadAyah? {
        val surahName = preferences.getString("surah_name", null) ?: return null
        return LastReadAyah(preferences.getInt("surah_number", 1), surahName, preferences.getInt("ayah_number", 1))
    }

    private suspend fun <T> load(
        key: String,
        serializer: KSerializer<T>,
        fetch: suspend () -> NetworkResult<T>
    ): T? {
        val entity = dao.surahCache(key)
        val cached = entity?.let { runCatching { json.decodeFromString(serializer, it.json) }.getOrNull() }
        val now = System.currentTimeMillis()
        if (cached != null && now - entity.fetchedAtMillis < CACHE_MILLIS) return cached

        return when (val result = fetch()) {
            is NetworkResult.Success -> result.value.also {
                dao.upsertSurahCache(SurahCacheEntity(key, json.encodeToString(serializer, it), now))
            }
            else -> cached
        }
    }

    private companion object {
        const val CACHE_MILLIS = 30L * 24 * 60 * 60 * 1000
    }
}
