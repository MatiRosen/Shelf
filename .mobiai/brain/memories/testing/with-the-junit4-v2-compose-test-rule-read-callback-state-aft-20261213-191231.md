## With the junit4.v2 Compose test rule, read callback state after waitForIdle

- id: with-the-junit4-v2-compose-test-rule-read-callback-state-aft-20261213-191231
- type: testing_pattern
- status: active
- platform: android
- area: compose
- date: 2026-12-13
- verified: 2026-12-13

After performClick, a plain list that a callback fills (for example from a LaunchedEffect that reacts to the click) can still be empty: the v2 rule does not run pending effects before returning. Call compose.waitForIdle() before asserting on state outside Compose. Assertions on nodes (onNodeWithTag) synchronize on their own.

### Files
- app/src/test/kotlin/com/rosenlabs/shelf/feature/catalog/presentation/CatalogListDetailTest.kt
