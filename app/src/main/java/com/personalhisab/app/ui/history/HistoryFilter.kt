package com.personalhisab.app.ui.history

import com.personalhisab.app.data.local.TransactionEntity
import java.time.LocalDate
import java.time.ZoneId

enum class TypeFilter { ALL, INCOME, EXPENSE, TRANSFER }

enum class PeriodFilter { ALL, WEEK, THIS_MONTH, LAST_MONTH }

data class HistoryFilter(
    val query: String = "",
    val type: TypeFilter = TypeFilter.ALL,
    val period: PeriodFilter = PeriodFilter.ALL,
    val walletId: String? = null,
) {
    val isActive: Boolean
        get() = query.isNotBlank() || type != TypeFilter.ALL || period != PeriodFilter.ALL || walletId != null
}

/** Pure filtering logic (no Android) so it can be unit-tested. */
object HistoryFilters {
    /** [start, end) in epoch millis for the period, or null for "all time". */
    fun range(period: PeriodFilter, today: LocalDate, zone: ZoneId): Pair<Long, Long>? {
        fun start(d: LocalDate) = d.atStartOfDay(zone).toInstant().toEpochMilli()
        val firstOfMonth = today.withDayOfMonth(1)
        return when (period) {
            PeriodFilter.ALL -> null
            PeriodFilter.WEEK -> start(today.minusDays(6)) to start(today.plusDays(1))
            PeriodFilter.THIS_MONTH -> start(firstOfMonth) to start(firstOfMonth.plusMonths(1))
            PeriodFilter.LAST_MONTH -> start(firstOfMonth.minusMonths(1)) to start(firstOfMonth)
        }
    }

    fun apply(
        txs: List<TransactionEntity>, filter: HistoryFilter, categoryNames: Map<String?, String>,
        today: LocalDate, zone: ZoneId,
    ): List<TransactionEntity> {
        val q = filter.query.trim()
        val bounds = range(filter.period, today, zone)
        return txs.filter { t ->
            (filter.type == TypeFilter.ALL || t.type == filter.type.name) &&
                (filter.walletId == null || t.walletId == filter.walletId || t.toWalletId == filter.walletId) &&
                (bounds == null || (t.epochMillis >= bounds.first && t.epochMillis < bounds.second)) &&
                (q.isEmpty() || matches(t, q, categoryNames))
        }
    }

    private fun matches(t: TransactionEntity, q: String, categoryNames: Map<String?, String>): Boolean =
        t.description.contains(q, ignoreCase = true) ||
            t.note.contains(q, ignoreCase = true) ||
            categoryNames[t.categoryId]?.contains(q, ignoreCase = true) == true ||
            (t.amount / 100).toString().contains(q)
}
