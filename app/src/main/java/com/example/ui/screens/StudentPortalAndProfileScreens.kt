package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AtuCatalog
import com.example.data.AuthAttemptResult
import com.example.data.CloudSellerProfile
import com.example.notifications.FcmTopicManager
import com.example.security.BiometricAuthHelper
import com.example.security.BiometricAvailability
import com.example.security.findFragmentActivity
import com.example.ui.AtuUiState
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuSectionHeader
import com.example.ui.components.AtuStudentAvatar
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.components.AtuThemeToggleButton
import com.example.ui.components.AtuTopBar
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudentPortalSummaryScreen(
    uiState: AtuUiState,
    onPayFeeInstallment: (Double) -> Unit,
    onUnlockWalletSuccess: () -> Unit,
    onVerifyPasswordUnlock: (String, (AuthAttemptResult) -> Unit) -> Unit,
    onBiometricPromptVisibilityChange: (Boolean) -> Unit,
    onStatusMessage: (String) -> Unit,
    onOpenLiveSipWebPortal: () -> Unit,
    onOpenLiveClass: () -> Unit,
    onOpenELibrary: () -> Unit,
    onBack: () -> Unit
) {
    val colors = AtuTheme.colors
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    var showPayDialog by remember { mutableStateOf(false) }
    var showWalletPasswordDialog by remember { mutableStateOf(false) }

    val paid = uiState.session.feesPaidGhs
    val total = uiState.session.totalFeesGhs.coerceAtLeast(1.0)
    val balance = (total - paid).coerceAtLeast(0.0)
    val progress = (paid / total).toFloat().coerceIn(0f, 1f)
    val percentCleared = (progress * 100).toInt()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.backgroundBrush),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            AtuTopBar(title = "Student Portal", onBack = onBack)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    AtuSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = colors.gold.copy(alpha = 0.5f)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AtuIconCircle(
                                    icon = Icons.Filled.Badge,
                                    tint = colors.gold,
                                    backgroundColor = colors.goldContainer,
                                    sizeDp = 46
                                )
                                Column {
                                    Text(
                                        text = uiState.session.fullName.ifBlank { "ATU Student" },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Accra Technical University • SIP Record",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.goldAccent
                                    )
                                }
                            }

                            PortalInfoRow("Student ID", uiState.session.studentId.ifBlank { "Not set" })
                            PortalInfoRow("Programme", uiState.session.program)
                            PortalInfoRow("Level", uiState.session.level)
                            PortalInfoRow("Academic Status", "Active • Registered")
                        }
                    }
                }

                item {
                    AtuSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = colors.blue.copy(alpha = 0.55f)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tuition Fees Status",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textPrimary
                                )
                                AtuBadge(
                                    text = "$percentCleared% Paid",
                                    backgroundColor = if (balance <= 0.0) colors.success.copy(alpha = 0.16f) else colors.goldContainer,
                                    contentColor = if (balance <= 0.0) colors.success else colors.goldAccent
                                )
                            }

                            LinearProgressIndicator(
                                progress = { progress },
                                color = colors.blue,
                                trackColor = colors.input,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(50))
                                    .testTag("portal_fees_progress")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Fees Paid", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    Text(
                                        text = String.format(Locale.US, "GHS %,.2f", paid),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.success,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Balance Due", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    Text(
                                        text = String.format(Locale.US, "GHS %,.2f", balance),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (balance > 0) colors.goldAccent else colors.success,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Text(
                                text = String.format(Locale.US, "Total Semester Fee: GHS %,.2f", total),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )

                            if (balance > 0) {
                                Button(
                                    onClick = {
                                        val locked = uiState.session.biometricLockEnabled && !uiState.isSensitiveSectionUnlocked
                                        if (!locked) {
                                            showPayDialog = true
                                        } else {
                                            val avail = BiometricAuthHelper.checkBiometricAvailability(context)
                                            if (avail == BiometricAvailability.AVAILABLE && activity != null) {
                                                onBiometricPromptVisibilityChange(true)
                                                BiometricAuthHelper.authenticateWithBiometrics(
                                                    activity = activity,
                                                    title = "Authorize ATU Wallet Payment",
                                                    subtitle = "Confirm fingerprint or face to access Wallet balance",
                                                    onSuccess = {
                                                        onBiometricPromptVisibilityChange(false)
                                                        onUnlockWalletSuccess()
                                                        showPayDialog = true
                                                    },
                                                    onUsePasswordFallback = {
                                                        onBiometricPromptVisibilityChange(false)
                                                        showWalletPasswordDialog = true
                                                    },
                                                    onCancelled = {
                                                        onBiometricPromptVisibilityChange(false)
                                                    },
                                                    onError = { err ->
                                                        onBiometricPromptVisibilityChange(false)
                                                        onStatusMessage(err)
                                                    }
                                                )
                                            } else if (BiometricAuthHelper.canUseDeviceCredential(context) && activity != null) {
                                                onBiometricPromptVisibilityChange(true)
                                                BiometricAuthHelper.authenticateWithDeviceCredential(
                                                    activity = activity,
                                                    title = "Authorize ATU Wallet Payment",
                                                    subtitle = "Confirm device PIN, pattern, or password to access Wallet",
                                                    onSuccess = {
                                                        onBiometricPromptVisibilityChange(false)
                                                        onUnlockWalletSuccess()
                                                        showPayDialog = true
                                                    },
                                                    onCancelled = {
                                                        onBiometricPromptVisibilityChange(false)
                                                    },
                                                    onError = { err ->
                                                        onBiometricPromptVisibilityChange(false)
                                                        onStatusMessage(err)
                                                    }
                                                )
                                            } else {
                                                showWalletPasswordDialog = true
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("portal_pay_fee_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.blue,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text("Pay Fee Balance from ATU Wallet", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                item {
                    AtuSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onOpenLiveSipWebPortal
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AtuIconCircle(
                                icon = Icons.Filled.Language,
                                tint = colors.blue,
                                backgroundColor = colors.blueContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Open Live ATU SIP Web Portal",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Access official icampus.atu.edu.gh & atu.edu.gh online",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Launch online SIP",
                                tint = colors.gold
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AtuSurfaceCard(
                            modifier = Modifier.weight(1f),
                            borderColor = colors.blue.copy(alpha = 0.5f),
                            onClick = onOpenLiveClass
                        ) {
                            AtuIconCircle(Icons.Filled.VideoCall, colors.blue, colors.blueContainer, 40)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("ATU Live Class", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text("Jitsi Virtual Lectures", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        AtuSurfaceCard(
                            modifier = Modifier.weight(1f),
                            borderColor = colors.gold.copy(alpha = 0.5f),
                            onClick = onOpenELibrary
                        ) {
                            AtuIconCircle(Icons.AutoMirrored.Filled.MenuBook, colors.gold, colors.goldContainer, 40)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("ATU E-Library", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text("Books, Notes & PDFs", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                }
            }
        }
    }

    if (showPayDialog) {
        var amountText by remember { mutableStateOf(balance.toInt().coerceAtLeast(100).toString()) }
        AlertDialog(
            onDismissRequest = { showPayDialog = false },
            containerColor = colors.card,
            title = { Text("Pay Tuition Installment", color = colors.goldAccent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = String.format(Locale.US, "Wallet Balance: GHS %,.2f", uiState.walletBalanceGhs),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.blue
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount (GHS)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.input,
                            unfocusedContainerColor = colors.input,
                            focusedBorderColor = colors.blue,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (amt > 0) {
                            onPayFeeInstallment(amt.coerceAtMost(balance))
                            showPayDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White)
                ) {
                    Text("Pay Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPayDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    if (showWalletPasswordDialog) {
        var passwordInput by remember { mutableStateOf("") }
        var passwordError by remember { mutableStateOf<String?>(null) }
        var verifying by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!verifying) showWalletPasswordDialog = false },
            containerColor = colors.card,
            title = { Text("Verify Wallet Access", color = colors.goldAccent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter your ATU ONE 4-digit PIN to authorize Wallet access.",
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
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = passwordError != null,
                        supportingText = passwordError?.let { err -> { Text(err, color = colors.error) } },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.input,
                            unfocusedContainerColor = colors.input,
                            focusedBorderColor = colors.blue,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !verifying,
                    onClick = {
                        verifying = true
                        onVerifyPasswordUnlock(passwordInput) { res ->
                            verifying = false
                            when (res) {
                                is AuthAttemptResult.Success -> {
                                    showWalletPasswordDialog = false
                                    showPayDialog = true
                                }
                                is AuthAttemptResult.Failure -> {
                                    passwordError = res.message
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White)
                ) {
                    Text(if (verifying) "Checking..." else "Verify")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !verifying,
                    onClick = { showWalletPasswordDialog = false }
                ) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun PortalInfoRow(label: String, value: String) {
    val colors = AtuTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.input,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    uiState: AtuUiState,
    listState: LazyListState = rememberLazyListState(),
    scrollResetTick: Int = 0,
    onOpenStudentPortal: () -> Unit,
    onOpenLiveClass: () -> Unit,
    onOpenCgpa: () -> Unit,
    onTopUp: (Double, String, String) -> Unit,
    onUpdateProfile: (String, String, String, String?) -> Unit,
    onPickProfilePhoto: (String) -> Unit,
    onClearProfilePhoto: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleCampusNewsAlerts: (Boolean) -> Unit = {},
    onToggleDeadlineAlerts: (Boolean) -> Unit = {},
    onRefreshFcmToken: () -> Unit = {},
    onToggleBiometricLock: (Boolean) -> Unit,
    onLockWalletAndProfile: () -> Unit,
    onUnlockBiometricSuccess: () -> Unit,
    onVerifyPasswordUnlock: (String, (AuthAttemptResult) -> Unit) -> Unit,
    onBiometricPromptVisibilityChange: (Boolean) -> Unit,
    onStatusMessage: (String) -> Unit,
    onRefreshOfflineCache: () -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onLinkGoogleAccount: (Activity) -> Unit = {},
    onSaveGoogleMapsApiKey: (String) -> Unit = {},
    onRefreshOwnerQueue: () -> Unit = {},
    onSetSellerActive: (CloudSellerProfile, Boolean) -> Unit = { _, _ -> },
    onRemoveSeller: (CloudSellerProfile) -> Unit = {},
    onOpenCampusMapPin: (String) -> Unit = {},
    onOpenHostels: () -> Unit = {},
    onOpenELibrary: () -> Unit = {},
    onOpenPastQuestions: () -> Unit = {},
    onToggleHostelBookmark: (String, String, String) -> Unit = { _, _, _ -> },
    onToggleSavedBook: (com.example.data.LibraryBookEntity) -> Unit = {},
    onToggleOfflinePaper: (String, String?) -> Unit = { _, _ -> },
    onRefreshSupportTickets: () -> Unit = {},
    onSubmitSupportTicket: (String, String, String, () -> Unit) -> Unit = { _, _, _, _ -> },
    onSignOut: () -> Unit
) {
    val isLocked = uiState.session.biometricLockEnabled && !uiState.isSensitiveSectionUnlocked
    if (isLocked) {
        BiometricLockGate(
            studentId = uiState.session.studentId,
            onUnlocked = onUnlockBiometricSuccess,
            onVerifyPassword = onVerifyPasswordUnlock,
            onPromptVisibilityChange = onBiometricPromptVisibilityChange,
            onStatusMessage = onStatusMessage
        )
        return
    }

    val colors = AtuTheme.colors
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val hostActivity = remember(context) { context.findFragmentActivity() }
    val biometricAvailability = remember(context) {
        BiometricAuthHelper.checkBiometricAvailability(context)
    }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showUpdatesDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onToggleNotifications(true)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickProfilePhoto(uri.toString())
        }
    }

    val launchProfilePhotoPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    LaunchedEffect(scrollResetTick) {
        if (scrollResetTick > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val paid = uiState.session.feesPaidGhs
    val total = uiState.session.totalFeesGhs.coerceAtLeast(1.0)
    val balance = (total - paid).coerceAtLeast(0.0)
    val progress = (paid / total).toFloat().coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.backgroundBrush),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Profile & Portal",
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AtuThemeToggleButton(
                            isDarkTheme = uiState.session.isDarkTheme,
                            onToggle = { onSetDarkTheme(!uiState.session.isDarkTheme) }
                        )
                        IconButton(onClick = { showEditProfileDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit student profile",
                                tint = colors.goldAccent
                            )
                        }
                    }
                }
            }

            item {
                AtuSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clickable(onClick = launchProfilePhotoPicker)
                                .testTag("profile_avatar_picker"),
                            contentAlignment = Alignment.BottomEnd
                        ) {
                            AtuStudentAvatar(
                                photoPath = uiState.session.profilePhotoPath,
                                contentDescription = "Student avatar — tap to change photo",
                                sizeDp = 88
                            )
                            Surface(
                                shape = CircleShape,
                                color = colors.gold,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.PhotoCamera,
                                        contentDescription = "Upload profile photo",
                                        tint = AtuNavyDeep,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = launchProfilePhotoPicker,
                                modifier = Modifier.testTag("profile_change_photo_button")
                            ) {
                                Text(
                                    text = if (uiState.session.profilePhotoPath.isNotBlank()) "Change Photo" else "Add Profile Photo",
                                    color = colors.blue,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (uiState.session.profilePhotoPath.isNotBlank()) {
                                TextButton(onClick = onClearProfilePhoto) {
                                    Text("Remove", color = colors.textMuted)
                                }
                            }
                        }
                        Text(
                            text = uiState.session.fullName.ifBlank { "ATU Student" },
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                        AtuBadge(
                            text = "Student ID: ${uiState.session.studentId.ifBlank { "Not set" }}",
                            backgroundColor = colors.goldContainer,
                            contentColor = colors.goldAccent
                        )
                        if (uiState.isVerifiedSeller) {
                            AtuBadge(
                                text = "Verified Seller • ${uiState.currentSellerBusinessName.ifBlank { "Approved" }}",
                                backgroundColor = colors.success.copy(alpha = 0.16f),
                                contentColor = colors.success,
                                icon = Icons.Filled.VerifiedUser
                            )
                        }
                        Text(
                            text = "${uiState.session.program} • ${uiState.session.level}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        Text(
                            text = "${uiState.session.email} • ${uiState.session.phoneNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                }
            }

            // Dedicated Global Theme Toggle Card
            item {
                AtuSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = colors.gold.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AtuIconCircle(
                                icon = if (uiState.session.isDarkTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                                tint = if (uiState.session.isDarkTheme) colors.gold else colors.blue,
                                backgroundColor = if (uiState.session.isDarkTheme) colors.goldContainer else colors.blueContainer,
                                sizeDp = 42
                            )
                            Column {
                                Text(
                                    text = "App Theme",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = if (uiState.session.isDarkTheme) "Dark Navy Mode active" else "Light Mode active",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        Switch(
                            checked = uiState.session.isDarkTheme,
                            onCheckedChange = onSetDarkTheme,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AtuNavyDeep,
                                checkedTrackColor = colors.gold,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = colors.blue
                            ),
                            modifier = Modifier.testTag("profile_theme_switch")
                        )
                    }
                }
            }

            // Biometric Security Card for Wallet & Profile
            item {
                val hardwareLabel = when (biometricAvailability) {
                    BiometricAvailability.AVAILABLE -> "Fingerprint / Face hardware active"
                    BiometricAvailability.NOT_ENROLLED -> "Enroll biometrics in Settings (password fallback active)"
                    BiometricAvailability.TEMPORARILY_UNAVAILABLE -> "Sensor busy (password fallback active)"
                    BiometricAvailability.UNAVAILABLE -> "Device PIN / password protection active"
                }
                AtuSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_biometric_security_card"),
                    borderColor = if (uiState.session.biometricLockEnabled) {
                        colors.blue.copy(alpha = 0.55f)
                    } else {
                        colors.border
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AtuIconCircle(
                                    icon = Icons.Filled.Fingerprint,
                                    tint = colors.blue,
                                    backgroundColor = colors.blueContainer,
                                    sizeDp = 42
                                )
                                Column {
                                    Text(
                                        text = "Biometric Wallet & Profile Lock",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = hardwareLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.session.biometricLockEnabled,
                                onCheckedChange = onToggleBiometricLock,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AtuNavyDeep,
                                    checkedTrackColor = colors.gold
                                ),
                                modifier = Modifier.testTag("profile_biometric_lock_switch")
                            )
                        }
                        if (uiState.session.biometricLockEnabled) {
                            OutlinedButton(
                                onClick = onLockWalletAndProfile,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_lock_now_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.gold)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = colors.goldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Lock Wallet & Profile Now",
                                    color = colors.goldAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                AtuSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_student_portal_card"),
                    borderColor = colors.blue.copy(alpha = 0.55f),
                    onClick = onOpenStudentPortal
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AtuIconCircle(
                                icon = Icons.Filled.AccountBalance,
                                tint = colors.blue,
                                backgroundColor = colors.blueContainer,
                                sizeDp = 42
                            )
                            Column {
                                Text("Student Portal & Fees", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(
                                    text = String.format(Locale.US, "Balance: GHS %,.2f", balance),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.goldAccent
                                )
                            }
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Student Portal", tint = colors.gold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = colors.blue,
                        trackColor = colors.input,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = String.format(Locale.US, "Paid GHS %,.2f of GHS %,.2f", paid, total),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AtuSurfaceCard(
                        modifier = Modifier.weight(1f),
                        onClick = onOpenLiveClass
                    ) {
                        AtuIconCircle(Icons.Filled.VideoCall, colors.gold, colors.goldContainer, 42)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Live Class", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text("Jitsi Lecture Room", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    AtuSurfaceCard(
                        modifier = Modifier.weight(1f),
                        onClick = onOpenCgpa
                    ) {
                        AtuIconCircle(Icons.Filled.Calculate, colors.blue, colors.blueContainer, 42)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("GPA Calculator", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(
                            text = String.format(Locale.US, "CGPA %.2f", uiState.gpaSummary.cgpa),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.goldAccent
                        )
                    }
                }
            }

            item {
                val addMoneyGreen = Color(0xFF16A34A)
                val withdrawRed = Color(0xFFDC2626)
                AtuSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_card"),
                    borderColor = colors.gold.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AtuIconCircle(
                                    icon = Icons.Filled.AccountBalanceWallet,
                                    tint = colors.gold,
                                    backgroundColor = colors.goldContainer,
                                    sizeDp = 38
                                )
                                Text(
                                    text = "My Wallet",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            AtuBadge(
                                text = "SUMMARY",
                                backgroundColor = colors.blueContainer,
                                contentColor = colors.blue
                            )
                        }

                        Text(
                            text = String.format(Locale.US, "GHS %,.2f", uiState.walletBalanceGhs),
                            style = MaterialTheme.typography.displayMedium,
                            color = colors.goldAccent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("wallet_balance_text")
                        )

                        Text(
                            text = "Current ATU ONE wallet balance & recent activity",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            item {
                AtuSectionHeader(
                    title = "Transaction History",
                    subtitle = "Recent Wallet Activity"
                )
            }

            items(uiState.transactions.take(8), key = { it.id }) { tx ->
                AtuSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AtuIconCircle(
                            icon = if (tx.isCredit) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                            tint = if (tx.isCredit) colors.success else colors.error,
                            backgroundColor = if (tx.isCredit) colors.success.copy(alpha = 0.16f) else colors.error.copy(alpha = 0.14f),
                            sizeDp = 42
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(tx.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Text(
                            text = (if (tx.isCredit) "+" else "-") + String.format(Locale.US, "GHS %.2f", tx.amountGhs),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (tx.isCredit) colors.success else colors.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            item {
                ProfileSavedItemsHubCard(
                    uiState = uiState,
                    onOpenHostels = onOpenHostels,
                    onOpenELibrary = onOpenELibrary,
                    onOpenPastQuestions = onOpenPastQuestions,
                    onRemoveHostelBookmark = { id, name -> onToggleHostelBookmark(id, "hostel", name) },
                    onRemoveSavedBook = onToggleSavedBook,
                    onRemoveOfflinePaper = { paperId, fileName -> onToggleOfflinePaper(paperId, fileName) }
                )
            }

            item {
                val requestNotificationPermissionIfNeeded: (() -> Unit) -> Unit = { onGranted ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onGranted()
                    }
                }
                val hasToken = uiState.session.fcmToken.isNotBlank()
                val programTopic = remember(uiState.session.program, uiState.session.level) {
                    FcmTopicManager.buildProgramTopic(uiState.session.program, uiState.session.level)
                }

                AtuSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_notifications_card"),
                    borderColor = if (hasToken) colors.blue.copy(alpha = 0.45f) else colors.border
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AtuIconCircle(
                                    icon = Icons.Filled.NotificationsActive,
                                    tint = colors.gold,
                                    backgroundColor = colors.goldContainer,
                                    sizeDp = 40
                                )
                                Column {
                                    Text(
                                        text = "Notifications & Push Alerts",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "FCM topics: news, deadlines & $programTopic",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            AtuBadge(
                                text = if (hasToken) "FCM Active" else "Pending",
                                backgroundColor = if (hasToken) colors.success.copy(alpha = 0.16f) else colors.goldContainer,
                                contentColor = if (hasToken) colors.success else colors.goldAccent
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.Notifications, contentDescription = null, tint = colors.gold)
                                Column {
                                    Text("15-Min Class & Exam Alerts", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Text("Local alarms 15 mins before live classes & exams", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                            }
                            Switch(
                                checked = uiState.session.notificationsEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) requestNotificationPermissionIfNeeded { onToggleNotifications(true) }
                                    else onToggleNotifications(false)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AtuNavyDeep,
                                    checkedTrackColor = colors.gold
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = colors.blue)
                                Column {
                                    Text("Campus News Push (FCM)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Text("Announcements, SRC updates & campus events", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                            }
                            Switch(
                                checked = uiState.session.campusNewsAlertsEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) requestNotificationPermissionIfNeeded { onToggleCampusNewsAlerts(true) }
                                    else onToggleCampusNewsAlerts(false)
                                },
                                modifier = Modifier.testTag("profile_fcm_news_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AtuNavyDeep,
                                    checkedTrackColor = colors.gold
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.EventNote, contentDescription = null, tint = colors.goldAccent)
                                Column {
                                    Text("Deadline Alerts Push (FCM)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Text("Registration, fees, exam & submission deadlines", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                            }
                            Switch(
                                checked = uiState.session.deadlineAlertsEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) requestNotificationPermissionIfNeeded { onToggleDeadlineAlerts(true) }
                                    else onToggleDeadlineAlerts(false)
                                },
                                modifier = Modifier.testTag("profile_fcm_deadlines_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AtuNavyDeep,
                                    checkedTrackColor = colors.gold
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRefreshFcmToken,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("profile_fcm_refresh_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.blue)
                            ) {
                                Icon(Icons.Filled.Sync, contentDescription = null, tint = colors.blue, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sync Push", color = colors.blue, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            if (hasToken) {
                                OutlinedButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(uiState.session.fcmToken))
                                        onStatusMessage("FCM device token copied")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("profile_fcm_copy_token_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.7f))
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy Token", color = colors.goldAccent, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            item {
                val downloadedBooksCount = uiState.libraryBooks.count { it.isDownloaded }
                val downloadedPdfsCount = uiState.pastQuestionPdfs.count {
                    it.isDownloaded || uiState.downloadedPaperIds.contains(it.id)
                }
                val latestSyncMillis = uiState.cacheStatuses.maxOfOrNull { it.lastSyncedAt } ?: 0L
                val syncLabel = remember(latestSyncMillis) {
                    if (latestSyncMillis <= 0L) "Ready offline"
                    else SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(latestSyncMillis))
                }

                AtuSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (uiState.isOnline) colors.success.copy(alpha = 0.45f) else colors.gold.copy(alpha = 0.65f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                AtuIconCircle(
                                    icon = if (uiState.isOnline) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                    tint = if (uiState.isOnline) colors.success else colors.goldAccent,
                                    backgroundColor = if (uiState.isOnline) colors.success.copy(alpha = 0.16f) else colors.goldContainer,
                                    sizeDp = 40
                                )
                                Column {
                                    Text(
                                        text = "Offline Room Cache",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Last synced: $syncLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                            AtuBadge(
                                text = if (uiState.isOnline) "Online" else "Offline Mode",
                                backgroundColor = if (uiState.isOnline) colors.success.copy(alpha = 0.16f) else colors.goldContainer,
                                contentColor = if (uiState.isOnline) colors.success else colors.goldAccent
                            )
                        }

                        PortalInfoRow("Timetable & Planner", "${uiState.timetableClasses.size} cached")
                        PortalInfoRow(
                            "Library Books",
                            "$downloadedBooksCount offline / ${uiState.libraryBooks.size} cached"
                        )
                        PortalInfoRow(
                            "Past Question PDFs",
                            "$downloadedPdfsCount offline / ${uiState.pastQuestionPdfs.size} cached"
                        )

                        OutlinedButton(
                            onClick = onRefreshOfflineCache,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_sync_cache_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.blue)
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, tint = colors.blue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync Offline Cache Now", color = colors.blue, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Any-Device Google Cloud Sync Card
            item {
                AtuSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_cloud_sync_card"),
                    borderColor = if (uiState.isCloudLinked) colors.success.copy(alpha = 0.55f) else colors.blue.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AtuIconCircle(
                                icon = Icons.Filled.CloudUpload,
                                tint = if (uiState.isCloudLinked) colors.success else colors.blue,
                                backgroundColor = if (uiState.isCloudLinked) colors.success.copy(alpha = 0.16f) else colors.blueContainer,
                                sizeDp = 42
                            )
                            Column {
                                Text(
                                    text = "Any-Device Account Sync",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = if (uiState.isCloudLinked) {
                                        "Backed up to Google • Log in from any phone"
                                    } else {
                                        "Link Google so you can sign in on any device"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { hostActivity?.let(onLinkGoogleAccount) },
                            enabled = !uiState.isCloudSyncing,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (uiState.isCloudLinked) colors.success else colors.blue)
                        ) {
                            Text(
                                text = when {
                                    uiState.isCloudSyncing -> "Syncing..."
                                    uiState.isCloudLinked -> "Synced"
                                    else -> "Connect"
                                },
                                color = if (uiState.isCloudLinked) colors.success else colors.blue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item {
                StudentSupportCard(
                    isCloudLinked = uiState.isCloudLinked,
                    tickets = uiState.mySupportTickets,
                    isSubmitting = uiState.isSupportSubmitting,
                    onConnectGoogle = { hostActivity?.let(onLinkGoogleAccount) },
                    onRefreshTickets = onRefreshSupportTickets,
                    onSubmitTicket = onSubmitSupportTicket
                )
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("profile_signout_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.7f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = colors.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Logout", color = colors.error, fontWeight = FontWeight.Bold)
                }
            }

            // Version 1.0 Footer
            item {
                AtuSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_version_footer"),
                    borderColor = colors.border
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ATU ONE - Version 1.0",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.goldAccent,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Built by Sabilaizer for ATU Students",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = { showUpdatesDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("profile_check_updates_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.blue)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = null,
                                tint = colors.blue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Check for Updates", color = colors.blue, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showUpdatesDialog) {
        AlertDialog(
            onDismissRequest = { showUpdatesDialog = false },
            containerColor = colors.card,
            icon = {
                AtuIconCircle(
                    icon = Icons.Filled.CheckCircle,
                    tint = colors.success,
                    backgroundColor = colors.success.copy(alpha = 0.16f),
                    sizeDp = 48
                )
            },
            title = { Text("ATU ONE Updates", color = colors.goldAccent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "You are on latest version",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ATU ONE Version 1.0 is up to date with live Campus Map directions, Timetable next-class guidance, VClass, and E-Library.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showUpdatesDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White)
                ) {
                    Text("OK")
                }
            }
        )
    }

    if (showEditProfileDialog) {
        var nameInput by remember { mutableStateOf(uiState.session.fullName) }
        var programInput by remember { mutableStateOf(uiState.session.program) }
        var levelInput by remember { mutableStateOf(uiState.session.level) }
        var phoneInput by remember { mutableStateOf(uiState.session.phoneNumber) }
        var programDropdownOpen by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = colors.card,
            title = { Text("Edit Profile", color = colors.goldAccent) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.input,
                        unfocusedContainerColor = colors.input,
                        focusedBorderColor = colors.blue,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ExposedDropdownMenuBox(
                        expanded = programDropdownOpen,
                        onExpandedChange = { programDropdownOpen = !programDropdownOpen }
                    ) {
                        OutlinedTextField(
                            value = programInput,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Programme") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = programDropdownOpen) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = programDropdownOpen,
                            onDismissRequest = { programDropdownOpen = false },
                            containerColor = colors.card
                        ) {
                            AtuCatalog.atuPrograms.forEach { prog ->
                                DropdownMenuItem(
                                    text = { Text(prog, color = colors.textPrimary) },
                                    onClick = {
                                        programInput = prog
                                        programDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }
                    Text("Level", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AtuCatalog.atuLevels) { lvl ->
                            AtuFilterPill(
                                label = lvl,
                                selected = levelInput == lvl,
                                onClick = { levelInput = lvl }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("Phone / MoMo Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(nameInput, programInput, levelInput, phoneInput)
                        showEditProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}
