## paging-testing's flingTo jumps at the threshold, not at the target, with an unconfined dispatcher

- id: paging-testing-s-flingto-jumps-at-the-threshold-not-at-the-t-20261213-214329
- type: testing_pattern
- status: active
- platform: android
- area: catalog
- date: 2026-12-13
- verified: 2026-12-13

paging-testing 3.5.3: `asSnapshot { flingTo(900) }` reads every position from the current one to the target, without suspending. With jumps on (`jumpingSupported = true`, `jumpThreshold = 90`) and `UnconfinedTestDispatcher` as Main, the first position past the threshold (180) invalidates at once. The rest of the fling reads the old generation. The snapshot then holds the 90 products around position 180, not 900.

So a ViewModel test can check that a fling jumped (the first page is gone, few products are loaded), not where it lands. The fling test fails without `jumpThreshold`: checked on 2026-12-13.

### Files
- app/src/test/kotlin/com/rosenlabs/shelf/feature/catalog/presentation/list/CatalogViewModelTest.kt
