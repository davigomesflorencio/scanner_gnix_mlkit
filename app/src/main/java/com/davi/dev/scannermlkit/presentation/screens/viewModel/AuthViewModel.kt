package com.davi.dev.scannermlkit.presentation.screens.viewModel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davi.dev.scannermlkit.BuildConfig
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.data.repository.SupabaseAuthRepository
import com.davi.dev.scannermlkit.domain.repository.AuthRepository
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID

sealed class AuthState {
    object Idle : AuthState()

    object Loading : AuthState()

    object Success : AuthState()

    object AccountCreateSuccess : AuthState()

    data class Error(
        val message: String,
    ) : AuthState()
}

class AuthViewModel @JvmOverloads constructor(
    application: Application,
    private val auth: AuthRepository = SupabaseAuthRepository(),
) : AndroidViewModel(application) {
    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    init {
        checkSession()
    }

    fun currentAvatarUrl(): String? = auth.avatarUrl()

    fun checkSession() {
        viewModelScope.launch {
            try {
                if (auth.hasSession()) {
                    _authState.value = AuthState.Success
                }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Error checking session", e)
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            try {
                auth.signOut()
                _authState.value = AuthState.Idle
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Error signing out", e)
            }
        }
    }

    fun signInWithEmail(
        email: String,
        password: String,
    ) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                auth.signInWithEmail(email, password)
                _authState.value = AuthState.Success
            } catch (e: AuthRestException) {
                Log.e("AuthViewModel", "AuthRestException during sign in: ${e.error} - ${e.description}", e)
                val message =
                    when (e.error) {
                        "invalid_credentials" -> getApplication<Application>().getString(R.string.incorrect_email_or_password)
                        "email_not_confirmed" -> getApplication<Application>().getString(R.string.email_not_confirmed)
                        else -> e.description ?: getApplication<Application>().getString(R.string.sign_in_failed_credentials)
                    }
                _authState.value = AuthState.Error(message)
            } catch (e: RestException) {
                Log.e("AuthViewModel", "RestException during sign in", e)
                _authState.value = AuthState.Error(getApplication<Application>().getString(R.string.sign_in_failed_connection))
            } catch (e: IOException) {
                Log.w("AuthViewModel", "No internet connection", e)
                _authState.value = AuthState.Error(getApplication<Application>().getString(R.string.no_internet_connection))
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Exception during sign in", e)
                _authState.value = AuthState.Error(e.message ?: getApplication<Application>().getString(R.string.sign_in_error))
            }
        }
    }

    fun signUp(
        name: String,
        email: String,
        password: String,
    ) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                auth.signUp(name, email, password)
                _authState.value = AuthState.AccountCreateSuccess
            } catch (e: AuthRestException) {
                Log.e("AuthViewModel", "AuthRestException during sign up: ${e.error} - ${e.description}", e)
                val message =
                    when (e.error) {
                        "user_already_exists" -> getApplication<Application>().getString(R.string.email_already_in_use)
                        else -> e.description ?: getApplication<Application>().getString(R.string.account_creation_failed, e.message)
                    }
                _authState.value = AuthState.Error(message)
            } catch (e: RestException) {
                Log.e("AuthViewModel", "RestException during sign up", e)
                _authState.value = AuthState.Error(getApplication<Application>().getString(R.string.account_creation_failed_connection))
            } catch (e: IOException) {
                Log.w("AuthViewModel", "No internet connection", e)
                _authState.value = AuthState.Error(getApplication<Application>().getString(R.string.no_internet_connection))
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Exception during sign up", e)
                _authState.value = AuthState.Error(e.message ?: getApplication<Application>().getString(R.string.account_creation_error))
            }
        }
    }

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val credentialManager = CredentialManager.create(context)

            val rawNonce = UUID.randomUUID().toString()
            val bytes = rawNonce.toByteArray()
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest(bytes)
            val hashedNonce = digest.fold("") { str, it -> str + "%02x".format(it) }

            val serverClientId = BuildConfig.googleClientId

            val googleIdOption: GetGoogleIdOption =
                GetGoogleIdOption
                    .Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(serverClientId)
                    .setNonce(hashedNonce)
                    .setAutoSelectEnabled(false)
                    .build()

            val request: GetCredentialRequest =
                GetCredentialRequest
                    .Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

            try {
                val result =
                    credentialManager.getCredential(
                        request = request,
                        context = context,
                    )
                val googleIdTokenCredential =
                    GoogleIdTokenCredential
                        .createFrom(result.credential.data)
                val googleIdToken = googleIdTokenCredential.idToken
                auth.signInWithGoogleToken(googleIdToken, rawNonce)

                _authState.value = AuthState.Success
            } catch (e: NoCredentialException) {
                val errorMsg = getApplication<Application>().getString(R.string.no_google_account)
                Log.w("AuthViewModel", "NoCredentialException: No credentials available.")
                _authState.value = AuthState.Error(errorMsg)
            } catch (e: GetCredentialCancellationException) {
                val message = e.message ?: ""
                if (message.contains("[16]") || message.contains("reauth failed")) {
                    val errorMsg = getApplication<Application>().getString(R.string.google_config_error)
                    Log.e("AuthViewModel", "Error 16: Account reauth failed.")
                    _authState.value = AuthState.Error(errorMsg)
                } else {
                    Log.i("AuthViewModel", "User cancelled the sign-in flow")
                    _authState.value = AuthState.Idle
                }
            } catch (e: GetCredentialException) {
                Log.e("AuthViewModel", "GetCredentialException: ${e.message}", e)
                _authState.value = AuthState.Error(e.message ?: getApplication<Application>().getString(R.string.authentication_failed))
            } catch (e: GoogleIdTokenParsingException) {
                Log.e("AuthViewModel", "GoogleIdTokenParsingException", e)
                _authState.value = AuthState.Error(getApplication<Application>().getString(R.string.google_token_failed))
            } catch (e: AuthRestException) {
                Log.e("AuthViewModel", "AuthRestException during Google sign in", e)
                _authState.value = AuthState.Error(getApplication<Application>().getString(R.string.server_auth_failed_detail, e.description ?: e.error))
            } catch (e: RestException) {
                Log.e("AuthViewModel", "RestException", e)
                _authState.value = AuthState.Error(getApplication<Application>().getString(R.string.server_auth_failed))
            } catch (e: IOException) {
                Log.w("AuthViewModel", "No internet connection", e)
                _authState.value = AuthState.Error(getApplication<Application>().getString(R.string.no_internet_connection))
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Exception", e)
                _authState.value = AuthState.Error(e.message ?: getApplication<Application>().getString(R.string.unknown_error))
            }
        }
    }
}
