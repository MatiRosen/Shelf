---
name: new-feature
description: Start a new Shelf feature the git flow way. Creates feature/<name> from develop, reads the Brain, plans with the MobiAI skills and lays out the feature/<name>/{data,domain,presentation,di} packages test-first. Use when the user asks to start, build or add a feature, screen or capability.
---

# Start a feature

Input: a short feature name in kebab case, for example `catalog`, `cart` or `product-detail`. The Kotlin package is the
name without dashes (`productdetail`).

## 1. Branch

```bash
git status --porcelain          # must be empty; if not, stop and ask what to do with the changes
git checkout develop
git pull --ff-only
git checkout -b feature/<name>
```

Never start a feature from `main` or from another feature branch.

## 2. Context

- `mobiai brain context`: honor every `active` decision. The release scope note says which version the feature belongs
  to. If it is not in the current version, say so before going on.
- Read `CLAUDE.md` again if this session has not.
- For what the feature should do, use `core:mobiai-mobile-brainstorming`. For the steps, use
  `core:mobiai-mobile-planning`. Agree the plan with the user before writing code.

## 3. Layout

Create only what the plan needs, in this order, each piece test-first (`core:mobiai-mobile-tdd`):

1. **domain**: models, repository interface, use cases.
2. **data**: DTOs, entities, DAO, API, mappers, repository implementation.
3. **di**: the Hilt module that binds the interfaces.
4. **presentation**: `UiState`, ViewModel, stateless screen, route, test tags.
5. **navigation**: the type-safe route in the app's navigation graph.

```
app/src/main/kotlin/com/rosenlabs/shelf/feature/<pkg>/
├── domain/
│   ├── model/         Product.kt
│   ├── repository/    ProductRepository.kt
│   └── usecase/       GetProductsUseCase.kt
├── data/              ProductMappers.kt, OfflineFirstProductRepository.kt
│   ├── remote/        FakeStoreApi.kt, ProductDto.kt
│   └── local/         ProductEntity.kt, ProductDao.kt
├── di/                CatalogModule.kt
└── presentation/      CatalogNavigation.kt
    └── list/          CatalogUiState.kt, CatalogViewModel.kt, CatalogScreen.kt, CatalogRoute.kt, CatalogTestTags.kt
app/src/test/kotlin/com/rosenlabs/shelf/feature/<pkg>/...   (same packages, plus fakes such as FakeProductRepository)
```

CLAUDE.md rule 3 says which package each kind of type goes in, and the architecture tests check it.

## Naming

| Kind | Convention |
|---|---|
| Use case | Verb first, `UseCase` suffix, one public `operator fun invoke`: `GetProductsUseCase` |
| Repository | Interface in `domain.repository`: `ProductRepository`. The implementation is named after how it works, never `Impl`: `OfflineFirstProductRepository` |
| Network | `FakeStoreApi` (Retrofit interface), DTOs end in `Dto` |
| Database | Entities end in `Entity`, DAOs in `Dao` |
| Mappers | Extension functions in `<Model>Mappers.kt`: `ProductDto.toDomain()`, `ProductEntity.toDomain()` |
| Screen | `CatalogScreen(state, onAction...)` is stateless with previews. `CatalogRoute` gets the ViewModel and wires it |
| Test tags | `object CatalogTestTags { const val PRODUCT_LIST = "catalog_product_list" }`, plus functions for list items |
| Test doubles | Hand-written fakes in test sources: `FakeProductRepository`. Mocks only at third-party boundaries |

## 4. Finish

- Check the whole branch against the Definition of done in `CLAUDE.md`.
- Use `core:mobiai-mobile-verification`. The `gh pr create` hook runs the tests again and blocks the PR if they fail.
- Run `/review-pr` and fix every blocker and major finding.
- Open the PR into `develop` with `core:mobiai-create-pr`, after the user confirms the push.
- Run `/ai-log`, every time. It decides whether the feature had something worth recording.
- Save new decisions and knowledge in the Brain.
