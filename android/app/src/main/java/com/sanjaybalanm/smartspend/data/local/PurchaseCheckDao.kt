package com.sanjaybalanm.smartspend.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PurchaseCheckDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseCheck(check: PurchaseCheckEntity)

    @Query("SELECT * FROM purchase_checks ORDER BY timestamp DESC")
    fun getAllPurchaseChecks(): Flow<List<PurchaseCheckEntity>>

    @Query("DELETE FROM purchase_checks")
    suspend fun clearHistory()
}
