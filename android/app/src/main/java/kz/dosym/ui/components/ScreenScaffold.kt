package kz.dosym.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import kz.dosym.R
import kz.dosym.ui.theme.Space

/**
 * Standard page frame: back affordance, title, subtitle, consistent gutters.
 *
 * Every screen used to roll its own header — one had no title, one no way back,
 * and each picked a different padding. A pushed screen without [onBack] is a
 * dead end, which is exactly how Settings shipped.
 */
@Composable
fun ScreenScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(
                    start = if (onBack != null) Space.sm else Space.gutter,
                    end = Space.md,
                    top = Space.sm,
                    bottom = Space.lg,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.size(Space.xs))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineMedium)
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dpOf()))
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            actions?.invoke()
        }
        content()
    }
}

/** Local helper to avoid importing dp for a single value. */
private fun Int.dpOf() = androidx.compose.ui.unit.Dp(this.toFloat())

/** Vertical stack at the page gutter — the default body of a screen. */
@Composable
fun ScreenBody(
    modifier: Modifier = Modifier,
    spacing: androidx.compose.ui.unit.Dp = Space.md,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = Space.gutter),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}
