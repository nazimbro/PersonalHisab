package com.personalhisab.app.ui.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personalhisab.app.R
import com.personalhisab.app.data.cloud.SyncState
import com.personalhisab.app.ui.components.formatDateTime

@Composable
fun AccountDialog(vm: AuthViewModel, onDismiss: () -> Unit) {
    val user by vm.user.collectAsStateWithLifecycle()
    val sync by vm.syncState.collectAsStateWithLifecycle()
    val step by vm.signOutStep.collectAsStateWithLifecycle()

    AlertDialog(
        onDismissRequest = { vm.cancelSignOut(); onDismiss() },
        title = { Text(stringResource(R.string.account_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(user?.email.orEmpty(), style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (sync is SyncState.Syncing || step == SignOutStep.CHECKING) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(syncLabel(sync), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton({ vm.syncNow() }, enabled = sync !is SyncState.Syncing) { Text(stringResource(R.string.account_sync_now)) }
                if (step == SignOutStep.CONFIRM) {
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.account_signout_unsynced), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (step == SignOutStep.CONFIRM) {
                TextButton({ vm.signOut(force = true) }) { Text(stringResource(R.string.account_sign_out_anyway), color = MaterialTheme.colorScheme.error) }
            } else {
                TextButton({ vm.signOut() }, enabled = step != SignOutStep.CHECKING) { Text(stringResource(R.string.account_sign_out)) }
            }
        },
        dismissButton = { TextButton({ vm.cancelSignOut(); onDismiss() }) { Text(stringResource(R.string.account_close)) } },
    )
}

@Composable
private fun syncLabel(s: SyncState): String = when (s) {
    is SyncState.Idle -> stringResource(R.string.sync_idle)
    is SyncState.Syncing -> stringResource(R.string.sync_running)
    is SyncState.Done -> stringResource(R.string.sync_done, formatDateTime(s.at, true))
    is SyncState.Failed -> stringResource(s.message)
}
