package kz.dosym.share

import android.content.Intent
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Content handed to Досым from another app via the share sheet or "Открыть с помощью".
 *
 * This is the app-integration surface that works everywhere without a single
 * partner API: Gmail, WhatsApp, the gallery, any file manager and any browser
 * already know how to send here.
 */
sealed interface SharedContent {
    data class Image(val uri: Uri) : SharedContent
    data class Document(val uri: Uri, val mime: String) : SharedContent
    data class Text(val text: String) : SharedContent
}

object ShareInbox {
    /** Latest shared payload, consumed once by the UI. */
    val pending = MutableStateFlow<SharedContent?>(null)

    fun consume(): SharedContent? = pending.value.also { pending.value = null }

    /** @return true if the intent carried something Досым can work with. */
    fun offer(intent: Intent?): Boolean {
        val content = parse(intent) ?: return false
        pending.value = content
        return true
    }

    private fun parse(intent: Intent?): SharedContent? {
        if (intent == null) return null
        val mime = intent.type.orEmpty()

        return when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri = intent.streamUri()
                when {
                    uri != null && mime.startsWith("image/") -> SharedContent.Image(uri)
                    uri != null -> SharedContent.Document(uri, mime.ifEmpty { "application/pdf" })
                    else -> intent.getStringExtra(Intent.EXTRA_TEXT)
                        ?.takeIf { it.isNotBlank() }
                        ?.let { SharedContent.Text(it) }
                }
            }

            Intent.ACTION_SEND_MULTIPLE -> {
                // Take the first image: the document flow analyses one at a time.
                intent.streamUris().firstOrNull()?.let { SharedContent.Image(it) }
            }

            Intent.ACTION_VIEW -> {
                val uri = intent.data ?: return null
                if (mime.startsWith("image/")) {
                    SharedContent.Image(uri)
                } else {
                    SharedContent.Document(uri, mime.ifEmpty { "application/pdf" })
                }
            }

            else -> null
        }
    }

    /*
     * The untyped getParcelableExtra overloads were deprecated in API 33 because
     * they infer the class from the call site and can hand back the wrong type
     * from a malicious or malformed extra. These wrappers use the checked API
     * where it exists.
     */

    @Suppress("DEPRECATION")
    private fun Intent.streamUri(): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            getParcelableExtra(Intent.EXTRA_STREAM)
        }

    @Suppress("DEPRECATION")
    private fun Intent.streamUris(): List<Uri> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        } else {
            getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
        }
}
