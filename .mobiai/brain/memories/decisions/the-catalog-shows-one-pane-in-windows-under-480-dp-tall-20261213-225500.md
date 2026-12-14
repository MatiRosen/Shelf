## The catalog shows one pane in windows under 480 dp tall

- id: the-catalog-shows-one-pane-in-windows-under-480-dp-tall-20261213-225500
- type: architecture_decision
- status: active
- platform: android
- area: ui
- date: 2026-12-13
- verified: 2026-12-13

Decided by the owner on 2026-12-13, after seeing the catalog in landscape on a Motorola Edge 50 Ultra.

With Material's default directive, a phone in landscape (964 x 434 dp) showed the list and the detail side by side. The list pane was about 320 dp wide, so the grid (cards at least 160 dp wide) got one column, and a card with its square photo was about 375 dp tall, more than the roughly 320 dp under the top bar. Not one product fit, even after scrolling. The detail pane had the same problem: its 280 dp photo pushed the price below the fold.

`catalogPaneDirective` keeps Material's layout but allows one horizontal pane when the window is under `HEIGHT_DP_MEDIUM_LOWER_BOUND` (480 dp). On that phone the grid then takes the whole width, five columns with cards about 270 dp tall, and the detail opens on its own screen. Tablets keep Material's layout (two panes, or three partitions on large widths).

The detail, which then takes the whole window, puts its photo on the left and the text on the right when the window is at least 600 dp wide and under 480 dp tall (961efe3), so the title and the price show without scrolling. The width condition keeps a small phone in portrait (Robolectric's default device is 320 x 470 dp) stacked.

Options the owner turned down: keeping two panes with the list as rows (a second card design, and the detail beside it stays cramped), and shrinking the photo in short windows (one product at a time).
