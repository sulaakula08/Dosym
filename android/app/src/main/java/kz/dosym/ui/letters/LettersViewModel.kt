package kz.dosym.ui.letters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kz.dosym.data.DosymRepository

data class LettersUiState(
    val loading: Boolean = false,
    val text: String? = null,
    val error: String? = null,
)

class LettersViewModel(private val repo: DosymRepository) : ViewModel() {
    private val _state = MutableStateFlow(LettersUiState())
    val state: StateFlow<LettersUiState> = _state.asStateFlow()

    fun generate(kind: String, details: String) {
        if (details.isBlank() || _state.value.loading) return
        _state.value = LettersUiState(loading = true)
        viewModelScope.launch {
            runCatching { repo.generateLetter(kind.trim(), details.trim(), "formal") }
                .onSuccess { _state.value = LettersUiState(text = it) }
                .onFailure { _state.value = LettersUiState(error = it.message) }
        }
    }
}
