package com.jantursky.crease

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.test.ExperimentalTestApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Counts how often a pane is measured, which happens again only when the layout runs again. */
@Stable
private class Measures {
    var count = 0
}

/** Records what a probe saw. It is stable, so a probe taking it is skipped unless its own reads change. */
@Stable
private class Seen<T> {
    var compositions = 0
    var value: T? = null
}

@Composable
private fun CountedPane(measures: Measures) {
    Box(
        Modifier.fillMaxSize().layout { measurable, constraints ->
            measures.count++
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        },
    )
}

@OptIn(ExperimentalTestApi::class)
class RecompositionTest {
    @Test
    fun postureReaderSkipsAngleChanges() =
        runWindowTest {
            var provided by mutableStateOf(FoldState.book(window, angle = 100f))
            val seen = Seen<Posture>()
            setWindowContent { ProvideFoldState(provided) { PostureProbe(seen) } }
            val first = seen.compositions
            repeat(10) {
                provided = FoldState.book(window, angle = 101f + it)
                waitForIdle()
            }
            assertEquals(first, seen.compositions)
            assertEquals(Posture.Book, seen.value)

            provided = FoldState.flat(window)
            waitForIdle()
            assertEquals(first + 1, seen.compositions)
            assertEquals(Posture.Flat, seen.value)
        }

    @Test
    fun foldReaderSkipsAngleChangesButFollowsTheFold() =
        runWindowTest {
            var provided by mutableStateOf(FoldState.book(window, angle = 100f, foldWidth = 20f))
            val seen = Seen<Fold>()
            setWindowContent { ProvideFoldState(provided) { FoldProbe(seen) } }
            val first = seen.compositions
            provided = FoldState.book(window, angle = 120f, foldWidth = 20f)
            waitForIdle()
            assertEquals(first, seen.compositions)

            provided = FoldState.book(window, angle = 120f, foldWidth = 40f)
            waitForIdle()
            assertEquals(first + 1, seen.compositions)
            assertEquals(40f, seen.value?.bounds?.width)
        }

    @Test
    fun selectorReaderRecomposesOnlyWhenItsValueChanges() =
        runWindowTest {
            var provided by mutableStateOf(FoldState.book(window, angle = 100f))
            val seen = Seen<HingeStatus>()
            setWindowContent { ProvideFoldState(provided) { StatusProbe(seen) } }
            val first = seen.compositions
            provided = FoldState.book(window, angle = 120f)
            waitForIdle()
            assertEquals(first, seen.compositions)

            provided = FoldState.flat(window)
            waitForIdle()
            assertEquals(first + 1, seen.compositions)
            assertEquals(HingeStatus.FullyOpen, seen.value)
        }

    @Test
    fun hingeReaderStillSeesEveryAngle() =
        runWindowTest {
            var provided by mutableStateOf(FoldState.book(window, angle = 100f))
            var angle: Float? = null
            setWindowContent { ProvideFoldState(provided) { angle = rememberHinge()?.angle } }
            assertEquals(100f, angle)
            provided = FoldState.book(window, angle = 110f)
            waitForIdle()
            assertEquals(110f, angle)
        }

    @Test
    fun postureAndFoldFollowTheProvidedStateWithNoHinge() =
        runWindowTest {
            var posture: Posture? = null
            var fold: Fold? = null
            setWindowContent {
                posture = rememberPosture()
                fold = rememberFold()
            }
            assertEquals(Posture.Flat, posture)
            assertNull(fold)
            setWindowContent { ProvideFoldState(FoldState.tabletop(window)) { fold = rememberFold() } }
            assertNotNull(fold)
        }

    @Test
    fun twoPaneIsNotMeasuredAgainWhenOnlyTheAngleChanges() =
        runWindowTest {
            var provided by mutableStateOf(FoldState.book(window, angle = 100f, foldWidth = 20f))
            val measures = Measures()
            setWindowContent {
                ProvideFoldState(provided) {
                    FoldAwareTwoPane(first = { CountedPane(measures) }, second = { BasicText("second") })
                }
            }
            val first = measures.count
            repeat(10) {
                provided = FoldState.book(window, angle = 101f + it, foldWidth = 20f)
                waitForIdle()
            }
            assertEquals(first, measures.count)
        }

    @Test
    fun tabletopLayoutIsNotMeasuredAgainWhenOnlyTheAngleChanges() =
        runWindowTest {
            var provided by mutableStateOf(FoldState.tabletop(window, angle = 100f, foldWidth = 20f))
            val measures = Measures()
            setWindowContent {
                ProvideFoldState(provided) {
                    TabletopLayout(top = { CountedPane(measures) }, bottom = { BasicText("controls") })
                }
            }
            val first = measures.count
            repeat(10) {
                provided = FoldState.tabletop(window, angle = 101f + it, foldWidth = 20f)
                waitForIdle()
            }
            assertEquals(first, measures.count)
        }

    @Test
    fun postureTransitionAndDescriptionSkipAngleChanges() =
        runWindowTest {
            var provided by mutableStateOf(FoldState.book(window, angle = 100f))
            val seen = Seen<Posture>()
            setWindowContent { ProvideFoldState(provided) { TransitionProbe(seen) } }
            val first = seen.compositions
            provided = FoldState.book(window, angle = 140f)
            waitForIdle()
            assertEquals(first, seen.compositions)
        }
}

@Composable
private fun PostureProbe(seen: Seen<Posture>) {
    val posture = rememberPosture()
    SideEffect {
        seen.compositions++
        seen.value = posture
    }
}

@Composable
private fun FoldProbe(seen: Seen<Fold>) {
    val fold = rememberFold()
    SideEffect {
        seen.compositions++
        seen.value = fold
    }
}

@Composable
private fun TransitionProbe(seen: Seen<Posture>) {
    val transition = rememberPostureTransition()
    SideEffect {
        seen.compositions++
        seen.value = transition.current
    }
    BasicText(transition.current.name, Modifier.postureDescription { it.name })
}

@Composable
private fun StatusProbe(seen: Seen<HingeStatus>) {
    val status = rememberFoldState { it.hinge?.status }
    SideEffect {
        seen.compositions++
        seen.value = status
    }
}
