package com.davi.dev.scannermlkit.data.repository

import com.davi.dev.scannermlkit.domain.repository.AuthRepository
import com.davi.dev.scannermlkit.supabase
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class SupabaseAuthRepository(
    private val client: () -> SupabaseClient = { supabase },
) : AuthRepository {
    // The stored session is loaded asynchronously and the status starts as Initializing, so reading
    // currentSessionOrNull() right at startup always says "signed out". Wait for the load to finish first.
    override suspend fun hasSession(): Boolean {
        val auth = client().auth
        withTimeoutOrNull(INIT_TIMEOUT_MS) { auth.awaitInitialization() }
        // RefreshFailure (e.g. offline with an expired token) still has the session stored, so keep the user signed in.
        return auth.sessionStatus.value.let { it is SessionStatus.Authenticated || it is SessionStatus.RefreshFailure }
    }

    // Google sign-in stores the profile photo in the user metadata.
    override fun avatarUrl(): String? = client().auth
        .currentUserOrNull()
        ?.userMetadata
        ?.let { it["avatar_url"] ?: it["picture"] }
        ?.jsonPrimitive
        ?.contentOrNull

    override suspend fun signOut() = client().auth.signOut()

    override suspend fun signInWithEmail(email: String, password: String) {
        client().auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    override suspend fun signUp(name: String, email: String, password: String) {
        client().auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
            data = buildJsonObject { put("full_name", name) }
        }
    }

    override suspend fun signInWithGoogleToken(idToken: String, rawNonce: String) {
        client().auth.signInWith(IDToken) {
            this.idToken = idToken
            provider = Google
            nonce = rawNonce
        }
    }

    private companion object {
        const val INIT_TIMEOUT_MS = 5_000L
    }
}
