package com.jantursky.crease.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.fail

/** Width of every screenshot in pixels, rendered at density 1. */
const val SCREENSHOT_WIDTH: Int = 400

/** Height of every screenshot in pixels, rendered at density 1. */
const val SCREENSHOT_HEIGHT: Int = 300

/** Largest difference in one channel, on a 0..255 scale, that still counts as the same pixel. */
private const val CHANNEL_TOLERANCE = 4f

/** Largest share of differing pixels that still passes, to absorb anti-aliasing noise on edges. */
private const val MAX_DIFFERING_SHARE = 0.001

/** System property set by the Gradle `crease.updateScreenshots` property. */
const val UPDATE_SCREENSHOTS_PROPERTY: String = "crease.updateScreenshots"

/** Committed baselines, relative to the test working directory (the `crease` module). */
val defaultBaselineDir: File = File("src/jvmTest/resources/screenshots")

/** Actual and diff images of failing screenshots, relative to the `crease` module. */
val defaultDiffDir: File = File("build/screenshot-diffs")

/**
 * Renders [content] at [SCREENSHOT_WIDTH] x [SCREENSHOT_HEIGHT] and compares it with the baseline `<name>.png`
 * in [baselines].
 *
 * With [update] set, the baseline is rewritten from the rendering and nothing is compared. Otherwise a missing
 * baseline or a rendering that differs beyond the tolerance fails, and the actual and diff images are written
 * to [diffs] for inspection.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun assertScreenshot(
    name: String,
    baselines: File = defaultBaselineDir,
    diffs: File = defaultDiffDir,
    update: Boolean = System.getProperty(UPDATE_SCREENSHOTS_PROPERTY).toBoolean(),
    content: @Composable () -> Unit,
) {
    val actual = render(content)
    val baseline = File(baselines, "$name.png")
    if (update) {
        baseline.parentFile.mkdirs()
        baseline.writeBytes(encode(actual))
        return
    }
    if (!baseline.exists()) {
        writeDiffs(name, diffs, actual, expected = null)
        fail(
            "No baseline for $name at ${baseline.path}. Render it with -P$UPDATE_SCREENSHOTS_PROPERTY=true " +
                "and review the image before committing it. The rendering is in ${diffs.path}.",
        )
    }
    val expected = decode(baseline.readBytes())
    val actualPixels = actual.toComposeImageBitmap().toPixelMap()
    val expectedPixels = expected.toComposeImageBitmap().toPixelMap()
    if (expectedPixels.width != actualPixels.width || expectedPixels.height != actualPixels.height) {
        writeDiffs(name, diffs, actual, expected = expectedPixels)
        fail(
            "$name has size ${expectedPixels.width}x${expectedPixels.height} in its baseline but renders " +
                "${actualPixels.width}x${actualPixels.height}. Actual and diff in ${diffs.path}.",
        )
    }
    val total = actualPixels.width * actualPixels.height
    val differing = countDiffering(expectedPixels, actualPixels)
    if (differing.toDouble() / total > MAX_DIFFERING_SHARE) {
        writeDiffs(name, diffs, actual, expected = expectedPixels)
        fail(
            "$name differs from its baseline in $differing of $total pixels. " +
                "Actual and diff in ${diffs.path}.",
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
private fun render(content: @Composable () -> Unit): Image {
    val scene = ImageComposeScene(SCREENSHOT_WIDTH, SCREENSHOT_HEIGHT, density = Density(1f), content = content)
    try {
        return scene.render()
    } finally {
        scene.close()
    }
}

private fun encode(image: Image): ByteArray =
    image.encodeToData(EncodedImageFormat.PNG)?.bytes ?: error("The rendering could not be encoded as PNG")

private fun decode(bytes: ByteArray): Image = Image.makeFromEncoded(bytes)

private fun countDiffering(
    expected: PixelMap,
    actual: PixelMap,
): Int {
    var count = 0
    for (y in 0 until actual.height) {
        for (x in 0 until actual.width) {
            if (pixelsDiffer(expected[x, y], actual[x, y])) count++
        }
    }
    return count
}

private fun pixelsDiffer(
    a: androidx.compose.ui.graphics.Color,
    b: androidx.compose.ui.graphics.Color,
): Boolean =
    channelDiffers(a.red, b.red) ||
        channelDiffers(a.green, b.green) ||
        channelDiffers(a.blue, b.blue) ||
        channelDiffers(a.alpha, b.alpha)

private fun channelDiffers(
    a: Float,
    b: Float,
): Boolean = abs(a - b) * 255f > CHANNEL_TOLERANCE

/**
 * Writes `<name>-actual.png` and `<name>-diff.png` to [diffs]. In the diff, differing pixels are magenta and
 * matching ones are the actual rendering faded, so the changed area is visible at a glance.
 */
private fun writeDiffs(
    name: String,
    diffs: File,
    actual: Image,
    expected: PixelMap?,
) {
    diffs.mkdirs()
    File(diffs, "$name-actual.png").writeBytes(encode(actual))
    val actualPixels = actual.toComposeImageBitmap().toPixelMap()
    val width = actualPixels.width
    val height = actualPixels.height
    val bytes = ByteArray(width * height * 4)
    var offset = 0
    for (y in 0 until height) {
        for (x in 0 until width) {
            val color = actualPixels[x, y]
            val differs = expected == null || expected.width != width || pixelsDiffer(expected[x, y], color)
            val channels =
                if (differs) {
                    intArrayOf(255, 0, 255)
                } else {
                    IntArray(3) { i ->
                        val value =
                            when (i) {
                                0 -> color.red
                                1 -> color.green
                                else -> color.blue
                            }
                        ((value * 255f).roundToInt() * 0.4f + 255f * 0.6f).roundToInt()
                    }
                }
            bytes[offset++] = channels[0].toByte()
            bytes[offset++] = channels[1].toByte()
            bytes[offset++] = channels[2].toByte()
            bytes[offset++] = 255.toByte()
        }
    }
    val info = ImageInfo(width, height, ColorType.RGBA_8888, ColorAlphaType.UNPREMUL)
    val diff = Image.makeRaster(info, bytes, width * 4)
    File(diffs, "$name-diff.png").writeBytes(encode(diff))
}
