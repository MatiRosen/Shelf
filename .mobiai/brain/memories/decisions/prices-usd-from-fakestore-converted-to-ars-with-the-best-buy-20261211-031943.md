## Prices: USD from FakeStore converted to ARS with the best buy rate from comparadolar.ar

- id: prices-usd-from-fakestore-converted-to-ars-with-the-best-buy-20261211-031943
- type: architecture_decision
- status: active
- platform: android
- area: pricing
- date: 2026-12-11
- verified: 2026-12-11

### Decision
FakeStore prices are in US dollars. The app shows them in Argentine pesos, converted with the best rate available to buy dollars today:
- **Source:** `GET https://api.comparadolar.ar/usd` returns one entry per provider, with `slug`, `ask`, `url` and `slowChange`.
- **Which providers count:** ignore those with `slowChange = true`, without a `url`, without a positive `ask`, or blacklisted (`brubank`, `bbva`, the same list comparadolar's own site uses).
- **Outliers:** take the median `ask` and drop providers more than 15% away from it.
- **Rate:** the lowest remaining `ask` is the rate.
- **Offline:** the last rate is stored in Room with the time it was fetched, so prices still show offline. The UI says which rate it uses and when it was last updated.
- **Money:** never `Double`. Amounts use exact decimal arithmetic and are rounded to 2 decimals only for display.

### Reason
Showing a USD amount with a peso sign would be wrong. A live rate makes the conversion honest. The provider filter and the median band avoid stale or broken quotes.
