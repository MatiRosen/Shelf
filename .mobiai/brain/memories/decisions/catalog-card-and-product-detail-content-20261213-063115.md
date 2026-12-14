## Catalog card and product detail content

- id: catalog-card-and-product-detail-content-20261213-063115
- type: architecture_decision
- status: active
- platform: android
- area: catalog
- date: 2026-12-13
- verified: 2026-12-13

### Decision
- **Card:** photo, title (2 lines, ellipsis) and price in ARS. No rating, USD price or category.
- **Cart controls:** the cart feature adds them to the card later and re-records the screenshots. How the shell fills them without the catalog importing the cart is decided with the cart.
- **Detail:** the photo large (no zoom), the full title, the price in ARS, the translated category, the rating (rate and count) and the full description.
- The detail reads the product from Room by id, so it works offline and does not depend on FakeStore's 200-with-empty-body for missing ids. If the product disappears in a refresh while it is open, it shows "product not available".

### Decided by
The user, on 2026-12-13, accepting Claude's recommendations.
