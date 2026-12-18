@file:Suppress("INVISIBLE_REFERENCE", "INVISIBLE_MEMBER")

package com.melox.player.ui.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupFrame
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupSurface
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.placeGlassPopup

@Composable
internal fun NonScrollingGlassMenu(
    show: Boolean,
    anchor: GlassPopupAnchor,
    entries: List<DropdownEntry>,
    collapseOnSelection: Boolean,
    onDismissRequest: () -> Unit,
    backdrop: Backdrop?,
    maxHeight: Dp?,
    modifier: Modifier,
) {
    if (!show) return
    val layoutDirection = LocalLayoutDirection.current
    val sizing = GlassPopupSizing(maxHeight = maxHeight ?: GlassPopupDefaults.MaxHeight)
    GlassPopupSurface(
        onDismissRequest = onDismissRequest,
        backdrop = backdrop,
        sizing = sizing,
        visuals = GlassPopupDefaults.visuals(),
        contentPadding = PaddingValues(vertical = GlassPopupDefaults.ContentPaddingVertical),
        panelLayer = {},
        overlay = {},
        frame = { end, windowBounds ->
            val settled = placeGlassPopup(
                anchor.containerBounds,
                end,
                sizing.safeMargin.toPx(),
                windowBounds,
                layoutDirection,
            )
            GlassPopupFrame(settled.rect, GlassPopupDefaults.CornerRadius)
        },
        contentLayer = { _, _ -> },
        modifier = modifier,
        interactive = true,
        scrollable = false,
        content = {
            entries.forEachIndexed { groupIndex, entry ->
                entry.items.forEach { item ->
                    GlassPopupItem(
                        text = item.text,
                        summary = item.summary,
                        enabled = entry.enabled && item.enabled,
                        selected = item.selected,
                        onClick = {
                            item.onClick?.invoke()
                            if (collapseOnSelection) onDismissRequest()
                        },
                    )
                }
                if (groupIndex < entries.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 7.75.dp),
                        thickness = 0.5.dp,
                    )
                }
            }
        },
    )
}
