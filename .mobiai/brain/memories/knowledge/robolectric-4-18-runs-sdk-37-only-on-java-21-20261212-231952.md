## Robolectric 4.18 runs SDK 37 only on Java 21

- id: robolectric-4-18-runs-sdk-37-only-on-java-21-20261212-231952
- type: knowledge
- status: active
- platform: android
- area: testing
- date: 2026-12-12
- verified: 2026-12-12

With targetSdk 37, Robolectric 4.18.1 refuses to start on Java 17: 'Android SDK 37 requires Java 21'. The Kotlin toolchain is 21 for that reason. compileOptions keeps the bytecode at Java 17 (class major version 61, checked with javap).

### Files
- app/build.gradle.kts
