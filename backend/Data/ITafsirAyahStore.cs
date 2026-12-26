using DailyAyah.Api.Models;

namespace DailyAyah.Api.Data;

public interface ITafsirAyahStore
{
    Task<TafsirAyahResponse?> GetAsync(int surahNumber, int ayahNumber, CancellationToken cancellationToken = default);
    Task<IReadOnlyList<SurahSummaryResponse>> GetSurahsAsync(CancellationToken cancellationToken = default);
    Task<SurahDetailResponse?> GetSurahAsync(int surahNumber, CancellationToken cancellationToken = default);
}