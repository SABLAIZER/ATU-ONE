package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AtuCatalog
import com.example.ui.SignInUiState
import com.example.ui.components.AtuBrandMark
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuThemeToggleButton
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

@Composable
fun SplashScreen() {
    val colors = AtuTheme.colors
    val infiniteTransition = rememberInfiniteTransition(label = "splash_spin")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinner_rotation"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.backgroundBrush)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stars = listOf(
                Offset(size.width * 0.2f, size.height * 0.22f) to colors.gold,
                Offset(size.width * 0.82f, size.height * 0.18f) to colors.blue,
                Offset(size.width * 0.14f, size.height * 0.45f) to colors.goldAccent,
                Offset(size.width * 0.86f, size.height * 0.42f) to colors.gold,
                Offset(size.width * 0.24f, size.height * 0.72f) to colors.blue,
                Offset(size.width * 0.78f, size.height * 0.76f) to colors.goldAccent
            )
            stars.forEachIndexed { idx, (pos, color) ->
                drawCircle(
                    color = color.copy(alpha = 0.45f),
                    radius = if (idx % 2 == 0) 4.dp.toPx() else 2.5.dp.toPx(),
                    center = pos
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.School,
                contentDescription = "ATU graduation cap",
                tint = colors.gold,
                modifier = Modifier.size(84.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "ATU",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 56.sp),
                color = colors.goldAccent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "ONE",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp),
                color = colors.gold,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.university_full_name),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(42.dp))
            Canvas(modifier = Modifier.size(54.dp)) {
                rotate(angle) {
                    drawArc(
                        color = colors.gold,
                        startAngle = 0f,
                        sweepAngle = 210f,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = colors.blue.copy(alpha = 0.75f),
                        startAngle = 230f,
                        sweepAngle = 100f,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.loading_label),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
fun OnboardingScreen(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onGetStarted: () -> Unit,
    onLogin: () -> Unit,
    onLecturerLogin: () -> Unit = {}
) {
    val colors = AtuTheme.colors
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
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(modifier = Modifier.size(48.dp))
                AtuBrandMark(compact = false)
                AtuThemeToggleButton(
                    isDarkTheme = isDarkTheme,
                    onToggle = onToggleTheme
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .size(270.dp)
                    .clip(CircleShape)
                    .border(2.5.dp, colors.gold.copy(alpha = 0.55f), CircleShape)
                    .background(colors.card),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_onboarding_students),
                    contentDescription = "Accra Technical University students illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.onboarding_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.goldAccent,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.onboarding_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onGetStarted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_get_started_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.blue,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = stringResource(R.string.get_started),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                TextButton(
                    onClick = onLogin,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("onboarding_login_button")
                ) {
                    Text(
                        text = stringResource(R.string.login),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.goldAccent
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.terms_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignInScreen(
    state: SignInUiState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onAuthModeChange: (Boolean) -> Unit,
    onFullNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onStudentIdChange: (String) -> Unit,
    onProgramChange: (String) -> Unit,
    onLevelChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onRememberMeChange: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    onGoogleSignIn: (Activity) -> Unit,
    onLecturerLogin: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val colors = AtuTheme.colors
    val context = LocalContext.current
    val activity = remember(context) { context.findHostActivity() }
    var passwordVisible by remember { mutableStateOf(false) }
    var programDropdownExpanded by remember { mutableStateOf(false) }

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
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.weight(1f))
                AtuBrandMark(compact = true)
                Spacer(modifier = Modifier.weight(1f))
                AtuThemeToggleButton(
                    isDarkTheme = isDarkTheme,
                    onToggle = onToggleTheme
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                SegmentedButton(
                    selected = state.isSignUpMode,
                    onClick = { onAuthModeChange(true) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = colors.blue,
                        activeContentColor = Color.White,
                        inactiveContainerColor = colors.card,
                        inactiveContentColor = colors.textSecondary,
                        activeBorderColor = colors.blue,
                        inactiveBorderColor = colors.border
                    ),
                    modifier = Modifier.testTag("auth_mode_signup")
                ) {
                    Text(
                        text = stringResource(R.string.auth_tab_sign_up),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                SegmentedButton(
                    selected = !state.isSignUpMode,
                    onClick = { onAuthModeChange(false) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = colors.blue,
                        activeContentColor = Color.White,
                        inactiveContainerColor = colors.card,
                        inactiveContentColor = colors.textSecondary,
                        activeBorderColor = colors.blue,
                        inactiveBorderColor = colors.border
                    ),
                    modifier = Modifier.testTag("auth_mode_signin")
                ) {
                    Text(
                        text = stringResource(R.string.auth_tab_sign_in),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = if (state.isSignUpMode) stringResource(R.string.sign_up_title) else stringResource(R.string.sign_in_title),
                style = MaterialTheme.typography.headlineLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (state.isSignUpMode) stringResource(R.string.sign_up_subtitle) else stringResource(R.string.sign_in_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = { activity?.let(onGoogleSignIn) },
                enabled = !state.isGoogleSyncing && activity != null,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, colors.gold),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("signin_google_button")
            ) {
                if (state.isGoogleSyncing) {
                    CircularProgressIndicator(
                        color = colors.goldAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Connecting Google Account…", color = colors.goldAccent, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Filled.CloudSync, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Continue with Google (Any Device)",
                        color = colors.goldAccent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = colors.border)
                Text(
                    text = if (state.isSignUpMode) "OR STUDENT SIGNUP" else "OR STUDENT ID + PIN",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = colors.border)
            }

            Spacer(modifier = Modifier.height(12.dp))

            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = colors.card
                ),
                elevation = CardDefaults.elevatedCardElevation(
                    defaultElevation = 4.dp
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.authError != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.error.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, colors.error.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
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
                                    text = state.authError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.input,
                        unfocusedContainerColor = colors.input,
                        focusedBorderColor = colors.blue,
                        unfocusedBorderColor = colors.border,
                        errorBorderColor = colors.error,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedLabelColor = colors.goldAccent,
                        unfocusedLabelColor = colors.textSecondary
                    )

                    if (state.isSignUpMode) {
                        OutlinedTextField(
                            value = state.fullName,
                            onValueChange = onFullNameChange,
                            label = { Text(stringResource(R.string.full_name_label)) },
                            placeholder = { Text(stringResource(R.string.full_name_placeholder), color = colors.textMuted) },
                            leadingIcon = {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = colors.gold)
                            },
                            isError = state.fullNameError != null,
                            supportingText = state.fullNameError?.let { err -> { Text(err, color = colors.error) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signin_fullname_input")
                        )

                        OutlinedTextField(
                            value = state.studentId,
                            onValueChange = onStudentIdChange,
                            label = { Text(stringResource(R.string.student_id_label)) },
                            placeholder = { Text(stringResource(R.string.student_id_placeholder), color = colors.textMuted) },
                            leadingIcon = {
                                Icon(Icons.Filled.Badge, contentDescription = null, tint = colors.blue)
                            },
                            isError = state.studentIdError != null,
                            supportingText = state.studentIdError?.let { err -> { Text(err, color = colors.error) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signin_student_id_input")
                        )

                        ExposedDropdownMenuBox(
                            expanded = programDropdownExpanded,
                            onExpandedChange = { programDropdownExpanded = !programDropdownExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = state.program,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.program_label)) },
                                leadingIcon = {
                                    Icon(Icons.Filled.School, contentDescription = null, tint = colors.blue)
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = programDropdownExpanded)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("signin_program_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = programDropdownExpanded,
                                onDismissRequest = { programDropdownExpanded = false },
                                containerColor = colors.card
                            ) {
                                AtuCatalog.atuPrograms.forEach { prog ->
                                    DropdownMenuItem(
                                        text = { Text(prog, color = colors.textPrimary) },
                                        onClick = {
                                            onProgramChange(prog)
                                            programDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.level_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.testTag("signin_level_selector")
                            ) {
                                items(AtuCatalog.atuLevels) { lvl ->
                                    AtuFilterPill(
                                        label = lvl,
                                        selected = state.level == lvl,
                                        onClick = { onLevelChange(lvl) }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = state.phoneNumber,
                            onValueChange = onPhoneChange,
                            label = { Text(stringResource(R.string.phone_label)) },
                            placeholder = { Text(stringResource(R.string.phone_placeholder), color = colors.textMuted) },
                            leadingIcon = {
                                Icon(Icons.Filled.Phone, contentDescription = null, tint = colors.gold)
                            },
                            isError = state.phoneError != null,
                            supportingText = state.phoneError?.let { err -> { Text(err, color = colors.error) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signin_phone_input")
                        )

                        OutlinedTextField(
                            value = state.email,
                            onValueChange = onEmailChange,
                            label = { Text("Email (optional for cloud backup)") },
                            placeholder = { Text(stringResource(R.string.email_placeholder), color = colors.textMuted) },
                            leadingIcon = {
                                Icon(Icons.Filled.Email, contentDescription = null, tint = colors.blue)
                            },
                            isError = state.emailError != null,
                            supportingText = state.emailError?.let { err -> { Text(err, color = colors.error) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signin_email_input")
                        )
                    } else {
                        OutlinedTextField(
                            value = state.studentId,
                            onValueChange = onStudentIdChange,
                            label = { Text(stringResource(R.string.student_id_label)) },
                            placeholder = { Text(stringResource(R.string.student_id_placeholder), color = colors.textMuted) },
                            leadingIcon = {
                                Icon(Icons.Filled.Badge, contentDescription = null, tint = colors.blue)
                            },
                            isError = state.studentIdError != null,
                            supportingText = state.studentIdError?.let { err -> { Text(err, color = colors.error) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signin_student_id_input")
                        )
                    }

                    OutlinedTextField(
                        value = state.password,
                        onValueChange = onPasswordChange,
                        label = {
                            Text(
                                if (state.isSignUpMode) stringResource(R.string.password_label)
                                else "4-Digit PIN"
                            )
                        },
                        placeholder = { Text(stringResource(R.string.password_placeholder), color = colors.textMuted) },
                        leadingIcon = {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.gold)
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.testTag("auth_password_toggle")
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (passwordVisible) "Hide PIN" else "Show PIN",
                                    tint = colors.textSecondary
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        isError = state.passwordError != null,
                        supportingText = {
                            if (state.passwordError != null) {
                                Text(state.passwordError, color = colors.error)
                            } else if (state.isSignUpMode) {
                                Text("Create a 4-digit PIN (e.g. 1234) — remembered on this device", color = colors.textMuted)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signin_password_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onRememberMeChange(!state.rememberMe) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = state.rememberMe,
                            onCheckedChange = onRememberMeChange,
                            colors = CheckboxDefaults.colors(
                                checkedColor = colors.gold,
                                checkmarkColor = AtuNavyDeep,
                                uncheckedColor = colors.textSecondary
                            ),
                            modifier = Modifier.testTag("signin_remember_checkbox")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.remember_me),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                    }

                    Button(
                        onClick = onSubmit,
                        enabled = !state.isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("signin_submit_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.blue,
                            contentColor = Color.White
                        )
                    ) {
                        if (state.isSubmitting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Text(
                                text = if (state.isSignUpMode) stringResource(R.string.sign_up_cta) else stringResource(R.string.sign_in_cta),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            TextButton(
                onClick = { onAuthModeChange(!state.isSignUpMode) },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = if (state.isSignUpMode) "Already have an account? Sign In" else "New ATU student? Create My Account",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.goldAccent
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Accra Technical University • Barnes Road Campus",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

