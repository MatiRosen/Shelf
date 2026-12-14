## Exchange rate is its own feature package, shared through its domain

- id: exchange-rate-is-its-own-feature-package-shared-through-its-20261213-063114
- type: architecture_decision
- status: active
- platform: android
- area: architecture
- date: 2026-12-13
- verified: 2026-12-13

### Decision
`feature/exchangerate` has `domain`, `data` and `di`, and no `presentation`.
- `domain`: `ExchangeRate`, `ExchangeRateRepository`, `BestBuyRatePolicy` (pure: provider filter, median band, lowest ask), `ReferenceRateProvider`, and the use cases that refresh and observe the rate.
- Refreshing fetches every quote, picks one with the policy and stores only the chosen rate in Room.
- The catalog, and later the cart, use it through its domain only.

### Reason
The rate changes for reasons that have nothing to do with the catalog (rule 7), and the cart reuses it without depending on the catalog.

### Decided by
The user, on 2026-12-13, accepting Claude's recommendation (the alternative was keeping it inside the catalog).
