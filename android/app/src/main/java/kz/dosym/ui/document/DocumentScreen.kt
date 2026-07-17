package kz.dosym.ui.document

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.dosym.R
import kz.dosym.data.remote.DocumentResponse
import kz.dosym.share.ShareInbox
import kz.dosym.share.SharedContent
import kz.dosym.ui.components.ErrorBanner
import kz.dosym.ui.components.SectionHeader
import kz.dosym.ui.dosymViewModel
import kz.dosym.ui.friendlyError
import kz.dosym.ui.theme.DosymBlue
import java.io.ByteArrayOutputStream

@Composable
fun DocumentScreen() {
    val vm: DocumentViewModel = dosymViewModel { DocumentViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val shared by ShareInbox.pending.collectAsStateWithLifecycle()

    // A bill shared from Gmail lands here and analyses itself — no extra taps.
    LaunchedEffect(shared) {
        when (val s = shared) {
            is SharedContent.Image -> {
                ShareInbox.consume()
                readAsBase64(context, s.uri)?.let { vm.analyze(it, "image/jpeg") }
            }
            is SharedContent.Document -> {
                ShareInbox.consume()
                readAsBase64(context, s.uri)?.let { vm.analyze(it, s.mime) }
            }
            else -> Unit
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        readAsBase64(context, uri)?.let { vm.analyze(it, "image/jpeg") }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview(),
    ) { bitmap: Bitmap? ->
        bitmap ?: return@rememberLauncherForActivityResult
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        vm.analyze(Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP), "image/jpeg")
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
    ) {
        Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 16.dp)) {
            Text(stringResource(R.string.doc_title), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(R.string.doc_pitch),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SourceTile(
                icon = Icons.Filled.PhotoCamera,
                label = stringResource(R.string.doc_take_photo),
                modifier = Modifier.weight(1f),
                onClick = { cameraLauncher.launch(null) },
            )
            SourceTile(
                icon = Icons.Filled.PhotoLibrary,
                label = stringResource(R.string.doc_pick),
                modifier = Modifier.weight(1f),
                onClick = { galleryLauncher.launch("image/*") },
            )
        }

        Spacer(Modifier.height(10.dp))

        // Discoverability: nobody guesses a share-sheet target exists.
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.IosShare,
                contentDescription = null,
                tint = DosymBlue,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(10.dp))
            Text(
                stringResource(R.string.doc_share_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(18.dp))

        when {
            state.loading -> AnalysingRow()
            state.error != null -> friendlyError(state.error)?.let { ErrorBanner(it) }
            state.result != null -> {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn() + slideInVertically { it / 8 },
                ) { DocumentResult(state.result!!) }
            }
            else -> EmptyHint()
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SourceTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = DosymBlue, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AnalysingRow() {
    Row(
        Modifier.fillMaxWidth().padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        Spacer(Modifier.size(10.dp))
        Text(
            stringResource(R.string.doc_analyzing),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EmptyHint() {
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        SectionHeader(stringResource(R.string.doc_examples))
        listOf(
            R.string.doc_ex_1,
            R.string.doc_ex_2,
            R.string.doc_ex_3,
        ).forEach {
            Row(Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                Text("•  ", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    stringResource(it),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DocumentResult(r: DocumentResponse) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                r.docType,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }

        Text(r.summary, style = MaterialTheme.typography.bodyLarge)

        // Deadline and amount are the two things people actually scan for.
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            r.amount?.let { KeyFact(stringResource(R.string.doc_amount), it, Modifier.weight(1f)) }
            r.deadline?.let { KeyFact(stringResource(R.string.doc_deadline), it, Modifier.weight(1f)) }
        }

        if (r.actions.isNotEmpty()) {
            BulletBlock(stringResource(R.string.doc_actions), r.actions, Icons.Filled.CheckCircle, DosymBlue)
        }
        if (r.warnings.isNotEmpty()) {
            BulletBlock(
                stringResource(R.string.doc_warnings),
                r.warnings,
                Icons.Filled.WarningAmber,
                MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun KeyFact(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(14.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(3.dp))
        Text(value, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun BulletBlock(title: String, items: List<String>, icon: ImageVector, tint: Color) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        items.forEach { item ->
            Row(Modifier.padding(vertical = 4.dp)) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(9.dp))
                Text(item, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private fun readAsBase64(context: Context, uri: Uri): String? =
    runCatching {
        context.contentResolver.openInputStream(uri)?.use {
            Base64.encodeToString(it.readBytes(), Base64.NO_WRAP)
        }
    }.getOrNull()
