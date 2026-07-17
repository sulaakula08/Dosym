package kz.dosym.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.dosym.data.DosymRepository

class SettingsViewModel(private val repo: DosymRepository) : ViewModel() {

    val language: StateFlow<String> =
        repo.language.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "ru")
    val plan: StateFlow<String> =
        repo.plan.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "free")
    val theme: StateFlow<String> =
        repo.theme.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "light")

    fun setTheme(mode: String) = viewModelScope.launch { repo.setTheme(mode) }

    val googleConnected = MutableStateFlow(false)

    init {
        viewModelScope.launch { googleConnected.value = repo.googleConnected() }
    }

    fun setLanguage(lang: String) = viewModelScope.launch { repo.setLanguage(lang) }

    fun refreshGoogle() = viewModelScope.launch { googleConnected.value = repo.googleConnected() }

    /** The backend OAuth entry point for THIS device, opened in a browser. */
    suspend fun googleAuthUrl(): String {
        val device = repo.deviceIdForAuth()
        val base = kz.dosym.BuildConfig.BASE_URL.trimEnd('/')
        return "$base/auth/google/start?device=$device"
    }
}
