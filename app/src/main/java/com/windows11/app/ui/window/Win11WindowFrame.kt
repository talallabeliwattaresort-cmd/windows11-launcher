package com.windows11.app.ui.window

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import com.windows11.app.model.SnapRegion
import com.windows11.app.model.WinWindow
import com.windows11.app.theme.LocalWin11Colors
import com.windows11.app.ui.components.BuiltInAppIcon
import com.windows11.app.ui.components.Win11CloseGlyph
import com.windows11.app.ui.components.Win11MaximizeGlyph
import com.windows11.app.ui.components.Win11MinimizeGlyph
import com.windows11.app.ui.components.Win11RestoreGlyph
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Win11WindowFrame(
    window: WinWindow,
    isActive: Boolean,
    workspaceWidthDp: Float,
    workspaceHeightDp: Float,
    snapEnabled: Boolean,
    snapBarEnabled: Boolean,
    externalSnapPopupOpen: Boolean,
    onDismissExternalSnapPopup: () -> Unit,
    onFocus: () -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    onSnap: (SnapRegion) -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    onSnapPreviewChange: (SnapRegion) -> Unit,
    onTopSnapBarChange: (Boolean, String?) -> Unit,
    onTitleBarShake: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalWin11Colors.current
    val density = LocalDensity.current
    var localSnapPopup by remember { mutableStateOf(false) }
    val showSnapPopup = localSnapPopup || externalSnapPopupOpen

    val cornerRadius = if (window.isMaximized || window.snapRegion != SnapRegion.NONE) 0.dp else 8.dp
    val borderColor = if (isActive) colors.windowBorderActive else colors.windowBorderInactive
    val titleBg = if (isActive) colors.windowTitleBarActive else colors.windowTitleBarInactive

    Surface(
        modifier = Modifier
            .zIndex(window.zIndex.toFloat())
            .offset {
                IntOffset(
                    with(density) { window.xDp.dp.roundToPx() },
                    with(density) { window.yDp.dp.roundToPx() }
                )
            }
            .width(window.widthDp.dp)
            .height(window.heightDp.dp)
            .shadow(
                elevation = if (window.isMaximized) 0.dp else if (isActive) 20.dp else 8.dp,
                shape = RoundedCornerShape(cornerRadius),
                clip = false
            )
            .clip(RoundedCornerShape(cornerRadius))
            .border(1.dp, borderColor, RoundedCornerShape(cornerRadius))
            .pointerInput(window.id) {
                detectTapGestures(onPress = { onFocus() })
            },
        color = colors.windowBg,
        shape = RoundedCornerShape(cornerRadius)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Genuine Windows 11 32dp Title Bar with Edge/Corner Snap, Top Snap Bar trigger, and Title Bar Shake
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .background(titleBg)
                        .pointerInput(window.id, workspaceWidthDp, workspaceHeightDp) {
                            detectTapGestures(
                                onTap = { onFocus() },
                                onDoubleTap = { onToggleMaximize() }
                            )
                        }
                        .pointerInput(window.id, workspaceWidthDp, workspaceHeightDp, snapEnabled, snapBarEnabled) {
                            var currentSnapCandidate = SnapRegion.NONE
                            var lastDir = 0
                            var reversals = 0
                            var lastReversalTime = 0L

                            detectDragGestures(
                                onDragStart = {
                                    onFocus()
                                    lastDir = 0
                                    reversals = 0
                                    lastReversalTime = System.currentTimeMillis()
                                },
                                onDragEnd = {
                                    if (snapEnabled && currentSnapCandidate != SnapRegion.NONE) {
                                        onSnap(currentSnapCandidate)
                                    }
                                    currentSnapCandidate = SnapRegion.NONE
                                    onSnapPreviewChange(SnapRegion.NONE)
                                },
                                onDragCancel = {
                                    currentSnapCandidate = SnapRegion.NONE
                                    onSnapPreviewChange(SnapRegion.NONE)
                                    onTopSnapBarChange(false, null)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dxDp = with(density) { dragAmount.x.toDp().value }
                                    val dyDp = with(density) { dragAmount.y.toDp().value }
                                    onMove(dxDp, dyDp)

                                    // Detect Windows 11 Title Bar Window Shake (Aero Shake)
                                    if (abs(dxDp) > 8f) {
                                        val dir = if (dxDp > 0) 1 else -1
                                        val now = System.currentTimeMillis()
                                        if (lastDir != 0 && dir != lastDir) {
                                            if (now - lastReversalTime < 450L) {
                                                reversals++
                                                if (reversals >= 3) {
                                                    reversals = 0
                                                    onTitleBarShake()
                                                }
                                            } else {
                                                reversals = 1
                                            }
                                            lastReversalTime = now
                                        }
                                        lastDir = dir
                                    }

                                    if (!snapEnabled) return@detectDragGestures

                                    val pointerX = window.xDp + with(density) { change.position.x.toDp().value }
                                    val pointerY = window.yDp + with(density) { change.position.y.toDp().value }

                                    // Reveal Top Snap Bar when dragging near the top center of screen!
                                    val nearTopCenter = pointerY <= 44f && pointerX > workspaceWidthDp * 0.22f && pointerX < workspaceWidthDp * 0.78f
                                    if (snapBarEnabled && nearTopCenter) {
                                        onTopSnapBarChange(true, window.id)
                                    }

                                    // 4-Corner + Left/Right Side + Top Edge Aero Snap zones
                                    val cornerMargin = 72f
                                    val edgeMargin = 24f
                                    val nextCandidate = when {
                                        pointerX <= edgeMargin && pointerY <= cornerMargin -> SnapRegion.TOP_LEFT
                                        pointerX <= edgeMargin && pointerY >= workspaceHeightDp - cornerMargin -> SnapRegion.BOTTOM_LEFT
                                        pointerX >= workspaceWidthDp - edgeMargin && pointerY <= cornerMargin -> SnapRegion.TOP_RIGHT
                                        pointerX >= workspaceWidthDp - edgeMargin && pointerY >= workspaceHeightDp - cornerMargin -> SnapRegion.BOTTOM_RIGHT
                                        pointerX <= edgeMargin -> SnapRegion.LEFT_HALF
                                        pointerX >= workspaceWidthDp - edgeMargin -> SnapRegion.RIGHT_HALF
                                        pointerY <= 10f && !nearTopCenter -> SnapRegion.MAXIMIZED
                                        else -> SnapRegion.NONE
                                    }
                                    if (nextCandidate != currentSnapCandidate) {
                                        currentSnapCandidate = nextCandidate
                                        onSnapPreviewChange(nextCandidate)
                                    }
                                }
                            )
                        }
                        .padding(start = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BuiltInAppIcon(appId = window.appId, size = 16.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = window.title,
                        color = if (isActive) colors.textPrimary else colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    // Minimize (mouse hover highlight)
                    var minHovered by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .size(width = 46.dp, height = 32.dp)
                            .background(if (minHovered) colors.surfaceHover else Color.Transparent)
                            .pointerInput(window.id) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        if (ev.type == PointerEventType.Enter) minHovered = true
                                        else if (ev.type == PointerEventType.Exit) minHovered = false
                                    }
                                }
                            }
                            .clickable { onMinimize() },
                        contentAlignment = Alignment.Center
                    ) {
                        Win11MinimizeGlyph(tint = colors.textPrimary)
                    }

                    // Maximize / Restore (mouse hover OR long-press OR Win+Z opens 6-Preset Snap Layouts!)
                    var maxHovered by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .size(width = 46.dp, height = 32.dp)
                            .background(if (maxHovered) colors.surfaceHover else Color.Transparent)
                            .pointerInput(window.id, snapEnabled) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        if (ev.type == PointerEventType.Enter) {
                                            maxHovered = true
                                            if (snapEnabled) localSnapPopup = true
                                        } else if (ev.type == PointerEventType.Exit) {
                                            maxHovered = false
                                        }
                                    }
                                }
                            }
                            .combinedClickable(
                                onClick = {
                                    localSnapPopup = false
                                    onDismissExternalSnapPopup()
                                    onToggleMaximize()
                                },
                                onLongClick = {
                                    if (snapEnabled) {
                                        onFocus()
                                        localSnapPopup = true
                                    }
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (window.isMaximized) {
                            Win11RestoreGlyph(tint = colors.textPrimary)
                        } else {
                            Win11MaximizeGlyph(tint = colors.textPrimary)
                        }
                    }

                    // Close (authentic Windows 11 bright red #C42B1C on mouse hover OR press!)
                    var closeHovered by remember { mutableStateOf(false) }
                    val closeInteraction = remember { MutableInteractionSource() }
                    val closePressed by closeInteraction.collectIsPressedAsState()
                    val closeActive = closeHovered || closePressed
                    Box(
                        modifier = Modifier
                            .size(width = 46.dp, height = 32.dp)
                            .background(if (closeActive) Color(0xFFC42B1C) else Color.Transparent)
                            .pointerInput(window.id) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        if (ev.type == PointerEventType.Enter) closeHovered = true
                                        else if (ev.type == PointerEventType.Exit) closeHovered = false
                                    }
                                }
                            }
                            .clickable(
                                interactionSource = closeInteraction,
                                indication = null
                            ) { onClose() },
                        contentAlignment = Alignment.Center
                    ) {
                        Win11CloseGlyph(tint = if (closeActive) Color.White else colors.textPrimary)
                    }
                }

                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.divider))

                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    content()
                }
            }

            // Pure in-window 6-Preset Snap Layouts Panel (NO Android PopupWindow, so system bars NEVER flash!)
            if (showSnapPopup) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 34.dp, end = 6.dp)
                        .zIndex(50f),
                    shape = RoundedCornerShape(8.dp),
                    color = colors.flyoutBg,
                    border = BorderStroke(1.dp, colors.flyoutBorder),
                    shadowElevation = 18.dp
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SnapLayoutHalfCard { localSnapPopup = false; onDismissExternalSnapPopup(); onSnap(it) }
                            SnapLayoutWideLeftCard { localSnapPopup = false; onDismissExternalSnapPopup(); onSnap(it) }
                            SnapLayoutThreeColsCard { localSnapPopup = false; onDismissExternalSnapPopup(); onSnap(it) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SnapLayoutLeftPlusTwoRightCard { localSnapPopup = false; onDismissExternalSnapPopup(); onSnap(it) }
                            SnapLayoutFourQuadsCard { localSnapPopup = false; onDismissExternalSnapPopup(); onSnap(it) }
                            SnapLayoutMaximizeCard { localSnapPopup = false; onDismissExternalSnapPopup(); onSnap(it) }
                        }
                        Text(
                            text = "Close Snap Layouts",
                            color = colors.textSecondary,
                            fontSize = 10.sp,
                            modifier = Modifier
                                .align(Alignment.End)
                                .clickable {
                                    localSnapPopup = false
                                    onDismissExternalSnapPopup()
                                }
                        )
                    }
                }
            }

            // Bottom-Right Corner Resize Handle
            if (!window.isMaximized) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                        .pointerInput(window.id) {
                            detectDragGestures(
                                onDragStart = { onFocus() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dw = with(density) { dragAmount.x.toDp().value }
                                    val dh = with(density) { dragAmount.y.toDp().value }
                                    onResize(dw, dh)
                                }
                            )
                        }
                )
            }
        }
    }
}

/**
 * Full 6-Preset Windows 11 Snap Layouts Flyout (Maximize Hover / Long-Press / Win+Z).
 */
@Composable
private fun SnapLayoutsPopup(
    onDismiss: () -> Unit,
    onSelect: (SnapRegion) -> Unit
) {
    val colors = LocalWin11Colors.current
    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, 74),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = colors.flyoutBg,
            border = BorderStroke(1.dp, colors.flyoutBorder),
            shadowElevation = 18.dp
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SnapLayoutHalfCard(onSelect)
                    SnapLayoutWideLeftCard(onSelect)
                    SnapLayoutThreeColsCard(onSelect)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SnapLayoutLeftPlusTwoRightCard(onSelect)
                    SnapLayoutFourQuadsCard(onSelect)
                    SnapLayoutMaximizeCard(onSelect)
                }
            }
        }
    }
}

/**
 * Authentic Windows 11 Top-Edge Snap Bar: slides down from top center when dragging a window upward!
 */
@Composable
fun Win11TopSnapBar(
    onSelectRegion: (SnapRegion) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWin11Colors.current
    Surface(
        modifier = modifier.zIndex(9995f),
        shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp),
        color = colors.flyoutBg,
        border = BorderStroke(1.dp, colors.flyoutBorder),
        shadowElevation = 22.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SnapLayoutHalfCard(onSelectRegion)
                SnapLayoutWideLeftCard(onSelectRegion)
                SnapLayoutThreeColsCard(onSelectRegion)
                SnapLayoutLeftPlusTwoRightCard(onSelectRegion)
                SnapLayoutFourQuadsCard(onSelectRegion)
                SnapLayoutMaximizeCard(onSelectRegion)
            }
            Text(
                text = "Tap a Snap Layout zone to position window  •  Tap here to hide",
                color = colors.textSecondary,
                fontSize = 10.sp,
                modifier = Modifier.clickable { onDismiss() }
            )
        }
    }
}

/**
 * Authentic Windows 11 Snap Assist: fills the remaining companion zone with clickable open-window thumbnails!
 */
@Composable
fun Win11SnapAssistOverlay(
    targetRegion: SnapRegion,
    candidateWindows: List<WinWindow>,
    workspaceWidthDp: Float,
    workspaceHeightDp: Float,
    onPickWindow: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWin11Colors.current
    val density = LocalDensity.current
    val (x, y, w, h) = regionRect(targetRegion, workspaceWidthDp, workspaceHeightDp, pad = 10f)

    Surface(
        modifier = Modifier
            .zIndex(9990f)
            .offset {
                IntOffset(
                    with(density) { x.dp.roundToPx() },
                    with(density) { y.dp.roundToPx() }
                )
            }
            .width(w.coerceAtLeast(180f).dp)
            .height(h.coerceAtLeast(180f).dp),
        shape = RoundedCornerShape(10.dp),
        color = colors.flyoutBg.copy(alpha = 0.92f),
        border = BorderStroke(1.5.dp, colors.accent.copy(alpha = 0.75f)),
        shadowElevation = 18.dp
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Snap Assist — Choose window to fill space",
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Dismiss",
                    color = colors.accent,
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { onDismiss() }
                )
            }
            Spacer(Modifier.height(10.dp))
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 136.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(candidateWindows, key = { it.id }) { win ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier
                            .height(102.dp)
                            .clickable { onPickWindow(win.id) }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            BuiltInAppIcon(win.appId, size = 34.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = win.title,
                                color = colors.textPrimary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------- 6 Official Windows 11 Snap Layout Mini-Cards ----------

@Composable
private fun SnapLayoutHalfCard(onSelect: (SnapRegion) -> Unit) {
    val colors = LocalWin11Colors.current
    Row(
        modifier = Modifier
            .size(width = 76.dp, height = 46.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(colors.surfaceCard)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        SnapCell(Modifier.weight(1f).fillMaxHeight()) { onSelect(SnapRegion.LEFT_HALF) }
        SnapCell(Modifier.weight(1f).fillMaxHeight()) { onSelect(SnapRegion.RIGHT_HALF) }
    }
}

@Composable
private fun SnapLayoutWideLeftCard(onSelect: (SnapRegion) -> Unit) {
    val colors = LocalWin11Colors.current
    Row(
        modifier = Modifier
            .size(width = 76.dp, height = 46.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(colors.surfaceCard)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        SnapCell(Modifier.weight(0.65f).fillMaxHeight()) { onSelect(SnapRegion.LEFT_TWO_THIRDS) }
        SnapCell(Modifier.weight(0.35f).fillMaxHeight()) { onSelect(SnapRegion.RIGHT_ONE_THIRD) }
    }
}

@Composable
private fun SnapLayoutThreeColsCard(onSelect: (SnapRegion) -> Unit) {
    val colors = LocalWin11Colors.current
    Row(
        modifier = Modifier
            .size(width = 76.dp, height = 46.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(colors.surfaceCard)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        SnapCell(Modifier.weight(1f).fillMaxHeight()) { onSelect(SnapRegion.COL_LEFT) }
        SnapCell(Modifier.weight(1f).fillMaxHeight()) { onSelect(SnapRegion.COL_CENTER) }
        SnapCell(Modifier.weight(1f).fillMaxHeight()) { onSelect(SnapRegion.COL_RIGHT) }
    }
}

@Composable
private fun SnapLayoutLeftPlusTwoRightCard(onSelect: (SnapRegion) -> Unit) {
    val colors = LocalWin11Colors.current
    Row(
        modifier = Modifier
            .size(width = 76.dp, height = 46.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(colors.surfaceCard)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        SnapCell(Modifier.weight(1f).fillMaxHeight()) { onSelect(SnapRegion.LEFT_HALF) }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            SnapCell(Modifier.weight(1f).fillMaxWidth()) { onSelect(SnapRegion.RIGHT_TOP_THIRD) }
            SnapCell(Modifier.weight(1f).fillMaxWidth()) { onSelect(SnapRegion.RIGHT_BOTTOM_THIRD) }
        }
    }
}

@Composable
private fun SnapLayoutFourQuadsCard(onSelect: (SnapRegion) -> Unit) {
    val colors = LocalWin11Colors.current
    Column(
        modifier = Modifier
            .size(width = 76.dp, height = 46.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(colors.surfaceCard)
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            SnapCell(Modifier.weight(1f).fillMaxHeight()) { onSelect(SnapRegion.TOP_LEFT) }
            SnapCell(Modifier.weight(1f).fillMaxHeight()) { onSelect(SnapRegion.TOP_RIGHT) }
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            SnapCell(Modifier.weight(1f).fillMaxHeight()) { onSelect(SnapRegion.BOTTOM_LEFT) }
            SnapCell(Modifier.weight(1f).fillMaxHeight()) { onSelect(SnapRegion.BOTTOM_RIGHT) }
        }
    }
}

@Composable
private fun SnapLayoutMaximizeCard(onSelect: (SnapRegion) -> Unit) {
    val colors = LocalWin11Colors.current
    Box(
        modifier = Modifier
            .size(width = 76.dp, height = 46.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(colors.surfaceCard)
            .padding(4.dp)
    ) {
        SnapCell(Modifier.fillMaxSize()) { onSelect(SnapRegion.MAXIMIZED) }
    }
}

@Composable
private fun SnapCell(modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalWin11Colors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(colors.accent.copy(alpha = 0.22f))
            .border(1.dp, colors.accent.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
            .clickable { onClick() }
    )
}

private fun regionRect(region: SnapRegion, fullW: Float, fullH: Float, pad: Float): Array<Float> {
    val halfW = fullW / 2f
    val halfH = fullH / 2f
    val thirdW = fullW / 3f
    return when (region) {
        SnapRegion.MAXIMIZED -> arrayOf(pad, pad, fullW - pad * 2, fullH - pad * 2)
        SnapRegion.LEFT_HALF -> arrayOf(pad, pad, halfW - pad * 1.5f, fullH - pad * 2)
        SnapRegion.RIGHT_HALF -> arrayOf(halfW + pad * 0.5f, pad, halfW - pad * 1.5f, fullH - pad * 2)
        SnapRegion.TOP_LEFT -> arrayOf(pad, pad, halfW - pad * 1.5f, halfH - pad * 1.5f)
        SnapRegion.TOP_RIGHT, SnapRegion.RIGHT_TOP_THIRD -> arrayOf(halfW + pad * 0.5f, pad, halfW - pad * 1.5f, halfH - pad * 1.5f)
        SnapRegion.BOTTOM_LEFT -> arrayOf(pad, halfH + pad * 0.5f, halfW - pad * 1.5f, halfH - pad * 1.5f)
        SnapRegion.BOTTOM_RIGHT, SnapRegion.RIGHT_BOTTOM_THIRD -> arrayOf(halfW + pad * 0.5f, halfH + pad * 0.5f, halfW - pad * 1.5f, halfH - pad * 1.5f)
        SnapRegion.LEFT_TWO_THIRDS -> arrayOf(pad, pad, fullW * 0.65f - pad * 1.5f, fullH - pad * 2)
        SnapRegion.RIGHT_ONE_THIRD -> arrayOf(fullW * 0.65f + pad * 0.5f, pad, fullW * 0.35f - pad * 1.5f, fullH - pad * 2)
        SnapRegion.COL_LEFT -> arrayOf(pad, pad, thirdW - pad * 1.5f, fullH - pad * 2)
        SnapRegion.COL_CENTER -> arrayOf(thirdW + pad * 0.5f, pad, thirdW - pad, fullH - pad * 2)
        SnapRegion.COL_RIGHT -> arrayOf(thirdW * 2f + pad * 0.5f, pad, thirdW - pad * 1.5f, fullH - pad * 2)
        SnapRegion.NONE -> arrayOf(pad, pad, halfW, halfH)
    }
}

@Composable
fun AeroSnapGhostOverlay(
    region: SnapRegion,
    workspaceWidthDp: Float,
    workspaceHeightDp: Float
) {
    if (region == SnapRegion.NONE) return
    val colors = LocalWin11Colors.current
    val density = LocalDensity.current
    val (x, y, w, h) = regionRect(region, workspaceWidthDp, workspaceHeightDp, pad = 8f)

    Box(
        modifier = Modifier
            .zIndex(9999f)
            .offset {
                IntOffset(
                    with(density) { x.dp.roundToPx() },
                    with(density) { y.dp.roundToPx() }
                )
            }
            .width(w.coerceAtLeast(100f).dp)
            .height(h.coerceAtLeast(100f).dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.accent.copy(alpha = 0.18f))
            .border(1.5.dp, colors.accent.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
    )
}
