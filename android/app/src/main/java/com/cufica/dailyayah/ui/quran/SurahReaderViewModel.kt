package com.cufica.dailyayah.ui.quran

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cufica.dailyayah.data.QuranRepository
import com.cufica.dailyayah.data.model.LastReadAyah
import com.cufica.dailyayah.data.model.SurahDetail
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SurahReaderUiState(
    val surahNumber: Int,
    val initialAyahNumber: Int,
    val isLoading: Boolean = true,
    val surah: SurahDetail? = null
)

@HiltViewModel
class SurahReaderViewModel @Inject constructor(
    private val repository: QuranRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(
        SurahReaderUiState(
            surahNumber = savedStateHandle[SURAH_ARG] ?: 1,
            initialAyahNumber = savedStateHandle[AYAH_ARG] ?: 1
        )
    )
    val uiState = mutableUiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        load()
    }

    fun openSurah(surahNumber: Int) {
        if (surahNumber !in 1..SURAH_COUNT) return
        savedStateHandle[SURAH_ARG] = surahNumber
        savedStateHandle[AYAH_ARG] = 1
        mutableUiState.value = SurahReaderUiState(surahNumber = surahNumber, initialAyahNumber = 1)
        load()
    }

    fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            mutableUiState.value = mutableUiState.value.copy(isLoading = true)
            val surah = repository.loadSurah(mutableUiState.value.surahNumber)
            mutableUiState.value = mutableUiState.value.copy(isLoading = false, surah = surah)
        }
    }

    fun onAyahVisible(surah: SurahDetail, ayahNumber: Int) {
        repository.saveLastRead(LastReadAyah(surah.surahNumber, surah.name, ayahNumber))
    }

    companion object {
        const val SURAH_ARG = "surahNumber"
        const val AYAH_ARG = "ayahNumber"
        const val SURAH_COUNT = 114
    }
}
