package com.personalhisab.app.data.cloud

import com.personalhisab.app.data.local.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudMapperTest {
    @Test fun wallet_roundTrips() {
        val w = WalletEntity("w1", "Cash", "cash", 150_000L, archived = true, createdAt = 10L, updatedAt = 20L)
        assertEquals(w, CloudMapper.walletFrom(CloudMapper.walletToMap(w)))
    }

    @Test fun transaction_roundTrips_includingNulls() {
        val t = TransactionEntity("t1", "TRANSFER", 50_000L, "w1", "w2", null, 99L, true, "d", "n", "g1", false, 1L, 2L)
        assertEquals(t, CloudMapper.transactionFrom(CloudMapper.transactionToMap(t)))
        val plain = t.copy(toWalletId = null, groupId = null)
        assertEquals(plain, CloudMapper.transactionFrom(CloudMapper.transactionToMap(plain)))
    }

    @Test fun firestoreStyleNumbers_areAccepted() {
        // Firestore may return Long or Int for integers; both must parse.
        val m: Map<String, Any?> = mapOf("id" to "b1", "year" to 2026L, "month" to 10, "categoryId" to null, "limitAmount" to 500_000, "updatedAt" to 5)
        val b = CloudMapper.budgetFrom(m)!!
        assertEquals(2026, b.year); assertEquals(10, b.month); assertEquals(500_000L, b.limitAmount); assertNull(b.categoryId)
    }

    @Test fun malformedDocuments_returnNull() {
        assertNull(CloudMapper.walletFrom(mapOf("id" to "w1")))                       // missing fields
        assertNull(CloudMapper.transactionFrom(mapOf("id" to "t", "amount" to "abc"))) // wrong type
    }

    @Test fun category_goal_allocation_roundTrip() {
        val c = CategoryEntity("builtin_income_salary", "", "salary", "INCOME", "work", false, false, 7L)
        assertEquals(c, CloudMapper.categoryFrom(CloudMapper.categoryToMap(c)))
        val g = SavingsGoalEntity("g1", "Laptop", 8_000_000L, 123L, false, 1L, 2L)
        assertEquals(g, CloudMapper.goalFrom(CloudMapper.goalToMap(g)))
        val a = SavingsAllocationEntity("a1", "g1", -2_500L, 9L, "withdraw", 3L)
        assertEquals(a, CloudMapper.allocationFrom(CloudMapper.allocationToMap(a)))
    }
}

class AuthValidatorTest {
    @Test fun email_validation() {
        assertTrue(AuthValidator.isValidEmail("nazim@example.com"))
        assertTrue(AuthValidator.isValidEmail("  first.last+tag@mail.co.bd "))
        assertFalse(AuthValidator.isValidEmail("nazim@"))
        assertFalse(AuthValidator.isValidEmail("nazim.example.com"))
        assertFalse(AuthValidator.isValidEmail(""))
    }

    @Test fun password_validation() {
        assertTrue(AuthValidator.isValidPassword("123456"))
        assertFalse(AuthValidator.isValidPassword("12345"))
    }
}
