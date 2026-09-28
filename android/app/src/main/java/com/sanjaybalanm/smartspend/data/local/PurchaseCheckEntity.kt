package com.sanjaybalanm.smartspend.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "purchase_checks")
data class PurchaseCheckEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val productName: String,
    val price: Double,
    val decision: String, // SAFE_TO_BUY, WAIT, NOT_RECOMMENDED
    val timestamp: Long = System.currentTimeMillis()
)
