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
import androidx.compose.ui.uikit.LocalUIViewController
import com.jantursky.crease.FoldState

@Composable
internal actual fun rememberPlatformFoldState(): State<FoldState> {
    val host = LocalUIViewController.current.view
    val source = remember(host) { mutableStateOf<IosFoldSource?>(null) }
    DisposableEffect(host) {
        val acquired = IosFoldSource.acquire(host)
        source.value = acquired
        onDispose { acquired.release() }
    }
    return remember(source) { derivedStateOf { source.value?.state?.value ?: FoldState.None } }
}

internal actual fun <T> subscribeToPlatformFoldState(
    node: T,
): FoldStateSubscription
    where T : Modifier.Node, T : CompositionLocalConsumerModifierNode {
    val source = IosFoldSource.acquire(node.currentValueOf(LocalUIViewController).view)
    return FoldStateSubscription(source.state, source::release)
}
