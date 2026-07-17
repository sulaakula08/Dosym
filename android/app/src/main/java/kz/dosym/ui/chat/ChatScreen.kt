package kz.dosym.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.dosym.R
import kz.dosym.data.remote.ChatMessage
import kz.dosym.ui.components.EmptyState
import kz.dosym.ui.components.ErrorBanner
import kz.dosym.ui.components.ScreenScaffold
import kz.dosym.ui.theme.Space
import kz.dosym.ui.dosymViewModel
import kz.dosym.ui.friendlyError
import kz.dosym.voice.rememberSpeechLauncher
import kz.dosym.voice.sttLangTag

@Composable
fun ChatScreen() {
    val appContext = LocalContext.current.applicationContext
    val vm: ChatViewModel = dosymViewModel { ChatViewModel(it, appContext) }
    val state by vm.state.collectAsStateWithLifecycle()
    val lang by vm.language.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val startVoice = rememberSpeechLauncher(sttLangTag(lang)) { spoken -> vm.send(spoken) }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) listState.animateScrollToItem(state.messages.size - 1)
    }

    ScreenScaffold(title = stringResource(R.string.nav_chat)) {
      Column(Modifier.fillMaxSize().padding(horizontal = Space.gutter)) {
        if (state.messages.isEmpty() && !state.loading) {
            EmptyState(
                icon = Icons.AutoMirrored.Filled.Chat,
                title = stringResource(R.string.chat_empty_title),
                subtitle = stringResource(R.string.chat_empty_sub),
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.messages) { msg -> MessageBubble(msg) }
                if (state.loading) {
                    item {
                        Text(
                            stringResource(R.string.loading),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Proof of action, not just a claim of it.
        state.performed.forEach { title ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.size(6.dp))
                Text(
                    stringResource(R.string.agent_reminder_set, title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        friendlyError(state.error)?.let { msg ->
            ErrorBanner(msg, modifier = Modifier.padding(bottom = 8.dp))
        }

        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text(stringResource(R.string.chat_hint)) },
                shape = RoundedCornerShape(8.dp),
                maxLines = 4,
            )
            Spacer(Modifier.padding(4.dp))
            IconButton(onClick = startVoice) {
                Icon(
                    Icons.Filled.Mic,
                    stringResource(R.string.mic),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { vm.send(input); input = "" }, enabled = input.isNotBlank()) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    stringResource(R.string.send),
                    // Only tints blue once there is something to send.
                    tint = if (input.isNotBlank()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
      }
    }
}

@Composable
private fun MessageBubble(msg: ChatMessage) {
    val isUser = msg.role == "user"
    Box(
        Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        // Only the user's own turn carries the accent; Досым's replies sit on the
        // neutral canvas so long answers stay comfortable to read.
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isUser) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.widthIn(max = 300.dp),
        ) {
            Text(
                msg.text,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = if (isUser) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textAlign = TextAlign.Start,
            )
        }
    }
}
