## NavHost animates a back gesture with its own predictive transitions

- id: navhost-animates-a-back-gesture-with-its-own-predictive-tran-20261214-041346
- type: knowledge
- status: active
- platform: android
- area: navigation
- date: 2026-12-14
- verified: 2026-12-14

### Fact
Navigation Compose 2.10.2's `NavHost` uses `predictivePopEnterTransition` and `predictivePopExitTransition` while a predictive back gesture is in progress, not `popEnterTransition`/`popExitTransition`. Their defaults (`DefaultNavTransitions`) are a spring `fadeIn` and `scaleOut(targetScale = 0.7f)`: the leaving screen shrinks under the finger. The `NavHost` overload with only enter/exit/popEnter/popExit keeps those defaults. Predictive back is on by default for apps targeting API 36 and newer; Shelf targets 37.

### How we found it
Setting the four usual transitions to `None` removed the cross-fade, but the user still saw the cart shrink on an API 37 phone, going back with the gesture. The earlier test tapped the top bar's arrow, which never runs the predictive transitions.

### Testing it
`ShelfAppTest` sends the gesture with `activity.onBackPressedDispatcher.dispatchOnBackStarted(BackEventCompat(...))` and `dispatchOnBackProgressed(... progress = 0.5f ...)`, then checks the screen's bounds. The `shelf_tablet` emulator (API 34) did not show the animation from `adb shell input motionevent`, even with `enable_back_animation` set: check this on an API 35+ device or in Robolectric.

### Files
- app/src/main/kotlin/com/rosenlabs/shelf/ShelfNavHost.kt
- app/src/test/kotlin/com/rosenlabs/shelf/ShelfAppTest.kt
