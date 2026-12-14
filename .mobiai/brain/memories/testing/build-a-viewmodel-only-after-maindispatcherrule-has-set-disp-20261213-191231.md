## Build a ViewModel only after MainDispatcherRule has set Dispatchers.Main

- id: build-a-viewmodel-only-after-maindispatcherrule-has-set-disp-20261213-191231
- type: testing_pattern
- status: active
- platform: android
- area: testing
- date: 2026-12-13
- verified: 2026-12-13

A test-class property initializer runs before JUnit rules. A ViewModel built there creates viewModelScope with the real Dispatchers.Main, before MainDispatcherRule calls setMain. stateIn's upstream then waits on a dispatcher the test never runs, and Turbine's expectMostRecentItem() fails with "No item was found". Build the ViewModel inside the test, or as a `by lazy` property.

### Files
- app/src/test/kotlin/com/rosenlabs/shelf/feature/catalog/presentation/detail/ProductDetailViewModelTest.kt
