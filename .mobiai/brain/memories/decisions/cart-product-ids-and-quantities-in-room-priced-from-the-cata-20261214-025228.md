## Cart: product ids and quantities in Room, priced from the catalog's products

- id: cart-product-ids-and-quantities-in-room-priced-from-the-cata-20261214-025228
- type: architecture_decision
- status: active
- platform: android
- area: cart
- date: 2026-12-14
- verified: 2026-12-14

### Decision
- `cart_items` holds `productId`, `quantity` and `addedAt` only. Title, photo and price come from the catalog's `products` table, the source of truth, priced with today's rate: a cart shows today's price, never a copy. Lines keep the order they were added in (`addedAt`, then `productId`).
- The cart is local only: FakeStore's `/carts` does not store writes (see the FakeStore knowledge note). No network, no pull to refresh.
- At most 99 units per product, a domain rule (`CartItem.MAX_QUANTITY`).
- `ObserveCartUseCase` combines the cart's items, the catalog's `ProductRepository.observeProducts(ids)` and the exchange rate in the domain. There is no SQL join across features.
- `CartRepository.update(productId, change)` runs read-change-write in one Room transaction and returns the item as it was, so the removal use cases know when the last unit left and can offer undo.
- Two schema versions, one per feature: version 3 adds `products.discontinued` (the catalog's `MIGRATION_2_3`), version 4 adds `cart_items` (the cart's `MIGRATION_3_4`). `addShelfMigrations()` gives the app's builder and the migration tests the same list.
- A write Room refuses (`SQLiteException`, a full disk) is `DataError.UNEXPECTED`. The cart screen says "Couldn't update the cart"; the catalog's controls show nothing, and the count does not change.
- The domain model is `PricedCart`, like the catalog's `PricedProduct`. Both cart ViewModels map it on the injected `@DefaultDispatcher`.

### Reason
One source of truth for products and prices. A copy in the cart would go stale when FakeStore or the rate change.

### Decided by
The user, on 2026-12-13, in the cart's design session and in the plan's review, accepting Claude's recommendations.

### Files
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/domain/usecase/ObserveCartUseCase.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/domain/model/CartItem.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/data/local/CartDao.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/cart/data/local/CartMigrations.kt
