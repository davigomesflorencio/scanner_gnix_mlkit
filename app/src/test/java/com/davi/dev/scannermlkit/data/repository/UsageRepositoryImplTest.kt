package com.davi.dev.scannermlkit.data.repository

import androidx.room.Room
import com.davi.dev.scannermlkit.FakeBillingRepository
import com.davi.dev.scannermlkit.app
import com.davi.dev.scannermlkit.data.local.AppDatabase
import com.davi.dev.scannermlkit.domain.model.Feature
import com.davi.dev.scannermlkit.domain.model.UseCheck
import com.davi.dev.scannermlkit.domain.repository.AuthRepository
import com.davi.dev.scannermlkit.domain.repository.UNLIMITED_USES
import com.davi.dev.scannermlkit.domain.repository.UsageRemote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

private class FakeRemote : UsageRemote {
    val totals = mutableMapOf<Pair<String, Feature>, Int>()
    var user = "user-1"
    var offline = false
    val registerCalls = mutableListOf<Pair<Feature, Int>>()

    override suspend fun fetchAll(): Map<Feature, Int> {
        if (offline) throw IOException("offline")
        return totals.filterKeys { it.first == user }.mapKeys { it.key.second }
    }

    override suspend fun register(
        feature: Feature,
        amount: Int,
    ): Int {
        if (offline) throw IOException("offline")
        registerCalls += feature to amount
        return (totals[user to feature] ?: 0).plus(amount).also { totals[user to feature] = it }
    }
}

private class FakeGoogleAuth(
    userId: String?,
) : AuthRepository {
    val user = MutableStateFlow(userId)

    override val googleUserId: Flow<String?> = user

    override suspend fun currentGoogleUserId() = user.value

    override suspend fun hasSession() = user.value != null

    override fun avatarUrl(): String? = null

    override suspend fun signOut() = Unit

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ) = Unit

    override suspend fun signUp(
        name: String,
        email: String,
        password: String,
    ) = Unit

    override suspend fun signInWithGoogleToken(
        idToken: String,
        rawNonce: String,
    ) = Unit
}

@RunWith(RobolectricTestRunner::class)
class UsageRepositoryImplTest {
    private val remote = FakeRemote()
    private val auth = FakeGoogleAuth("user-1")
    private var clock = 1_000_000L
    private val billing = FakeBillingRepository()
    private var db = Room.inMemoryDatabaseBuilder(app(), AppDatabase::class.java).allowMainThreadQueries().build()
    private fun repository(database: AppDatabase = db) = UsageRepositoryImpl(database.usageDao(), remote, auth, billing) { clock }

    @After
    fun close() = db.close()

    @Test
    fun withoutAGoogleUser_loginIsRequiredAndNothingIsShown() = runBlocking {
        auth.user.value = null
        val repository = repository()
        assertEquals(UseCheck.LOGIN_REQUIRED, repository.check(Feature.WATERMARK))
        assertNull(repository.remaining(Feature.WATERMARK).first())
    }

    @Test
    fun aNewGoogleUserHasAllTheFreeUses() = runBlocking {
        val repository = repository()
        assertEquals(UseCheck.ALLOWED, repository.check(Feature.WATERMARK))
        assertEquals(Feature.WATERMARK.freeUses, repository.remaining(Feature.WATERMARK).first())
    }

    @Test
    fun eachUseGoesToTheServerAndTheLimitBlocks() = runBlocking {
        val repository = repository()
        repeat(Feature.SIGNATURE.freeUses) { repository.registerUse(Feature.SIGNATURE) }
        assertEquals(Feature.SIGNATURE.freeUses, remote.totals["user-1" to Feature.SIGNATURE])
        assertEquals(UseCheck.LIMIT_REACHED, repository.check(Feature.SIGNATURE))
        assertEquals(0, repository.remaining(Feature.SIGNATURE).first())
    }

    @Test
    fun reinstallingDoesNotBringTheFreeUsesBack() = runBlocking {
        repeat(Feature.WATERMARK.freeUses) { repository().registerUse(Feature.WATERMARK) }
        // A reinstall is a brand new, empty local database talking to the same server account.
        val fresh = Room.inMemoryDatabaseBuilder(app(), AppDatabase::class.java).allowMainThreadQueries().build()
        try {
            assertEquals(UseCheck.LIMIT_REACHED, repository(fresh).check(Feature.WATERMARK))
        } finally {
            fresh.close()
        }
    }

    @Test
    fun theFeaturesAreCountedSeparately() = runBlocking {
        val repository = repository()
        repeat(Feature.WATERMARK.freeUses) { repository.registerUse(Feature.WATERMARK) }
        assertEquals(UseCheck.LIMIT_REACHED, repository.check(Feature.WATERMARK))
        assertEquals(UseCheck.ALLOWED, repository.check(Feature.SIGNATURE))
    }

    @Test
    fun offlineWithNothingCached_theCountCannotBeConfirmed() = runBlocking {
        remote.offline = true
        assertEquals(UseCheck.OFFLINE, repository().check(Feature.WATERMARK))
    }

    @Test
    fun offlineWithACachedCount_usesTheCacheAndKeepsTheNewUseForLater() = runBlocking {
        val repository = repository()
        repository.check(Feature.WATERMARK) // caches the server count (0 used)
        remote.offline = true
        assertEquals(UseCheck.ALLOWED, repository.check(Feature.WATERMARK))
        repository.registerUse(Feature.WATERMARK) // cannot reach the server
        assertEquals(Feature.WATERMARK.freeUses - 1, repository.remaining(Feature.WATERMARK).first())
        assertEquals(emptyList<Any>(), remote.registerCalls)

        remote.offline = false
        assertEquals(UseCheck.ALLOWED, repository.check(Feature.WATERMARK)) // syncs: the pending use is sent
        assertEquals(listOf(Feature.WATERMARK to 1), remote.registerCalls)
        assertEquals(1, remote.totals["user-1" to Feature.WATERMARK])
    }

    @Test
    fun theCacheIsKeptPerUser() = runBlocking {
        val repository = repository()
        repeat(Feature.WATERMARK.freeUses) { repository.registerUse(Feature.WATERMARK) }
        remote.user = "user-2"
        auth.user.value = "user-2"
        assertEquals(UseCheck.ALLOWED, repository.check(Feature.WATERMARK))
        assertEquals(Feature.WATERMARK.freeUses, repository.remaining(Feature.WATERMARK).first())
    }

    @Test
    fun registerUseDoesNothingWithoutAGoogleUser() = runBlocking {
        auth.user.value = null
        repository().registerUse(Feature.WATERMARK)
        assertEquals(emptyList<Any>(), remote.registerCalls)
    }

    @Test
    fun refreshIsThrottledButCheckAlwaysSyncs() = runBlocking {
        val repository = repository()
        repository.refresh()
        remote.totals["user-1" to Feature.WATERMARK] = Feature.WATERMARK.freeUses // changed on another device
        repository.refresh() // within the throttle window: keeps the cache
        assertEquals(Feature.WATERMARK.freeUses, repository.remaining(Feature.WATERMARK).first())
        assertEquals(UseCheck.LIMIT_REACHED, repository.check(Feature.WATERMARK)) // forced sync sees it
    }

    @Test
    fun premiumIsUnlimitedAndSpendsNothing() = runBlocking {
        val repository = repository()
        repeat(Feature.WATERMARK.freeUses) { repository.registerUse(Feature.WATERMARK) }
        billing.owned = true
        assertEquals(UseCheck.ALLOWED, repository.check(Feature.WATERMARK))
        assertEquals(UNLIMITED_USES, repository.remaining(Feature.WATERMARK).first())
        repository.registerUse(Feature.WATERMARK)
        assertEquals(Feature.WATERMARK.freeUses, remote.totals["user-1" to Feature.WATERMARK])
    }

    @Test
    fun whenPremiumEndsTheLimitComesBack() = runBlocking {
        val repository = repository()
        repeat(Feature.WATERMARK.freeUses) { repository.registerUse(Feature.WATERMARK) }
        billing.owned = true
        assertEquals(UseCheck.ALLOWED, repository.check(Feature.WATERMARK))
        billing.owned = false
        assertEquals(UseCheck.LIMIT_REACHED, repository.check(Feature.WATERMARK))
    }
}
