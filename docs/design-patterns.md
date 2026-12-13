# Design patterns

Shelf uses a pattern only where it solves a concrete problem (CLAUDE.md rule 8). This file lists each one: where it
is, why it is there and where it comes from. Each class also names its pattern in a KDoc line.

## Repository

- **Where:** `OfflineFirstProductRepository` and `OfflineFirstExchangeRateRepository`, behind `ProductRepository` and
  `ExchangeRateRepository` in each feature's `domain`.
- **Why:** the domain asks for products and dollar rates without knowing about Retrofit or Room. The implementations
  keep Room as the single source of truth and use the network only to refresh it (CLAUDE.md rule 12), which is what
  makes the catalog work offline.
- **Source:** Martin Fowler, *Patterns of Enterprise Application Architecture*. It is not in the
  [Refactoring Guru catalog](https://refactoring.guru/es/design-patterns/catalog), which covers the GoF patterns.

## Data Mapper

- **Where:** `ProductMappers.kt` and `ExchangeRateMappers.kt` in each feature's `data`.
- **Why:** DTOs and entities never leave `data` (rule 2). The mappers turn them into domain models at the boundary,
  and they are the one place where a JSON `Double` becomes an exact `BigDecimal`.
- **Source:** Martin Fowler, *Patterns of Enterprise Application Architecture*. Not in the Refactoring Guru catalog.

## Strategy

- **Where:** `ReferenceRateProvider` (domain), implemented by `BundledReferenceRateProvider` (data) and bound in
  `ExchangeRateModule`.
- **Why:** when no live dollar rate was ever fetched, prices use a reference rate. Today it ships with the app
  (ARS 1650). A remotely configured value can replace it by binding another implementation, with no change to the use
  cases or the UI.
- **Source:** [Strategy](https://refactoring.guru/es/design-patterns/strategy).

## Observer

- **Where:** the `Flow`s of `ProductRepository` (`observeChanges`, fed by Room's `InvalidationTracker`, and
  `observeProduct`), of `ExchangeRateRepository` and of their Room DAOs, collected by the use cases and the ViewModels.
  `ObserveCatalogSnapshotsUseCase` turns each change of the products or the rate into a new `CatalogSnapshot`, and the
  catalog's paging source reloads from it.
- **Why:** the screens subscribe to Room and are told about every change, whether it came from a refresh or, later,
  from the cart. Nothing polls and nothing has to remember to update the UI. The catalog's signal carries no products:
  it says that something changed, and the list reloads only the pages around the user.
- **Source:** [Observer](https://refactoring.guru/es/design-patterns/observer).
