## setup-gradle v6: the default cache is proprietary, basic is MIT with an exact key

- id: setup-gradle-v6-the-default-cache-is-proprietary-basic-is-mi-20261213-062617
- type: knowledge
- status: active
- platform: android
- area: ci
- date: 2026-12-13
- verified: 2026-12-13

Checked on 2026-12-13 against the gradle/actions v6.5.0 docs and release notes.

- From v6, the default `cache-provider: enhanced` uses `gradle-actions-caching`, a proprietary component under Gradle's terms of use. It is free for public repositories. Using v6 with the default means accepting those terms.
- `cache-provider: basic` is MIT and wraps `actions/cache`. It saves `~/.gradle/caches` and `~/.gradle/wrapper` under one key, a hash of `**/*.gradle*`, `**/gradle-wrapper.properties` and `gradle/*.versions.toml`. It has no restore keys, so a change to any of those files starts from an empty cache. It has no cache cleanup either.
- By default only the repository's default branch (`main` here) saves the cache. `cache-read-only` changes that. A PR run can restore the caches of its base branch.
- v6 dropped the old configuration cache support.

### Files
- .github/actions/setup-android-build/action.yml
