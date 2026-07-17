package kz.dosym.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat.startForegroundService
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import kz.dosym.R
import kz.dosym.ui.Routes
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kz.dosym.ui.components.DosymBlock
import kz.dosym.ui.components.ScreenBody
import kz.dosym.ui.components.ScreenScaffold
import kz.dosym.ui.theme.Radius
import kz.dosym.ui.theme.Space
import kz.dosym.ui.dosymViewModel
import kz.dosym.voice.WakeWordService

@Composable
fun SettingsScreen(navController: NavHostController) {
    val vm: SettingsViewModel = dosymViewModel { SettingsViewModel(it) }
    val language by vm.language.collectAsStateWithLifecycle()
    val plan by vm.plan.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val googleConnected by vm.googleConnected.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    ScreenScaffold(
        title = stringResource(R.string.nav_settings),
        onBack = { navController.popBackStack() },
    ) {
      Column(Modifier.verticalScroll(rememberScrollState())) {
        ScreenBody(spacing = Space.md) {
        SettingCard(stringResource(R.string.settings_language)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = language == "ru",
                    onClick = { vm.setLanguage("ru") },
                    label = { Text(stringResource(R.string.settings_lang_ru)) },
                )
                FilterChip(
                    selected = language == "kk",
                    onClick = { vm.setLanguage("kk") },
                    label = { Text(stringResource(R.string.settings_lang_kk)) },
                )
            }
        }

        SettingCard(stringResource(R.string.settings_theme)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "light" to R.string.theme_light,
                    "dark" to R.string.theme_dark,
                    "system" to R.string.theme_system,
                ).forEach { (mode, labelRes) ->
                    FilterChip(
                        selected = theme == mode,
                        onClick = { vm.setTheme(mode) },
                        label = { Text(stringResource(labelRes)) },
                    )
                }
            }
        }

        SettingCard(stringResource(R.string.settings_wakeword)) {
            WakeWordCard()
        }

        SettingCard(stringResource(R.string.settings_google)) {
            if (googleConnected) {
                Text("✅ Google", color = MaterialTheme.colorScheme.primary)
            } else {
                OutlinedButton(onClick = {
                    scope.launch {
                        val url = vm.googleAuthUrl()
                        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                    }
                }) { Text(stringResource(R.string.settings_google)) }
            }
        }

        SettingCard(stringResource(R.string.settings_premium)) {
            Text(
                if (plan == "premium") {
                    stringResource(R.string.premium_active)
                } else {
                    stringResource(R.string.premium_subtitle)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = { navController.navigate(Routes.PAYWALL) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(Radius.control),
            ) {
                Text(stringResource(if (plan == "premium") R.string.settings_premium else R.string.premium_cta))
            }
        }

        Spacer(Modifier.size(Space.xl))
        }
      }
    }
}

@Composable
private fun SettingCard(title: String, content: @Composable () -> Unit) {
    DosymBlock {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
