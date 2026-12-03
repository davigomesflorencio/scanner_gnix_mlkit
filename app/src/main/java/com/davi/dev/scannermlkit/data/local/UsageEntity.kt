package com.davi.dev.scannermlkit.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "usage")
data class UsageEntity(
    @PrimaryKey val feature: String,
    val used: Int,
    val updatedAt: Long,
)
