package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AuthScreenMode
import com.example.ui.AuthUiState
import com.example.ui.components.WhatsAppSupportButton
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PitchBlackBg

@Composable
fun LoginSignupAuthScreen(
    deviceId: String,
    isSupabaseConfigured: Boolean,
    authUi: AuthUiState,
    onSwitchMode: (AuthScreenMode) -> Unit,
    onLogin: (email: String, password: String) -> Unit,
    onSignup: (email: String, password: String, confirmPassword: String) -> Unit,
    onVerifySignupOtp: (otpCode: String) -> Unit,
    onSendRecoveryOtp: (email: String) -> Unit,
    onVerifyRecoveryOtp: (otpCode: String) -> Unit,
    onSaveNewPassword: (newPassword: String, confirmPassword: String) -> Unit,
    onAdminLogin: (email: String, password: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }

    LaunchedEffect(authUi.mode, authUi.pendingEmail) {
        if (authUi.pendingEmail.isNotBlank() && authUi.mode == AuthScreenMode.LOGIN) {
            email = authUi.pendingEmail
        }
        otpCode = ""
        if (authUi.mode == AuthScreenMode.LOGIN || authUi.mode == AuthScreenMode.SIGNUP || authUi.mode == AuthScreenMode.FORGET_PASSWORD_NEW) {
            password = ""
            confirmPassword = ""
        }
    }

    BackHandler(enabled = authUi.mode != AuthScreenMode.LOGIN) {
        onSwitchMode(AuthScreenMode.LOGIN)
    }

    val subtitle = when (authUi.mode) {
        AuthScreenMode.LOGIN -> "Owner: Ateeq Rahman • Login"
        AuthScreenMode.SIGNUP, AuthScreenMode.SIGNUP_OTP -> "Naya Account Banao • Signup"
        AuthScreenMode.FORGET_PASSWORD_EMAIL,
        AuthScreenMode.FORGET_PASSWORD_OTP,
        AuthScreenMode.FORGET_PASSWORD_NEW -> "Password Reset • Forget Password"
        AuthScreenMode.ADMIN_LOGIN -> "Owner Admin Panel • Ateeq Rahman"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PitchBlackBg)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.typerboard_icon_fg_1796307814746),
                contentDescription = "AF Mir Typerboard Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.5.dp, EmeraldGreen, RoundedCornerShape(18.dp))
            )

            Text(
                text = "AF Mir Typerboard",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = EmeraldGreen
            )

            if (!isSupabaseConfigured) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberGold.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AmberGold.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                ) {
                    Text(
                        text = "Supabase Secrets missing: Add NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY in AI Studio Secrets, then rebuild.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberGold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CarbonBorder, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (authUi.mode) {
                        AuthScreenMode.LOGIN -> {
                            AuthCardHeader(Icons.Default.Lock, "Account Login")
                            EmailInputBox(
                                value = email,
                                onValueChange = { email = it },
                                label = "Email Box",
                                testTag = "login_email_input"
                            )
                            PasswordInputBox(
                                value = password,
                                onValueChange = { password = it },
                                label = "Password Box",
                                visible = showPassword,
                                onToggleVisible = { showPassword = !showPassword },
                                testTag = "login_password_input"
                            )
                            PrimaryGreenAuthButton(
                                text = "LOGIN",
                                isLoading = authUi.isLoading,
                                enabled = email.isNotBlank() && password.isNotBlank(),
                                testTag = "login_submit_button",
                                onClick = { onLogin(email, password) }
                            )

                            HorizontalDivider(color = CarbonBorder)

                            TextButton(
                                onClick = { onSwitchMode(AuthScreenMode.SIGNUP) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("goto_signup_link")
                            ) {
                                Text(
                                    text = "Naya Account Banao - SIGNUP",
                                    color = EmeraldGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            TextButton(
                                onClick = { onSwitchMode(AuthScreenMode.FORGET_PASSWORD_EMAIL) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("goto_forget_password_link")
                            ) {
                                Text(
                                    text = "Password Bhool Gaye? - FORGET PASSWORD",
                                    color = AmberGold,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        AuthScreenMode.SIGNUP -> {
                            AuthCardHeader(Icons.Default.PersonAdd, "Naya Account Banao (Signup)")
                            EmailInputBox(
                                value = email,
                                onValueChange = { email = it },
                                label = "Email Address",
                                testTag = "signup_email_input"
                            )
                            PasswordInputBox(
                                value = password,
                                onValueChange = { password = it },
                                label = "Password (Min 6 letters)",
                                visible = showPassword,
                                onToggleVisible = { showPassword = !showPassword },
                                testTag = "signup_password_input"
                            )
                            PasswordInputBox(
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it },
                                label = "Confirm Password",
                                visible = showConfirmPassword,
                                onToggleVisible = { showConfirmPassword = !showConfirmPassword },
                                testTag = "signup_confirm_password_input"
                            )
                            PrimaryGreenAuthButton(
                                text = "SIGNUP & SEND 6-DIGIT OTP",
                                isLoading = authUi.isLoading,
                                enabled = email.isNotBlank() && password.isNotBlank() && confirmPassword.isNotBlank(),
                                testTag = "signup_submit_button",
                                onClick = { onSignup(email, password, confirmPassword) }
                            )
                            BackToLoginLink { onSwitchMode(AuthScreenMode.LOGIN) }
                        }

                        AuthScreenMode.SIGNUP_OTP -> {
                            AuthCardHeader(Icons.Default.VerifiedUser, "6 Digit OTP Verify Karein")
                            Text(
                                text = "Email: ${authUi.pendingEmail}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldGreen
                            )
                            OtpInputBox(
                                value = otpCode,
                                onValueChange = { otpCode = it },
                                label = "6 Digit OTP Likho",
                                testTag = "signup_otp_input"
                            )
                            PrimaryGreenAuthButton(
                                text = "VERIFY",
                                isLoading = authUi.isLoading,
                                enabled = otpCode.trim().length >= 6,
                                testTag = "signup_verify_otp_button",
                                onClick = { onVerifySignupOtp(otpCode) }
                            )
                            BackToLoginLink { onSwitchMode(AuthScreenMode.LOGIN) }
                        }

                        AuthScreenMode.FORGET_PASSWORD_EMAIL -> {
                            AuthCardHeader(Icons.Default.LockReset, "Forget Password - Email Likho")
                            EmailInputBox(
                                value = email,
                                onValueChange = { email = it },
                                label = "Apna Registered Email Likho",
                                testTag = "forget_email_input"
                            )
                            PrimaryGreenAuthButton(
                                text = "SEND OTP",
                                isLoading = authUi.isLoading,
                                enabled = email.isNotBlank(),
                                testTag = "forget_send_otp_button",
                                onClick = { onSendRecoveryOtp(email) }
                            )
                            BackToLoginLink { onSwitchMode(AuthScreenMode.LOGIN) }
                        }

                        AuthScreenMode.FORGET_PASSWORD_OTP -> {
                            AuthCardHeader(Icons.Default.Key, "Recovery OTP Verify Karein")
                            Text(
                                text = "OTP Email par bheja gaya: ${authUi.pendingEmail}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldGreen
                            )
                            OtpInputBox(
                                value = otpCode,
                                onValueChange = { otpCode = it },
                                label = "6 Digit OTP Likho",
                                testTag = "forget_otp_input"
                            )
                            PrimaryGreenAuthButton(
                                text = "VERIFY OTP",
                                isLoading = authUi.isLoading,
                                enabled = otpCode.trim().length >= 6,
                                testTag = "forget_verify_otp_button",
                                onClick = { onVerifyRecoveryOtp(otpCode) }
                            )
                            BackToLoginLink { onSwitchMode(AuthScreenMode.FORGET_PASSWORD_EMAIL) }
                        }

                        AuthScreenMode.FORGET_PASSWORD_NEW -> {
                            AuthCardHeader(Icons.Default.Password, "Naya Password Set Karein")
                            PasswordInputBox(
                                value = password,
                                onValueChange = { password = it },
                                label = "Naya Password (Min 6 letters)",
                                visible = showPassword,
                                onToggleVisible = { showPassword = !showPassword },
                                testTag = "forget_new_password_input"
                            )
                            PasswordInputBox(
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it },
                                label = "Confirm Naya Password",
                                visible = showConfirmPassword,
                                onToggleVisible = { showConfirmPassword = !showConfirmPassword },
                                testTag = "forget_confirm_password_input"
                            )
                            PrimaryGreenAuthButton(
                                text = "SAVE",
                                isLoading = authUi.isLoading,
                                enabled = password.isNotBlank() && confirmPassword.isNotBlank(),
                                testTag = "forget_save_password_button",
                                onClick = { onSaveNewPassword(password, confirmPassword) }
                            )
                            BackToLoginLink { onSwitchMode(AuthScreenMode.LOGIN) }
                        }

                        AuthScreenMode.ADMIN_LOGIN -> {
                            AuthCardHeader(Icons.Default.AdminPanelSettings, "Admin Login (Email + Password)")
                            EmailInputBox(
                                value = email,
                                onValueChange = { email = it },
                                label = "Admin Email",
                                testTag = "admin_email_input"
                            )
                            PasswordInputBox(
                                value = password,
                                onValueChange = { password = it },
                                label = "Admin Password",
                                visible = showPassword,
                                onToggleVisible = { showPassword = !showPassword },
                                testTag = "admin_password_input"
                            )
                            PrimaryGreenAuthButton(
                                text = "LOGIN ADMIN PANEL",
                                isLoading = authUi.isLoading,
                                enabled = email.isNotBlank() && password.isNotBlank(),
                                testTag = "admin_login_button",
                                onClick = { onAdminLogin(email, password) }
                            )
                            BackToLoginLink { onSwitchMode(AuthScreenMode.LOGIN) }
                        }
                    }

                    if (!authUi.infoMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldGreen.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = authUi.infoMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldGreen,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (!authUi.errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CoralAlert.copy(alpha = 0.15f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = authUi.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CoralAlert,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Device ID: $deviceId",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (authUi.mode != AuthScreenMode.ADMIN_LOGIN) {
                OutlinedButton(
                    onClick = { onSwitchMode(AuthScreenMode.ADMIN_LOGIN) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("toggle_admin_login_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = EmeraldGreen
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = "Admin Panel Login",
                        color = EmeraldGreen
                    )
                }
            }

            WhatsAppSupportButton(testTag = "login_whatsapp_btn")
        }
    }
}

@Composable
private fun AuthCardHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = EmeraldGreen)
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EmailInputBox(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun PasswordInputBox(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(
                onClick = onToggleVisible,
                modifier = Modifier.testTag("${testTag}_eye")
            ) {
                Icon(
                    imageVector = if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (visible) "Hide Password" else "Show Password",
                    tint = EmeraldGreen
                )
            }
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun OtpInputBox(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun PrimaryGreenAuthButton(
    text: String,
    isLoading: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = !isLoading && enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = EmeraldGreen,
            contentColor = Color(0xFF031A0E)
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag(testTag)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = Color(0xFF031A0E),
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp
            )
        } else {
            Text(text = text, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BackToLoginLink(onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = "Wapas LOGIN par jayein",
            color = Color.White.copy(alpha = 0.85f)
        )
    }
}

@Composable
fun DeviceBlockedScreen(
    email: String,
    deviceId: String,
    blockMessage: String,
    isLoading: Boolean,
    onRetryCheck: () -> Unit,
    onSwitchAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PitchBlackBg)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "AF Mir Typerboard",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, CoralAlert, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = "Blocked",
                        tint = CoralAlert,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "DEVICE / ACCOUNT BLOCKED",
                        style = MaterialTheme.typography.titleLarge,
                        color = CoralAlert,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = blockMessage,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Email: $email\nDevice ID: $deviceId",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Button(
                        onClick = onRetryCheck,
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGreen,
                            contentColor = Color(0xFF031A0E)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("blocked_retry_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Check Again After Logout", fontWeight = FontWeight.Bold)
                    }

                    TextButton(onClick = onSwitchAccount) {
                        Text("Logout / Switch Email Account", color = Color.White.copy(alpha = 0.78f))
                    }
                }
            }

            WhatsAppSupportButton(testTag = "blocked_whatsapp_btn")
        }
    }
}
