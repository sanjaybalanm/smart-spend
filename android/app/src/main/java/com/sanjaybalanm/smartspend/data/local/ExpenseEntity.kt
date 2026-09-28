package com.sanjaybalanm.smartspend.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val category: String,
    val amount: Double,
    val date: Long, // Stored as Unix Timestamp (Epoch Milliseconds)
    val time: String = "",
    val paymentMethod: String = "",
    val notes: String = "",
    val location: String = "",
    val source: String = "MANUAL",
    val syncStatus: String = "PENDING", // PENDING, SYNCED, FAILED
    val uuid: String = java.util.UUID.randomUUID().toString(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
