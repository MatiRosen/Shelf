## Room migration tests on Robolectric build the old database from the exported schema

- id: room-migration-tests-on-robolectric-build-the-old-database-f-20261213-214329
- type: testing_pattern
- status: active
- platform: android
- area: database
- date: 2026-12-13
- verified: 2026-12-13

Room's `MigrationTestHelper` (room-testing 2.8.5) reads `schemas/<database class>/<version>.json` from the instrumentation's assets. Room's Gradle plugin copies the schemas only to the androidTest assets. On Robolectric 4.18.1 with AGP 9.5.3, adding the schemas folder to the unit test component's assets (`HasUnitTest.unitTest.sources.assets.addStaticSourceDirectory`) still failed: `FileNotFoundException: Cannot find the schema file in the assets folder`.

So `ProductMigrationsTest` builds the version 1 database itself from the committed `1.json` (each entity's `createSql`), inserts rows, and opens it with `Room.databaseBuilder(...).addMigrations(MIGRATION_1_2)`. Room runs the migration, then validates the result against version 2 and fails with "Migration didn't properly handle" if a column or an index differs. Checked on 2026-12-13: removing the migration's `CREATE INDEX` makes both tests fail.

### Files
- app/src/test/kotlin/com/rosenlabs/shelf/feature/catalog/data/local/ProductMigrationsTest.kt
