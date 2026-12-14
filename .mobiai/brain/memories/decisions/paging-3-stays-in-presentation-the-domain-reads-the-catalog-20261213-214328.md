## Paging 3 stays in presentation; the domain reads the catalog by position

- id: paging-3-stays-in-presentation-the-domain-reads-the-catalog-20261213-214328
- type: architecture_decision
- status: active
- platform: android
- area: catalog
- date: 2026-12-13
- verified: 2026-12-13

### Decision
- The catalog reaches the screen page by page with Paging 3, and Paging lives in presentation only.
- The domain reads pages by position: `GetCatalogPageUseCase(snapshot, offset, limit)` over `ProductRepository.find(query, offset, limit)`. It observes `CatalogSnapshot`s (the query's overview, the rate in use, a revision) with `ObserveCatalogSnapshotsUseCase`.
- Presentation owns `CatalogPagingSource` (positions as keys, `itemsBefore`/`itemsAfter`, jumps) and the `Pager`. `CatalogViewModel` exposes `Flow<PagingData<ProductItem>>` beside its `UiState`: the exception CLAUDE.md rule 2 names.
- A newer snapshot of the same query, or a new language, invalidates the source and reloads around the user. A new query starts a new `Pager`.
- `LayerRulesTest` "the domain never sees Paging" records it.

### Reason
`PagingData` is a loading strategy, not a business concept. `paging-common` is pure Kotlin, but it would be the domain's only `androidx` dependency and would tie the use cases to one UI library. Reading by position keeps the domain plain Kotlin, testable with the fake repository. One contract test runs against the fake and Room.

### Alternatives
`PagingData` in the domain, as some Google samples do. Rejected for the reason above.

### Decided by
The user, on 2026-12-13, choosing this option (B) after asking why Paging counted as Android code in the domain.

### Files
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/domain/usecase/GetCatalogPageUseCase.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/domain/usecase/ObserveCatalogSnapshotsUseCase.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/presentation/list/CatalogPagingSource.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/presentation/list/CatalogViewModel.kt
