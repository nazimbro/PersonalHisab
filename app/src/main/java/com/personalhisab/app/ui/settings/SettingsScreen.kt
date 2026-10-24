package com.personalhisab.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import com.personalhisab.app.R
import com.personalhisab.app.ui.AppState
import com.personalhisab.app.ui.BackupEvent
import com.personalhisab.app.ui.HisabViewModel
import com.personalhisab.app.ui.auth.AuthViewModel
import com.personalhisab.app.ui.components.*
import com.personalhisab.app.ui.theme.ThemeMode
import java.time.LocalDate

@Composable
fun SettingsScreen(
    state: AppState, vm: HisabViewModel, authVm: AuthViewModel, onOpenAccount: (() -> Unit)?, onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme by vm.themeMode.collectAsStateWithLifecycle()
    val backupEvent by vm.backupEvent.collectAsStateWithLifecycle()
    val user by authVm.user.collectAsStateWithLifecycle()
    val bengali = isBengali()
    var editNick by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingImport = uri
    }

    Column(modifier.fillMaxSize()) {
        ScreenHeader(stringResource(R.string.settings), onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (onOpenAccount != null) {
                HisabCard(Modifier.clickable(onClick = onOpenAccount)) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Icon(Icons.Filled.AccountCircle, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(stringResource(R.string.account_title), style = MaterialTheme.typography.titleMedium)
                            Text(user?.email.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            HisabCard {
                Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(bengali, { setLanguage("bn") }, { Text("বাংলা") })
                    FilterChip(!bengali, { setLanguage("en") }, { Text("English") })
                }
            }

            HisabCard {
                Text(stringResource(R.string.theme), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { m ->
                        FilterChip(theme == m, { vm.setTheme(m) }, {
                            Text(stringResource(when (m) { ThemeMode.SYSTEM -> R.string.theme_system; ThemeMode.LIGHT -> R.string.theme_light; ThemeMode.DARK -> R.string.theme_dark }))
                        })
                    }
                }
            }

            HisabCard(Modifier.clickable { editNick = true }) {
                Text(stringResource(R.string.home_edit_nickname), style = MaterialTheme.typography.titleMedium)
                Text(state.nickname.ifBlank { "-" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            HisabCard {
                Text(stringResource(R.string.backup_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.backup_description), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ exportLauncher.launch("PersonalHisab-backup-${LocalDate.now()}.json") }) { Text(stringResource(R.string.backup_export)) }
                    OutlinedButton({ importLauncher.launch(arrayOf("*/*")) }) { Text(stringResource(R.string.backup_import)) }
                }
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.local_data_warning), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            HisabCard {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.settings_version, version), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(72.dp))
        }
    }

    if (editNick) {
        var text by remember { mutableStateOf(state.nickname) }
        AlertDialog(
            onDismissRequest = { editNick = false },
            title = { Text(stringResource(R.string.home_edit_nickname)) },
            text = { OutlinedTextField(text, { text = it.take(30) }, singleLine = true) },
            confirmButton = { TextButton({ vm.saveNickname(text); editNick = false }) { Text(stringResource(R.string.action_save)) } },
            dismissButton = { TextButton({ editNick = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    pendingImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text(stringResource(R.string.backup_import)) },
            text = { Text(stringResource(R.string.backup_import_confirm)) },
            confirmButton = { TextButton({ vm.importBackup(uri); pendingImport = null }) { Text(stringResource(R.string.backup_import_action)) } },
            dismissButton = { TextButton({ pendingImport = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    backupEvent?.let { event ->
        AlertDialog(
            onDismissRequest = vm::dismissBackupEvent,
            text = {
                Text(
                    when (event) {
                        is BackupEvent.Exported -> stringResource(R.string.backup_exported)
                        is BackupEvent.Imported -> stringResource(R.string.backup_imported, event.added)
                        is BackupEvent.Failed -> stringResource(event.message)
                    }
                )
            },
            confirmButton = { TextButton(vm::dismissBackupEvent) { Text(stringResource(R.string.action_ok)) } },
        )
    }
}

/** AppCompat stores the choice, recreates the activity and restores it on the next launch. */
private fun setLanguage(tag: String) {
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
}
