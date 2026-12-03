package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.remote.AdminPaymentRequest
import com.example.data.remote.AdminUserRecord
import com.example.ui.AdminUiState
import com.example.ui.components.WhatsAppSupportButton
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PitchBlackBg

@Composable
fun AdminDashboardScreen(
    adminEmail: String,
    adminUi: AdminUiState,
    onRefresh: () -> Unit,
    onApprovePayment: (AdminPaymentRequest) -> Unit,
    onRejectPayment: (String) -> Unit,
    onTogglePro: (AdminUserRecord) -> Unit,
    onTogglePlan: (AdminUserRecord) -> Unit,
    onToggleBlocked: (AdminUserRecord) -> Unit,
    onDeleteDevice: (email: String, deviceId: String) -> Unit,
    onResetUserPassword: (email: String, newPassword: String, onDone: (Boolean, String) -> Unit) -> Unit,
    onSendResetOtpEmail: (email: String, onDone: (Boolean, String) -> Unit) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchEmail by remember { mutableStateOf("") }
    var resetTargetEmail by remember { mutableStateOf<String?>(null) }
    val dashboard = adminUi.dashboard

    val filteredUsers = remember(dashboard, searchEmail) {
        val list = dashboard?.users.orEmpty()
        if (searchEmail.isBlank()) list
        else list.filter { it.email.contains(searchEmail, ignoreCase = true) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PitchBlackBg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Admin Top Bar
            item {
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
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Admin",
                            tint = EmeraldGreen,
                            modifier = Modifier.size(30.dp)
                        )
                        Column {
                            Text(
                                text = "AF Mir Typerboard",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Admin Panel • $adminEmail",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldGreen
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("admin_refresh_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = EmeraldGreen)
                        }
                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier.testTag("admin_logout_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout", tint = CoralAlert)
                        }
                    }
                }
            }

            if (adminUi.isLoading) {
                item {
                    LinearProgressIndicator(
                        color = EmeraldGreen,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (!adminUi.errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CoralAlert.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = adminUi.errorMessage,
                            color = CoralAlert,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (!adminUi.statusMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldGreen.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = adminUi.statusMessage,
                            color = EmeraldGreen,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Stats Row: Total Users, Pending Payments, PRO Users
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminStatCard(
                        value = "${dashboard?.totalUsers ?: 0}",
                        label = "Total Users",
                        color = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    AdminStatCard(
                        value = "${dashboard?.pendingPaymentsCount ?: 0}",
                        label = "Pending Pay",
                        color = AmberGold,
                        modifier = Modifier.weight(1f)
                    )
                    AdminStatCard(
                        value = "${dashboard?.proUsersCount ?: 0}",
                        label = "PRO Users",
                        color = EmeraldGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Pending Payments Section
            item {
                Text(
                    text = "Pending Payments (${dashboard?.pendingPayments?.size ?: 0})",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }

            val pending = dashboard?.pendingPayments.orEmpty()
            if (pending.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CarbonSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CarbonBorder, RoundedCornerShape(14.dp))
                    ) {
                        Text(
                            text = "No pending payment requests right now.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(pending, key = { it.id }) { payment ->
                    PendingPaymentAdminCard(
                        payment = payment,
                        onApprove = { onApprovePayment(payment) },
                        onReject = { onRejectPayment(payment.id) }
                    )
                }
            }

            // Users & Devices Management Section
            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Users & Device Lock Control",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchEmail,
                    onValueChange = { searchEmail = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Search user email...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(filteredUsers, key = { it.email }) { user ->
                AdminUserCard(
                    user = user,
                    onTogglePro = { onTogglePro(user) },
                    onTogglePlan = { onTogglePlan(user) },
                    onToggleBlocked = { onToggleBlocked(user) },
                    onResetPassword = { resetTargetEmail = user.email },
                    onDeleteDevice = { devId -> onDeleteDevice(user.email, devId) }
                )
            }

            item {
                WhatsAppSupportButton(testTag = "admin_whatsapp_btn")
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    resetTargetEmail?.let { targetEmail ->
        AdminResetPasswordDialog(
            targetEmail = targetEmail,
            onDismiss = { resetTargetEmail = null },
            onSetDirectPassword = { newPass, onResult ->
                onResetUserPassword(targetEmail, newPass) { ok, msg ->
                    onResult(ok, msg)
                    if (ok) resetTargetEmail = null
                }
            },
            onSendOtpEmail = { onResult ->
                onSendResetOtpEmail(targetEmail) { ok, msg ->
                    onResult(ok, msg)
                    if (ok) resetTargetEmail = null
                }
            }
        )
    }
}

@Composable
private fun AdminStatCard(
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        modifier = modifier.border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = color,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PendingPaymentAdminCard(
    payment: AdminPaymentRequest,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AmberGold.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = payment.email,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Plan: ${payment.plan.replace('_', ' ')} (Rs.${payment.amountPkr}) • Method: ${payment.paymentMethod}",
                style = MaterialTheme.typography.bodyMedium,
                color = EmeraldGreen
            )
            Text(
                text = "Sender: ${payment.senderNumber} • Trx ID: ${payment.trxId}",
                style = MaterialTheme.typography.bodyMedium,
                color = AmberGold
            )
            Text(
                text = "Date: ${payment.createdAt.take(19).replace('T', ' ')}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onApprove,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldGreen,
                        contentColor = Color(0xFF031A0E)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(46.dp)
                        .testTag("approve_payment_${payment.id}")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("APPROVE - PRO ON", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onReject,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(46.dp)
                        .testTag("reject_payment_${payment.id}")
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("REJECT", color = CoralAlert, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun AdminUserCard(
    user: AdminUserRecord,
    onTogglePro: () -> Unit,
    onTogglePlan: () -> Unit,
    onToggleBlocked: () -> Unit,
    onResetPassword: () -> Unit,
    onDeleteDevice: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (user.isBlocked) CoralAlert.copy(alpha = 0.6f) else CarbonBorder,
                RoundedCornerShape(16.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Plan: ${user.plan.replace('_', ' ')} • Devices: ${user.devices.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (user.isPro) EmeraldGreen.copy(alpha = 0.18f) else Color(0xFF202629)
                    ) {
                        Text(
                            text = if (user.isPro) "PRO ON" else "PRO OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (user.isPro) EmeraldGreen else Color.White.copy(alpha = 0.65f),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (user.isBlocked) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CoralAlert.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "BLOCKED",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoralAlert,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Active Devices List with Delete Device button
            user.devices.forEach { dev ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF101618), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = EmeraldGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = dev.deviceId,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                    IconButton(
                        onClick = { onDeleteDevice(dev.deviceId) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Delete Device",
                            tint = CoralAlert,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Admin Controls: PRO ON/OFF, Plan Change, BLOCK/UNBLOCK
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onTogglePro,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (user.isPro) Color(0xFF1B2B23) else EmeraldGreen,
                        contentColor = if (user.isPro) EmeraldGreen else Color(0xFF031A0E)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Text(
                        text = if (user.isPro) "PRO OFF" else "PRO ON",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onTogglePlan,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1.1f).height(40.dp)
                ) {
                    Text(
                        text = if (user.plan == "4_MOBILE") "Set 1M" else "Set 4M",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                }

                OutlinedButton(
                    onClick = onToggleBlocked,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Icon(
                        Icons.Default.Block,
                        contentDescription = null,
                        tint = if (user.isBlocked) EmeraldGreen else CoralAlert,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.size(3.dp))
                    Text(
                        text = if (user.isBlocked) "Unblock" else "Block",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (user.isBlocked) EmeraldGreen else CoralAlert
                    )
                }
            }

            OutlinedButton(
                onClick = onResetPassword,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .testTag("admin_reset_pass_${user.email}")
            ) {
                Icon(
                    Icons.Default.LockReset,
                    contentDescription = "Reset Password",
                    tint = AmberGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.size(6.dp))
                Text(
                    text = "Reset User Password",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberGold,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AdminResetPasswordDialog(
    targetEmail: String,
    onDismiss: () -> Unit,
    onSetDirectPassword: (String, (Boolean, String) -> Unit) -> Unit,
    onSendOtpEmail: ((Boolean, String) -> Unit) -> Unit
) {
    var newPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        title = {
            Text("Reset Password", color = Color.White, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "User: $targetEmail",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EmeraldGreen
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("New Password (Min 6 chars)") },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle password",
                                tint = EmeraldGreen
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!localError.isNullOrBlank()) {
                    Text(
                        text = localError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralAlert
                    )
                }
                Button(
                    onClick = {
                        onSetDirectPassword(newPassword) { ok, msg ->
                            if (!ok) localError = msg
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldGreen,
                        contentColor = Color(0xFF031A0E)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("SAVE NEW PASSWORD", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        onSendOtpEmail { ok, msg ->
                            if (!ok) localError = msg
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Send Reset OTP Email to User", color = AmberGold)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White)
            }
        }
    )
}
