package kz.dosym.ui.letters

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.dosym.R
import kz.dosym.ui.dosymViewModel

@Composable
fun LettersScreen() {
    val vm: LettersViewModel = dosymViewModel { LettersViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var kind by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = kind,
            onValueChange = { kind = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.letter_kind_hint)) },
            shape = RoundedCornerShape(16.dp),
        )
        OutlinedTextField(
            value = details,
            onValueChange = { details = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.letter_details_hint)) },
            shape = RoundedCornerShape(16.dp),
            minLines = 4,
        )
        Button(
            onClick = { vm.generate(kind, details) },
            enabled = !state.loading,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(if (state.loading) R.string.loading else R.string.letter_generate)) }

        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        state.text?.let { letter ->
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(letter, style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = { copyToClipboard(context, letter) }) {
                            Icon(Icons.Filled.ContentCopy, null); Text(" " + stringResource(R.string.letter_copy))
                        }
                        OutlinedButton(onClick = { shareText(context, letter) }) {
                            Icon(Icons.Filled.Share, null); Text(" " + stringResource(R.string.letter_share))
                        }
                    }
                }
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
