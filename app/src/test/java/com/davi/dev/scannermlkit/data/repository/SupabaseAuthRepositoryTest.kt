package com.davi.dev.scannermlkit.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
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
}
