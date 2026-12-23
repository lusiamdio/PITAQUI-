package com.example.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Container-measured Material 3 window width classes for phone, foldable, and tablet layouts.
 * Computed from [androidx.compose.foundation.layout.BoxWithConstraints] maxWidth so split-screen,
 * multi-window, fold/unfold, and orientation changes adapt smoothly without reading Configuration.
 */
enum class PitaquiWindowSize {
    COMPACT,
    MEDIUM,
    EXPANDED;

    val isWide: Boolean get() = this != COMPACT
    val isExpanded: Boolean get() = this == EXPANDED

    /** Suggested content column count for restaurant / dish / booking cards. */
    val cardColumns: Int
        get() = when (this) {
            COMPACT -> 1
            MEDIUM -> 2
            EXPANDED -> 2
        }

    /** Wider max width for dashboards and multi-column browse screens. */
    val contentMaxWidth: Dp
        get() = when (this) {
            COMPACT -> 600.dp
            MEDIUM -> 880.dp
            EXPANDED -> 1240.dp
        }

    /** Focused reading / form width for docs, notifications, chat, and single-column wizards. */
    val formMaxWidth: Dp
        get() = when (this) {
            COMPACT -> 600.dp
            MEDIUM -> 680.dp
            EXPANDED -> 780.dp
        }

    companion object {
        fun fromWidth(maxWidth: Dp): PitaquiWindowSize = when {
            maxWidth >= 840.dp -> EXPANDED
            maxWidth >= 600.dp -> MEDIUM
            else -> COMPACT
        }
    }
}

val LocalWindowSizeClass = staticCompositionLocalOf { PitaquiWindowSize.COMPACT }

/**
 * Centers content horizontally while capping its width on medium/expanded screens
 * so forms, cards, and long-form copy stay readable and well proportioned on tablets.
 */
@Composable
fun CenteredAdaptiveBox(
    maxWidth: Dp = LocalWindowSizeClass.current.contentMaxWidth,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopCenter,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = contentAlignment
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth),
            content = content
        )
    }
}

/**
 * Renders a pre-chunked row of equal-width cards with empty trailing spacers so
 * multi-column rows inside a LazyColumn align cleanly on tablets.
 */
@Composable
fun <T> AdaptiveCardRow(
    rowItems: List<T>,
    columns: Int,
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 12.dp,
    itemContent: @Composable (T) -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing)
    ) {
        rowItems.forEach { item ->
            Box(modifier = Modifier.weight(1f)) {
                itemContent(item)
            }
        }
        val missing = (columns - rowItems.size).coerceAtLeast(0)
        repeat(missing) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
