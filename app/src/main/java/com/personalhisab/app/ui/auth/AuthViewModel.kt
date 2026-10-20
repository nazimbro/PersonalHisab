package com.personalhisab.app.ui.auth

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.personalhisab.app.HisabApp
import com.personalhisab.app.R
import com.personalhisab.app.data.cloud.AuthResult
import com.personalhisab.app.data.cloud.AuthUser
import com.personalhisab.app.data.cloud.AuthValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AuthUiState(
    val busy: Boolean = false,
    @StringRes val error: Int? = null,
    @StringRes val info: Int? = null,
)

enum class SignOutStep { IDLE, CHECKING, CONFIRM }

class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val auth = (app as HisabApp).auth
    private val sync = (app as HisabApp).sync

    val configured: Boolean = auth.isConfigured

    /** Starts with the already-restored session so a signed-in user never sees a login flash. */
    val user: StateFlow<AuthUser?> = auth.user.stateIn(viewModelScope, SharingStarted.Eagerly, auth.currentUser())
    val syncState = sync.state

    private val _ui = MutableStateFlow(AuthUiState())
    val ui: StateFlow<AuthUiState> = _ui.asStateFlow()

    private val _signOutStep = MutableStateFlow(SignOutStep.IDLE)
    val signOutStep: StateFlow<SignOutStep> = _signOutStep.asStateFlow()

    fun clearMessage() { _ui.value = AuthUiState() }

    private fun fail(@StringRes message: Int) { _ui.value = AuthUiState(error = message) }

    fun signIn(email: String, password: String) {
        if (!AuthValidator.isValidEmail(email)) return fail(R.string.auth_error_email)
        if (password.isEmpty()) return fail(R.string.auth_error_password_required)
        submit { auth.signIn(email, password) }
    }

    fun signUp(email: String, password: String, confirm: String) {
        if (!AuthValidator.isValidEmail(email)) return fail(R.string.auth_error_email)
        if (!AuthValidator.isValidPassword(password)) return fail(R.string.auth_error_weak)
        if (password != confirm) return fail(R.string.auth_error_mismatch)
        submit { auth.signUp(email, password) }
    }

    fun resetPassword(email: String) {
        if (!AuthValidator.isValidEmail(email)) return fail(R.string.auth_error_email)
        submit(successInfo = R.string.auth_reset_sent) { auth.sendPasswordReset(email) }
    }

    private fun submit(@StringRes successInfo: Int? = null, call: suspend () -> AuthResult) {
        if (_ui.value.busy) return
        _ui.value = AuthUiState(busy = true)
        viewModelScope.launch {
            _ui.value = when (val result = call()) {
                is AuthResult.Success -> AuthUiState(info = successInfo)
                is AuthResult.Failure -> AuthUiState(error = result.message)
            }
        }
    }

    fun syncNow() { viewModelScope.launch { sync.syncNow() } }

    /**
     * Tries to sync first so nothing is lost. If that fails (e.g. offline) the user must confirm
     * with [force] = true, because unsynced changes could be discarded if another account signs in.
     */
    fun signOut(force: Boolean = false) {
        if (_signOutStep.value == SignOutStep.CHECKING) return
        viewModelScope.launch {
            if (!force) {
                _signOutStep.value = SignOutStep.CHECKING
                if (!sync.syncNow()) {
                    _signOutStep.value = SignOutStep.CONFIRM
                    return@launch
                }
            }
            auth.signOut()
            _signOutStep.value = SignOutStep.IDLE
        }
    }

    fun cancelSignOut() { _signOutStep.value = SignOutStep.IDLE }
}
