package kz.dosym.notifications

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * The two permissions a reminder needs to actually reach the user.
 *
 * Both were missing, and both failed silently: without POST_NOTIFICATIONS the
 * alarm fires and the notification is dropped on the floor (Android 13+), and
 * without exact-alarm rights the schedule quietly degrades to an inexact alarm
 * that Doze can delay for hours. From the user's side both look identical —
 * "Досым просто не напомнил".
 */
object ReminderPermissions {

    /** Android 13+ requires this at runtime; below that it is implicit. */
    fun needsNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED

    /**
     * Android 12+ gates exact alarms. Android 14+ won't grant SCHEDULE_EXACT_ALARM
     * to most apps at all — the user has to allow it in system settings.
     */
    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    /** Opens the system screen where exact alarms can be allowed. */
    fun requestExactAlarmAccess(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /** True when a scheduled reminder will genuinely reach the user. */
    fun allGranted(context: Context): Boolean =
        !needsNotificationPermission(context) && canScheduleExact(context)
}
