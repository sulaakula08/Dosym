package kz.dosym.ui.document

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kz.dosym.data.DosymRepository
import kz.dosym.data.remote.DocumentResponse

data class DocumentUiState(
    val loading: Boolean = false,
    val result: DocumentResponse? = null,
    val error: String? = null,
)

class DocumentViewModel(private val repo: DosymRepository) : ViewModel() {
    private val _state = MutableStateFlow(DocumentUiState())
    val state: StateFlow<DocumentUiState> = _state.asStateFlow()

    fun analyze(base64: String, mime: String) {
        if (_state.value.loading) return
        _state.value = DocumentUiState(loading = true)
        viewModelScope.launch {
            runCatching { repo.explainDocument(base64, mime) }
                .onSuccess { _state.value = DocumentUiState(result = it) }
                .onFailure { _state.value = DocumentUiState(error = it.message) }
        }
    }
}
