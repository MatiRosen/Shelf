---
name: release
description: Cut a Shelf release with git flow. Creates release/X.Y.Z from develop, bumps the version, writes the CHANGELOG from Conventional Commits, opens the PR into main, then tags it and merges it back into develop. Also covers hotfixes from main. Use when the user asks to release, ship a version, tag, or publish an APK.
---

# Release

Input: a version `X.Y.Z` (semantic versioning). For a hotfix, see the last section.

Never merge a PR or push a tag without the user's explicit go-ahead. Merges to `main` happen on GitHub, through a PR.

## 1. Check that develop is ready

```bash
git status --porcelain            # must be empty
git checkout develop && git pull --ff-only
git describe --tags --abbrev=0    # last release tag; none yet means this is the first release
gh run list --branch develop --workflow ci.yml --limit 1   # the last run must be green
```

Run `mobiai brain context --section decisions`. The release scope note lists what this version must contain. Compare
it with the merged PRs and say what is missing before going on.

## 2. Release branch

```bash
git checkout -b release/X.Y.Z
```

Then make the release commits:

**Version.** In `app/build.gradle.kts`, set `versionName = "X.Y.Z"` and add 1 to `versionCode`.

**CHANGELOG.md.** Use the [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) format, written in Spanish. Build
it from `git log <last-tag>..HEAD --no-merges --format='%s'`:
- `feat` goes under **Agregado**;
- `fix` goes under **Corregido**;
- `refactor` and `perf` go under **Cambiado**, but only when the user notices them;
- leave out `test`, `ci`, `build`, `chore`, `docs` and `style`, unless one matters to someone using the app;
- leave out every commit with the `claude` scope, whatever its type: it changes the agent tooling (hooks and
  skills), which someone using the app never sees. A `fix(claude)` is not a fix in the app.

Write each line as what the user gets ("Filtro por categoría en el catálogo"), not as the commit subject. The section heading is
`## [X.Y.Z] - YYYY-MM-DD`: `release.yml` copies that section into the GitHub Release.

Commit as `chore(release): prepare X.Y.Z`.

**Run every check** before pushing:

```bash
./gradlew testDebugUnitTest lint assembleRelease
```

## 3. PR into main

- After the user confirms, push `release/X.Y.Z` and open a PR into `main` with `core:mobiai-create-pr`. The title is
  `chore(release): X.Y.Z` and the body is the changelog section.
- Run `/review-pr` on it.
- Only fixes go into the release branch from now on. No features.

## 4. After the user merges into main

```bash
git checkout main && git pull --ff-only
git tag -a vX.Y.Z -m "Shelf X.Y.Z"
git push origin vX.Y.Z            # release.yml builds the signed APK and creates the GitHub Release
gh run list --workflow release.yml --limit 1   # the tag's run; it can take a few seconds to appear
gh run watch <id>
```

`release.yml` needs the four signing secrets (CLAUDE.md, CI) and stops if `versionName` is not the tag without the
`v`. If it fails, read `gh run view <id> --log-failed`. When the secrets were missing, set them and run it again with
`gh run rerun <id>`. When the code is wrong, ask the user how to go on before touching the tag.

Then merge the release back into `develop` with a PR from `release/X.Y.Z` into `develop`, so the version bump and the
changelog are not lost. After both PRs are merged, delete the branch: `git push origin --delete release/X.Y.Z`.

Save the release in the Brain with `mobiai brain save decision`, only if the release changed a decision (for example
something moved to the next version).

## Hotfix

1. Branch from `main`: `git checkout main && git pull --ff-only && git checkout -b hotfix/X.Y.Z`, where Z is one higher
   than the last patch version.
2. Fix it test-first: a test that fails without the fix.
3. Bump the version and update the changelog under **Corregido**.
4. Open a PR into `main`, then tag it as in step 4.
5. Open a PR from `hotfix/X.Y.Z` into `develop`.
