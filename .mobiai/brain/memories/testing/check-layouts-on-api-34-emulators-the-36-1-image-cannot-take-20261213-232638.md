## Check layouts on API 34 emulators: the 36.1 image cannot take screenshots

- id: check-layouts-on-api-34-emulators-the-36-1-image-cannot-take-20261213-232638
- type: testing_pattern
- status: active
- platform: android
- area: emulator
- date: 2026-12-13
- verified: 2026-12-13

On 2026-12-13, with emulator 37.3.10 on Windows, the `android-36.1` `google_apis_playstore` x86_64 image could not take a screenshot: `adb exec-out screencap` returned 72 bytes, and `screencap` and SurfaceFlinger's `RegionSampling` thread aborted with SIGABRT. It happened with `-gpu swiftshader_indirect`, `swangle_indirect` and `host`. Rotating then killed `system_server` (`DEAD_OBJECT` in `AsyncRotationController`). The Zygote logged "Class not found for preloading: android.window.ScreenCapture...", so the image and the emulator disagree about screen capture. None of it came from the app.

The `android-34` `google_apis` x86_64 image works headless with `-gpu swiftshader_indirect`: screenshots, rotation and uiautomator dumps.

Shelf's two emulators, created with:

```
avdmanager create avd -n shelf_phone -k "system-images;android-34;google_apis;x86_64" -d pixel_7
avdmanager create avd -n shelf_tablet -k "system-images;android-34;google_apis;x86_64" -d pixel_tablet
```

Set `hw.keyboard=no` in each `config.ini`: with a hardware keyboard the input mode starts as keys, and the focus behaves differently from a phone. Start one at a time (`emulator -avd shelf_phone -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect`). The Pixel Tablet's natural orientation is landscape, so `user_rotation 0` is landscape there. Its image ships YouTube, whose StrictMode lines show in logcat: filter them by Shelf's pid.
