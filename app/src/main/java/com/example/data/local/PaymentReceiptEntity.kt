package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "payment_receipts")
data class PaymentReceiptEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val transactionId: String,
    val amountNote: String,
    val screenshotUri: String? = null,
    val submittedAt: Long = System.currentTimeMillis()
)
