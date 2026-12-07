package com.jantursky.crease.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.jantursky.crease.FoldAwareTwoPane
import com.jantursky.crease.FoldState
import com.jantursky.crease.ProvideFoldState
import com.jantursky.crease.TabletopLayout
import com.jantursky.crease.TwoPaneFallback
import com.jantursky.crease.avoidFold
import kotlin.test.Test

/**
 * Pixel checks of the fold-aware layouts. Each test renders a layout in one posture and compares it with the
 * committed baseline of the same name. The content is colored boxes only, so the baselines do not depend on
 * fonts or the machine. Regenerate them with `-Pcrease.updateScreenshots=true`.
 */
class LayoutScreenshotTest {
    private val window = Size(SCREENSHOT_WIDTH.toFloat(), SCREENSHOT_HEIGHT.toFloat())

    @Test
    fun twoPaneInFlatShowsEachFallback() {
        for (fallback in TwoPaneFallback.entries) {
            assertScreenshot("two-pane-flat-${fallback.slug()}") {
                ProvideFoldState(FoldState.flat(window)) { twoPane(fallback) }
            }
        }
    }

    @Test
    fun twoPaneInBookSplitsAtTheFold() {
        for (foldWidth in listOf(0f, 40f)) {
            for (fallback in TwoPaneFallback.entries) {
                assertScreenshot("two-pane-book-fold${foldWidth.toInt()}-${fallback.slug()}") {
                    ProvideFoldState(FoldState.book(window, foldWidth = foldWidth)) { twoPane(fallback) }
                }
            }
        }
    }

    @Test
    fun twoPaneInTabletopSplitsAtTheFold() {
        for (foldWidth in listOf(0f, 40f)) {
            for (fallback in TwoPaneFallback.entries) {
                assertScreenshot("two-pane-tabletop-fold${foldWidth.toInt()}-${fallback.slug()}") {
                    ProvideFoldState(FoldState.tabletop(window, foldWidth = foldWidth)) { twoPane(fallback) }
                }
            }
        }
    }

    @Test
    fun twoPaneFallbackFractionSizesTheFirstPane() {
        assertScreenshot("two-pane-flat-sidebyside-fraction30") {
            ProvideFoldState(FoldState.flat(window)) { twoPane(TwoPaneFallback.SideBySide, fraction = 0.3f) }
        }
        assertScreenshot("two-pane-flat-stacked-fraction30") {
            ProvideFoldState(FoldState.flat(window)) { twoPane(TwoPaneFallback.Stacked, fraction = 0.3f) }
        }
    }

    @Test
    fun twoPaneInARightToLeftLayoutMirrorsTheVerticalSplit() {
        assertScreenshot("two-pane-book-fold40-rtl") {
            Rtl { ProvideFoldState(FoldState.book(window, foldWidth = 40f)) { twoPane(TwoPaneFallback.FirstOnly) } }
        }
        assertScreenshot("two-pane-flat-sidebyside-fraction30-rtl") {
            Rtl { ProvideFoldState(FoldState.flat(window)) { twoPane(TwoPaneFallback.SideBySide, fraction = 0.3f) } }
        }
        assertScreenshot("two-pane-tabletop-fold40-rtl") {
            Rtl { ProvideFoldState(FoldState.tabletop(window, foldWidth = 40f)) { twoPane(TwoPaneFallback.FirstOnly) } }
        }
    }

    @Test
    fun tabletopLayoutInFlatShowsFlatContent() {
        assertScreenshot("tabletop-layout-flat") {
            ProvideFoldState(FoldState.flat(window)) {
                TabletopLayout(top = { pane(TOP) }, bottom = { pane(BOTTOM) }, flat = { pane(FLAT) })
            }
        }
    }

    @Test
    fun tabletopLayoutInTabletopShowsTopAndBottom() {
        for (foldWidth in listOf(0f, 40f)) {
            assertScreenshot("tabletop-layout-tabletop-fold${foldWidth.toInt()}") {
                ProvideFoldState(FoldState.tabletop(window, foldWidth = foldWidth)) {
                    TabletopLayout(top = { pane(TOP) }, bottom = { pane(BOTTOM) }, flat = { pane(FLAT) })
                }
            }
        }
    }

    @Test
    fun avoidFoldInFlatFillsTheFootprint() {
        assertScreenshot("avoid-fold-flat") {
            ProvideFoldState(FoldState.flat(window)) { avoidingFootprint(window) }
        }
    }

    @Test
    fun avoidFoldInBookKeepsContentOnTheLargerSide() {
        // The footprint is 280 wide and the fold sits at x = 200, so the left side is the larger one.
        val footprint = Size(280f, window.height)
        for (foldWidth in listOf(0f, 40f)) {
            assertScreenshot("avoid-fold-book-fold${foldWidth.toInt()}") {
                ProvideFoldState(FoldState.book(window, foldWidth = foldWidth)) { avoidingFootprint(footprint) }
            }
        }
    }

    @Test
    fun avoidFoldInTabletopKeepsContentOnTheLargerSide() {
        // The footprint is 220 tall and the fold sits at y = 150, so the top side is the larger one.
        val footprint = Size(window.width, 220f)
        for (foldWidth in listOf(0f, 40f)) {
            assertScreenshot("avoid-fold-tabletop-fold${foldWidth.toInt()}") {
                ProvideFoldState(FoldState.tabletop(window, foldWidth = foldWidth)) { avoidingFootprint(footprint) }
            }
        }
    }
}

private val TOP = Color(0xFFD32F2F)
private val BOTTOM = Color(0xFF1976D2)
private val FLAT = Color(0xFF388E3C)
private val CONTENT = Color(0xFF00897B)

private fun TwoPaneFallback.slug(): String = name.lowercase()

@Composable
private fun twoPane(
    fallback: TwoPaneFallback,
    fraction: Float = 0.5f,
) {
    FoldAwareTwoPane(
        first = { pane(TOP) },
        second = { pane(BOTTOM) },
        fallback = fallback,
        fallbackFraction = fraction,
    )
}

@Composable
private fun Rtl(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, content = content)
}

@Composable
private fun pane(color: Color) {
    Box(Modifier.fillMaxSize().background(color).border(3.dp, Color.Black))
}

/** A footprint of [size] at the top-left whose content avoids the fold and has no background of its own. */
@Composable
private fun avoidingFootprint(size: Size) {
    Box(Modifier.size(size.width.dp, size.height.dp).avoidFold()) {
        Box(Modifier.fillMaxSize().background(CONTENT).border(3.dp, Color.Black))
    }
}
