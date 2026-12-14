## The launcher icon's vectors are its only source; the WebP icons are drawn from them

- id: the-launcher-icon-s-vectors-are-its-only-source-the-webp-ico-20261214-062741
- type: architecture_decision
- status: active
- platform: android
- area: resources
- date: 2026-12-14
- verified: 2026-12-14

### Decision
The launcher icon is drawn once, as the adaptive icon's two vectors (drawable/ic_launcher_background.xml and
drawable/ic_launcher_foreground.xml). API 24 and 25, which minSdk 24 still supports, have no adaptive icons and show
mipmap-<density>/ic_launcher*.webp. `python tools/launcher_icon.py` draws those 10 files from the vectors, and
`--check` exits with 1 when they no longer match. Nobody edits the WebP files by hand.

### Why
Lint checks that every density has an icon and its shape, not what it shows. A change to the vectors alone would
leave Android 7 with the old icon, and nothing would notice. The script reads the vectors themselves, so it cannot fall
behind them; it stops with an error on anything of the vector format it does not draw (groups, strokes, curves),
rather than drawing a different icon.

### Decided by
Claude, on 2026-12-14, from a finding of /review-pr on the PR that added the icon. The user accepted the icon itself
as Claude drew it.

### Files
- tools/launcher_icon.py
- app/src/main/res/drawable/ic_launcher_foreground.xml
- app/src/main/res/drawable/ic_launcher_background.xml
