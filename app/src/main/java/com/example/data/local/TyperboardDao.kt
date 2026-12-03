package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TyperboardDao {
    @Query("SELECT * FROM shortcuts ORDER BY usageCount DESC, createdAt DESC")
    fun getAllShortcuts(): Flow<List<ShortcutEntity>>

    @Query("SELECT * FROM shortcuts ORDER BY usageCount DESC, createdAt DESC")
    suspend fun getShortcutsSnapshot(): List<ShortcutEntity>

    @Query("SELECT * FROM shortcuts WHERE LOWER(trigger) = LOWER(:trigger) LIMIT 1")
    suspend fun findByTrigger(trigger: String): ShortcutEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShortcut(shortcut: ShortcutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShortcuts(shortcuts: List<ShortcutEntity>)

    @Update
    suspend fun updateShortcut(shortcut: ShortcutEntity)

    @Query("DELETE FROM shortcuts WHERE id = :id")
    suspend fun deleteShortcutById(id: Int)

    @Query("UPDATE shortcuts SET usageCount = usageCount + 1 WHERE id = :id")
    suspend fun incrementUsage(id: Int)

    @Query("SELECT COUNT(*) FROM shortcuts")
    suspend fun getShortcutCount(): Int

    @Query("SELECT * FROM payment_receipts ORDER BY submittedAt DESC")
    fun getAllReceipts(): Flow<List<PaymentReceiptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceipt(receipt: PaymentReceiptEntity)
}
