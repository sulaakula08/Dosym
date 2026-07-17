package kz.dosym.ui.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.dosym.data.DosymRepository
import kz.dosym.data.local.Reminder
import java.time.OffsetDateTime

data class RemindersUiState(val loading: Boolean = false, val error: String? = null)

class RemindersViewModel(private val repo: DosymRepository) : ViewModel() {

    val reminders: StateFlow<List<Reminder>> =
        repo.reminders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val language: StateFlow<String> =
        repo.language.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "ru")

    private val _state = MutableStateFlow(RemindersUiState())
    val state: StateFlow<RemindersUiState> = _state.asStateFlow()

    /** Emits reminders that have a concrete time and need an OS alarm scheduled. */
    val toSchedule = MutableSharedFlow<Reminder>(extraBufferCapacity = 8)

    fun addReminder(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || _state.value.loading) return
        _state.value = RemindersUiState(loading = true)

        viewModelScope.launch {
            runCatching {
                val parsed = repo.parseReminder(clean)
                val millis = parsed.datetime?.let { parseIsoToMillis(it) }
                val reminder = Reminder(
                    title = parsed.title,
                    timeMillis = millis,
                    recurrence = parsed.recurrence,
                    type = parsed.type,
                )
                val id = repo.saveReminder(reminder)
                reminder.copy(id = id)
            }.onSuccess { saved ->
                _state.value = RemindersUiState()
                if (saved.timeMillis != null) toSchedule.tryEmit(saved)
            }.onFailure {
                _state.value = RemindersUiState(error = it.message)
            }
        }
    }

    fun toggleDone(reminder: Reminder) {
        viewModelScope.launch { repo.updateReminder(reminder.copy(done = !reminder.done)) }
    }

    fun delete(reminder: Reminder) {
        viewModelScope.launch { repo.deleteReminder(reminder) }
    }

    private fun parseIsoToMillis(iso: String): Long? =
        runCatching { OffsetDateTime.parse(iso).toInstant().toEpochMilli() }.getOrNull()
}
