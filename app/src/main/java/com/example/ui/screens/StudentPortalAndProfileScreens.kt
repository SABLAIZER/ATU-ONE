package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.AtuUiState
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuSectionHeader
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.components.AtuThemeToggleButton
import com.example.ui.components.AtuTopBar
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme
import java.util.Locale

@Composable
fun StudentPortalSummaryScreen(
    uiState: AtuUiState,
    onPayFeeInstallment: (Double) -> Unit,
    onOpenLiveSipWebPortal: () -> Unit,
    onOpenLiveClass: () -> Unit,
    onOpenELibrary: () -> Unit,
    onBack: () -> Unit
) {
    val colors = AtuTheme.colors
    var showPayDialog by remember { mutableStateOf(false) }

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
                                    onClick = { showPayDialog = true },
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

@Composable
fun ProfileScreen(
    uiState: AtuUiState,
    listState: LazyListState = rememberLazyListState(),
    scrollResetTick: Int = 0,
    onOpenStudentPortal: () -> Unit,
    onOpenMarketplace: () -> Unit,
    onOpenCgpa: () -> Unit,
    onTopUp: (Double, String) -> Unit,
    onWithdraw: (Double, String) -> Unit,
    onUpdateProfile: (String, String, String) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val colors = AtuTheme.colors
    val context = LocalContext.current
    var showTopUpDialog by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onToggleNotifications(true)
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
                        Image(
                            painter = painterResource(id = R.drawable.img_student_avatar),
                            contentDescription = "Student avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .border(2.dp, colors.gold, CircleShape)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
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
                        onClick = onOpenMarketplace
                    ) {
                        AtuIconCircle(Icons.Filled.Storefront, colors.gold, colors.goldContainer, 42)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Marketplace", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text("Buy & Sell Items", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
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
                AtuSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = colors.gold.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = colors.gold)
                            Text("ATU Wallet Balance", style = MaterialTheme.typography.titleMedium, color = colors.textSecondary)
                        }
                        Text(
                            text = String.format(Locale.US, "GHS %,.2f", uiState.walletBalanceGhs),
                            style = MaterialTheme.typography.displayMedium,
                            color = colors.goldAccent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("wallet_balance_text")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { showTopUpDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("wallet_topup_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Top Up", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showWithdrawDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("wallet_withdraw_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.gold)
                            ) {
                                Text("Withdraw", color = colors.goldAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                AtuSectionHeader(
                    title = "Transaction History",
                    subtitle = "Mobile Money & Tuition Ledger"
                )
            }

            items(uiState.transactions.take(6), key = { it.id }) { tx ->
                AtuSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AtuIconCircle(
                            icon = if (tx.isCredit) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                            tint = if (tx.isCredit) colors.success else colors.goldAccent,
                            backgroundColor = if (tx.isCredit) colors.success.copy(alpha = 0.16f) else colors.goldContainer,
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
                            color = if (tx.isCredit) colors.success else colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            item {
                AtuSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = colors.gold)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("15-Min Class & Exam Alerts", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text("Notifies 15 mins before live classes & exams", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                        Switch(
                            checked = uiState.session.notificationsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onToggleNotifications(enabled)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AtuNavyDeep,
                                checkedTrackColor = colors.gold
                            )
                        )
                    }
                }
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
                    Text("Sign Out / Switch Account", color = colors.error, fontWeight = FontWeight.Bold)
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showTopUpDialog) {
        WalletMoMoDialog(
            title = "Top Up ATU Wallet",
            actionLabel = "Add Funds",
            providers = listOf("MTN MoMo", "Telecel Cash", "AT Money"),
            onConfirm = { amount, provider ->
                onTopUp(amount, provider)
                showTopUpDialog = false
            },
            onDismiss = { showTopUpDialog = false }
        )
    }

    if (showWithdrawDialog) {
        WalletMoMoDialog(
            title = "Withdraw to Mobile Money",
            actionLabel = "Withdraw",
            providers = listOf("MTN MoMo", "Telecel Cash", "AT Money"),
            onConfirm = { amount, provider ->
                onWithdraw(amount, provider)
                showWithdrawDialog = false
            },
            onDismiss = { showWithdrawDialog = false }
        )
    }

    if (showEditProfileDialog) {
        var nameInput by remember { mutableStateOf(uiState.session.fullName) }
        var programInput by remember { mutableStateOf(uiState.session.program) }
        var levelInput by remember { mutableStateOf(uiState.session.level) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = colors.card,
            title = { Text("Edit Student Details", color = colors.goldAccent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = programInput,
                        onValueChange = { programInput = it },
                        label = { Text("Programme") },
                        singleLine = true,
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = levelInput,
                        onValueChange = { levelInput = it },
                        label = { Text("Level") },
                        singleLine = true,
                        colors = fieldColors
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(nameInput, programInput, levelInput)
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

@Composable
private fun WalletMoMoDialog(
    title: String,
    actionLabel: String,
    providers: List<String>,
    onConfirm: (Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AtuTheme.colors
    var amountText by remember { mutableStateOf("100") }
    var selectedProvider by remember { mutableStateOf(providers.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = { Text(title, color = colors.goldAccent) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    providers.forEach { provider ->
                        AtuFilterPill(
                            label = provider,
                            selected = selectedProvider == provider,
                            onClick = { selectedProvider = provider }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    if (amount > 0) onConfirm(amount, selectedProvider)
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.blue, contentColor = Color.White)
            ) {
                Text(actionLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}
