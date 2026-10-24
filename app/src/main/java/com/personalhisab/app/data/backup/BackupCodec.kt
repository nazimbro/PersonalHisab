package com.personalhisab.app.data.backup

import com.personalhisab.app.data.cloud.CloudMapper
import com.personalhisab.app.data.local.*
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class BackupData(
    val exportedAt: Long,
    val nickname: String,
    val wallets: List<WalletEntity>,
    val categories: List<CategoryEntity>,
    val goals: List<SavingsGoalEntity>,
    val transactions: List<TransactionEntity>,
    val allocations: List<SavingsAllocationEntity>,
    val budgets: List<BudgetEntity>,
)

/** Thrown when a file is not a valid PersonalHisab backup. */
class BackupFormatException(message: String) : Exception(message)

/**
 * JSON backup format (versioned). Records reuse [CloudMapper] so cloud sync and backup stay consistent.
 * Money stays an integer number of poisha - never a floating point value.
 */
object BackupCodec {
    const val FORMAT = "PersonalHisab-backup"
    const val VERSION = 1

    fun encode(d: BackupData): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)
        root.put("exportedAt", d.exportedAt)
        root.put("nickname", d.nickname)
        root.put("wallets", array(d.wallets.map { CloudMapper.walletToMap(it) }))
        root.put("categories", array(d.categories.map { CloudMapper.categoryToMap(it) }))
        root.put("goals", array(d.goals.map { CloudMapper.goalToMap(it) }))
        root.put("transactions", array(d.transactions.map { CloudMapper.transactionToMap(it) }))
        root.put("allocations", array(d.allocations.map { CloudMapper.allocationToMap(it) }))
        root.put("budgets", array(d.budgets.map { CloudMapper.budgetToMap(it) }))
        return root.toString(2)
    }

    fun decode(text: String): BackupData {
        try {
            val root = JSONObject(text)
            if (root.optString("format") != FORMAT) throw BackupFormatException("Not a PersonalHisab backup")
            if (root.optInt("version", 0) !in 1..VERSION) throw BackupFormatException("Unsupported backup version")

            fun <T> records(key: String, parse: (Map<String, Any?>) -> T?): List<T> {
                val arr = root.optJSONArray(key) ?: return emptyList()
                return (0 until arr.length()).map { i ->
                    parse(toMap(arr.getJSONObject(i))) ?: throw BackupFormatException("Damaged record in $key")
                }
            }

            return BackupData(
                exportedAt = root.optLong("exportedAt", 0L),
                nickname = root.optString("nickname", ""),
                wallets = records("wallets") { CloudMapper.walletFrom(it) },
                categories = records("categories") { CloudMapper.categoryFrom(it) },
                goals = records("goals") { CloudMapper.goalFrom(it) },
                transactions = records("transactions") { CloudMapper.transactionFrom(it) },
                allocations = records("allocations") { CloudMapper.allocationFrom(it) },
                budgets = records("budgets") { CloudMapper.budgetFrom(it) },
            )
        } catch (e: JSONException) {
            throw BackupFormatException("Damaged backup file")
        }
    }

    private fun array(items: List<Map<String, Any?>>): JSONArray {
        val arr = JSONArray()
        items.forEach { arr.put(toJson(it)) }
        return arr
    }

    private fun toJson(map: Map<String, Any?>): JSONObject {
        val obj = JSONObject()
        map.forEach { (k, v) -> if (v != null) obj.put(k, v) }
        return obj
    }

    private fun toMap(obj: JSONObject): Map<String, Any?> {
        val result = HashMap<String, Any?>()
        obj.keys().forEach { k ->
            val v = obj.opt(k)
            result[k] = if (v == JSONObject.NULL) null else v
        }
        return result
    }
}
