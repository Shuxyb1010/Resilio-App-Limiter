package com.solance.resilio.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "usage_log")
data class AppUsage(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val appId: String, // package name
    val startTime: Long,
    val endTime: Long? = null
) 
