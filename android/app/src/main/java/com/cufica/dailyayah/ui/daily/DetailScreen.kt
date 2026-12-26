package com.cufica.dailyayah.ui.daily

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.cufica.dailyayah.data.model.TafsirAyah
import dagger.hilt.android.EntryPointAccessors
import androidx.compose.ui.platform.LocalContext
import com.cufica.dailyayah.di.RepositoryEntryPoint
import com.cufica.dailyayah.ui.components.ArabicText
import com.cufica.dailyayah.ui.components.DailyAyahBackground
import com.cufica.dailyayah.ui.components.DetailTopBar
import com.cufica.dailyayah.ui.components.LoadingState
import com.cufica.dailyayah.ui.components.PreviousNextBar
import com.cufica.dailyayah.ui.components.QuranTextSource
import com.cufica.dailyayah.ui.components.SectionHeading

@Composable
fun DetailScreen(destination: DetailDestination, onBack: () -> Unit, onReadSurah: ((Int) -> Unit)? = null) {
    val context = LocalContext.current
    val repository = remember {
        EntryPointAccessors.fromApplication(context.applicationContext, RepositoryEntryPoint::class.java).repository()
    }
    val route = when (destination) {
        is DetailDestination.Tafsir -> destination.route
        is DetailDestination.Surah -> destination.route
    }
    var ayahNumber by rememberSaveable(route) { mutableIntStateOf(route.ayahNumber) }
    var totalAyahCount by rememberSaveable(route) { mutableStateOf<Int?>(null) }
    var tafsir by remember(route) { mutableStateOf<TafsirAyah?>(null) }
    var loading by remember(route) { mutableStateOf(true) }
    LaunchedEffect(route, ayahNumber) {
        loading = true
        tafsir = repository.loadTafsir(route.surahNumber, ayahNumber)
        tafsir?.let { totalAyahCount = it.totalAyahCount }
        loading = false
    }

    DailyAyahBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            DetailTopBar(
                title = if (destination is DetailDestination.Tafsir) "Ayet Tefsiri" else "Sure Bilgisi",
                onBack = onBack
            )
            Column(modifier = Modifier.weight(1f)) {
                when {
                    loading -> LoadingState("İçerik hazırlanıyor")
                    tafsir == null -> Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Bu içerik henüz hazır değil.", style = MaterialTheme.typography.bodyLarge)
                    }
                    else -> DetailContent(destination, tafsir!!, onReadSurah)
                }
            }
            if (destination is DetailDestination.Tafsir) {
                PreviousNextBar(
                    previousLabel = "Önceki ayet",
                    nextLabel = "Sonraki ayet",
                    onPrevious = { ayahNumber = (ayahNumber - 1).coerceAtLeast(1) }.takeIf { ayahNumber > 1 },
                    onNext = { ayahNumber = (ayahNumber + 1).coerceAtMost(totalAyahCount ?: Int.MAX_VALUE) }.takeIf { totalAyahCount?.let { ayahNumber < it } ?: true }
                )
            }
        }
    }
}

@Composable
private fun DetailContent(destination: DetailDestination, tafsir: TafsirAyah, onReadSurah: ((Int) -> Unit)?) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                if (destination is DetailDestination.Tafsir) "AYETİ ANLAMAK" else "SUREYE YAKINDAN BAKIŞ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Text("${tafsir.surahName} Suresi", style = MaterialTheme.typography.headlineLarge)
            if (destination is DetailDestination.Tafsir) {
                Text(
                    "${tafsir.ayahNumber}. Ayet",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
        if (destination is DetailDestination.Surah) {
            SurahMetadata(tafsir)
            onReadSurah?.let { readSurah ->
                FilledTonalButton(onClick = { readSurah(tafsir.surahNumber) }) { Text("Sureyi oku") }
            }
            tafsir.aboutText?.takeIf(String::isNotBlank)?.let {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeading("Sure Hakkında")
                    Text(it, style = MaterialTheme.typography.bodyLarge)
                }
            }
        } else {
            tafsir.arabicText?.takeIf(String::isNotBlank)?.let {
                ArabicText(
                    text = it,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                        .padding(20.dp)
                )
            }
            DetailTextSection("Meal", tafsir.mealText)
            QuranTextSource()
            DetailTextSection(
                if (tafsir.ayahRangeStart != tafsir.ayahRangeEnd) {
                    "Tefsir (${tafsir.ayahRangeStart}-${tafsir.ayahRangeEnd}. ayetler)"
                } else {
                    "Tefsir"
                },
                tafsir.tafsirText
            )
        }
        tafsir.sourceReference?.takeIf(String::isNotBlank)?.let {
            Text(
                text = "Kaynak: $it",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SurahMetadata(tafsir: TafsirAyah) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(18.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        DetailMetric("Ayet", tafsir.totalAyahCount.toString())
        tafsir.mushafOrder?.let { DetailMetric("Mushaf", it.toString()) }
        tafsir.nuzulOrder?.let { DetailMetric("Nüzul", it.toString()) }
    }
}

@Composable
private fun DetailMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
private fun DetailTextSection(title: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeading(title)
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}