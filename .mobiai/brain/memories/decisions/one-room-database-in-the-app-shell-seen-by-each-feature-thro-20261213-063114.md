## One Room database in the app shell, seen by each feature through its own interface

- id: one-room-database-in-the-app-shell-seen-by-each-feature-thro-20261213-063114
- type: architecture_decision
- status: active
- platform: android
- area: persistence
- date: 2026-12-13
- verified: 2026-12-14

### Decision
- `ShelfDatabase` lives in the app shell (root package), which may import every feature, and lists every feature's entities.
- Each feature's `data` declares a small interface with its DAOs (`CatalogDatabase { fun productDao() }`). `ShelfDatabase` implements them, and each feature's `di` module gets its DAOs from its own interface.
- The shell's Hilt module provides `ShelfDatabase` and binds those interfaces to it.
- `core.database` holds the shared TypeConverters (`BigDecimal`, `Instant`).
- The schema is exported (`room.schemaLocation`). Version bumps come with tested migrations.

### Reason
`core` must not import features (rule 3), and the `@Database` annotation has to list their entities. One database keeps one migration history for every feature. One database per feature would mean a migration history each, and no foreign keys between features. (The cart reads the catalog's products through the catalog's domain, not with an SQL join: see the cart's storage decision.)

### Decided by
The user, on 2026-12-13, accepting Claude's recommendation.
