package com.cufica.dailyayah.ui.quran

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cufica.dailyayah.data.model.AyahText
import com.cufica.dailyayah.data.model.SurahDetail
import com.cufica.dailyayah.ui.components.ArabicText
import com.cufica.dailyayah.ui.components.DailyAyahBackground
import com.cufica.dailyayah.ui.components.DetailTopBar
import com.cufica.dailyayah.ui.components.ErrorState
import com.cufica.dailyayah.ui.components.LoadingState
import com.cufica.dailyayah.ui.components.PreviousNextBar
import com.cufica.dailyayah.ui.components.QuranTextSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private const val LAST_READ_DELAY_MILLIS = 500L

@Composable
fun SurahReaderRoute(
    onBack: () -> Unit,
    onOpenTafsir: (surahNumber: Int, ayahNumber: Int) -> Unit,
    viewModel: SurahReaderViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SurahReaderScreen(
        uiState = uiState,
        onBack = onBack,
        onRetry = viewModel::load,
        onOpenSurah = viewModel::openSurah,
        onOpenTafsir = onOpenTafsir,
        onAyahVisible = viewModel::onAyahVisible
    )
}

@Composable
internal fun SurahReaderScreen(
    uiState: SurahReaderUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenSurah: (Int) -> Unit,
    onOpenTafsir: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onAyahVisible: (SurahDetail, Int) -> Unit
) {
    // The header is item 0, so an ayah's list index equals its number.
    val listState = key(uiState.surahNumber) {
        rememberLazyListState(uiState.initialAyahNumber.takeIf { it > 1 } ?: 0)
    }
    val scope = rememberCoroutineScope()
    var goToAyahVisible by rememberSaveable { mutableStateOf(false) }
    val surah = uiState.surah

    DailyAyahBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            DetailTopBar(
                title = surah?.let { "${it.name} Suresi" } ?: "Sure",
                onBack = onBack,
                actions = {
                    if (surah != null) TextButton(onClick = { goToAyahVisible = true }) { Text("Ayete git") }
                }
            )
            Column(modifier = Modifier.weight(1f)) {
                when {
                    uiState.isLoading -> LoadingState("Sure hazırlanıyor")
                    surah == null -> ErrorState("Sure alınamadı. Lütfen tekrar deneyin.", onRetry)
                    else -> SurahContent(surah, listState, onOpenTafsir, onAyahVisible)
                }
            }
            PreviousNextBar(
                previousLabel = "Önceki sure",
                nextLabel = "Sonraki sure",
                onPrevious = { onOpenSurah(uiState.surahNumber - 1) }.takeIf { uiState.surahNumber > 1 },
                onNext = { onOpenSurah(uiState.surahNumber + 1) }
                    .takeIf { uiState.surahNumber < SurahReaderViewModel.SURAH_COUNT }
            )
        }
    }

    if (goToAyahVisible && surah != null) {
        GoToAyahDialog(
            ayahCount = surah.ayahs.size,
            onDismiss = { goToAyahVisible = false },
            onConfirm = { ayahNumber ->
                goToAyahVisible = false
                scope.launch { listState.scrollToItem(ayahNumber) }
            }
        )
    }
}

@Composable
private fun SurahContent(
    surah: SurahDetail,
    listState: LazyListState,
    onOpenTafsir: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onAyahVisible: (SurahDetail, Int) -> Unit
) {
    LaunchedEffect(surah, listState) {
        snapshotFlow { listState.firstVisibleItemIndex.coerceIn(1, surah.ayahs.size) }
            .collectLatest { ayahNumber ->
                delay(LAST_READ_DELAY_MILLIS)
                onAyahVisible(surah, ayahNumber)
            }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item(key = "header") { SurahHeader(surah) }
        items(surah.ayahs, key = { it.ayahNumber }) { ayah ->
            AyahRow(ayah) { onOpenTafsir(surah.surahNumber, ayah.ayahNumber) }
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
        item(key = "source") { QuranTextSource(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) }
    }
}

@Composable
private fun SurahHeader(surah: SurahDetail) {
    var aboutExpanded by rememberSaveable(surah.surahNumber) { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            listOfNotNull(
                "${surah.surahNumber}. sure",
                "${surah.totalAyahCount} ayet",
                surah.nuzulOrder?.let { "nüzul sırası $it" }
            ).joinToString(" · "),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary
        )
        surah.aboutText?.takeIf(String::isNotBlank)?.let { about ->
            TextButton(onClick = { aboutExpanded = !aboutExpanded }, contentPadding = PaddingValues(0.dp)) {
                Text(if (aboutExpanded) "Sure bilgisini gizle" else "Sure hakkında")
            }
            if (aboutExpanded) Text(about, style = MaterialTheme.typography.bodyMedium)
        }
        surah.basmala?.let {
            ArabicText(it, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun AyahRow(ayah: AyahText, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Tefsiri aç", onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "${ayah.ayahNumber}. ayet",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Text("Tefsir", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        ArabicText(ayah.arabicText, modifier = Modifier.fillMaxWidth())
        Text(ayah.mealText, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun GoToAyahDialog(ayahCount: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var input by remember { mutableStateOf("") }
    val ayahNumber = input.toIntOrNull()?.takeIf { it in 1..ayahCount }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ayete git") },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { value -> input = value.filter(Char::isDigit).take(3) },
                label = { Text("1-$ayahCount") },
                isError = input.isNotEmpty() && ayahNumber == null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { ayahNumber?.let(onConfirm) })
            )
        },
        confirmButton = {
            TextButton(onClick = { ayahNumber?.let(onConfirm) }, enabled = ayahNumber != null) { Text("Git") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}
