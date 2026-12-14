## Release scope: v1.0.0 catalog, detail and cart; v1.1.0 sales, purchase history, stock and product admin

- id: release-scope-v1-0-0-catalog-detail-and-cart-v1-1-0-sales-pu-20261214-025308
- type: architecture_decision
- status: active
- platform: android
- area: scope
- date: 2026-12-14
- verified: 2026-12-14
- supersedes: release-scope-v1-0-0-catalog-with-product-detail-and-cart-v1-20261213-063114

### Decision
- **v1.0.0:** product list (photo, title, price in ARS), a product detail screen, category filter and search, sorting (alphabetical and by price), and a cart with add, remove, delete and clear. The cart is persisted in Room. It also includes loading, error with retry and empty states, an offline catalog cache, dark mode that follows the system's, accessibility, Spanish and English, layouts for phone and tablet, CI, and unit, UI and screenshot tests.
- **v1.1.0:** checkout, a best-sellers section ordered by units sold, a purchase history with the price of the day of each purchase, product stock that can be loaded, and creating and editing products, including prices. Also an onboarding, and a choice of light, dark or the system's theme inside the app.

### Reason
v1.1.0 needs things v1.0.0 does not:
- Best sellers and the purchase history need sales, so a checkout flow. A purchase keeps the price it was paid at, while the cart always shows today's price.
- Stock and product editing need the local database to become the owner of product data (see the FakeStore knowledge note).

Shipping v1.0.0 first keeps `main` releasable at every step and the first version small enough to do well. v1.1.0 is designed after v1.0.0 is released.

The product detail was added on 2026-12-13. It gives the full description and the rating a place, and on wide screens it is the detail pane of the catalog's list-detail layout. FakeStore has one image per product, so the detail shows that image large, not a gallery.

### Decided by
The user, on 2026-12-13. Claude had recommended leaving the detail out of v1.0.0. The purchase history was added in the cart's design session. On 2026-12-14 the user put the onboarding and the in-app theme choice in v1.1.0, so v1.0.0 ships sooner.
