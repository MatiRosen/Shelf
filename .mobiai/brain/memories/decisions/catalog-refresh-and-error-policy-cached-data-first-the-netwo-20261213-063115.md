## Catalog refresh and error policy: cached data first, the network only refreshes

- id: catalog-refresh-and-error-policy-cached-data-first-the-netwo-20261213-063115
- type: architecture_decision
- status: active
- platform: android
- area: catalog
- date: 2026-12-13
- verified: 2026-12-13

### Decision
- Products and the exchange rate refresh in parallel each time the catalog opens, and on pull-to-refresh. No throttle.
- **With cached data:** show it at once. A failed refresh shows a snackbar ("couldn't update") with Retry. The rate line says "offline", with Retry, when the rate comes from the cache after a refresh that failed for lack of connection. Other rate failures show only in the snackbar. (This narrowing was proposed with the catalog plan and approved with it on 2026-12-13.)
- **Without cached data:** full-screen loading. On failure, a full-screen error with Retry.
- **Two error messages:** no connection (I/O failure or timeout), and something went wrong (HTTP error or an invalid body).
- A refresh replaces the products table in one transaction, so products the API no longer returns are removed.

### Reason
Room is the single source of truth (rule 12). The network only refreshes it.

### Decided by
The user, on 2026-12-13, accepting Claude's recommendation.
