## Reference rate of ARS 1650 per USD when no live rate was ever fetched

- id: reference-rate-of-ars-1650-per-usd-when-no-live-rate-was-eve-20261213-063114
- type: architecture_decision
- status: active
- platform: android
- area: pricing
- date: 2026-12-13
- verified: 2026-12-13

### Decision
- When Room has never had a real rate (first launch offline, or comparadolar down), prices use a **reference rate of ARS 1650 per USD**.
- Domain interface `ReferenceRateProvider`. `BundledReferenceRateProvider` in `feature.exchangerate.data` returns the value, bound with `@Binds` in `feature.exchangerate.di`.
- A real rate, however old, always wins. The reference rate is never stored in Room.
- The rate line says it is a reference rate with no live quote, and offers Retry.

### Reason
The catalog always shows a price in pesos. The interface is the seam for a remotely configured value (a feature flag or Remote Config): binding another implementation changes no use case and no UI. It is not done now to keep Firebase out of v1.0.0.

### Revisit
With the no-Firebase decision: when Remote Config arrives, bind a `RemoteConfigReferenceRateProvider`.

### Decided by
The user, on 2026-12-13 (the default value and the idea of making it configurable later). Claude had proposed showing "price not available"; the provider interface was Claude's proposal for the user's idea, and the user accepted it.
