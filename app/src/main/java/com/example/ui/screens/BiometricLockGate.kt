package com.example.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AuthAttemptResult
import com.example.security.BiometricAuthHelper
import com.example.security.BiometricAvailability
import com.example.security.findFragmentActivity
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.theme.AtuTheme

@Composable
fun BiometricLockGate(
    studentId: String,
    onUnlocked: () -> Unit,
    onVerifyPassword: (String, (AuthAttemptResult) -> Unit) -> Unit,
    onPromptVisibilityChange: (Boolean) -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val colors = AtuTheme.colors
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }

    val biometricAvailability = remember(context) {
        BiometricAuthHelper.checkBiometricAvailability(context)
    }
    val deviceCredentialAvailable = remember(context) {
        BiometricAuthHelper.canUseDeviceCredential(context)
    }

    var showPasswordDialog by remember { mutableStateOf(false) }
    var authStatusMessage by remember { mutableStateOf<String?>(null) }
    var autoPromptTriggered by rememberSaveable { mutableStateOf(false) }

    val launchBiometricPrompt = {
        if (activity == null) {
            showPasswordDialog = true
        } else {
            authStatusMessage = null
            onPromptVisibilityChange(true)
            BiometricAuthHelper.authenticateWithBiometrics(
                activity = activity,
                title = "Unlock ATU Wallet & Profile",
                subtitle = "Use your fingerprint or face to view sensitive student & wallet data",
                onSuccess = {
                    onPromptVisibilityChange(false)
                    onStatusMessage("Wallet & Profile unlocked")
                    onUnlocked()
                },
                onUsePasswordFallback = {
                    onPromptVisibilityChange(false)
                    showPasswordDialog = true
                },
                onCancelled = {
                    onPromptVisibilityChange(false)
                    authStatusMessage = "Authentication cancelled. Tap below to try again."
                },
                onError = { err ->
                    onPromptVisibilityChange(false)
                    authStatusMessage = err
                }
            )
        }
    }

    val launchDeviceCredentialPrompt = {
        if (activity == null) {
            showPasswordDialog = true
        } else {
            authStatusMessage = null
            onPromptVisibilityChange(true)
            BiometricAuthHelper.authenticateWithDeviceCredential(
                activity = activity,
                title = "Unlock ATU Wallet & Profile",
                subtitle = "Confirm your device PIN, pattern, or password",
                onSuccess = {
                    onPromptVisibilityChange(false)
                    onStatusMessage("Wallet & Profile unlocked")
                    onUnlocked()
                },
                onCancelled = {
                    onPromptVisibilityChange(false)
                    authStatusMessage = "Verification cancelled. Tap below to retry."
                },
                onError = { err ->
                    onPromptVisibilityChange(false)
                    authStatusMessage = err
                }
            )
        }
    }

    LaunchedEffect(biometricAvailability) {
        if (!autoPromptTriggered && biometricAvailability == BiometricAvailability.AVAILABLE && activity != null) {
            autoPromptTriggered = true
            launchBiometricPrompt()
        }
    }

    val availabilityBadgeText = when (biometricAvailability) {
        BiometricAvailability.AVAILABLE -> "Fingerprint / Face Ready"
        BiometricAvailability.NOT_ENROLLED -> if (deviceCredentialAvailable) "Device PIN Ready" else "No Biometrics Enrolled"
        BiometricAvailability.TEMPORARILY_UNAVAILABLE -> "Sensor Busy • 4-Digit PIN Ready"
        BiometricAvailability.UNAVAILABLE -> if (deviceCredentialAvailable) "Device PIN Ready" else "4-Digit PIN Verification"
    }

    val maskedId = remember(studentId) {
        val trimmed = studentId.trim()
        if (trimmed.length <= 4) "Protected Student ID"
        else "ID: ${trimmed.take(2)}••••${trimmed.takeLast(2)}"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.backgroundBrush)
            .statusBarsPadding()
            .padding(20.dp)
            .testTag("biometric_lock_gate"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AtuSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = colors.gold.copy(alpha = 0.6f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AtuIconCircle(
                        icon = if (biometricAvailability == BiometricAvailability.AVAILABLE) {
                            Icons.Filled.Fingerprint
                        } else {
                            Icons.Filled.Lock
                        },
                        tint = colors.gold,
                        backgroundColor = colors.goldContainer,
                        sizeDp = 76
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AtuBadge(
                            text = availabilityBadgeText,
                            backgroundColor = colors.blueContainer,
                            contentColor = colors.blue,
                            icon = Icons.Filled.Security
                        )
                        AtuBadge(
                            text = maskedId,
                            backgroundColor = colors.goldContainer,
                            contentColor = colors.goldAccent
                        )
                    }

                    Text(
                        text = "Wallet & Profile Locked",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Verify your identity with fingerprint, face unlock, or your ATU ONE 4-digit PIN to view your wallet balance, transactions, and personal student details.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )

                    if (!authStatusMessage.isNullOrBlank()) {
                        Text(
                            text = authStatusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("biometric_status_error")
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    when {
                        biometricAvailability == BiometricAvailability.AVAILABLE -> {
                            Button(
                                onClick = launchBiometricPrompt,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("biometric_unlock_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.blue,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Fingerprint,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Unlock with Fingerprint / Face",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        deviceCredentialAvailable -> {
                            Button(
                                onClick = launchDeviceCredentialPrompt,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("biometric_unlock_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.blue,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Unlock with Device PIN / Pattern",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        else -> {
                            Button(
                                onClick = { showPasswordDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("biometric_unlock_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.blue,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Password,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Verify with 4-Digit PIN",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (biometricAvailability == BiometricAvailability.AVAILABLE || deviceCredentialAvailable) {
                        OutlinedButton(
                            onClick = { showPasswordDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("biometric_password_fallback_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.gold)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Password,
                                contentDescription = null,
                                tint = colors.goldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Use 4-Digit PIN Instead",
                                color = colors.goldAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (biometricAvailability == BiometricAvailability.NOT_ENROLLED) {
                        Text(
                            text = "Tip: Enroll Fingerprint or Face Unlock in Android Settings for one-touch access.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    if (showPasswordDialog) {
        var passwordInput by remember { mutableStateOf("") }
        var passwordVisible by remember { mutableStateOf(false) }
        var passwordError by remember { mutableStateOf<String?>(null) }
        var verifying by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!verifying) showPasswordDialog = false },
            containerColor = colors.card,
            icon = {
                AtuIconCircle(
                    icon = Icons.Filled.Password,
                    tint = colors.gold,
                    backgroundColor = colors.goldContainer,
                    sizeDp = 46
                )
            },
            title = { Text("Verify 4-Digit PIN", color = colors.goldAccent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your ATU ONE 4-digit PIN to unlock Wallet & Profile.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            passwordError = null
                        },
                        label = { Text("4-Digit PIN") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = colors.textSecondary
                                )
                            }
                        },
                        isError = passwordError != null,
                        supportingText = passwordError?.let { err -> { Text(err, color = colors.error) } },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.input,
                            unfocusedContainerColor = colors.input,
                            focusedBorderColor = colors.blue,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("biometric_password_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !verifying,
                    onClick = {
                        verifying = true
                        onVerifyPassword(passwordInput) { result ->
                            verifying = false
                            when (result) {
                                is AuthAttemptResult.Success -> {
                                    showPasswordDialog = false
                                }
                                is AuthAttemptResult.Failure -> {
                                    passwordError = result.message
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White),
                    modifier = Modifier.testTag("biometric_password_confirm_button")
                ) {
                    Text(if (verifying) "Checking..." else "Unlock", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !verifying,
                    onClick = { showPasswordDialog = false }
                ) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}
