package com.melox.player.ui.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.withTimeoutOrNull

internal fun Modifier.onTitleDoubleClick(onDoubleClick: (() -> Unit)?): Modifier {
    if (onDoubleClick == null) return this
    return pointerInput(onDoubleClick) {
        val leadingMargin = 56.dp.toPx()
        val trailingMargin = 144.dp.toPx()
        fun isTitleArea(x: Float): Boolean =
            x >= leadingMargin && x <= (size.width - trailingMargin).coerceAtLeast(leadingMargin)

        awaitEachGesture {
            val first = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            if (!isTitleArea(first.position.x)) return@awaitEachGesture
            val second = withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            } ?: return@awaitEachGesture
            if (isTitleArea(second.position.x)) onDoubleClick()
        }
    }
}
