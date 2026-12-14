## Test that text fits with GraphicsMode NATIVE: Robolectric's default measures it too narrow

- id: test-that-text-fits-with-graphicsmode-native-robolectric-s-d-20261214-025325
- type: testing_pattern
- status: active
- platform: android
- area: compose-tests
- date: 2026-12-14
- verified: 2026-12-14

### Pattern
A test that checks whether text fits (a price on one line, a badge inside the screen) runs with `@GraphicsMode(GraphicsMode.Mode.NATIVE)` and a real device size (`@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)`). Read the line count through `SemanticsActions.GetTextLayoutResult`, and the bounds with `getUnclippedBoundsInRoot()`: `boundsInRoot` is clipped to the window and hides an overflow.

### Why
With Robolectric's default (legacy) graphics, text measures narrower than on a phone. On 2026-12-13 the cart's button beside the card's price broke "ARS 1,140,495.00" over two lines in the native screenshots, while the same check in a plain UI test passed. Under `NATIVE` the test failed (2 lines) until the fix.

### Files
- app/src/test/kotlin/com/rosenlabs/shelf/feature/catalog/presentation/list/CatalogScreenTest.kt
- app/src/test/kotlin/com/rosenlabs/shelf/feature/cart/presentation/controls/CartControlsTest.kt
