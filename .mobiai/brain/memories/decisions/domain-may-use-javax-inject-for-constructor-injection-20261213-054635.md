## Domain may use javax.inject for constructor injection

- id: domain-may-use-javax-inject-for-constructor-injection-20261213-054635
- type: architecture_decision
- status: active
- platform: android
- area: architecture
- date: 2026-12-13
- verified: 2026-12-13

### Decision
Domain classes may use `@Inject constructor` from `javax.inject`, the standard JSR-330 annotation. It is the one exception to a pure Kotlin domain: nothing else from a framework, and nothing from Hilt or Dagger (`dagger.*`), goes there. Hilt modules, `@Binds` and qualifiers stay in each feature's `di/` package.

### Reason
`javax.inject` is the standard annotation, not Hilt, and it has no Android code. With it, use cases are constructor-injected without a Hilt module per use case, and the domain stays free of Android and Hilt. It refines the layer decision (domain imports no Android or framework code): `javax.inject` is allowed there, and `layer_guard.py` already allows it.

### Files
- CLAUDE.md
- .claude/hooks/layer_guard.py
