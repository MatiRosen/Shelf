## Navigation Compose with type-safe routes, not Navigation 3

- id: navigation-compose-with-type-safe-routes-not-navigation-3-20261211-031943
- type: architecture_decision
- status: active
- platform: android
- area: navigation
- date: 2026-12-11
- verified: 2026-12-11

### Decision
Navigation uses `androidx.navigation:navigation-compose` (2.10) with `@Serializable` routes. The Android CLI template came with Navigation 3, and it was replaced in the first commit.

### Reason
Navigation Compose is a project requirement. Type-safe routes remove string routes and argument bundles. Adaptive layouts for tablets are built with window size classes and adaptive scaffolds on top of it.
