package kz.dosym.voice

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kz.dosym.MainActivity
import kz.dosym.R
import kz.dosym.widget.DosymWidgetReceiver
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService

/**
 * Listens offline for "привет досым" and opens voice capture on a match.
 *
 * Runs Vosk with a **restricted grammar** rather than open recognition: the
 * decoder only ever considers the wake phrase or "unknown", which keeps the
 * search tiny and the CPU cost far below transcribing everything that's said.
 *
 * This replaces an earlier SpeechRecognizer restart-loop, which Android throttles
 * in the background, drains the battery, and drops words between restarts — it
 * never actually worked.
 */
class WakeWordService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var model: Model? = null
    private var speech: SpeechService? = null
    private var lastFireAt = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundNotification()

        val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasMic || !VoskModel.isReady(this)) {
            Log.w(TAG, "not startable: mic=$hasMic model=${VoskModel.isReady(this)}")
            stopSelf()
            return START_NOT_STICKY
        }

        if (speech == null) startListening()
        return START_STICKY
    }

    private fun startListening() {
        scope.launch {
            try {
                val m = Model(VoskModel.modelDir(this@WakeWordService).absolutePath)
                model = m
                val recognizer = Recognizer(m, SAMPLE_RATE, WakeWordDetector.grammar()).apply {
                    // Per-word confidence is what separates a real wake word from
                    // ordinary speech misheard as one; without this the result
                    // carries no scores to threshold on.
                    setWords(true)
                }
                val service = SpeechService(recognizer, SAMPLE_RATE)
                speech = service
                service.startListening(listener)
                isRunning = true
                Log.i(TAG, "listening for ${WakeWordDetector.targets}")
            } catch (e: Exception) {
                Log.e(TAG, "failed to start Vosk: ${e.message}")
                stopSelf()
            }
        }
    }

    private val listener = object : RecognitionListener {
        // Partials are ignored on purpose: they have no confidence scores and
        // flicker through garbage hypotheses while someone is mid-sentence.
        override fun onPartialResult(hypothesis: String?) = Unit

        override fun onResult(hypothesis: String?) {
            if (WakeWordDetector.isWakeWord(hypothesis)) fire()
        }

        override fun onFinalResult(hypothesis: String?) {
            if (WakeWordDetector.isWakeWord(hypothesis)) fire()
        }

        override fun onError(e: Exception?) {
            Log.e(TAG, "vosk error: ${e?.message}")
        }

        override fun onTimeout() = Unit
    }

    private fun fire() {
        val now = SystemClock.elapsedRealtime()
        // onResult and onFinalResult can both report the same utterance.
        if (now - lastFireAt < DEBOUNCE_MS) return
        lastFireAt = now

        Log.i(TAG, "wake word detected")
        // Not startActivity() directly: Android 10+ silently drops background
        // activity starts, which is why detection worked but nothing happened.
        WakeLauncher.launch(this)
    }

    private fun startForegroundNotification() {
        val channelId = "dosym_wakeword"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(channelId) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        channelId,
                        getString(R.string.wake_notification_title),
                        NotificationManager.IMPORTANCE_LOW,
                    )
                )
            }
        }
        val tapIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle(getString(R.string.wake_notification_title))
            .setContentText(getString(R.string.wake_notification_text))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setContentIntent(tapIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onDestroy() {
        isRunning = false
        speech?.stop()
        speech?.shutdown()
        speech = null
        model?.close()
        model = null
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        /** Whether the listening service is currently active (for UI state). */
        @Volatile
        var isRunning: Boolean = false
            private set

        private const val TAG = "WakeWordService"
        private const val NOTIFICATION_ID = 42
        private const val SAMPLE_RATE = 16000f
        private const val DEBOUNCE_MS = 2500L
    }
}
