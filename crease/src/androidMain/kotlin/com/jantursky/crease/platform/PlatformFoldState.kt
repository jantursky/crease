package com.jantursky.crease.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalView
import com.jantursky.crease.FoldState

@Composable
internal actual fun rememberPlatformFoldState(): State<FoldState> {
    val view = LocalView.current
    val source = remember(view) { mutableStateOf<AndroidFoldSource?>(null) }
    DisposableEffect(view) {
        val acquired = AndroidFoldSource.acquire(view)
        source.value = acquired
        onDispose { acquired.release() }
    }
    return remember(source) { derivedStateOf { source.value?.state?.value ?: FoldState.None } }
}

internal actual fun <T> subscribeToPlatformFoldState(
    node: T,
): FoldStateSubscription
    where T : Modifier.Node, T : CompositionLocalConsumerModifierNode {
    val source = AndroidFoldSource.acquire(node.currentValueOf(LocalView))
    return FoldStateSubscription(source.state, source::release)
}
