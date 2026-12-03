package com.example.ime

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ShortcutEntity
import com.example.data.prefs.TyperboardSettings
import com.example.domain.AutoWordsEngine
import com.example.domain.EmojiCatalog
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldGreenDeep
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PitchBlackBg
import kotlinx.coroutines.delay

enum class KeyboardPanelMode {
    ALPHA,
    NUMBERS,
    EMOJI,
    AUTO_DROP_PAD
}

val GAP_OPTIONS_MS = listOf(100L, 200L, 300L, 500L, 900L, 1000L)

fun formatGapLabel(gapMs: Long): String = when (gapMs) {
    100L -> "0.1s"
    200L -> "0.2s"
    300L -> "0.3s"
    500L -> "0.5s"
    900L -> "0.9s"
    1000L -> "1.0s"
    else -> "${gapMs / 1000.0}s"
}

interface KeyboardActionCallbacks {
    fun onAlphaKey(ch: String)
    fun onNumKey(digit: String)
    fun onSpaceKey()
    fun onSymbolKey(symbol: String)
    fun onCommitAutoDrop(text: String, shortcutId: Int? = null)
    fun onReplaceCurrentWord(replacement: String, autoSendIfEnabled: Boolean)
    fun onBackspace()
    fun onSendOrEnter()
    fun onToggleAutoDrop(enabled: Boolean)
    fun onToggleSimpleType(enabled: Boolean)
    fun onToggleAutoNums(enabled: Boolean)
    fun onToggleAutoAlpha(enabled: Boolean)
    fun onToggleAutoWords(enabled: Boolean)
    fun onToggleIphoneDrop(enabled: Boolean)
    fun onSelectGapMs(gapMs: Long)
    fun onRestartKeyboard()
    fun onLogoutFromKeyboard()
}

@Composable
fun LockedImeKeyboardView(
    blockedMessage: String?,
    onOpenAppToVerify: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(PitchBlackBg)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = "Keyboard Locked",
            tint = EmeraldGreen,
            modifier = Modifier.size(32.dp)
        )
        Text(
            text = "AF Mir Typerboard Locked",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = blockedMessage ?: "Please Login with Email OTP in AF Mir Typerboard App to unlock this keyboard.",
            style = MaterialTheme.typography.bodyMedium,
            color = if (blockedMessage != null) CoralAlert else Color.White.copy(alpha = 0.78f),
            textAlign = TextAlign.Center
        )
        Button(
            onClick = onOpenAppToVerify,
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldGreen,
                contentColor = Color(0xFF031A0E)
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(46.dp)
        ) {
            Text("Open AF Mir Typerboard", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TyperboardKeyboardLayout(
    settings: TyperboardSettings,
    shortcuts: List<ShortcutEntity>,
    currentWordToken: String,
    statusBanner: String? = null,
    callbacks: KeyboardActionCallbacks,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var isShifted by remember { mutableStateOf(false) }
    var panelMode by remember { mutableStateOf(KeyboardPanelMode.ALPHA) }
    var selectedEmojiCategory by remember { mutableStateOf(EmojiCatalog.categories.first().id) }

    val suggestions = remember(
        currentWordToken,
        shortcuts,
        settings.autoWordsEnabled,
        settings.smartAutoTyping
    ) {
        AutoWordsEngine.suggestWords(
            currentWord = currentWordToken,
            shortcuts = shortcuts,
            autoWordsEnabled = settings.autoWordsEnabled,
            smartAutoTyping = settings.smartAutoTyping
        )
    }

    fun performHaptic() {
        if (settings.hapticFeedback) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val effectiveAutoDrop = settings.autoDropEnabled && !settings.simpleTypeEnabled

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0F10), PitchBlackBg)
                )
            )
            .padding(horizontal = 5.dp, vertical = 5.dp)
    ) {
        // Optional transient banner (e.g. Keyboard Restarted ✓)
        AnimatedVisibility(visible = !statusBanner.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = EmeraldGreen.copy(alpha = 0.18f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            ) {
                Text(
                    text = statusBanner.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldGreen,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }

        // 1. Primary Feature Switches Bar (Auto Drop, SIMPLE TYPE, Auto Nums, Auto Alpha, Auto Words, iPhone Drop, Restart, Logout)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KeyboardToolbarPill(
                label = if (settings.autoDropEnabled) "AUTO DROP ON" else "AUTO DROP OFF",
                active = settings.autoDropEnabled && !settings.simpleTypeEnabled,
                activeColor = EmeraldGreen,
                testTag = "kb_autodrop_toggle",
                onClick = {
                    performHaptic()
                    callbacks.onToggleAutoDrop(!settings.autoDropEnabled)
                }
            )
            KeyboardToolbarPill(
                label = if (settings.autoNumsEnabled) "Auto Nums ON" else "Auto Nums",
                active = settings.autoNumsEnabled && settings.autoDropEnabled && !settings.simpleTypeEnabled,
                activeColor = AmberGold,
                testTag = "kb_autonums_toggle",
                onClick = {
                    performHaptic()
                    callbacks.onToggleAutoNums(!settings.autoNumsEnabled)
                }
            )
            KeyboardToolbarPill(
                label = if (settings.autoAlphaEnabled) "Auto Alpha ON" else "Auto Alpha",
                active = settings.autoAlphaEnabled && settings.autoDropEnabled && !settings.simpleTypeEnabled,
                activeColor = EmeraldGreen,
                testTag = "kb_autoalpha_toggle",
                onClick = {
                    performHaptic()
                    callbacks.onToggleAutoAlpha(!settings.autoAlphaEnabled)
                }
            )
            KeyboardToolbarPill(
                label = if (settings.autoWordsEnabled) "Auto Words ON" else "Auto Words",
                active = settings.autoWordsEnabled && settings.autoDropEnabled && !settings.simpleTypeEnabled,
                activeColor = EmeraldGreen,
                testTag = "kb_autowords_toggle",
                onClick = {
                    performHaptic()
                    callbacks.onToggleAutoWords(!settings.autoWordsEnabled)
                }
            )
            KeyboardToolbarPill(
                label = "✦ iPhone Drop",
                active = settings.iphoneDropEnabled && !settings.simpleTypeEnabled,
                activeColor = NeonCyan,
                testTag = "kb_iphonedrop_toggle",
                onClick = {
                    performHaptic()
                    callbacks.onToggleIphoneDrop(!settings.iphoneDropEnabled)
                }
            )
            KeyboardToolbarPill(
                label = if (settings.simpleTypeEnabled) "SIMPLE TYPE ON" else "SIMPLE TYPE",
                active = settings.simpleTypeEnabled,
                activeColor = NeonCyan,
                testTag = "kb_simpletype_toggle",
                onClick = {
                    performHaptic()
                    callbacks.onToggleSimpleType(!settings.simpleTypeEnabled)
                }
            )
            KeyboardToolbarPill(
                label = "Shortcuts",
                active = panelMode == KeyboardPanelMode.AUTO_DROP_PAD,
                activeColor = EmeraldGreen,
                testTag = "kb_droppad_tab",
                onClick = {
                    performHaptic()
                    panelMode = if (panelMode == KeyboardPanelMode.AUTO_DROP_PAD) {
                        KeyboardPanelMode.ALPHA
                    } else {
                        KeyboardPanelMode.AUTO_DROP_PAD
                    }
                }
            )
            if (settings.emojiPanelEnabled) {
                KeyboardToolbarPill(
                    label = "😀 Emoji",
                    active = panelMode == KeyboardPanelMode.EMOJI,
                    activeColor = AmberGold,
                    testTag = "kb_emoji_tab",
                    onClick = {
                        performHaptic()
                        panelMode = if (panelMode == KeyboardPanelMode.EMOJI) {
                            KeyboardPanelMode.ALPHA
                        } else {
                            KeyboardPanelMode.EMOJI
                        }
                    }
                )
            }
            // Restart Button
            KeyboardActionChip(
                label = "Restart",
                icon = Icons.Default.Refresh,
                tint = NeonCyan,
                testTag = "kb_restart_btn",
                onClick = {
                    performHaptic()
                    isShifted = false
                    panelMode = KeyboardPanelMode.ALPHA
                    callbacks.onRestartKeyboard()
                }
            )
            // Logout Button
            KeyboardActionChip(
                label = "Logout",
                icon = Icons.AutoMirrored.Filled.Logout,
                tint = CoralAlert,
                testTag = "kb_logout_btn",
                onClick = {
                    performHaptic()
                    callbacks.onLogoutFromKeyboard()
                }
            )
        }

        // 2. Gap Buttons Row (0.1s Ultra Fast default, 0.2s, 0.3s, 0.5s, 0.9s, 1.0s)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "GAP:",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldGreen,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            GAP_OPTIONS_MS.forEach { gapMs ->
                val active = settings.dropGapMs == gapMs
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (active) EmeraldGreen else Color(0xFF151D20)
                        )
                        .border(
                            1.dp,
                            if (active) EmeraldGreen else Color(0xFF25352E),
                            RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            performHaptic()
                            callbacks.onSelectGapMs(gapMs)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("kb_gap_$gapMs")
                ) {
                    Text(
                        text = if (gapMs == 100L && active) "0.1s ⚡" else formatGapLabel(gapMs),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color(0xFF031A0E) else Color(0xFFA7BDB2)
                    )
                }
            }
        }

        // 3. Shortcut & Word Suggestions Strip
        AnimatedVisibility(visible = shortcuts.isNotEmpty() || suggestions.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                if (currentWordToken.isNotEmpty() && suggestions.isNotEmpty()) {
                    items(suggestions) { word ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldGreen.copy(alpha = 0.16f),
                            modifier = Modifier
                                .border(1.dp, EmeraldGreen.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .clickable {
                                    performHaptic()
                                    callbacks.onReplaceCurrentWord(word, effectiveAutoDrop)
                                }
                                .testTag("suggestion_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (effectiveAutoDrop) {
                                    Icon(
                                        imageVector = Icons.Default.RocketLaunch,
                                        contentDescription = null,
                                        tint = EmeraldGreen,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = word,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    items(shortcuts.take(8), key = { it.id }) { shortcut ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF141D20),
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (effectiveAutoDrop) EmeraldGreen.copy(alpha = 0.45f) else Color(0xFF263830),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    performHaptic()
                                    callbacks.onCommitAutoDrop(shortcut.expansion, shortcut.id)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = shortcut.trigger,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldGreen,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = shortcut.expansion,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(end = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Active Panel Body
        when (panelMode) {
            KeyboardPanelMode.EMOJI -> {
                EmojiKeyboardPanel(
                    selectedCategoryId = selectedEmojiCategory,
                    autoDropEnabled = effectiveAutoDrop,
                    onSelectCategory = { selectedEmojiCategory = it },
                    onEmojiTap = { emoji ->
                        performHaptic()
                        callbacks.onCommitAutoDrop(emoji, null)
                    },
                    onBackToKeyboard = { panelMode = KeyboardPanelMode.ALPHA }
                )
            }

            KeyboardPanelMode.AUTO_DROP_PAD -> {
                AutoDropQuickPadPanel(
                    shortcuts = shortcuts,
                    autoDropEnabled = effectiveAutoDrop,
                    iphoneDropEnabled = settings.iphoneDropEnabled,
                    onShortcutTap = { shortcut ->
                        performHaptic()
                        callbacks.onCommitAutoDrop(shortcut.expansion, shortcut.id)
                    },
                    onBackToKeyboard = { panelMode = KeyboardPanelMode.ALPHA }
                )
            }

            KeyboardPanelMode.NUMBERS -> {
                NumbersSymbolsKeyboard(
                    autoDropEnabled = effectiveAutoDrop,
                    onDigitTap = { digit ->
                        performHaptic()
                        callbacks.onNumKey(digit)
                    },
                    onSymbolTap = { sym ->
                        performHaptic()
                        callbacks.onSymbolKey(sym)
                    },
                    onSpace = {
                        performHaptic()
                        callbacks.onSpaceKey()
                    },
                    onBackspace = {
                        performHaptic()
                        callbacks.onBackspace()
                    },
                    onSwitchAlpha = {
                        performHaptic()
                        panelMode = KeyboardPanelMode.ALPHA
                    },
                    onSendOrEnter = {
                        performHaptic()
                        callbacks.onSendOrEnter()
                    }
                )
            }

            KeyboardPanelMode.ALPHA -> {
                AlphaQwertyKeyboard(
                    isShifted = isShifted,
                    autoDropEnabled = effectiveAutoDrop,
                    autoNumsActive = settings.autoNumsEnabled && !settings.simpleTypeEnabled,
                    autoAlphaActive = settings.autoAlphaEnabled && !settings.simpleTypeEnabled,
                    emojiEnabled = settings.emojiPanelEnabled,
                    onDigitTap = { digit ->
                        performHaptic()
                        callbacks.onNumKey(digit)
                    },
                    onLetterTap = { ch ->
                        performHaptic()
                        val out = if (isShifted) ch.uppercase() else ch
                        callbacks.onAlphaKey(out)
                        if (isShifted) isShifted = false
                    },
                    onSymbolTap = { sym ->
                        performHaptic()
                        callbacks.onSymbolKey(sym)
                    },
                    onShiftTap = {
                        performHaptic()
                        isShifted = !isShifted
                    },
                    onBackspace = {
                        performHaptic()
                        callbacks.onBackspace()
                    },
                    onSwitchNumbers = {
                        performHaptic()
                        panelMode = KeyboardPanelMode.NUMBERS
                    },
                    onOpenEmoji = {
                        performHaptic()
                        panelMode = KeyboardPanelMode.EMOJI
                    },
                    onSpace = {
                        performHaptic()
                        callbacks.onSpaceKey()
                    },
                    onSendOrEnter = {
                        performHaptic()
                        callbacks.onSendOrEnter()
                    }
                )
            }
        }
    }
}

@Composable
private fun KeyboardToolbarPill(
    label: String,
    active: Boolean,
    activeColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (active) activeColor.copy(alpha = 0.22f) else Color(0xFF141B1E),
        label = "pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (active) activeColor else Color(0xFF26332D),
        label = "pill_border"
    )

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (active) activeColor else Color(0xFF6B8075))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) activeColor else Color(0xFFB5C9BF)
        )
    }
}

@Composable
private fun KeyboardActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.6f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

@Composable
private fun AlphaQwertyKeyboard(
    isShifted: Boolean,
    autoDropEnabled: Boolean,
    autoNumsActive: Boolean,
    autoAlphaActive: Boolean,
    emojiEnabled: Boolean,
    onDigitTap: (String) -> Unit,
    onLetterTap: (String) -> Unit,
    onSymbolTap: (String) -> Unit,
    onShiftTap: () -> Unit,
    onBackspace: () -> Unit,
    onSwitchNumbers: () -> Unit,
    onOpenEmoji: () -> Unit,
    onSpace: () -> Unit,
    onSendOrEnter: () -> Unit
) {
    val rowNums = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    val row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    val row3 = listOf("z", "x", "c", "v", "b", "n", "m")

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        // Always show fast Number Row 1..0
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            rowNums.forEach { digit ->
                KeyCap(
                    label = digit,
                    modifier = Modifier.weight(1f).height(35.dp),
                    isAccent = autoNumsActive,
                    accentColor = AmberGold,
                    onClick = { onDigitTap(digit) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row1.forEach { ch ->
                KeyCap(
                    label = if (isShifted) ch.uppercase() else ch,
                    modifier = Modifier.weight(1f).height(42.dp),
                    isAccent = autoAlphaActive,
                    accentColor = EmeraldGreen,
                    onClick = { onLetterTap(ch) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row2.forEach { ch ->
                KeyCap(
                    label = if (isShifted) ch.uppercase() else ch,
                    modifier = Modifier.weight(1f).height(42.dp),
                    isAccent = autoAlphaActive,
                    accentColor = EmeraldGreen,
                    onClick = { onLetterTap(ch) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpecialKeyCap(
                modifier = Modifier.weight(1.35f).height(42.dp),
                highlighted = isShifted,
                onClick = onShiftTap
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowUpward,
                    contentDescription = "Shift",
                    tint = if (isShifted) EmeraldGreen else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            row3.forEach { ch ->
                KeyCap(
                    label = if (isShifted) ch.uppercase() else ch,
                    modifier = Modifier.weight(1f).height(42.dp),
                    isAccent = autoAlphaActive,
                    accentColor = EmeraldGreen,
                    onClick = { onLetterTap(ch) }
                )
            }

            RepeatingBackspaceKey(
                modifier = Modifier.weight(1.35f).height(42.dp),
                onBackspace = onBackspace
            )
        }

        // Bottom control row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KeyCap(
                label = "?123",
                modifier = Modifier.weight(1.35f).height(42.dp),
                isSpecial = true,
                onClick = onSwitchNumbers
            )
            if (emojiEnabled) {
                SpecialKeyCap(
                    modifier = Modifier.weight(1.05f).height(42.dp),
                    onClick = onOpenEmoji
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEmotions,
                        contentDescription = "Emoji Panel",
                        tint = AmberGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                KeyCap(
                    label = ",",
                    modifier = Modifier.weight(1f).height(42.dp),
                    isSpecial = true,
                    onClick = { onSymbolTap(",") }
                )
            }

            SpecialKeyCap(
                modifier = Modifier.weight(3.8f).height(42.dp),
                onClick = onSpace
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SpaceBar,
                        contentDescription = "Space",
                        tint = Color(0xFF9CB3A8),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "AF MIR TYPERBOARD",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9CB3A8),
                        fontSize = 10.sp
                    )
                }
            }

            KeyCap(
                label = ".",
                modifier = Modifier.weight(0.95f).height(42.dp),
                isSpecial = true,
                onClick = { onSymbolTap(".") }
            )

            Box(
                modifier = Modifier
                    .weight(1.65f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.horizontalGradient(
                            if (autoDropEnabled) listOf(EmeraldGreen, EmeraldGreenDeep)
                            else listOf(Color(0xFF1F382C), Color(0xFF152920))
                        )
                    )
                    .clickable(onClick = onSendOrEnter)
                    .testTag("kb_send_key"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send or Drop",
                        tint = if (autoDropEnabled) Color(0xFF031A0E) else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (autoDropEnabled) "DROP" else "SEND",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (autoDropEnabled) Color(0xFF031A0E) else Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun NumbersSymbolsKeyboard(
    autoDropEnabled: Boolean,
    onDigitTap: (String) -> Unit,
    onSymbolTap: (String) -> Unit,
    onSpace: () -> Unit,
    onBackspace: () -> Unit,
    onSwitchAlpha: () -> Unit,
    onSendOrEnter: () -> Unit
) {
    val digits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val sym1 = listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/")
    val sym2 = listOf("*", "\"", "'", ":", ";", "!", "?", "_", "=")

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            digits.forEach { d ->
                KeyCap(
                    label = d,
                    modifier = Modifier.weight(1f).height(44.dp),
                    isAccent = true,
                    accentColor = AmberGold,
                    onClick = { onDigitTap(d) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            sym1.forEach { s ->
                KeyCap(
                    label = s,
                    modifier = Modifier.weight(1f).height(44.dp),
                    onClick = { onSymbolTap(s) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            sym2.forEach { s ->
                KeyCap(
                    label = s,
                    modifier = Modifier.weight(1f).height(44.dp),
                    onClick = { onSymbolTap(s) }
                )
            }
            RepeatingBackspaceKey(
                modifier = Modifier.weight(1.3f).height(44.dp),
                onBackspace = onBackspace
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KeyCap(
                label = "ABC",
                modifier = Modifier.weight(1.5f).height(44.dp),
                isSpecial = true,
                onClick = onSwitchAlpha
            )
            KeyCap(
                label = ",",
                modifier = Modifier.weight(1f).height(44.dp),
                isSpecial = true,
                onClick = { onSymbolTap(",") }
            )
            SpecialKeyCap(
                modifier = Modifier.weight(3.8f).height(44.dp),
                onClick = onSpace
            ) {
                Text(
                    text = "SPACE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9CB3A8)
                )
            }
            KeyCap(
                label = ".",
                modifier = Modifier.weight(1f).height(44.dp),
                isSpecial = true,
                onClick = { onSymbolTap(".") }
            )
            Box(
                modifier = Modifier
                    .weight(1.6f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (autoDropEnabled) EmeraldGreen else Color(0xFF1F382C))
                    .clickable(onClick = onSendOrEnter),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = if (autoDropEnabled) Color(0xFF031A0E) else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (autoDropEnabled) "DROP" else "SEND",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (autoDropEnabled) Color(0xFF031A0E) else Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun EmojiKeyboardPanel(
    selectedCategoryId: String,
    autoDropEnabled: Boolean,
    onSelectCategory: (String) -> Unit,
    onEmojiTap: (String) -> Unit,
    onBackToKeyboard: () -> Unit
) {
    val activeCategory = EmojiCatalog.categories.firstOrNull { it.id == selectedCategoryId }
        ?: EmojiCatalog.categories.first()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpecialKeyCap(
                modifier = Modifier.height(34.dp),
                onClick = onBackToKeyboard
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Keyboard,
                        contentDescription = "Back to Keyboard",
                        tint = EmeraldGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("ABC", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }

            EmojiCatalog.categories.forEach { cat ->
                val selected = cat.id == activeCategory.id
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) EmeraldGreen.copy(alpha = 0.22f) else Color(0xFF161E22),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .border(
                            1.dp,
                            if (selected) EmeraldGreen else Color.Transparent,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectCategory(cat.id) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${cat.icon} ${cat.title.substringBefore(" ")}",
                            fontSize = 11.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(8),
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(activeCategory.emojis) { emoji ->
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (autoDropEnabled) EmeraldGreen.copy(alpha = 0.14f)
                            else Color(0xFF161E22)
                        )
                        .clickable { onEmojiTap(emoji) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = emoji, fontSize = 20.sp)
                }
            }
        }
    }
}

@Composable
private fun AutoDropQuickPadPanel(
    shortcuts: List<ShortcutEntity>,
    autoDropEnabled: Boolean,
    iphoneDropEnabled: Boolean,
    onShortcutTap: (ShortcutEntity) -> Unit,
    onBackToKeyboard: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (iphoneDropEnabled) Icons.Default.AutoAwesome else Icons.Default.Bolt,
                    contentDescription = null,
                    tint = EmeraldGreen,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = when {
                        autoDropEnabled && iphoneDropEnabled -> "Tap to Drop ✦ iPhone Style ✦ & Send!"
                        autoDropEnabled -> "Tap any shortcut to Auto-Drop & Send!"
                        else -> "Tap any shortcut to insert"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF161E22),
                modifier = Modifier.clickable(onClick = onBackToKeyboard)
            ) {
                Text(
                    text = "ABC",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldGreen,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(shortcuts, key = { it.id }) { shortcut ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF141C1F),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (autoDropEnabled) EmeraldGreen.copy(alpha = 0.5f) else Color(0xFF24342D),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onShortcutTap(shortcut) }
                        .testTag("autodrop_pad_item_${shortcut.id}")
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = shortcut.trigger,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Default.RocketLaunch,
                                contentDescription = "Auto Drop",
                                tint = EmeraldGreen,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (iphoneDropEnabled) "✦ ${shortcut.expansion} ✦" else shortcut.expansion,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyCap(
    label: String,
    modifier: Modifier = Modifier,
    isSpecial: Boolean = false,
    isAccent: Boolean = false,
    accentColor: Color = EmeraldGreen,
    onClick: () -> Unit
) {
    val bgColor = when {
        isAccent -> accentColor.copy(alpha = 0.16f)
        isSpecial -> Color(0xFF12181B)
        else -> Color(0xFF1B2327)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(
                0.7.dp,
                if (isAccent) accentColor.copy(alpha = 0.55f) else Color(0xFF2A3832),
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = if (label.length > 1) 12.sp else 17.sp,
                fontWeight = if (isSpecial) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (isAccent) accentColor else Color.White
        )
    }
}

@Composable
private fun SpecialKeyCap(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (highlighted) EmeraldGreen.copy(alpha = 0.22f) else Color(0xFF12181B)
            )
            .border(
                0.7.dp,
                if (highlighted) EmeraldGreen else Color(0xFF2A3832),
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun RepeatingBackspaceKey(
    modifier: Modifier = Modifier,
    onBackspace: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    LaunchedEffect(pressed) {
        if (pressed) {
            delay(220L)
            while (pressed) {
                onBackspace()
                delay(45L)
            }
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF12181B))
            .border(0.7.dp, Color(0xFF2A3832), RoundedCornerShape(8.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onBackspace()
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Backspace,
            contentDescription = "Backspace",
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}
