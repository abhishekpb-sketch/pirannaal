package app.pirannaal.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pirannaal.BuildConfig
import app.pirannaal.R
import app.pirannaal.update.Updater
import java.io.File

sealed interface UpdateState {
    data object Idle : UpdateState
    data class Available(val release: Updater.Release) : UpdateState
    data class Downloading(val release: Updater.Release, val progress: Float) : UpdateState
    data class NeedsPermission(val release: Updater.Release, val apk: File) : UpdateState
    data class Failed(val release: Updater.Release) : UpdateState
}

/** Shown over the app whenever a newer version is published on GitHub. */
@Composable
fun UpdateDialog(vm: MainViewModel) {
    val ctx = LocalContext.current
    val state by vm.update.collectAsStateWithLifecycle()
    when (val s = state) {
        UpdateState.Idle -> Unit
        is UpdateState.Available -> AlertDialog(
            onDismissRequest = { vm.dismissUpdate() },
            title = { Text(stringResource(R.string.update_title)) },
            text = {
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.update_body, s.release.version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodyLarge)
                    if (s.release.notes.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(s.release.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = { Button(onClick = { vm.downloadUpdate(ctx, s.release) }) { Text(stringResource(R.string.update_now)) } },
            dismissButton = { TextButton(onClick = { vm.dismissUpdate() }) { Text(stringResource(R.string.later)) } },
        )
        is UpdateState.Downloading -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.update_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.downloading, (s.progress * 100).toInt()))
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {},
        )
        is UpdateState.NeedsPermission -> AlertDialog(
            onDismissRequest = { vm.dismissUpdate() },
            title = { Text(stringResource(R.string.update_title)) },
            text = { Text(stringResource(R.string.allow_installs)) },
            confirmButton = { Button(onClick = { Updater.openInstallPermission(ctx) }) { Text(stringResource(R.string.allow)) } },
            dismissButton = { TextButton(onClick = { vm.dismissUpdate() }) { Text(stringResource(R.string.later)) } },
        )
        is UpdateState.Failed -> AlertDialog(
            onDismissRequest = { vm.dismissUpdate() },
            title = { Text(stringResource(R.string.update_title)) },
            text = { Text(stringResource(R.string.update_failed)) },
            confirmButton = { Button(onClick = { vm.downloadUpdate(ctx, s.release) }) { Text(stringResource(R.string.retry)) } },
            dismissButton = { TextButton(onClick = { vm.dismissUpdate() }) { Text(stringResource(R.string.later)) } },
        )
    }
}
