package com.personalhisab.app.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personalhisab.app.R
import com.personalhisab.app.ui.components.HisabLogo

private enum class AuthMode { SIGN_IN, SIGN_UP, RESET }

@Composable
fun LoginScreen(vm: AuthViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var mode by rememberSaveable { mutableStateOf(AuthMode.SIGN_IN) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    fun switchTo(m: AuthMode) { mode = m; vm.clearMessage() }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .statusBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        HisabLogo(72.dp)
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(when (mode) {
                AuthMode.SIGN_IN -> R.string.auth_title_sign_in
                AuthMode.SIGN_UP -> R.string.auth_title_sign_up
                AuthMode.RESET -> R.string.auth_title_reset
            }),
            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )

        OutlinedTextField(
            email, { email = it; vm.clearMessage() }, Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.auth_email)) }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        )
        if (mode != AuthMode.RESET) {
            OutlinedTextField(
                password, { password = it; vm.clearMessage() }, Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.auth_password)) }, singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton({ showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            stringResource(R.string.auth_show_password),
                        )
                    }
                },
            )
        }
        if (mode == AuthMode.SIGN_UP) {
            OutlinedTextField(
                confirm, { confirm = it; vm.clearMessage() }, Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.auth_confirm_password)) }, singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            )
        }

        ui.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
        ui.info?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center) }

        Button(
            onClick = {
                when (mode) {
                    AuthMode.SIGN_IN -> vm.signIn(email, password)
                    AuthMode.SIGN_UP -> vm.signUp(email, password, confirm)
                    AuthMode.RESET -> vm.resetPassword(email)
                }
            },
            enabled = !ui.busy, modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            if (ui.busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text(stringResource(when (mode) {
                AuthMode.SIGN_IN -> R.string.auth_action_sign_in
                AuthMode.SIGN_UP -> R.string.auth_action_sign_up
                AuthMode.RESET -> R.string.auth_action_reset
            }))
        }

        when (mode) {
            AuthMode.SIGN_IN -> {
                TextButton({ switchTo(AuthMode.RESET) }) { Text(stringResource(R.string.auth_forgot)) }
                TextButton({ switchTo(AuthMode.SIGN_UP) }) { Text(stringResource(R.string.auth_switch_to_sign_up)) }
            }
            AuthMode.SIGN_UP -> TextButton({ switchTo(AuthMode.SIGN_IN) }) { Text(stringResource(R.string.auth_switch_to_sign_in)) }
            AuthMode.RESET -> TextButton({ switchTo(AuthMode.SIGN_IN) }) { Text(stringResource(R.string.auth_back_to_sign_in)) }
        }
    }
}

/** Shown when the build has no Firebase config: explains why there is no login and lets the user continue offline. */
@Composable
fun NotConfiguredScreen(onContinueOffline: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        HisabLogo(72.dp)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.auth_not_configured), textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Button(onContinueOffline) { Text(stringResource(R.string.auth_continue_offline)) }
    }
}
