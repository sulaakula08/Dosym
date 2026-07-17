package kz.dosym.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log

/** Schedules an exact alarm that fires [ReminderReceiver] to post a notification. */
object ReminderScheduler {

    /**
     * @return true if an exact alarm was set. False means the reminder is still
     *   scheduled but only approximately (Doze can delay it), which the UI should
     *   surface — the previous version swallowed this and the user was left
     *   wondering why Досым "forgot".
     */
    fun schedule(context: Context, reminderId: Long, title: String, timeMillis: Long): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_ID, reminderId)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        if (ReminderPermissions.canScheduleExact(context)) {
            val ok = runCatching {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pi)
            }.isSuccess
            if (ok) return true
            Log.w(TAG, "exact alarm rejected for #$reminderId, falling back to inexact")
        }

        // Better late than never, but tell the caller it's not exact.
        am.set(AlarmManager.RTC_WAKEUP, timeMillis, pi)
        return false
    }

    fun cancel(context: Context, reminderId: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.cancel(pi)
    }

    private const val TAG = "ReminderScheduler"
}
