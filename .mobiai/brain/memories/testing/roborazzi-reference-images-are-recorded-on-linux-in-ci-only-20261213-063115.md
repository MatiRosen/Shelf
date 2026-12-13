## Roborazzi reference images are recorded on Linux in CI only

- id: roborazzi-reference-images-are-recorded-on-linux-in-ci-only-20261213-063115
- type: testing_pattern
- status: active
- platform: android
- area: screenshots
- date: 2026-12-13
- verified: 2026-12-13

- Committed reference PNGs come from `ubuntu-latest`. A CI job records them on demand (`recordRoborazziDebug`) and commits them to the branch.
- CI verifies on every PR (`./gradlew testDebugUnitTest -Proborazzi.test.verify=true` in `ci.yml`) with a small tolerance for antialiasing: `SimpleImageComparator(maxDistance = 0.007F, hShift = 1, vShift = 1)` and `changeThreshold = 0F`.
- On Windows, screenshot tests run in compare mode for local review only. Images recorded on Windows are never committed.

Why: Robolectric's native graphics render text differently on each OS (see the knowledge note), so images recorded on Windows fail on Linux. The Roborazzi FAQ recommends recording and verifying on CI.

Decided by the user on 2026-12-13, accepting Claude's recommendation (the alternatives were a large tolerance, or installing WSL to record locally).
