package com.personalhisab.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.personalhisab.app.R
import com.personalhisab.app.domain.Money

/** Title row with a back arrow, used by screens opened from the "More" tab. */
@Composable
fun ScreenHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) }
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

/**
 * Asks for one money amount. [onClear] (optional) shows an extra button, e.g. "remove budget".
 * The amount is parsed with [Money.parse] (no floating point) and must be greater than zero.
 */
@Composable
fun AmountDialog(
    title: String, initial: Long?, onDismiss: () -> Unit, onConfirm: (Long) -> Unit,
    onClear: (() -> Unit)? = null, clearLabel: String = "",
) {
    var text by remember { mutableStateOf(initial?.let { Money.plain(it) } ?: "") }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    text, { text = it; error = false }, singleLine = true,
                    label = { Text(stringResource(R.string.field_amount)) }, prefix = { Text("৳") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                if (error) Text(stringResource(R.string.error_amount_required), color = MaterialTheme.colorScheme.error)
                if (onClear != null) TextButton(onClear) { Text(clearLabel, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton({
                val value = Money.parse(text)
                if (value == null || value <= 0) error = true else onConfirm(value)
            }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
