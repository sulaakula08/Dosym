package kz.dosym.voice

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.util.Locale

/**
 * Wraps the system speech recognizer (Google's on-device / cloud STT UI).
 *
 * Uses [RecognizerIntent.ACTION_RECOGNIZE_SPEECH], which shows the platform mic
 * dialog and handles the RECORD_AUDIO permission itself, so mic buttons work
 * without us managing runtime permissions. The recognized text is delivered via
 * [onResult]. Returns a lambda the UI calls to start listening.
 *
 * @param langTag BCP-47 language tag, e.g. "ru-RU" or "kk-KZ".
 */
@Composable
fun rememberSpeechLauncher(
    langTag: String,
    onResult: (String) -> Unit,
): () -> Unit {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val text = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!text.isNullOrEmpty()) onResult(text)
        }
    }

    return remember(langTag) {
        {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            runCatching { launcher.launch(intent) }
        }
    }
}

/** Maps the app's "ru"/"kk" language code to a recognizer BCP-47 tag. */
fun sttLangTag(appLang: String): String = when (appLang) {
    "kk" -> "kk-KZ"
    else -> "ru-RU"
}

/** Default recognizer language from the current device locale. */
fun deviceSttLangTag(): String = when (Locale.getDefault().language) {
    "kk" -> "kk-KZ"
    else -> "ru-RU"
}
