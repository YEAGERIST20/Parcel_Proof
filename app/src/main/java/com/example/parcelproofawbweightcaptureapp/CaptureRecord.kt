package com.example.parcelproofawbweightcaptureapp

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "capture_records")
data class CaptureRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val barcode: String?,
    val weight: String?,
    val imagePath: String,
    val timestamp: Long
)