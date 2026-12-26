package com.cufica.dailyayah.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cufica.dailyayah.data.model.LastReadAyah
import com.cufica.dailyayah.data.model.SurahSummary
import com.cufica.dailyayah.ui.components.DailyAyahBackground
import com.cufica.dailyayah.ui.components.ErrorState
import com.cufica.dailyayah.ui.components.LoadingState
import com.cufica.dailyayah.ui.components.ScreenHeader

@Composable
fun SurahListRoute(
    onOpenSurah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    viewModel: SurahListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lastRead by viewModel.lastRead.collectAsStateWithLifecycle()
    SurahListScreen(uiState, lastRead, onRetry = viewModel::load, onOpenSurah = onOpenSurah)
}

@Composable
internal fun SurahListScreen(
    uiState: SurahListUiState,
    lastRead: LastReadAyah?,
    onRetry: () -> Unit,
    onOpenSurah: (surahNumber: Int, ayahNumber: Int) -> Unit
) {
    DailyAyahBackground {
        when {
            uiState.isLoading -> LoadingState("Sureler hazırlanıyor")
            uiState.surahs.isEmpty() -> ErrorState("Sureler alınamadı. Lütfen tekrar deneyin.", onRetry)
            else -> SurahListContent(uiState.surahs, lastRead, onOpenSurah)
        }
    }
}

@Composable
private fun SurahListContent(
    surahs: List<SurahSummary>,
    lastRead: LastReadAyah?,
    onOpenSurah: (surahNumber: Int, ayahNumber: Int) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(surahs, query) { surahs.search(query) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                ScreenHeader(eyebrow = "Kur'an-ı Kerim", title = "Sureler")
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Sure adı veya numarası") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Aramayı temizle")
                            }
                        }
                    },
                    singleLine = true
                )
                if (lastRead != null && query.isBlank()) {
                    LastReadCard(lastRead) { onOpenSurah(lastRead.surahNumber, lastRead.ayahNumber) }
                }
            }
        }
        if (results.isEmpty()) {
            item(key = "empty") {
                Text(
                    "Aramanızla eşleşen sure bulunamadı.",
                    modifier = Modifier.padding(vertical = 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(results, key = { it.surahNumber }) { surah ->
            SurahRow(surah) { onOpenSurah(surah.surahNumber, 1) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun LastReadCard(lastRead: LastReadAyah, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Bookmark, contentDescription = null)
            Column {
                Text("Kaldığın yerden devam et", style = MaterialTheme.typography.labelMedium)
                Text(
                    "${lastRead.surahName} Suresi, ${lastRead.ayahNumber}. ayet",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun SurahRow(surah: SurahSummary, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                surah.surahNumber.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(surah.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${surah.totalAyahCount} ayet",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
