package com.davi.dev.scannermlkit.domain.repository

import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    suspend fun hasSession(): Boolean

    /** Id of the signed-in user while the session was started with Google, otherwise null. */
    val googleUserId: Flow<String?>

    suspend fun currentGoogleUserId(): String?

    fun avatarUrl(): String?

    suspend fun signOut()

    suspend fun signInWithEmail(email: String, password: String)

    suspend fun signUp(name: String, email: String, password: String)

    suspend fun signInWithGoogleToken(idToken: String, rawNonce: String)
}
