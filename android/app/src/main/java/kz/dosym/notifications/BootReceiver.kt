package kz.dosym.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kz.dosym.data.local.DosymDatabase

/**
 * Re-arms reminders after a reboot.
 *
 * AlarmManager keeps alarms in memory only, so every pending reminder was
 * silently lost on restart — Досым would simply never fire again, with no error
 * anywhere. The reminders themselves live in Room, so they can be replayed.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) {
            return
        }

        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = DosymDatabase.get(appContext).reminderDao()
                val now = System.currentTimeMillis()
                var restored = 0
                for (r in dao.pendingWithTime(now)) {
                    val time = r.timeMillis ?: continue
                    ReminderScheduler.schedule(appContext, r.id, r.title, time)
                    restored++
                }
                Log.i(TAG, "restored $restored reminder(s) after $action")
            } catch (e: Exception) {
                Log.e(TAG, "failed to restore reminders: ${e.message}")
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val TAG = "BootReceiver"
    }
}
