package com.metrolist.shared.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.createSupabaseClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private const val SUPABASE_URL = "https://kbrbneymsocuzpbpziwy.supabase.co"
private const val SUPABASE_PUBLISHABLE_KEY = "sb_publishable_Dr4DzrXOlEt-Cr-3A65HRQ_csc0LSN8"

private val supabase by lazy {
    createSupabaseClient(
        supabaseUrl = SUPABASE_URL,
        supabaseKey = SUPABASE_PUBLISHABLE_KEY,
    ) {
        install(Auth)
    }
}

private fun usernameError(username: String): String? =
    when {
        username.length < 3 || username.length > 20 -> "Username must be 3 to 20 characters"
        !username.all { it in 'a'..'z' || it in '0'..'9' || it == '_' } ->
            "Use only lowercase letters, numbers and _"
        else -> null
    }

private fun fakeEmail(username: String) = "$username@sonic.app"

@Composable
fun AccountScreen(onClose: () -> Unit = {}) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var signedInAs by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun submit(signUp: Boolean) {
        val problem =
            usernameError(username)
                ?: if (password.length < 8) "Password must be at least 8 characters" else null
        if (problem != null) {
            message = problem
            return
        }
        val userEmail = fakeEmail(username)
        val userPass = password
        val userName = username
        scope.launch {
            busy = true
            message = ""
            try {
                if (signUp) {
                    supabase.auth.signUpWith(Email) {
                        email = userEmail
                        this.password = userPass
                    }
                } else {
                    supabase.auth.signInWith(Email) {
                        email = userEmail
                        this.password = userPass
                    }
                }
                signedInAs = userName
                password = ""
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = e.message ?: "Something went wrong"
            } finally {
                busy = false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("SONIC account", style = MaterialTheme.typography.headlineMedium)
        if (signedInAs != null) {
            Text("Signed in as $signedInAs")
            Button(onClick = {
                scope.launch {
                    try {
                        supabase.auth.signOut()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        // Ignore sign-out errors; the local session is cleared anyway.
                    }
                    signedInAs = null
                }
            }) { Text("Log out") }
        } else {
            OutlinedTextField(
                value = username,
                onValueChange = { username = it.trim().lowercase() },
                label = { Text("Username") },
                singleLine = true,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                enabled = !busy,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { submit(signUp = true) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Create account") }
            OutlinedButton(
                onClick = { submit(signUp = false) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Log in") }
        }
        if (message.isNotEmpty()) Text(message)
        OutlinedButton(onClick = onClose) { Text("Close") }
    }
}
