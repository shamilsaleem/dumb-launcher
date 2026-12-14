package com.dumpphone.launcher.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dumpphone.launcher.data.AppEntry
import com.dumpphone.launcher.data.EssentialSlot
import com.dumpphone.launcher.data.HomeRoleManager
import com.dumpphone.launcher.data.LauncherState
import com.dumpphone.launcher.data.LauncherViewModel
import com.dumpphone.launcher.data.Provider
import com.dumpphone.launcher.data.ProviderKind
import com.dumpphone.launcher.data.UrlBuilder
import com.dumpphone.launcher.data.argbToHex
import com.dumpphone.launcher.data.contrastRatio
import com.dumpphone.launcher.data.isEssentialIn
import com.dumpphone.launcher.data.parseHexToArgb
import com.dumpphone.launcher.ui.components.AppIcon
import com.dumpphone.launcher.ui.components.DialogAction
import com.dumpphone.launcher.ui.components.RetroButton
import com.dumpphone.launcher.ui.components.RetroDialog
import com.dumpphone.launcher.ui.components.RetroText
import com.dumpphone.launcher.ui.components.RetroTextField
import com.dumpphone.launcher.ui.components.rememberResumeKey
import com.dumpphone.launcher.ui.theme.LocalRetroColors
import com.dumpphone.launcher.ui.theme.PixelFont
import com.dumpphone.launcher.ui.theme.Vt323
import com.dumpphone.launcher.ui.theme.retroPanel
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private data class ThemePreset(val name: String, val bg: String, val ink: String)

private val themePresets = listOf(
    ThemePreset("DEFAULT", "#aab894", "#1e2a1a"),
    ThemePreset("AMBER", "#000000", "#ffb000"),
    ThemePreset("GAME BOY", "#0f380f", "#9bbc0f")
)

@Composable
fun SettingsScreen(
    state: LauncherState,
    apps: List<AppEntry>,
    vm: LauncherViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRetroColors.current
    val settings = state.settings
    val context = LocalContext.current
    val resumeKey = rememberResumeKey()
    val defaultHome = remember(resumeKey) {
        HomeRoleManager.isDefaultHome(context)
    }

    var formKind by remember { mutableStateOf<ProviderKind?>(null) }
    var formExisting by remember { mutableStateOf<Provider?>(null) }
    var providerMenu by remember { mutableStateOf<Pair<ProviderKind, Provider>?>(null) }
    var customThemeOpen by remember { mutableStateOf(false) }
    var manageEssentialsOpen by remember { mutableStateOf(false) }

    BackHandler(
        enabled = !customThemeOpen && !manageEssentialsOpen,
        onBack = onBack
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RetroButton(
                onClick = onBack,
                modifier = Modifier
                    .width(92.dp)
                    .height(42.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                RetroText(
                    text = "BACK",
                    style = TextStyle(fontFamily = Vt323, fontSize = 22.sp)
                )
            }
            RetroText(
                text = "LAUNCHER SETTINGS",
                style = TextStyle(fontFamily = PixelFont, fontSize = 10.sp),
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(20.dp))
        SectionHeader("THEMES")

        themePresets.forEach { preset ->
            val selected = settings.colors.bg.equals(preset.bg, ignoreCase = true) &&
                settings.colors.ink.equals(preset.ink, ignoreCase = true)
            ThemeRow(
                preset = preset,
                selected = selected,
                onClick = { vm.setColors(preset.bg, preset.ink) }
            )
        }

        Spacer(Modifier.height(8.dp))
        RetroButton(
            onClick = { customThemeOpen = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            RetroText(
                text = "CUSTOM THEME",
                style = TextStyle(fontFamily = Vt323, fontSize = 22.sp)
            )
        }

        Spacer(Modifier.height(24.dp))
        ProviderSection(
            title = "SEARCH PROVIDER",
            providers = settings.searchProviders,
            selectedId = settings.searchProviderId,
            onSelect = { vm.selectProvider(ProviderKind.SEARCH, it) },
            onEdit = {
                formKind = ProviderKind.SEARCH
                formExisting = it
            },
            onDelete = { vm.deleteProvider(ProviderKind.SEARCH, it.id) },
            onAdd = {
                formKind = ProviderKind.SEARCH
                formExisting = null
            },
            onLongPress = { providerMenu = ProviderKind.SEARCH to it }
        )

        Spacer(Modifier.height(20.dp))
        ProviderSection(
            title = "AI PROVIDER",
            providers = settings.aiProviders,
            selectedId = settings.aiProviderId,
            onSelect = { vm.selectProvider(ProviderKind.AI, it) },
            onEdit = {
                formKind = ProviderKind.AI
                formExisting = it
            },
            onDelete = { vm.deleteProvider(ProviderKind.AI, it.id) },
            onAdd = {
                formKind = ProviderKind.AI
                formExisting = null
            },
            onLongPress = { providerMenu = ProviderKind.AI to it }
        )

        Spacer(Modifier.height(24.dp))
        SectionHeader("ESSENTIAL APPS")

        RetroText(
            text = "${state.essentials.slots.size}/8 PLACED",
            style = TextStyle(fontFamily = Vt323, fontSize = 20.sp),
            color = colors.ink
        )
        Spacer(Modifier.height(8.dp))
        RetroButton(
            onClick = { manageEssentialsOpen = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            RetroText(
                text = "MANAGE ESSENTIAL APPS",
                style = TextStyle(fontFamily = Vt323, fontSize = 22.sp)
            )
        }

        Spacer(Modifier.height(24.dp))
        SectionHeader("HOME APP")
        StatusLine(
            label = "DEFAULT HOME",
            value = if (defaultHome) "THIS APP" else "OTHER"
        )
        Spacer(Modifier.height(6.dp))
        RetroButton(
            onClick = {
                if (defaultHome) {
                    HomeRoleManager.openHomeSettings(context)
                } else {
                    HomeRoleManager.requestDefaultHome(context)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            RetroText(
                text = if (defaultHome) "CHANGE HOME APP" else "SET AS HOME APP",
                style = TextStyle(fontFamily = Vt323, fontSize = 22.sp)
            )
        }

        Spacer(Modifier.height(24.dp))
        SectionHeader("OTHER")

        ToggleRow(
            label = "CLOCK 24H",
            checked = settings.clock24h,
            onChange = { vm.setClock24h(it) }
        )
        ToggleRow(
            label = "ALL APPS SEARCH",
            checked = settings.allAppsSearch,
            onChange = { vm.setAllAppsSearch(it) }
        )
        ToggleRow(
            label = "SHOW PIN DIGITS",
            checked = settings.showPinDigits,
            onChange = { vm.setShowPinDigits(it) }
        )
        ToggleRow(
            label = "COMPACT FROM BOTTOM",
            checked = settings.compactFromBottom,
            onChange = { vm.setCompactFromBottom(it) }
        )
        ToggleRow(
            label = "PAD BEEP",
            checked = settings.padBeep,
            onChange = { vm.setPadBeep(it) }
        )

        Spacer(Modifier.height(8.dp))
        UnlockWindowRow(
            value = settings.unlockWindowMinutes,
            onChange = { vm.setUnlockWindow(it) }
        )

        Spacer(Modifier.height(32.dp))
    }

    val menu = providerMenu
    if (menu != null) {
        RetroDialog(
            title = menu.second.name.uppercase(Locale.getDefault()),
            message = menu.second.endpoint,
            onDismiss = { providerMenu = null },
            actions = listOf(
                DialogAction("EDIT") {
                    formKind = menu.first
                    formExisting = menu.second
                },
                DialogAction("DELETE") {
                    vm.deleteProvider(menu.first, menu.second.id)
                }
            )
        )
    }

    val kind = formKind
    if (kind != null) {
        val providers = when (kind) {
            ProviderKind.SEARCH -> settings.searchProviders
            ProviderKind.AI -> settings.aiProviders
        }
        ProviderFormDialog(
            kindLabel = if (kind == ProviderKind.SEARCH) "SEARCH" else "AI",
            existing = formExisting,
            providers = providers,
            onTest = { vm.openUrl(it) },
            onSave = { provider ->
                vm.saveProvider(kind, provider, formExisting?.id)
            },
            onDismiss = {
                formKind = null
                formExisting = null
            }
        )
    }

    if (customThemeOpen) {
        CustomThemeDialog(
            initialBg = settings.colors.bg,
            initialInk = settings.colors.ink,
            onApply = { bg, ink ->
                vm.setColors(bg, ink)
                customThemeOpen = false
            },
            onDismiss = { customThemeOpen = false }
        )
    }

    if (manageEssentialsOpen) {
        ManageEssentialsOverlay(
            apps = apps,
            slots = state.essentials.slots,
            onToggle = { entry ->
                if (entry.isEssentialIn(state.essentials.slots)) {
                    vm.removeEssential(entry)
                } else {
                    vm.addEssential(entry)
                }
            },
            onDismiss = { manageEssentialsOpen = false }
        )
    }


}

@Composable
private fun SectionHeader(text: String) {
    val colors = LocalRetroColors.current
    Box(Modifier.padding(bottom = 8.dp)) {
        RetroText(
            text = text,
            style = TextStyle(fontFamily = PixelFont, fontSize = 10.sp),
            color = colors.ink
        )
    }
}

@Composable
private fun StatusLine(label: String, value: String) {
    val colors = LocalRetroColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        RetroText(
            text = label,
            style = TextStyle(fontFamily = PixelFont, fontSize = 8.sp),
            color = colors.ink,
            maxLines = 1
        )
        RetroText(
            text = value,
            style = TextStyle(fontFamily = Vt323, fontSize = 20.sp),
            color = colors.ink,
            maxLines = 1
        )
    }
}

@Composable
private fun ThemeRow(
    preset: ThemePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalRetroColors.current
    val bg = Color(parseHexToArgb(preset.bg) ?: 0xFF000000.toInt())
    val ink = Color(parseHexToArgb(preset.ink) ?: 0xFFFFFFFF.toInt())
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(bg)
            .border(if (selected) 6.dp else 3.dp, ink)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RetroText(
            text = if (selected) ">" else " ",
            style = TextStyle(fontFamily = Vt323, fontSize = 24.sp),
            color = ink
        )
        Spacer(Modifier.width(8.dp))
        RetroText(
            text = preset.name,
            style = TextStyle(fontFamily = PixelFont, fontSize = 9.sp),
            color = ink
        )
        Spacer(Modifier.weight(1f))
        RetroText(
            text = "Aa 09:41",
            style = TextStyle(fontFamily = Vt323, fontSize = 20.sp),
            color = ink
        )
    }
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun CustomThemeDialog(
    initialBg: String,
    initialInk: String,
    onApply: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalRetroColors.current
    var bgText by remember { mutableStateOf(initialBg) }
    var inkText by remember { mutableStateOf(initialInk) }
    val bgArgb = parseHexToArgb(bgText)
    val inkArgb = parseHexToArgb(inkText)
    val ratio = if (bgArgb != null && inkArgb != null) {
        contrastRatio(bgArgb, inkArgb)
    } else {
        null
    }
    val valid = bgArgb != null && inkArgb != null && ratio != null && ratio >= 3.0
    val previewBg = Color(bgArgb ?: parseHexToArgb(initialBg) ?: 0xFF000000.toInt())
    val previewInk = Color(inkArgb ?: parseHexToArgb(initialInk) ?: 0xFFFFFFFF.toInt())
    val backdropInteraction = remember { MutableInteractionSource() }
    val panelInteraction = remember { MutableInteractionSource() }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.ink.copy(alpha = 0.45f))
            .clickable(
                interactionSource = backdropInteraction,
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(18.dp)
                .fillMaxWidth()
                .retroPanel(colors.ink, colors.bg)
                .clickable(
                    interactionSource = panelInteraction,
                    indication = null,
                    onClick = {}
                )
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RetroText(
                text = "CUSTOM THEME",
                style = TextStyle(fontFamily = PixelFont, fontSize = 10.sp),
                color = colors.ink
            )
            Spacer(Modifier.height(14.dp))

            ThemeColorInput(
                label = "BACKGROUND",
                valueHex = bgText,
                onValueChange = { bgText = it }
            )

            Spacer(Modifier.height(10.dp))

            ThemeColorInput(
                label = "FONT COLOUR",
                valueHex = inkText,
                onValueChange = { inkText = it }
            )

            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(previewBg)
                    .border(3.dp, previewInk),
                contentAlignment = Alignment.Center
            ) {
                RetroText(
                    text = "09:41",
                    style = TextStyle(fontFamily = Vt323, fontSize = 40.sp),
                    color = previewInk
                )
            }

            Spacer(Modifier.height(8.dp))

            val statusText = when {
                bgArgb == null || inkArgb == null -> "BAD HEX"
                ratio != null && ratio < 3.0 -> "TOO LOW. KEEP READABLE"
                ratio != null && ratio < 4.5 -> "LOW CONTRAST"
                else -> null
            }
            if (statusText != null) {
                RetroText(
                    text = statusText,
                    style = TextStyle(fontFamily = Vt323, fontSize = 20.sp),
                    color = colors.ink
                )
                Spacer(Modifier.height(4.dp))
            }
            RetroText(
                text = "CONTRAST %.1f:1".format(Locale.ENGLISH, ratio ?: 0.0),
                style = TextStyle(fontFamily = Vt323, fontSize = 18.sp),
                color = colors.ink
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RetroButton(
                    onClick = {
                        if (valid) {
                            val bg = bgArgb ?: 0xFF000000.toInt()
                            val ink = inkArgb ?: 0xFFFFFFFF.toInt()
                            onApply(argbToHex(bg), argbToHex(ink))
                        }
                    },
                    enabled = valid,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    RetroText(
                        text = "APPLY",
                        style = TextStyle(fontFamily = Vt323, fontSize = 22.sp)
                    )
                }
                RetroButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    RetroText(
                        text = "CANCEL",
                        style = TextStyle(fontFamily = Vt323, fontSize = 22.sp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeColorInput(
    label: String,
    valueHex: String,
    onValueChange: (String) -> Unit
) {
    val colors = LocalRetroColors.current
    val argb = parseHexToArgb(valueHex)
    val base = argb ?: 0xFF000000.toInt()
    val red = (base shr 16) and 0xFF
    val green = (base shr 8) and 0xFF
    val blue = base and 0xFF

    RetroText(
        text = label,
        modifier = Modifier.fillMaxWidth(),
        style = TextStyle(fontFamily = PixelFont, fontSize = 9.sp),
        color = colors.ink
    )
    Spacer(Modifier.height(6.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(Color(base))
                .border(3.dp, colors.ink)
        )
        RetroTextField(
            value = valueHex,
            onValueChange = onValueChange,
            modifier = Modifier
                .width(150.dp)
                .height(44.dp),
            placeholder = "#RRGGBB",
            textStyle = TextStyle(fontFamily = Vt323, fontSize = 20.sp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        )
    }

    Spacer(Modifier.height(8.dp))
    ChannelRow(
        label = "R",
        value = red,
        onChange = { value ->
            onValueChange(
                argbToHex(0xFF000000.toInt() or (value shl 16) or (green shl 8) or blue)
            )
        }
    )
    ChannelRow(
        label = "G",
        value = green,
        onChange = { value ->
            onValueChange(
                argbToHex(0xFF000000.toInt() or (red shl 16) or (value shl 8) or blue)
            )
        }
    )
    ChannelRow(
        label = "B",
        value = blue,
        onChange = { value ->
            onValueChange(
                argbToHex(0xFF000000.toInt() or (red shl 16) or (green shl 8) or value)
            )
        }
    )
}

@Composable
private fun ManageEssentialsOverlay(
    apps: List<AppEntry>,
    slots: List<EssentialSlot>,
    onToggle: (AppEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalRetroColors.current
    val backdropInteraction = remember { MutableInteractionSource() }
    val panelInteraction = remember { MutableInteractionSource() }
    val sorted = remember(apps) {
        apps.sortedWith(
            compareBy(
                { it.label.lowercase(Locale.ROOT) },
                { it.userSerial ?: Long.MIN_VALUE }
            )
        )
    }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.ink.copy(alpha = 0.45f))
            .clickable(
                interactionSource = backdropInteraction,
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(18.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .retroPanel(colors.ink, colors.bg)
                .clickable(
                    interactionSource = panelInteraction,
                    indication = null,
                    onClick = {}
                )
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RetroText(
                text = "ESSENTIAL APPS",
                style = TextStyle(fontFamily = PixelFont, fontSize = 10.sp),
                color = colors.ink
            )
            Spacer(Modifier.height(4.dp))
            RetroText(
                text = "${slots.size}/8 PLACED",
                style = TextStyle(fontFamily = Vt323, fontSize = 20.sp),
                color = colors.ink
            )
            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(sorted, key = { it.key }) { app ->
                    val essential = app.isEssentialIn(slots)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIcon(app, 32.dp)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            RetroText(
                                text = app.label,
                                style = TextStyle(fontFamily = Vt323, fontSize = 22.sp),
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (app.isWorkProfile) {
                                RetroText(
                                    text = "WORK",
                                    style = TextStyle(fontFamily = PixelFont, fontSize = 7.sp),
                                    color = colors.ink.copy(alpha = 0.6f)
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        RetroButton(
                            onClick = { onToggle(app) },
                            modifier = Modifier
                                .width(88.dp)
                                .height(36.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            RetroText(
                                text = if (essential) "REMOVE" else "ADD",
                                style = TextStyle(fontFamily = Vt323, fontSize = 18.sp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            RetroButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                RetroText(
                    text = "DONE",
                    style = TextStyle(fontFamily = Vt323, fontSize = 22.sp)
                )
            }
        }
    }
}

@Composable
private fun ChannelRow(
    label: String,
    value: Int,
    onChange: (Int) -> Unit
) {
    val colors = LocalRetroColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RetroText(
            text = label,
            modifier = Modifier.width(16.dp),
            style = TextStyle(fontFamily = PixelFont, fontSize = 10.sp),
            color = colors.ink
        )
        SegmentSlider(
            value = value,
            onChange = onChange,
            modifier = Modifier
                .weight(1f)
                .height(24.dp)
        )
        RetroText(
            text = value.toString(),
            modifier = Modifier.width(34.dp),
            style = TextStyle(fontFamily = Vt323, fontSize = 18.sp),
            color = colors.ink,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun SegmentSlider(
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRetroColors.current
    val segments = 16
    val active = (value / 255f * segments).roundToInt().coerceIn(0, segments)

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onChange(segmentValue(offset.x, size.width))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        onChange(segmentValue(offset.x, size.width))
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        onChange(segmentValue(change.position.x, size.width))
                    }
                )
            }
    ) {
        val gap = 2f
        val segmentWidth = (size.width - gap * (segments - 1)) / segments
        for (index in 0 until segments) {
            drawRect(
                color = if (index < active) colors.ink else colors.ink.copy(alpha = 0.18f),
                topLeft = Offset(index * (segmentWidth + gap), 0f),
                size = Size(segmentWidth, size.height)
            )
        }
    }
}

private fun segmentValue(x: Float, width: Int): Int {
    if (width <= 0) return 0
    val fraction = (x / width).coerceIn(0f, 1f)
    return (fraction * 255f).roundToInt()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProviderSection(
    title: String,
    providers: List<Provider>,
    selectedId: String,
    onSelect: (String) -> Unit,
    onEdit: (Provider) -> Unit,
    onDelete: (Provider) -> Unit,
    onAdd: () -> Unit,
    onLongPress: (Provider) -> Unit
) {
    val colors = LocalRetroColors.current
    SectionHeader(title)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .retroPanel(colors.ink, colors.bg)
    ) {
        providers.forEachIndexed { index, provider ->
            val selected = provider.id == selectedId
            val interaction = remember(provider.id) { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onSelect(provider.id) },
                        onLongClick = { onLongPress(provider) }
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RetroText(
                    text = if (selected) "●" else "○",
                    style = TextStyle(fontFamily = Vt323, fontSize = 24.sp),
                    color = colors.ink
                )
                Column(Modifier.weight(1f)) {
                    RetroText(
                        text = provider.name,
                        style = TextStyle(fontFamily = Vt323, fontSize = 22.sp),
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    RetroText(
                        text = provider.endpoint,
                        style = TextStyle(fontFamily = Vt323, fontSize = 15.sp),
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                RetroButton(
                    onClick = { onEdit(provider) },
                    modifier = Modifier
                        .width(56.dp)
                        .height(34.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    RetroText(
                        text = "EDIT",
                        style = TextStyle(fontFamily = Vt323, fontSize = 18.sp)
                    )
                }
            }
            if (index < providers.lastIndex) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(colors.ink.copy(alpha = 0.18f))
                )
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    RetroButton(
        onClick = onAdd,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        RetroText(
            text = "ADD PROVIDER",
            style = TextStyle(fontFamily = Vt323, fontSize = 22.sp)
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    val colors = LocalRetroColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RetroText(
            text = label,
            modifier = Modifier.weight(1f),
            style = TextStyle(fontFamily = Vt323, fontSize = 22.sp),
            color = colors.ink
        )
        RetroButton(
            onClick = { onChange(!checked) },
            modifier = Modifier
                .width(74.dp)
                .height(38.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            RetroText(
                text = if (checked) "ON" else "OFF",
                style = TextStyle(fontFamily = Vt323, fontSize = 20.sp)
            )
        }
    }
}

@Composable
private fun UnlockWindowRow(
    value: Int,
    onChange: (Int) -> Unit
) {
    val colors = LocalRetroColors.current
    SectionHeader("UNLOCK WINDOW")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0 to "OFF", 1 to "1M", 5 to "5M", 15 to "15M").forEach { (minutes, label) ->
            RetroButton(
                onClick = { onChange(minutes) },
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                RetroText(
                    text = if (value == minutes) "•$label" else label,
                    style = TextStyle(fontFamily = Vt323, fontSize = 20.sp),
                    color = colors.ink
                )
            }
        }
    }
}

@Composable
private fun ProviderFormDialog(
    kindLabel: String,
    existing: Provider?,
    providers: List<Provider>,
    onTest: (String) -> Unit,
    onSave: (Provider) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalRetroColors.current
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var endpoint by remember { mutableStateOf(existing?.endpoint ?: "https://") }

    val trimmedName = name.trim()
    val nameError = when {
        trimmedName.isEmpty() -> "NAME REQUIRED"
        trimmedName.length > 20 -> "NAME TOO LONG"
        providers.any {
            it.id != existing?.id && it.name.equals(trimmedName, ignoreCase = true)
        } -> "NAME IN USE"
        else -> null
    }
    val endpointError = UrlBuilder.endpointProblem(endpoint)
    val insecure = endpointError == null && UrlBuilder.isInsecure(endpoint)
    val valid = nameError == null && endpointError == null
    val panelInteraction = remember { MutableInteractionSource() }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.ink.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .retroPanel(colors.ink, colors.bg)
                    .clickable(
                        interactionSource = panelInteraction,
                        indication = null,
                        onClick = {}
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RetroText(
                    text = "$kindLabel PROVIDER",
                    style = TextStyle(fontFamily = PixelFont, fontSize = 10.sp),
                    color = colors.ink
                )
                Spacer(Modifier.height(14.dp))

                RetroText(
                    text = "NAME",
                    modifier = Modifier.fillMaxWidth(),
                    style = TextStyle(fontFamily = PixelFont, fontSize = 9.sp),
                    color = colors.ink
                )
                Spacer(Modifier.height(4.dp))
                RetroTextField(
                    value = name,
                    onValueChange = { name = it.take(20) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    placeholder = "NAME",
                    textStyle = TextStyle(fontFamily = Vt323, fontSize = 22.sp)
                )
                if (nameError != null) {
                    Spacer(Modifier.height(4.dp))
                    FormError(nameError)
                }

                Spacer(Modifier.height(12.dp))
                RetroText(
                    text = "ENDPOINT",
                    modifier = Modifier.fillMaxWidth(),
                    style = TextStyle(fontFamily = PixelFont, fontSize = 9.sp),
                    color = colors.ink
                )
                Spacer(Modifier.height(4.dp))
                RetroTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    placeholder = "https://example.com/?q=%s",
                    textStyle = TextStyle(fontFamily = Vt323, fontSize = 20.sp)
                )
                if (endpointError != null) {
                    Spacer(Modifier.height(4.dp))
                    FormError(endpointError)
                } else if (insecure) {
                    Spacer(Modifier.height(4.dp))
                    FormError("NOT SECURE")
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RetroButton(
                        onClick = {
                            if (endpointError == null) {
                                onTest(UrlBuilder.buildUrl(endpoint, "test"))
                            }
                        },
                        enabled = endpointError == null,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        RetroText(
                            text = "TEST",
                            style = TextStyle(fontFamily = Vt323, fontSize = 22.sp)
                        )
                    }
                    RetroButton(
                        onClick = {
                            if (valid) {
                                onSave(
                                    Provider(
                                        id = existing?.id ?: UUID.randomUUID().toString(),
                                        name = trimmedName,
                                        endpoint = endpoint.trim()
                                    )
                                )
                                onDismiss()
                            }
                        },
                        enabled = valid,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        RetroText(
                            text = "SAVE",
                            style = TextStyle(fontFamily = Vt323, fontSize = 22.sp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                RetroButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    RetroText(
                        text = "CANCEL",
                        style = TextStyle(fontFamily = Vt323, fontSize = 22.sp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FormError(text: String) {
    RetroText(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = TextStyle(fontFamily = Vt323, fontSize = 18.sp),
        color = LocalRetroColors.current.ink
    )
}
