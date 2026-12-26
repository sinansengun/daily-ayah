package com.cufica.dailyayah.ui.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cufica.dailyayah.data.QuranRepository
import com.cufica.dailyayah.data.model.SurahSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SurahListUiState(
    val isLoading: Boolean = true,
    val surahs: List<SurahSummary> = emptyList()
)

@HiltViewModel
class SurahListViewModel @Inject constructor(
    private val repository: QuranRepository
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(SurahListUiState())
    val uiState = mutableUiState.asStateFlow()
    val lastRead = repository.lastRead

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            mutableUiState.value = SurahListUiState(isLoading = true)
            mutableUiState.value = SurahListUiState(
                isLoading = false,
                surahs = repository.loadSurahs().orEmpty()
            )
        }
    }
}
