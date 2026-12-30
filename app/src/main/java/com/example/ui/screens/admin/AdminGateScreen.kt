package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.AdminSecurity
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LocalLumoraColors
import com.example.ui.theme.PlayfairDisplayFamily
import kotlinx.coroutines.launch

@Composable
fun AdminGateScreen(
    isConfigured: Boolean,
    onBack: () -> Unit,
    onSetupPassphrase: suspend (String) -> Result<Unit>,
    onUnlock: suspend (String) -> Boolean,
    onSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var passphrase by remember { mutableStateOf("") }
    var confirmPassphrase by remember { mutableStateOf("") }
    var showText by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isWorking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val extras = LocalLumoraColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_gate_back_btn")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Admin Access",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = PlayfairDisplayFamily,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = DeepNavy,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.5f)),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = if (isConfigured) "Unlock Book Manager" else "Set Developer Passphrase",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = PlayfairDisplayFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (isConfigured) {
                    "Enter the administrator passphrase to add, edit, publish, or remove books."
                } else {
                    "No default credentials are stored in source code. Create a private passphrase (min. ${AdminSecurity.MIN_PASSPHRASE_LENGTH} characters) to protect the Book Manager on this device. It is stored only as a salted PBKDF2 hash."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(24.dp))

            OutlinedTextField(
                value = passphrase,
                onValueChange = {
                    passphrase = it
                    errorText = null
                },
                label = { Text(if (isConfigured) "Admin Passphrase" else "New Passphrase") },
                singleLine = true,
                visualTransformation = if (showText) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { showText = !showText }) {
                        Icon(
                            imageVector = if (showText) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (showText) "Hide passphrase" else "Show passphrase"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_passphrase_input")
            )

            if (!isConfigured) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = confirmPassphrase,
                    onValueChange = {
                        confirmPassphrase = it
                        errorText = null
                    },
                    label = { Text("Confirm Passphrase") },
                    singleLine = true,
                    visualTransformation = if (showText) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_confirm_passphrase_input")
                )
            }

            if (!errorText.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(22.dp))

            Button(
                enabled = !isWorking,
                onClick = {
                    scope.launch {
                        isWorking = true
                        if (!isConfigured) {
                            when {
                                passphrase.length < AdminSecurity.MIN_PASSPHRASE_LENGTH -> {
                                    errorText = "Passphrase must be at least ${AdminSecurity.MIN_PASSPHRASE_LENGTH} characters."
                                }
                                passphrase != confirmPassphrase -> {
                                    errorText = "Passphrases do not match."
                                }
                                else -> {
                                    onSetupPassphrase(passphrase)
                                        .onSuccess { onSuccess() }
                                        .onFailure { errorText = it.message ?: "Failed to save passphrase." }
                                }
                            }
                        } else {
                            val ok = onUnlock(passphrase)
                            if (ok) {
                                onSuccess()
                            } else {
                                errorText = "Incorrect passphrase."
                            }
                        }
                        isWorking = false
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (extras.isDark) BrightGold else DeepNavy,
                    contentColor = if (extras.isDark) Color(0xFF060B15) else Color(0xFFF7F4EC)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("admin_gate_submit_btn")
            ) {
                Text(
                    text = when {
                        isWorking -> "Verifying…"
                        isConfigured -> "Unlock Book Manager"
                        else -> "Create Passphrase & Enter"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    )
                )
            }
        }
    }
}
