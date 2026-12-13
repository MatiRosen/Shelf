## Compose enableAccessibilityChecks does nothing on Robolectric

- id: compose-enableaccessibilitychecks-does-nothing-on-robolectri-20261213-063116
- type: knowledge
- status: active
- platform: android
- area: testing
- date: 2026-12-13
- verified: 2026-12-13

`ComposeUiTest.enableAccessibilityChecks()` requires API 34+ on a device. On Robolectric it only logs a warning (KDoc: "not supported on Robolectric", b/332778271). For JVM tests use Roborazzi's `roborazzi-accessibility-check` module (ATF, `checkRoboAccessibility`).

Source: androidx `compose/ui/ui-test-accessibility/.../ComposeUiTestExt.android.kt`, and the Roborazzi `roborazzi-accessibility-check/README.md`.
