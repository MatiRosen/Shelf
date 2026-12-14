## Room's processor reads an abstract member of the database class as a DAO, even one RoomDatabase implements

- id: room-s-processor-reads-an-abstract-member-of-the-database-cl-20261213-214329
- type: knowledge
- status: active
- platform: android
- area: database
- date: 2026-12-13
- verified: 2026-12-13

With Room 2.8.5 and KSP, `ShelfDatabase : RoomDatabase(), CatalogDatabase` failed to compile once `CatalogDatabase` declared `val invalidationTracker: InvalidationTracker`. The errors were "Dao class must be annotated with @Dao - androidx.room.InvalidationTracker" and "needs to have either an empty constructor or a constructor that takes ShelfDatabase". `RoomDatabase` already has a public, open `invalidationTracker`, but the processor reads the interface's member as abstract, and every abstract member of a database as a DAO getter.

Fix: override it in the database class, `override val invalidationTracker: InvalidationTracker get() = super.invalidationTracker`. Seen on 2026-12-13.

### Files
- app/src/main/kotlin/com/rosenlabs/shelf/ShelfDatabase.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/data/local/CatalogDatabase.kt
