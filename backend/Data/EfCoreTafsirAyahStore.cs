using DailyAyah.Api.Models;
using Microsoft.EntityFrameworkCore;

namespace DailyAyah.Api.Data;

public sealed class EfCoreTafsirAyahStore(DailyAyahDbContext dbContext) : ITafsirAyahStore
{
    public async Task<TafsirAyahResponse?> GetAsync(int surahNumber, int ayahNumber, CancellationToken cancellationToken = default)
    {
        return await (
            from ayah in dbContext.TafsirAyahs.AsNoTracking()
            join text in dbContext.QuranAyahs.AsNoTracking()
                on new { ayah.SurahNumber, ayah.AyahNumber } equals new { text.SurahNumber, text.AyahNumber }
            join surah in dbContext.TafsirSurahs.AsNoTracking()
                on ayah.SurahNumber equals surah.SurahNumber into surahGroup
            from surah in surahGroup.DefaultIfEmpty()
            where ayah.SurahNumber == surahNumber && ayah.AyahNumber == ayahNumber
            select new TafsirAyahResponse(
                ayah.SurahNumber,
                surah == null ? ayah.SurahName : surah.Name,
                surah == null ? 0 : surah.TotalAyahCount,
                surah == null ? null : surah.MushafOrder,
                surah == null ? null : surah.NuzulOrder,
                surah == null ? null : surah.AboutText,
                ayah.AyahNumber,
                ayah.AyahRangeStart,
                ayah.AyahRangeEnd,
                text.ArabicText,
                text.MealText,
                ayah.TafsirText,
                ayah.SourceReference,
                ayah.SourceUrl))
            .FirstOrDefaultAsync(cancellationToken);
    }

    public async Task<IReadOnlyList<SurahSummaryResponse>> GetSurahsAsync(CancellationToken cancellationToken = default)
    {
        return await dbContext.TafsirSurahs.AsNoTracking()
            .OrderBy(surah => surah.SurahNumber)
            .Select(surah => new SurahSummaryResponse(surah.SurahNumber, surah.Name, surah.TotalAyahCount, surah.NuzulOrder))
            .ToListAsync(cancellationToken);
    }

    public async Task<SurahDetailResponse?> GetSurahAsync(int surahNumber, CancellationToken cancellationToken = default)
    {
        var ayahs = await dbContext.QuranAyahs.AsNoTracking()
            .Where(ayah => ayah.SurahNumber == surahNumber)
            .OrderBy(ayah => ayah.AyahNumber)
            .ToListAsync(cancellationToken);
        var surah = await dbContext.TafsirSurahs.AsNoTracking()
            .FirstOrDefaultAsync(surah => surah.SurahNumber == surahNumber, cancellationToken);
        if (surah is null || ayahs.Count == 0)
        {
            return null;
        }

        return new SurahDetailResponse(
            surah.SurahNumber,
            surah.Name,
            ayahs.Count,
            surah.NuzulOrder,
            surah.AboutText,
            ayahs[0].Basmala,
            ayahs.Select(ayah => new AyahTextResponse(ayah.AyahNumber, ayah.ArabicText, ayah.MealText)).ToList());
    }
}
