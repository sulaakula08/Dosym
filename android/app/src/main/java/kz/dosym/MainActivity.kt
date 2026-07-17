package kz.dosym

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import kz.dosym.di.ServiceLocator
import kz.dosym.share.ShareInbox
import kz.dosym.ui.DosymNavHost
import kz.dosym.ui.DosymTopNav
import kz.dosym.ui.Routes
import kz.dosym.ui.intro.SplashScreen
import kz.dosym.ui.showsTopNav
import kz.dosym.ui.theme.DosymTheme
import kz.dosym.voice.VoiceTrigger
import kz.dosym.widget.DosymWidgetReceiver

class MainActivity : ComponentActivity() {

    private var voiceRequest by mutableStateOf(0)
    private var shareRequest by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent { DosymRoot(voiceRequest, shareRequest) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(DosymWidgetReceiver.EXTRA_LAUNCH_VOICE, false) == true) {
            voiceRequest++
        }
        // Content shared from another app: jump straight to the document flow.
        if (ShareInbox.offer(intent)) shareRequest++
    }
}

@Composable
private fun DosymRoot(voiceRequest: Int, shareRequest: Int) {
    val context = LocalContext.current
    val themeMode by produceState("light") {
        ServiceLocator.repository(context).theme.collect { value = it }
    }

    DosymTheme(themeMode = themeMode) {
        var splashDone by remember { mutableStateOf(false) }

        // null = still loading; deciding before first draw avoids a flash of Home
        // in front of a first-time user.
        val onboarded by produceState<Boolean?>(initialValue = null) {
            value = ServiceLocator.repository(context).onboardingSeen()
        }

        Box(Modifier.fillMaxSize()) {
            if (splashDone && onboarded != null) {
                DosymApp(
                    voiceRequest = voiceRequest,
                    shareRequest = shareRequest,
                    startDestination = if (onboarded == true) Routes.HOME else Routes.ONBOARDING,
                )
            }
            AnimatedVisibility(
                visible = !splashDone || onboarded == null,
                exit = fadeOut(tween(280)),
                enter = fadeIn(tween(0)),
            ) {
                SplashScreen(onDone = { splashDone = true })
            }
        }
    }
}

@Composable
private fun DosymApp(voiceRequest: Int, shareRequest: Int, startDestination: String) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Voice launches are navigation events, not graph configuration.
    LaunchedEffect(voiceRequest) {
        if (voiceRequest > 0) {
            navController.navigate(Routes.REMINDERS) { launchSingleTop = true }
            VoiceTrigger.request()
        }
    }

    LaunchedEffect(shareRequest) {
        if (shareRequest > 0) {
            navController.navigate(Routes.DOCUMENTS) { launchSingleTop = true }
        }
    }

    LaunchedEffect(startDestination) {
        if (startDestination == Routes.ONBOARDING) {
            scope.launch { ServiceLocator.repository(context).setOnboardingSeen() }
        }
    }

    Scaffold(
        topBar = {
            if (showsTopNav(navController)) DosymTopNav(navController)
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            DosymNavHost(
                navController = navController,
                startDestination = startDestination,
            )
        }
    }
}
