package com.davi.dev.scannermlkit.data.repository

import com.davi.dev.scannermlkit.domain.repository.AuthRepository
import com.davi.dev.scannermlkit.supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class SupabaseAuthRepository : AuthRepository {
    override fun hasSession() = supabase.auth.currentSessionOrNull() != null

    // Google sign-in stores the profile photo in the user metadata.
    override fun avatarUrl(): String? = supabase.auth
        .currentUserOrNull()
        ?.userMetadata
        ?.let { it["avatar_url"] ?: it["picture"] }
        ?.jsonPrimitive
        ?.contentOrNull

    override suspend fun signOut() = supabase.auth.signOut()

    override suspend fun signInWithEmail(email: String, password: String) {
        supabase.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    override suspend fun signUp(name: String, email: String, password: String) {
        supabase.auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
            data = buildJsonObject { put("full_name", name) }
        }
    }

    override suspend fun signInWithGoogleToken(idToken: String, rawNonce: String) {
        supabase.auth.signInWith(IDToken) {
            this.idToken = idToken
            provider = Google
            nonce = rawNonce
        }
    }
}
