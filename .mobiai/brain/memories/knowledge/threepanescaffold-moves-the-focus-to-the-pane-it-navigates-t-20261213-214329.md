## ThreePaneScaffold moves the focus to the pane it navigates to

- id: threepanescaffold-moves-the-focus-to-the-pane-it-navigates-t-20261213-214329
- type: knowledge
- status: active
- platform: android
- area: catalog
- date: 2026-12-13
- verified: 2026-12-13

With material3-adaptive 1.3.0, `NavigableListDetailPaneScaffold` focuses the pane it navigates to unless the navigator's `PaneScaffoldDirective.shouldAutoFocusCurrentDestination` is false. On a phone, going back from the detail lands on the list's first focusable element, the search field, and opens the keyboard. The same happened after rotating.

Two details stop the flag from depending on the input mode:
- `PaneScaffoldDirective.equals` ignores the flag, so `rememberListDetailPaneScaffoldNavigator` keeps the first directive it received.
- On a device the first composition reports keyboard input mode, even when a tap opened the app.

So the catalog always sets it to false (`rememberCatalogNavigator`). Seen on a Motorola Edge 50 Ultra (API 37) and reproduced in Robolectric tests on 2026-12-13.

### Files
- app/src/main/kotlin/com/rosenlabs/shelf/feature/catalog/presentation/CatalogListDetail.kt
