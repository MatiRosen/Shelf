## Make a Room write fail in a test with a SQLite trigger that raises ABORT

- id: make-a-room-write-fail-in-a-test-with-a-sqlite-trigger-that-20261214-025326
- type: testing_pattern
- status: active
- platform: android
- area: room
- date: 2026-12-14
- verified: 2026-12-14

### Pattern
To test what a repository does when Room refuses a write, add a trigger to the test database:
`CREATE TRIGGER refuse_product_2 BEFORE INSERT ON products WHEN NEW.id = 2 BEGIN SELECT RAISE(ABORT, 'disk full'); END`.
The insert throws a `SQLiteException`, as a full disk would, and the test also proves the transaction rolled back the rows written before it.

### Why
With `@Upsert` a duplicate id no longer fails, so inserting one stopped being a way to force an error. A trigger fails exactly the row the test picks, on a real database.

### Files
- app/src/test/kotlin/com/rosenlabs/shelf/feature/catalog/data/OfflineFirstProductRepositoryTest.kt
