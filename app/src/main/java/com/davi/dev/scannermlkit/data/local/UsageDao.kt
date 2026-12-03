package com.davi.dev.scannermlkit.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class UsageDao {
    @Query("SELECT used FROM usage WHERE feature = :feature")
    abstract fun observeUsed(feature: String): Flow<Int?>

    @Query("SELECT used FROM usage WHERE feature = :feature")
    abstract suspend fun used(feature: String): Int?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertIfMissing(entity: UsageEntity)

    @Query("UPDATE usage SET used = used + 1, updatedAt = :now WHERE feature = :feature")
    protected abstract suspend fun bump(
        feature: String,
        now: Long,
    )

    @Transaction
    open suspend fun increment(
        feature: String,
        now: Long,
    ) {
        insertIfMissing(UsageEntity(feature, used = 0, updatedAt = now))
        bump(feature, now)
    }
}
