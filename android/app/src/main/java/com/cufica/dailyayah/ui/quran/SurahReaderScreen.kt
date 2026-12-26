package com.cufica.dailyayah.ui.quran

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cufica.dailyayah.data.model.SurahDetail
import com.cufica.dailyayah.ui.components.DailyAyahBackground
import com.cufica.dailyayah.ui.components.DetailTopBar
import com.cufica.dailyayah.ui.components.ErrorState
import com.cufica.dailyayah.ui.components.LoadingState
import com.cufica.dailyayah.ui.components.PreviousNextBar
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
                    else -> key(surah.surahNumber) {
                        SurahContent(
                            surah = surah,
                            initialAyahNumber = uiState.initialAyahNumber,
                            goToAyahVisible = goToAyahVisible,
                            onGoToAyahDismiss = { goToAyahVisible = false },
                            onOpenTafsir = onOpenTafsir,
                            onAyahVisible = onAyahVisible
                        )
                    }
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
}

@Composable
private fun SurahContent(
    surah: SurahDetail,
    initialAyahNumber: Int,
    goToAyahVisible: Boolean,
    onGoToAyahDismiss: () -> Unit,
    onOpenTafsir: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onAyahVisible: (SurahDetail, Int) -> Unit
) {
    val groups = remember(surah) { surah.ayahs.groupBySharedMeal() }
    // Item 0 is the header, so the groups start at item 1.
    val listState = rememberLazyListState(
        if (initialAyahNumber > 1) groups.indexOfAyah(initialAyahNumber) + 1 else 0
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(groups, listState) {
        snapshotFlow { (listState.firstVisibleItemIndex - 1).coerceIn(groups.indices) }
            .collectLatest { groupIndex ->
                delay(LAST_READ_DELAY_MILLIS)
                onAyahVisible(surah, groups[groupIndex].firstAyah)
            }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item(key = "header") { SurahHeader(surah) }
        items(groups, key = { it.firstAyah }) { group ->
            AyahRow(group) { onOpenTafsir(surah.surahNumber, group.firstAyah) }
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
        item(key = "source") {
            Text(
                "Meal: Elmalılı Hamdi Yazır",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (goToAyahVisible) {
        GoToAyahDialog(
            ayahCount = surah.ayahs.size,
            onDismiss = onGoToAyahDismiss,
            onConfirm = { ayahNumber ->
                onGoToAyahDismiss()
                scope.launch { listState.scrollToItem(groups.indexOfAyah(ayahNumber) + 1) }
            }
        )
    }
}

@Composable
private fun SurahHeader(surah: SurahDetail) {
    var aboutExpanded by rememberSaveable(surah.surahNumber) { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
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
        Text(
            "Arapça metin ve tefsir için ayete dokun.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AyahRow(group: AyahGroup, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Tefsiri aç", onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            group.label,
            modifier = Modifier.widthIn(min = 24.dp).alignByBaseline(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary
        )
        Text(
            group.mealText,
            modifier = Modifier.weight(1f).alignByBaseline(),
            style = MaterialTheme.typography.bodyLarge
        )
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
