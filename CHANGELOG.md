# Changelog

All notable changes to `io.github.jantursky:crease` are listed here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.10.1] - 2026-12-19

### Added

- Docs: the Android and troubleshooting guides have compilable samples: reading the fold and the posture in a screen, a preview with `ProvideFoldState`, and checking for `FoldState.None`. Every guide ends with a "Try this" line that names a web demo example, a preview or a `crease-test` helper. `scripts/check-guides.py` runs in the docs CI job and fails when a guide lacks either.
- The README usage block shows `rememberPosture()` for layout and `fallbackFraction`.

## [1.10.0] - 2026-12-07

### Added

- `rememberPosture()`, `rememberFold()` and `rememberFoldState { select }` return the posture, the first fold or any value picked out of the fold state, and recompose their caller only when that value changes, not on every hinge angle reading. `rememberFoldState()` and `rememberHinge()` still follow every change of the angle.
- `FoldAwareTwoPane(fallbackFraction = 0.5f)` sets the share of the width or height the first pane takes in the `SideBySide` and `Stacked` fallbacks. A fold still decides its own split. A value of 0 or below, or 1 or above, throws `IllegalArgumentException`. The earlier four-argument signature is kept for code compiled against an older version.
- A "Size the panes, mirror them" example on the web demo, and pixel baselines for the fraction and for right-to-left layouts.

### Changed

- **Right-to-left layouts only:** `FoldAwareTwoPane` now puts the first pane on the start side, right of a vertical fold and in the right part of the `SideBySide` fallback. Left-to-right layouts, horizontal folds, the `Stacked` fallback and the reading order do not change. To keep the old placement in a right-to-left app, swap the two panes when `LocalLayoutDirection.current` is `Rtl`.
- `FoldAwareTwoPane`, `TabletopLayout`, `Modifier.avoidFold()`, `rememberFoldAvoidingPopupPositionProvider()`, `rememberPostureTransition()`, `postureDescription()`, `rememberFoldLayoutClass()` and `rememberWindowAdaptiveInfo()` no longer recompose or measure again while the hinge angle changes inside a posture.
- `ProvideFoldState` hands a changed state to the content below it after the provider has recomposed, so a layout settles one frame later than before.
- Tests and CI: the fold-aware layouts are tested in right-to-left layouts and at twice the font scale, the Android fold source with and without a hinge angle sensor, and the `platform` package counts toward the coverage gate. CI prints the size of every published artifact.

## [1.7.0] - 2026-11-30

### Changed

- The fold-aware layouts (`FoldAwareTwoPane`, `TabletopLayout` and `avoidFold()`) are now checked against pixel baselines in every posture, on macOS and Linux. The library's API and behavior are unchanged.

## [1.6.0] - 2026-11-25

### Added

- `FoldAvoidingPopupPositionProvider` wraps any `PopupPositionProvider` and moves the popup to one side of a separating fold when it would cross it. The side is the anchor's side when the popup fits there, otherwise the other side. `rememberFoldAvoidingPopupPositionProvider(delegate)` supplies the current fold state, so an open popup moves when the posture changes.
- A "Menus and popups" section in the avoiding-the-fold guide, and a menu example on the web demo.

## [1.5.0] - 2026-11-15

### Added

- `Modifier.postureDescription(describe)` exposes the posture as the node's state description in a polite live region, so a screen reader announces a change of posture. The text comes from the app.

### Changed

- `FoldAwareTwoPane` and `TabletopLayout` mark each pane as a traversal group, so assistive technology reads the first pane before the second, and the top before the bottom. Sizes and positions do not change.

## [1.4.1] - 2026-11-09

### Added

- Docs: a guide for migrating from `androidx.window`, recipes for a navigation suite and for drag and drop across panes, and reference entries for `crease-cover`, `crease-test` and `crease-adaptive`. `scripts/check-reference.py` fails CI when a public symbol has no reference entry.
- Web demo: examples for the outer display (`CoverDisplayState`) and for `rememberCameraDirections()`, a "try this" line on every example, and a browser test of each example at desktop and phone sizes.

## [1.4.0] - 2026-11-09

### Added

- `crease-adaptive`, a fourth artifact (`io.github.jantursky:crease-adaptive`) for Material3 adaptive layouts: `rememberWindowAdaptiveInfo()` returns a `WindowAdaptiveInfo` whose posture comes from Crease, `FoldState.toWindowPosture()` converts a fold state, and `rememberFoldLayoutClass()` combines the window size class and the Crease posture. `crease` and `crease-cover` do not depend on the adaptive library.

## [1.3.0] - 2026-10-28

### Added

- `rememberFoldStateFlow()` returns the fold state as a `StateFlow` for view-models and other code outside composition, `StateFlow<FoldState>.postures()` emits the posture only when it changes, and `rememberPostureTransition()` gives the posture before the latest change and the current one. `kotlinx-coroutines-core` is now an `api` dependency.

## [1.2.0] - 2026-10-28

### Added

- `crease-test`, a third artifact (`io.github.jantursky:crease-test`) for tests: `ComposeUiTest.setContentWithFold()` composes content under a fold state and returns a `FoldController`, whose `update`, `moveTo` and `play` change the state while the composition stays alive, so remembered state survives. `FoldStatePresets.Seamless` and `FoldStatePresets.Divided` build a state for every posture.

## [1.1.0] - 2026-10-24

### Added

- `crease-cover`, a second artifact (`io.github.jantursky:crease-cover`): `rememberCoverDisplayState()` reports whether the outer display of a foldable can show content (`Unsupported`, `Unavailable`, `Available`, `Active`), and `CoverDisplay` shows a composable there. On iOS 27.1 it registers a camera capture scene accessory, which the system presents only with an active camera session. On Android it presents on the rear display area through WindowManager. `ProvideCoverDisplayState` feeds a fixed state to previews and tests. `rememberCameraDirections()` reports which cameras face the viewer on the current display, through `AVCaptureDeviceDirectionCoordinator` on iOS 27.1, and `null` elsewhere. The iOS and Android presentation and the camera directions are not tested on a device.

## [1.0.0] - 2026-10-23

### Added

- Hinge state on Android foldables and iPhone Duo: `rememberHinge()` and `rememberFoldState()` give a `Hinge` with its `HingeStatus` (`Closed`, `PartiallyOpen`, `FullyOpen`) and, where the device has a sensor, its angle in degrees.
- Fold geometry: a `Fold` has bounds in window pixels, an orientation, and flags for whether it separates content and whether it occludes it. `FoldState` lists the folds and the camera cutouts, and gives the `Posture` (`Closed`, `Flat`, `Book`, `Tabletop`).
- `FoldState.closed()`, `FoldState.flat()`, `FoldState.book()` and `FoldState.tabletop()` build a state for previews and tests, and `ProvideFoldState` supplies one to a part of the composition tree.
- `FoldAwareTwoPane` splits its content at a separating fold, with a `TwoPaneFallback` (`FirstOnly`, `SideBySide`, `Stacked`) for when there is no fold.
- `TabletopLayout` shows its top and bottom content above and below a tabletop fold, and a flat layout otherwise.
- `Modifier.avoidFold()` keeps an element's content on the larger side of a separating fold.
- Targets: Android, iOS (iPhone Duo), JVM and wasmJs. JVM and wasmJs report no hinge unless a state is provided.

[Unreleased]: https://github.com/jantursky/crease/compare/1.10.1...HEAD
[1.10.1]: https://github.com/jantursky/crease/compare/1.10.0...1.10.1
[1.10.0]: https://github.com/jantursky/crease/compare/1.7.0...1.10.0
[1.7.0]: https://github.com/jantursky/crease/compare/1.6.0...1.7.0
[1.6.0]: https://github.com/jantursky/crease/compare/1.5.0...1.6.0
[1.4.1]: https://github.com/jantursky/crease/compare/1.4.0...1.4.1
[1.4.0]: https://github.com/jantursky/crease/compare/1.3.0...1.4.0
[1.3.0]: https://github.com/jantursky/crease/compare/1.2.0...1.3.0
[1.2.0]: https://github.com/jantursky/crease/compare/1.1.0...1.2.0
[1.1.0]: https://github.com/jantursky/crease/compare/1.0.0...1.1.0
[1.0.0]: https://github.com/jantursky/crease/releases/tag/1.0.0
