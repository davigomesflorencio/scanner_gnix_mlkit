package com.davi.dev.scannermlkit.presentation.screens.viewModel

import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.app
import com.davi.dev.scannermlkit.domain.repository.AuthRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private class FakeAuthRepository : AuthRepository {
    var session = false
    var avatar: String? = null
    var failure: Exception? = null
    var gate: CompletableDeferred<Unit>? = null
    val calls = mutableListOf<String>()

    private suspend fun run(call: String) {
        calls += call
        gate?.await()
        failure?.let { throw it }
    }

    override suspend fun hasSession() = session

    override val googleUserId: Flow<String?> = flowOf(null)

    override suspend fun currentGoogleUserId(): String? = null

    override fun avatarUrl() = avatar

    override suspend fun signOut() = run("signOut")

    override suspend fun signInWithEmail(email: String, password: String) = run("signIn:$email:$password")

    override suspend fun signUp(name: String, email: String, password: String) = run("signUp:$name:$email:$password")

    override suspend fun signInWithGoogleToken(idToken: String, rawNonce: String) = run("google:$idToken")
}

@RunWith(RobolectricTestRunner::class)
class AuthViewModelTest {
    private val repository = FakeAuthRepository()

    private fun vm() = AuthViewModel(app(), repository)

    @Test
    fun startsIdleWithoutASession() {
        assertEquals(AuthState.Idle, vm().authState.value)
    }

    @Test
    fun startsSignedInWhenThereIsAStoredSession() {
        repository.session = true
        assertEquals(AuthState.Success, vm().authState.value)
    }

    @Test
    fun currentAvatarUrl_comesFromTheRepository() {
        repository.avatar = "https://img/me.png"
        assertEquals("https://img/me.png", vm().currentAvatarUrl())
    }

    @Test
    fun signInWithEmail_succeeds() {
        val vm = vm()
        vm.signInWithEmail("a@b.com", "secret")
        assertEquals(listOf("signIn:a@b.com:secret"), repository.calls)
        assertEquals(AuthState.Success, vm.authState.value)
    }

    @Test
    fun signInWithEmail_isLoadingUntilTheServerAnswers() {
        repository.gate = CompletableDeferred()
        val vm = vm()
        vm.signInWithEmail("a@b.com", "secret")
        assertEquals(AuthState.Loading, vm.authState.value)
        repository.gate!!.complete(Unit)
        assertEquals(AuthState.Success, vm.authState.value)
    }

    @Test
    fun signInWithEmail_showsTheExceptionMessage() {
        repository.failure = IllegalStateException("boom")
        val vm = vm()
        vm.signInWithEmail("a@b.com", "secret")
        assertEquals(AuthState.Error("boom"), vm.authState.value)
    }

    @Test
    fun signInWithEmail_usesTheDefaultMessageWhenThereIsNone() {
        repository.failure = IllegalStateException()
        val vm = vm()
        vm.signInWithEmail("a@b.com", "secret")
        assertEquals(AuthState.Error(app().getString(R.string.sign_in_error)), vm.authState.value)
    }

    @Test
    fun signInWithEmail_withoutInternetShowsTheOfflineMessageNotTheRawError() {
        repository.failure = java.io.IOException("HTTP request to https://x.supabase.co failed: Unable to resolve host")
        val vm = vm()
        vm.signInWithEmail("a@b.com", "secret")
        assertEquals(AuthState.Error(app().getString(R.string.no_internet_connection)), vm.authState.value)
    }

    @Test
    fun signUp_withoutInternetShowsTheOfflineMessage() {
        repository.failure = java.io.IOException("offline")
        val vm = vm()
        vm.signUp("Ana", "a@b.com", "secret")
        assertEquals(AuthState.Error(app().getString(R.string.no_internet_connection)), vm.authState.value)
    }

    @Test
    fun signUp_endsInAccountCreated() {
        val vm = vm()
        vm.signUp("Ana", "a@b.com", "secret")
        assertEquals(listOf("signUp:Ana:a@b.com:secret"), repository.calls)
        assertEquals(AuthState.AccountCreateSuccess, vm.authState.value)
    }

    @Test
    fun signUp_usesTheDefaultMessageWhenThereIsNone() {
        repository.failure = IllegalStateException()
        val vm = vm()
        vm.signUp("Ana", "a@b.com", "secret")
        assertEquals(AuthState.Error(app().getString(R.string.account_creation_error)), vm.authState.value)
    }

    @Test
    fun signOut_goesBackToIdle() {
        repository.session = true
        val vm = vm()
        vm.signOut()
        assertEquals(AuthState.Idle, vm.authState.value)
    }

    @Test
    fun signOut_keepsTheStateWhenItFails() {
        repository.session = true
        val vm = vm()
        repository.failure = IllegalStateException("offline")
        vm.signOut()
        assertEquals(AuthState.Success, vm.authState.value)
    }
}
