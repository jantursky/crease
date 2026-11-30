package com.jantursky.crease.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import java.io.File
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ScreenshotHarnessTest {
    private val scratch = File("build/screenshot-harness-test").apply { deleteRecursively() }
    private val baselines = File(scratch, "baselines")
    private val diffs = File(scratch, "diffs")

    @Test
    fun matchingRenderingPasses() {
        assertScreenshot("match", baselines, diffs, update = true) { solid(Color.Red) }
        assertScreenshot("match", baselines, diffs, update = false) { solid(Color.Red) }
        assertTrue(!File(diffs, "match-actual.png").exists(), "A passing screenshot writes no images")
    }

    @Test
    fun changedRenderingFailsAndWritesActualAndDiff() {
        assertScreenshot("changed", baselines, diffs, update = true) { solid(Color.Red) }
        val error =
            assertFailsWith<AssertionError> {
                assertScreenshot("changed", baselines, diffs, update = false) { solid(Color.Blue) }
            }
        assertTrue(error.message.orEmpty().contains("changed differs from its baseline"), error.message)
        assertTrue(File(diffs, "changed-actual.png").isFile, "The actual image is written")
        assertTrue(File(diffs, "changed-diff.png").isFile, "The diff image is written")
    }

    @Test
    fun missingBaselineFailsWithAClearMessage() {
        val error =
            assertFailsWith<AssertionError> {
                assertScreenshot("missing", baselines, diffs, update = false) { solid(Color.Red) }
            }
        assertTrue(error.message.orEmpty().contains("No baseline for missing"), error.message)
        assertTrue(error.message.orEmpty().contains("crease.updateScreenshots"), error.message)
    }
}

@Composable
private fun solid(color: Color) {
    Box(Modifier.fillMaxSize().background(color))
}
