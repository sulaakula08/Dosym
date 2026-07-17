package kz.dosym.ui.intro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kz.dosym.R
import kz.dosym.ui.components.DosymMark
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Spacer

/**
 * Launch animation: the logo mark settles in, then the wordmark and tagline
 * rise under it. Runs once per cold start and hands off to [onDone].
 *
 * Deliberately short (~1.2s total) — an intro that outstays its welcome becomes
 * a tax on every launch rather than a first impression.
 */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val markScale = remember { Animatable(0.72f) }
    val markAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffset = remember { Animatable(12f) }

    LaunchedEffect(Unit) {
        markAlpha.animateTo(1f, tween(260))
        markScale.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        textAlpha.animateTo(1f, tween(280))
        textOffset.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
        delay(420)
        onDone()
    }

    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DosymMark(
                size = 84.dp,
                modifier = Modifier
                    .alpha(markAlpha.value)
                    .scale(markScale.value),
            )

            Spacer(Modifier.height(20.dp))

            Column(
                Modifier
                    .alpha(textAlpha.value)
                    .graphicsLayer { translationY = textOffset.value * density },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    stringResource(R.string.tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
