package io.github.thorleds

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Enregistre les créations, ambiances et favoris dans un fichier choisi par l'utilisateur, ou les relit. */
@Composable
internal fun BackupSection(store: LedStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<(@Composable () -> String)?>(null) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) scope.launch { 
            val saved = withContext(Dispatchers.IO) { Backups.write(context, uri, store.backup()) }
            message = { stringResource(if (saved) R.string.backup_saved else R.string.backup_failed) }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val backup = withContext(Dispatchers.IO) { Backups.read(context, uri) }
            if (backup == null) message = { stringResource(R.string.backup_invalid) }
            else store.restore(backup).let { merge -> message = { describe(merge) } }
        }
    }
    Section(stringResource(R.string.backup)) {
        Text(stringResource(R.string.backup_hint), color = Muted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                { open({ message = { stringResource(R.string.no_files_app) } }) { export.launch("thor-leds-${LocalDate.now()}.txt") } }, Modifier.focusRing(CircleShape),
            ) { Text(stringResource(R.string.export_file)) }
            TextButton({ open({ message = { stringResource(R.string.no_files_app) } }) { import.launch(arrayOf("*/*")) } }, Modifier.focusRing(CircleShape)) { Text(stringResource(R.string.import_file)) }
        }
        message?.let { Text(it()) }
    }
}

private fun open(onError: () -> Unit, launch: () -> Unit) = try {
    launch()
} catch (_: android.content.ActivityNotFoundException) {
    onError()
}

internal object Backups {
    fun write(context: Context, uri: Uri, backup: Backup): Boolean = runCatching {
        // « wt » : un ancien fichier plus long ne doit pas laisser de restes.
        context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(backup.encode().toByteArray()) }
    }.isSuccess

    fun read(context: Context, uri: Uri): Backup? = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)!!.use { it.readNBytes(Backup.MAX_BYTES + 1) }
        if (bytes.size > Backup.MAX_BYTES) null else Backup.decode(bytes.decodeToString())
    }.getOrNull()
}

@Composable
private fun describe(merge: Backup.Merge) = when {
    merge.skipped > 0 -> stringResource(R.string.imported_partly, merge.added, merge.skipped)
    merge.added > 0 -> stringResource(R.string.imported, merge.added)
    else -> stringResource(R.string.imported_nothing)
}
