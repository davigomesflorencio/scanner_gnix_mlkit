package com.davi.dev.scannermlkit.data.local

import androidx.room.Entity

/**
 * Local copy of one user's counter. [used] is the last total confirmed by the server, [pending] are uses
 * registered here that the server has not acknowledged yet, and [synced] says whether [used] was ever read from the server.
 */
@Entity(tableName = "usage", primaryKeys = ["userId", "feature"])
data class UsageEntity(
    val userId: String,
    val feature: String,
    val used: Int,
    val pending: Int,
    val synced: Boolean,
)
