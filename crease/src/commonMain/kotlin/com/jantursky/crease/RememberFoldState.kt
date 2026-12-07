package com.jantursky.crease

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.jantursky.crease.platform.rememberPlatformFoldState

/** The state set by [ProvideFoldState], or `null` to use the platform's. Its value is updated in place. */
internal val LocalFoldStateOverride = compositionLocalOf<State<FoldState>?> { null }

/** The fold state as snapshot state, so a reader can depend on part of it and skip the rest. */
@Composable
internal fun rememberFoldStateHolder(): State<FoldState> = LocalFoldStateOverride.current ?: rememberPlatformFoldState()

/**
 * The current [FoldState], updated as the device folds and unfolds.
 *
 * Returns the state passed to the nearest [ProvideFoldState] when there is one, otherwise the state the
 * platform reports. JVM and wasm targets report [FoldState.None]. The caller recomposes whenever any part
 * of the state changes, including the hinge angle while someone folds the device. To react to less, use
 * [rememberPosture] or [rememberFold].
 */
@Composable
public fun rememberFoldState(): FoldState = rememberFoldStateHolder().value

/** The current [Hinge], or `null` when the device has none. Shorthand for `rememberFoldState().hinge`. */
@Composable
public fun rememberHinge(): Hinge? = rememberFoldState().hinge

/**
 * A value derived from the current [FoldState]. The caller recomposes only when [select] returns a different
 * value (compared with `equals`), not for every change of the state, so pick out what the layout needs.
 * Return values with structural equality, such as numbers, enums, data classes and lists.
 */
@Composable
public fun <T> rememberFoldState(select: (FoldState) -> T): T {
    val holder = rememberFoldStateHolder()
    return remember(holder, select) { derivedStateOf { select(holder.value) } }.value
}

/**
 * The current [Posture]. The caller recomposes when the posture changes, not when only the hinge angle
 * does, so use it for layout decisions and keep [rememberHinge] for effects that follow the angle.
 */
@Composable
public fun rememberPosture(): Posture = rememberFoldState { it.posture }

/**
 * The first fold, or `null` when there is none. The caller recomposes when that fold changes, not when
 * only the hinge angle does.
 */
@Composable
public fun rememberFold(): Fold? = rememberFoldState { it.fold }

/** The first fold when it separates the window, for layouts. Recomposes only when that fold changes. */
@Composable
internal fun rememberSeparatingFold(): Fold? = rememberFoldState { it.separatingFold }

/**
 * Makes [rememberFoldState] return [state] inside [content]. Use it for previews, tests and simulators.
 */
@Composable
public fun ProvideFoldState(
    state: FoldState,
    content: @Composable () -> Unit,
) {
    val holder = remember { mutableStateOf(state) }
    SideEffect { holder.value = state }
    CompositionLocalProvider(LocalFoldStateOverride provides holder, content = content)
}
