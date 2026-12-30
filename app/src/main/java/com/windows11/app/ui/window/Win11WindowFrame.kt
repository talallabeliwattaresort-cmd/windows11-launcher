package com.windows11.app.ui.window

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material3.Icon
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
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Win11WindowFrame(
    window: WinWindow,
    isActive: Boolean,
    workspaceWidthDp: Float,
    workspaceHeightDp: Float,
    onFocus: () -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    onSnap: (SnapRegion) -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    onSnapPreviewChange: (SnapRegion) -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalWin11Colors.current
    val density = LocalDensity.current
    var showSnapPopup by remember { mutableStateOf(false) }

    val cornerRadius = if (window.isMaximized || window.snapRegion != SnapRegion.NONE) 0.dp else 10.dp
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
                elevation = if (window.isMaximized) 0.dp else if (isActive) 18.dp else 8.dp,
                shape = RoundedCornerShape(cornerRadius),
                clip = false
            )
            .clip(RoundedCornerShape(cornerRadius))
            .border(1.dp, borderColor, RoundedCornerShape(cornerRadius))
            .pointerInput(window.id) {
                detectTapGestures(onPress = {
                    onFocus()
                })
            },
        color = colors.windowBg,
        shape = RoundedCornerShape(cornerRadius)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Authentic Windows 11 Title Bar (36dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .background(titleBg)
                        .pointerInput(window.id, workspaceWidthDp, workspaceHeightDp) {
                            detectTapGestures(
                                onTap = { onFocus() },
                                onDoubleTap = { onToggleMaximize() }
                            )
                        }
                        .pointerInput(window.id, workspaceWidthDp) {
                            var currentSnapCandidate = SnapRegion.NONE
                            detectDragGestures(
                                onDragStart = { onFocus() },
                                onDragEnd = {
                                    if (currentSnapCandidate != SnapRegion.NONE) {
                                        onSnap(currentSnapCandidate)
                                    }
                                    currentSnapCandidate = SnapRegion.NONE
                                    onSnapPreviewChange(SnapRegion.NONE)
                                },
                                onDragCancel = {
                                    currentSnapCandidate = SnapRegion.NONE
                                    onSnapPreviewChange(SnapRegion.NONE)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dxDp = with(density) { dragAmount.x.toDp().value }
                                    val dyDp = with(density) { dragAmount.y.toDp().value }
                                    onMove(dxDp, dyDp)

                                    // Compute Aero Snap edge zone
                                    val pointerX = window.xDp + with(density) { change.position.x.toDp().value }
                                    val pointerY = window.yDp + with(density) { change.position.y.toDp().value }
                                    val nextCandidate = when {
                                        pointerY <= 12f -> SnapRegion.MAXIMIZED
                                        pointerX <= 22f -> SnapRegion.LEFT_HALF
                                        pointerX >= workspaceWidthDp - 22f -> SnapRegion.RIGHT_HALF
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
                    BuiltInAppIcon(appId = window.appId, size = 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = window.title,
                        color = if (isActive) colors.textPrimary else colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    // Snap Layouts trigger button (tablet-friendly access to Win11 Snap Layouts)
                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 36.dp)
                            .clickable {
                                onFocus()
                                showSnapPopup = !showSnapPopup
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = "Snap Layouts",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        if (showSnapPopup) {
                            SnapLayoutsPopup(
                                onDismiss = { showSnapPopup = false },
                                onSelect = { region ->
                                    showSnapPopup = false
                                    onSnap(region)
                                }
                            )
                        }
                    }

                    // Minimize
                    Box(
                        modifier = Modifier
                            .size(width = 40.dp, height = 36.dp)
                            .clickable { onMinimize() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Minimize,
                            contentDescription = "Minimize",
                            tint = colors.textPrimary,
                            modifier = Modifier
                                .size(15.dp)
                                .offset(y = (-3).dp)
                        )
                    }

                    // Maximize / Restore (long-press also opens Snap Layouts!)
                    Box(
                        modifier = Modifier
                            .size(width = 40.dp, height = 36.dp)
                            .combinedClickable(
                                onClick = { onToggleMaximize() },
                                onLongClick = { showSnapPopup = true }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (window.isMaximized) Icons.Rounded.FilterNone else Icons.Rounded.CropSquare,
                            contentDescription = if (window.isMaximized) "Restore" else "Maximize",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    // Close
                    Box(
                        modifier = Modifier
                            .size(width = 44.dp, height = 36.dp)
                            .background(Color.Transparent)
                            .clickable { onClose() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Hairline separator
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.divider)
                )

                // App Window Content
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    content()
                }
            }

            // Bottom-Right Resize Grip (only when not maximized)
            if (!window.isMaximized) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(22.dp)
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
                        },
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Box(
                        modifier = Modifier
                            .padding(3.dp)
                            .size(7.dp)
                            .border(1.5.dp, colors.textSecondary.copy(alpha = 0.4f), RoundedCornerShape(2.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun SnapLayoutsPopup(
    onDismiss: () -> Unit,
    onSelect: (SnapRegion) -> Unit
) {
    val colors = LocalWin11Colors.current
    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, 96),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.flyoutBg,
            border = BorderStroke(1.dp, colors.flyoutBorder),
            shadowElevation = 14.dp
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Snap Layouts",
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // 50 / 50
                    Row(
                        modifier = Modifier
                            .size(width = 74.dp, height = 46.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.surfaceCard)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        SnapCell(Modifier.weight(1f).fillMaxHeight()) { onSelect(SnapRegion.LEFT_HALF) }
                        SnapCell(Modifier.weight(1f).fillMaxHeight()) { onSelect(SnapRegion.RIGHT_HALF) }
                    }
                    // 65 / 35
                    Row(
                        modifier = Modifier
                            .size(width = 74.dp, height = 46.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.surfaceCard)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        SnapCell(Modifier.weight(0.65f).fillMaxHeight()) { onSelect(SnapRegion.LEFT_TWO_THIRDS) }
                        SnapCell(Modifier.weight(0.35f).fillMaxHeight()) { onSelect(SnapRegion.RIGHT_ONE_THIRD) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // 4-Quadrant Grid
                    Column(
                        modifier = Modifier
                            .size(width = 74.dp, height = 46.dp)
                            .clip(RoundedCornerShape(6.dp))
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
                    // Fullscreen / Restore
                    Column(
                        modifier = Modifier
                            .size(width = 74.dp, height = 46.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.surfaceCard)
                            .padding(4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        SnapCell(Modifier.fillMaxSize()) { onSelect(SnapRegion.MAXIMIZED) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapCell(modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalWin11Colors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(colors.accent.copy(alpha = 0.25f))
            .border(1.dp, colors.accent.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
            .clickable { onClick() }
    )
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
    val pad = 8f
    val (x, y, w, h) = when (region) {
        SnapRegion.MAXIMIZED -> arrayOf(pad, pad, workspaceWidthDp - pad * 2, workspaceHeightDp - pad * 2)
        SnapRegion.LEFT_HALF -> arrayOf(pad, pad, workspaceWidthDp / 2f - pad * 1.5f, workspaceHeightDp - pad * 2)
        SnapRegion.RIGHT_HALF -> arrayOf(workspaceWidthDp / 2f + pad * 0.5f, pad, workspaceWidthDp / 2f - pad * 1.5f, workspaceHeightDp - pad * 2)
        else -> return
    }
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
            .clip(RoundedCornerShape(10.dp))
            .background(colors.accent.copy(alpha = 0.22f))
            .border(2.dp, colors.accent.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
    )
}
