package kz.dosym.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore by preferencesDataStore(name = "dosym_prefs")

/** Lightweight user settings: language, plan, and a stable device id. */
class UserPrefs(private val context: Context) {

    private val keyLang = stringPreferencesKey("lang")
    private val keyPlan = stringPreferencesKey("plan")
    private val keyDeviceId = stringPreferencesKey("device_id")
    private val keyOnboarded = booleanPreferencesKey("onboarding_seen")
    private val keyTheme = stringPreferencesKey("theme")

    val language: Flow<String> = context.dataStore.data.map { it[keyLang] ?: defaultLang() }
    val plan: Flow<String> = context.dataStore.data.map { it[keyPlan] ?: "free" }

    /** "light" | "dark" | "system". Light is the default look of the product. */
    val theme: Flow<String> = context.dataStore.data.map { it[keyTheme] ?: "light" }

    suspend fun setTheme(theme: String) =
        context.dataStore.edit { it[keyTheme] = theme }.let { }

    /** Gates the first-run tutorial so it shows exactly once. */
    suspend fun onboardingSeen(): Boolean =
        context.dataStore.data.first()[keyOnboarded] ?: false

    suspend fun setOnboardingSeen() =
        context.dataStore.edit { it[keyOnboarded] = true }.let { }

    suspend fun setLanguage(lang: String) =
        context.dataStore.edit { it[keyLang] = lang }.let { }

    suspend fun setPlan(plan: String) =
        context.dataStore.edit { it[keyPlan] = plan }.let { }

    /** Stable per-install id used for backend quota + Google token mapping. */
    suspend fun deviceId(): String {
        var id: String? = null
        context.dataStore.edit { prefs ->
            id = prefs[keyDeviceId] ?: UUID.randomUUID().toString().also { prefs[keyDeviceId] = it }
        }
        return id!!
    }

    private fun defaultLang(): String {
        val sys = java.util.Locale.getDefault().language
        return if (sys == "kk") "kk" else "ru"
    }
}
