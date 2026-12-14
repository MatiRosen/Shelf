## Catalog uses a list-detail pane scaffold: detail beside the list on wide screens

- id: catalog-uses-a-list-detail-pane-scaffold-detail-beside-the-l-20261213-063114
- type: architecture_decision
- status: active
- platform: android
- area: navigation
- date: 2026-12-13
- verified: 2026-12-13

### Decision
The `Catalog` destination hosts `NavigableListDetailPaneScaffold` (material3-adaptive).
- Narrow windows show one pane at a time: tapping a product shows the detail full screen, and back returns to the list.
- Wide windows (tablets, wide landscape) show the list and the detail side by side.
- One type-safe route, `Catalog`. `ProductDetailScreen` is still its own screen, with its own ViewModel, test tags and previews.
- The selected product survives rotation and folding, and the scaffold handles predictive back.

### Reason
List-detail is Material's canonical layout for browsing items with a detail. A full-screen detail of one product with one image wastes a tablet.

### Decided by
The user, on 2026-12-13, after asking Claude to explain the difference with a separate Navigation route for the detail. That alternative is also valid and simpler to explain.
