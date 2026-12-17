/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * AbraFit: in-app updater UI, ported from Abraham's Exynos (CapCraft) app.
 */

package org.librefit.update

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

/**
 * Looks for new releases while AbraFit is on screen (right away, then every minute) and shows the
 * "Actualizar" box when there is one. Put it once, over the app.
 */
@Composable
fun UpdateHost() {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                Updater.check(context)
                delay(60_000)
            }
        }
    }

    val state by Updater.state.collectAsState()
    val start: () -> Unit = {
        if (!context.packageManager.canRequestPackageInstalls()) {
            // once: "allow from this source" for AbraFit, then come back and tap Actualizar again
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } else {
            Updater.install(context)
        }
    }

    when (val s = state) {
        UpdateState.Idle -> {}
        is UpdateState.Available -> UpdateDialog(
            title = "Nueva versión disponible",
            body = "AbraFit ${s.info.versionName}" + sizeText(if (s.info.deltaUrl != null) s.info.deltaSize else s.info.size),
            notes = s.info.notes,
            dismiss = "Después",
            confirm = "Actualizar",
            onDismiss = Updater::postpone,
            onConfirm = start,
        )
        is UpdateState.Downloading -> UpdateDialog(
            title = "Descargando ${s.info.versionName}",
            body = "${(s.progress * 100).toInt()} %" + if (s.speed > 0) "  ·  ${speedText(s.speed)}" else "",
            progress = s.progress,
            dismiss = "Cancelar",
            onDismiss = Updater::cancel,
        )
        is UpdateState.Installing -> UpdateDialog(
            title = "Instalando ${s.info.versionName}",
            body = "AbraFit se cerrará un momento y te avisará cuando esté lista.",
            progress = null,
        )
        is UpdateState.Failed -> UpdateDialog(
            title = "No se pudo actualizar",
            body = s.message,
            dismiss = "Cerrar",
            confirm = "Reintentar",
            onDismiss = Updater::dismissFailure,
            onConfirm = start,
        )
    }
}

@Composable
private fun UpdateDialog(
    title: String,
    body: String,
    notes: String = "",
    progress: Float? = -1f,
    dismiss: String? = null,
    confirm: String? = null,
    onDismiss: () -> Unit = {},
    onConfirm: () -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = { if (dismiss != null) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = dismiss != null, dismissOnClickOutside = false),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(body)
                if (notes.isNotEmpty()) {
                    Text("Novedades", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(notes, style = MaterialTheme.typography.bodySmall)
                }
                // progress: null = unknown length (installing), -1 = none, 0..1 = download
                if (progress == null) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                } else if (progress >= 0f) {
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            if (confirm != null) {
                TextButton(onClick = onConfirm) { Text(confirm, fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = {
            if (dismiss != null) {
                TextButton(onClick = onDismiss) { Text(dismiss) }
            }
        },
    )
}

/** 3.2 MB/s, or 640 KB/s when slower. */
private fun speedText(bytesPerSecond: Long): String =
    if (bytesPerSecond >= 1_000_000) String.format(java.util.Locale.US, "%.1f MB/s", bytesPerSecond / 1e6)
    else "${bytesPerSecond / 1000} KB/s"

/** " · 0.5 MB" for what is about to be downloaded; nothing when the size is not known. */
private fun sizeText(bytes: Long): String = when {
    bytes <= 0 -> ""
    bytes < 10_000_000 -> String.format(java.util.Locale.US, " · %.1f MB", bytes / 1e6)
    else -> " · ${bytes / 1_000_000} MB"
}
