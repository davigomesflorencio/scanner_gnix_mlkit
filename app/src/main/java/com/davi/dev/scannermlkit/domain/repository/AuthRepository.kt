package com.davi.dev.scannermlkit.domain.repository

interface AuthRepository {
    suspend fun hasSession(): Boolean

    fun avatarUrl(): String?

    suspend fun signOut()

    suspend fun signInWithEmail(email: String, password: String)

    suspend fun signUp(name: String, email: String, password: String)

    suspend fun signInWithGoogleToken(idToken: String, rawNonce: String)
}
