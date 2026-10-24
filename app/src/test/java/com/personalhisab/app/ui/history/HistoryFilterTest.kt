package com.personalhisab.app.ui.history

import com.personalhisab.app.data.local.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class HistoryFilterTest {
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 10, 20)
    private fun at(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).atStartOfDay(zone).toInstant().toEpochMilli() + 3_600_000

    private fun tx(id: String, type: String, wallet: String, millis: Long, to: String? = null, cat: String? = null, desc: String = "", note: String = "", amount: Long = 50_000) =
        TransactionEntity(id, type, amount, wallet, to, cat, millis, true, desc, note, null, false, millis, millis)

    private val list = listOf(
        tx("a", "EXPENSE", "cash", at(2026, 10, 20), cat = "food", desc = "Lunch"),
        tx("b", "INCOME", "bank", at(2026, 10, 10), cat = "salary", note = "October pay"),
        tx("c", "TRANSFER", "cash", at(2026, 9, 15), to = "bank", amount = 120_000),
    )
    private val names = mapOf<String?, String>("food" to "Food", "salary" to "Salary")

    private fun run(f: HistoryFilter) = HistoryFilters.apply(list, f, names, today, zone).map { it.id }

    @Test fun noFilter_returnsEverything() = assertEquals(listOf("a", "b", "c"), run(HistoryFilter()))

    @Test fun typeFilter() {
        assertEquals(listOf("a"), run(HistoryFilter(type = TypeFilter.EXPENSE)))
        assertEquals(listOf("c"), run(HistoryFilter(type = TypeFilter.TRANSFER)))
    }

    @Test fun walletFilter_matchesSourceAndDestination() {
        assertEquals(listOf("b", "c"), run(HistoryFilter(walletId = "bank")))
        assertEquals(listOf("a", "c"), run(HistoryFilter(walletId = "cash")))
    }

    @Test fun periodFilter() {
        assertEquals(listOf("a"), run(HistoryFilter(period = PeriodFilter.WEEK)))
        assertEquals(listOf("a", "b"), run(HistoryFilter(period = PeriodFilter.THIS_MONTH)))
        assertEquals(listOf("c"), run(HistoryFilter(period = PeriodFilter.LAST_MONTH)))
    }

    @Test fun search_matchesDescriptionNoteCategoryAndAmount_ignoringCase() {
        assertEquals(listOf("a"), run(HistoryFilter(query = "lunch")))
        assertEquals(listOf("b"), run(HistoryFilter(query = "PAY")))
        assertEquals(listOf("b"), run(HistoryFilter(query = "salary")))
        assertEquals(listOf("c"), run(HistoryFilter(query = "1200")))
    }

    @Test fun filtersCombine() {
        assertEquals(emptyList<String>(), run(HistoryFilter(type = TypeFilter.INCOME, period = PeriodFilter.WEEK)))
        assertEquals(listOf("b"), run(HistoryFilter(type = TypeFilter.INCOME, period = PeriodFilter.THIS_MONTH, query = "oct")))
    }
}
