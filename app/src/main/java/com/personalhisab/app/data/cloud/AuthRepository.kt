package com.personalhisab.app.data.cloud

import android.content.Context
import androidx.annotation.StringRes
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.personalhisab.app.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class AuthUser(val uid: String, val email: String)

sealed interface AuthResult {
    data object Success : AuthResult
    data class Failure(@StringRes val message: Int) : AuthResult
}

/**
 * Thin wrapper over Firebase Auth (email + password). Passwords are never stored or logged by the app;
 * Firebase keeps the session token and restores it on the next launch.
 */
class AuthRepository(private val context: Context) {
    /** False when app/google-services.json was not part of the build: the app then runs fully offline. */
    val isConfigured: Boolean get() = FirebaseApp.getApps(context).isNotEmpty()

    private fun firebase(): FirebaseAuth = FirebaseAuth.getInstance()

    fun currentUser(): AuthUser? =
        if (!isConfigured) null else firebase().currentUser?.let { AuthUser(it.uid, it.email.orEmpty()) }

    val user: Flow<AuthUser?> = callbackFlow {
        if (!isConfigured) {
            trySend(null)
            awaitClose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { fa ->
                trySend(fa.currentUser?.let { AuthUser(it.uid, it.email.orEmpty()) })
            }
            firebase().addAuthStateListener(listener)
            awaitClose { firebase().removeAuthStateListener(listener) }
        }
    }

    suspend fun signIn(email: String, password: String): AuthResult =
        guarded { firebase().signInWithEmailAndPassword(email.trim(), password).await() }

    suspend fun signUp(email: String, password: String): AuthResult =
        guarded { firebase().createUserWithEmailAndPassword(email.trim(), password).await() }

    suspend fun sendPasswordReset(email: String): AuthResult =
        guarded { firebase().sendPasswordResetEmail(email.trim()).await() }

    fun signOut() {
        if (isConfigured) firebase().signOut()
    }

    private suspend fun guarded(block: suspend () -> Unit): AuthResult = try {
        block()
        AuthResult.Success
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        AuthResult.Failure(messageFor(e))
    }

    private fun messageFor(e: Exception): Int = when {
        e is FirebaseNetworkException -> R.string.auth_error_network
        e is FirebaseAuthException -> when (e.errorCode) {
            "ERROR_INVALID_EMAIL" -> R.string.auth_error_email
            "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND", "ERROR_INVALID_CREDENTIAL" -> R.string.auth_error_credentials
            "ERROR_EMAIL_ALREADY_IN_USE" -> R.string.auth_error_in_use
            "ERROR_WEAK_PASSWORD" -> R.string.auth_error_weak
            "ERROR_USER_DISABLED" -> R.string.auth_error_disabled
            "ERROR_TOO_MANY_REQUESTS" -> R.string.auth_error_too_many
            "ERROR_OPERATION_NOT_ALLOWED" -> R.string.auth_error_not_enabled
            else -> R.string.auth_error_generic
        }
        else -> R.string.auth_error_generic
    }
}
