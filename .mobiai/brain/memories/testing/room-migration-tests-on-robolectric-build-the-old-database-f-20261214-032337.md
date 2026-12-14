## Room migration tests on Robolectric build the old database from the exported schema (MigrationTestDatabase)

- id: room-migration-tests-on-robolectric-build-the-old-database-f-20261214-032337
- type: testing_pattern
- status: active
- platform: android
- area: database
- date: 2026-12-14
- verified: 2026-12-14
- supersedes: room-migration-tests-on-robolectric-build-the-old-database-f-20261213-214329

Room's `MigrationTestHelper` (room-testing 2.8.5) reads `schemas/<database class>/<version>.json` from the instrumentation's assets. Room's Gradle plugin copies the schemas only to the androidTest assets. On Robolectric 4.18.1 with AGP 9.5.3, adding the schemas folder to the unit test component's assets (`HasUnitTest.unitTest.sources.assets.addStaticSourceDirectory`) still failed: `FileNotFoundException: Cannot find the schema file in the assets folder`.

### Pattern
`MigrationTestDatabase` (test sources, app shell package) does it for every feature:
- `create(version, inserts)` builds the old database from the committed `<version>.json` (each entity's `createSql` and its indices) and inserts rows;
- `queryMigrated(sql)` opens it with `Room.databaseBuilder(...).addShelfMigrations()`, the same list the app's builder uses, so Room runs every migration up to the latest version and validates the result. A column or an index that differs fails with "Migration didn't properly handle".

`ProductMigrationsTest` (from versions 1 and 2) and `CartMigrationsTest` (from version 3) use it. Each test migrates to the latest version, so a test that starts at version 1 runs the whole chain. A new migration gets a test there, and its `MIGRATION_x_y` goes into `addShelfMigrations()`.

Checked on 2026-12-13: removing a migration's `CREATE INDEX` makes its tests fail.

### Files
- app/src/test/kotlin/com/rosenlabs/shelf/MigrationTestDatabase.kt
- app/src/test/kotlin/com/rosenlabs/shelf/feature/catalog/data/local/ProductMigrationsTest.kt
- app/src/test/kotlin/com/rosenlabs/shelf/feature/cart/data/local/CartMigrationsTest.kt
