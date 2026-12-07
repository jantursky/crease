package com.jantursky.crease.test

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.jantursky.crease.FoldAwareTwoPane
import com.jantursky.crease.Posture
import com.jantursky.crease.TabletopLayout
import com.jantursky.crease.rememberPosture
import kotlin.test.Test
import kotlin.test.assertEquals

@Composable
private fun Pane(tag: String) {
    Box(Modifier.fillMaxSize().testTag(tag))
}

/** Worked examples of the preset and the controller, written as tests so they stay true. */
@OptIn(ExperimentalTestApi::class)
class FoldTestingExamplesTest {
    @Test
    fun aPresetStandsForAWholeDeviceAtEveryPosture() =
        runDesktopComposeUiTest(width = 2520, height = 1920) {
            val device = FoldStatePresets.Seamless
            val seen = mutableListOf<Posture>()
            val controller = setContentWithFold(device.book()) { seen += rememberPosture() }
            assertEquals(Posture.Book, seen.last())

            controller.update(device.tabletop(angle = 100f))
            assertEquals(Posture.Tabletop, seen.last())

            controller.update(device.closed())
            assertEquals(Posture.Closed, seen.last())
        }

    @Test
    fun playingAFoldingMotionLeavesTheLayoutOnTheLastPosture() =
        runDesktopComposeUiTest(width = 2520, height = 1920) {
            val device = FoldStatePresets.Seamless
            val controller =
                setContentWithFold(device.flat()) {
                    TabletopLayout(top = { Pane("video") }, bottom = { Pane("controls") }, flat = { Pane("flat") })
                }
            onNodeWithTag("flat").assertExists()

            val postures = mutableListOf<Posture>()
            controller.play(listOf(device.book(), device.tabletop(), device.flat())) { postures += it.posture }

            assertEquals(listOf(Posture.Book, Posture.Tabletop, Posture.Flat), postures)
            onNodeWithTag("flat").assertExists()
            onNodeWithTag("controls").assertDoesNotExist()
        }

    @Test
    fun movingToBookSplitsTheTwoPanesAtTheFold() =
        runDesktopComposeUiTest(width = 2520, height = 1920) {
            val device = FoldStatePresets.Seamless
            val controller =
                setContentWithFold(device.flat()) {
                    FoldAwareTwoPane({ Pane("list") }, { Pane("detail") })
                }
            onNodeWithTag("detail").assertDoesNotExist()

            controller.update(device.book())

            onNodeWithTag("detail").assertExists()
        }
}
