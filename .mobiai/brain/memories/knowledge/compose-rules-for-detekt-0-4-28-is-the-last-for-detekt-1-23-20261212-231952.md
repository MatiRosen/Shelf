## Compose rules for detekt: 0.4.28 is the last for detekt 1.23

- id: compose-rules-for-detekt-0-4-28-is-the-last-for-detekt-1-23-20261212-231952
- type: knowledge
- status: active
- platform: android
- area: build
- date: 2026-12-12
- verified: 2026-12-12

io.nlopez.compose.rules:detekt 0.5.0 and newer are built against detekt 2.0 alphas. With detekt 1.23.8 they load without error and report nothing. 0.4.28 works. detekt 1.23.8 and Kover 0.9.11 print Gradle deprecation warnings (removals in Gradle 10 and 11); they are harmless on Gradle 9.

### Files
- app/build.gradle.kts
- config/detekt/detekt.yml
