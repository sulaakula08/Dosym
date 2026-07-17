package kz.dosym.ui.letters

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kz.dosym.R
import kz.dosym.ui.components.ErrorBanner
import kz.dosym.ui.components.ScreenBody
import kz.dosym.ui.components.ScreenScaffold
import kz.dosym.ui.components.SectionHeader
import kz.dosym.ui.dosymViewModel
import kz.dosym.ui.friendlyError
import kz.dosym.ui.theme.Radius
import kz.dosym.ui.theme.Space

/** The letters people actually come here for; typing the kind blind was guesswork. */
private val kinds = listOf(
    R.string.letter_kind_complaint to "жалоба",
    R.string.letter_kind_application to "заявление",
    R.string.letter_kind_claim to "претензия",
    R.string.letter_kind_request to "запрос",
)

@Composable
fun LettersScreen(navController: NavHostController) {
    val vm: LettersViewModel = dosymViewModel { LettersViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var kind by remember { mutableStateOf(kinds.first().second) }
    var details by remember { mutableStateOf("") }

    ScreenScaffold(
        title = stringResource(R.string.nav_letters),
        subtitle = stringResource(R.string.letter_pitch),
        onBack = { navController.popBackStack() },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            ScreenBody(spacing = Space.lg) {
                Column {
                    SectionHeader(stringResource(R.string.letter_kind))
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                        kinds.forEach { (labelRes, value) ->
                            FilterChip(
                                selected = kind == value,
                                onClick = { kind = value },
                                label = { Text(stringResource(labelRes)) },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.letter_details_hint)) },
                    shape = RoundedCornerShape(Radius.control),
                    minLines = 5,
                )

                Button(
                    onClick = { vm.generate(kind, details) },
                    enabled = !state.loading && details.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Radius.control),
                ) {
                    if (state.loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.size(Space.sm))
                        Text(stringResource(R.string.letter_writing))
                    } else {
                        Text(stringResource(R.string.letter_generate))
                    }
                }

                friendlyError(state.error)?.let {
                    ErrorBanner(it, onRetry = { vm.generate(kind, details) })
                }

                state.text?.let { letter ->
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn() + slideInVertically { it / 10 },
                    ) {
                        LetterResult(
                            text = letter,
                            onCopy = { copyToClipboard(context, letter) },
                            onShare = { shareText(context, letter) },
                        )
                    }
                }

                Spacer(Modifier.height(Space.xxl))
            }
        }
    }
}

@Composable
private fun LetterResult(text: String, onCopy: () -> Unit, onShare: () -> Unit) {
    Column {
        // A letter is a document — give it a page-like surface rather than
        // letting it run loose on the canvas.
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.sheet))
                .background(MaterialTheme.colorScheme.surface)
                .padding(Space.lg),
        ) {
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(Space.sm))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            TextButton(onClick = onCopy, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(Space.sm))
                Text(stringResource(R.string.letter_copy))
            }
            TextButton(onClick = onShare, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(Space.sm))
                Text(stringResource(R.string.letter_share))
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("Досым", text))
}

private fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, null))
}
