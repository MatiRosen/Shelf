## Catalog card and product detail content, with the cart's row under the price

- id: catalog-card-and-product-detail-content-with-the-cart-s-row-20261214-035342
- type: architecture_decision
- status: active
- platform: android
- area: catalog
- date: 2026-12-14
- verified: 2026-12-14
- supersedes: catalog-card-and-product-detail-content-with-the-cart-s-cont-20261214-025244

### Decision
- **Card:** photo, title (2 lines, ellipsis), price in ARS, then the cart's row. No rating, USD price or category.
- **The card's cart row:** under the price, as wide as the card and at least 48 dp tall; placeholder cards reserve it. "Add" while the product is not in the cart (TalkBack reads "Add <title> to cart": the slot passes the title with the id, so the cards' buttons do not all sound the same), then a `− 2 +` stepper of the same height, so the card keeps its size; `+` is disabled at 99. Its buttons take the surface's color.
- **Detail:** the photo large (no zoom), the full title, the price in ARS, then the cart's control ("Add to cart", and once the product is in the cart a `− 2 +` stepper), the translated category, the rating (rate and count) and the full description.
- The catalog gets the cart's controls through `CatalogCartSlots`, which the app shell fills (see the note on features without cycles). The card's stepper has its own test tags (`cardAddOne`, ...): a tablet shows a product's card and its detail at once.
- The detail reads the product from Room by id, so it works offline and does not depend on FakeStore's 200-with-empty-body for missing ids. If the product stops being on sale while it is open, it shows "product not available".

### Reason
The cart's design session put the card's button beside the price, where the 48 dp button left too little width and a long price broke in the middle of the number ("ARS 1,140,495" / ".00"). Claude then moved it over the photo's corner. Trying the app, the user turned that down, because a photo with a dark background would hide it, and asked for the stepper on the card once the product is in the cart. Tonal buttons faded into the grey card and vanished on a selected one, which already has the tonal color, so the card's buttons take the surface's color.

`CatalogScreenTest` checks that the row is under the price, that the longest sample price stays on one line and that a card keeps its height when its product is in the cart. `CartControlsTest` checks that "Agregar" fits the narrowest card (136 dp inside) with the real font.

### Decided by
The user: the card's content on 2026-12-13, and the row under the price with the stepper on 2026-12-14, after trying the app. The surface color was Claude's fix after seeing a selected card on the tablet.

### Files
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/presentation/list/CatalogGrid.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/presentation/detail/ProductDetailScreen.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/presentation/CatalogCartSlots.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/presentation/controls/CartControls.kt
