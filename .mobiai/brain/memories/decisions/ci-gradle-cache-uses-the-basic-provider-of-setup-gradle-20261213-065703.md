## CI Gradle cache uses the basic provider of setup-gradle

- id: ci-gradle-cache-uses-the-basic-provider-of-setup-gradle-20261213-065703
- type: architecture_decision
- status: active
- platform: android
- area: ci
- date: 2026-12-13
- verified: 2026-12-13
- supersedes: ci-gradle-cache-uses-the-basic-provider-until-the-owner-choo-20261213-062618

### Decision
`.github/actions/setup-android-build` sets `cache-provider: basic` in `gradle/actions/setup-gradle@v6`. Only `develop` and `main` save the cache; PR runs restore their base branch's.

### Reason
The owner chose `basic` on 2026-12-13, in PR #5. It is MIT and wraps `actions/cache`. The default provider, `enhanced`, is a proprietary component, and using it means accepting Gradle's terms of use.

### Trade-off
`basic` has one exact cache key (a hash of the build files) with no restore keys, cleanup or deduplication. A change to any build file starts from an empty cache. A cold CI run takes about 4 minutes.

### Files
- .github/actions/setup-android-build/action.yml
