package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.LecturerAuthUiState
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuBrandMark
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuThemeToggleButton
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme

private tailrec fun Context.findLecturerHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findLecturerHostActivity()
    else -> null
}

@Composable
fun LecturerSignInScreen(
    state: LecturerAuthUiState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onStaffIdChange: (String) -> Unit,
    onLecturerGoogleSignIn: (Activity) -> Unit,
    onBackToStudentLogin: () -> Unit
) {
    BackHandler(onBack = onBackToStudentLogin)
    val colors = AtuTheme.colors
    val context = LocalContext.current
    val activity = remember(context) { context.findLecturerHostActivity() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.backgroundBrush)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackToStudentLogin,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("lecturer_signin_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Student Login",
                        tint = colors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                AtuBrandMark(compact = true)
                Spacer(modifier = Modifier.weight(1f))
                AtuThemeToggleButton(
                    isDarkTheme = isDarkTheme,
                    onToggle = onToggleTheme
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            AtuIconCircle(
                icon = Icons.Filled.School,
                tint = colors.goldAccent,
                backgroundColor = colors.goldContainer,
                sizeDp = 72
            )

            Spacer(modifier = Modifier.height(14.dp))

            AtuBadge(
                text = "STAFF & FACULTY ACCESS",
                backgroundColor = colors.blueContainer,
                contentColor = colors.textPrimary,
                icon = Icons.Filled.VerifiedUser
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Admin & Lecturer Portal",
                style = MaterialTheme.typography.headlineLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Private staff entrance. Sign in with your approved Google account for verified admin reviews or class broadcasts.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = colors.card),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (state.errorMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.error.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, colors.error.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = colors.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = state.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.input,
                        unfocusedContainerColor = colors.input,
                        focusedBorderColor = colors.gold,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedLabelColor = colors.goldAccent,
                        unfocusedLabelColor = colors.textSecondary
                    )

                    OutlinedTextField(
                        value = state.staffId,
                        onValueChange = onStaffIdChange,
                        label = { Text("Staff / Lecturer ID (optional)") },
                        placeholder = { Text("e.g. ATU-LEC-014", color = colors.textMuted) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Badge,
                                contentDescription = null,
                                tint = colors.goldAccent
                            )
                        },
                        supportingText = {
                            Text(
                                text = "Displayed inside your Lecturer Portal — no Student ID required.",
                                color = colors.textMuted
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Done
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lecturer_staff_id_input")
                    )

                    Button(
                        onClick = { activity?.let(onLecturerGoogleSignIn) },
                        enabled = !state.isLoading && activity != null,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.gold,
                            contentColor = AtuNavyDeep
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("lecturer_google_signin_button")
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                color = AtuNavyDeep,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Verifying Lecturer Access…",
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.CloudSync,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Sign In with Staff Google Account",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.blueContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, colors.blue.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = colors.blue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Access is strictly restricted to administrator-approved lecturers. Unauthorized accounts are signed out automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            TextButton(
                onClick = onBackToStudentLogin,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("lecturer_back_to_student_button")
            ) {
                Text(
                    text = "← Back to Student Login",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.goldAccent
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Accra Technical University • Staff Portal",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
        }
    }
}
