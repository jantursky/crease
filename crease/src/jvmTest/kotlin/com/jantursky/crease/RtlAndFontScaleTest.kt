package com.jantursky.crease

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The layouts split at the fold in pixels, so a large font scale and a right-to-left layout must not move the split. */
@OptIn(ExperimentalTestApi::class)
class RtlAndFontScaleTest {
    private fun ComposeUiTest.setScaledContent(
        fontScale: Float,
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable () -> Unit,
    ) = setContent {
        CompositionLocalProvider(
            LocalDensity provides Density(1f, fontScale),
            LocalLayoutDirection provides direction,
        ) {
            Box(Modifier.size(window.width.dp, window.height.dp)) { content() }
        }
    }

    @Composable
    private fun TextPane(tag: String) {
        Box(Modifier.fillMaxSize().testTag(tag)) {
            BasicText("Fold", Modifier.testTag("$tag-text"), TextStyle(fontSize = 24.sp))
        }
    }

    @Test
    fun twoPaneSplitsAtTheFoldAtTwiceTheFontScale() =
        runWindowTest {
            setScaledContent(fontScale = 2f) {
                ProvideFoldState(verticalFold(400f)) { FoldAwareTwoPane({ TextPane("first") }, { TextPane("second") }) }
            }
            assertEquals(Rect(0f, 0f, 400f, 800f), boundsOf("first"))
            assertEquals(Rect(400f, 0f, 1000f, 800f), boundsOf("second"))
            assertTrue(boundsOf("first-text").width > 0f)
        }

    @Test
    fun aLargerFontScaleGrowsTheTextAndLeavesThePanes() {
        var textHeights = emptyList<Float>()
        var panes = emptyList<Rect>()
        for (scale in listOf(1f, 2f)) {
            runWindowTest {
                setScaledContent(fontScale = scale) {
                    ProvideFoldState(verticalFold(400f)) {
                        FoldAwareTwoPane({ TextPane("first") }, { TextPane("second") })
                    }
                }
                textHeights = textHeights + boundsOf("first-text").height
                panes = panes + boundsOf("first")
            }
        }
        assertTrue(textHeights[1] > textHeights[0], "text should grow with the font scale: $textHeights")
        assertEquals(panes[0], panes[1])
    }

    @Test
    fun rightToLeftAtTwiceTheFontScaleKeepsTheFirstPaneOnTheRight() =
        runWindowTest {
            setScaledContent(fontScale = 2f, direction = LayoutDirection.Rtl) {
                ProvideFoldState(verticalFold(400f)) { FoldAwareTwoPane({ TextPane("first") }, { TextPane("second") }) }
            }
            assertEquals(Rect(400f, 0f, 1000f, 800f), boundsOf("first"))
            assertEquals(Rect(0f, 0f, 400f, 800f), boundsOf("second"))
        }

    @Test
    fun tabletopSplitsAtTheFoldAtTwiceTheFontScale() =
        runWindowTest {
            setScaledContent(fontScale = 2f) {
                ProvideFoldState(FoldState.tabletop(window, foldWidth = 40f)) {
                    TabletopLayout(top = { TextPane("top") }, bottom = { TextPane("bottom") })
                }
            }
            assertEquals(Rect(0f, 0f, 1000f, 380f), boundsOf("top"))
            assertEquals(Rect(0f, 420f, 1000f, 800f), boundsOf("bottom"))
        }

    @Test
    fun avoidFoldKeepsTheLargerSideAtTwiceTheFontScaleInARightToLeftLayout() =
        runWindowTest {
            setScaledContent(fontScale = 2f, direction = LayoutDirection.Rtl) {
                ProvideFoldState(verticalFold(300f)) {
                    Box(Modifier.fillMaxSize().avoidFold()) { TextPane("content") }
                }
            }
            assertEquals(Rect(300f, 0f, 1000f, 800f), boundsOf("content"))
        }
}
