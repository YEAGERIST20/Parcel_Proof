package com.example.parcelproofawbweightcaptureapp

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface CaptureRecordDao {
    @Insert
    suspend fun insert(record: CaptureRecord)

    @Query("SELECT * FROM capture_records ORDER BY timestamp DESC")
    suspend fun getAllRecords(): List<CaptureRecord>

    // NEW: Add this function for searching
    @Query("SELECT * FROM capture_records WHERE weight LIKE :query ORDER BY timestamp DESC")
    suspend fun searchByWeight(query: String): List<CaptureRecord>
}