# Catalog Search at Scale Implementation Plan

> **For agentic workers:** Use `mobiai-mobile-executing-plans-with-subagents` (recommended) or `mobiai-mobile-executing-plans` to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Make the catalog's search, filter and sort work the same with 10,000 products as with FakeStore's 20: Room
filters, sorts and pages in SQL, the list loads page by page, and the search waits for a pause in the typing.

**Architecture:** The domain stays pure Kotlin. It defines the search rule (a normalized search key) and offers two
things: a `CatalogSnapshot` per query, renewed whenever the products or the rate change, and a use case that reads
one page of a snapshot, priced in pesos. `data` runs the rule in SQL over two derived columns (`searchTitle`,
`priceUsdCents`). Paging 3 lives only in `presentation`: a `PagingSource` reads pages through the use case, and the
ViewModel invalidates it when a new snapshot arrives.

**Tech Stack:** Room 2.8.5 (`InvalidationTracker.createFlow`, `MigrationTestHelper`), Paging 3.5.3 (`paging-common`,
`paging-compose`, `paging-testing`), kotlinx-coroutines `debounce`, Robolectric, Turbine.

**Platform:** Android

---

## Decisions this plan implements

| Decision | Who | Why |
|---|---|---|
| Paging 3 stays out of the domain. The domain reads pages by position; `presentation` owns the `PagingSource` and the `Pager` | The user, 2026-12-13 | `PagingData` is a loading strategy and screen state (`LoadState`), not a business concept, and the domain is pure Kotlin |
| Search with `LIKE '%key%'` over a normalized title column, not FTS4 | Recommended | It keeps today's rule: "pack" finds "Backpack". FTS4 matches whole words or word prefixes only |
| Schema version 2 with a tested migration that keeps the cache | Recommended | CLAUDE.md rule 12. The app on a phone keeps its products offline after the update |
| The paged products come as a `Flow<PagingData<ProductItem>>` beside the `UiState` | Recommended | `PagingData` is a stream that is collected, not a value. Rule 2 gets this exception written down |
| The search waits 300 ms after the last keystroke. An empty text, the first text, the category and the order apply at once | The user asked for a debounce; the values are recommended | Typing a word reads the catalog once. Clearing the field must not lag |
| A failed write to the cache is `DataError.UNEXPECTED` | Recommended | The UI already says "something went wrong" for it. No new error kind, no new strings |
| A refresh whose products repeat an id fails and keeps the cache | Recommended | It is a malformed answer, like the others `UNEXPECTED` covers |
| Nothing blocks the main thread: no work that grows with the catalog runs on it, and no disk or network access | The user, 2026-12-13 | 10,000 products must not freeze the app or cause an ANR. Verified on the phone with 10,000 products, before and after |

## Facts this plan relies on

All checked on 2026-12-13.

- FakeStore has no server paging or search. `GET /products?limit=3` returns 3 products, but `offset`, `page` and
  `skip` are ignored (always ids 1 to 3), and `title=` or `q=` return all 20. The app downloads the whole catalog and
  pages it locally.
- Room 2.8.5 has `InvalidationTracker.createFlow(vararg tables, emitInitialState = true): Flow<Set<String>>`, and
  `RoomDatabase.invalidationTracker` is public.
- Room's Gradle plugin copies the schemas into the instrumented tests' assets only (`copyRoomSchemasToAndroidTestAssets`).
  `MigrationTestHelper` on Robolectric needs them in the unit tests' assets.
- `paging-common` is pure Kotlin (multiplatform). `paging-compose` gives `collectAsLazyPagingItems()` and `itemKey`.
  `paging-testing` gives `TestPager` and `Flow<PagingData>.asSnapshot()`.
- `MainDispatcherRule` sets an `UnconfinedTestDispatcher` as Main. `runTest` shares its scheduler, so
  `advanceTimeBy` drives delays in `viewModelScope`.
- v1's tables: `products` and `exchange_rate`. No version of the app was released, but the user's phone has v1.
- Main thread: Room runs suspend DAO functions, `@Transaction` methods and `Flow` queries on its own executors, and
  Retrofit's suspend calls parse the JSON on OkHttp's threads. Today's catalog filters and sorts the whole list in
  memory on the main thread (`ObserveCatalogUseCase`, collected in `viewModelScope`); this plan removes that. The
  refresh still maps the whole answer (DTO to entity, now with a search key per title) on the caller's thread, which
  is the main thread.
- `PriceFormatter` builds a new `DecimalFormat` per call, so it is safe from any thread.
- detekt's `LongParameterList` flags constructors with 7 or more parameters; the ViewModel has 6.
- The app is debuggable, so `adb shell run-as com.rosenlabs.shelf` can read and replace its database.

## Design

**Search rule (domain).** `String.toSearchKey()`: trimmed, accents removed (NFD, `\p{Mn}`), lowercase with
`Locale.ROOT`. A product matches when its title's key contains the search's key and it is in the category (if any).
Orders: title by key, or price; ties always by id ascending. `CatalogQuery`'s KDoc states the rule.

**Columns (data).** `searchTitle = title.toSearchKey()` searches and sorts by title. `priceUsdCents` is the dollar
price in cents, rounded half up, used only to sort. The exact price is still `priceUsd` (TEXT). Index on `category`.

**Queries (data).** One `@Query` per order, sharing a `WHERE` fragment:
`(:category IS NULL OR category = :category) AND searchTitle LIKE :pattern ESCAPE '\'`. The repository builds the
pattern from the search key, with `\`, `%` and `_` escaped. `overview` reads the categories, the cache size and the
match count in one transaction. `observeChanges` is the products table's invalidation flow.

**Domain API.**

```kotlin
interface ProductRepository {
    fun observeChanges(): Flow<Unit>
    suspend fun overview(query: CatalogQuery): CatalogOverview
    suspend fun find(query: CatalogQuery, offset: Int, limit: Int): List<Product>
    fun observeProduct(id: Int): Flow<Product?>
    suspend fun refresh(): DataResult<Unit>
}
data class CatalogOverview(val categories: List<String>, val catalogSize: Int, val matchCount: Int)
data class CatalogSnapshot(val query: CatalogQuery, val overview: CatalogOverview, val rate: ExchangeRate, val revision: Int)
class ObserveCatalogSnapshotsUseCase  // (query) -> Flow<CatalogSnapshot>, a new revision per change of products or rate
class GetCatalogPageUseCase           // (snapshot, offset, limit) -> List<PricedProduct>
```

**Presentation.**

```
SavedStateHandle ─┬─ picks (raw) ─────────────────────────────┐
                  └─ query (search debounced) ─ snapshot ──────┼─> uiState: StateFlow<CatalogUiState>
                                                    │          │
                                                    └─ products: Flow<PagingData<ProductItem>>
                                                         one Pager per query; a new revision or a new
                                                         language invalidates its CatalogPagingSource
```

`CatalogBody.Products` becomes a `data object`: the body says *that* products match; the list comes from `products`.
The `PagingSource` keys are positions. Pages report `itemsBefore` and `itemsAfter` (placeholders on), so a reload
around the user's position keeps the list where it is. A placeholder cell stays empty until its page loads.

**The main thread.** It only renders and dispatches. What could grow with the catalog runs elsewhere:

| Work | Where it runs |
|---|---|
| Download and JSON parsing | OkHttp's threads (Retrofit) |
| Mapping the API's answer to entities, with a search key per title | `@DefaultDispatcher` (`withContext` in the repository) |
| Writing the cache, the migration, every query and count, the change flow | Room's executors |
| Reading a page, pricing it and turning it into cards | `@DefaultDispatcher` (`withContext` in the paging source) |
| On the main thread | The `UiState` (a few categories and numbers), and drawing the cards on screen |

`@DefaultDispatcher` is a qualifier in `core/dispatchers`, bound to `Dispatchers.Default` (CLAUDE.md rule 4: no
hard-coded dispatchers). Debug builds turn on `StrictMode` to log any disk or network access on the main thread.

## Scope

In: everything above, the Brain and docs updates, the PR description. Out: FTS, jumping to far pages
(`jumpThreshold`), scroll-to-top on a new query, a loading indicator for appended pages (Room answers in
milliseconds), seeding 10,000 products.

## Conventions for every task

- Branch `feature/catalog` (PR #6). Before each commit: `git config user.email` must print the author's personal git email.
- Commits: Conventional Commits, subject ≤ 72 characters, body in English, ending with only
  `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- Before a test run: `rm -rf app/build/kspCaches app/build/test-results/testDebugUnitTest`. Run `testDebugUnitTest`
  and `detekt` as separate Gradle invocations.
- Test paths below are under `app/src/test/kotlin/com/rosenlabs/shelf/`, production paths under
  `app/src/main/kotlin/com/rosenlabs/shelf/`.
- Never record screenshots on Windows. This plan changes no pixels: CI's comparison must stay green.

---

## Phase 0

### Task 0: Commit the plan

- [ ] **Step 1:** `git add docs/plans/2026-12-13-catalog-search-at-scale.md`
- [ ] **Step 2:** commit `docs(plans): plan the catalog search at scale`

### Task 0b: Measure today's catalog with 10,000 products

The baseline Task 13 compares with. No code changes.

> Ran on the author's phone on 2026-12-13. Device checks now run on the `shelf_phone` and `shelf_tablet` emulators
> (see the Brain note on the API 34 emulators): if this plan runs again, do Steps 1 to 3 on `shelf_phone`.

- [ ] **Step 1: Seed.** On the phone (the current build, schema v1): `am force-stop`, then copy `shelf.db`, `-wal`
  and `-shm` out with `run-as com.rosenlabs.shelf cat databases/<file>`. A Python script in the job's `tmp` folder
  (`sqlite3`, run with `-I`) replaces the `products` rows with 10,000: FakeStore's 20 titles with a number appended
  (`"<title> #<n>"`), the 4 categories in turn, prices from the 20 in turn; it checkpoints the WAL. The database
  goes back with `run-as ... sh -c 'cat > databases/shelf.db'`, and the `-wal` and `-shm` files are deleted.
- [ ] **Step 2: Measure** in airplane mode, so the refresh fails and the 10,000 stay. `dumpsys gfxinfo
  com.rosenlabs.shelf reset`, then, from a cold start: type "backpack" letter by letter, pick a category, change the
  order twice, fling to the bottom of the list. Record `dumpsys gfxinfo` (total and janky frames, 90th and 99th
  percentiles), every `Choreographer: Skipped N frames` line from `logcat`, and any ANR. Keep the numbers for the PR.
- [ ] **Step 3:** restore the phone: `svc power stayon false`, airplane mode off.

---

## Phase 1: Cache writes and the search key

### Task 1: A failed cache write is an unexpected error

**Files:**
- Modify: `feature/catalog/data/OfflineFirstProductRepository.kt`, `core/domain/DataResult.kt` (KDoc)
- Test: `feature/catalog/data/OfflineFirstProductRepositoryTest.kt`

- [ ] **Step 1: Write the failing test**

```kotlin
@Test
fun `a refresh the cache cannot store is an unexpected error and keeps the cached products`() = runTest {
    api.products = listOf(dto(1))
    repository.refresh()
    // Two products with one id break the primary key, so Room cannot store the answer.
    api.products = listOf(dto(2), dto(2))

    assertEquals(DataResult.Failure(DataError.UNEXPECTED), repository.refresh())
    repository.observeProduct(1).test { assertEquals(1, awaitItem()?.id) }
}
```

- [ ] **Step 2: Run it.** `./gradlew testDebugUnitTest --tests "*OfflineFirstProductRepositoryTest*"`.
  Expected: FAIL, `SQLiteConstraintException` thrown by `refresh()`.

- [ ] **Step 3: Implement**

```kotlin
override suspend fun refresh(): DataResult<Unit> =
    when (val result = networkResult { api.products() }) {
        is DataResult.Success -> store(result.value)
        is DataResult.Failure -> result
    }

/** Replaces the cache with [products]. A write Room refuses (a full disk, a repeated id) is an unexpected error. */
private suspend fun store(products: List<ProductDto>): DataResult<Unit> =
    try {
        dao.replaceAll(products.map { it.toEntity() })
        DataResult.Success(Unit)
    } catch (expected: SQLiteException) {
        DataResult.Failure(DataError.UNEXPECTED)
    }
```

Import `android.database.sqlite.SQLiteException`. `DataError.UNEXPECTED`'s KDoc becomes: "The server answered with an
error or with something the app cannot read or store." The `DataError` KDoc becomes "Why data could not be read or
stored." If detekt's `SwallowedException` still flags the catch, keep the name `expected` (its default allowed
pattern) or log it; do not suppress the rule.

- [ ] **Step 4: Run the test, then `testDebugUnitTest` and `detekt`.** Expected: PASS.
- [ ] **Step 5: Commit** `fix(catalog): report a cache the refresh cannot write as an error`

### Task 2: The search key is a domain function

**Files:**
- Create: `feature/catalog/domain/SearchKey.kt`
- Modify: `feature/catalog/domain/CatalogQuery.kt` (drop the private `searchKey`)
- Test: `feature/catalog/domain/SearchKeyTest.kt`

- [ ] **Step 1: Write the failing test**

```kotlin
package com.rosenlabs.shelf.feature.catalog.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchKeyTest {

    @Test
    fun `drops surrounding spaces, case and accents`() {
        assertEquals("cafe con leche", "  Café con LECHE ".toSearchKey())
    }

    @Test
    fun `keeps inner spaces and every other character`() {
        assertEquals("50% off_now", "50% Off_Now".toSearchKey())
    }

    @Test
    fun `the tilde of an ñ goes like any accent`() {
        assertEquals("nandu", "Ñandú".toSearchKey())
    }
}
```

- [ ] **Step 2: Run it.** Expected: FAIL to compile, `toSearchKey` is unresolved.

- [ ] **Step 3: Implement**

```kotlin
package com.rosenlabs.shelf.feature.catalog.domain

import java.text.Normalizer
import java.util.Locale

private val combiningMarks = Regex("\\p{Mn}+")

/**
 * This text as the catalog search compares it: without surrounding spaces, in lowercase and without accents, so
 * "  Café " and "cafe" have the same key. A product matches a search when its title's key contains the search's key.
 */
fun String.toSearchKey(): String =
    Normalizer.normalize(trim(), Normalizer.Form.NFD).replace(combiningMarks, "").lowercase(Locale.ROOT)
```

In `CatalogQuery.kt`, replace every `searchKey()` with `toSearchKey()`, and delete the private function, its regex
and the now unused imports.

- [ ] **Step 4: Run `testDebugUnitTest`.** Expected: PASS (`CatalogQueryTest` too).
- [ ] **Step 5: Commit** `refactor(catalog): make the search key a domain function`

### Task 3: The refresh maps its answer off the main thread

**Files:**
- Create: `core/dispatchers/DefaultDispatcher.kt`, `core/dispatchers/di/DispatchersModule.kt`
- Modify: `feature/catalog/data/OfflineFirstProductRepository.kt`, `ShelfApplication.kt`, `CLAUDE.md` (rule 11)
- Test: `core/testing/CountingDispatcher.kt`, `feature/catalog/data/OfflineFirstProductRepositoryTest.kt`

- [ ] **Step 1: Write the failing test.** A test dispatcher that runs blocks at once and counts them:

```kotlin
package com.rosenlabs.shelf.core.testing

import kotlinx.coroutines.CoroutineDispatcher
import kotlin.coroutines.CoroutineContext

/** Runs every block at once, on the caller's thread, and counts them: it shows what a class moves to its dispatcher. */
class CountingDispatcher : CoroutineDispatcher() {
    var dispatches = 0
        private set

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        dispatches++
        block.run()
    }
}
```

  In `OfflineFirstProductRepositoryTest`, the repository gets `dispatcher = CountingDispatcher()`, and:

```kotlin
@Test
fun `the refresh maps the answer on the CPU dispatcher, not on the caller's thread`() = runTest {
    api.products = (1..3).map { dto(it) }

    repository.refresh()

    assertTrue(dispatcher.dispatches > 0)
}
```

- [ ] **Step 2: Run it.** Expected: FAIL to compile (the repository takes no dispatcher), then, once it compiles,
  FAIL on the assertion.

- [ ] **Step 3: Implement.** The qualifier and its binding, following `core/time`'s layout:

```kotlin
package com.rosenlabs.shelf.core.dispatchers

import javax.inject.Qualifier

/** The dispatcher for CPU work that grows with the data: `Dispatchers.Default` in the app (CLAUDE.md rule 4). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher
```

```kotlin
package com.rosenlabs.shelf.core.dispatchers.di

@Module
@InstallIn(SingletonComponent::class)
object DispatchersModule {

    @Provides
    @DefaultDispatcher
    fun defaultDispatcher(): CoroutineDispatcher = Dispatchers.Default
}
```

  The repository takes `@DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher` and `store` maps there:

```kotlin
private suspend fun store(products: List<ProductDto>): DataResult<Unit> =
    try {
        // Off the main thread: with thousands of products, mapping the whole answer takes a while.
        val entities = withContext(defaultDispatcher) { products.map { it.toEntity() } }
        dao.replaceAll(entities)
        DataResult.Success(Unit)
    } catch (expected: SQLiteException) {
        DataResult.Failure(DataError.UNEXPECTED)
    }
```

  `ShelfApplication.onCreate` (debug builds only):

```kotlin
override fun onCreate() {
    super.onCreate()
    if (BuildConfig.DEBUG) {
        // Logs any disk or network access on the main thread (CLAUDE.md rule 11).
        StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build())
    }
}
```

  `CLAUDE.md` rule 11 gains: "Nothing blocks the main thread. Room's and Retrofit's suspend functions are main-safe;
  any other work that grows with the data (mapping a whole answer, reading and formatting a page) moves to an
  injected dispatcher with `withContext`. Debug builds log main-thread disk and network access with `StrictMode`."

- [ ] **Step 4: Run `testDebugUnitTest` and `detekt`.** Expected: PASS. `StrictMode` has no unit test: it only logs
  in debug builds, and Task 13 reads those logs on the phone. Say so in the PR.
- [ ] **Step 5: Commit** `perf(catalog): map the refreshed products off the main thread`

---

## Phase 2: Room

### Task 4: Store a search key and a price in cents (schema version 2)

**Files:**
- Modify: `feature/catalog/data/ProductEntity.kt`, `feature/catalog/data/ProductMappers.kt`, `ShelfDatabase.kt`,
  `DatabaseModule.kt`, `app/build.gradle.kts`, `gradle/libs.versions.toml`
- Create: `feature/catalog/data/ProductMigrations.kt`, `app/schemas/com.rosenlabs.shelf.ShelfDatabase/2.json`
  (generated by KSP)
- Test: `feature/catalog/data/ProductMigrationsTest.kt`, `feature/catalog/data/ProductDtoMappersTest.kt`,
  `feature/catalog/data/ProductDaoTest.kt` (its `entity` helper)

- [ ] **Step 1: Test dependencies and schema assets.** In `libs.versions.toml`:
  `androidx-room-testing = { module = "androidx.room:room-testing", version.ref = "room" }`. In
  `app/build.gradle.kts`: `testImplementation(libs.androidx.room.testing)`, and

```kotlin
androidComponents {
  onVariants { variant ->
    // Room's plugin copies the schemas to the instrumented tests only; the migration tests run on Robolectric.
    variant.unitTest?.sources?.assets?.addStaticSourceDirectory("$projectDir/schemas")
  }
}
```

  If AGP 9 does not expose `unitTest` on `Variant`, use `(variant as? HasUnitTest)?.unitTest`.

- [ ] **Step 2: Write the failing tests.** Mapper test (in `ProductDtoMappersTest`):

```kotlin
@Test
fun `the entity keeps the title's search key and the price in cents, rounded half up`() {
    val entity = dto(title = " Café Backpack ", price = 0.125).toEntity()

    assertEquals("cafe backpack", entity.searchTitle)
    assertEquals(13L, entity.priceUsdCents)
}
```

  (adapt `dto(...)` to the file's existing helper; add `title` and `price` parameters if it lacks them). Migration
  test:

```kotlin
package com.rosenlabs.shelf.feature.catalog.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rosenlabs.shelf.ShelfDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProductMigrationsTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), ShelfDatabase::class.java)

    @Test
    fun `version 2 keeps the cached products and derives their search key and price in cents`() {
        helper.createDatabase(DATABASE, 1).use { db ->
            db.execSQL(
                "INSERT INTO products (id, title, description, category, priceUsd, imageUrl, ratingRate, ratingCount) " +
                    "VALUES (1, 'Café Backpack', 'Description', 'men''s clothing', '109.95', " +
                    "'https://fakestoreapi.com/img/1.png', 3.9, 120)",
            )
        }

        helper.runMigrationsAndValidate(DATABASE, 2, true, MIGRATION_1_2).use { db ->
            db.query("SELECT title, searchTitle, priceUsd, priceUsdCents, category FROM products WHERE id = 1").use {
                assertTrue(it.moveToFirst())
                assertEquals("Café Backpack", it.getString(0))
                assertEquals("cafe backpack", it.getString(1))
                assertEquals("109.95", it.getString(2))
                assertEquals(10995L, it.getLong(3))
                assertEquals("men's clothing", it.getString(4))
            }
        }
    }

    @Test
    fun `version 2 keeps the exchange rate`() {
        helper.createDatabase(DATABASE, 1).use { db ->
            db.execSQL("INSERT INTO exchange_rate (id, arsPerUsd, provider, fetchedAt) VALUES (0, '1641', 'Balanz', 1)")
        }

        helper.runMigrationsAndValidate(DATABASE, 2, true, MIGRATION_1_2).use { db ->
            db.query("SELECT arsPerUsd, provider FROM exchange_rate").use {
                assertTrue(it.moveToFirst())
                assertEquals("1641", it.getString(0))
                assertEquals("Balanz", it.getString(1))
            }
        }
    }

    private companion object {
        const val DATABASE = "migration-test.db"
    }
}
```

- [ ] **Step 3: Run them.** Expected: FAIL to compile (`searchTitle`, `MIGRATION_1_2` unresolved).

- [ ] **Step 4: Implement the entity**

```kotlin
/**
 * A cached FakeStore product. The price is in dollars, stored as exact text. [priceUsdCents] and [searchTitle] are
 * derived from the price and the title so SQLite can sort and search: it can neither order exact decimal text nor
 * remove accents.
 */
@Entity(tableName = ProductEntity.TABLE, indices = [Index("category")])
data class ProductEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val description: String,
    val category: String,
    val priceUsd: BigDecimal,
    /** [priceUsd] in cents, rounded half up. Only to sort: prices are read from [priceUsd]. */
    val priceUsdCents: Long,
    /** [title]'s search key (`toSearchKey`), to search and to sort by title. */
    val searchTitle: String,
    val imageUrl: String,
    val ratingRate: Double,
    val ratingCount: Int,
) {
    companion object {
        const val TABLE = "products"
    }
}
```

  Mapper (`ProductMappers.kt`): `toEntity()` sets `priceUsdCents = price.toCents()` on the exact decimal and
  `searchTitle = title.trim().toSearchKey()`; add

```kotlin
/** This dollar amount in cents, rounded half up: the sort key of a price. */
internal fun BigDecimal.toCents(): Long = movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact()
```

  Migration (`ProductMigrations.kt`):

```kotlin
package com.rosenlabs.shelf.feature.catalog.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.rosenlabs.shelf.feature.catalog.domain.toSearchKey
import java.math.BigDecimal

/**
 * Version 2 adds two columns derived from each cached product: `priceUsdCents` and `searchTitle`. SQLite can compute
 * neither (exact decimals, accents), so this copies the table and fills them in Kotlin. The cache survives the update.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE `products_v2` (`id` INTEGER NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, " +
                "`category` TEXT NOT NULL, `priceUsd` TEXT NOT NULL, `priceUsdCents` INTEGER NOT NULL, " +
                "`searchTitle` TEXT NOT NULL, `imageUrl` TEXT NOT NULL, `ratingRate` REAL NOT NULL, " +
                "`ratingCount` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        db.query(
            "SELECT id, title, description, category, priceUsd, imageUrl, ratingRate, ratingCount FROM products",
        ).use { rows ->
            while (rows.moveToNext()) {
                val title = rows.getString(1)
                val priceUsd = rows.getString(4)
                db.execSQL(
                    "INSERT INTO products_v2 (id, title, description, category, priceUsd, priceUsdCents, " +
                        "searchTitle, imageUrl, ratingRate, ratingCount) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    arrayOf<Any>(
                        rows.getInt(0), title, rows.getString(2), rows.getString(3), priceUsd,
                        BigDecimal(priceUsd).toCents(), title.toSearchKey(), rows.getString(5),
                        rows.getDouble(6), rows.getInt(7),
                    ),
                )
            }
        }
        db.execSQL("DROP TABLE products")
        db.execSQL("ALTER TABLE products_v2 RENAME TO products")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_products_category` ON `products` (`category`)")
    }
}
```

  `ShelfDatabase`: `version = 2`. `DatabaseModule`: `.addMigrations(MIGRATION_1_2)` before `.build()`.
  `ProductDaoTest.entity(...)` passes `priceUsdCents = BigDecimal(price).toCents()` and
  `searchTitle = title.toSearchKey()`.

- [ ] **Step 5: Build and compare the schema.** `./gradlew kspDebugKotlin` writes `2.json`. Its `products.createSql`
  must match the `CREATE TABLE` above column by column (name, type, `NOT NULL`, primary key). Fix the migration if not.
- [ ] **Step 6: Run `testDebugUnitTest`.** Expected: PASS, including `runMigrationsAndValidate`.
- [ ] **Step 7: Commit** `feat(catalog): store each product's search key and price in cents` (with `2.json`).

### Task 5: Search, filter, sort and page in SQL

**Files:**
- Modify: `feature/catalog/data/ProductDao.kt`
- Create: `feature/catalog/domain/CatalogOverview.kt`
- Test: `feature/catalog/data/ProductDaoTest.kt`

- [ ] **Step 1: Write the failing tests** (in `ProductDaoTest`; `entity(...)` gains a `category` parameter)

```kotlin
private suspend fun idsByTitle(category: String? = null, pattern: String = "%", offset: Int = 0, limit: Int = 10) =
    dao.byTitleAscending(category, pattern, offset, limit).map { it.id }

@Test
fun `title orders sort by search key, ties in id order`() = runTest {
    dao.replaceAll(listOf(entity(3, "b"), entity(1, "B"), entity(2, "a")))

    assertEquals(listOf(2, 1, 3), idsByTitle())
    assertEquals(listOf(1, 3, 2), dao.byTitleDescending(null, "%", 0, 10).map { it.id })
}

@Test
fun `price orders sort by cents, ties in id order`() = runTest {
    dao.replaceAll(listOf(entity(3, price = "10"), entity(1, price = "10.00"), entity(2, price = "5.5")))

    assertEquals(listOf(2, 1, 3), dao.byPriceAscending(null, "%", 0, 10).map { it.id })
    assertEquals(listOf(1, 3, 2), dao.byPriceDescending(null, "%", 0, 10).map { it.id })
}

@Test
fun `filters by category and by a pattern on the search key`() = runTest {
    dao.replaceAll(
        listOf(entity(1, "Gold Ring", category = "jewelery"), entity(2, "Ring Light"), entity(3, "Necklace", category = "jewelery")),
    )

    assertEquals(listOf(1), idsByTitle(category = "jewelery", pattern = "%ring%"))
    assertEquals(listOf(1, 2), idsByTitle(pattern = "%ring%"))
}

@Test
fun `a backslash escapes the pattern's wildcards`() = runTest {
    dao.replaceAll(listOf(entity(1, "50% off"), entity(2, "500 off")))

    assertEquals(listOf(1), idsByTitle(pattern = "%50\\%%"))
}

@Test
fun `reads a page from an offset`() = runTest {
    dao.replaceAll((1..5).map { entity(it) })

    assertEquals(listOf(2, 3), idsByTitle(offset = 1, limit = 2))
}

@Test
fun `the overview counts every product and the matches, and lists each category once, sorted`() = runTest {
    dao.replaceAll(
        listOf(entity(1, category = "jewelery"), entity(2, category = "electronics"), entity(3, category = "jewelery")),
    )

    assertEquals(
        CatalogOverview(categories = listOf("electronics", "jewelery"), catalogSize = 3, matchCount = 2),
        dao.overview(category = "jewelery", pattern = "%"),
    )
}
```

- [ ] **Step 2: Run them.** Expected: FAIL to compile.

- [ ] **Step 3: Implement.** `CatalogOverview.kt` (domain):

```kotlin
/**
 * What the catalog shows around the products of a query: the [categories] of every cached product, sorted, how many
 * products are cached ([catalogSize]) and how many match ([matchCount]).
 */
data class CatalogOverview(val categories: List<String>, val catalogSize: Int, val matchCount: Int)
```

  `ProductDao` keeps `observeAll`, `observe`, `replaceAll`, `deleteAll`, `insertAll`, and adds:

```kotlin
@Query("SELECT * FROM products $MATCHING ORDER BY searchTitle ASC, id ASC LIMIT :limit OFFSET :offset")
abstract suspend fun byTitleAscending(category: String?, pattern: String, offset: Int, limit: Int): List<ProductEntity>

@Query("SELECT * FROM products $MATCHING ORDER BY searchTitle DESC, id ASC LIMIT :limit OFFSET :offset")
abstract suspend fun byTitleDescending(category: String?, pattern: String, offset: Int, limit: Int): List<ProductEntity>

@Query("SELECT * FROM products $MATCHING ORDER BY priceUsdCents ASC, id ASC LIMIT :limit OFFSET :offset")
abstract suspend fun byPriceAscending(category: String?, pattern: String, offset: Int, limit: Int): List<ProductEntity>

@Query("SELECT * FROM products $MATCHING ORDER BY priceUsdCents DESC, id ASC LIMIT :limit OFFSET :offset")
abstract suspend fun byPriceDescending(category: String?, pattern: String, offset: Int, limit: Int): List<ProductEntity>

@Query("SELECT COUNT(*) FROM products $MATCHING")
abstract suspend fun countMatching(category: String?, pattern: String): Int

@Query("SELECT COUNT(*) FROM products")
abstract suspend fun count(): Int

@Query("SELECT DISTINCT category FROM products ORDER BY category")
abstract suspend fun categories(): List<String>

/** The categories, the cache size and the matches, read in one transaction so they agree. */
@Transaction
open suspend fun overview(category: String?, pattern: String): CatalogOverview =
    CatalogOverview(categories(), count(), countMatching(category, pattern))
```

  and, at the end of the file:

```kotlin
/**
 * The products a query matches: in its category, if it has one, with a search key that is LIKE [pattern]. A
 * backslash escapes `%`, `_` and itself in the pattern.
 */
private const val MATCHING =
    "WHERE (:category IS NULL OR category = :category) AND searchTitle LIKE :pattern ESCAPE '\\'"
```

- [ ] **Step 4: Run `testDebugUnitTest`.** Expected: PASS.
- [ ] **Step 5: Commit** `feat(catalog): search, filter, sort and page the products in SQL`

### Task 6: The repository reads by query and by position

**Files:**
- Modify: `feature/catalog/domain/ProductRepository.kt`, `feature/catalog/domain/CatalogQuery.kt` (KDoc),
  `feature/catalog/data/OfflineFirstProductRepository.kt`, `feature/catalog/data/CatalogDatabase.kt`,
  `feature/catalog/di/CatalogModule.kt` (drop the `productDao` provider if nothing else injects `ProductDao`)
- Test: `feature/catalog/domain/FakeProductRepository.kt`, `feature/catalog/domain/ProductRepositoryContract.kt`,
  `feature/catalog/domain/FakeProductRepositoryContractTest.kt`,
  `feature/catalog/data/RoomProductRepositoryContractTest.kt`, `feature/catalog/data/OfflineFirstProductRepositoryTest.kt`

- [ ] **Step 1: Write the contract** (abstract, no runner):

```kotlin
package com.rosenlabs.shelf.feature.catalog.domain

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * What every [ProductRepository] does with a query. It runs against the fake the ViewModel tests use and against
 * Room, so the fake behaves like the app.
 */
abstract class ProductRepositoryContract {

    /** A repository whose cache holds [products]. */
    protected abstract suspend fun repositoryWith(vararg products: Product): ProductRepository

    private suspend fun ProductRepository.ids(query: CatalogQuery = CatalogQuery(), offset: Int = 0, limit: Int = 100) =
        find(query, offset, limit).map { it.id }

    @Test
    fun `with no search or category every product shows, A to Z`() = runTest {
        assertEquals(listOf(2, 1), repositoryWith(product(1, "Shirt"), product(2, "Bag")).ids())
    }

    @Test
    fun `search matches part of the title, ignoring case, accents and surrounding spaces`() = runTest {
        val repository = repositoryWith(product(1, "Café Backpack"), product(2, "Shirt"))

        assertEquals(listOf(1), repository.ids(CatalogQuery(search = "  PACK ")))
        assertEquals(listOf(1), repository.ids(CatalogQuery(search = "cafe")))
        assertEquals(listOf(1), repository.ids(CatalogQuery(search = "CAFÉ")))
    }

    @Test
    fun `search ignores the description`() = runTest {
        val repository = repositoryWith(product(1, "Shirt", description = "Fits in a backpack"))

        assertEquals(emptyList<Int>(), repository.ids(CatalogQuery(search = "backpack")))
    }

    @Test
    fun `search takes LIKE's wildcards literally`() = runTest {
        val repository = repositoryWith(product(1, "50% off"), product(2, "500 off"), product(3, "a_b"), product(4, "axb"))

        assertEquals(listOf(1), repository.ids(CatalogQuery(search = "50%")))
        assertEquals(listOf(3), repository.ids(CatalogQuery(search = "a_b")))
    }

    @Test
    fun `search and category combine`() = runTest {
        val repository = repositoryWith(
            product(1, "Gold Ring", "jewelery"),
            product(2, "Ring Light", "electronics"),
            product(3, "Necklace", "jewelery"),
        )

        assertEquals(listOf(1), repository.ids(CatalogQuery(search = "ring", category = "jewelery")))
    }

    @Test
    fun `every order keeps ties in id order`() = runTest {
        val repository = repositoryWith(product(3, "Bag", price = "10"), product(1, "bag", price = "10"), product(2, "Axe", price = "5.5"))

        assertEquals(listOf(2, 1, 3), repository.ids(CatalogQuery(sort = ProductSort.TITLE_ASCENDING)))
        assertEquals(listOf(1, 3, 2), repository.ids(CatalogQuery(sort = ProductSort.TITLE_DESCENDING)))
        assertEquals(listOf(2, 1, 3), repository.ids(CatalogQuery(sort = ProductSort.PRICE_ASCENDING)))
        assertEquals(listOf(1, 3, 2), repository.ids(CatalogQuery(sort = ProductSort.PRICE_DESCENDING)))
    }

    @Test
    fun `reads a page after skipping the first products`() = runTest {
        val repository = repositoryWith(*(1..5).map { product(it) }.toTypedArray())

        assertEquals(listOf(2, 3), repository.ids(offset = 1, limit = 2))
        assertEquals(emptyList<Int>(), repository.ids(offset = 5, limit = 2))
    }

    @Test
    fun `the overview lists each category once, sorted, and counts the cache and the matches`() = runTest {
        val repository = repositoryWith(product(1, category = "jewelery"), product(2), product(3, category = "jewelery"))

        assertEquals(
            CatalogOverview(listOf("electronics", "jewelery"), catalogSize = 3, matchCount = 2),
            repository.overview(CatalogQuery(category = "jewelery")),
        )
    }

    @Test
    fun `an empty cache has no categories and counts zero`() = runTest {
        assertEquals(CatalogOverview(emptyList(), 0, 0), repositoryWith().overview(CatalogQuery()))
    }
}
```

  `product(...)` in `ProductFixtures.kt` takes `title` second and `category` third, as today.

- [ ] **Step 2: The two runs of the contract.**

```kotlin
class FakeProductRepositoryContractTest : ProductRepositoryContract() {
    override suspend fun repositoryWith(vararg products: Product): ProductRepository =
        FakeProductRepository().apply { this.products.value = products.toList() }
}
```

```kotlin
@RunWith(AndroidJUnit4::class)
class RoomProductRepositoryContractTest : ProductRepositoryContract() {

    private lateinit var database: ShelfDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ShelfDatabase::class.java)
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    /** Stores [products] the way the app does: through a refresh from the API. */
    override suspend fun repositoryWith(vararg products: Product): ProductRepository {
        val api = InMemoryFakeStoreApi().apply { this.products = products.map { it.toDto() } }
        return OfflineFirstProductRepository(api, database, UnconfinedTestDispatcher()).also { it.refresh() }
    }

    private fun Product.toDto() = ProductDto(
        id = id,
        title = title,
        price = price.amount.toDouble(),
        description = description,
        category = category,
        image = imageUrl,
    )
}
```

  And in `OfflineFirstProductRepositoryTest` (repository built with `database` instead of `database.productDao()`):

```kotlin
@Test
fun `tells about a change after every refresh`() = runTest {
    repository.observeChanges().test {
        awaitItem()
        api.products = listOf(dto(1))
        repository.refresh()
        awaitItem()
    }
}
```

- [ ] **Step 3: Run them.** Expected: FAIL to compile (`find`, `overview`, `observeChanges` unresolved).

- [ ] **Step 4: Implement.** `ProductRepository` adds (keeping `observeProducts` until Task 9):

```kotlin
/** Emits at once, then after every change to the cached products. */
fun observeChanges(): Flow<Unit>

/** The categories of every cached product, and how many products are cached and match [query]. */
suspend fun overview(query: CatalogQuery): CatalogOverview

/** The products that match [query], in its order: [limit] at most, after skipping the first [offset]. */
suspend fun find(query: CatalogQuery, offset: Int, limit: Int): List<Product>
```

  `CatalogQuery`'s KDoc states the rule:

```kotlin
/**
 * What the user is looking for: a search text, a category ([category] null means every one) and an order.
 *
 * A product matches when its title's search key ([toSearchKey]) contains the search's, and it is in the category.
 * The description is not searched. In every order, ties keep the id order.
 */
```

  `CatalogDatabase` adds `val invalidationTracker: InvalidationTracker` (KDoc: "Tells which tables changed.";
  `RoomDatabase` already implements it). `OfflineFirstProductRepository` takes `database: CatalogDatabase` instead of
  the DAO:

```kotlin
private val dao = database.productDao()

override fun observeChanges(): Flow<Unit> = database.invalidationTracker.createFlow(ProductEntity.TABLE).map { }

override suspend fun overview(query: CatalogQuery): CatalogOverview = dao.overview(query.category, query.likePattern())

override suspend fun find(query: CatalogQuery, offset: Int, limit: Int): List<Product> {
    val pattern = query.likePattern()
    val entities = when (query.sort) {
        ProductSort.TITLE_ASCENDING -> dao.byTitleAscending(query.category, pattern, offset, limit)
        ProductSort.TITLE_DESCENDING -> dao.byTitleDescending(query.category, pattern, offset, limit)
        ProductSort.PRICE_ASCENDING -> dao.byPriceAscending(query.category, pattern, offset, limit)
        ProductSort.PRICE_DESCENDING -> dao.byPriceDescending(query.category, pattern, offset, limit)
    }
    return entities.map { it.toDomain() }
}
```

```kotlin
/** The LIKE pattern of this query's search: its search key anywhere in the title, with LIKE's wildcards escaped. */
private fun CatalogQuery.likePattern(): String {
    val key = search.toSearchKey().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
    return "%$key%"
}
```

  `FakeProductRepository` adds:

```kotlin
override fun observeChanges(): Flow<Unit> = products.map { }

override suspend fun overview(query: CatalogQuery): CatalogOverview = products.value.let { all ->
    CatalogOverview(all.categories(), catalogSize = all.size, matchCount = all.matching(query).size)
}

override suspend fun find(query: CatalogQuery, offset: Int, limit: Int): List<Product> =
    products.value.matching(query).drop(offset).take(limit)
```

- [ ] **Step 5: Run `testDebugUnitTest`.** Expected: PASS: both runs of the contract, and every existing test.
- [ ] **Step 6: Commit** `feat(catalog): read the catalog by query and by position`

---

## Phase 3: Domain

### Task 7: Catalog snapshots and pages

**Files:**
- Create: `feature/catalog/domain/CatalogSnapshot.kt`, `feature/catalog/domain/ObserveCatalogSnapshotsUseCase.kt`,
  `feature/catalog/domain/GetCatalogPageUseCase.kt`
- Test: `feature/catalog/domain/ObserveCatalogSnapshotsUseCaseTest.kt`, `feature/catalog/domain/GetCatalogPageUseCaseTest.kt`

- [ ] **Step 1: Write the failing tests**

```kotlin
class ObserveCatalogSnapshotsUseCaseTest {

    private val products = FakeProductRepository()
    private val rates = FakeExchangeRateRepository()
    private val reference = ExchangeRate.Reference(BigDecimal("1650"))
    private val balanz = ExchangeRate.Live(BigDecimal("1641"), "Balanz", Instant.parse("2026-12-13T06:00:00Z"))
    private val observe = ObserveCatalogSnapshotsUseCase(products, ObserveExchangeRateUseCase(rates) { reference })

    @Test
    fun `the first snapshot has the query's overview, the rate in use and revision 0`() = runTest {
        products.products.value = listOf(product(1, category = "jewelery"), product(2))
        val jewelery = CatalogQuery(category = "jewelery")

        observe(jewelery).test {
            assertEquals(
                CatalogSnapshot(jewelery, CatalogOverview(listOf("electronics", "jewelery"), 2, 1), reference, 0),
                awaitItem(),
            )
        }
    }

    @Test
    fun `a change to the products is a new snapshot with the next revision`() = runTest {
        observe(CatalogQuery()).test {
            assertEquals(0, awaitItem().overview.catalogSize)
            products.products.value = listOf(product(1))

            val next = awaitItem()
            assertEquals(1, next.revision)
            assertEquals(1, next.overview.catalogSize)
        }
    }

    @Test
    fun `a new rate is a new snapshot`() = runTest {
        observe(CatalogQuery()).test {
            assertEquals(reference, awaitItem().rate)
            rates.latest.value = balanz

            assertEquals(balanz, awaitItem().rate)
        }
    }
}
```

```kotlin
class GetCatalogPageUseCaseTest {

    private val products = FakeProductRepository()

    @Test
    fun `reads a page of the snapshot's products, priced in pesos with its rate`() = runTest {
        val bag = product(2, "Bag", price = "2.5")
        products.products.value = listOf(product(1, "Axe"), bag, product(3, "Cap"))
        val snapshot = CatalogSnapshot(
            query = CatalogQuery(),
            overview = CatalogOverview(listOf("electronics"), 3, 3),
            rate = ExchangeRate.Reference(BigDecimal("1650")),
            revision = 0,
        )

        assertEquals(
            listOf(PricedProduct(bag, snapshot.rate.toArs(bag.price))),
            GetCatalogPageUseCase(products)(snapshot, offset = 1, limit = 1),
        )
    }
}
```

- [ ] **Step 2: Run them.** Expected: FAIL to compile.

- [ ] **Step 3: Implement**

```kotlin
/**
 * The catalog for one [query] at one moment: its [overview], and the [rate] its prices use. Its products are read
 * page by page with [GetCatalogPageUseCase].
 *
 * [revision] counts the changes since the query started to be observed. A newer snapshot means the products or the
 * rate changed, so pages read from an older one may be stale.
 */
data class CatalogSnapshot(
    val query: CatalogQuery,
    val overview: CatalogOverview,
    val rate: ExchangeRate,
    val revision: Int,
)
```

```kotlin
/** The catalog for a query: a new [CatalogSnapshot] every time the cached products or the rate change. */
class ObserveCatalogSnapshotsUseCase @Inject constructor(
    private val products: ProductRepository,
    private val observeExchangeRate: ObserveExchangeRateUseCase,
) {
    operator fun invoke(query: CatalogQuery): Flow<CatalogSnapshot> =
        combine(products.observeChanges(), observeExchangeRate()) { _, rate -> rate }
            .withIndex()
            .map { (revision, rate) -> CatalogSnapshot(query, products.overview(query), rate, revision) }
}
```

```kotlin
/** A page of a snapshot's products, priced in pesos with the snapshot's rate. */
class GetCatalogPageUseCase @Inject constructor(private val products: ProductRepository) {
    suspend operator fun invoke(snapshot: CatalogSnapshot, offset: Int, limit: Int): List<PricedProduct> =
        products.find(snapshot.query, offset, limit).map { PricedProduct(it, snapshot.rate.toArs(it.price)) }
}
```

- [ ] **Step 4: Run `testDebugUnitTest`.** Expected: PASS.
- [ ] **Step 5: Commit** `feat(catalog): observe catalog snapshots and read their pages`

---

## Phase 4: Presentation

### Task 8: Show the catalog page by page

**Files:**
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts`, `feature/catalog/presentation/CatalogUiState.kt`,
  `CatalogViewModel.kt`, `CatalogScreen.kt`, `CatalogGrid.kt`, `CatalogListDetail.kt`, `CatalogRoute.kt`,
  `CatalogPreviewData.kt`, `CLAUDE.md` (rule 2)
- Create: `feature/catalog/presentation/CatalogPagingSource.kt` (with `CatalogPagingSourceFactory`)
- Test: `feature/catalog/presentation/CatalogPagingSourceTest.kt`, `CatalogViewModelTest.kt`, `CatalogScreenTest.kt`,
  `CatalogListDetailTest.kt`, `CatalogStateSample.kt`, and the five `Catalog*ScreenshotTest.kt`

- [ ] **Step 1: Dependencies.** `paging = "3.5.3"`, and `androidx-paging-common`, `androidx-paging-compose`,
  `androidx-paging-testing` (`androidx.paging:paging-*`, `version.ref = "paging"`). `implementation` for common and
  compose, `testImplementation` for testing.

- [ ] **Step 2: Write the failing paging source test**

```kotlin
class CatalogPagingSourceTest {

    private val products = FakeProductRepository().apply {
        this.products.value = (1..10).map { product(it, title = "Product %02d".format(it)) }
    }
    private val snapshot = CatalogSnapshot(
        CatalogQuery(), CatalogOverview(listOf("electronics"), 10, 10), ExchangeRate.Reference(BigDecimal("1650")), 0,
    )
    private val config = PagingConfig(pageSize = 3, initialLoadSize = 3, enablePlaceholders = true)

    private fun source() = CatalogPagingSource(snapshot, GetCatalogPageUseCase(products), UnconfinedTestDispatcher()) {
        ProductItem(it.product.id, it.product.title, priceText = "", imageUrl = "")
    }

    private fun LoadResult<Int, ProductItem>?.page() = this as LoadResult.Page<Int, ProductItem>

    @Test
    fun `the first page starts at the top and counts the products after it`() = runTest {
        val page = TestPager(config, source()).refresh().page()

        assertEquals(listOf(1, 2, 3), page.data.map { it.id })
        assertNull(page.prevKey)
        assertEquals(3, page.nextKey)
        assertEquals(0, page.itemsBefore)
        assertEquals(7, page.itemsAfter)
    }

    @Test
    fun `appending reads on from the last loaded product, and the last page has no next key`() = runTest {
        val pager = TestPager(config, source())
        pager.refresh(initialKey = 6)

        val last = pager.append().page()
        assertEquals(listOf(10), last.data.map { it.id })
        assertNull(last.nextKey)
    }

    @Test
    fun `prepending reads the products before the first loaded one`() = runTest {
        val pager = TestPager(config, source())
        pager.refresh(initialKey = 4)

        assertEquals(listOf(2, 3, 4), pager.prepend().page().data.map { it.id })
        val first = pager.prepend().page()
        assertEquals(listOf(1), first.data.map { it.id })
        assertNull(first.prevKey)
    }

    @Test
    fun `a reload starts around the product the user was at`() = runTest {
        val pager = TestPager(config, source())
        pager.refresh(initialKey = 6)

        assertEquals(6, source().getRefreshKey(pager.getPagingState(anchorPosition = 7)))
    }
}
```

- [ ] **Step 3: Run it.** Expected: FAIL to compile.

- [ ] **Step 4: Implement `CatalogPagingSource`**

```kotlin
/**
 * Reads one [CatalogSnapshot]'s products for Paging 3, by position: a page's key is the position of its first
 * product. Paging stays in presentation; the domain only reads pages (see the Paging decision in the Brain). Pages
 * say how many products come before and after them, so the list keeps its positions when a newer snapshot replaces
 * this source.
 */
internal class CatalogPagingSource(
    private val snapshot: CatalogSnapshot,
    private val getPage: GetCatalogPageUseCase,
    private val dispatcher: CoroutineDispatcher,
    private val toItem: (PricedProduct) -> ProductItem,
) : PagingSource<Int, ProductItem>() {

    /** Reads, prices and formats the page on [dispatcher], never on the main thread. */
    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ProductItem> = withContext(dispatcher) {
        // A prepend's key is where the page after it starts, so it reads the products just before that position.
        val start = if (params is LoadParams.Prepend) (params.key - params.loadSize).coerceAtLeast(0) else params.key ?: 0
        val limit = if (params is LoadParams.Prepend) params.key - start else params.loadSize
        val products = getPage(snapshot, start, limit)
        LoadResult.Page(
            data = products.map(toItem),
            prevKey = start.takeIf { it > 0 },
            nextKey = (start + products.size).takeIf { products.size == limit },
            itemsBefore = start,
            itemsAfter = (snapshot.overview.matchCount - start - products.size).coerceAtLeast(0),
        )
    }

    /** Reloads around the product the user was looking at. */
    override fun getRefreshKey(state: PagingState<Int, ProductItem>): Int? =
        state.anchorPosition?.let { (it - state.config.initialLoadSize / 2).coerceAtLeast(0) }
}
```

  The ViewModel gets its sources from a small injectable factory, so it does not need the dispatcher itself (its
  constructor stays at 6 parameters):

```kotlin
/** Makes the paging source of each snapshot, with the dispatcher its pages are read on. */
class CatalogPagingSourceFactory @Inject constructor(
    private val getCatalogPage: GetCatalogPageUseCase,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    internal fun create(snapshot: CatalogSnapshot, toItem: (PricedProduct) -> ProductItem): PagingSource<Int, ProductItem> =
        CatalogPagingSource(snapshot, getCatalogPage, dispatcher, toItem)
}
```

- [ ] **Step 5: Run the paging source test.** Expected: PASS.

- [ ] **Step 6: Rewrite the ViewModel tests that read products.** The ViewModel is built with
  `observeCatalogSnapshots = ObserveCatalogSnapshotsUseCase(products, observeRate)` and
  `pagingSources = CatalogPagingSourceFactory(GetCatalogPageUseCase(products), mainDispatcher.dispatcher)`. Products
  are read with
  `viewModel.products.asSnapshot()` (`androidx.paging.testing.asSnapshot`), the body with
  `CatalogBody.Products`. The changed and new tests:

```kotlin
@Test
fun `shows the cached products priced in pesos`() = runTest {
    products.products.value = listOf(drive, backpack)
    rates.latest.value = balanz
    val viewModel = viewModel()

    viewModel.uiState.test { assertEquals(CatalogBody.Products, expectMostRecentItem().body) }
    assertEquals(
        listOf(item(1, "Fjallraven Backpack", "ARS 180,427.95"), item(9, "WD Hard Drive", "ARS 105,024.00")),
        viewModel.products.asSnapshot(),
    )
}

@Test
fun `a new rate reprices the listed products`() = runTest {
    products.products.value = listOf(drive)
    val viewModel = viewModel()
    viewModel.uiState.test { cancelAndIgnoreRemainingEvents() }

    rates.latest.value = balanz

    assertEquals("ARS 105,024.00", viewModel.products.asSnapshot().single().priceText)
}

@Test
fun `a product changed by a refresh shows changed`() = runTest {
    products.products.value = listOf(drive)
    val viewModel = viewModel()
    assertEquals("WD Hard Drive", viewModel.products.asSnapshot().single().title)

    products.products.value = listOf(drive.copy(title = "WD Drive 2 TB"))

    assertEquals("WD Drive 2 TB", viewModel.products.asSnapshot().single().title)
}

@Test
fun `pages through a long catalog as the user scrolls`() = runTest {
    products.products.value = (1..100).map { product(it, title = "Product %03d".format(it)) }
    val viewModel = viewModel()

    assertEquals(90, viewModel.products.asSnapshot().size)
    assertEquals(100, viewModel.products.asSnapshot { scrollTo(index = 99) }.size)
}
```

  In the other tests, replace `(state.body as CatalogBody.Products).items...` with
  `viewModel.products.asSnapshot()...` and `is CatalogBody.Products` with `== CatalogBody.Products`. Keep every
  test's name and meaning. The expected strings come from the existing tests (`ARS 180,427.95` is
  109.95 × 1641).

- [ ] **Step 7: Run them.** Expected: FAIL to compile (`products`, the new constructor).

- [ ] **Step 8: Implement the ViewModel.** `CatalogUiState`: `data object Products : CatalogBody` with KDoc
  "Some products match. The list shows them page by page, from `CatalogViewModel.products`." In `CatalogViewModel`:

```kotlin
@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val observeCatalogSnapshots: ObserveCatalogSnapshotsUseCase,
    private val pagingSources: CatalogPagingSourceFactory,
    private val refreshCatalog: RefreshCatalogUseCase,
    private val priceFormatter: PriceFormatter,
    minuteTicker: MinuteTicker,
) : ViewModel() {

    // refreshState, locale and query as today.

    /** The catalog for the query, renewed whenever the products or the rate change. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val snapshot: StateFlow<CatalogSnapshot?> = query.flatMapLatest { observeCatalogSnapshots(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    /** The query is combined on its own too, so the search field shows what was typed without waiting for Room. */
    val uiState: StateFlow<CatalogUiState> =
        combine(query, snapshot.filterNotNull(), refreshState, locale, minuteTicker.ticks()) { query, snapshot, refresh, locale, now ->
            uiState(query, snapshot, refresh, locale, now)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialState())

    /**
     * The matching products, page by page (Paging 3). They come beside [uiState] because a PagingData is a stream to
     * collect, not a value. A new query starts from the top; a newer snapshot of the same query, or a new language,
     * reloads the pages around where the user is.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val products: Flow<PagingData<ProductItem>> = snapshot.filterNotNull()
        .map { it.query }
        .distinctUntilChanged()
        .flatMapLatest { pages() }
        .cachedIn(viewModelScope)

    private fun pages(): Flow<PagingData<ProductItem>> = channelFlow {
        val sources = InvalidatingPagingSourceFactory {
            pagingSources.create(checkNotNull(snapshot.value)) { it.toItem(locale.value) }
        }
        launch { combine(snapshot, locale) { _, _ -> }.drop(1).collect { sources.invalidate() } }
        Pager(PAGING_CONFIG, pagingSourceFactory = sources).flow.collect { send(it) }
    }
```

  `uiState(...)` takes the snapshot: `categories` from `snapshot.overview.categories`, `rateLine` from
  `snapshot.rate`, and

```kotlin
private fun body(overview: CatalogOverview, refresh: RefreshState): CatalogBody {
    val productsRefresh = refresh.lastResult?.products
    return when {
        overview.matchCount > 0 -> CatalogBody.Products
        overview.catalogSize > 0 -> CatalogBody.NoResults
        refresh.isRefreshing || productsRefresh == null -> CatalogBody.Loading
        productsRefresh is DataResult.Failure -> CatalogBody.Error(productsRefresh.error)
        else -> CatalogBody.EmptyCatalog
    }
}
```

  Companion: `const val PAGE_SIZE = 30` and `val PAGING_CONFIG = PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = true)`.

- [ ] **Step 9: Run the ViewModel tests.** Expected: PASS. The screens do not compile yet: go on.

- [ ] **Step 10: The screens.** `CatalogScreen` and `CatalogListDetail` take `products: LazyPagingItems<ProductItem>`
  right after the state, and pass it down to `CatalogGrid`, which renders:

```kotlin
when (state.body) {
    CatalogBody.Products -> items(count = products.itemCount, key = products.itemKey { it.id }) { index ->
        // A product whose page has not loaded yet is a placeholder: its cell stays empty until the page arrives.
        products[index]?.let { item ->
            ProductCard(item, isSelected = item.id == selectedProductId, onClick = { onProductClick(item.id) })
        }
    }
    else -> fullWidthItem(key = "no_results") { /* as today */ }
}
```

  `CatalogRoute`: `val products = catalogViewModel.products.collectAsLazyPagingItems()`, passed to
  `CatalogListDetail`. `CatalogPreviewData`: `items(locale)` becomes public, `referenceRateItems(locale)` holds the
  reference-rate prices that `referenceRate(locale)` uses today, and

```kotlin
/** Fixed pages of [items], for previews and tests. */
@Composable
fun staticPages(items: List<ProductItem>): LazyPagingItems<ProductItem> =
    remember(items) { MutableStateFlow(PagingData.from(items)) }.collectAsLazyPagingItems()
```

  Every preview and test passes `staticPages(...)`: `CatalogPreviewData.items(locale)` where products show, an empty
  list elsewhere. `CatalogStateSample` gains `val items: (Locale) -> List<ProductItem> = { emptyList() }`, set to
  `CatalogPreviewData::items` for `OFFLINE` and `CatalogPreviewData::referenceRateItems` for `REFERENCE_RATE`.

- [ ] **Step 11: Rule 2 in `CLAUDE.md`.** After "Each screen's ViewModel exposes one immutable `UiState` as a
  `StateFlow`." add: "A paged list is the one exception: it comes as a `Flow<PagingData>` beside the `UiState`,
  because a `PagingData` is a stream to collect, not a value."

- [ ] **Step 12: Run `testDebugUnitTest`, then `detekt`, then the screenshots against the references:**
  `./gradlew testDebugUnitTest -Proborazzi.test.compare=true --tests "*ScreenshotTest*"`. Expected: PASS and no
  `_compare.png` with differences (Windows renders text differently: judge by eye that nothing moved, CI decides).
- [ ] **Step 13: Commit** `feat(catalog): show the catalog page by page with Paging 3`

### Task 9: Drop the whole-list reading

**Files:**
- Delete: `feature/catalog/domain/ObserveCatalogUseCase.kt`, `feature/catalog/domain/CatalogContent.kt`,
  `ObserveCatalogUseCaseTest.kt`, `CatalogQueryTest.kt` (its cases live in the contract now)
- Modify: `ProductRepository.kt` (drop `observeProducts`), `OfflineFirstProductRepository.kt`, `ProductDao.kt` (drop
  `observeAll`), `ProductDaoTest.kt` (the two `observeAll` tests read through `byTitleAscending` instead),
  `CatalogQuery.kt` (`matching`, `categories` and the comparator move, private, into `FakeProductRepository.kt`)

- [ ] **Step 1:** make the changes above. Nothing in `main` may still call `matching` or `observeProducts`.
- [ ] **Step 2: Run `testDebugUnitTest` and `detekt`.** Expected: PASS, with no test lost but the ones moved into the
  contract.
- [ ] **Step 3: Commit** `refactor(catalog): drop the whole-list catalog reading`

### Task 10: Wait for a pause in the typing

**Files:**
- Modify: `feature/catalog/presentation/CatalogViewModel.kt`
- Test: `feature/catalog/presentation/CatalogViewModelTest.kt`

- [ ] **Step 1: Write the failing tests.** Only `expectMostRecentItem` inside them: a suspending `awaitItem` would
  let `runTest` skip the delay.

```kotlin
@Test
fun `the search waits 300 ms after the last keystroke`() = runTest {
    products.products.value = listOf(backpack, drive)
    val viewModel = viewModel()

    viewModel.uiState.test {
        viewModel.onAction(CatalogAction.SearchChanged("zzz"))
        advanceTimeBy(299)
        val typing = expectMostRecentItem()
        assertEquals("zzz", typing.search)
        assertEquals(CatalogBody.Products, typing.body)

        advanceTimeBy(1)
        runCurrent()
        assertEquals(CatalogBody.NoResults, expectMostRecentItem().body)
    }
}

@Test
fun `every keystroke restarts the wait`() = runTest {
    products.products.value = listOf(backpack, drive)
    val viewModel = viewModel()

    viewModel.uiState.test {
        viewModel.onAction(CatalogAction.SearchChanged("z"))
        advanceTimeBy(200)
        viewModel.onAction(CatalogAction.SearchChanged("zz"))
        advanceTimeBy(299)
        assertEquals(CatalogBody.Products, expectMostRecentItem().body)

        advanceTimeBy(1)
        runCurrent()
        assertEquals(CatalogBody.NoResults, expectMostRecentItem().body)
    }
}

@Test
fun `clearing the search, the category and the order apply at once`() = runTest {
    products.products.value = listOf(backpack, drive)
    savedState["search"] = "zzz"
    val viewModel = viewModel()

    viewModel.uiState.test {
        assertEquals(CatalogBody.NoResults, expectMostRecentItem().body)
        viewModel.onAction(CatalogAction.SearchChanged(""))
        runCurrent()
        assertEquals(CatalogBody.Products, expectMostRecentItem().body)

        viewModel.onAction(CatalogAction.CategorySelected("jewelery"))
        runCurrent()
        assertEquals(CatalogBody.NoResults, expectMostRecentItem().body)
    }
}
```

  The third test also covers the restored search: `"zzz"` from the saved state applies without waiting. Existing
  tests that type a search call `advanceTimeBy(300)` and `runCurrent()` after `SearchChanged`.

- [ ] **Step 2: Run them.** Expected: the first two FAIL (`NoResults` already at 299 ms).

- [ ] **Step 3: Implement.** `picks` is today's `query` (what the field and chips show); `query` debounces the search:

```kotlin
/** What the user picked, as the search field and the chips show it, without waiting. */
private val picks: Flow<CatalogQuery> = combine(
    savedStateHandle.getStateFlow(KEY_SEARCH, ""),
    savedStateHandle.getStateFlow<String?>(KEY_CATEGORY, null),
    savedStateHandle.getStateFlow(KEY_SORT, ProductSort.TITLE_ASCENDING),
    ::CatalogQuery,
)

/** What the products are read for: the picks, with the search applied after a pause in the typing. */
private val query: Flow<CatalogQuery> = combine(
    savedStateHandle.getStateFlow(KEY_SEARCH, "").afterTypingPause(),
    savedStateHandle.getStateFlow<String?>(KEY_CATEGORY, null),
    savedStateHandle.getStateFlow(KEY_SORT, ProductSort.TITLE_ASCENDING),
    ::CatalogQuery,
)

/**
 * Emits a search [SEARCH_DEBOUNCE_MILLIS] after the last keystroke, so typing a word reads the catalog once, not once
 * per letter. The first text (restored after process death) and an empty one (the field cleared) apply at once.
 */
@OptIn(FlowPreview::class)
private fun Flow<String>.afterTypingPause(): Flow<String> = withIndex()
    .debounce { (index, text) -> if (index == 0 || text.isEmpty()) 0L else SEARCH_DEBOUNCE_MILLIS }
    .map { it.value }
    .distinctUntilChanged()
```

  `uiState` combines `picks` instead of `query`. Companion: `const val SEARCH_DEBOUNCE_MILLIS = 300L`.

- [ ] **Step 4: Run `testDebugUnitTest` and `detekt`.** Expected: PASS.
- [ ] **Step 5: Commit** `feat(catalog): search after a 300 ms pause in the typing`

### Task 11: Paging stays out of the domain, as an architecture test

**Files:**
- Test: `architecture/LayerRulesTest.kt`

- [ ] **Step 1: Write the test**

```kotlin
@Test
fun `the domain never sees Paging`() {
    val violations = LayerRules.importViolations(
        packageName = "com.rosenlabs.shelf.feature.catalog.domain",
        imports = listOf("androidx.paging.PagingData", "androidx.paging.PagingSource"),
    )

    assertEquals(2, violations.size)
}
```

- [ ] **Step 2: Run it.** Expected: PASS at once, because `androidx.` is already forbidden in the domain. It records
  the decision so that loosening the `androidx.` rule later cannot let Paging in unnoticed.
- [ ] **Step 3: Commit** `test(architecture): keep Paging out of the domain`

---

## Phase 5: Knowledge, checks and the PR

### Task 12: Brain and docs

- [ ] **Step 1: Brain** (`mobiai brain save ...`, one note per fact, verified, no secrets):
  - decision: Paging 3 stays in presentation (the user's decision, option B), superseding nothing;
  - decision: nothing blocks the main thread (the user's decision): what grows with the data runs on Room's
    executors, OkHttp's threads or `@DefaultDispatcher`, and debug builds log main-thread disk and network access
    with `StrictMode`; with the baseline and final numbers from the phone;
  - decision superseding `catalog-search-category-filter-and-sort-rules-20261213-063115`: the rule (search key,
    title only, ties by id), run in SQL over `searchTitle` and `priceUsdCents`, `LIKE` with escaped wildcards, the
    300 ms debounce and its exceptions;
  - edit the money note: `priceUsdCents` is a sort key only, the exact price stays TEXT;
  - knowledge: FakeStore has no server paging or search (`offset`, `page`, `skip`, `title`, `q` ignored, checked
    2026-12-13): add it to the FakeStore note;
  - knowledge: Room's Gradle plugin copies schemas to `androidTest` assets only; Robolectric migration tests need
    them in the unit tests' assets;
  - knowledge: `ThreePaneScaffold` moves the focus to the pane it navigates to unless
    `shouldAutoFocusCurrentDestination` is false; `PaneScaffoldDirective.equals` ignores that flag, so the navigator
    keeps the first directive; a device reports keyboard input on the first composition.
- [ ] **Step 2: `docs/design-patterns.md`:** the Observer entry names `ProductRepository.observeChanges`, the
  snapshots and `ExchangeRateRepository`'s flows; Repository and Data Mapper entries still hold.
- [ ] **Step 3: README** (Spanish): check that what it says about the search is still true; add nothing it does not
  need.
- [ ] **Step 4: Commit** `docs: record how the catalog searches at scale`

### Task 13: Verify, try it on the phone, and update the PR

- [ ] **Step 1:** `./gradlew assembleDebug testDebugUnitTest lint`, then `./gradlew detekt`, then
  `./gradlew koverVerifyDebug`. Expected: all green, lint with only the 6 known warnings.
- [ ] **Step 2: The migration, on the phone.** It still has schema v1 with Task 0b's 10,000 products. In airplane
  mode, install the debug build without uninstalling. The app opens and shows the 10,000 products: the migration
  kept the cache, off the main thread (no `Skipped N frames` while it runs).
- [ ] **Step 3: The same measurement as Task 0b**, with the same gestures, and the same numbers recorded:
  `dumpsys gfxinfo`, `Choreographer: Skipped` lines, ANRs, and now `StrictMode` lines (none may come from
  `com.rosenlabs.shelf`). Also search "pack" and "cafe", each order, rotate, open a product and go back.
- [ ] **Step 4: Back to normal:** airplane mode off, pull to refresh (the 20 FakeStore products replace the
  10,000), `svc power stayon false`.
- [ ] **Step 5:** push `feature/catalog`; `gh pr checks 6` until green. No screenshot should change.
- [ ] **Step 6:** update PR #6's description: the focus fix and its cause, the re-recorded screenshots, the storage
  errors, and this redesign with its decisions and the before and after numbers with 10,000 products. It ends with
  the Claude Code line.
- [ ] **Step 7:** update the AI-log draft with this session's candidates. AI-LOG.md is written only after the user
  approves it.
