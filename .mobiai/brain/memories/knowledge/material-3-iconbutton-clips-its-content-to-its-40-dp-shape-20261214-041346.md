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
The cart button lays out the icon button and its badges itself (`CartButton` in CartButton.kt): the badges are siblings drawn over the button, within its 48 dp. Badges have no pointer input, so taps reach the button under them. Outside an icon button, `BadgedBox` keeps a badge in bounds only under `Modifier.badgeBounds()`, which is internal (navigation bar, rail, tabs): at the end of a top bar, "99+" went past the screen at 130% font.

### Testing it
`getUnclippedBoundsInRoot()` ignores clipping, so a test of where a badge sits passes even when it is cut. Compare it with `getBoundsInRoot()`, which applies the clips of the layers above: they differ when the badge is cut (`CartControlsTest`).

### Files
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/presentation/controls/CartButton.kt
- app/src/test/kotlin/com/rosenlabs/shelf/feature/cart/presentation/controls/CartControlsTest.kt
