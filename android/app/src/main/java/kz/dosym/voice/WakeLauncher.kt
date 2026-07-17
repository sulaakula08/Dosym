package kz.dosym.voice

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kz.dosym.MainActivity
import kz.dosym.R
import kz.dosym.widget.DosymWidgetReceiver

/**
 * Brings Досым to the front once the wake word is heard.
 *
 * Android 10 removed the ability for a background service to just call
 * startActivity(): the system drops it silently, with nothing surfacing to the
 * user. Detection worked and the app simply never opened.
 *
 * Two routes, in order:
 *  1. "Draw over other apps" (SYSTEM_ALERT_WINDOW) — grants background activity
 *     starts, so Досым opens straight away like any other assistant;
 *  2. otherwise a heads-up notification the user taps. Worse, but honest — it
 *     always reaches them.
 */
object WakeLauncher {

    private const val TAG = "WakeLauncher"
    private const val CHANNEL = "dosym_wake_heard"
    private const val NOTIF_ID = 43

    /** Whether Досым may open itself from the background. */
    fun canLaunchFromBackground(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || Settings.canDrawOverlays(context)

    /** Opens the system screen granting overlay (background-launch) rights. */
    fun requestOverlayPermission(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            android.net.Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun launch(context: Context) {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(DosymWidgetReceiver.EXTRA_LAUNCH_VOICE, true)
        }

        if (canLaunchFromBackground(context)) {
            runCatching { context.startActivity(intent) }
                .onSuccess { return }
                .onFailure { Log.w(TAG, "startActivity refused: ${it.message}") }
        }

        Log.i(TAG, "cannot open from background — notifying instead")
        notifyHeard(context, intent)
    }

    private fun notifyHeard(context: Context, target: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL,
                        context.getString(R.string.wake_heard_title),
                        NotificationManager.IMPORTANCE_HIGH,
                    )
                )
            }
        }
        val pi = PendingIntent.getActivity(
            context, 1, target,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.wake_heard_title))
            .setContentText(context.getString(R.string.wake_heard_text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        runCatching { NotificationManagerCompat.from(context).notify(NOTIF_ID, n) }
            .onFailure { Log.w(TAG, "notify failed (no POST_NOTIFICATIONS?): ${it.message}") }
    }
}
