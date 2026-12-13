package com.crimson.touch.ui.settings

import android.content.Context
import android.util.Base64
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.crimson.touch.ui.theme.SilverBright
import com.crimson.touch.ui.theme.White
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object AppLockStore {
    private const val PREFS = "crimson_touch_app_lock"
    private const val SALT = "app_lock_pin_salt"
    private const val HASH = "app_lock_pin_hash"
    private const val ENABLED = "enabled"
    private const val ITERATIONS = 210_000

    fun isEnabled(context: Context): Boolean = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getBoolean(ENABLED, false)

    fun setPin(context: Context, pin: String) {
        require(pin.matches(Regex("[0-9]{4,12}"))) { "Choose a PIN with 4 to 12 digits." }
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        val hash = derive(pin, salt)
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .putBoolean(ENABLED, true)
            .commit()
        salt.fill(0)
        hash.fill(0)
        check(saved) { "Could not save app lock settings." }
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(SALT).remove(HASH).putBoolean(ENABLED, false).commit()
    }

    fun verify(context: Context, pin: String): Boolean {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val salt = runCatching { Base64.decode(preferences.getString(SALT, null), Base64.NO_WRAP) }.getOrNull() ?: return false
        val expected = runCatching { Base64.decode(preferences.getString(HASH, null), Base64.NO_WRAP) }.getOrNull() ?: return false
        val actual = derive(pin, salt)
        return try { MessageDigest.isEqual(expected, actual) }
        finally { salt.fill(0); expected.fill(0); actual.fill(0) }
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256)
        return try {
            val factory = runCatching { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256") }
                .getOrElse { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1") }
            factory.generateSecret(spec).encoded
        } finally { spec.clearPassword() }
    }
}

@Composable
internal fun AppLockSetupDialog(onDismiss: () -> Unit, onSave: (String) -> Boolean) {
    var pin by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set app lock PIN", color = White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Choose a 4 to 12 digit PIN. Crimson Touch will ask for it when you return to the app.", color = SilverBright)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit).take(12); error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = it.filter(Char::isDigit).take(12); error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Confirm PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                error?.let { Text(it, color = androidx.compose.ui.graphics.Color(0xFFFF8C96), modifier = Modifier.padding(top = 2.dp)) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    pin.length !in 4..12 -> error = "Use 4 to 12 digits."
                    pin != confirmation -> error = "The PINs do not match."
                    else -> if (!onSave(pin)) error = "Could not save the app lock. Try again."
                }
            }) { Text("Enable", color = SilverBright) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = SilverBright) } }
    )
}

@Composable
internal fun AppLockGate(onUnlock: (String) -> Boolean) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Crimson Touch is locked", color = White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Enter your app lock PIN to continue.", color = SilverBright)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit).take(12); error = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = error
                )
                if (error) Text("Incorrect PIN. Try again.", color = androidx.compose.ui.graphics.Color(0xFFFF8C96))
            }
        },
        confirmButton = {
            TextButton(onClick = { if (!onUnlock(pin)) error = true }) { Text("Unlock", color = SilverBright) }
        }
    )
}
