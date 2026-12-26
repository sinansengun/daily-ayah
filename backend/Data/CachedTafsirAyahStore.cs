using DailyAyah.Api.Models;
using Microsoft.Extensions.Caching.Memory;

namespace DailyAyah.Api.Data;

public sealed class CachedTafsirAyahStore(ITafsirAyahStore inner, IMemoryCache cache) : ITafsirAyahStore
{
    private static readonly MemoryCacheEntryOptions CacheOptions = new()
    {
        AbsoluteExpirationRelativeToNow = TimeSpan.FromHours(12),
        SlidingExpiration = TimeSpan.FromHours(1)
    };

    public async Task<TafsirAyahResponse?> GetAsync(int surahNumber, int ayahNumber, CancellationToken cancellationToken = default)
    {
        var cacheKey = $"tafsir:{surahNumber}:{ayahNumber}";
        if (cache.TryGetValue(cacheKey, out TafsirAyahResponse? cached))
        {
            return cached;
        }

        var tafsir = await inner.GetAsync(surahNumber, ayahNumber, cancellationToken);
        if (tafsir is not null)
        {
            cache.Set(cacheKey, tafsir, CacheOptions);
        }

        return tafsir;
    }

    public async Task<IReadOnlyList<SurahSummaryResponse>> GetSurahsAsync(CancellationToken cancellationToken = default)
    {
        const string cacheKey = "surahs";
        if (cache.TryGetValue(cacheKey, out IReadOnlyList<SurahSummaryResponse>? cached) && cached is not null)
        {
            return cached;
        }

        var surahs = await inner.GetSurahsAsync(cancellationToken);
        if (surahs.Count > 0)
        {
            cache.Set(cacheKey, surahs, CacheOptions);
        }

        return surahs;
    }

    public async Task<SurahDetailResponse?> GetSurahAsync(int surahNumber, CancellationToken cancellationToken = default)
    {
        var cacheKey = $"surah:{surahNumber}";
        if (cache.TryGetValue(cacheKey, out SurahDetailResponse? cached))
        {
            return cached;
        }

        var surah = await inner.GetSurahAsync(surahNumber, cancellationToken);
        if (surah is not null)
        {
            cache.Set(cacheKey, surah, CacheOptions);
        }

        return surah;
    }
}
