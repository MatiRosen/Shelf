## Catalog card and product detail content, with the cart's controls

- id: catalog-card-and-product-detail-content-with-the-cart-s-cont-20261214-025244
- type: architecture_decision
- status: active
- platform: android
- area: catalog
- date: 2026-12-14
- verified: 2026-12-14
- supersedes: catalog-card-and-product-detail-content-20261213-063115

### Decision
- **Card:** photo, title (2 lines, ellipsis) and price in ARS. No rating, USD price or category.
- **The card's cart button:** an "add one" tonal icon button over the photo's bottom-end corner, with a badge of the units in the cart. Disabled at 99.
- **Detail:** the photo large (no zoom), the full title, the price in ARS, then the cart's control ("Add to cart", and once the product is in the cart a `− 2 +` stepper), the translated category, the rating (rate and count) and the full description.
- The catalog gets the cart's controls through `CatalogCartSlots`, which the app shell fills (see the note on features without cycles).
- The detail reads the product from Room by id, so it works offline and does not depend on FakeStore's 200-with-empty-body for missing ids. If the product stops being on sale while it is open, it shows "product not available".

### Reason
The cart's design session put the card's button beside the price. The screenshots showed that on a phone the 48 dp button left too little width, and a long price broke in the middle of the number ("ARS 1,140,495" / ".00"). Over the photo, the button leaves the price the card's whole width and keeps every card the same height. `CatalogScreenTest` checks that the longest sample price stays on one line.

### Decided by
The user, on 2026-12-13, accepting Claude's recommendations. The button's move over the photo was Claude's fix after the screenshots, made while carrying out the approved plan.

### Files
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/presentation/list/CatalogGrid.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/presentation/detail/ProductDetailScreen.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/presentation/CatalogCartSlots.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/presentation/controls/CartControls.kt
