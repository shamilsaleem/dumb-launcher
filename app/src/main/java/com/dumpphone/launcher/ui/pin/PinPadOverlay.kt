package com.dumpphone.launcher.ui.pin

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dumpphone.launcher.data.AppEntry
import com.dumpphone.launcher.data.SettingsState
import com.dumpphone.launcher.ui.components.RetroButton
import com.dumpphone.launcher.ui.components.RetroText
import com.dumpphone.launcher.ui.theme.LocalRetroColors
import com.dumpphone.launcher.ui.theme.PixelFont
import com.dumpphone.launcher.ui.theme.Vt323
import kotlinx.coroutines.delay
import java.security.SecureRandom
import java.util.Locale
import kotlin.math.roundToInt

private val pinRandom = SecureRandom()

private fun generatePin(): String =
    String.format(Locale.US, "%04d", pinRandom.nextInt(10000))

@Composable
fun PinPadOverlay(
    target: AppEntry,
    settings: SettingsState,
    onSuccess: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRetroColors.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val vibrator = remember(context) { vibratorFor(context) }
    val tone = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 50) }.getOrNull()
    }

    DisposableEffect(Unit) {
        onDispose { runCatching { tone?.release() } }
    }

    var pin by remember { mutableStateOf(generatePin()) }
    var entry by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("ENTER THE PIN") }
    var wrongAttempts by remember { mutableIntStateOf(0) }
    var cooldown by remember { mutableIntStateOf(0) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    val shake = remember { Animatable(0f) }

    BackHandler { onCancel() }

    fun buzz() {
        runCatching {
            vibrator?.vibrate(
                VibrationEffect.createOneShot(80L, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        }
    }

    fun feedback() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (settings.padBeep) {
            runCatching { tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 35) }
        }
    }

    fun submit(value: String) {
        if (value.length != 4) return
        if (value == pin) {
            onSuccess()
        } else {
            wrongAttempts += 1
            entry = ""
            shakeTrigger += 1
            buzz()
            if (wrongAttempts >= 3) {
                wrongAttempts = 0
                cooldown = 10
                pin = generatePin()
                status = "WAIT 10"
            } else {
                pin = generatePin()
                status = "WRONG PIN"
            }
        }
    }

    fun beginEntry() {
        if (status == "WRONG PIN") status = "ENTER THE PIN"
    }

    fun pressDigit(digit: Char) {
        if (cooldown > 0 || entry.length >= 4) return
        beginEntry()
        feedback()
        val next = entry + digit
        entry = next
        if (next.length == 4) submit(next)
    }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            shake.snapTo(0f)
            shake.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 320
                    0f at 0
                    -14f at 40
                    14f at 100
                    -10f at 160
                    10f at 220
                    0f at 300
                }
            )
        }
    }

    val keypadRows = remember {
        val digits = (0..9).map(Int::toString).shuffled()
        listOf(
            digits.subList(0, 3),
            digits.subList(3, 6),
            digits.subList(6, 9),
            listOf("CLR", digits[9], "←")
        )
    }

    val coolingDown = cooldown > 0
    LaunchedEffect(coolingDown) {
        if (coolingDown) {
            while (cooldown > 0) {
                status = "WAIT $cooldown"
                delay(1_000L)
                cooldown -= 1
            }
            status = "ENTER THE PIN"
            pin = generatePin()
            entry = ""
        }
    }

    LaunchedEffect(pin) {
        delay(60_000L)
        pin = generatePin()
        entry = ""
        status = "ENTER THE PIN"
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg.copy(alpha = 0.90f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RetroText(
                text = target.label.uppercase(Locale.getDefault()),
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(fontFamily = PixelFont, fontSize = 10.sp),
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            RetroText(
                text = "PIN: $pin",
                style = TextStyle(fontFamily = Vt323, fontSize = 40.sp, letterSpacing = 2.sp),
                color = colors.ink,
                maxLines = 1
            )
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.offset { IntOffset(shake.value.roundToInt(), 0) },
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                repeat(4) { index ->
                    val filled = index < entry.length
                    Box(
                        modifier = Modifier
                            .size(52.dp, 56.dp)
                            .background(colors.bg)
                            .border(3.dp, colors.ink),
                        contentAlignment = Alignment.Center
                    ) {
                        if (filled) {
                            if (settings.showPinDigits) {
                                RetroText(
                                    text = entry[index].toString(),
                                    style = TextStyle(fontFamily = Vt323, fontSize = 32.sp),
                                    color = colors.ink
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .background(colors.ink)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            RetroText(
                text = status,
                style = TextStyle(fontFamily = Vt323, fontSize = 20.sp),
                color = colors.ink,
                maxLines = 1
            )
            Spacer(Modifier.height(16.dp))

            keypadRows.forEachIndexed { rowIndex, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { label ->
                        PinKey(
                            label = label,
                            enabled = cooldown == 0,
                            onClick = {
                                when (label) {
                                    "CLR" -> {
                                        beginEntry()
                                        feedback()
                                        entry = ""
                                    }
                                    "←" -> {
                                        beginEntry()
                                        feedback()
                                        entry = entry.dropLast(1)
                                    }
                                    else -> pressDigit(label.first())
                                }
                            }
                        )
                    }
                }
                if (rowIndex < keypadRows.lastIndex) {
                    Spacer(Modifier.height(8.dp))
                }
            }

            Spacer(Modifier.height(18.dp))
            RetroButton(
                onClick = onCancel,
                modifier = Modifier
                    .width(160.dp)
                    .height(44.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                RetroText(
                    text = "CANCEL",
                    style = TextStyle(fontFamily = Vt323, fontSize = 20.sp)
                )
            }
        }
    }
}

@Composable
private fun PinKey(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val isDigit = label.length == 1 && label[0].isDigit()
    val style = if (isDigit) {
        TextStyle(fontFamily = Vt323, fontSize = 40.sp)
    } else if (label == "CLR") {
        TextStyle(fontFamily = PixelFont, fontSize = 10.sp)
    } else {
        TextStyle(fontFamily = Vt323, fontSize = 30.sp)
    }

    RetroButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(72.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        RetroText(
            text = label,
            style = style,
            color = LocalRetroColors.current.ink,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

private fun vibratorFor(context: Context): Vibrator? {
    return if (Build.VERSION.SDK_INT >= 31) {
        val manager = context.getSystemService(VibratorManager::class.java)
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
}
