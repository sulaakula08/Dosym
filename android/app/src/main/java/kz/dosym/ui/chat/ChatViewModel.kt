package kz.dosym.ui.chat

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.dosym.data.AgentExecutor
import kz.dosym.data.DosymRepository
import kz.dosym.data.remote.ChatMessage

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    /** Titles of reminders Досым just created — shown as a confirmation chip. */
    val performed: List<String> = emptyList(),
)

class ChatViewModel(
    private val repo: DosymRepository,
    appContext: Context,
) : ViewModel() {

    private val executor = AgentExecutor(appContext, repo)

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    val language: StateFlow<String> =
        repo.language.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "ru")

    /**
     * Sends a turn to the agent and carries out whatever it decided to do.
     * The reply is only shown after the actions run, so "напомню завтра в 9"
     * is never displayed unless the reminder really exists.
     */
    fun send(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || _state.value.loading) return
        val history = _state.value.messages + ChatMessage("user", clean)
        _state.value = _state.value.copy(
            messages = history,
            loading = true,
            error = null,
            performed = emptyList(),
        )

        viewModelScope.launch {
            runCatching {
                val response = repo.agent(history)
                val done = executor.execute(response.actions)
                response.reply to done
            }
                .onSuccess { (reply, done) ->
                    _state.value = _state.value.copy(
                        messages = _state.value.messages + ChatMessage("model", reply),
                        loading = false,
                        performed = done,
                    )
                }
                .onFailure {
                    _state.value = _state.value.copy(loading = false, error = it.message)
                }
        }
    }
}
