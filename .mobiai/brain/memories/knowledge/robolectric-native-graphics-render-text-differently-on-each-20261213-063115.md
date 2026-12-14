## Robolectric native graphics render text differently on each OS

- id: robolectric-native-graphics-render-text-differently-on-each-20261213-063115
- type: knowledge
- status: active
- platform: android
- area: testing
- date: 2026-12-13
- verified: 2026-12-13

Robolectric loads a native graphics runtime built per OS (`native/<os>/<arch>/`, `libandroid_runtime` for SDK 35+). The font files are the same everywhere (from `nativeruntime-dist-compat`), but rendering differs, and screenshots recorded on Windows fail when verified on Linux.

Robolectric maintainer: "There are no guarantees that rendering will be consistent across different platforms." Sources: https://github.com/android/nowinandroid/issues/1242#issuecomment-2032962982, https://github.com/takahirom/roborazzi/issues/351. The Roborazzi FAQ recommends recording and verifying on CI.
