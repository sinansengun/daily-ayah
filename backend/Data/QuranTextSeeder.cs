using System.Reflection;
using Npgsql;

namespace DailyAyah.Api.Data;

/// <summary>
/// Fills quran_ayahs with the Arabic text (Tanzil) and Turkish meal (Elmalılı) of every ayah from embedded files.
/// tafsir_ayahs used to hold its own copy of both, which repeated the first ayah's text for every ayah of a
/// grouped tafsir page. Those columns are dropped once quran_ayahs is complete.
/// </summary>
public sealed class QuranTextSeeder(DailyAyahDatabaseOptions options, ILogger<QuranTextSeeder> logger)
{
    private const int AyahCount = 6236;
    private const int BasmalaWordCount = 4;

    public async Task SeedAsync(CancellationToken cancellationToken = default)
    {
        if (!options.IsConfigured)
        {
            return;
        }

        await using var connection = new NpgsqlConnection(options.ConnectionString);
        await connection.OpenAsync(cancellationToken);

        await using (var create = connection.CreateCommand())
        {
            create.CommandText = """
                CREATE TABLE IF NOT EXISTS quran_ayahs (
                    surah_number integer NOT NULL,
                    ayah_number integer NOT NULL,
                    basmala text NULL,
                    arabic_text text NOT NULL,
                    meal_text text NOT NULL,
                    PRIMARY KEY (surah_number, ayah_number)
                );
                """;
            await create.ExecuteNonQueryAsync(cancellationToken);
        }

        if (await CountAyahsAsync(connection, cancellationToken) < AyahCount)
        {
            await InsertMissingAyahsAsync(connection, cancellationToken);
        }

        var ayahCount = await CountAyahsAsync(connection, cancellationToken);
        if (ayahCount != AyahCount)
        {
            throw new InvalidOperationException($"Expected {AyahCount} rows in quran_ayahs, but found {ayahCount}.");
        }

        await using var drop = connection.CreateCommand();
        drop.CommandText = """
            ALTER TABLE IF EXISTS tafsir_ayahs
                DROP COLUMN IF EXISTS arabic_text,
                DROP COLUMN IF EXISTS meal_text;
            """;
        await drop.ExecuteNonQueryAsync(cancellationToken);
    }

    private static async Task<long> CountAyahsAsync(NpgsqlConnection connection, CancellationToken cancellationToken)
    {
        await using var count = connection.CreateCommand();
        count.CommandText = "SELECT count(*) FROM quran_ayahs;";
        return (long)(await count.ExecuteScalarAsync(cancellationToken))!;
    }

    private async Task InsertMissingAyahsAsync(NpgsqlConnection connection, CancellationToken cancellationToken)
    {
        var ayahs = LoadAyahs();
        await using var insert = connection.CreateCommand();
        insert.CommandText = """
            INSERT INTO quran_ayahs (surah_number, ayah_number, basmala, arabic_text, meal_text)
            SELECT * FROM unnest(@surahs, @ayahs, @basmalas, @arabic, @meals)
            ON CONFLICT (surah_number, ayah_number) DO NOTHING;
            """;
        insert.Parameters.AddWithValue("surahs", ayahs.Select(ayah => ayah.SurahNumber).ToArray());
        insert.Parameters.AddWithValue("ayahs", ayahs.Select(ayah => ayah.AyahNumber).ToArray());
        insert.Parameters.AddWithValue("basmalas", ayahs.Select(ayah => ayah.Basmala).ToArray());
        insert.Parameters.AddWithValue("arabic", ayahs.Select(ayah => ayah.ArabicText).ToArray());
        insert.Parameters.AddWithValue("meals", ayahs.Select(ayah => ayah.MealText).ToArray());
        var inserted = await insert.ExecuteNonQueryAsync(cancellationToken);
        logger.LogInformation("Inserted {Count} ayahs into quran_ayahs.", inserted);
    }

    private static List<QuranAyahEntity> LoadAyahs()
    {
        var meals = ReadAyahs("tr.yazir.txt").ToDictionary(ayah => (ayah.Surah, ayah.Ayah), ayah => ayah.Text);
        var ayahs = ReadAyahs("quran-uthmani.txt").Select(ayah =>
        {
            var (basmala, arabicText) = ayah.Ayah == 1 && HasBasmalaPrefix(ayah.Surah)
                ? SplitBasmala(ayah.Text)
                : (null, ayah.Text);
            return new QuranAyahEntity
            {
                SurahNumber = ayah.Surah,
                AyahNumber = ayah.Ayah,
                Basmala = basmala,
                ArabicText = arabicText,
                MealText = meals[(ayah.Surah, ayah.Ayah)]
            };
        }).ToList();

        return ayahs.Count == AyahCount
            ? ayahs
            : throw new InvalidOperationException($"Expected {AyahCount} ayahs in the embedded Quran text, but loaded {ayahs.Count}.");
    }

    // In Fatiha the basmala is the first ayah itself, and Tevbe has none.
    private static bool HasBasmalaPrefix(int surahNumber) => surahNumber is not (1 or 9);

    private static (string? Basmala, string AyahText) SplitBasmala(string text)
    {
        var words = text.Split(' ', BasmalaWordCount + 1);
        return (string.Join(' ', words[..BasmalaWordCount]), words[BasmalaWordCount]);
    }

    private static IEnumerable<(int Surah, int Ayah, string Text)> ReadAyahs(string fileName)
    {
        using var stream = Assembly.GetExecutingAssembly().GetManifestResourceStream($"Quran.{fileName}")
            ?? throw new InvalidOperationException($"Embedded Quran text '{fileName}' not found.");
        using var reader = new StreamReader(stream);

        while (reader.ReadLine() is { } line)
        {
            if (line.Length == 0 || line[0] == '#')
            {
                continue;
            }

            var parts = line.Split('|', 3);
            yield return (int.Parse(parts[0]), int.Parse(parts[1]), parts[2].Trim());
        }
    }
}
