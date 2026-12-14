# Shelf

Android app with a product catalog and a shopping cart, backed by the public [FakeStore API](https://fakestoreapi.com).
Kotlin, Jetpack Compose, Clean Architecture with MVVM, Hilt, Room, Retrofit + OkHttp, Navigation Compose, Coroutines and Flow.

This is a portfolio project. Write code, docs, commit messages and PR descriptions for any reader of a public repository.

**Language.** Code, KDoc, commit messages, PRs, this file and the Brain are in English. `README.md`, `AI-LOG.md` and `CHANGELOG.md` are in Spanish. The app ships in Spanish and English.

## How Claude works here

### MobiAI skills

This project uses the [MobiAI](https://github.com/ArisGuimera/MobiAI-Core) skills (`.claude/settings.json` enables the plugin). Use them at these points:

| When | Skill |
|---|---|
| Starting a new feature | `/new-feature` (it calls the brainstorming and planning skills) |
| Changing behavior | `core:mobiai-mobile-brainstorming` |
| Any task that spans several steps or files | `core:mobiai-mobile-planning` |
| Before writing production code | `core:mobiai-mobile-tdd` |
| Writing or running tests | `android:mobiai-android-testing`, `core:mobiai-write-tests` |
| Build or Gradle problems | `android:mobiai-android-build` |
| A bug, crash or failing test | `core:mobiai-mobile-debugging` |
| Before saying something is done | `core:mobiai-mobile-verification` |
| Before a push, a merge or opening a PR | `core:mobiai-create-pr` |
| Reviewing a PR | `/review-pr` |

### Project skills and hooks

Skills in `.claude/skills/`:

| Skill | What it does |
|---|---|
| `/new-feature <name>` | Creates `feature/<name>` from `develop`, reads the Brain, plans, and lays out the feature's packages test-first with the naming conventions |
| `/review-pr [n]` | Reviews a PR against these rules, running the build, tests and lint |
| `/release X.Y.Z` | Git flow release: release branch, version bump, Spanish CHANGELOG from the commits, PR into `main`, tag, merge back into `develop`. Also hotfixes |
| `/ai-log` | Drafts `AI-LOG.md` entries from the session in the user's voice, and writes them after the user approves |
| `/journey [name]` | Runs the end-to-end journeys in `journeys/` on a device or emulator and writes a report with screenshots |

Hooks in `.claude/hooks/`, registered in `.claude/settings.json`. They need Python 3.9+; `run.sh` finds it.

| Hook | When | What it does |
|---|---|---|
| `gitflow_guard.py` | Before every Bash call | Blocks `git commit` on `main` or `develop` (except to conclude a merge), `git push` to them in any refspec form, and commit subjects that are not Conventional Commits or are longer than 72 characters |
| `tests_before_pr.py` | Before `gh pr create` | Blocks the PR while the working tree has uncommitted changes or untracked files, then runs the hook tests and `./gradlew testDebugUnitTest`, and blocks the PR if anything fails |
| `layer_guard.py` | After every Kotlin edit | Reports imports that break rules 2 and 3, and cycles between features |

What `gitflow_guard.py` counts as a push to `main` or `develop`: a refspec that names them (`develop`, `HEAD:main`, `+refs/heads/develop`); `HEAD`, `@`, no refspec, or a name the shell computes (`$(git branch --show-current)`) while one of them is checked out; `--all`, `--mirror` and `:`, which push every branch; and a refspec glob that matches them. A push of tags alone is allowed. It finds `git` with any global options (`git -C app --no-pager push`) and inside `bash -c`, `eval`, `$(...)` and backticks; quoted text and heredoc bodies are only text, so a message can mention `git push origin main`. It does not check other subcommands that create commits locally (`merge`, `cherry-pick`, `revert`, `rebase`): those commits cannot reach `main` or `develop` on GitHub, because pushing to them is blocked by this hook and by the GitHub ruleset (rule 9).

A blocked call explains why: fix the cause and try again. Never work around a hook. Hook changes come with tests: `python -m unittest discover -s .claude/hooks/tests`.

### MobiAI Brain

The Brain lives in `.mobiai/brain/` (format v0.3: one file per note). It needs the `mobiai` CLI 0.3.0 or newer.

- Before you change architecture, persistence, networking, DI or the testing strategy, read it: `mobiai brain context`, or the `mobile_context` MCP tool if it is registered.
- Treat `active` decisions as project rules. Treat `temporary` notes as provisional.
- After a task, save what reading the code cannot tell: `mobiai brain save decision|knowledge|testing|bugfix`. One note per fact, verified, with no secrets.
- This file holds the stable rules. The Brain holds dated decisions and what we learned about the API and libraries.

### AI-LOG.md

`AI-LOG.md` records how AI was used in this project. Run `/ai-log` when:
- an AI suggestion is accepted, changed or discarded for a reason worth explaining;
- the AI gets something wrong and we fix it;
- we make a design decision with AI support.

Keep entries short and honest: what was asked, what came back, what we did with it and why. Always run it at the end of a feature.

## Rules

These apply to every task and are checked in every PR review.

### 1. Everything has tests
- Every use case, repository, mapper, DAO, data source and ViewModel has unit tests. Every screen has Compose UI tests.
- Every screen has Roborazzi screenshot tests in light and dark mode, in Spanish and English, and on phone and tablet sizes. Record them again only when a visual change is intended, and say so in the PR.
- Write the test first (`core:mobiai-mobile-tdd`). A bug fix starts with a test that fails.
- Prefer hand-written fakes over mocks for our own interfaces. Use mocks only at third-party boundaries.
- Test Flows with Turbine and coroutines with `kotlinx-coroutines-test` (`runTest`, injected test dispatchers).
- If something cannot be tested, say why in the PR. Never skip it silently.

### 2. Clean Architecture with MVVM
- Dependencies point inward: `presentation → domain ← data`.
- `domain` is pure Kotlin: no Android, Room, Retrofit or Hilt imports. It holds models, repository interfaces and use cases.
- `data` implements the domain interfaces. DTOs and entities never leave `data`: map them to domain models at the boundary.
- `presentation` has the ViewModels, UI state and composables. It only talks to the domain, never to `data`,
  `core.database` or `core.network`.
- Each screen's ViewModel exposes one immutable `UiState` as a `StateFlow`. User actions reach it as function calls.
  A paged list is the one exception: it comes as a `Flow<PagingData>` beside the `UiState`, because a `PagingData`
  is a stream to collect, not a value.

### 3. Package structure

```
com.rosenlabs.shelf           # app shell: Application, MainActivity, the navigation graph
├── core/                     # shared infrastructure: database, network, design system, dispatchers, logging
└── feature/
    └── <feature>/            # catalog, cart, ...
        ├── data/             # mappers, repository implementations
        │   ├── remote/       # API services, DTOs
        │   └── local/        # Room entities, DAOs, the feature's database, migrations
        ├── domain/
        │   ├── model/        # models and the rules that belong to them
        │   ├── repository/   # repository interfaces, and other interfaces that data implements
        │   └── usecase/      # use cases
        ├── presentation/     # the feature's navigation, and what its screens share
        │   └── <screen>/     # one per screen, or per UI piece with its own ViewModel (the cart's controls)
        └── di/               # Hilt modules for this feature
```

- A type goes where the end of its name says: `*UseCase` in `domain.usecase`, a domain `*Repository` in
  `domain.repository`, `*Api` and `*Dto` in `data.remote`, `*Entity`, `*Dao` and a feature's `*Database` in
  `data.local`, and a `*ViewModel` in its screen's package. Tests live in the package of what they test, which is not
  always the one their name suggests.

- Only the app shell lives in the root package. It wires the features together, so it may import any of them.
- A feature never imports another feature's `data` or `presentation`. When two features need the same thing, it goes to `core` or behind a domain interface.
- Features depend on each other without cycles. When one feature shows another's controls (the catalog shows the
  cart's), it takes them as composable slots that the app shell fills.
- Architecture tests (Konsist) enforce these rules. A new rule gets a new architecture test.

### 4. Dependency injection with Hilt
- Use constructor injection. Bind interfaces with `@Binds` in the feature's `di/` module.
- Inject `CoroutineDispatcher`s through qualifiers. Never hard-code `Dispatchers.IO` in a class.
- Domain classes may use `@Inject constructor` (`javax.inject`, the standard annotation, not Hilt). Everything else Hilt-specific stays in `di/`.
- ViewModels use `@HiltViewModel` and are obtained with `hiltViewModel()`.

### 5. Jetpack Compose only
- No XML layouts or Views. Resources (strings, themes, icons) stay in `res/`.
- Material 3. Every screen works on phones and tablets, in portrait and landscape. Use window size classes and adaptive layouts, not separate apps or hard-coded widths.
- Navigation uses Navigation Compose with type-safe `@Serializable` routes. Screens receive navigation callbacks; they never get the `NavController`.
- Every screen has a stateless composable (`XScreen(state, onAction)`) with previews, plus a thin route that connects it to the ViewModel.

### 6. No business logic in the UI
- Composables render state and forward user actions. They do not compute totals, validate stock, filter, sort or format money.
- ViewModels turn user actions into use case calls and domain results into UI state.
- Business rules (stock limits, totals, best sellers, price rules) live in the domain.

### 7. SOLID, high cohesion and low coupling
- One reason to change per class. Small interfaces. Depend on abstractions.
- No god classes and no `utils` dumping grounds: name things by responsibility.

### 8. Design patterns, used on purpose and documented
- Use a pattern only when it solves a concrete problem here. Never add one just to list it.
- Every pattern in use goes in `docs/design-patterns.md` with where it is, why it is there and a link to its page in the [Refactoring Guru catalog](https://refactoring.guru/es/design-patterns/catalog).
- Add a KDoc line on the class that names the pattern and links to its page.
- Repository and Mapper are not in that catalog (it covers the GoF patterns). Document them too and say where they come from.

### 9. Git flow
- `main` holds released versions only, each tagged `vX.Y.Z`. `develop` is the integration branch.
- Work goes in `feature/<short-name>` branches created from `develop`, and goes back through a PR into `develop`. Use `release/X.Y.Z` to prepare a release into `main`, and `hotfix/X.Y.Z` for fixes from `main`.
- Never commit directly to `main` or `develop`.
- GitHub enforces this too. A ruleset on `main` and `develop` only lets changes in through a PR, merged with a merge commit once the CI check passes and every review conversation is resolved, and blocks force pushes and deletions. Its bypass list is empty. The ruleset applies to every push, Claude's included. `gitflow_guard.py` stops Claude's commands earlier, on this machine, and says why.
- Before merging a PR, run `/review-pr` and fix every blocker and major finding.
- Merge feature PRs with a merge commit (no squash), so each commit stays in the history.
- Use [Conventional Commits](https://www.conventionalcommits.org) in English: `feat(cart): ...`, `fix(catalog): ...`, `test: ...`, `build: ...`, `ci: ...`, `docs: ...`, `refactor: ...`, `chore: ...`.
- Each commit does one thing, compiles and passes the tests.

### 10. Test tags on the UI
- Every element a test needs to find or act on has a `Modifier.testTag`.
- Tags are constants in one object per screen (for example `CatalogTestTags`), never inline strings. Format: `screen_element` in snake case, with the id for list items (`catalog_product_item_7`).
- UI tests find nodes by tag, not by visible text, because the text changes with the language.

### 11. Coroutines and Flow
- Use `viewModelScope` in ViewModels, and expose state with `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)`.
- Collect in Compose with `collectAsStateWithLifecycle()`.
- In production code: no `GlobalScope`, no `runBlocking` and no `Thread.sleep`.
- Nothing blocks the main thread. Room's `suspend` functions are main-safe. Network calls go through `networkResult`,
  which runs them on the injected `@IoDispatcher`, and Retrofit gets the `OkHttpClient` lazily (`buildRetrofit`), so
  the client is built on the first call, off the main thread. Any other work that grows with the data (mapping a whole
  answer, reading and formatting a page) moves to an injected dispatcher with `withContext`. Debug builds log
  main-thread disk and network access with `StrictMode`.
- Room returns `Flow` for data we observe and `suspend` functions for writes. Retrofit uses `suspend` functions.
- Map exceptions to domain errors at the `data` boundary. Rethrow `CancellationException`: never swallow it.

### 12. Room for local persistence
- Room is the single source of truth for the cart, the catalog cache and any local data. The UI observes Room. The network only refreshes it.
- Schema changes bump the database version, export the schema (`room.schemaLocation`) and come with a tested migration.

## Commands

```bash
./gradlew assembleDebug        # build
./gradlew testDebugUnitTest    # unit, Robolectric, Compose UI and architecture tests on the JVM
./gradlew lint                 # Android lint
./gradlew detekt               # Kotlin and Compose static analysis (config/detekt/detekt.yml)
./gradlew koverVerifyDebug     # at least 80% line coverage; koverHtmlReportDebug writes the report
./gradlew compareRoborazziDebug # screenshots against the references, for local review (never record on Windows)
python tools/launcher_icon.py   # after changing the launcher icon's vectors: draws its WebP icons for API 24 and 25
```

Reference screenshots are recorded on Linux in CI: add the `record-screenshots` label to the PR. Robolectric draws
text differently on each OS, so images recorded on Windows are never committed.

## CI

GitHub Actions, in `.github/`:

| Workflow | When | What it does |
|---|---|---|
| `ci.yml` | Every PR, and every push to `develop` and `main` | Runs the hook tests, then `./gradlew detekt lint testDebugUnitTest -Proborazzi.test.verify=true koverVerifyDebug koverHtmlReportDebug assembleDebug --continue`, which also compares every screenshot with its reference image. If something fails, it uploads the test, lint, detekt and Kover reports and the screenshot diffs as the `reports` artifact |
| `screenshots.yml` | The `record-screenshots` label on a PR from this repository | Records the reference images with `./gradlew recordRoborazziDebug`, commits them to the PR's branch and removes the label. A push made with `GITHUB_TOKEN` runs no CI: GitHub lists that commit's CI run as `action_required`, with no jobs, which is not a failure. The next push to the branch verifies the images: run `git pull --ff-only` before it. Until the images are recorded, a new screenshot test fails CI |
| `release.yml` | A pushed `v*` tag | Builds the signed release APK, checks its signature and that its `versionName` matches the tag, and creates the GitHub Release with the APK and the tag's section of `CHANGELOG.md` |

- All three workflows use `.github/actions/setup-android-build`: JDK 21 (Temurin), Gradle with the `basic` cache of `setup-gradle`, and the `compileSdk` platform when the runner image lacks it. When `compileSdk` changes, change `PLATFORM` there too.
- Only runs on `develop` and `main` save the Gradle cache, and a PR restores its base branch's. The cache key is a hash of the build files (`*.gradle*`, `gradle/libs.versions.toml`, `gradle-wrapper.properties`), so a PR that changes one of them starts from an empty cache.
- A new push to a PR cancels that PR's older run.
- To read a red run: `gh run view <id> --log-failed`. To get its reports: `gh run download <id> -n reports`.
- `Checks, tests and build`, the `ci.yml` job, is a required check: the ruleset on `main` and `develop` blocks the merge until the PR's run is green. Follow it with `gh pr checks <n> --watch`. The ruleset finds the check by the job's `name`, so renaming the job means updating the ruleset in Settings → Rules. Until then, no PR can merge.

**Release signing.** `app/build.gradle.kts` reads `SHELF_KEYSTORE_PATH`, `SHELF_KEYSTORE_PASSWORD`, `SHELF_KEY_ALIAS` and `SHELF_KEY_PASSWORD` from the environment. With none of them set, `assembleRelease` builds an unsigned APK. With only some of them, every Gradle command fails while configuring (`assembleDebug`, the tests and the IDE sync too) and names the missing ones. `release.yml` sets them from four repository secrets: `SHELF_KEYSTORE_BASE64` (the keystore file in base64: `base64 -w 0 release.jks | gh secret set SHELF_KEYSTORE_BASE64`), `SHELF_KEYSTORE_PASSWORD`, `SHELF_KEY_ALIAS` and `SHELF_KEY_PASSWORD`. It only publishes tags that point to a commit on `main`. Never commit a keystore: `*.jks`, `*.keystore`, `*.p12` and `*.pfx` are ignored.

## Definition of done

- Tests written first, and every test passes.
- The build, lint, detekt, the architecture tests and the coverage check are green.
- New UI has test tags and content descriptions. It works in dark mode, in Spanish and English, and on phone and tablet, with screenshot tests for each.
- New patterns are in `docs/design-patterns.md`. New decisions and knowledge are in the Brain.
- The work is on a `feature/*` branch, in a PR to `develop` with a clear description, and the PR's CI run is green.
- `/review-pr` passed with no blocker or major findings, and `/ai-log` was run.
