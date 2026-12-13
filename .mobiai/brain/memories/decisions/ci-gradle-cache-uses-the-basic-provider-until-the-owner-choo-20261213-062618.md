## CI Gradle cache uses the basic provider until the owner chooses

- id: ci-gradle-cache-uses-the-basic-provider-until-the-owner-choo-20261213-062618
- type: architecture_decision
- status: deprecated
- platform: android
- area: ci
- date: 2026-12-13
- verified: 2026-12-13

### Decision
`.github/actions/setup-android-build` sets `cache-provider: basic` in `gradle/actions/setup-gradle@v6`. Only `develop` and `main` save the cache.

### Reason
The default provider, `enhanced`, means accepting Gradle's proprietary terms of use. Accepting a license for the repository is the owner's call, and the agent should not make it. `basic` is MIT and needs no new terms. PR #5 asks the owner to choose.

### Revisit
When the owner chooses. Switching to `enhanced` is one line, and it adds restore keys, cleanup and deduplication.

### Files
- .github/actions/setup-android-build/action.yml
