## KSP 2.3.15 fails with 'Number of loaded files in snapshots differs'

- id: ksp-2-3-15-fails-with-number-of-loaded-files-in-snapshots-di-20261213-191231
- type: platform_workaround
- status: temporary
- platform: android
- area: gradle
- date: 2026-12-13
- verified: 2026-12-13
- review_after: 2027-03-13

### Symptom
kspDebugKotlin or kspDebugUnitTestKotlin fails with "Number of loaded files in snapshots differs", usually right after resources or test sources change, or when testDebugUnitTest and detekt run in one Gradle invocation.

### Workaround
Delete app/build/kspCaches and run again; run testDebugUnitTest and detekt in separate invocations. A run that fails this way never reaches the tests, so the JUnit XML in app/build/test-results is from the previous run: delete it before reading results.

### Resolution
Documented only. Check again when KSP is upgraded.

### Files
- app/build.gradle.kts
