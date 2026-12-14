package com.dumpphone.launcher.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.dumpphone.launcher.data.AppEntry
import com.dumpphone.launcher.ui.components.AppIcon
import com.dumpphone.launcher.ui.components.DialogAction
import com.dumpphone.launcher.ui.components.RetroDialog
import com.dumpphone.launcher.ui.components.RetroText
import com.dumpphone.launcher.ui.theme.LocalRetroColors
import com.dumpphone.launcher.ui.theme.Vt323
import com.dumpphone.launcher.ui.theme.dashedBorder
import com.dumpphone.launcher.ui.theme.retroSurface
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun EssentialGrid(
    entries: List<AppEntry?>,
    onLaunch: (AppEntry) -> Unit,
                  onRemove: (AppEntry) -> Unit,
                  onMove: (Int, Int) -> Unit,
                  onDragActiveChange: (Boolean) -> Unit,
                  modifier: Modifier = Modifier
) {
    val colors = LocalRetroColors.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var draggingSlot by remember { mutableStateOf<Int?>(null) }
    var dragTotal by remember { mutableStateOf(Offset.Zero) }
    var hoverSlot by remember { mutableStateOf<Int?>(null) }
    var removeTarget by remember { mutableStateOf<AppEntry?>(null) }

    val currentRemoveTarget = removeTarget
    if (currentRemoveTarget != null) {
        RetroDialog(
            title = "REMOVE APP",
            message = currentRemoveTarget.label.uppercase(Locale.getDefault()),
                    onDismiss = { removeTarget = null },
                    actions = listOf(
                        DialogAction("REMOVE") { onRemove(currentRemoveTarget) }
                    )
        )
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val cellWidth = maxWidth / 4
        val tileSize = minOf(75.dp, cellWidth - 10.dp)
        val labelHeight = 30.dp
        val rowHeight = tileSize + 4.dp + labelHeight
        val cellWidthPx = with(density) { cellWidth.toPx() }
        val rowHeightPx = with(density) { rowHeight.toPx() }

        Box(
            modifier = Modifier
            .fillMaxWidth()
            .height(rowHeight * 2f)
        ) {
            val hover = hoverSlot
            if (hover != null) {
                val hoverColumn = hover % 4
                val hoverRow = if (hover < 4) 1 else 0
                val hoverLeft = cellWidth * hoverColumn.toFloat() + (cellWidth - tileSize) / 2
                val hoverTop = rowHeight * hoverRow.toFloat()
                Box(
                    modifier = Modifier
                    .offset(x = hoverLeft, y = hoverTop)
                    .size(tileSize)
                    .zIndex(2f)
                    .dashedBorder(colors.ink)
                )
            }

            for (slot in 0..7) {
                val entry = entries.getOrNull(slot) ?: continue
                val column = slot % 4
                val visualRow = if (slot < 4) 1 else 0
                val left = cellWidth * column.toFloat() + (cellWidth - tileSize) / 2
                val top = rowHeight * visualRow.toFloat()

                fun slotFor(total: Offset): Int? {
                    val startColumn = slot % 4
                    val startRow = if (slot < 4) 1 else 0
                    val targetColumn = startColumn + (total.x / cellWidthPx).roundToInt()
                    val targetRow = startRow + (total.y / rowHeightPx).roundToInt()
                    return if (targetColumn in 0..3 && targetRow in 0..1) {
                        if (targetRow == 1) targetColumn else 4 + targetColumn
                    } else {
                        null
                    }
                }

                GridTile(
                    entry = entry,
                    slot = slot,
                    dragging = draggingSlot == slot,
                    // Lambda: read only in the graphicsLayer block (no recomposition per move).
                    dragOffset = { if (draggingSlot == slot) dragTotal else Offset.Zero },
                         modifiers = Modifier
                         .offset(x = left, y = top)
                         .width(tileSize)
                         .zIndex(if (draggingSlot == slot) 1f else 0f),
                         tileSize = tileSize,
                         cellWidthPx = cellWidthPx,
                         rowHeightPx = rowHeightPx,
                         onTap = { onLaunch(entry) },
                         onLift = {
                             draggingSlot = slot
                             dragTotal = Offset.Zero
                             hoverSlot = slot
                             haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                             onDragActiveChange(true)
                         },
                         onDrag = { total ->
                             dragTotal = total
                             val target = slotFor(total)
                             if (target != hoverSlot) hoverSlot = target
                         },
                         onEnd = { total ->
                             val target = slotFor(total)
                             val moved = total.getDistance() > 8f
                             draggingSlot = null
                             dragTotal = Offset.Zero
                             hoverSlot = null
                             onDragActiveChange(false)
                             if (!moved) {
                                 removeTarget = entry
                             } else if (target != null && target != slot) {
                                 onMove(slot, target)
                             }
                         }
                )
            }
        }
    }
}

@Composable
private fun GridTile(
    entry: AppEntry,
    slot: Int,
    dragging: Boolean,
    dragOffset: () -> Offset,
                     modifiers: Modifier,
                     tileSize: Dp,
                     cellWidthPx: Float,
                     rowHeightPx: Float,
                     onTap: () -> Unit,
                     onLift: () -> Unit,
                     onDrag: (Offset) -> Unit,
                     onEnd: (Offset) -> Unit
) {
    val colors = LocalRetroColors.current
    var pressed by remember(entry.packageName) { mutableStateOf(false) }

    // Keep the gesture coroutine pointing at the latest callbacks without restarting it.
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLift by rememberUpdatedState(onLift)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnEnd by rememberUpdatedState(onEnd)

    val liftScale by animateFloatAsState(
        targetValue = if (dragging) 1.1f else 1f,
                                         animationSpec = tween(durationMillis = 90),
                                         label = "liftScale"
    )

    Column(
        modifier = modifiers
        // Gesture FIRST: touch coordinates stay in the stationary (untransformed) space.
        .pointerInput(entry.packageName, slot, cellWidthPx, rowHeightPx) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                pressed = true
                var endedByUp = false
                var endedByMove = false

                val completedEarly = withTimeoutOrNull(300L) {
                    var early = false
                    while (!early) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            endedByMove = true
                            early = true
                        } else if (!change.pressed) {
                            endedByUp = true
                            early = true
                        } else if ((change.position - down.position).getDistance() >
                            viewConfiguration.touchSlop
                        ) {
                            endedByMove = true
                            early = true
                        }
                    }
                    true
                }
                val timedOut = completedEarly == null

                if (timedOut) {
                    pressed = false
                    currentOnLift()
                    var total = Offset.Zero
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        // Absolute offset from the touch-down point: no accumulated drift.
                        total = change.position - down.position
                        currentOnDrag(total)
                        if (!change.pressed) break
                        change.consume()
                    }
                    currentOnEnd(total)
                } else {
                    pressed = false
                    if (endedByUp && !endedByMove) {
                        currentOnTap()
                    }
                }
            }
        }
        .graphicsLayer {
            val offset = dragOffset()
            translationX = offset.x
            translationY = offset.y
        }
        .semantics {
            role = Role.Button
            onClick(label = "Open") {
                currentOnTap()
                true
            }
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
            .size(tileSize)
            .graphicsLayer {
                scaleX = liftScale
                scaleY = liftScale
            }
            .retroSurface(
                ink = colors.ink,
                bg = colors.bg,
                pressed = pressed && !dragging,
                shadowSize = if (dragging) 6.dp else 3.dp
            ),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(entry = entry, size = 44.dp)
        }
        Spacer(Modifier.height(4.dp))
        RetroText(
            text = entry.label.take(8).uppercase(Locale.getDefault()),
                  modifier = Modifier.fillMaxWidth(),
                  style = TextStyle(fontFamily = Vt323, fontSize = 22.sp, letterSpacing = 1.sp),
                  color = colors.ink,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  textAlign = TextAlign.Center
        )
    }
}
