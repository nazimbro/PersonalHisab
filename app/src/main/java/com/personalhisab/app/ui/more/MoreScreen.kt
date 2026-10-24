package com.personalhisab.app.ui.more

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.personalhisab.app.R
import com.personalhisab.app.ui.AppState
import com.personalhisab.app.ui.HisabViewModel
import com.personalhisab.app.ui.auth.AuthViewModel
import com.personalhisab.app.ui.budget.BudgetScreen
import com.personalhisab.app.ui.components.HisabCard
import com.personalhisab.app.ui.components.IconBadge
import com.personalhisab.app.ui.savings.SavingsScreen
import com.personalhisab.app.ui.settings.SettingsScreen

private enum class MoreDestination { MENU, BUDGETS, SAVINGS, SETTINGS }

/** The "More" tab: a small menu that opens Budgets, Savings goals and Settings. Back returns to the menu. */
@Composable
fun MoreScreen(
    state: AppState, vm: HisabViewModel, authVm: AuthViewModel, onOpenAccount: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var destination by rememberSaveable { mutableStateOf(MoreDestination.MENU) }
    BackHandler(enabled = destination != MoreDestination.MENU) { destination = MoreDestination.MENU }
    val toMenu = { destination = MoreDestination.MENU }

    when (destination) {
        MoreDestination.MENU -> Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.nav_more), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(4.dp))
            MenuRow(Icons.Filled.PieChart, R.string.more_budgets, R.string.more_budgets_hint) { destination = MoreDestination.BUDGETS }
            MenuRow(Icons.Filled.Savings, R.string.more_savings, R.string.more_savings_hint) { destination = MoreDestination.SAVINGS }
            MenuRow(Icons.Filled.Settings, R.string.settings, R.string.more_settings_hint) { destination = MoreDestination.SETTINGS }
        }
        MoreDestination.BUDGETS -> BudgetScreen(state, toMenu, vm::setBudget, vm::copyBudgets, modifier)
        MoreDestination.SAVINGS -> SavingsScreen(state, toMenu, vm::addGoal, vm::editGoal, vm::setGoalArchived, vm::allocate, modifier)
        MoreDestination.SETTINGS -> SettingsScreen(state, vm, authVm, onOpenAccount, toMenu, modifier)
    }
}

@Composable
private fun MenuRow(icon: ImageVector, @androidx.annotation.StringRes title: Int, @androidx.annotation.StringRes hint: Int, onClick: () -> Unit) {
    HisabCard(Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
