## Judge Compose smoothness on a release build, not on debug

- id: judge-compose-smoothness-on-a-release-build-not-on-debug-20261213-223044
- type: testing_pattern
- status: active
- platform: android
- area: performance
- date: 2026-12-13
- verified: 2026-12-13

On a Motorola Edge 50 Ultra (API 37), 20 products, the same script switched categories 16 times on three builds of one commit (1faf173):

| Build | Cold start | Category switch, 99th percentile frame |
|---|---|---|
| debug | 979 ms | 81 to 105 ms |
| release, no R8 (as configured on 2026-12-13) | 235 ms | 44 to 53 ms |
| release with R8 (minify and shrink resources, a throwaway build) | 210 ms | 27 to 28 ms |

Raw frames (`adb exec-out screenrecord --output-format=raw-frames --size 304x676 -`, RGB888 with no header, one frame per screen change; stop it with `pkill -INT screenrecord`) showed why debug looks janky: the chip changes, the grid keeps the old products for about 10 frames, then shows the new cards with Coil's grey placeholder for one frame, then the photos. In release with R8 the chip, the grid and the photos change in one frame.

A system trace of the release build showed the app drawing in about 4 ms per frame. The frames after a tap still come late because the RenderThread waits for buffers (`dequeueBuffer`, `waitForBufferRelease`, jank type "SurfaceFlinger Stuffing") while this phone switches its refresh rate with each touch (60, 90 and 120 Hz). That part is the platform's, not the app's.

The release build has run R8 since 101926b, with no keep rule of the app's own. On 2026-12-13 a walk through every catalog screen of that build on the phone (search, category, order, detail, two panes, process death, offline refresh) found no R8 breakage. CI builds only the debug variant, so R8 runs only on the release tag: after adding a library that uses reflection or serialization, install a release build and walk it through.

So: measure and judge smoothness on a release build (signed with the debug key to install over the debug one), and compile it with `cmd package compile -m speed-profile -f` before measuring.
