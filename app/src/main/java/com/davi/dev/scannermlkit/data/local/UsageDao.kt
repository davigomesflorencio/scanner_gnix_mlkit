package com.davi.dev.scannermlkit.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class UsageDao {
    @Query("SELECT * FROM usage WHERE userId = :userId AND feature = :feature")
    abstract fun observe(
        userId: String,
        feature: String,
    ): Flow<UsageEntity?>

    @Query("SELECT * FROM usage WHERE userId = :userId AND feature = :feature")
    abstract suspend fun get(
        userId: String,
        feature: String,
    ): UsageEntity?

    @Query("SELECT * FROM usage WHERE userId = :userId AND pending > 0")
    abstract suspend fun withPending(userId: String): List<UsageEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertIfMissing(entity: UsageEntity)

    @Query("UPDATE usage SET used = :total, synced = 1 WHERE userId = :userId AND feature = :feature")
    protected abstract suspend fun setUsed(
        userId: String,
        feature: String,
        total: Int,
    )

    @Query("UPDATE usage SET pending = pending + 1 WHERE userId = :userId AND feature = :feature")
    protected abstract suspend fun bumpPending(
        userId: String,
        feature: String,
    )

    @Query("UPDATE usage SET used = :total, pending = pending - :flushed, synced = 1 WHERE userId = :userId AND feature = :feature")
    protected abstract suspend fun applyFlush(
        userId: String,
        feature: String,
        total: Int,
        flushed: Int,
    )

    /** Stores the total the server reported, keeping the local pending uses. */
    @Transaction
    open suspend fun saveServerTotal(
        userId: String,
        feature: String,
        total: Int,
    ) {
        insertIfMissing(UsageEntity(userId, feature, used = 0, pending = 0, synced = false))
        setUsed(userId, feature, total)
    }

    @Transaction
    open suspend fun addPending(
        userId: String,
        feature: String,
    ) {
        insertIfMissing(UsageEntity(userId, feature, used = 0, pending = 0, synced = false))
        bumpPending(userId, feature)
    }

    /** The server acknowledged [flushed] pending uses and now reports [total]. */
    @Transaction
    open suspend fun flushed(
        userId: String,
        feature: String,
        total: Int,
        flushed: Int,
    ) = applyFlush(userId, feature, total, flushed)
}
