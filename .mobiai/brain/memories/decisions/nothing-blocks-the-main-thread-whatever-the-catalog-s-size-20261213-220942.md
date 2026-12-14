## Nothing blocks the main thread, whatever the catalog's size

- id: nothing-blocks-the-main-thread-whatever-the-catalog-s-size-20261213-220942
- type: architecture_decision
- status: active
- platform: android
- area: performance
- date: 2026-12-13
- verified: 2026-12-13

### Decision
- Nothing that grows with the data runs on the main thread. Room's `suspend` functions are main-safe; network calls run on `@IoDispatcher` through `networkResult`. Any other work that grows with the data (mapping a whole answer, reading and formatting a page) moves to an injected dispatcher (`@DefaultDispatcher`) with `withContext`. CLAUDE.md rule 11 says it.
- The catalog never holds the whole list: SQL searches, filters, sorts and counts, and Paging loads the pages around the user (see the Paging and search notes of 2026-12-13).
- Debug builds turn on `StrictMode.ThreadPolicy.detectAll().penaltyLog()` in `ShelfApplication`, so main-thread disk and network access shows in logcat.

### Measured
Motorola Edge 50 Ultra (API 37), debug builds, 10,000 cached products, airplane mode. The same scripted gestures ran from a cold start: type "backpack" and delete it letter by letter, then pick a category, change the order twice, go back to "All", and fling 40 times. Before is the in-memory build (17:06), after is a999981:

| Phase | Before: janky frames, p99 | After: janky frames, p99 |
|---|---|---|
| Cold start | 4 of 33, 1950 ms | 3 of 9, 400 ms |
| Typing | 45 of 107 (42 %), 900 ms | 39 of 115 (34 %), 150 ms |
| Category and order | 41 of 414 (9.9 %), 101 ms | 39 of 358 (10.9 %), 65 ms |
| Flings | 54 of 2260 (2.4 %), 16 ms | 47 of 2268 (2.1 %), 17 ms |

- `Choreographer: Skipped N frames`: before 41, 168 and 33 at start, then 76 and 76 while typing. After: only the 40 or 41 on the first frame, which both builds show.
- No ANR in either. The first launch after the update migrated the 10,000 rows (schema 1 to 2) with no frames skipped beyond the first frame.
- StrictMode, after: one violation per launch, `newSSLContext` (about 170 ms) when Hilt builds the `OkHttpClient` for the catalog's ViewModel on the main thread. Nothing from Room or the paging source.
- That violation is fixed: Retrofit gets the `OkHttpClient` lazily (`buildRetrofit`, a virtual proxy) and `networkResult` runs each call on `@IoDispatcher`, so the first call builds the client off the main thread. On the same phone, StrictMode then reported no violation.

### Reason
A catalog that grows must not freeze the screen or end in an ANR. With 10,000 products the in-memory version read, mapped, filtered and sorted the whole list on the main thread on every keystroke.

### Decided by
The user, on 2026-12-13: "nothing may block the main thread; the app must not freeze or crash with 10,000 products".

### Files
- app/src/main/kotlin/com/rosenlabs/shelf/ShelfApplication.kt
- app/src/main/kotlin/com/rosenlabs/shelf/core/dispatchers/DefaultDispatcher.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/presentation/list/CatalogPagingSource.kt
