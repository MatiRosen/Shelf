## Compose leaves off-screen children out of the accessibility tree, so ATF flags cut list items

- id: compose-leaves-off-screen-children-out-of-the-accessibility-20261213-191231
- type: knowledge
- status: active
- platform: android
- area: accessibility
- date: 2026-12-13
- verified: 2026-12-13

A merged, clickable card has no text of its own in its AccessibilityNodeInfo: its title and price come from child nodes. Compose leaves children that are entirely off screen out of the accessibility tree (a full card had 3 children, a card cut by the bottom edge had 1), so ATF's SpeakableTextPresentCheck reports the cut card as a button without a label. The same card passes when it is fully on screen. ShelfRoborazzi suppresses only that check and only on nodes whose visible bounds are smaller than their layout; an unlabeled button that is fully on screen still fails. Measured with Compose BOM 2026.12.00 and ATF 4.1.1.

### Files
- app/src/test/kotlin/com/rosenlabs/shelf/core/testing/ShelfRoborazzi.kt
