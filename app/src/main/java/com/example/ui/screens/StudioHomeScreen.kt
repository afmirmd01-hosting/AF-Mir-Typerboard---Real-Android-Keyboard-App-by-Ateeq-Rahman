package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Abc
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.prefs.AuthSessionState
import com.example.data.prefs.TyperboardSettings
import com.example.ime.GAP_OPTIONS_MS
import com.example.ime.formatGapLabel
import com.example.ui.ImeStatus
import com.example.ui.components.WhatsAppSupportButton
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PitchBlackBg

@Composable
fun StudioHomeScreen(
    settings: TyperboardSettings,
    session: AuthSessionState,
    deviceId: String,
    imeStatus: ImeStatus,
    shortcutCount: Int,
    onOpenKeyboardSettings: () -> Unit,
    onShowInputMethodPicker: () -> Unit,
    onOpenSandbox: () -> Unit,
    onToggleAutoDrop: (Boolean) -> Unit,
    onToggleSimpleType: (Boolean) -> Unit,
    onToggleAutoNums: (Boolean) -> Unit,
    onToggleAutoAlpha: (Boolean) -> Unit,
    onToggleAutoWords: (Boolean) -> Unit,
    onToggleIphoneDrop: (Boolean) -> Unit,
    onSelectGapMs: (Long) -> Unit,
    onToggleEmojiPanel: (Boolean) -> Unit,
    onToggleFloatingPanel: (Boolean) -> Unit,
    onRestartKeyboard: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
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
            // Top Hero Banner: AF Mir Typerboard
            item {
                HeroStudioCard(
                    settings = settings,
                    session = session,
                    deviceId = deviceId,
                    shortcutCount = shortcutCount,
                    onOpenSandbox = onOpenSandbox
                )
            }

            // Real Android Keyboard (IME) Setup Card
            item {
                KeyboardActivationCard(
                    imeStatus = imeStatus,
                    onOpenKeyboardSettings = onOpenKeyboardSettings,
                    onShowInputMethodPicker = onShowInputMethodPicker
                )
            }

            // Ultra Fast Gap Selector Card
            item {
                GapSpeedSelectorCard(
                    selectedGapMs = settings.dropGapMs,
                    onSelectGapMs = onSelectGapMs
                )
            }

            // Auto Drop & Mode Switches
            item {
                Text(
                    text = "Keyboard Controls",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ControlToggleRow(
                        title = "Auto Drop",
                        subtitle = "Master Auto Drop ON/OFF across WhatsApp, TikTok, Facebook & Messenger",
                        icon = Icons.Default.RocketLaunch,
                        accentColor = EmeraldGreen,
                        checked = settings.autoDropEnabled,
                        testTag = "switch_auto_drop",
                        onCheckedChange = onToggleAutoDrop
                    )
                    ControlToggleRow(
                        title = "Auto Nums",
                        subtitle = "Number (0-9) dabate hi turant Auto Drop ho",
                        icon = Icons.Default.Dialpad,
                        accentColor = AmberGold,
                        checked = settings.autoNumsEnabled,
                        testTag = "switch_auto_nums",
                        onCheckedChange = onToggleAutoNums
                    )
                    ControlToggleRow(
                        title = "Auto Alpha",
                        subtitle = "Letter (A-Z) dabate hi turant Auto Drop ho",
                        icon = Icons.Default.Abc,
                        accentColor = EmeraldGreen,
                        checked = settings.autoAlphaEnabled,
                        testTag = "switch_auto_alpha",
                        onCheckedChange = onToggleAutoAlpha
                    )
                    ControlToggleRow(
                        title = "Auto Words",
                        subtitle = "Word likh kar SPACE dabate hi Auto Drop ho",
                        icon = Icons.Default.Spellcheck,
                        accentColor = EmeraldGreen,
                        checked = settings.autoWordsEnabled,
                        testTag = "switch_auto_words",
                        onCheckedChange = onToggleAutoWords
                    )
                    ControlToggleRow(
                        title = "iPhone Drop (✦ Text ✦)",
                        subtitle = "ON karne par text ✦ Text ✦ style me Drop ho",
                        icon = Icons.Default.AutoAwesome,
                        accentColor = NeonCyan,
                        checked = settings.iphoneDropEnabled,
                        testTag = "switch_iphone_drop",
                        onCheckedChange = onToggleIphoneDrop
                    )
                    ControlToggleRow(
                        title = "SIMPLE TYPE",
                        subtitle = "ON karne par normal simple typing ho (bina Auto Drop)",
                        icon = Icons.Default.Keyboard,
                        accentColor = NeonCyan,
                        checked = settings.simpleTypeEnabled,
                        testTag = "switch_simple_type",
                        onCheckedChange = onToggleSimpleType
                    )
                    ControlToggleRow(
                        title = "Emoji Keyboard Panel",
                        subtitle = "Categorized quick-tap Emoji panel",
                        icon = Icons.Default.EmojiEmotions,
                        accentColor = AmberGold,
                        checked = settings.emojiPanelEnabled,
                        testTag = "switch_emoji_panel",
                        onCheckedChange = onToggleEmojiPanel
                    )
                    ControlToggleRow(
                        title = "Floating Quick Panel",
                        subtitle = "Draggable in-app quick-drop overlay",
                        icon = Icons.Default.Layers,
                        accentColor = EmeraldGreen,
                        checked = settings.floatingPanelEnabled,
                        testTag = "switch_floating_panel",
                        onCheckedChange = onToggleFloatingPanel
                    )
                }
            }

            // Restart & Logout Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onRestartKeyboard,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("studio_restart_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Restart Keyboard")
                    }

                    OutlinedButton(
                        onClick = onLogout,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("studio_logout_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = CoralAlert,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text("Logout Device", color = CoralAlert)
                    }
                }
            }

            // Green WhatsApp Button on Screen
            item {
                WhatsAppSupportButton(testTag = "studio_whatsapp_btn")
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CarbonSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CarbonBorder, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = EmeraldGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.permission_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun HeroStudioCard(
    settings: TyperboardSettings,
    session: AuthSessionState,
    deviceId: String,
    shortcutCount: Int,
    onOpenSandbox: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, EmeraldGreen.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.typerboard_hero_art_1796307814735),
                contentDescription = "AF Mir Typerboard banner",
                contentScale = ContentScale.Crop,
                alpha = 0.25f,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xD0050708), Color(0xF00B1110))
                        )
                    )
            )

            Column(modifier = Modifier.padding(16.dp)) {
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
                            text = "Owner: Ateeq Rahman • ${session.email}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldGreen
                        )
                        Text(
                            text = "Plan: ${session.activePlan.replace('_', ' ')} • $deviceId",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EmeraldGreen.copy(alpha = 0.18f),
                        modifier = Modifier.border(1.dp, EmeraldGreen, RoundedCornerShape(50))
                    ) {
                        Text(
                            text = "UNLOCKED ✓",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldGreen,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatBadge(
                        value = "$shortcutCount",
                        label = "Shortcuts",
                        modifier = Modifier.weight(1f)
                    )
                    StatBadge(
                        value = formatGapLabel(settings.dropGapMs),
                        label = "Drop Gap",
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onOpenSandbox,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGreen,
                            contentColor = Color(0xFF031A0E)
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hero_test_keyboard_btn")
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Test IME", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadge(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF131B1A),
        modifier = modifier.border(1.dp, CarbonBorder, RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = EmeraldGreen,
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
private fun KeyboardActivationCard(
    imeStatus: ImeStatus,
    onOpenKeyboardSettings: () -> Unit,
    onShowInputMethodPicker: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CarbonBorder, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldGreen.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Keyboard,
                            contentDescription = null,
                            tint = EmeraldGreen
                        )
                    }
                    Column {
                        Text(
                            text = "Real System Keyboard (IME)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = when {
                                imeStatus.isSelected -> "Active across WhatsApp, TikTok, FB & Messenger"
                                imeStatus.isEnabled -> "Enabled — tap Select IME to activate"
                                else -> "Step 1: Enable in Settings • Step 2: Select IME"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (imeStatus.isSelected) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Active", tint = EmeraldGreen)
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenKeyboardSettings,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("enable_ime_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (imeStatus.isEnabled) "1. Enabled ✓" else "1. Enable IME",
                        color = EmeraldGreen
                    )
                }

                Button(
                    onClick = onShowInputMethodPicker,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldGreen,
                        contentColor = Color(0xFF031A0E)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("select_ime_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (imeStatus.isSelected) "2. Active ✓" else "2. Select IME",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun GapSpeedSelectorCard(
    selectedGapMs: Long,
    onSelectGapMs: (Long) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CarbonBorder, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Speed, contentDescription = null, tint = EmeraldGreen)
                Text(
                    text = "Drop Speed Gap (Default 0.1s Ultra Fast)",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GAP_OPTIONS_MS.forEach { gapMs ->
                    val active = selectedGapMs == gapMs
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) EmeraldGreen else Color(0xFF151D20),
                        modifier = Modifier
                            .border(
                                1.dp,
                                if (active) EmeraldGreen else CarbonBorder,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectGapMs(gapMs) }
                            .testTag("studio_gap_$gapMs")
                    ) {
                        Text(
                            text = if (gapMs == 100L) "0.1s ⚡" else formatGapLabel(gapMs),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color(0xFF031A0E) else Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (checked) accentColor.copy(alpha = 0.55f) else CarbonBorder,
                RoundedCornerShape(16.dp)
            )
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(21.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF031A0E),
                    checkedTrackColor = accentColor
                )
            )
        }
    }
}
