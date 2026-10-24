package com.personalhisab.app.ui.savings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.personalhisab.app.R
import com.personalhisab.app.data.local.SavingsGoalEntity
import com.personalhisab.app.domain.Money
import com.personalhisab.app.ui.AppState
import com.personalhisab.app.ui.GoalUi
import com.personalhisab.app.ui.SaveResult
import com.personalhisab.app.ui.components.*
import com.personalhisab.app.ui.theme.HisabTheme
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

private sealed interface GoalDialog {
    data object Create : GoalDialog
    data class Edit(val goal: SavingsGoalEntity) : GoalDialog
    data class Allocate(val goalId: String, val withdraw: Boolean) : GoalDialog
}

@Composable
fun SavingsScreen(
    state: AppState, onBack: () -> Unit,
    onAdd: (String, Long?, Long?, (SaveResult) -> Unit) -> Unit,
    onEdit: (SavingsGoalEntity, String, Long?, Long?, (SaveResult) -> Unit) -> Unit,
    onArchive: (SavingsGoalEntity, Boolean, (SaveResult) -> Unit) -> Unit,
    onAllocate: (String, Long?, Boolean, String, (SaveResult) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dialog by remember { mutableStateOf<GoalDialog?>(null) }
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<Int?>(null) }
    val active = state.goals.filter { !it.goal.archived }
    val archived = state.goals.filter { it.goal.archived }

    Column(modifier.fillMaxSize()) {
        ScreenHeader(stringResource(R.string.more_savings), onBack) {
            FilledTonalButton({ dialog = GoalDialog.Create }) {
                Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.savings_new_goal))
            }
        }
        LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                HisabCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(stringResource(R.string.total_savings), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(moneyText(state.summary.totalSavings), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                            Text(stringResource(R.string.available_balance), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(moneyText(state.summary.availableBalance), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
            message?.let { m -> item { Text(stringResource(m), color = MaterialTheme.colorScheme.error) } }
            if (active.isEmpty()) item { HisabCard { EmptyState(Icons.Filled.Savings, stringResource(R.string.home_goal_none)) } }
            items(active, key = { it.goal.id }) { g ->
                GoalCard(
                    g, state, expanded = expandedId == g.goal.id, onToggle = { expandedId = if (expandedId == g.goal.id) null else g.goal.id },
                    onAllocate = { dialog = GoalDialog.Allocate(g.goal.id, false) }, onWithdraw = { dialog = GoalDialog.Allocate(g.goal.id, true) },
                    onEdit = { dialog = GoalDialog.Edit(g.goal) },
                    onArchive = { onArchive(g.goal, true) { r -> message = (r as? SaveResult.Error)?.message } },
                )
            }
            if (archived.isNotEmpty()) {
                item { Text(stringResource(R.string.savings_archived), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
                items(archived, key = { it.goal.id }) { g ->
                    HisabCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text(g.goal.name, style = MaterialTheme.typography.titleMedium)
                            TextButton({ onArchive(g.goal, false) { r -> message = (r as? SaveResult.Error)?.message } }) { Text(stringResource(R.string.wallet_restore)) }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(88.dp)) }
        }
    }

    when (val d = dialog) {
        null -> Unit
        GoalDialog.Create -> GoalEditDialog(null, { dialog = null }) { name, target, date, done -> onAdd(name, target, date, done) }
        is GoalDialog.Edit -> GoalEditDialog(d.goal, { dialog = null }) { name, target, date, done -> onEdit(d.goal, name, target, date, done) }
        is GoalDialog.Allocate -> AllocateDialog(d.withdraw, { dialog = null }) { amount, note, done -> onAllocate(d.goalId, amount, d.withdraw, note, done) }
    }
}

@Composable
private fun GoalCard(
    g: GoalUi, state: AppState, expanded: Boolean, onToggle: () -> Unit,
    onAllocate: () -> Unit, onWithdraw: () -> Unit, onEdit: () -> Unit, onArchive: () -> Unit,
) {
    val target = g.goal.targetAmount
    val progress = if (target > 0) g.allocated.toFloat() / target.toFloat() else 0f
    val entries = remember(state.allocations, g.goal.id) {
        state.allocations.filter { it.goalId == g.goal.id }.sortedByDescending { it.epochMillis }
    }
    HisabCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(g.goal.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text((progress * 100).toInt().toString() + "%", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(8.dp))
        GradientProgress(progress)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.spent_of, moneyText(g.allocated, false), moneyText(target, false)), style = MaterialTheme.typography.bodyMedium)
        g.goal.targetDate?.let {
            Text(stringResource(R.string.savings_target_date, formatDateTime(it, false)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onAllocate) { Text(stringResource(R.string.savings_set_aside)) }
            OutlinedButton(onWithdraw, enabled = g.allocated > 0) { Text(stringResource(R.string.savings_take_back)) }
        }
        Row {
            TextButton(onToggle) { Text(stringResource(if (expanded) R.string.savings_hide_history else R.string.savings_show_history)) }
            TextButton(onEdit) { Text(stringResource(R.string.action_edit)) }
            TextButton(onArchive) { Text(stringResource(R.string.wallet_archive)) }
        }
        if (expanded) {
            if (entries.isEmpty()) Text(stringResource(R.string.savings_no_history), color = MaterialTheme.colorScheme.onSurfaceVariant)
            entries.forEach { e ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatDateTime(e.epochMillis, true) + if (e.note.isNotBlank()) " · " + e.note else "", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                    Text(
                        (if (e.amount > 0) "+ " else "- ") + moneyText(kotlin.math.abs(e.amount), false), style = MaterialTheme.typography.labelLarge,
                        color = if (e.amount > 0) HisabTheme.colors.income else HisabTheme.colors.expense,
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalEditDialog(
    goal: SavingsGoalEntity?, onDismiss: () -> Unit,
    onSave: (String, Long?, Long?, (SaveResult) -> Unit) -> Unit,
) {
    var name by remember { mutableStateOf(goal?.name.orEmpty()) }
    var target by remember { mutableStateOf(goal?.let { Money.plain(it.targetAmount) } ?: "") }
    var date by remember { mutableStateOf(goal?.targetDate) }
    var showDate by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (goal == null) R.string.savings_new_goal else R.string.savings_edit_goal)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it.take(40); error = null }, singleLine = true, label = { Text(stringResource(R.string.savings_goal_name)) })
                OutlinedTextField(
                    target, { target = it; error = null }, singleLine = true, label = { Text(stringResource(R.string.savings_target_amount)) },
                    prefix = { Text("৳") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                OutlinedButton({ showDate = true }, Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.CalendarMonth, null); Spacer(Modifier.width(8.dp))
                    Text(date?.let { formatDateTime(it, false) } ?: stringResource(R.string.savings_no_target_date))
                }
                if (date != null) TextButton({ date = null }) { Text(stringResource(R.string.savings_clear_date)) }
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton({
                onSave(name, Money.parse(target), date) { r -> when (r) { SaveResult.Ok -> onDismiss(); is SaveResult.Error -> error = r.message } }
            }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
    if (showDate) DatePickerDialogSimple(date, { showDate = false }) { date = it; showDate = false }
}

@Composable
private fun AllocateDialog(withdraw: Boolean, onDismiss: () -> Unit, onSave: (Long?, String, (SaveResult) -> Unit) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (withdraw) R.string.savings_take_back else R.string.savings_set_aside)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    amount, { amount = it; error = null }, singleLine = true, label = { Text(stringResource(R.string.field_amount)) },
                    prefix = { Text("৳") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                OutlinedTextField(note, { note = it.take(80) }, singleLine = true, label = { Text(stringResource(R.string.field_note)) })
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton({
                onSave(Money.parse(amount), note) { r -> when (r) { SaveResult.Ok -> onDismiss(); is SaveResult.Error -> error = r.message } }
            }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerDialogSimple(initial: Long?, onDismiss: () -> Unit, onPicked: (Long) -> Unit) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initial)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton({
                pickerState.selectedDateMillis?.let { utc ->
                    val d = Instant.ofEpochMilli(utc).atZone(ZoneOffset.UTC).toLocalDate()
                    onPicked(d.atTime(LocalTime.NOON).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                }
            }) { Text(stringResource(R.string.action_ok)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    ) { DatePicker(pickerState) }
}
