package kz.dosym.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import kz.dosym.R
import kz.dosym.voice.VoskModel
import kz.dosym.voice.WakeLauncher
import kz.dosym.voice.WakeWordService

/**
 * Wake-word control.
 *
 * The offline model is a 45 MB download, so the switch can't just flip: it has to
 * ask, show progress, and survive a failure. Keeping that flow here rather than
 * inline in SettingsScreen keeps the screen readable.
 */
@Composable
fun WakeWordCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var modelReady by remember { mutableStateOf(VoskModel.isReady(context)) }
    var enabled by remember { mutableStateOf(WakeWordService.isRunning) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var canOpen by remember { mutableStateOf(WakeLauncher.canLaunchFromBackground(context)) }
    var canNotify by remember { mutableStateOf(!needsNotifPermission(context)) }

    // Re-read after the user comes back from a system settings screen.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                canOpen = WakeLauncher.canLaunchFromBackground(context)
                canNotify = !needsNotifPermission(context)
                enabled = WakeWordService.isRunning
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { canNotify = it }

    val micPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && modelReady) {
            startWake(context)
            enabled = true
        } else {
            enabled = false
        }
    }

    fun turnOn() {
        if (!ContextCompat_checkMic(context)) {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        // Without this the foreground-service notification is suppressed on
        // Android 13+ — the service runs invisibly, and a wake-word fallback
        // notification would never reach the user either.
        if (needsNotifPermission(context)) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        startWake(context)
        enabled = true
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(
                    if (modelReady) R.string.wake_ready_hint else R.string.wake_needs_model,
                    VoskModel.DOWNLOAD_MB,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.size(8.dp))
            Switch(
                checked = enabled,
                enabled = modelReady && !downloading,
                onCheckedChange = { on ->
                    if (on) turnOn() else {
                        context.stopService(Intent(context, WakeWordService::class.java))
                        enabled = false
                    }
                },
            )
        }

        if (downloading) {
            Column {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.wake_downloading, progress),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else if (!modelReady) {
            OutlinedButton(
                onClick = {
                    downloading = true
                    failed = false
                    scope.launch {
                        val ok = VoskModel.download(context) { progress = it }
                        downloading = false
                        modelReady = ok
                        failed = !ok
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.wake_download, VoskModel.DOWNLOAD_MB))
            }
        }

        if (failed) {
            Text(
                stringResource(R.string.wake_download_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        // The single most important switch after the model: without overlay
        // rights Досым hears the wake word and is blocked from opening, which
        // looks exactly like "не работает".
        if (enabled && !canOpen) {
            Column {
                Text(
                    stringResource(R.string.wake_needs_overlay),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { WakeLauncher.requestOverlayPermission(context) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.wake_grant_overlay)) }
            }
        }

        if (enabled && !canNotify) {
            Text(
                stringResource(R.string.wake_needs_notifications),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

private fun needsNotifPermission(context: Context): Boolean =
    android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
        androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) != PackageManager.PERMISSION_GRANTED

private fun startWake(context: Context) {
    androidx.core.content.ContextCompat.startForegroundService(
        context,
        Intent(context, WakeWordService::class.java),
    )
}

private fun ContextCompat_checkMic(context: Context): Boolean =
    androidx.core.content.ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO,
    ) == PackageManager.PERMISSION_GRANTED
