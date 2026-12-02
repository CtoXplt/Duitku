package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.DuitkuDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.model.CategoryCatalog
import com.example.data.model.CategoryEntity
import com.example.data.model.RecurringType
import com.example.data.model.SettingsState
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionEntity
import com.example.data.model.TxType
import com.example.util.BackupExportManager
import com.example.util.Formatters
import com.example.util.SeedDataGenerator
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import java.util.UUID

class DuitkuRepository(
    private val database: DuitkuDatabase,
    private val settingsStore: SettingsDataStore
) {
    private val transactionDao = database.transactionDao()
    private val categoryDao = database.categoryDao()

    val transactionsFlow: Flow<List<TransactionEntity>> = transactionDao.observeAll()
    val categoriesFlow: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val settingsFlow: Flow<SettingsState> = settingsStore.settingsFlow

    suspend fun initializeDefaultsAndRecurring() {
        if (categoryDao.count() == 0) {
            categoryDao.insertAllIgnore(CategoryCatalog.defaultCategories())
        }
        processRecurringTransactions()
    }

    suspend fun processRecurringTransactions(now: Long = System.currentTimeMillis()) {
        val templates = transactionDao.getRecurringTemplates()
        if (templates.isEmpty()) return

        val endOfToday = Formatters.endOfDay(now)
        database.withTransaction {
            for (template in templates) {
                val recType = template.recurringType()
                if (recType == RecurringType.NONE) continue

                var cursor = template.lastGeneratedTimestamp ?: template.timestamp
                var latestGenerated = cursor
                var safetyCounter = 0

                while (safetyCounter < 365) {
                    safetyCounter++
                    val nextCal = Calendar.getInstance().apply {
                        timeInMillis = cursor
                        when (recType) {
                            RecurringType.DAILY -> add(Calendar.DAY_OF_YEAR, 1)
                            RecurringType.WEEKLY -> add(Calendar.WEEK_OF_YEAR, 1)
                            RecurringType.MONTHLY -> add(Calendar.MONTH, 1)
                            RecurringType.NONE -> Unit
                        }
                    }
                    val nextTs = nextCal.timeInMillis
                    if (nextTs > endOfToday) break

                    val alreadyExists = transactionDao.countGeneratedInstance(template.id, nextTs) > 0
                    if (!alreadyExists) {
                        val instance = template.copy(
                            id = UUID.randomUUID().toString(),
                            timestamp = nextTs,
                            recurring = RecurringType.NONE.name,
                            recurringParentId = template.id,
                            lastGeneratedTimestamp = null,
                            createdAt = System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis()
                        )
                        transactionDao.upsert(instance)
                    }
                    cursor = nextTs
                    latestGenerated = nextTs
                }

                if (latestGenerated != template.lastGeneratedTimestamp) {
                    transactionDao.upsert(
                        template.copy(
                            lastGeneratedTimestamp = latestGenerated,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }

    suspend fun upsertTransaction(transaction: TransactionEntity) {
        val now = System.currentTimeMillis()
        val prepared = if (transaction.recurring != RecurringType.NONE.name && transaction.recurringParentId == null) {
            transaction.copy(
                lastGeneratedTimestamp = transaction.lastGeneratedTimestamp ?: transaction.timestamp,
                updatedAt = now
            )
        } else {
            transaction.copy(updatedAt = now)
        }
        transactionDao.upsert(prepared)
        if (prepared.recurring != RecurringType.NONE.name) {
            processRecurringTransactions()
        }
    }

    suspend fun deleteTransaction(id: String) {
        transactionDao.deleteById(id)
    }

    suspend fun restoreDeletedTransaction(transaction: TransactionEntity) {
        transactionDao.upsert(transaction)
    }

    suspend fun upsertCategory(category: CategoryEntity) {
        categoryDao.upsert(category)
    }

    suspend fun deleteCategorySafely(category: CategoryEntity) {
        val fallbackId = if (category.txType() == TxType.INCOME) {
            CategoryCatalog.OTHER_INCOME_ID
        } else {
            CategoryCatalog.OTHER_EXPENSE_ID
        }
        if (category.id == fallbackId) return

        database.withTransaction {
            val existingCategories = categoryDao.getAllSnapshot()
            if (existingCategories.none { it.id == fallbackId }) {
                val fallback = CategoryCatalog.defaultCategories().first { it.id == fallbackId }
                categoryDao.upsert(fallback)
            }
            transactionDao.reassignCategory(category.id, fallbackId)
            categoryDao.deleteById(category.id)
        }
    }

    suspend fun loadSampleData() {
        if (categoryDao.count() == 0) {
            categoryDao.insertAllIgnore(CategoryCatalog.defaultCategories())
        }
        val samples = SeedDataGenerator.generateSampleTransactions()
        transactionDao.insertAll(samples)
        if (settingsStore.getSnapshot().monthlyBudget == 0L) {
            settingsStore.setMonthlyBudget(5_000_000L)
        }
    }

    suspend fun clearAllData() {
        database.withTransaction {
            transactionDao.deleteAll()
            categoryDao.deleteAll()
            categoryDao.insertAllIgnore(CategoryCatalog.defaultCategories())
        }
        settingsStore.resetAllSettings()
    }

    suspend fun exportBackupJson(): String {
        val settings = settingsStore.getSnapshot()
        val categories = categoryDao.getAllSnapshot()
        val transactions = transactionDao.getAllSnapshot()
        return BackupExportManager.buildBackupJson(settings, categories, transactions)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> {
        val parsed = BackupExportManager.parseBackupJson(rawJson)
        return parsed.map { payload ->
            database.withTransaction {
                transactionDao.deleteAll()
                categoryDao.deleteAll()
                val cats = payload.categories.ifEmpty { CategoryCatalog.defaultCategories() }
                categoryDao.insertAllReplace(cats)
                // Ensure fallback categories always exist
                categoryDao.insertAllIgnore(
                    CategoryCatalog.defaultCategories().filter {
                        it.id == CategoryCatalog.OTHER_EXPENSE_ID || it.id == CategoryCatalog.OTHER_INCOME_ID
                    }
                )
                transactionDao.insertAll(payload.transactions)
            }
            settingsStore.setThemeMode(payload.settings.themeMode)
            settingsStore.setMonthlyBudget(payload.settings.monthlyBudget)
            settingsStore.setBudgetAlert80Enabled(payload.settings.budgetAlert80Enabled)
            settingsStore.setShowCumulativeBalance(payload.settings.showCumulativeBalance)
            payload.transactions.size
        }
    }

    suspend fun exportCsv(transactions: List<TransactionEntity>? = null): String {
        val list = transactions ?: transactionDao.getAllSnapshot()
        val catMap = categoryDao.getAllSnapshot().associateBy { it.id }
        return BackupExportManager.buildCsv(list, catMap)
    }

    suspend fun setThemeMode(mode: ThemeMode) = settingsStore.setThemeMode(mode)
    suspend fun setMonthlyBudget(budget: Long) = settingsStore.setMonthlyBudget(budget)
    suspend fun setBudgetAlert80Enabled(enabled: Boolean) = settingsStore.setBudgetAlert80Enabled(enabled)
    suspend fun setPinHash(hash: String?) = settingsStore.setPinHash(hash)
    suspend fun setShowCumulativeBalance(showCumulative: Boolean) =
        settingsStore.setShowCumulativeBalance(showCumulative)
}
