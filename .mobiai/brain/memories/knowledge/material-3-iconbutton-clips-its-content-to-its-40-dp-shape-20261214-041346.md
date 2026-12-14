## Material 3 IconButton clips its content to its 40 dp shape

- id: material-3-iconbutton-clips-its-content-to-its-40-dp-shape-20261214-041346
- type: knowledge
- status: active
- platform: android
- area: compose
- date: 2026-12-14
- verified: 2026-12-14

### Fact
In Material 3 1.5.0, `IconButton` is a `Box` with `.size(40.dp).clip(shape)` (IconButton.kt, line 249), so anything in its content that reaches past the 40 dp circle is cut. A `BadgedBox` inside it loses the right side of a wide badge: "99+" showed as "99".

### What we do
The cart button draws its badges over the button, outside it, on an empty box the icon's size (`CartBadges` in CartButton.kt). Badges have no pointer input, so taps reach the button under them.

### Testing it
`getUnclippedBoundsInRoot()` ignores clipping, so a test of where a badge sits passes even when it is cut. Compare it with `getBoundsInRoot()`, which applies the clips of the layers above: they differ when the badge is cut (`CartControlsTest`).

### Files
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/presentation/CartButton.kt
- app/src/test/kotlin/com/rosenlabs/shelf/feature/cart/presentation/CartControlsTest.kt
