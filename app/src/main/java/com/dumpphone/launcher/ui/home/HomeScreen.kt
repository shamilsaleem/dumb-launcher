package com.dumpphone.launcher.ui.home

import android.app.AlarmManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dumpphone.launcher.data.AppEntry
import com.dumpphone.launcher.data.HandIcons
import com.dumpphone.launcher.data.LauncherState
import com.dumpphone.launcher.data.SETTINGS_PACKAGE
import com.dumpphone.launcher.data.UsageRepository
import com.dumpphone.launcher.ui.components.PixelMaskIcon
import com.dumpphone.launcher.ui.components.RetroButton
import com.dumpphone.launcher.ui.components.RetroText
import com.dumpphone.launcher.ui.theme.LocalRetroColors
import com.dumpphone.launcher.ui.theme.PixelFont
import com.dumpphone.launcher.ui.theme.Vt323
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min

@Composable
fun HomeScreen(
    state: LauncherState,
    apps: List<AppEntry>,
    onSearchClick: () -> Unit,
    onAppClick: (AppEntry) -> Unit,
    onRemoveEssential: (AppEntry) -> Unit,
    onMoveEssential: (Int, Int) -> Unit,
    onDragActiveChange: (Boolean) -> Unit,
    onRequestUsageAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRetroColors.current
    val context = LocalContext.current

    val essentialEntries = remember(state.essentials, apps) {
        val bySlot = state.essentials.slots.associateBy { it.slot }
        (0..7).map { slot ->
            val essential = bySlot[slot] ?: return@map null
            if (essential.packageName == SETTINGS_PACKAGE) {
                AppEntry.LauncherSettings
            } else if (essential.userSerial != null) {
                apps.firstOrNull {
                    it.packageName == essential.packageName &&
                        it.userSerial == essential.userSerial
                }
            } else {
                apps.firstOrNull {
                    it.packageName == essential.packageName && !it.isWorkProfile
                } ?: apps.firstOrNull { it.packageName == essential.packageName }
            }
        }
    }

    val now by produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(1000L)
        }
    }

    val clockFormat = remember(state.settings.clock24h) {
        DateTimeFormatter.ofPattern(
            if (state.settings.clock24h) "HH:mm" else "h:mm a",
            Locale.ENGLISH
        )
    }

    val nextAlarmAt by produceState<Long?>(initialValue = null) {
        while (true) {
            value = withContext(Dispatchers.IO) { readNextAlarm(context) }
            delay(15_000L)
        }
    }
    val alarmLabel = nextAlarmAt?.let { trigger ->
        val zoned = Instant.ofEpochMilli(trigger).atZone(ZoneId.systemDefault())
        val today = now.toLocalDate()
        val alarmDate = zoned.toLocalDate()
        val day = when (alarmDate) {
            today -> ""
            today.plusDays(1) -> " TOMORROW"
            else -> " " + alarmDate.dayOfWeek
                .getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH)
                .uppercase(Locale.ENGLISH) + " ${alarmDate.dayOfMonth}"
        }
        "ALARM$day ${zoned.format(clockFormat)}"
    }

    var screenTime by remember { mutableStateOf("--") }
    LaunchedEffect(Unit) {
        while (true) {
            val millis = withContext(Dispatchers.IO) {
                UsageRepository.todayUsageMillis(context)
            }
            screenTime = millis?.let { UsageRepository.formatDuration(it) } ?: "--"
            delay(5_000L)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val widthFactor = if (state.settings.clock24h) 2.35f else 3.7f
                val clockSize = min(156f, maxWidth.value / widthFactor).sp
                RetroText(
                    text = now.format(clockFormat),
                    modifier = Modifier.fillMaxWidth(),
                    style = TextStyle(
                        fontFamily = Vt323,
                        fontSize = clockSize,
                        lineHeight = (clockSize.value * 0.82f).sp,
                        shadow = Shadow(
                            color = colors.inkGhost,
                            offset = Offset(4f, 4f),
                            blurRadius = 0f
                        )
                    ),
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false
                )
            }

            RetroText(
                text = dateLabel(now.toLocalDate()),
                style = TextStyle(fontFamily = PixelFont, fontSize = 15.sp),
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                textAlign = TextAlign.Center
            )

            if (alarmLabel != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PixelMaskIcon(
                        mask = HandIcons.clock,
                        tint = colors.ink,
                        size = 18.dp,
                        contentDescription = "Alarm"
                    )
                    RetroText(
                        text = alarmLabel,
                        style = TextStyle(fontFamily = Vt323, fontSize = 20.sp),
                        color = colors.ink,
                        maxLines = 1
                    )
                }
            }
        }

        RetroButton(
            onClick = {
                if (!UsageRepository.hasPermission(context)) {
                    onRequestUsageAccess()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RetroText(
                    text = "SCREEN TIME",
                    style = TextStyle(fontFamily = PixelFont, fontSize = 10.sp),
                    color = colors.ink,
                    maxLines = 1
                )
                RetroText(
                    text = screenTime,
                    style = TextStyle(fontFamily = Vt323, fontSize = 24.sp),
                    color = colors.ink,
                    maxLines = 1
                )
            }
        }

        EssentialGrid(
            entries = essentialEntries,
            onLaunch = onAppClick,
            onRemove = onRemoveEssential,
            onMove = onMoveEssential,
            onDragActiveChange = onDragActiveChange,
            modifier = Modifier.fillMaxWidth()
        )

        RetroButton(
            onClick = onSearchClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            RetroText(
                text = "Search or Ask AI",
                style = TextStyle(fontFamily = Vt323, fontSize = 24.sp),
                color = colors.ink,
                maxLines = 1
            )
        }
    }
}

private fun readNextAlarm(context: android.content.Context): Long? {
    val manager = context.getSystemService(AlarmManager::class.java) ?: return null
    val info = runCatching { manager.nextAlarmClock }.getOrNull() ?: return null
    return info.triggerTime.takeIf { it > System.currentTimeMillis() }
}

private fun dateLabel(date: LocalDate): String {
    val weekday = date.dayOfWeek
        .getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH)
        .uppercase(Locale.ENGLISH)
    val month = date.month
        .getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH)
    val day = date.dayOfMonth
    val suffix = when {
        day in 11..13 -> "th"
        day % 10 == 1 -> "st"
        day % 10 == 2 -> "nd"
        day % 10 == 3 -> "rd"
        else -> "th"
    }
    return "$weekday $day$suffix $month"
}
