## A Compose dialog is a window of its own: capture it with captureScreenRoboImage

- id: a-compose-dialog-is-a-window-of-its-own-capture-it-with-capt-20261214-025326
- type: testing_pattern
- status: active
- platform: android
- area: screenshots
- date: 2026-12-14
- verified: 2026-12-14

### Pattern
`onRoot()` fails with "Expected exactly '1' node but found '2'" while an `AlertDialog` is open: the dialog is a second window, with its own semantics root. `captureScreenWithDialog` captures every window with Roborazzi's `captureScreenRoboImage` and runs the accessibility checks on each root (`onAllNodes(isRoot())`).

### Where
The cart's clear dialog (`CartStatesScreenshotTest`, sample `CLEAR_DIALOG`).

### Files
- app/src/test/kotlin/com/rosenlabs/shelf/core/testing/ShelfRoborazzi.kt
