package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.KeyLayer
import com.example.data.model.ShiftState
import com.example.ui.theme.LocalLipiDeckColors
import com.example.ui.theme.NotoSansBengali
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val QWERTY_ROW_1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
private val QWERTY_ROW_2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
private val QWERTY_ROW_3 = listOf("z", "x", "c", "v", "b", "n", "m")

private val SYM1_ROW_1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val SYM1_ROW_2 = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")")
private val SYM1_ROW_3 = listOf("*", "\"", "'", ":", ";", "!", "?")

private val SYM2_ROW_1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "△")
private val SYM2_ROW_2 = listOf("£", "¢", "€", "৳", "^", "°", "=", "{", "}")
private val SYM2_ROW_3 = listOf("\\", "©", "®", "™", "%", "[", "]")

@Composable
fun KeyboardKeyGrid(
    shiftState: ShiftState,
    keyLayer: KeyLayer,
    isAvroBangla: Boolean,
    hapticsEnabled: Boolean,
    candidates: List<String>,
    phoneticBuffer: String,
    onCandidateSelected: (String) -> Unit,
    onKeyPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onShiftToggle: () -> Unit,
    onLayerChange: (KeyLayer) -> Unit,
    onSpace: () -> Unit,
    onEnter: () -> Unit,
    onSwitchLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deck = LocalLipiDeckColors.current
    val haptic = LocalHapticFeedback.current
    val performHaptic = {
        if (hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Surface(
        color = deck.deckBackground,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Candidate & Phonetic Helper Bar
            CandidateStrip(
                isAvroBangla = isAvroBangla,
                phoneticBuffer = phoneticBuffer,
                candidates = candidates,
                onCandidateClick = { word ->
                    performHaptic()
                    onCandidateSelected(word)
                }
            )

            val row1 = when (keyLayer) {
                KeyLayer.ALPHA -> QWERTY_ROW_1
                KeyLayer.SYMBOLS_1 -> SYM1_ROW_1
                KeyLayer.SYMBOLS_2 -> SYM2_ROW_1
            }
            val row2 = when (keyLayer) {
                KeyLayer.ALPHA -> QWERTY_ROW_2
                KeyLayer.SYMBOLS_1 -> SYM1_ROW_2
                KeyLayer.SYMBOLS_2 -> SYM2_ROW_2
            }
            val row3 = when (keyLayer) {
                KeyLayer.ALPHA -> QWERTY_ROW_3
                KeyLayer.SYMBOLS_1 -> SYM1_ROW_3
                KeyLayer.SYMBOLS_2 -> SYM2_ROW_3
            }

            // Row 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                row1.forEach { key ->
                    val display = if (keyLayer == KeyLayer.ALPHA && shiftState != ShiftState.OFF) key.uppercase() else key
                    TactileKeyButton(
                        label = display,
                        onClick = {
                            performHaptic()
                            onKeyPress(key)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("key_$key")
                    )
                }
            }

            // Row 2
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                row2.forEach { key ->
                    val display = if (keyLayer == KeyLayer.ALPHA && shiftState != ShiftState.OFF) key.uppercase() else key
                    TactileKeyButton(
                        label = display,
                        onClick = {
                            performHaptic()
                            onKeyPress(key)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("key_$key")
                    )
                }
            }

            // Row 3 with Shift / Layer Toggle + Backspace auto-repeat
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (keyLayer == KeyLayer.ALPHA) {
                    ActionKeyButton(
                        onClick = {
                            performHaptic()
                            onShiftToggle()
                        },
                        active = shiftState != ShiftState.OFF,
                        contentDescription = stringResource(R.string.cd_shift),
                        modifier = Modifier
                            .weight(1.45f)
                            .testTag("key_shift")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (shiftState == ShiftState.CAPS_LOCK) {
                                    Icons.Rounded.KeyboardCapslock
                                } else {
                                    Icons.Rounded.ArrowUpward
                                },
                                contentDescription = stringResource(R.string.cd_shift),
                                tint = if (shiftState != ShiftState.OFF) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    deck.keyText
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            if (shiftState == ShiftState.CAPS_LOCK) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onPrimary)
                                )
                            }
                        }
                    }
                } else {
                    ActionKeyButton(
                        onClick = {
                            performHaptic()
                            onLayerChange(
                                if (keyLayer == KeyLayer.SYMBOLS_1) KeyLayer.SYMBOLS_2 else KeyLayer.SYMBOLS_1
                            )
                        },
                        active = false,
                        contentDescription = "Toggle more symbols",
                        modifier = Modifier.weight(1.45f)
                    ) {
                        Text(
                            text = if (keyLayer == KeyLayer.SYMBOLS_1) "=\\<" else "?123",
                            style = MaterialTheme.typography.labelLarge,
                            color = deck.keyText
                        )
                    }
                }

                row3.forEach { key ->
                    val display = if (keyLayer == KeyLayer.ALPHA && shiftState != ShiftState.OFF) key.uppercase() else key
                    TactileKeyButton(
                        label = display,
                        onClick = {
                            performHaptic()
                            onKeyPress(key)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("key_$key")
                    )
                }

                RepeatingBackspaceKey(
                    onBackspace = {
                        performHaptic()
                        onBackspace()
                    },
                    modifier = Modifier
                        .weight(1.45f)
                        .testTag("key_backspace")
                )
            }

            // Row 4: ?123 / ABC | Globe | , | Spacebar (Language Indicator) | . / । | Enter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionKeyButton(
                    onClick = {
                        performHaptic()
                        onLayerChange(if (keyLayer == KeyLayer.ALPHA) KeyLayer.SYMBOLS_1 else KeyLayer.ALPHA)
                    },
                    active = false,
                    contentDescription = "Switch keyboard symbols",
                    modifier = Modifier
                        .weight(1.35f)
                        .testTag("key_symbols")
                ) {
                    Text(
                        text = if (keyLayer == KeyLayer.ALPHA) "?123" else "ABC",
                        style = MaterialTheme.typography.labelLarge,
                        color = deck.keyText
                    )
                }

                ActionKeyButton(
                    onClick = {
                        performHaptic()
                        onSwitchLanguage()
                    },
                    active = isAvroBangla,
                    contentDescription = stringResource(R.string.cd_toggle_avro),
                    modifier = Modifier
                        .weight(1.0f)
                        .testTag("key_globe")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = stringResource(R.string.cd_toggle_avro),
                        tint = if (isAvroBangla) MaterialTheme.colorScheme.onPrimary else deck.keyText,
                        modifier = Modifier.size(19.dp)
                    )
                }

                TactileKeyButton(
                    label = ",",
                    onClick = {
                        performHaptic()
                        onKeyPress(",")
                    },
                    modifier = Modifier.weight(0.85f)
                )

                // Spacebar with clear active language indicator
                SpacebarKey(
                    label = if (isAvroBangla) "বাংলা · Avro" else "English (US)",
                    isBangla = isAvroBangla,
                    onClick = {
                        performHaptic()
                        onSpace()
                    },
                    modifier = Modifier
                        .weight(3.8f)
                        .testTag("key_space")
                )

                val period = if (isAvroBangla) "।" else "."
                TactileKeyButton(
                    label = period,
                    onClick = {
                        performHaptic()
                        onKeyPress(period)
                    },
                    modifier = Modifier.weight(0.85f)
                )

                ActionKeyButton(
                    onClick = {
                        performHaptic()
                        onEnter()
                    },
                    active = true,
                    contentDescription = stringResource(R.string.cd_enter),
                    modifier = Modifier
                        .weight(1.35f)
                        .testTag("key_enter")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                        contentDescription = stringResource(R.string.cd_enter),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

@Composable
private fun CandidateStrip(
    isAvroBangla: Boolean,
    phoneticBuffer: String,
    candidates: List<String>,
    onCandidateClick: (String) -> Unit
) {
    val deck = LocalLipiDeckColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isAvroBangla) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = deck.banglaBadgeBg
            ) {
                Text(
                    text = if (phoneticBuffer.isEmpty()) "Avro ready" else phoneticBuffer,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = deck.banglaBadgeText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        val items = if (candidates.isEmpty() && isAvroBangla) {
            listOf("আমি", "কেমন", "ভালো", "ধন্যবাদ")
        } else {
            candidates
        }

        items.forEachIndexed { index, candidate ->
            val isPrimary = index == 0 && (phoneticBuffer.isNotEmpty() || !isAvroBangla)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isPrimary) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    deck.keyFace
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onCandidateClick(candidate) }
                    .testTag("candidate_chip_$index")
            ) {
                Text(
                    text = candidate,
                    fontFamily = if (isAvroBangla) NotoSansBengali else MaterialTheme.typography.bodyMedium.fontFamily,
                    fontWeight = if (isPrimary) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 14.sp,
                    color = if (isPrimary) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        deck.keyText
                    },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun TactileKeyButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deck = LocalLipiDeckColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "key_scale"
    )

    Box(
        modifier = modifier
            .height(48.dp)
            .scale(scale)
            .clip(RoundedCornerShape(8.dp))
            .background(deck.keyShadow)
            .padding(bottom = if (pressed) 0.dp else 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (pressed) MaterialTheme.colorScheme.primaryContainer else deck.keyFace)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 19.sp,
            fontWeight = FontWeight.Medium,
            color = deck.keyText
        )
    }
}

@Composable
private fun ActionKeyButton(
    onClick: () -> Unit,
    active: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val deck = LocalLipiDeckColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "action_key_scale"
    )

    val faceColor: Color = when {
        active -> MaterialTheme.colorScheme.primary
        pressed -> MaterialTheme.colorScheme.primaryContainer
        else -> deck.actionKeyFace
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .scale(scale)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else deck.actionKeyShadow)
            .padding(bottom = if (pressed) 0.dp else 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(faceColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = contentDescription,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun RepeatingBackspaceKey(
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deck = LocalLipiDeckColors.current
    val scope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(deck.actionKeyShadow)
            .padding(bottom = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(deck.actionKeyFace)
            .pointerInput(onBackspace) {
                detectTapGestures(
                    onPress = {
                        onBackspace()
                        val repeatJob = scope.launch {
                            delay(380L)
                            while (true) {
                                onBackspace()
                                delay(55L)
                            }
                        }
                        tryAwaitRelease()
                        repeatJob.cancel()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = stringResource(R.string.cd_backspace),
            tint = deck.keyText,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SpacebarKey(
    label: String,
    isBangla: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deck = LocalLipiDeckColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(deck.keyShadow)
            .padding(bottom = if (pressed) 0.dp else 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (pressed) MaterialTheme.colorScheme.primaryContainer else deck.keyFace)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isBangla) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                fontFamily = if (isBangla) NotoSansBengali else MaterialTheme.typography.labelLarge.fontFamily,
                style = MaterialTheme.typography.labelLarge,
                color = if (isBangla) MaterialTheme.colorScheme.secondary else deck.keySecondaryText
            )
        }
    }
}
