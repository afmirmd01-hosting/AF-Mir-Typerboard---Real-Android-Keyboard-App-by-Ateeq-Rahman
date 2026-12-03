package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.PaymentReceiptEntity
import com.example.data.remote.PaymentMethodOption
import com.example.data.remote.SubscriptionPlan
import com.example.ui.components.WhatsAppSupportButton
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PitchBlackBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PaymentScreen(
    isLockedGate: Boolean,
    userEmail: String,
    hasPendingPayment: Boolean,
    isCheckingApproval: Boolean,
    receipts: List<PaymentReceiptEntity>,
    onSubmitSupabasePayment: (
        plan: SubscriptionPlan,
        method: PaymentMethodOption,
        senderNumber: String,
        trxId: String,
        screenshotUri: String?,
        onResult: (Boolean, String) -> Unit
    ) -> Unit,
    onCheckApprovalStatus: () -> Unit,
    onLogout: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current

    var selectedPlan by remember { mutableStateOf(SubscriptionPlan.ONE_MOBILE) }
    var selectedMethod by remember { mutableStateOf(PaymentMethodOption.JAZZCASH) }
    var senderNumber by remember { mutableStateOf("") }
    var trxId by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var submittedNow by remember { mutableStateOf(false) }

    val showWaitBanner = hasPendingPayment || submittedNow
    val accountNumber = stringResource(R.string.payment_account_number)
    val accountTitle = stringResource(R.string.payment_account_title)

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) selectedImageUri = uri }
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PitchBlackBg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AF Mir Typerboard",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Owner: Ateeq Rahman • $userEmail",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldGreen
                        )
                    }
                    if (isLockedGate) {
                        TextButton(onClick = onLogout) {
                            Icon(
                                Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Logout",
                                tint = CoralAlert,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.size(4.dp))
                            Text("Logout", color = CoralAlert)
                        }
                    }
                }
            }

            // Mandatory Lock Headline when unpaid
            if (isLockedGate) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1014)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, CoralAlert, RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "App Locked",
                                tint = CoralAlert,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = stringResource(R.string.payment_lock_headline),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Admin approve karne ke baad Keyboard aur sab tools khud khul jayenge.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.78f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // WAIT KARO Banner after Payment Submitted
            if (showWaitBanner) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF102018)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, EmeraldGreen, RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.HourglassTop,
                                contentDescription = "Waiting",
                                tint = AmberGold,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = stringResource(R.string.payment_wait_message),
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldGreen,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onCheckApprovalStatus,
                                enabled = !isCheckingApproval,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldGreen,
                                    contentColor = Color(0xFF031A0E)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("check_approval_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    text = if (isCheckingApproval) "Checking..." else "Check Admin Approval",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Plan Selection Cards (1 MOBILE & 4 MOBILE)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SubscriptionPlan.entries.forEach { plan ->
                        val active = plan == selectedPlan
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) EmeraldGreen.copy(alpha = 0.14f) else CarbonSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.5.dp,
                                    if (active) EmeraldGreen else CarbonBorder,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable { selectedPlan = plan }
                                .testTag("plan_${plan.code}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${plan.title} = ${plan.validityLabel}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (active) EmeraldGreen else Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Max ${plan.maxDevices} Device(s) • Real Email OTP Lock",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Selected Plan",
                                        tint = EmeraldGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Payment Method Selector & JazzCash Account Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, EmeraldGreen.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = EmeraldGreen
                            )
                            Text(
                                text = "Payment Method (JazzCash / Easypaisa / Bank)",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PaymentMethodOption.entries.forEach { method ->
                                val active = method == selectedMethod
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) EmeraldGreen else Color(0xFF151D20),
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(
                                            1.dp,
                                            if (active) EmeraldGreen else CarbonBorder,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedMethod = method }
                                        .testTag("method_${method.name}")
                                ) {
                                    Text(
                                        text = method.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color(0xFF031A0E) else Color.White,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF10181B),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, CarbonBorder, RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "JazzCash: $accountNumber - $accountTitle",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EmeraldGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Method: ${selectedMethod.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AmberGold
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(accountNumber))
                                        onShowMessage("Number copied: $accountNumber")
                                    },
                                    modifier = Modifier.testTag("copy_jazzcash_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy Account Number",
                                        tint = EmeraldGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // PAY & UNLOCK Form -> Saves to Supabase
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CarbonBorder, RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Apna Number aur Trx ID Likho",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )

                        OutlinedTextField(
                            value = senderNumber,
                            onValueChange = { senderNumber = it },
                            label = { Text("Apna Mobile Number (e.g. 03xxxxxxxxx)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("payment_sender_input")
                        )

                        OutlinedTextField(
                            value = trxId,
                            onValueChange = { trxId = it },
                            label = { Text("Transaction ID (Trx ID)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("payment_tid_input")
                        )

                        if (selectedImageUri != null) {
                            AsyncImage(
                                model = selectedImageUri,
                                contentDescription = "Payment screenshot",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pick_screenshot_btn")
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, tint = EmeraldGreen)
                                Spacer(Modifier.size(6.dp))
                                Text("Screenshot", color = EmeraldGreen)
                            }

                            Button(
                                onClick = {
                                    if (senderNumber.isBlank() || trxId.isBlank()) {
                                        onShowMessage("Please enter your Number and Trx ID")
                                        return@Button
                                    }
                                    onSubmitSupabasePayment(
                                        selectedPlan,
                                        selectedMethod,
                                        senderNumber,
                                        trxId,
                                        selectedImageUri?.toString()
                                    ) { ok, msg ->
                                        onShowMessage(msg)
                                        if (ok) {
                                            submittedNow = true
                                            senderNumber = ""
                                            trxId = ""
                                            selectedImageUri = null
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldGreen,
                                    contentColor = Color(0xFF031A0E)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                                    .testTag("submit_payment_btn")
                            ) {
                                Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("PAY & UNLOCK", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Required Green WhatsApp Button after Payment
            item {
                WhatsAppSupportButton(
                    label = stringResource(R.string.payment_after_cta),
                    testTag = "payment_whatsapp_btn"
                )
            }

            if (receipts.isNotEmpty()) {
                item {
                    Text(
                        text = "Submitted Payment Requests",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
                items(receipts, key = { it.id }) { receipt ->
                    ReceiptCard(receipt)
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun ReceiptCard(receipt: PaymentReceiptEntity) {
    val formatter = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CarbonSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CarbonBorder, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = EmeraldGreen)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Trx ID: ${receipt.transactionId}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                if (receipt.amountNote.isNotBlank()) {
                    Text(
                        text = receipt.amountNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = formatter.format(Date(receipt.submittedAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(Icons.Default.CheckCircle, contentDescription = "Submitted", tint = EmeraldGreen)
        }
    }
}
