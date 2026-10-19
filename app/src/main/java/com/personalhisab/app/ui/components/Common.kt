package com.personalhisab.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personalhisab.app.R
import com.personalhisab.app.data.local.CategoryEntity
import com.personalhisab.app.data.local.TransactionEntity
import com.personalhisab.app.domain.Money
import com.personalhisab.app.ui.theme.HisabTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable fun isBengali(): Boolean = LocalConfiguration.current.locales[0].language == "bn"
@Composable fun moneyText(amount: Long, decimals: Boolean = true) = Money.format(amount, isBengali(), decimals)

@Composable
fun categoryLabel(c: CategoryEntity?): String {
    if (c == null) return stringResource(R.string.cat_other_expense)
    val key = c.nameKey ?: return c.name
    val ctx = LocalContext.current
    val id = ctx.resources.getIdentifier("cat_$key", "string", ctx.packageName)
    return if (id != 0) stringResource(id) else key
}

@Composable
fun walletPresetName(key: String): String {
    val ctx = LocalContext.current
    val id = ctx.resources.getIdentifier("wallet_$key", "string", ctx.packageName)
    return if (id != 0) stringResource(id) else key
}

fun formatDateTime(millis: Long, withTime: Boolean): String =
    SimpleDateFormat(if (withTime) "d MMM yyyy, hh:mm a" else "d MMM yyyy", Locale.getDefault()).format(Date(millis))

fun formatDayShort(millis: Long): String = SimpleDateFormat("EEE", Locale.getDefault()).format(Date(millis))

val iconMap: Map<String, ImageVector> = mapOf(
    "work" to Icons.Filled.Work, "business" to Icons.Filled.Business, "laptop" to Icons.Filled.Laptop,
    "gift" to Icons.Filled.CardGiftcard, "refund" to Icons.Filled.Replay, "more" to Icons.Filled.MoreHoriz,
    "food" to Icons.Filled.Restaurant, "bus" to Icons.Filled.DirectionsBus, "shopping" to Icons.Filled.ShoppingBag,
    "phone" to Icons.Filled.PhoneAndroid, "wifi" to Icons.Filled.Wifi, "bill" to Icons.Filled.Receipt,
    "school" to Icons.Filled.School, "health" to Icons.Filled.LocalHospital, "family" to Icons.Filled.FamilyRestroom,
    "movie" to Icons.Filled.Movie, "transfer" to Icons.Filled.SwapHoriz,
    "cash" to Icons.Filled.Payments, "mobile" to Icons.Filled.PhoneAndroid, "bank" to Icons.Filled.AccountBalance,
    "wallet" to Icons.Filled.AccountBalanceWallet, "card" to Icons.Filled.CreditCard, "savings" to Icons.Filled.Savings,
)
val walletIconKeys = listOf("cash", "mobile", "bank", "wallet", "card", "savings")
fun iconFor(key: String) = iconMap[key] ?: Icons.Filled.MoreHoriz

@Composable
fun IconBadge(icon: ImageVector, modifier: Modifier = Modifier, tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary) {
    Box(
        modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp)) }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        action?.invoke()
    }
}

@Composable
fun HisabCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)).padding(16.dp),
        content = content,
    )
}

@Composable
fun EmptyState(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        IconBadge(icon)
        Spacer(Modifier.height(12.dp))
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun GradientProgress(progress: Float, modifier: Modifier = Modifier, warn: Boolean = false) {
    val track = MaterialTheme.colorScheme.outline
    val brush = if (warn) androidx.compose.ui.graphics.SolidColor(HisabTheme.colors.expense) else HisabTheme.colors.accentGradient
    Canvas(modifier.fillMaxWidth().height(10.dp)) {
        drawRoundRect(track, size = size, cornerRadius = CornerRadius(size.height / 2))
        val w = size.width * progress.coerceIn(0f, 1f)
        if (w > 0f) drawRoundRect(brush, size = Size(w, size.height), cornerRadius = CornerRadius(size.height / 2))
    }
}

/** Native Compose bar chart. [labels] are shown under the bars; [values] are poisha. */
@Composable
fun SpendingBarChart(values: List<Long>, labels: List<String>, modifier: Modifier = Modifier) {
    val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val brush = HisabTheme.colors.accentGradient
    val track = MaterialTheme.colorScheme.outline
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val n = values.size.coerceAtLeast(1)
            val slot = size.width / n
            val barW = slot * 0.5f
            values.forEachIndexed { i, v ->
                val h = if (v == 0L) 4.dp.toPx() else (size.height * v / max).coerceAtLeast(8.dp.toPx())
                val x = i * slot + (slot - barW) / 2
                drawRoundRect(if (v == 0L) androidx.compose.ui.graphics.SolidColor(track) else brush,
                    topLeft = Offset(x, size.height - h), size = Size(barW, h), cornerRadius = CornerRadius(8.dp.toPx()))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            labels.forEach {
                Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

@Composable
fun TransactionRow(
    t: TransactionEntity, category: CategoryEntity?, walletName: String, toWalletName: String?,
    modifier: Modifier = Modifier,
) {
    val colors = HisabTheme.colors
    val isTransfer = t.type == "TRANSFER"
    val isIncome = t.type == "INCOME"
    val amountColor = when { isTransfer -> MaterialTheme.colorScheme.primary; isIncome -> colors.income; else -> colors.expense }
    val sign = when { isTransfer -> ""; isIncome -> "+ "; else -> "- " }
    val title = when {
        isTransfer -> t.description.ifBlank { stringResource(R.string.type_transfer) }
        t.isTransferFee -> stringResource(R.string.tx_fee)
        else -> t.description.ifBlank { categoryLabel(category) }
    }
    val sub = if (isTransfer && toWalletName != null) stringResource(R.string.transfer_to, walletName, toWalletName) else walletName
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(if (isTransfer) iconFor("transfer") else iconFor(category?.iconKey ?: "more"), tint = amountColor)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Text("$sub · ${formatDateTime(t.epochMillis, t.hasTime)}", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        Text(sign + moneyText(t.amount), color = amountColor, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
    }
}
