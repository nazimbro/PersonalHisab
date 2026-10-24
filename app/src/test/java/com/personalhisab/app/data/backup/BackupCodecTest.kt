package com.personalhisab.app.data.backup

import com.personalhisab.app.data.local.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupCodecTest {
    private val sample = BackupData(
        exportedAt = 1_700_000_000_000L,
        nickname = "Nazim",
        wallets = listOf(WalletEntity("w1", "Cash", "cash", 150_000L, false, 1L, 2L), WalletEntity("w2", "bKash", "mobile", 0L, true, 3L, 4L)),
        categories = listOf(CategoryEntity("builtin_income_salary", "", "salary", "INCOME", "work", false, false, 5L)),
        goals = listOf(SavingsGoalEntity("g1", "Laptop", 8_000_000L, null, false, 6L, 7L)),
        transactions = listOf(
            TransactionEntity("t1", "INCOME", 500_000L, "w1", null, "builtin_income_salary", 10L, true, "Pay", "", null, false, 11L, 12L),
            TransactionEntity("t2", "TRANSFER", 100_000L, "w1", "w2", null, 13L, false, "", "to bkash", "grp", false, 14L, 15L),
        ),
        allocations = listOf(SavingsAllocationEntity("a1", "g1", -2_500L, 16L, "withdraw", 17L)),
        budgets = listOf(BudgetEntity("b1", 2026, 10, null, 3_000_000L, 18L), BudgetEntity("b2", 2026, 10, "food", 500_000L, 19L)),
    )

    @Test fun encodeThenDecode_returnsTheSameData() {
        assertEquals(sample, BackupCodec.decode(BackupCodec.encode(sample)))
    }

    @Test fun emptyBackup_roundTrips() {
        val empty = BackupData(0L, "", emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        assertEquals(empty, BackupCodec.decode(BackupCodec.encode(empty)))
    }

    @Test fun invalidInput_isRejectedWithBackupFormatException() {
        val bad = listOf(
            "not json at all",
            "{}",
            """{"format":"something-else","version":1}""",
            """{"format":"${BackupCodec.FORMAT}","version":99}""",
            """{"format":"${BackupCodec.FORMAT}","version":1,"wallets":[{"id":"w1"}]}""", // record with missing fields
        )
        bad.forEach { text ->
            try {
                BackupCodec.decode(text)
                fail("Expected BackupFormatException for: $text")
            } catch (e: BackupFormatException) {
                assertTrue(e.message!!.isNotBlank())
            }
        }
    }
}
