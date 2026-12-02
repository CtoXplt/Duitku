package com.example.util

import com.example.data.model.CategoryEntity
import com.example.data.model.RecurringType
import com.example.data.model.SettingsState
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionEntity
import com.example.data.model.TxType
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val settings: SettingsState,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>
)

object BackupExportManager {
    private const val SCHEMA_VERSION = 1

    fun buildCsv(
        transactions: List<TransactionEntity>,
        categoryMap: Map<String, CategoryEntity>
    ): String {
        val sb = StringBuilder()
        // UTF-8 BOM for Excel & Google Sheets
        sb.append('\uFEFF')
        sb.appendLine("Tanggal,Jam,Jenis,Kategori,Judul,Nominal (IDR),Catatan,Berulang")
        transactions.sortedByDescending { it.timestamp }.forEach { tx ->
            val dateStr = Formatters.formatMediumDate(tx.timestamp)
            val timeStr = Formatters.formatTime(tx.timestamp)
            val typeStr = tx.txType().label
            val catName = categoryMap[tx.categoryId]?.name ?: "Lainnya"
            val recLabel = tx.recurringType().label
            val row = listOf(
                escapeCsv(dateStr),
                escapeCsv(timeStr),
                escapeCsv(typeStr),
                escapeCsv(catName),
                escapeCsv(tx.title),
                tx.amount.toString(),
                escapeCsv(tx.note.orEmpty()),
                escapeCsv(recLabel)
            ).joinToString(",")
            sb.appendLine(row)
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        if (!needsQuote) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    fun buildBackupJson(
        settings: SettingsState,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>
    ): String {
        val root = JSONObject().apply {
            put("app", "Duitku")
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("settings", JSONObject().apply {
                put("themeMode", settings.themeMode.name)
                put("monthlyBudget", settings.monthlyBudget)
                put("budgetAlert80Enabled", settings.budgetAlert80Enabled)
                put("showCumulativeBalance", settings.showCumulativeBalance)
            })
            put("categories", JSONArray().apply {
                categories.forEach { cat ->
                    put(JSONObject().apply {
                        put("id", cat.id)
                        put("name", cat.name)
                        put("type", cat.type)
                        put("iconKey", cat.iconKey)
                        put("colorHex", cat.colorHex)
                        put("isDefault", cat.isDefault)
                    })
                }
            })
            put("transactions", JSONArray().apply {
                transactions.forEach { tx ->
                    put(JSONObject().apply {
                        put("id", tx.id)
                        put("type", tx.type)
                        put("amount", tx.amount)
                        put("categoryId", tx.categoryId)
                        put("title", tx.title)
                        put("note", tx.note ?: "")
                        put("timestamp", tx.timestamp)
                        put("recurring", tx.recurring)
                        put("recurringParentId", tx.recurringParentId ?: JSONObject.NULL)
                        put("lastGeneratedTimestamp", tx.lastGeneratedTimestamp ?: JSONObject.NULL)
                        put("createdAt", tx.createdAt)
                        put("updatedAt", tx.updatedAt)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun parseBackupJson(rawJson: String): Result<BackupPayload> {
        return runCatching {
            val root = JSONObject(rawJson)
            require(root.has("transactions") && root.has("categories")) {
                "Format file backup Duitku tidak valid."
            }

            val settingsObj = root.optJSONObject("settings")
            val themeMode = settingsObj?.optString("themeMode")?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.SYSTEM

            val settings = SettingsState(
                themeMode = themeMode,
                monthlyBudget = settingsObj?.optLong("monthlyBudget", 0L)?.coerceAtLeast(0L) ?: 0L,
                budgetAlert80Enabled = settingsObj?.optBoolean("budgetAlert80Enabled", true) ?: true,
                pinHash = null, // Do not overwrite PIN from external JSON for safety
                showCumulativeBalance = settingsObj?.optBoolean("showCumulativeBalance", false) ?: false
            )

            val catArr = root.getJSONArray("categories")
            val categories = mutableListOf<CategoryEntity>()
            for (i in 0 until catArr.length()) {
                val obj = catArr.getJSONObject(i)
                val typeStr = obj.optString("type", TxType.EXPENSE.name)
                val validType = if (typeStr == TxType.INCOME.name) TxType.INCOME.name else TxType.EXPENSE.name
                categories += CategoryEntity(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    type = validType,
                    iconKey = obj.optString("iconKey", "more"),
                    colorHex = obj.optString("colorHex", "#6B7A90"),
                    isDefault = obj.optBoolean("isDefault", false)
                )
            }

            val txArr = root.getJSONArray("transactions")
            val transactions = mutableListOf<TransactionEntity>()
            for (i in 0 until txArr.length()) {
                val obj = txArr.getJSONObject(i)
                val typeStr = obj.optString("type", TxType.EXPENSE.name)
                val validType = if (typeStr == TxType.INCOME.name) TxType.INCOME.name else TxType.EXPENSE.name
                val recStr = obj.optString("recurring", RecurringType.NONE.name)
                val validRec = RecurringType.entries.firstOrNull { it.name == recStr }?.name ?: RecurringType.NONE.name
                val noteVal = obj.optString("note", "").takeIf { it.isNotBlank() }
                val parentVal = if (obj.isNull("recurringParentId")) null else obj.optString("recurringParentId").takeIf { it.isNotBlank() }
                val lastGenVal = if (obj.isNull("lastGeneratedTimestamp")) null else obj.optLong("lastGeneratedTimestamp")

                transactions += TransactionEntity(
                    id = obj.getString("id"),
                    type = validType,
                    amount = obj.getLong("amount").coerceAtLeast(1L),
                    categoryId = obj.getString("categoryId"),
                    title = obj.getString("title"),
                    note = noteVal,
                    timestamp = obj.getLong("timestamp"),
                    recurring = validRec,
                    recurringParentId = parentVal,
                    lastGeneratedTimestamp = lastGenVal,
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            }

            BackupPayload(
                settings = settings,
                categories = categories,
                transactions = transactions
            )
        }
    }
}
