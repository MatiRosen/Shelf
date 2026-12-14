## Release scope: v1.0.0 catalog with product detail and cart, v1.1.0 sales, stock and product admin

- id: release-scope-v1-0-0-catalog-with-product-detail-and-cart-v1-20261213-063114
- type: architecture_decision
- status: active
- platform: android
- area: scope
- date: 2026-12-13
- verified: 2026-12-13
- supersedes: release-scope-v1-0-0-core-catalog-and-cart-v1-1-0-sales-stoc-20261211-031943

### Decision
- **v1.0.0:** product list (photo, title, price in ARS), a **product detail screen**, category filter and search, sorting (alphabetical and by price), and a cart with add, remove, delete and clear. The cart is persisted in Room. It also includes loading, error with retry and empty states, an offline catalog cache, dark mode, accessibility, Spanish and English, layouts for phone and tablet, CI, and unit, UI and screenshot tests.
- **v1.1.0:** a best-sellers section ordered by units sold, product stock that can be loaded, and creating and editing products, including prices.

### Reason
v1.1.0 needs things v1.0.0 does not:
- Best sellers need sales, so a checkout flow.
- Stock and product editing need the local database to become the owner of product data (see the FakeStore knowledge note).

Shipping v1.0.0 first keeps `main` releasable at every step and the first version small enough to do well. v1.1.0 is designed after v1.0.0 is released.

The product detail was added on 2026-12-13. It gives the full description and the rating a place, and on wide screens it is the detail pane of the catalog's list-detail layout. FakeStore has one image per product, so the detail shows that image large, not a gallery.

### Decided by
The user, on 2026-12-13. Claude had recommended leaving the detail out of v1.0.0.
