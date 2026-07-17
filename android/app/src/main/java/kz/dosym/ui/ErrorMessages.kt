package kz.dosym.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import kz.dosym.R
import retrofit2.HttpException
import java.io.IOException

/**
 * Turns a raw throwable into something a person can act on.
 *
 * The UI used to render exception messages verbatim, so users saw things like
 * "failed to connect to /10.0.0.5 (port 8787) after 20000ms" — a stack trace
 * detail, not a message. Map the cases we know and fall back to a generic line
 * rather than leaking internals.
 */
@Composable
fun friendlyError(throwable: Throwable?): String? = when (throwable) {
    null -> null
    is IOException -> stringResource(R.string.error_no_server)
    is HttpException -> when (throwable.code()) {
        429 -> stringResource(R.string.error_quota)
        401, 403 -> stringResource(R.string.error_auth)
        in 500..599 -> stringResource(R.string.error_server)
        else -> stringResource(R.string.error_network)
    }
    else -> stringResource(R.string.error_network)
}

/** Same mapping for state that already holds a message string. */
@Composable
fun friendlyError(message: String?): String? {
    if (message == null) return null
    val noServer = stringResource(R.string.error_no_server)
    val quota = stringResource(R.string.error_quota)
    val generic = stringResource(R.string.error_network)
    return when {
        message.contains("failed to connect", true) ||
            message.contains("Unable to resolve host", true) ||
            message.contains("timeout", true) ||
            message.contains("timed out", true) -> noServer
        message.contains("429") -> quota
        else -> generic
    }
}
