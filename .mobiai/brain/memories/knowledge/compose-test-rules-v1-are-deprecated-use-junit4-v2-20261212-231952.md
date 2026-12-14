## Compose test rules v1 are deprecated; use junit4.v2

- id: compose-test-rules-v1-are-deprecated-use-junit4-v2-20261212-231952
- type: knowledge
- status: active
- platform: android
- area: testing
- date: 2026-12-12
- verified: 2026-12-12

createComposeRule and createAndroidComposeRule from androidx.compose.ui.test.junit4 are deprecated in the 2026.12 BOM. The v2 versions (androidx.compose.ui.test.junit4.v2) use StandardTestDispatcher: queued coroutines need explicit synchronization (waitForIdle, mainClock) in tests that relied on immediate execution.
