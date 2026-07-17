package kz.dosym.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kz.dosym.data.local.Reminder
import kz.dosym.data.local.ReminderDao
import kz.dosym.data.prefs.UserPrefs
import kz.dosym.data.remote.AgentRequest
import kz.dosym.data.remote.AgentResponse
import kz.dosym.data.remote.ChatMessage
import kz.dosym.data.remote.ChatRequest
import kz.dosym.data.remote.DocumentRequest
import kz.dosym.data.remote.DocumentResponse
import kz.dosym.data.remote.DosymApi
import kz.dosym.data.remote.LetterRequest
import kz.dosym.data.remote.ReminderParseRequest
import kz.dosym.data.remote.ReminderParseResponse

/** Single entry point for data used by the UI layer. */
class DosymRepository(
    private val api: DosymApi,
    private val dao: ReminderDao,
    private val prefs: UserPrefs,
) {
    val reminders: Flow<List<Reminder>> = dao.observeAll()
    val language: Flow<String> = prefs.language
    val plan: Flow<String> = prefs.plan
    val theme: Flow<String> = prefs.theme

    suspend fun setTheme(theme: String) = prefs.setTheme(theme)

    private suspend fun lang() = prefs.language.first()
    private suspend fun plan0() = prefs.plan.first()
    private suspend fun device() = prefs.deviceId()

    suspend fun parseReminder(text: String): ReminderParseResponse =
        api.parseReminder(device(), plan0(), ReminderParseRequest(text, lang()))

    suspend fun saveReminder(reminder: Reminder): Long = dao.insert(reminder)
    suspend fun updateReminder(reminder: Reminder) = dao.update(reminder)
    suspend fun deleteReminder(reminder: Reminder) = dao.delete(reminder)

    suspend fun explainDocument(base64: String, mime: String): DocumentResponse =
        api.explainDocument(device(), plan0(), DocumentRequest(base64, mime, lang()))

    suspend fun generateLetter(kind: String, details: String, tone: String): String =
        api.generateLetter(device(), plan0(), LetterRequest(kind, details, tone, lang())).text

    suspend fun chat(history: List<ChatMessage>): String =
        api.chat(device(), plan0(), ChatRequest(history, lang())).reply

    /** Agent turn — the reply plus any actions the device must carry out. */
    suspend fun agent(history: List<ChatMessage>): AgentResponse =
        api.agent(device(), plan0(), AgentRequest(history, lang()))

    suspend fun findReminderByTitle(title: String): Reminder? = dao.findByTitle(title)

    suspend fun gmailSummary(): String =
        api.gmailSummary(device(), plan0(), lang()).summary

    suspend fun googleConnected(): Boolean =
        runCatching { api.googleStatus(device(), plan0()).connected }.getOrDefault(false)

    suspend fun onboardingSeen(): Boolean = prefs.onboardingSeen()
    suspend fun setOnboardingSeen() = prefs.setOnboardingSeen()

    suspend fun setLanguage(lang: String) = prefs.setLanguage(lang)
    suspend fun setPlan(plan: String) = prefs.setPlan(plan)
    suspend fun deviceIdForAuth(): String = prefs.deviceId()
}
