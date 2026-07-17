package kz.dosym.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import kz.dosym.R
import kz.dosym.ui.chat.ChatScreen
import kz.dosym.ui.document.DocumentScreen
import kz.dosym.ui.home.HomeScreen
import kz.dosym.ui.letters.LettersScreen
import kz.dosym.ui.premium.PaywallScreen
import kz.dosym.ui.reminders.RemindersScreen
import kz.dosym.ui.settings.SettingsScreen

object Routes {
    const val HOME = "home"
    const val CHAT = "chat"
    const val REMINDERS = "reminders"
    const val DOCUMENTS = "documents"
    const val LETTERS = "letters"
    const val SETTINGS = "settings"
    const val PAYWALL = "paywall"
    const val ONBOARDING = "onboarding"
}

private data class Tab(val route: String, val labelRes: Int, val icon: ImageVector)

// Reminders dropped from the bar at the user's request — they now surface on Home
// as the "Ближайшие" section, and the agent creates them from chat.
private val tabs = listOf(
    Tab(Routes.HOME, R.string.nav_home, Icons.Filled.Home),
    Tab(Routes.CHAT, R.string.nav_chat, Icons.AutoMirrored.Filled.Chat),
    Tab(Routes.DOCUMENTS, R.string.nav_documents_short, Icons.Filled.Description),
)

/** Routes that show the pill nav; the rest are pushed screens with their own back. */
private val TOP_LEVEL = tabs.map { it.route }.toSet()

@Composable
fun showsTopNav(navController: NavHostController): Boolean {
    val backStack by navController.currentBackStackEntryAsState()
    return backStack?.destination?.route in TOP_LEVEL
}

/**
 * Segmented pill nav, mirroring the reference: a compact row of rounded chips at
 * the top rather than a full-width bottom bar. Labels only render for the active
 * chip, which sidesteps the "Напомина/ния" wrapping the bottom bar suffered.
 */
@Composable
fun DosymTopNav(navController: NavHostController) {
    val backStack by navController.currentBackStackEntryAsState()
    val current = backStack?.destination?.route

    Row(
        Modifier
            .fillMaxWidth()
            // enableEdgeToEdge draws behind the status bar, and Scaffold does not
            // inset a custom topBar — so without this the pills sat under the
            // clock and the front-camera cutout.
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { tab ->
            val selected = current == tab.route
            val bg by animateColorAsState(
                if (selected) {
                    MaterialTheme.colorScheme.surfaceVariant
                } else {
                    MaterialTheme.colorScheme.background
                },
                label = "pillBg",
            )
            val fg = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }

            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .clickable {
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                    .padding(horizontal = if (selected) 16.dp else 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(tab.icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                if (selected) {
                    Spacer(Modifier.size(7.dp))
                    Text(
                        stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = fg,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * The graph takes no varying parameters on purpose. NavHost caches it with
 * remember(route, startDestination, builder), so anything captured in the
 * builder that changes rebuilds the graph and wipes the back stack.
 */
@Composable
fun DosymNavHost(
    navController: NavHostController,
    startDestination: String,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController,
        startDestination = startDestination,
        modifier = modifier,
        // Pushed screens slide in from the edge; tab switches cross-fade. The
        // default hard cut made every navigation feel like a page reload.
        enterTransition = { slideInHorizontally(tween(260)) { it / 6 } + fadeIn(tween(200)) },
        exitTransition = { fadeOut(tween(140)) },
        popEnterTransition = { fadeIn(tween(200)) },
        popExitTransition = { slideOutHorizontally(tween(220)) { it / 6 } + fadeOut(tween(160)) },
    ) {
        composable(Routes.ONBOARDING) {
            kz.dosym.ui.onboarding.OnboardingScreen(
                onDone = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.HOME) { HomeScreen(navController) }
        composable(Routes.CHAT) { ChatScreen() }
        composable(Routes.REMINDERS) { RemindersScreen(navController) }
        composable(Routes.DOCUMENTS) { DocumentScreen() }
        composable(Routes.LETTERS) { LettersScreen(navController) }
        composable(Routes.SETTINGS) { SettingsScreen(navController) }
        composable(Routes.PAYWALL) { PaywallScreen(navController) }
    }
}
