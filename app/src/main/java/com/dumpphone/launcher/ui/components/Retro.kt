package com.dumpphone.launcher.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dumpphone.launcher.data.AppEntry
import com.dumpphone.launcher.data.IconLoader
import com.dumpphone.launcher.data.PixelMask
import com.dumpphone.launcher.ui.theme.LocalRetroColors
import com.dumpphone.launcher.ui.theme.PixelFont
import com.dumpphone.launcher.ui.theme.Vt323
import com.dumpphone.launcher.ui.theme.retroPanel
import com.dumpphone.launcher.ui.theme.retroSurface
import kotlin.math.floor

@Composable
fun RetroText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle(fontFamily = Vt323, fontSize = 22.sp),
    color: Color = LocalRetroColors.current.ink,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    textAlign: TextAlign? = null
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(
            color = color,
            textAlign = textAlign ?: style.textAlign
        ),
        maxLines = maxLines,
        overflow = overflow,
        softWrap = softWrap
    )
}

@Composable
fun RetroButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalRetroColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val isPressed = pressed && enabled

    Box(
        modifier = modifier
            .retroSurface(
                ink = colors.ink,
                bg = colors.bg,
                pressed = isPressed,
                enabled = enabled
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
fun PixelMaskIcon(
    mask: PixelMask,
    tint: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val descriptionModifier = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Canvas(modifier = modifier.size(size).then(descriptionModifier)) {
        val cellSize = this.size.minDimension / maxOf(mask.width, mask.height)
        for (y in 0 until mask.height) {
            for (x in 0 until mask.width) {
                if (!mask[x, y]) continue
                val left = floor(x * cellSize)
                val top = floor(y * cellSize)
                val right = floor((x + 1) * cellSize)
                val bottom = floor((y + 1) * cellSize)
                drawRect(
                    color = tint,
                    topLeft = Offset(left, top),
                    size = Size(right - left, bottom - top)
                )
            }
        }
    }
}

@Composable
fun AppIcon(entry: AppEntry, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var mask by remember(entry) { mutableStateOf<PixelMask?>(null) }
    LaunchedEffect(entry) {
        mask = IconLoader.loadMask(context, entry)
    }
    val ink = LocalRetroColors.current.ink
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        val loaded = mask
        if (loaded != null) {
            PixelMaskIcon(loaded, ink, size)
        } else {
            RetroText(
                text = entry.label.firstOrNull()?.uppercase() ?: "?",
                style = TextStyle(
                    fontFamily = Vt323,
                    fontSize = (size.value * 0.72f).sp,
                    fontWeight = FontWeight.Normal
                ),
                color = ink,
                maxLines = 1
            )
        }
    }
}

@Composable
fun RetroTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    textStyle: TextStyle = TextStyle(fontFamily = Vt323, fontSize = 24.sp),
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    val colors = LocalRetroColors.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .retroSurface(colors.ink, colors.bg, enabled = enabled)
            .padding(contentPadding),
        enabled = enabled,
        singleLine = singleLine,
        textStyle = textStyle.copy(color = colors.ink),
        cursorBrush = SolidColor(colors.ink),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        decorationBox = { innerTextField ->
            Box {
                if (value.isEmpty()) {
                    RetroText(
                        text = placeholder,
                        style = textStyle,
                        color = colors.ink,
                        maxLines = 1
                    )
                }
                innerTextField()
            }
        }
    )
}

data class DialogAction(val label: String, val onClick: () -> Unit)

@Composable
fun RetroDialog(
    title: String,
    onDismiss: () -> Unit,
    actions: List<DialogAction>,
    message: String? = null
) {
    BackHandler(onBack = onDismiss)
    val colors = LocalRetroColors.current
    val dimInteraction = remember { MutableInteractionSource() }
    val panelInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.ink.copy(alpha = 0.4f))
            .clickable(
                interactionSource = dimInteraction,
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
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
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RetroText(
                    text = title,
                    style = TextStyle(fontFamily = PixelFont, fontSize = 11.sp),
                    textAlign = TextAlign.Center
                )
                if (!message.isNullOrBlank()) {
                    RetroText(
                        text = message,
                        style = TextStyle(fontFamily = Vt323, fontSize = 20.sp),
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(4.dp))
                actions.forEach { action ->
                    RetroButton(
                        onClick = {
                            onDismiss()
                            action.onClick()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        RetroText(
                            text = action.label,
                            style = TextStyle(fontFamily = Vt323, fontSize = 22.sp),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                RetroButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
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
