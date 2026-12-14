## Features depend on each other without cycles; the app shell fills slots

- id: features-depend-on-each-other-without-cycles-the-app-shell-f-20261214-025252
- type: architecture_decision
- status: active
- platform: android
- area: architecture
- date: 2026-12-14
- verified: 2026-12-14

### Decision
- The dependencies between features form no cycle. A Konsist test (`features depend on each other without cycles`) and `layer_guard.py` check it on production code; each reports a cycle as `a -> b -> a`.
- When a feature shows another's controls, it takes them as composable slots. The catalog's `CatalogCartSlots` has three: an action in the top bar, a control on each card and one in the detail, empty by default. `ShelfNavHost`, in the app shell, fills them with the cart's routes; it is the one place that knows both features.
- Today the cart reads the catalog's domain (`ProductRepository.observeProducts`) and the exchange rate's; the catalog imports nothing from the cart.
- Test code may cross: the catalog's screenshot tests fill the slots with the cart's stateless composables (`cartSlotsSample()`), so the images show what the user sees.

### Reason
The cart needs the catalog's products, and the catalog shows the cart's buttons. Importing both ways would tie the two features together. Slots keep the catalog independent of the cart and its tests free of it.

### Decided by
The user, on 2026-12-13, in the cart's design session, accepting Claude's recommendation.

### Files
- app/src/test/kotlin/com/rosenlabs/shelf/architecture/LayerRules.kt
- app/src/test/kotlin/com/rosenlabs/shelf/architecture/ArchitectureTest.kt
- .claude/hooks/layer_guard.py
- app/src/main/kotlin/com/rosenlabs/shelf/ShelfNavHost.kt
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/presentation/CatalogCartSlots.kt
