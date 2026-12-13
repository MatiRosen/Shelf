## Hilt 2.61 needs kotlin-metadata-jvm 2.5.0 with Kotlin 2.5

- id: hilt-2-61-needs-kotlin-metadata-jvm-2-5-0-with-kotlin-2-5-20261212-231952
- type: knowledge
- status: active
- platform: android
- area: build
- date: 2026-12-12
- verified: 2026-12-12

Hilt 2.61 (latest on 2026-12-12) depends on kotlin-metadata-jvm 2.3.21. With Kotlin 2.5.0, hiltJavaCompileDebug fails: 'Provided Metadata instance has version 2.5.0, while maximum supported version is 2.4.0'. Fix: ksp("org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0"). Remove it when a Hilt release depends on 2.5 or newer.

### Files
- app/build.gradle.kts
