package com.jantursky.crease.samples.web.examples

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.jantursky.crease.FoldAwareTwoPane
import com.jantursky.crease.TwoPaneFallback
import com.jantursky.crease.samples.design.CreaseShapes
import com.jantursky.crease.samples.design.CreaseText
import com.jantursky.crease.samples.design.CreaseTheme
import com.jantursky.crease.samples.design.SegmentedControl

private val fractions = listOf(0.3f, 0.5f, 0.7f)

/** How much of a flat window the first pane takes, and which side it sits on in a right-to-left layout. */
@Composable
fun PaneControlsExample() {
    var fraction by remember { mutableStateOf(0.3f) }
    var rightToLeft by remember { mutableStateOf(false) }
    val direction = if (rightToLeft) LayoutDirection.Rtl else LayoutDirection.Ltr
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SegmentedControl(fractions, fraction, onSelect = { fraction = it }, label = { "${(it * 100).toInt()}%" })
            SegmentedControl(listOf(false, true), rightToLeft, onSelect = {
                rightToLeft = it
            }, label = { if (it) "RTL" else "LTR" })
        }
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            FoldAwareTwoPane(
                first = { Pane("First", CreaseTheme.colors.link) },
                second = { Pane("Second", CreaseTheme.colors.band) },
                modifier = Modifier.fillMaxWidth().weight(1f),
                fallback = TwoPaneFallback.SideBySide,
                fallbackFraction = fraction,
            )
        }
    }
}

@Composable
private fun Pane(
    label: String,
    color: Color,
) {
    Box(
        Modifier
            .fillMaxSize()
            .padding(4.dp)
            .clip(CreaseShapes.floating)
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        CreaseText(label, style = CreaseTheme.type.title)
    }
}
