package com.jantursky.crease

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class LayoutBranchesTest {
    @Composable
    private fun Rtl(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, content = content)
    }

    @Test
    fun sideBySideWithoutABoundedWidthMirrorsInARightToLeftLayout() =
        runWindowTest {
            setWindowContent {
                Rtl {
                    Box(Modifier.horizontalScroll(rememberScrollState())) {
                        FoldAwareTwoPane(
                            { Box(Modifier.width(300.dp).testTag("first")) },
                            { Box(Modifier.width(200.dp).testTag("second")) },
                            fallback = TwoPaneFallback.SideBySide,
                        )
                    }
                }
            }
            assertEquals(Rect(200f, 0f, 500f, 800f), boundsOf("first"))
            assertEquals(Rect(0f, 0f, 200f, 800f), boundsOf("second"))
        }

    @Test
    fun aClosedFoldableShowsTheFlatContent() =
        runWindowTest {
            setWindowContent {
                ProvideFoldState(FoldState.closed()) {
                    TabletopLayout(top = { Pane("top") }, bottom = { Pane("bottom") }, flat = { Pane("flat") })
                }
            }
            assertEquals(Rect(0f, 0f, 1000f, 800f), boundsOf("flat"))
        }

    @Test
    fun aHorizontalFoldThatDoesNotSeparateShowsTheFlatContent() =
        runWindowTest {
            setWindowContent {
                ProvideFoldState(FoldState.flat(window, FoldOrientation.Horizontal, foldWidth = 20f)) {
                    TabletopLayout(top = { Pane("top") }, bottom = { Pane("bottom") }, flat = { Pane("flat") })
                }
            }
            assertEquals(Rect(0f, 0f, 1000f, 800f), boundsOf("flat"))
            onNodeWithTag("bottom").assertDoesNotExist()
        }

    @Test
    fun leavingTabletopSwapsToTheFlatContent() =
        runWindowTest {
            var state by mutableStateOf(FoldState.tabletop(window, foldWidth = 40f))
            setWindowContent {
                ProvideFoldState(state) {
                    TabletopLayout(top = { Pane("top") }, bottom = { Pane("bottom") }, flat = { Pane("flat") })
                }
            }
            assertEquals(Rect(0f, 420f, 1000f, 800f), boundsOf("bottom"))
            state = FoldState.flat(window)
            waitForIdle()
            assertEquals(Rect(0f, 0f, 1000f, 800f), boundsOf("flat"))
            onNodeWithTag("bottom").assertDoesNotExist()
        }

    @Test
    fun postureTransitionsCompareByValue() {
        val transition = PostureTransition(Posture.Flat, Posture.Book)
        assertEquals(PostureTransition(Posture.Flat, Posture.Book), transition)
        assertEquals(PostureTransition(Posture.Flat, Posture.Book).hashCode(), transition.hashCode())
        assertNotEquals(PostureTransition(Posture.Book, Posture.Book), transition)
        assertNotEquals(PostureTransition(Posture.Flat, Posture.Tabletop), transition)
        assertNotEquals<Any>("not a transition", transition)
        assertTrue(transition.changed)
        assertEquals("PostureTransition(previous=Flat, current=Book)", transition.toString())
    }

    @Test
    fun avoidFoldModifiersAreEqualAndNamedForTheInspector() {
        assertEquals(Modifier.avoidFold(), Modifier.avoidFold())
        assertEquals(Modifier.avoidFold().hashCode(), Modifier.avoidFold().hashCode())
        val element = Modifier.avoidFold() as ModifierNodeElement<*>
        val info = InspectorInfo()
        with(element) { info.inspectableProperties() }
        assertEquals("avoidFold", info.name)
    }

    @Test
    fun aNewSelectorIsUsedAtOnce() =
        runWindowTest {
            var byStatus by mutableStateOf(true)
            var seen: Any? = null
            setWindowContent {
                ProvideFoldState(FoldState.book(window, angle = 100f)) {
                    seen =
                        if (byStatus) {
                            rememberFoldState { it.hinge?.status }
                        } else {
                            rememberFoldState { it.hinge?.angle }
                        }
                }
            }
            assertEquals(HingeStatus.PartiallyOpen, seen)
            byStatus = false
            waitForIdle()
            assertEquals(100f, seen)
        }
}
