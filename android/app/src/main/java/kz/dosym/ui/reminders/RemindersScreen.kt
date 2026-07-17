package kz.dosym.ui.reminders

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavHostController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.dosym.R
import kz.dosym.data.local.Reminder
import kz.dosym.notifications.ReminderPermissions
import kz.dosym.notifications.ReminderScheduler
import kz.dosym.ui.components.DosymBlock
import kz.dosym.ui.components.EmptyState
import kz.dosym.ui.components.ErrorBanner
import kz.dosym.ui.components.ScreenBody
import kz.dosym.ui.components.ScreenScaffold
import kz.dosym.ui.theme.Radius
import kz.dosym.ui.theme.Space
import kz.dosym.ui.dosymViewModel
import kz.dosym.ui.friendlyError
import kz.dosym.voice.VoiceTrigger
import kz.dosym.voice.rememberSpeechLauncher
import kz.dosym.voice.sttLangTag
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RemindersScreen(navController: NavHostController) {
    val vm: RemindersViewModel = dosymViewModel { RemindersViewModel(it) }
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val lang by vm.language.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }

    val startVoice = rememberSpeechLauncher(sttLangTag(lang)) { spoken ->
        input = spoken
        vm.addReminder(spoken)
        input = ""
    }

    // Without POST_NOTIFICATIONS every reminder fires into the void on Android 13+.
    var needsNotif by remember { mutableStateOf(ReminderPermissions.needsNotificationPermission(context)) }
    var canExact by remember { mutableStateOf(ReminderPermissions.canScheduleExact(context)) }
    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { needsNotif = !it }

    LaunchedEffect(Unit) {
        if (needsNotif) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                needsNotif = ReminderPermissions.needsNotificationPermission(context)
                canExact = ReminderPermissions.canScheduleExact(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(Unit) {
        vm.toSchedule.collect { r ->
            r.timeMillis?.let { ReminderScheduler.schedule(context, r.id, r.title, it) }
        }
    }

    // Widget taps and the wake word arrive here as events.
    LaunchedEffect(Unit) {
        VoiceTrigger.events.collect { startVoice() }
    }

    ScreenScaffold(
        title = stringResource(R.string.nav_reminders),
        onBack = { navController.popBackStack() },
    ) {
      ScreenBody(spacing = Space.sm) {
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.reminder_input_hint)) },
            shape = RoundedCornerShape(Radius.control),
            minLines = 2,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = { vm.addReminder(input); input = "" },
                enabled = !state.loading && input.isNotBlank(),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(Radius.control),
            ) { Text(stringResource(if (state.loading) R.string.loading else R.string.reminder_add)) }
            Spacer(Modifier.size(Space.sm))
            FilledIconButton(
                onClick = startVoice,
                enabled = !state.loading,
                shape = RoundedCornerShape(Radius.control),
            ) {
                Icon(Icons.Filled.Mic, contentDescription = stringResource(R.string.mic))
            }
        }

        // Surface a silently-broken reminder pipeline instead of letting the user
        // discover it by never being reminded.
        if (needsNotif) {
            ErrorBanner(
                stringResource(R.string.perm_notifications_needed),
                onRetry = { notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) },
            )
        } else if (!canExact) {
            ErrorBanner(
                stringResource(R.string.perm_exact_alarm_needed),
                onRetry = { ReminderPermissions.requestExactAlarmAccess(context) },
            )
        }

        friendlyError(state.error)?.let { msg ->
            ErrorBanner(msg, onRetry = { vm.addReminder(input) })
        }

        Spacer(Modifier.size(Space.xs))

        if (reminders.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Notifications,
                title = stringResource(R.string.reminders_empty),
                subtitle = stringResource(R.string.reminder_input_hint),
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                items(reminders, key = { it.id }) { r ->
                    ReminderRow(r, onToggle = { vm.toggleDone(r) }, onDelete = {
                        ReminderScheduler.cancel(context, r.id); vm.delete(r)
                    })
                }
            }
        }
      }
    }
}

@Composable
private fun ReminderRow(reminder: Reminder, onToggle: () -> Unit, onDelete: () -> Unit) {
    DosymBlock {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggle) {
                Icon(
                    if (reminder.done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    reminder.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (reminder.done) TextDecoration.LineThrough else null,
                )
                reminder.timeMillis?.let {
                    Text(
                        formatTime(it),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun formatTime(millis: Long): String =
    SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(millis))
