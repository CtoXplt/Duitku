package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC, createdAt DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC, createdAt DESC")
    suspend fun getAllSnapshot(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

    @Query("UPDATE transactions SET categoryId = :fallbackCategoryId WHERE categoryId = :deletedCategoryId")
    suspend fun reassignCategory(deletedCategoryId: String, fallbackCategoryId: String)

    @Query("SELECT * FROM transactions WHERE recurring != 'NONE' AND recurringParentId IS NULL")
    suspend fun getRecurringTemplates(): List<TransactionEntity>

    @Query("SELECT COUNT(*) FROM transactions WHERE recurringParentId = :parentId AND timestamp = :timestamp")
    suspend fun countGeneratedInstance(parentId: String, timestamp: Long): Int
}
