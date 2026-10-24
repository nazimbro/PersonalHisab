package com.personalhisab.app.data.cloud

import com.personalhisab.app.data.local.*

/**
 * Explicit entity <-> Firestore map conversion. Parsing returns null for a malformed document
 * (it is skipped instead of crashing the whole sync). Every document carries "updatedAt" which
 * drives last-write-wins conflict resolution.
 */
internal object CloudMapper {
    private fun Map<String, Any?>.str(k: String) = this[k] as? String
    private fun Map<String, Any?>.long(k: String) = (this[k] as? Number)?.toLong()
    private fun Map<String, Any?>.int(k: String) = (this[k] as? Number)?.toInt()
    private fun Map<String, Any?>.bool(k: String) = this[k] as? Boolean

    // ---- wallets ----
    fun walletToMap(w: WalletEntity): Map<String, Any?> = mapOf(
        "id" to w.id, "name" to w.name, "iconKey" to w.iconKey, "openingBalance" to w.openingBalance,
        "archived" to w.archived, "createdAt" to w.createdAt, "updatedAt" to w.updatedAt,
    )

    fun walletFrom(m: Map<String, Any?>): WalletEntity? {
        return WalletEntity(
            id = m.str("id") ?: return null, name = m.str("name") ?: return null,
            iconKey = m.str("iconKey") ?: "cash", openingBalance = m.long("openingBalance") ?: return null,
            archived = m.bool("archived") ?: false, createdAt = m.long("createdAt") ?: return null,
            updatedAt = m.long("updatedAt") ?: return null,
        )
    }

    // ---- categories ----
    fun categoryToMap(c: CategoryEntity): Map<String, Any?> = mapOf(
        "id" to c.id, "name" to c.name, "nameKey" to c.nameKey, "kind" to c.kind, "iconKey" to c.iconKey,
        "isCustom" to c.isCustom, "archived" to c.archived, "updatedAt" to c.updatedAt,
    )

    fun categoryFrom(m: Map<String, Any?>): CategoryEntity? {
        return CategoryEntity(
            id = m.str("id") ?: return null, name = m.str("name") ?: "", nameKey = m.str("nameKey"),
            kind = m.str("kind") ?: return null, iconKey = m.str("iconKey") ?: "more",
            isCustom = m.bool("isCustom") ?: false, archived = m.bool("archived") ?: false,
            updatedAt = m.long("updatedAt") ?: return null,
        )
    }

    // ---- transactions ----
    fun transactionToMap(t: TransactionEntity): Map<String, Any?> = mapOf(
        "id" to t.id, "type" to t.type, "amount" to t.amount, "walletId" to t.walletId, "toWalletId" to t.toWalletId,
        "categoryId" to t.categoryId, "epochMillis" to t.epochMillis, "hasTime" to t.hasTime,
        "description" to t.description, "note" to t.note, "groupId" to t.groupId,
        "isTransferFee" to t.isTransferFee, "createdAt" to t.createdAt, "updatedAt" to t.updatedAt,
    )

    fun transactionFrom(m: Map<String, Any?>): TransactionEntity? {
        return TransactionEntity(
            id = m.str("id") ?: return null, type = m.str("type") ?: return null,
            amount = m.long("amount") ?: return null, walletId = m.str("walletId") ?: return null,
            toWalletId = m.str("toWalletId"), categoryId = m.str("categoryId"),
            epochMillis = m.long("epochMillis") ?: return null, hasTime = m.bool("hasTime") ?: true,
            description = m.str("description") ?: "", note = m.str("note") ?: "", groupId = m.str("groupId"),
            isTransferFee = m.bool("isTransferFee") ?: false, createdAt = m.long("createdAt") ?: return null,
            updatedAt = m.long("updatedAt") ?: return null,
        )
    }

    // ---- savings goals ----
    fun goalToMap(g: SavingsGoalEntity): Map<String, Any?> = mapOf(
        "id" to g.id, "name" to g.name, "targetAmount" to g.targetAmount, "targetDate" to g.targetDate,
        "archived" to g.archived, "createdAt" to g.createdAt, "updatedAt" to g.updatedAt,
    )

    fun goalFrom(m: Map<String, Any?>): SavingsGoalEntity? {
        return SavingsGoalEntity(
            id = m.str("id") ?: return null, name = m.str("name") ?: return null,
            targetAmount = m.long("targetAmount") ?: return null, targetDate = m.long("targetDate"),
            archived = m.bool("archived") ?: false, createdAt = m.long("createdAt") ?: return null,
            updatedAt = m.long("updatedAt") ?: return null,
        )
    }

    // ---- savings allocations ----
    fun allocationToMap(a: SavingsAllocationEntity): Map<String, Any?> = mapOf(
        "id" to a.id, "goalId" to a.goalId, "amount" to a.amount, "epochMillis" to a.epochMillis,
        "note" to a.note, "updatedAt" to a.updatedAt,
    )

    fun allocationFrom(m: Map<String, Any?>): SavingsAllocationEntity? {
        return SavingsAllocationEntity(
            id = m.str("id") ?: return null, goalId = m.str("goalId") ?: return null,
            amount = m.long("amount") ?: return null, epochMillis = m.long("epochMillis") ?: return null,
            note = m.str("note") ?: "", updatedAt = m.long("updatedAt") ?: return null,
        )
    }

    // ---- budgets ----
    fun budgetToMap(b: BudgetEntity): Map<String, Any?> = mapOf(
        "id" to b.id, "year" to b.year, "month" to b.month, "categoryId" to b.categoryId,
        "limitAmount" to b.limitAmount, "updatedAt" to b.updatedAt,
    )

    fun budgetFrom(m: Map<String, Any?>): BudgetEntity? {
        return BudgetEntity(
            id = m.str("id") ?: return null, year = m.int("year") ?: return null, month = m.int("month") ?: return null,
            categoryId = m.str("categoryId"), limitAmount = m.long("limitAmount") ?: return null,
            updatedAt = m.long("updatedAt") ?: return null,
        )
    }
}
