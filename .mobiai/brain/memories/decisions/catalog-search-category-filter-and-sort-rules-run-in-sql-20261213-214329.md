## Catalog search, category filter and sort rules, run in SQL

- id: catalog-search-category-filter-and-sort-rules-run-in-sql-20261213-214329
- type: architecture_decision
- status: active
- platform: android
- area: catalog
- date: 2026-12-13
- verified: 2026-12-13
- supersedes: catalog-search-category-filter-and-sort-rules-20261213-063115

### Decision
- **Search:** title only, by substring, ignoring case, accents and surrounding spaces. A product matches when its title's search key (`toSearchKey()`: trimmed, accents removed with NFD, lowercase) contains the search's. It combines with the category filter (AND).
- **In SQL:** `products.searchTitle` stores each title's search key (schema version 2). `ProductSearchDao` matches `searchTitle LIKE :pattern ESCAPE '\'`. The repository escapes `\`, `%` and `_` in the search, so they match literally.
- **Debounce:** the search applies 300 ms after the last keystroke. The field shows each letter at once. A restored search (process death), a cleared field, a category and an order apply at once.
- **Category filter:** single-select chips with "All". Categories come from the cached products (`SELECT DISTINCT category`, with an index on `category`), not from `/products/categories`. Display names are string resources keyed by slug, and an unknown slug is shown capitalized.
- **Sort:** A–Z (the default), Z–A, lowest price first, highest price first. Title order uses the search key. Price order uses `priceUsdCents` (USD, rounded half up): the same order as ARS, and available without a rate. Every order ends with the id, so ties keep the id order and pages never overlap.
- **State:** the query, category and sort survive rotation and process death (`SavedStateHandle`) and reset on a new launch.
- **Empty states:** "the catalog is empty" when the API returns no products. "No results", with a Clear filters button, when nothing matches.
- `ProductRepositoryContract` runs the same cases against Room and the fake.

### Reason
The first version filtered about 20 products in memory with no debounce. The user required that nothing block the main thread with 10,000 products. So the rules stay the same, but run in SQLite, one page at a time. LIKE over a stored key was chosen over FTS4: FTS matches whole tokens or prefixes, not text inside a word.

### Decided by
The user, on 2026-12-13, approving the plan for the catalog search at scale. The rules are the ones the user accepted earlier that day.

### Files
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/domain/model/SearchKey.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/data/local/ProductSearchDao.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/data/OfflineFirstProductRepository.kt
- app/src/test/kotlin/com/rosenlabs/shelf/feature/catalog/domain/repository/ProductRepositoryContract.kt
