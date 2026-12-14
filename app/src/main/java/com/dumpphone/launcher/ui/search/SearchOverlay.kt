package com.dumpphone.launcher.ui.search

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dumpphone.launcher.data.HandIcons
import com.dumpphone.launcher.data.Provider
import com.dumpphone.launcher.data.UrlBuilder
import com.dumpphone.launcher.ui.components.PixelMaskIcon
import com.dumpphone.launcher.ui.components.RetroText
import com.dumpphone.launcher.ui.components.RetroTextField
import com.dumpphone.launcher.ui.theme.LocalRetroColors
import com.dumpphone.launcher.ui.theme.SteppedEasing
import com.dumpphone.launcher.ui.theme.Vt323
import com.dumpphone.launcher.ui.theme.retroSurface
import kotlinx.coroutines.delay

@Composable
fun SearchOverlay(
    searchProvider: Provider?,
    aiProvider: Provider?,
    onOpenSettings: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onClosed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRetroColors.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val dimInteraction = remember { MutableInteractionSource() }

    var query by remember { mutableStateOf("") }
    var entered by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }

    val progress by animateFloatAsState(
        targetValue = if (entered && !closing) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = SteppedEasing(12)),
        label = "search-progress"
    )

    val close = {
        if (!closing) {
            closing = true
            keyboard?.hide()
        }
    }

    BackHandler { close() }

    LaunchedEffect(Unit) {
        entered = true
        delay(60L)
        focusRequester.requestFocus()
        keyboard?.show()
    }

    LaunchedEffect(closing) {
        if (closing) {
            delay(240L)
            onClosed()
        }
    }

    val performSearch = {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty() && searchProvider != null) {
            onOpenUrl(UrlBuilder.buildUrl(searchProvider.endpoint, trimmed))
            close()
        }
    }

    val performAi = {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty() && aiProvider != null) {
            onOpenUrl(UrlBuilder.buildUrl(aiProvider.endpoint, trimmed))
            close()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        val dimColor = if (Build.VERSION.SDK_INT >= 31) {
            colors.ink.copy(alpha = 0.25f * progress)
        } else {
            colors.bg.copy(alpha = 0.6f * progress)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(dimColor)
                .clickable(
                    interactionSource = dimInteraction,
                    indication = null,
                    onClick = close
                )
        )

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val barHeight = 52.dp
            val finalTop = (maxHeight - barHeight) / 2
            val startTop = maxHeight - barHeight - 12.dp
            val top = startTop + (finalTop - startTop) * progress
            val buttonsAlpha = ((progress - 0.55f) / 0.45f).coerceIn(0f, 1f)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .offset(y = top)
                    .pointerInput(Unit) { detectTapGestures { } },
                verticalAlignment = Alignment.Top
            ) {
                RetroTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .weight(1f)
                        .height(barHeight)
                        .focusRequester(focusRequester),
                    placeholder = "SEARCH...",
                    textStyle = TextStyle(fontFamily = Vt323, fontSize = 24.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { performSearch() })
                )

                if (buttonsAlpha > 0f) {
                    Spacer(Modifier.width(8.dp))
                    ProviderAction(
                        visuallyEnabled = searchProvider != null && query.isNotBlank(),
                        caption = searchProvider?.name?.take(8) ?: "SET UP",
                        alpha = buttonsAlpha,
                        onClick = {
                            if (searchProvider == null) {
                                close()
                                onOpenSettings()
                            } else {
                                performSearch()
                            }
                        }
                    ) {
                        PixelMaskIcon(
                            mask = HandIcons.magnifier,
                            tint = colors.ink,
                            size = 26.dp,
                            contentDescription = "Search"
                        )
                    }

                    Spacer(Modifier.width(8.dp))
                    ProviderAction(
                        visuallyEnabled = aiProvider != null && query.isNotBlank(),
                        caption = aiProvider?.name?.take(8) ?: "SET UP",
                        alpha = buttonsAlpha,
                        onClick = {
                            if (aiProvider == null) {
                                close()
                                onOpenSettings()
                            } else {
                                performAi()
                            }
                        }
                    ) {
                        RetroText(
                            text = "Ai",
                            style = TextStyle(fontFamily = Vt323, fontSize = 30.sp),
                            color = colors.ink,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderAction(
    visuallyEnabled: Boolean,
    caption: String,
    alpha: Float,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalRetroColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Column(
        modifier = Modifier
            .width(52.dp)
            .graphicsLayer { this.alpha = alpha },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .retroSurface(
                    ink = colors.ink,
                    bg = colors.bg,
                    pressed = pressed && visuallyEnabled,
                    enabled = visuallyEnabled
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
        Spacer(Modifier.height(4.dp))
        RetroText(
            text = caption,
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(fontFamily = Vt323, fontSize = 16.sp),
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
