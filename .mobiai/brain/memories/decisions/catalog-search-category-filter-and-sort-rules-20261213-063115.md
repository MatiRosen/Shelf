## Catalog search, category filter and sort rules

- id: catalog-search-category-filter-and-sort-rules-20261213-063115
- type: architecture_decision
- status: active
- platform: android
- area: catalog
- date: 2026-12-13
- verified: 2026-12-13

### Decision
- **Search:** title only, substring, ignoring case and accents. Combined with the category filter (AND). No debounce: it runs over about 20 items in memory.
- **Category filter:** single-select chips with "All". Categories come from the cached products, not from `/products/categories`. Display names are string resources keyed by slug (`jewelery` → "Jewelry"/"Joyería"). An unknown slug is shown capitalized.
- **Sort:** A–Z (the default), Z–A, lowest price first, highest price first, in a dropdown. Price order uses the USD price: it gives the same order as ARS and works without a rate.
- **State:** the query, category and sort survive rotation and process death (`SavedStateHandle`), and reset on a new app launch.
- **Empty states:** "the catalog is empty" when the API returns no products, and "no results" with a Clear filters button when the search or filter matches nothing.
- Filtering and sorting run in a domain use case (rule 6).

### Decided by
The user, on 2026-12-13, accepting Claude's recommendations.
