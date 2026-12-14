## Screenshot coverage per screen

- id: screenshot-coverage-per-screen-20261213-063115
- type: testing_pattern
- status: active
- platform: android
- area: screenshots
- date: 2026-12-13
- verified: 2026-12-14

- **Full matrix** (light/dark × es/en × phone/tablet, 8 images each): the catalog list with content, the product detail, and the two-pane tablet layout (it counts as the tablet case of both); the cart with content.
- **Two combinations each** (phone light es, tablet dark en): loading, error, empty catalog, no results, the offline banner and the reference-rate banner; the empty cart, the cart with an unavailable product, the clear dialog, and the detail with the cart's stepper (`product_detail_in_cart`).
- **Extras** (phone light en): the list on a phone in landscape, and the list and the detail at 200% font scale; the cart in landscape, in the narrowest side panel (640×360 dp) and at 200%; the catalog with the cart's warning (`catalog_cart_warning`).
- The catalog's images show the cart's controls through `cartSlotsSample()`: product 1 in the cart on the phone's list and in its extras, "Add to cart" in the details, and an empty cart in the catalog's states.
- A screen with a dialog uses `captureScreenWithDialog`: the dialog is a window of its own (see the dialog testing note).
- Devices: `RobolectricDeviceQualifiers.Pixel7` and `RobolectricDeviceQualifiers.MediumTablet`; `+night` and `+es` qualifiers on top.

Decided by the user on 2026-12-13, accepting Claude's recommendation; the cart's images in the cart's design session. The full matrix for every state would be more than 60 images and would cover nothing new.
