package com.cufica.dailyayah.data

import android.content.Context
import com.cufica.dailyayah.data.model.PrayerTimes
import com.cufica.dailyayah.data.remote.DailyAyahApi
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import java.text.Normalizer
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Singleton
class PrayerTimesRepository @Inject constructor(
    private val api: DailyAyahApi,
    @ApplicationContext context: Context
) {
    private val preferences = context.getSharedPreferences("prayer_times_cache", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun load(city: String, forceRefresh: Boolean = false): PrayerTimes? {
        val cached = loadCached(city)
        if (!forceRefresh && cached?.date == today()) {
            return cached
        }

        val remote = runCatching {
            api.fetchPrayerTimes(city).takeIf { it.isSuccessful }?.body()
        }.getOrNull()
        if (remote != null) {
            preferences.edit().putString(city, json.encodeToString(remote)).apply()
            return remote
        }

        return cached
    }

    fun loadCached(city: String): PrayerTimes? = preferences.getString(city, null)?.let { cached ->
        runCatching { json.decodeFromString<PrayerTimes>(cached) }
            .getOrNull()
            ?.takeIf { isCachedCityValidForRequest(it.city, city) }
    }

    suspend fun cities(): List<String> = runCatching {
        api.fetchPrayerTimesCities().takeIf { it.isSuccessful }?.body()?.items.orEmpty()
    }.getOrDefault(DefaultCities)

    companion object {
        val DefaultCities = listOf("Istanbul", "Ankara", "Izmir", "Bursa", "Antalya")
        private val MerkezSuffix = Regex("\\s+merkez$", RegexOption.IGNORE_CASE)

        private fun today(): String = LocalDate.now(ZoneId.of("Europe/Istanbul")).toString()

        private fun isCachedCityValidForRequest(cachedCity: String, requestedCity: String): Boolean {
            val requested = requestedCity.trim()
            val cityWithoutMerkez = requested.replace(MerkezSuffix, "")
            return cityWithoutMerkez == requested ||
                normalizeCity(cachedCity) == normalizeCity(cityWithoutMerkez)
        }

        private fun normalizeCity(city: String): String = Normalizer
            .normalize(city, Normalizer.Form.NFD)
            .replace("\\p{Mn}+".toRegex(), "")
            .replace('ı', 'i')
            .lowercase(Locale.ROOT)
    }
}