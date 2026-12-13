## Screenshot coverage per screen

- id: screenshot-coverage-per-screen-20261213-063115
- type: testing_pattern
- status: active
- platform: android
- area: screenshots
- date: 2026-12-13
- verified: 2026-12-13

- **Full matrix** (light/dark × es/en × phone/tablet, 8 images each): the catalog list with content, the product detail, and the two-pane tablet layout (it counts as the tablet case of both).
- **Two combinations each** (phone light es, tablet dark en): loading, error, empty catalog, no results, the offline banner and the reference-rate banner.
- **Extras:** the list on a phone in landscape, and the list and the detail at 200% font scale.
- Devices: `RobolectricDeviceQualifiers.Pixel7` and `RobolectricDeviceQualifiers.MediumTablet`; `+night` and `+es` qualifiers on top.

Decided by the user on 2026-12-13, accepting Claude's recommendation. The full matrix for every state would be more than 60 images and would cover nothing new.
