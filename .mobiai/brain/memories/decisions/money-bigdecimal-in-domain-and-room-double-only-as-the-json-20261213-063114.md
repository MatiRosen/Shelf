## Money: BigDecimal in domain and Room, Double only as the JSON wire type in DTOs

- id: money-bigdecimal-in-domain-and-room-double-only-as-the-json-20261213-063114
- type: architecture_decision
- status: active
- platform: android
- area: pricing
- date: 2026-12-13
- verified: 2026-12-13

### Decision
- Domain amounts are `Money(amount: BigDecimal, currency)` in `core.domain`, so USD and ARS cannot be mixed by mistake.
- DTO fields keep the type the JSON gives (`Double`). The mapper converts once with `core.network.toExactDecimal()`: `toBigDecimal()` goes through the shortest decimal string, so `109.95` arrives as exactly `109.95`, and trailing zeros are stripped (`64.0` becomes `64`). No custom serializer and no hand-written parsing.
- Room stores amounts as `TEXT` (`BigDecimal.toPlainString()`) with a TypeConverter in `core.database`. Exchange rates have 8 or more decimals, so cents in a `Long` would not fit.
- Amounts are rounded to 2 decimals, `HALF_UP`, only when displayed. `Double` never takes part in arithmetic.
- `products.priceUsdCents` (schema version 2) holds the USD price in cents, rounded `HALF_UP`, as a sort key only: SQLite cannot order the exact `TEXT`. Prices are always read from `priceUsd`.

### Reason
Exact arithmetic wherever it matters, with no custom parsing code. A mapper test with the 20 real FakeStore prices proves the conversion.

### Decided by
The user, on 2026-12-13, who chose the option without custom parsing over a `BigDecimal` serializer that Claude had first proposed.
