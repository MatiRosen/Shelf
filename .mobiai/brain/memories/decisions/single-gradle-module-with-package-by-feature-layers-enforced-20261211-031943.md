## Single Gradle module with package-by-feature, layers enforced by Konsist tests

- id: single-gradle-module-with-package-by-feature-layers-enforced-20261211-031943
- type: architecture_decision
- status: active
- platform: android
- area: architecture
- date: 2026-12-11
- verified: 2026-12-11

### Decision
One `:app` module. Code is split by feature (`feature/<name>/{data,domain,presentation,di}`) plus `core/`. Konsist architecture tests enforce the dependency rules: domain imports no Android or framework code, presentation does not import data, and features do not import each other's internals.

### Reason
The app has a handful of features. Gradle modules would add convention plugins, more build files and slower syncs, and would bring no benefit at this size. Konsist gives the same guarantee modules would give (a broken layer rule fails the build), with none of that cost.

### Revisit
If the app grows to several teams or features that ship separately, split `core/*` and each `feature/*` into Gradle modules along the same package boundaries.
