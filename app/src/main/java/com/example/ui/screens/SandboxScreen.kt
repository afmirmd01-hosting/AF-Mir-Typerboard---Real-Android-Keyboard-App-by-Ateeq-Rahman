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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ShortcutEntity
import com.example.data.prefs.TyperboardSettings
import com.example.ime.KeyboardActionCallbacks
import com.example.ime.TyperboardKeyboardLayout
import com.example.ui.SandboxMessage
import com.example.ui.components.WhatsAppSupportButton
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PitchBlackBg

@Composable
fun SandboxScreen(
    settings: TyperboardSettings,
    shortcuts: List<ShortcutEntity>,
    sandboxInput: String,
    messages: List<SandboxMessage>,
    keyboardBanner: String?,
    isAutoTypingDemo: Boolean,
    callbacks: KeyboardActionCallbacks,
    onInputChanged: (String) -> Unit,
    onSendClicked: () -> Unit,
    onRunSmartBurstDemo: () -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PitchBlackBg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Header: AF Mir Typerboard + Demo + Clear
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AF Mir Typerboard",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (settings.simpleTypeEnabled) {
                            "SIMPLE TYPE ON — normal typing mode"
                        } else {
                            "Auto Drop Live Sandbox • Gap ${settings.dropGapMs / 1000.0}s"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldGreen
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onRunSmartBurstDemo,
                        enabled = !isAutoTypingDemo,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGreen,
                            contentColor = Color(0xFF031A0E)
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("smart_auto_type_demo_btn")
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = if (isAutoTypingDemo) "Typing..." else "Auto Test",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(
                        onClick = onClearMessages,
                        modifier = Modifier.testTag("clear_sandbox_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear messages",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Compact Green WhatsApp Bar
            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)) {
                WhatsAppSupportButton(
                    label = "WhatsApp 03701849710",
                    modifier = Modifier.height(40.dp),
                    testTag = "sandbox_whatsapp_btn"
                )
            }

            // Live Dropped & Sent Messages Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp),
                            color = CarbonSurface,
                            modifier = Modifier
                                .widthIn(max = 310.dp)
                                .border(
                                    1.dp,
                                    EmeraldGreen.copy(alpha = 0.55f),
                                    RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)
                                )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RocketLaunch,
                                        contentDescription = null,
                                        tint = EmeraldGreen,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = msg.tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldGreen
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Active Input Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = sandboxInput,
                    onValueChange = onInputChanged,
                    placeholder = { Text("Tap keys below to test Auto Drop...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sandbox_input_field")
                )

                FilledTonalIconButton(
                    onClick = onSendClicked,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EmeraldGreen)
                        .testTag("sandbox_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = Color(0xFF031A0E)
                    )
                }
            }

            // Full Interactive AF Mir Typerboard Keyboard
            TyperboardKeyboardLayout(
                settings = settings,
                shortcuts = shortcuts,
                currentWordToken = sandboxInput.takeLastWhile { !it.isWhitespace() },
                statusBanner = keyboardBanner,
                callbacks = callbacks,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
