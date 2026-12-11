## Release scope: v1.0.0 core catalog and cart, v1.1.0 sales, stock and product admin

- id: release-scope-v1-0-0-core-catalog-and-cart-v1-1-0-sales-stoc-20261211-031943
- type: architecture_decision
- status: active
- platform: android
- area: scope
- date: 2026-12-11
- verified: 2026-12-11

### Decision
- **v1.0.0:** product list (photo, title, price in ARS), category filter and search, sorting (alphabetical and by price), and a cart with add, remove, delete and clear. The cart is persisted in Room. It also includes loading, error with retry and empty states, an offline catalog cache, dark mode, accessibility, Spanish and English, layouts for phone and tablet, CI, and unit, UI and screenshot tests.
- **v1.1.0:** a best-sellers section ordered by units sold, product stock that can be loaded, and creating and editing products, including prices.

### Reason
v1.1.0 needs things v1.0.0 does not:
- Best sellers need sales, so a checkout flow.
- Stock and product editing need the local database to become the owner of product data (see the FakeStore knowledge note).

Shipping v1.0.0 first keeps `main` releasable at every step and the first version small enough to do well. v1.1.0 is designed after v1.0.0 is released.
