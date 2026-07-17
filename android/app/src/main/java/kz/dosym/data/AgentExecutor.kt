package kz.dosym.data

import android.content.Context
import kz.dosym.data.local.Reminder
import kz.dosym.data.remote.AgentAction
import kz.dosym.notifications.ReminderScheduler
import java.time.OffsetDateTime

/**
 * Carries out the device-side actions Досым decided on.
 *
 * The backend can't do these: reminders live in Room and their alarms in
 * AlarmManager, both on the phone. This is what makes the agent actually act
 * rather than describe — "напомню завтра в 9" becomes a row plus a real alarm.
 */
class AgentExecutor(
    private val context: Context,
    private val repo: DosymRepository,
) {
    /** @return short human note per performed action, for the UI to show. */
    suspend fun execute(actions: List<AgentAction>): List<String> {
        val notes = mutableListOf<String>()
        for (action in actions) {
            when (action.name) {
                "create_reminder" -> createReminder(action)?.let { notes += it }
                "cancel_reminder" -> cancelReminder(action)?.let { notes += it }
                "list_reminders" -> Unit // the model already reads them from context
                else -> Unit // server-side tools already ran on the backend
            }
        }
        return notes
    }

    private suspend fun createReminder(action: AgentAction): String? {
        val title = action.args.title?.trim().orEmpty()
        if (title.isEmpty()) return null

        val millis = action.args.datetime?.let { parseIso(it) }
        val reminder = Reminder(
            title = title,
            timeMillis = millis,
            recurrence = action.args.recurrence ?: "none",
            type = "reminder",
        )
        val id = repo.saveReminder(reminder)
        if (millis != null) {
            ReminderScheduler.schedule(context, id, title, millis)
        }
        return title
    }

    private suspend fun cancelReminder(action: AgentAction): String? {
        val title = action.args.title?.trim().orEmpty()
        if (title.isEmpty()) return null
        val match = repo.findReminderByTitle(title) ?: return null
        ReminderScheduler.cancel(context, match.id)
        repo.deleteReminder(match)
        return match.title
    }

    private fun parseIso(iso: String): Long? =
        runCatching { OffsetDateTime.parse(iso).toInstant().toEpochMilli() }.getOrNull()
}
