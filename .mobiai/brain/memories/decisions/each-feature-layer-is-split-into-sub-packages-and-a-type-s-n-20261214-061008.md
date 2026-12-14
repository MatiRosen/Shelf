## Each feature layer is split into sub-packages, and a type's name says which

- id: each-feature-layer-is-split-into-sub-packages-and-a-type-s-n-20261214-061008
- type: architecture_decision
- status: active
- platform: android
- area: architecture
- date: 2026-12-14
- verified: 2026-12-14

### Decision
Inside a feature, `data` has `remote` (API services, DTOs) and `local` (entities, DAOs, the feature's database
interface, migrations), with mappers and repository implementations at its root. `domain` has only `model`,
`repository` and `usecase`, and no files of its own. `presentation` has one package per screen (`catalog.presentation.list`,
`catalog.presentation.detail`, `cart.presentation.screen`, `cart.presentation.controls`) and keeps the feature's
navigation and what its screens share at its root. Tests live in the package of what they test.

The end of a type's name fixes its package: `*UseCase` in `domain.usecase`, a domain `*Repository` in
`domain.repository`, `*Api` and `*Dto` in `data.remote`, `*Entity`, `*Dao` and a feature's `*Database` in
`data.local`, a `*ViewModel` in a `presentation.<screen>` package. Interfaces that `data` implements and that are not
repositories (`ReferenceRateProvider`) go in `domain.repository` too.

### Why
With every file of a layer in one package, the catalog's `presentation` held 21 files and its `domain` 12: a reader
had to open them to see which were the list screen, the detail screen or the use cases. The sub-packages make the
folders say it. Konsist checks the layout (`LayerRules.packageViolation`) and the placement by name
(`NamingRules`), for classes and interfaces, so a new file cannot drift.

### Decided by
The user, on 2026-12-14, for v1.0.0, choosing the scheme Claude proposed. Moves only: no behavior changed.

### Files
- app/src/test/kotlin/com/rosenlabs/shelf/architecture/LayerRules.kt
- app/src/test/kotlin/com/rosenlabs/shelf/architecture/NamingRules.kt
- CLAUDE.md
