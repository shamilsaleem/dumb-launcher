package com.dumpphone.launcher.ui.apps

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dumpphone.launcher.data.AppEntry
import com.dumpphone.launcher.data.HandIcons
import com.dumpphone.launcher.data.LauncherState
import com.dumpphone.launcher.data.PixelMask
import com.dumpphone.launcher.data.isEssentialIn
import com.dumpphone.launcher.ui.components.AppIcon
import com.dumpphone.launcher.ui.components.DialogAction
import com.dumpphone.launcher.ui.components.PixelMaskIcon
import com.dumpphone.launcher.ui.components.RetroButton
import com.dumpphone.launcher.ui.components.RetroDialog
import com.dumpphone.launcher.ui.components.RetroText
import com.dumpphone.launcher.ui.components.RetroTextField
import com.dumpphone.launcher.ui.theme.LocalRetroColors
import com.dumpphone.launcher.ui.theme.PixelFont
import com.dumpphone.launcher.ui.theme.Vt323
import java.util.Locale

private data class AppGroup(val letter: Char, val apps: List<AppEntry>)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AllAppsScreen(
    state: LauncherState,
    apps: List<AppEntry>,
    alwaysUnlocked: Set<String>,
    onAppClick: (AppEntry) -> Unit,
    onAddEssential: (AppEntry) -> Unit,
    onRemoveEssential: (AppEntry) -> Unit,
    onOpenAppInfo: (AppEntry) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRetroColors.current
    val listState = rememberLazyListState()
    val groups = remember(apps) { groupApps(apps) }
    val essentialSlots = state.essentials.slots
    val searchEnabled = state.settings.allAppsSearch

    var expandedLetter by remember { mutableStateOf<Char?>(null) }
    var query by remember { mutableStateOf("") }
    var menuTarget by remember { mutableStateOf<AppEntry?>(null) }

    LaunchedEffect(searchEnabled) {
        if (!searchEnabled) query = ""
    }

    val filteredApps = remember(apps, query) {
        val needle = query.trim().lowercase(Locale.ROOT)
        if (needle.isEmpty()) {
            emptyList()
        } else {
            apps.filter {
                it.label.lowercase(Locale.ROOT).contains(needle) ||
                    it.packageName.lowercase(Locale.ROOT).contains(needle)
            }
        }
    }

    val currentMenuTarget = menuTarget
    if (currentMenuTarget != null) {
        val onGrid = currentMenuTarget.isEssentialIn(essentialSlots)
        val actions = buildList {
            if (onGrid) {
                add(DialogAction("REMOVE FROM ESSENTIALS") { onRemoveEssential(currentMenuTarget) })
            } else {
                add(DialogAction("ADD TO ESSENTIALS") { onAddEssential(currentMenuTarget) })
            }
            add(DialogAction("APP INFO") { onOpenAppInfo(currentMenuTarget) })
        }
        RetroDialog(
            title = dialogTitle(currentMenuTarget),
            onDismiss = { menuTarget = null },
            actions = actions
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "header") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 10.dp)
                ) {
                    RetroText(
                        text = "ALL APPS",
                        style = TextStyle(fontFamily = PixelFont, fontSize = 12.sp),
                        color = colors.ink
                    )
                }
            }

            if (searchEnabled) {
                item(key = "search") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp)
                    ) {
                        RetroTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            placeholder = "SEARCH APPS",
                            textStyle = TextStyle(fontFamily = Vt323, fontSize = 22.sp)
                        )
                    }
                }
            }

            if (query.isNotBlank()) {
                item(key = "results-header") {
                    SectionLabel("RESULTS")
                }
                items(filteredApps, key = { it.key }) { app ->
                    AppRow(
                        entry = app,
                        essential = app.isEssentialIn(essentialSlots) ||
                            app.packageName in alwaysUnlocked,
                        onClick = { onAppClick(app) },
                        onLongClick = { menuTarget = app }
                    )
                }
                if (filteredApps.isEmpty()) {
                    item(key = "no-results") {
                        EmptyRow("NO APPS")
                    }
                }
            } else {
                groups.forEach { group ->
                    item(key = "letter-${group.letter}") {
                        LetterRow(
                            letter = group.letter,
                            expanded = expandedLetter == group.letter,
                            onClick = {
                                expandedLetter = if (expandedLetter == group.letter) {
                                    null
                                } else {
                                    group.letter
                                }
                            }
                        )
                    }
                    if (expandedLetter == group.letter) {
                        items(group.apps, key = { it.key }) { app ->
                            AppRow(
                                entry = app,
                                essential = app.isEssentialIn(essentialSlots) ||
                                    app.packageName in alwaysUnlocked,
                                onClick = { onAppClick(app) },
                                onLongClick = { menuTarget = app }
                            )
                        }
                    }
                }
                if (groups.isEmpty()) {
                    item(key = "empty") {
                        EmptyRow("NO APPS")
                    }
                }
            }

            item(key = "divider") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                        .height(2.dp)
                        .background(colors.ink.copy(alpha = 0.35f))
                )
            }

            item(key = "settings") {
                SpecialRow(
                    mask = HandIcons.gear,
                    label = "LAUNCHER SETTINGS",
                    onClick = onOpenSettings
                )
            }

            item(key = "about") {
                RetroButton(
                    onClick = onOpenAbout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                        .height(46.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    RetroText(
                        text = "ABOUT",
                        style = TextStyle(fontFamily = Vt323, fontSize = 24.sp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppRow(
    entry: AppEntry,
    essential: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = LocalRetroColors.current
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(start = 30.dp)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        AppIcon(entry = entry, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        RetroText(
            text = entry.label,
            modifier = Modifier.weight(1f),
            style = TextStyle(fontFamily = Vt323, fontSize = 26.sp),
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (entry.isWorkProfile) {
            Spacer(Modifier.width(6.dp))
            RetroText(
                text = "WORK",
                style = TextStyle(fontFamily = PixelFont, fontSize = 7.sp),
                color = colors.ink.copy(alpha = 0.7f),
                maxLines = 1
            )
        }
        Spacer(Modifier.width(8.dp))
        PixelMaskIcon(
            mask = if (essential) HandIcons.star else HandIcons.lock,
            tint = colors.ink,
            size = 18.dp,
            contentDescription = if (essential) "Essential" else "Locked"
        )
    }
}

@Composable
private fun LetterRow(
    letter: Char,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalRetroColors.current
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RetroText(
            text = letter.toString(),
            style = TextStyle(fontFamily = PixelFont, fontSize = 16.sp),
            color = colors.ink
        )
        Spacer(Modifier.weight(1f))
        RetroText(
            text = if (expanded) "v" else ">",
            style = TextStyle(fontFamily = Vt323, fontSize = 28.sp),
            color = colors.ink
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .height(2.dp)
            .background(colors.ink.copy(alpha = 0.15f))
    )
}

@Composable
private fun SpecialRow(
    mask: PixelMask,
    label: String,
    onClick: () -> Unit
) {
    val colors = LocalRetroColors.current
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PixelMaskIcon(
            mask = mask,
            tint = colors.ink,
            size = 26.dp
        )
        Spacer(Modifier.width(14.dp))
        RetroText(
            text = label,
            modifier = Modifier.weight(1f),
            style = TextStyle(fontFamily = Vt323, fontSize = 26.sp),
            color = colors.ink,
            maxLines = 1
        )
        RetroText(
            text = ">",
            style = TextStyle(fontFamily = Vt323, fontSize = 28.sp),
            color = colors.ink
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    val colors = LocalRetroColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        RetroText(
            text = text,
            style = TextStyle(fontFamily = PixelFont, fontSize = 9.sp),
            color = colors.ink
        )
    }
}

@Composable
private fun EmptyRow(text: String) {
    val colors = LocalRetroColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp)
    ) {
        RetroText(
            text = text,
            style = TextStyle(fontFamily = PixelFont, fontSize = 10.sp),
            color = colors.ink
        )
    }
}

private fun dialogTitle(entry: AppEntry): String {
    val label = entry.label.uppercase(Locale.getDefault())
    return if (entry.isWorkProfile) "$label (WORK)" else label
}

private fun groupApps(apps: List<AppEntry>): List<AppGroup> {
    val sorted = apps.sortedWith(
        compareBy<AppEntry>(
            { if (bucketOf(it.label) == '#') 0 else 1 },
            { bucketOf(it.label) },
            { sortKey(it.label) },
            { it.label.lowercase(Locale.ROOT) },
            { it.userSerial ?: Long.MIN_VALUE }
        )
    )

    val groups = LinkedHashMap<Char, MutableList<AppEntry>>()
    for (app in sorted) {
        val letter = bucketOf(app.label)
        groups.getOrPut(letter) { mutableListOf() }.add(app)
    }
    return groups.map { (letter, list) -> AppGroup(letter, list) }
}

private fun bucketOf(label: String): Char {
    val first = label.dropWhile { !it.isLetterOrDigit() }.firstOrNull() ?: return '#'
    return if (first.isLetter()) first.uppercaseChar() else '#'
}

private fun sortKey(label: String): String =
    label.dropWhile { !it.isLetterOrDigit() }.lowercase(Locale.ROOT)
