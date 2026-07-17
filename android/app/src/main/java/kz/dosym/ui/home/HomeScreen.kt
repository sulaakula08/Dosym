package kz.dosym.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kz.dosym.R
import kz.dosym.ui.Routes
import kz.dosym.ui.components.BlockList
import kz.dosym.ui.components.FlatRow
import kz.dosym.ui.components.SectionHeader
import kz.dosym.ui.dosymViewModel
import kz.dosym.ui.reminders.RemindersViewModel
import kz.dosym.ui.theme.DosymBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(navController: NavHostController) {
    // Reminders lost their own tab, so Home is where they live now.
    val vm: RemindersViewModel = dosymViewModel { RemindersViewModel(it) }
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val upcoming = remember(reminders) { reminders.filter { !it.done }.take(4) }

    var upcomingOpen by remember { mutableStateOf(true) }
    var actionsOpen by remember { mutableStateOf(true) }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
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
                Icon(
                    Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.nav_settings),
                    modifier = Modifier
                        .size(21.dp)
                        .clickable { navController.navigate(Routes.SETTINGS) },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionHeader(
                stringResource(R.string.home_upcoming),
                expanded = upcomingOpen,
                onToggle = { upcomingOpen = !upcomingOpen },
            )
            AnimatedVisibility(
                visible = upcomingOpen,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                BlockList {
                    if (upcoming.isEmpty()) {
                        Text(
                            stringResource(R.string.home_upcoming_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        )
                    } else {
                        upcoming.forEach { r ->
                            FlatRow(
                                icon = Icons.Filled.Notifications,
                                title = r.title,
                                subtitle = r.timeMillis?.let(::formatTime),
                                iconTint = DosymBlue,
                                onClick = { navController.navigate(Routes.REMINDERS) },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            SectionHeader(
                stringResource(R.string.home_actions),
                expanded = actionsOpen,
                onToggle = { actionsOpen = !actionsOpen },
            )
            AnimatedVisibility(
                visible = actionsOpen,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                BlockList {
                    FlatRow(
                        icon = Icons.Filled.Notifications,
                        title = stringResource(R.string.feature_reminder),
                        subtitle = stringResource(R.string.feature_reminder_desc),
                        onClick = { navController.navigate(Routes.REMINDERS) },
                    )
                    FlatRow(
                        icon = Icons.Filled.Description,
                        title = stringResource(R.string.feature_document),
                        subtitle = stringResource(R.string.feature_document_desc),
                        onClick = { navController.navigate(Routes.DOCUMENTS) },
                    )
                    FlatRow(
                        icon = Icons.Filled.Edit,
                        title = stringResource(R.string.feature_letter),
                        subtitle = stringResource(R.string.feature_letter_desc),
                        onClick = { navController.navigate(Routes.LETTERS) },
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }

        AskDosymBar(onClick = { navController.navigate(Routes.CHAT) })
    }
}

/** The reference's "Ask AI" bar — the app's primary entry point, always in reach. */
@Composable
private fun AskDosymBar(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surface)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }

        Row(
            Modifier
                .weight(1f)
                .height(42.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surface)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(22.dp).clip(RoundedCornerShape(50)).background(DosymBlue),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Д",
                    style = MaterialTheme.typography.labelMedium,
                    color = androidx.compose.ui.graphics.Color.White,
                )
            }
            Spacer(Modifier.size(10.dp))
            Text(
                stringResource(R.string.home_ask),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatTime(millis: Long): String =
    SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(millis))
