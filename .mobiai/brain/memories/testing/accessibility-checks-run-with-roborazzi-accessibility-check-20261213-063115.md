## Accessibility checks run with roborazzi-accessibility-check

- id: accessibility-checks-run-with-roborazzi-accessibility-check-20261213-063115
- type: testing_pattern
- status: active
- platform: android
- area: accessibility
- date: 2026-12-13
- verified: 2026-12-13

- Screen tests run ATF (Accessibility Test Framework) checks with Roborazzi's `roborazzi-accessibility-check` module, and fail on ATF errors.
- Compose's `enableAccessibilityChecks()` is not used: it does nothing on Robolectric (see the knowledge note).
- The rules they back up: each product card is one node for TalkBack ("title, price") with a decorative image; section titles are headings; errors and snackbars are announced (live region); touch targets are 48 dp or more; AA contrast in both themes; screenshots at 200% font scale.

Decided by the user on 2026-12-13, accepting Claude's recommendation.
