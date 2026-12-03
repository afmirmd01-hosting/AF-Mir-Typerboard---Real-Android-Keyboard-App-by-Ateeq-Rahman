package com.example.data

import com.example.data.local.PaymentReceiptEntity
import com.example.data.local.ShortcutEntity
import com.example.data.local.TyperboardDao
import kotlinx.coroutines.flow.Flow

class TyperboardRepository(private val dao: TyperboardDao) {
    val shortcuts: Flow<List<ShortcutEntity>> = dao.getAllShortcuts()
    val receipts: Flow<List<PaymentReceiptEntity>> = dao.getAllReceipts()

    suspend fun getShortcutsSnapshot(): List<ShortcutEntity> = dao.getShortcutsSnapshot()

    suspend fun findShortcutByTrigger(trigger: String): ShortcutEntity? =
        dao.findByTrigger(trigger.trim())

    suspend fun saveShortcut(
        id: Int = 0,
        trigger: String,
        expansion: String,
        category: String,
        autoDropSend: Boolean
    ) {
        val cleanTrigger = trigger.trim()
        val entity = ShortcutEntity(
            id = id,
            trigger = cleanTrigger,
            expansion = expansion.trim(),
            category = category,
            autoDropSend = autoDropSend
        )
        if (id == 0) dao.insertShortcut(entity) else dao.updateShortcut(entity)
    }

    suspend fun deleteShortcut(id: Int) = dao.deleteShortcutById(id)

    suspend fun recordShortcutUsed(id: Int) = dao.incrementUsage(id)

    suspend fun submitReceipt(transactionId: String, amountNote: String, screenshotUri: String?) {
        dao.insertReceipt(
            PaymentReceiptEntity(
                transactionId = transactionId.trim(),
                amountNote = amountNote.trim(),
                screenshotUri = screenshotUri
            )
        )
    }

    companion object {
        fun applyDropStyle(text: String, iphoneDropEnabled: Boolean): String {
            val trimmed = text.trim()
            if (!iphoneDropEnabled || trimmed.isEmpty()) return text
            return if (trimmed.startsWith("✦") && trimmed.endsWith("✦")) {
                trimmed
            } else {
                "✦ $trimmed ✦"
            }
        }
    }
}
