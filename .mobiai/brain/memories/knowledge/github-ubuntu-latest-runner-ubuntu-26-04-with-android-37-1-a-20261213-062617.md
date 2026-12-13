## GitHub ubuntu-latest runner: Ubuntu 26.04 with android-37.1 already installed

- id: github-ubuntu-latest-runner-ubuntu-26-04-with-android-37-1-a-20261213-062617
- type: knowledge
- status: active
- platform: android
- area: ci
- date: 2026-12-13
- verified: 2026-12-13
- review_after: 2027-06-13

Verified in CI run 49076161968 (PR #5) on 2026-12-13, and in the runner-images readmes of that date.

- `ubuntu-latest` is Ubuntu 26.04 since November 2026. The run used image `ubuntu26/20261129.15`. The 24.04 image has the same Android SDK.
- The image has `platforms;android-37.1` (also 37.0 and 37.2) and build tools up to 37.0.0, so the setup action's sdkmanager step does nothing today.
- `sdkmanager` is at `$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager`. The image makes the SDK world-writable (`chmod -R a+rwx`), so `sdkmanager --install` works without sudo.
- `python` is Python 3 (`python-is-python3`; the readme lists Python 3.14). The 78 hook tests pass on Linux in under a second.
- `actions/setup-java@v6` takes Temurin 21.0.13 from the tool cache, with no download.
- With a cold Gradle cache, `detekt lint testDebugUnitTest koverVerifyDebug koverHtmlReportDebug assembleDebug` takes about 4 minutes (70 tasks), and the whole job about 4 min 15 s.
- A repository secret that is not set reaches the workflow as an empty string, not an error.

### Files
- .github/actions/setup-android-build/action.yml
- .github/workflows/ci.yml
