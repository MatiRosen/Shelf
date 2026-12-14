## Catalog refresh and error policy: a refresh marks products FakeStore drops as discontinued

- id: catalog-refresh-and-error-policy-a-refresh-marks-products-fa-20261214-025236
- type: architecture_decision
- status: active
- platform: android
- area: catalog
- date: 2026-12-14
- verified: 2026-12-14
- supersedes: catalog-refresh-and-error-policy-cached-data-first-the-netwo-20261213-063115

### Decision
- Products and the exchange rate refresh in parallel each time the catalog opens, and on pull-to-refresh. No throttle.
- **With cached data:** show it at once. A failed refresh shows a snackbar ("couldn't update") with Retry. The rate line says "offline", with Retry, when the rate comes from the cache after a refresh that failed for lack of connection. Other rate failures show only in the snackbar.
- **Without cached data:** full-screen loading. On failure, a full-screen error with Retry.
- **Two error messages:** no connection (I/O failure or timeout), and something went wrong (HTTP error or an invalid body).
- **What a refresh stores (changed with the cart):** in one transaction (`ProductDao.storeRefresh`), every product is marked discontinued, then the products FakeStore returned are upserted, on sale again. Nothing is deleted. The catalog's queries (the grid, the search, the count, the categories and the detail) leave discontinued products out; if FakeStore returns one again, it is back. The cart keeps reading them, to show its line as "No longer available".

### Reason
Room is the single source of truth (rule 12); the network only refreshes it. Before the cart, a refresh replaced the table and products FakeStore stopped returning were deleted. A cart line then had nothing to show: keeping them as discontinued lets the cart say the product is no longer available.

### Decided by
The user, on 2026-12-13: the error policy with the catalog, and the discontinued products in the cart's design session.

### Files
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/data/local/ProductDao.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/data/local/ProductSearchDao.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/data/local/ProductMigrations.kt
