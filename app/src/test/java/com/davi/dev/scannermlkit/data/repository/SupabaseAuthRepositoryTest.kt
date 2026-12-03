package com.davi.dev.scannermlkit.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.user.Identity
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
@RunWith(RobolectricTestRunner::class)
class SupabaseAuthRepositoryTest {
    private fun client(stored: UserSession?): SupabaseClient = createSupabaseClient("https://example.supabase.co", "key") {
        install(Auth) {
            sessionManager = MemorySessionManager(stored)
            codeVerifierCache = MemoryCodeVerifierCache()
            alwaysAutoRefresh = false
        }
    }

    private val session = UserSession(accessToken = "access", refreshToken = "refresh", expiresIn = 3_600, tokenType = "bearer")

    @Test
    fun hasSession_isTrueForASessionLoadedFromStorage() {
        val client = client(session)
        assertTrue(runBlocking { SupabaseAuthRepository { client }.hasSession() })
    }

    @Test
    fun hasSession_isFalseWhenNothingIsStored() {
        val client = client(null)
        assertFalse(runBlocking { SupabaseAuthRepository { client }.hasSession() })
    }

    @Test
    fun hasSession_isTrueAfterANewClientIsCreatedOverTheSameStorage() {
        val manager = MemorySessionManager(session)
        fun newClient() = createSupabaseClient("https://example.supabase.co", "key") {
            install(Auth) {
                sessionManager = manager
                codeVerifierCache = MemoryCodeVerifierCache()
                alwaysAutoRefresh = false
            }
        }
        // Simulates closing and reopening the app: the second client only knows what the storage kept.
        val first = newClient()
        runBlocking { SupabaseAuthRepository { first }.hasSession() }
        val second = newClient()
        assertTrue(runBlocking { SupabaseAuthRepository { second }.hasSession() })
    }

    private fun user(
        provider: String,
        id: String = "user-1",
    ) = UserInfo(
        aud = "authenticated",
        id = id,
        identities = listOf(Identity(id = id, userId = id, identityData = JsonObject(emptyMap()), provider = provider)),
    )

    @Test
    fun googleUserId_isTheUserIdWhenTheSessionWasStartedWithGoogle() {
        val client = client(session.copy(user = user("google")))
        assertEquals("user-1", runBlocking { SupabaseAuthRepository { client }.currentGoogleUserId() })
    }

    @Test
    fun googleUserId_isNullForAnEmailSession() {
        val client = client(session.copy(user = user("email")))
        assertNull(runBlocking { SupabaseAuthRepository { client }.currentGoogleUserId() })
    }

    @Test
    fun googleUserId_isNullWhenNobodyIsSignedIn() {
        val client = client(null)
        assertNull(runBlocking { SupabaseAuthRepository { client }.currentGoogleUserId() })
    }

    @Test
    fun googleUserId_flowEmitsTheGoogleUser() {
        val client = client(session.copy(user = user("google", id = "abc")))
        assertEquals("abc", runBlocking { SupabaseAuthRepository { client }.googleUserId.first() })
    }
}
