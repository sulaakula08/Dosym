package kz.dosym

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class DosymApp : Application() {

    override fun onCreate() {
        super.onCreate()
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_REMINDERS,
                    getString(R.string.nav_reminders),
                    NotificationManager.IMPORTANCE_HIGH,
                )
            )
        }
    }

    companion object {
        const val CHANNEL_REMINDERS = "dosym_reminders"
    }
}
