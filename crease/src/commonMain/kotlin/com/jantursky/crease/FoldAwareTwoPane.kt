package com.jantursky.crease

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.LayoutDirection

/** What [FoldAwareTwoPane] shows when no separating fold crosses it. */
public enum class TwoPaneFallback {
    /** Only the first pane. */
    FirstOnly,

    /** Both panes in a row, half each. */
    SideBySide,

    /** Both panes in a column, half each. */
    Stacked,
}

/**
 * Two panes split at the fold: side by side across a vertical fold, one above the other across a
 * horizontal one. Neither pane is drawn under an occluding fold. Without a separating fold the layout
 * follows [fallback].
 *
 * In a right-to-left layout direction the first pane sits on the right, so it stays on the start side:
 * right of a vertical fold, and in the right part of the [TwoPaneFallback.SideBySide] fallback. Reading
 * order is unchanged, the first pane is read before the second.
 *
 * @param fallbackFraction the share of the width or height the first pane takes in the
 * [TwoPaneFallback.SideBySide] and [TwoPaneFallback.Stacked] fallbacks, above 0 and below 1. A fold
 * decides the split on its own, and a layout with no bounded length to share ignores it.
 */
@Composable
public fun FoldAwareTwoPane(
    first: @Composable () -> Unit,
    second: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    fallback: TwoPaneFallback = TwoPaneFallback.FirstOnly,
    fallbackFraction: Float = 0.5f,
) {
    require(fallbackFraction > 0f && fallbackFraction < 1f) {
        "fallbackFraction must be above 0 and below 1, was $fallbackFraction"
    }
    val fold = rememberSeparatingFold()
    val origin = rememberWindowOrigin()
    SubcomposeLayout(modifier.trackWindowOrigin(origin)) { constraints ->
        val area = constraints.fillArea()
        val split = splitAtWindowFold(area, fold, origin.value)
        val mirrored = layoutDirection == LayoutDirection.Rtl
        val panes =
            when {
                split != null -> {
                    val vertical = fold?.orientation == FoldOrientation.Vertical
                    val (firstArea, secondArea) =
                        if (mirrored && vertical) split.second to split.first else split.first to split.second
                    listOf(
                        measurePane(TwoPaneSlot.First, 0, firstArea, first),
                        measurePane(TwoPaneSlot.Second, 1, secondArea, second),
                    )
                }

                fallback == TwoPaneFallback.FirstOnly -> {
                    listOf(measurePane(TwoPaneSlot.First, 0, area, first))
                }

                fallback == TwoPaneFallback.SideBySide && constraints.hasBoundedWidth -> {
                    val edge = if (mirrored) area.width * (1f - fallbackFraction) else area.width * fallbackFraction
                    val left = area.copy(right = edge)
                    val right = area.copy(left = edge)
                    listOf(
                        measurePane(TwoPaneSlot.First, 0, if (mirrored) right else left, first),
                        measurePane(TwoPaneSlot.Second, 1, if (mirrored) left else right, second),
                    )
                }

                fallback == TwoPaneFallback.Stacked && constraints.hasBoundedHeight -> {
                    val middle = area.height * fallbackFraction
                    listOf(
                        measurePane(TwoPaneSlot.First, 0, area.copy(bottom = middle), first),
                        measurePane(TwoPaneSlot.Second, 1, area.copy(top = middle), second),
                    )
                }

                // With no end to split, each pane takes the length its content needs.
                fallback == TwoPaneFallback.SideBySide -> {
                    if (mirrored) {
                        val secondPane = measurePane(TwoPaneSlot.Second, 1, area, second)
                        listOf(
                            measurePane(TwoPaneSlot.First, 0, area.copy(left = secondPane.right.toFloat()), first),
                            secondPane,
                        )
                    } else {
                        val firstPane = measurePane(TwoPaneSlot.First, 0, area, first)
                        listOf(
                            firstPane,
                            measurePane(TwoPaneSlot.Second, 1, area.copy(left = firstPane.right.toFloat()), second),
                        )
                    }
                }

                else -> {
                    val firstPane = measurePane(TwoPaneSlot.First, 0, area, first)
                    listOf(
                        firstPane,
                        measurePane(TwoPaneSlot.Second, 1, area.copy(top = firstPane.bottom.toFloat()), second),
                    )
                }
            }
        layoutPanes(constraints, panes)
    }
}

/** The signature before `fallbackFraction`, kept so code compiled against an earlier version still links. */
@Deprecated("Kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
@Composable
public fun FoldAwareTwoPane(
    first: @Composable () -> Unit,
    second: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    fallback: TwoPaneFallback = TwoPaneFallback.FirstOnly,
) {
    FoldAwareTwoPane(first, second, modifier, fallback, fallbackFraction = 0.5f)
}

private enum class TwoPaneSlot { First, Second }
