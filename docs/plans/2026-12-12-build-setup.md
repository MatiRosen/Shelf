# Build Setup Implementation Plan

> **For agentic workers:** Use `mobiai-mobile-executing-plans-with-subagents` (recommended) or `mobiai-mobile-executing-plans` to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Set up the quality gates every later feature relies on: architecture tests, JVM UI tests, dependency injection, static analysis and coverage. Replace the template's sample code with the project's package layout.

**Architecture:** One Gradle module (`:app`), packaged by feature. Konsist tests enforce the package and layer rules of CLAUDE.md rules 2 and 3. Rules that are pure functions are tested with examples, so they are proven before any feature exists. Hilt wires the app. Robolectric runs Compose UI tests on the JVM. detekt (with the Compose rules) and Kover gate style and coverage.

**Tech Stack:**
- Build: AGP 9.5.3 with built-in Kotlin 2.5.0, Gradle 9.9.4, KSP 2.3.15
- App: Hilt 2.61
- Tests: Konsist 0.18.1, Robolectric 4.18.1
- Quality: detekt 1.23.8 + Compose rules 0.4.28, Kover 0.9.11

**Platform:** Android

> **Changed after review.** The code on the branch differs from this plan in three places:
> - Task 2: `ArchitectureTest` also checks names written out in full instead of imported, including inside string
>   templates (`LayerRules.qualifiedReferences`). Without it, `android.os.SystemClock` written in full would pass in
>   `domain`.
> - Task 1: `presentation` may not import `core.database` or `core.network` either.
> - Task 7: Kover does not exclude `@dagger.Module`. Those modules are written by us, so their `@Provides` bodies count
>   toward coverage.
>
> With these, the JVM tests are 17 (14 `LayerRulesTest`, 2 `ArchitectureTest`, 1 `MainActivityTest`), not 13.

---

## Facts this plan relies on

A throwaway spike on 2026-12-12 built every library of v1.0.0 together on this toolchain, with configuration cache on. What it found:

| Finding | Consequence |
|---|---|
| Hilt 2.61 (latest) brings `kotlin-metadata-jvm` 2.3.21, which cannot read Kotlin 2.5 metadata: `hiltJavaCompileDebug` fails with "Provided Metadata instance has version 2.5.0, while maximum supported version is 2.4.0". | Put `org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0` on the KSP classpath. |
| Robolectric 4.18.1 supports SDK 37 but refuses to start on Java 17: "Android SDK 37 requires Java 21". | Use a Java 21 toolchain. Bytecode stays Java 17 (`compileOptions`), checked with `javap`: major version 61. |
| `createComposeRule()` / `createAndroidComposeRule()` from `androidx.compose.ui.test.junit4` are deprecated. | Use the `androidx.compose.ui.test.junit4.v2` versions (they use `StandardTestDispatcher`). |
| Compose rules 0.5.0 and newer are built against detekt 2.0 alphas. With detekt 1.23.8 they load silently and report nothing. | Use Compose rules 0.4.28, the last release for detekt 1.23. |
| detekt 1.23.8 and Kover 0.9.11 call Gradle APIs deprecated for Gradle 10 and 11. | Warnings only, nothing fails. Revisit when moving to Gradle 10 or to detekt 2.0 stable. |
| `Konsist.scopeFromProduction()` sees the files in `src/main` only: no generated Hilt or Room sources and no `.kts` files. | The architecture checks collect violations and compare them with an empty list: they pass while no feature exists, and list every violation when they fail. |
| KSP 2.3.15, the Room 2.8.5 Gradle plugin, Retrofit 3.0.0 with the kotlinx-serialization converter, OkHttp 5.5.1 `mockwebserver3`, Coil 3.7.0, Turbine 1.2.1 and Roborazzi 1.81.0 (record and verify) all work on this toolchain. | No surprises expected when the features add them. |

## Scope

In this plan: template cleanup, Konsist, Robolectric, Hilt, detekt, Kover, docs and Brain notes.

Not in this plan: each library arrives with the first code that uses it, so no dependency sits unused. Versions are already verified (table above).
- Room, Retrofit, kotlinx-serialization, Coil, Turbine, MockWebServer, Roborazzi and `hilt-lifecycle-viewmodel-compose` come with the catalog and cart features.
- Architecture rules about naming (`*ViewModel` in `presentation`, `*UseCase` in `domain` with `operator fun invoke`, no `*Impl`) come with the first ViewModel and use case, where a test can first be seen failing.
- CI comes in its own branch (`feature/ci`).

## File map

| Action | Path |
|---|---|
| Delete | `app/src/main/kotlin/com/rosenlabs/shelf/data/DataRepository.kt` |
| Delete | `app/src/main/kotlin/com/rosenlabs/shelf/ui/main/MainScreen.kt`, `MainScreenViewModel.kt` |
| Delete | `app/src/main/kotlin/com/rosenlabs/shelf/Navigation.kt`, `NavigationKeys.kt` (the catalog feature adds the real navigation graph) |
| Delete | `app/src/test/kotlin/com/rosenlabs/shelf/ui/main/MainScreenViewModelTest.kt` |
| Delete | `app/src/androidTest/kotlin/com/rosenlabs/shelf/ui/main/MainScreenTest.kt` (already broken: it expects "Hello $it!" and the screen renders "Hello $name !") |
| Move | `app/src/main/kotlin/com/rosenlabs/shelf/ui/theme/{Color,Theme,Type}.kt` → `core/designsystem/theme/` |
| Modify | `app/src/main/kotlin/com/rosenlabs/shelf/MainActivity.kt` |
| Create | `app/src/main/kotlin/com/rosenlabs/shelf/ShelfApplication.kt`, `ShelfAppTestTags.kt` |
| Modify | `app/src/main/AndroidManifest.xml` |
| Create | `app/src/test/kotlin/com/rosenlabs/shelf/architecture/LayerRules.kt`, `LayerRulesTest.kt`, `ArchitectureTest.kt` |
| Create | `app/src/test/kotlin/com/rosenlabs/shelf/MainActivityTest.kt` |
| Create | `config/detekt/detekt.yml` |
| Modify | `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts` |
| Modify | `CLAUDE.md`, `.claude/skills/review-pr/SKILL.md` |
| Create | `.mobiai/brain/memories/knowledge/*` (through `mobiai brain save`) |

Kotlin files use 4-space indentation (Kotlin official style). Gradle files keep the template's 2 spaces.

---

### Task 1: Architecture rules as tested pure functions

**Files:**
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts`
- Create: `app/src/test/kotlin/com/rosenlabs/shelf/architecture/LayerRulesTest.kt`
- Create: `app/src/test/kotlin/com/rosenlabs/shelf/architecture/LayerRules.kt`

- [ ] **Step 1: Add Konsist**

`gradle/libs.versions.toml`, under `[versions]` after `navigationCompose`:

```toml
konsist = "0.18.1"
```

Under `[libraries]`, at the end:

```toml
konsist = { module = "com.lemonappdev:konsist", version.ref = "konsist" }
```

`app/build.gradle.kts`, after `testImplementation(libs.kotlinx.coroutines.test)`:

```kotlin
  testImplementation(libs.konsist)
```

- [ ] **Step 2: Write the failing tests**

`app/src/test/kotlin/com/rosenlabs/shelf/architecture/LayerRulesTest.kt`:

```kotlin
package com.rosenlabs.shelf.architecture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LayerRulesTest {

    @Test
    fun `allows the app package, core and the feature layers`() {
        listOf(
            "com.rosenlabs.shelf",
            "com.rosenlabs.shelf.core.designsystem.theme",
            "com.rosenlabs.shelf.feature.cart.domain",
            "com.rosenlabs.shelf.feature.cart.presentation.components",
            "com.rosenlabs.shelf.feature.productdetail.di",
        ).forEach { assertNull(it, LayerRules.packageViolation(it)) }
    }

    @Test
    fun `rejects packages outside core and the feature layers`() {
        listOf(
            "com.rosenlabs.shelf.ui.theme",
            "com.rosenlabs.shelf.data",
            "com.rosenlabs.shelf.utils",
            "com.rosenlabs.shelf.feature.cart",
            "com.rosenlabs.shelf.feature.cart.ui",
            "",
        ).forEach { assertNotNull(it, LayerRules.packageViolation(it)) }
    }

    @Test
    fun `domain is pure Kotlin`() {
        val violations = LayerRules.importViolations(
            packageName = "com.rosenlabs.shelf.feature.cart.domain",
            imports = listOf(
                "android.content.Context",
                "androidx.room.Entity",
                "dagger.Binds",
                "retrofit2.http.GET",
                "kotlinx.serialization.Serializable",
                "javax.inject.Inject",
                "kotlinx.coroutines.flow.Flow",
                "java.math.BigDecimal",
            ),
        )

        assertEquals(
            listOf(
                "android.content.Context",
                "androidx.room.Entity",
                "dagger.Binds",
                "retrofit2.http.GET",
                "kotlinx.serialization.Serializable",
            ),
            violations.map { it.substringBefore(":") },
        )
    }

    @Test
    fun `domain uses only domain code from its feature and from core`() {
        val violations = LayerRules.importViolations(
            packageName = "com.rosenlabs.shelf.feature.cart.domain",
            imports = listOf(
                "com.rosenlabs.shelf.feature.cart.data.CartEntity",
                "com.rosenlabs.shelf.feature.cart.presentation.CartUiState",
                "com.rosenlabs.shelf.core.network.ApiClient",
                "com.rosenlabs.shelf.core.domain.Money",
                "com.rosenlabs.shelf.feature.catalog.domain.Product",
            ),
        )

        assertEquals(
            listOf(
                "com.rosenlabs.shelf.feature.cart.data.CartEntity",
                "com.rosenlabs.shelf.feature.cart.presentation.CartUiState",
                "com.rosenlabs.shelf.core.network.ApiClient",
            ),
            violations.map { it.substringBefore(":") },
        )
    }

    @Test
    fun `presentation goes through the domain`() {
        val violations = LayerRules.importViolations(
            packageName = "com.rosenlabs.shelf.feature.cart.presentation",
            imports = listOf(
                "com.rosenlabs.shelf.feature.cart.data.OfflineFirstCartRepository",
                "com.rosenlabs.shelf.feature.cart.di.CartModule",
                "retrofit2.Retrofit",
                "okhttp3.OkHttpClient",
                "androidx.room.Room",
                "com.rosenlabs.shelf.feature.cart.domain.GetCartUseCase",
                "androidx.compose.material3.Text",
                "androidx.lifecycle.ViewModel",
            ),
        )

        assertEquals(
            listOf(
                "com.rosenlabs.shelf.feature.cart.data.OfflineFirstCartRepository",
                "com.rosenlabs.shelf.feature.cart.di.CartModule",
                "retrofit2.Retrofit",
                "okhttp3.OkHttpClient",
                "androidx.room.Room",
            ),
            violations.map { it.substringBefore(":") },
        )
    }

    @Test
    fun `data never imports presentation`() {
        val violations = LayerRules.importViolations(
            packageName = "com.rosenlabs.shelf.feature.cart.data",
            imports = listOf(
                "com.rosenlabs.shelf.feature.cart.presentation.CartUiState",
                "com.rosenlabs.shelf.feature.cart.domain.CartRepository",
                "androidx.room.Dao",
            ),
        )

        assertEquals(
            listOf("com.rosenlabs.shelf.feature.cart.presentation.CartUiState"),
            violations.map { it.substringBefore(":") },
        )
    }

    @Test
    fun `a feature uses only the domain of another feature`() {
        val violations = LayerRules.importViolations(
            packageName = "com.rosenlabs.shelf.feature.cart.di",
            imports = listOf(
                "com.rosenlabs.shelf.feature.catalog.data.ProductDao",
                "com.rosenlabs.shelf.feature.catalog.presentation.CatalogTestTags",
                "com.rosenlabs.shelf.feature.catalog.di.CatalogModule",
                "com.rosenlabs.shelf.feature.catalog.domain.Product",
                "com.rosenlabs.shelf.feature.cart.data.OfflineFirstCartRepository",
            ),
        )

        assertEquals(
            listOf(
                "com.rosenlabs.shelf.feature.catalog.data.ProductDao",
                "com.rosenlabs.shelf.feature.catalog.presentation.CatalogTestTags",
                "com.rosenlabs.shelf.feature.catalog.di.CatalogModule",
            ),
            violations.map { it.substringBefore(":") },
        )
    }

    @Test
    fun `core never depends on a feature`() {
        val violations = LayerRules.importViolations(
            packageName = "com.rosenlabs.shelf.core.database",
            imports = listOf("com.rosenlabs.shelf.feature.cart.data.CartEntity", "androidx.room.Database"),
        )

        assertEquals(
            listOf("com.rosenlabs.shelf.feature.cart.data.CartEntity"),
            violations.map { it.substringBefore(":") },
        )
    }

    @Test
    fun `the app package wires everything together`() {
        val violations = LayerRules.importViolations(
            packageName = "com.rosenlabs.shelf",
            imports = listOf(
                "com.rosenlabs.shelf.feature.catalog.presentation.CatalogRoute",
                "dagger.hilt.android.HiltAndroidApp",
            ),
        )

        assertEquals(emptyList<String>(), violations)
    }

    @Test
    fun `each violation says which rule it breaks`() {
        val violations = LayerRules.importViolations(
            packageName = "com.rosenlabs.shelf.feature.cart.domain",
            imports = listOf("android.content.Context"),
        )

        assertEquals(
            "android.content.Context: domain must be pure Kotlin " +
                "(no Android, Room, Retrofit, OkHttp, serialization or Hilt)",
            violations.single(),
        )
    }
}
```

- [ ] **Step 3: Run them to see them fail**

Run: `./gradlew testDebugUnitTest --tests "com.rosenlabs.shelf.architecture.LayerRulesTest"`
Expected: compilation FAILS with `Unresolved reference 'LayerRules'`.

- [ ] **Step 4: Implement the rules**

`app/src/test/kotlin/com/rosenlabs/shelf/architecture/LayerRules.kt`:

```kotlin
package com.rosenlabs.shelf.architecture

/**
 * The package and layer rules of CLAUDE.md rules 2 and 3, as pure functions of a package name and its imports.
 *
 * They are tested with examples in [LayerRulesTest], so they are known to work before any feature exists.
 * [ArchitectureTest] applies them to the production code. The `layer_guard.py` Claude Code hook checks the same rules
 * right after an edit; keep both in step.
 */
object LayerRules {

    private const val ROOT = "com.rosenlabs.shelf"

    private val corePackage = Regex("""^com\.rosenlabs\.shelf\.core(\..+)?$""")
    private val featureLayerPackage =
        Regex("""^com\.rosenlabs\.shelf\.feature\.([a-z0-9]+)\.(data|domain|presentation|di)(\..+)?$""")
    private val featureImport = Regex("""^com\.rosenlabs\.shelf\.feature\.([a-z0-9]+)\.(\w+)\..+$""")

    private val layersPrivateToAFeature = setOf("data", "presentation", "di")
    private val frameworkPrefixes = listOf(
        "android.", "androidx.", "dagger.", "retrofit2.", "okhttp3.", "kotlinx.serialization.", "coil3.", "com.google.",
    )
    private val networkAndDatabasePrefixes = listOf("retrofit2.", "okhttp3.", "androidx.room.")

    /** Why a file cannot be in [packageName], or null when it can. */
    fun packageViolation(packageName: String): String? =
        if (packageName == ROOT || corePackage.matches(packageName) || featureLayerPackage.matches(packageName)) {
            null
        } else {
            "package '$packageName' is outside core and feature.<name>.{data,domain,presentation,di}"
        }

    /** One `import: reason` line for each import of a file in [packageName] that breaks a layer rule. */
    fun importViolations(packageName: String, imports: List<String>): List<String> =
        imports.mapNotNull { imported -> importViolation(packageName, imported)?.let { "$imported: $it" } }

    private fun importViolation(packageName: String, imported: String): String? {
        val location = featureLayerPackage.matchEntire(packageName)
        return when {
            corePackage.matches(packageName) ->
                "core must not depend on a feature".takeIf { imported.startsWith("$ROOT.feature.") }
            location == null -> null
            else -> featureImportViolation(
                feature = location.groupValues[1],
                layer = location.groupValues[2],
                imported = imported,
            )
        }
    }

    private fun featureImportViolation(feature: String, layer: String, imported: String): String? {
        val target = featureImport.matchEntire(imported)
        val targetFeature = target?.groupValues?.get(1)
        val targetLayer = target?.groupValues?.get(2)
        return when {
            targetFeature != null && targetFeature != feature && targetLayer in layersPrivateToAFeature ->
                "a feature must not import another feature's $targetLayer"
            layer == "domain" -> domainViolation(imported, targetLayer)
            layer == "presentation" -> presentationViolation(imported, targetLayer)
            layer == "data" && targetLayer == "presentation" -> "data must not import presentation"
            else -> null
        }
    }

    private fun domainViolation(imported: String, targetLayer: String?): String? = when {
        frameworkPrefixes.any(imported::startsWith) ->
            "domain must be pure Kotlin (no Android, Room, Retrofit, OkHttp, serialization or Hilt)"
        targetLayer != null && targetLayer != "domain" -> "domain must not import $targetLayer"
        imported.startsWith("$ROOT.core.") && !imported.startsWith("$ROOT.core.domain.") ->
            "domain may only use core.domain from core"
        else -> null
    }

    private fun presentationViolation(imported: String, targetLayer: String?): String? = when {
        targetLayer == "data" || targetLayer == "di" ->
            "presentation must not import $targetLayer; go through the domain"
        networkAndDatabasePrefixes.any(imported::startsWith) ->
            "presentation must not use network or database libraries"
        else -> null
    }
}
```

- [ ] **Step 5: Run the tests to see them pass**

Run: `./gradlew testDebugUnitTest --tests "com.rosenlabs.shelf.architecture.LayerRulesTest"`
Expected: PASS, 10 tests.

### Task 2: Apply the rules to the production code

**Files:**
- Create: `app/src/test/kotlin/com/rosenlabs/shelf/architecture/ArchitectureTest.kt`

- [ ] **Step 1: Write the test**

```kotlin
package com.rosenlabs.shelf.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertEquals
import org.junit.Test

/** Applies [LayerRules] to every production Kotlin file. A failure lists each offending file and import. */
class ArchitectureTest {

    private val files = Konsist.scopeFromProduction().files

    @Test
    fun `every file is in the app package, core or a feature layer`() {
        val violations = files.mapNotNull { file ->
            LayerRules.packageViolation(file.packagee?.name.orEmpty())?.let { "${file.name}.kt: $it" }
        }

        assertEquals(emptyList<String>(), violations)
    }

    @Test
    fun `no file imports across layers`() {
        val violations = files.flatMap { file ->
            LayerRules.importViolations(file.packagee?.name.orEmpty(), file.imports.map { it.name })
                .map { "${file.name}.kt imports $it" }
        }

        assertEquals(emptyList<String>(), violations)
    }
}
```

- [ ] **Step 2: Run it against the template code**

Run: `./gradlew testDebugUnitTest --tests "com.rosenlabs.shelf.architecture.ArchitectureTest"`
Expected: FAIL. The package test lists `DataRepository.kt` (`com.rosenlabs.shelf.data`), `MainScreen.kt` and `MainScreenViewModel.kt` (`com.rosenlabs.shelf.ui.main`), and `Color.kt`, `Theme.kt` and `Type.kt` (`com.rosenlabs.shelf.ui.theme`). This is the red step that drives Task 3.

### Task 3: Replace the template sample with the project layout

**Files:**
- Delete: the sample files listed in the file map
- Move: `ui/theme/*` → `core/designsystem/theme/*`
- Modify: `app/src/main/kotlin/com/rosenlabs/shelf/MainActivity.kt`

- [ ] **Step 1: Delete the sample and move the theme**

```bash
git rm -q app/src/main/kotlin/com/rosenlabs/shelf/data/DataRepository.kt \
  app/src/main/kotlin/com/rosenlabs/shelf/ui/main/MainScreen.kt \
  app/src/main/kotlin/com/rosenlabs/shelf/ui/main/MainScreenViewModel.kt \
  app/src/main/kotlin/com/rosenlabs/shelf/Navigation.kt \
  app/src/main/kotlin/com/rosenlabs/shelf/NavigationKeys.kt \
  app/src/test/kotlin/com/rosenlabs/shelf/ui/main/MainScreenViewModelTest.kt \
  app/src/androidTest/kotlin/com/rosenlabs/shelf/ui/main/MainScreenTest.kt
mkdir -p app/src/main/kotlin/com/rosenlabs/shelf/core/designsystem
git mv app/src/main/kotlin/com/rosenlabs/shelf/ui/theme app/src/main/kotlin/com/rosenlabs/shelf/core/designsystem/theme
sed -i 's/^package com.rosenlabs.shelf.ui.theme$/package com.rosenlabs.shelf.core.designsystem.theme/' \
  app/src/main/kotlin/com/rosenlabs/shelf/core/designsystem/theme/*.kt
```

- [ ] **Step 2: Rewrite `MainActivity.kt`**

```kotlin
package com.rosenlabs.shelf

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShelfTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
            }
        }
    }
}
```

The app opens to an empty themed screen until the catalog feature adds the navigation graph.

- [ ] **Step 3: Run the architecture tests and the build**

Run: `./gradlew testDebugUnitTest assembleDebug`
Expected: PASS (12 tests), BUILD SUCCESSFUL.

- [ ] **Step 4: Commit, cleanup first so every commit passes its tests**

```bash
git add -A app/src/main   # the deletions are already staged by git rm
git commit -m "refactor: replace the template sample with the project layout" -m "Removes the sample repository, screen, ViewModel, navigation and their tests (the instrumented one was already broken), and moves the theme to core/designsystem/theme. The app opens to an empty themed screen until the catalog feature adds navigation."
git add gradle/libs.versions.toml app/build.gradle.kts app/src/test/kotlin/com/rosenlabs/shelf/architecture
git commit -m "test(architecture): enforce the package and layer rules with Konsist" -m "The rules are pure functions tested with examples, so they are proven before any feature exists. ArchitectureTest applies them to every production file and lists each violation."
```

(Each commit message ends with the `Co-Authored-By` trailer.)

### Task 4: Compose UI tests on the JVM

**Files:**
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts`
- Create: `app/src/test/kotlin/com/rosenlabs/shelf/MainActivityTest.kt`
- Create: `app/src/main/kotlin/com/rosenlabs/shelf/ShelfAppTestTags.kt`
- Modify: `app/src/main/kotlin/com/rosenlabs/shelf/MainActivity.kt`

- [ ] **Step 1: Add Robolectric and the JVM test dependencies**

`gradle/libs.versions.toml`, `[versions]`:

```toml
robolectric = "4.18.1"
```

`[libraries]`:

```toml
robolectric = { module = "org.robolectric:robolectric", version.ref = "robolectric" }
```

`app/build.gradle.kts`, inside `android { }` after `buildFeatures { }`:

```kotlin
  testOptions {
    unitTests {
      // Robolectric needs the merged resources and manifest.
      isIncludeAndroidResources = true
    }
  }
```

Replace `jvmToolchain(17)` with:

```kotlin
  // Robolectric 4.18 runs Android SDK 37 only on Java 21. The bytecode stays Java 17 (compileOptions).
  jvmToolchain(21)
```

In `dependencies { }`, after `testImplementation(libs.konsist)`:

```kotlin
  testImplementation(composeBom)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.test.core)
  testImplementation(libs.androidx.test.ext.junit)
  testImplementation(libs.robolectric)
```

- [ ] **Step 2: Write the failing test**

`app/src/test/kotlin/com/rosenlabs/shelf/MainActivityTest.kt`:

```kotlin
package com.rosenlabs.shelf

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `opens on the app root`() {
        compose.onNodeWithTag(ShelfAppTestTags.ROOT).assertExists()
    }
}
```

- [ ] **Step 3: Run it to see it fail**

Run: `./gradlew testDebugUnitTest --tests "com.rosenlabs.shelf.MainActivityTest"`
Expected: compilation FAILS with `Unresolved reference 'ShelfAppTestTags'`.

- [ ] **Step 4: Add the tag**

`app/src/main/kotlin/com/rosenlabs/shelf/ShelfAppTestTags.kt`:

```kotlin
package com.rosenlabs.shelf

/** Test tags of the app shell (CLAUDE.md rule 10). */
object ShelfAppTestTags {
    const val ROOT = "app_root"
}
```

In `MainActivity.kt`, add `import androidx.compose.ui.platform.testTag` and tag the surface:

```kotlin
                Surface(
                    modifier = Modifier.fillMaxSize().testTag(ShelfAppTestTags.ROOT),
                    color = MaterialTheme.colorScheme.background,
                ) {}
```

- [ ] **Step 5: Run it to see it pass**

Run: `./gradlew testDebugUnitTest --tests "com.rosenlabs.shelf.MainActivityTest"`
Expected: PASS. The first run downloads the SDK 37 Robolectric jar.

- [ ] **Step 6: Commit**

```bash
git add gradle/libs.versions.toml app/build.gradle.kts app/src/main/kotlin/com/rosenlabs/shelf app/src/test/kotlin/com/rosenlabs/shelf/MainActivityTest.kt
git commit -m "test: run Compose UI tests on the JVM with Robolectric" -m "Robolectric 4.18 runs SDK 37 only on Java 21, so the toolchain moves to 21; the bytecode stays Java 17. Uses the v2 compose test rules, as v1 is deprecated."
```

### Task 5: Hilt with KSP

**Files:**
- Modify: `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`
- Modify: `app/src/main/kotlin/com/rosenlabs/shelf/MainActivity.kt`
- Create: `app/src/main/kotlin/com/rosenlabs/shelf/ShelfApplication.kt`
- Modify: `app/src/main/AndroidManifest.xml`

- [ ] **Step 1: Add the plugins and libraries**

`gradle/libs.versions.toml`, `[versions]`:

```toml
hilt = "2.61"
ksp = "2.3.15"
```

`[libraries]`:

```toml
hilt-android = { module = "com.google.dagger:hilt-android", version.ref = "hilt" }
hilt-compiler = { module = "com.google.dagger:hilt-compiler", version.ref = "hilt" }
kotlin-metadata-jvm = { module = "org.jetbrains.kotlin:kotlin-metadata-jvm", version.ref = "kotlin" }
```

`[plugins]`:

```toml
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
hilt = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
```

`build.gradle.kts`, in `plugins { }`:

```kotlin
  alias(libs.plugins.ksp) apply false
  alias(libs.plugins.hilt) apply false
```

`app/build.gradle.kts`, in `plugins { }`:

```kotlin
  alias(libs.plugins.ksp)
  alias(libs.plugins.hilt)
```

In `dependencies { }`, after the navigation dependency:

```kotlin
  // Dependency injection. Hilt 2.61 reads Kotlin metadata with kotlin-metadata-jvm 2.3, which cannot read
  // Kotlin 2.5 classes; the newer version on the KSP classpath replaces it.
  implementation(libs.hilt.android)
  ksp(libs.hilt.compiler)
  ksp(libs.kotlin.metadata.jvm)
```

- [ ] **Step 2: Make the activity a Hilt entry point (red)**

In `MainActivity.kt`, add `import dagger.hilt.android.AndroidEntryPoint` and annotate the class with `@AndroidEntryPoint`.

Run: `./gradlew testDebugUnitTest --tests "com.rosenlabs.shelf.MainActivityTest"`
Expected: FAIL. No `@HiltAndroidApp` exists yet, so Hilt cannot inject the activity: "Hilt Activity must be attached to an @HiltAndroidApp Application".

- [ ] **Step 3: Add the Hilt application (green)**

`app/src/main/kotlin/com/rosenlabs/shelf/ShelfApplication.kt`:

```kotlin
package com.rosenlabs.shelf

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Application class: the root of the Hilt dependency graph. */
@HiltAndroidApp
class ShelfApplication : Application()
```

`app/src/main/AndroidManifest.xml`: add `android:name=".ShelfApplication"` as the first attribute of `<application>`.

Run: `./gradlew testDebugUnitTest --tests "com.rosenlabs.shelf.MainActivityTest" assembleDebug`
Expected: PASS, BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```bash
git add gradle/libs.versions.toml build.gradle.kts app/build.gradle.kts app/src/main
git commit -m "build: set up Hilt with KSP" -m "Hilt 2.61 ships kotlin-metadata-jvm 2.3, which cannot read Kotlin 2.5 metadata; version 2.5.0 goes on the KSP classpath. MainActivityTest now launches the activity through Hilt."
```

### Task 6: detekt with the Compose rules

**Files:**
- Modify: `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`
- Create: `config/detekt/detekt.yml`

- [ ] **Step 1: Add detekt**

`gradle/libs.versions.toml`, `[versions]`:

```toml
detekt = "1.23.8"
composeRulesDetekt = "0.4.28"
```

`[libraries]`:

```toml
compose-rules-detekt = { module = "io.nlopez.compose.rules:detekt", version.ref = "composeRulesDetekt" }
```

`[plugins]`:

```toml
detekt = { id = "io.gitlab.arturbosch.detekt", version.ref = "detekt" }
```

`build.gradle.kts`: `alias(libs.plugins.detekt) apply false`. `app/build.gradle.kts`: `alias(libs.plugins.detekt)` in `plugins { }`. After the `kotlin { }` block:

```kotlin
detekt {
  buildUponDefaultConfig = true
  config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}
```

In `dependencies { }`, at the end:

```kotlin
  // Compose rules 0.5+ need detekt 2 (alpha); 0.4.28 is the last release for detekt 1.23.
  detektPlugins(libs.compose.rules.detekt)
```

- [ ] **Step 2: Write the config**

`config/detekt/detekt.yml`:

```yaml
# Builds on detekt's default config (buildUponDefaultConfig) and on the defaults of the Compose rules.
# Only the differences are listed here, each with its reason.

naming:
  FunctionNaming:
    # Composables are named like types: ProductCard, CatalogScreen.
    ignoreAnnotated: ['Composable']

complexity:
  LongParameterList:
    # A stateless screen takes its state plus one callback per user action.
    ignoreAnnotated: ['Composable']

style:
  MagicNumber:
    # Theme files are made of color and type values.
    excludes: ['**/test/**', '**/androidTest/**', '**/core/designsystem/theme/**']
  UnusedPrivateMember:
    # Previews are private and only read by the IDE.
    ignoreAnnotated: ['Preview']

Compose:
  Material2:
    # The app uses Material 3 only (CLAUDE.md rule 5).
    active: true
```

- [ ] **Step 3: Check that the Compose rules are active**

Temporarily add `app/src/main/kotlin/com/rosenlabs/shelf/core/designsystem/Probe.kt`:

```kotlin
package com.rosenlabs.shelf.core.designsystem

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

@Composable
fun Probe() {
    Text("probe")
}
```

Run: `./gradlew detekt`
Expected: FAIL with `[ModifierMissing]` on `Probe.kt`. Then delete `Probe.kt`.

- [ ] **Step 4: Run detekt on the real code**

Run: `./gradlew detekt`
Expected: BUILD SUCCESSFUL. If a finding remains, fix the code. Only change the config for a project-wide reason, written next to the setting.

- [ ] **Step 5: Commit**

```bash
git add gradle/libs.versions.toml build.gradle.kts app/build.gradle.kts config/detekt/detekt.yml
git commit -m "build: check the code with detekt and the Compose rules" -m "Builds on the default rules. The config lists only the differences, each with its reason. Compose rules 0.4.28 is the last release for detekt 1.23."
```

### Task 7: Coverage with Kover

**Files:**
- Modify: `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`

- [ ] **Step 1: Add Kover**

`gradle/libs.versions.toml`, `[versions]`: `kover = "0.9.11"`. `[plugins]`:

```toml
kover = { id = "org.jetbrains.kotlinx.kover", version.ref = "kover" }
```

`build.gradle.kts`: `alias(libs.plugins.kover) apply false`. `app/build.gradle.kts`: `alias(libs.plugins.kover)` in `plugins { }`, and after the `detekt { }` block:

```kotlin
kover {
  reports {
    filters {
      excludes {
        // Code generated by Hilt, Room and the Compose compiler, plus previews: nothing of ours to test.
        annotatedBy("androidx.compose.ui.tooling.preview.Preview", "dagger.Module", "dagger.internal.DaggerGenerated")
        classes(
          "*Hilt_*", "*_Factory", "*_Factory\$*", "*_MembersInjector", "*_HiltModules*",
          "*_Impl", "*_Impl\$*", "*.BuildConfig", "*ComposableSingletons*",
        )
        packages("hilt_aggregated_deps", "dagger.hilt.internal.aggregatedroot.codegen")
      }
    }
    variant("debug") {
      verify {
        rule { minBound(80) }
      }
    }
  }
}
```

- [ ] **Step 2: Check the rule and the report**

Run: `./gradlew koverVerifyDebug koverHtmlReportDebug`
Expected: BUILD SUCCESSFUL. `app/build/reports/kover/htmlDebug/index.html` lists only our classes: no `Hilt_*`, `*_Factory` or `hilt_aggregated_deps`. If coverage is under 80 %, the report shows the untested lines. Add tests for them; do not exclude them.

- [ ] **Step 3: Commit**

```bash
git add gradle/libs.versions.toml build.gradle.kts app/build.gradle.kts
git commit -m "build: measure coverage with Kover" -m "Fails under 80% line coverage of our own code. Generated Hilt, Room and Compose code and previews are excluded."
```

### Task 8: Document the checks

**Files:**
- Modify: `CLAUDE.md`, `.claude/skills/review-pr/SKILL.md`

- [ ] **Step 1: CLAUDE.md**

Replace the Commands block with:

```bash
./gradlew assembleDebug        # build
./gradlew testDebugUnitTest    # unit, Robolectric, Compose UI and architecture tests on the JVM
./gradlew lint                 # Android lint
./gradlew detekt               # Kotlin and Compose static analysis (config/detekt/detekt.yml)
./gradlew koverVerifyDebug     # at least 80% line coverage; koverHtmlReportDebug writes the report
```

In the Definition of done, replace "The build, lint and architecture tests are green." with "The build, lint, detekt, the architecture tests and the coverage check are green."

- [ ] **Step 2: review-pr skill**

In `.claude/skills/review-pr/SKILL.md`, replace `./gradlew assembleDebug testDebugUnitTest lint` with `./gradlew assembleDebug testDebugUnitTest lint detekt koverVerifyDebug`.

- [ ] **Step 3: Commit**

```bash
git add CLAUDE.md .claude/skills/review-pr/SKILL.md
git commit -m "docs: add detekt and the coverage check to the project commands"
```

### Task 9: Record the findings in the Brain

- [ ] **Step 1: Save four knowledge notes**

```bash
mobiai brain save knowledge --platform android --area build --title "Hilt 2.61 needs kotlin-metadata-jvm 2.5.0 with Kotlin 2.5" --files app/build.gradle.kts --body "Hilt 2.61 (latest on 2026-12-12) depends on kotlin-metadata-jvm 2.3.21. With Kotlin 2.5.0, hiltJavaCompileDebug fails: 'Provided Metadata instance has version 2.5.0, while maximum supported version is 2.4.0'. Fix: ksp(\"org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0\"). Remove it when a Hilt release depends on 2.5 or newer."
mobiai brain save knowledge --platform android --area testing --title "Robolectric 4.18 runs SDK 37 only on Java 21" --files app/build.gradle.kts --body "With targetSdk 37, Robolectric 4.18.1 refuses to start on Java 17: 'Android SDK 37 requires Java 21'. The Kotlin toolchain is 21 for that reason. compileOptions keeps the bytecode at Java 17 (class major version 61, checked with javap)."
mobiai brain save knowledge --platform android --area build --title "Compose rules for detekt: 0.4.28 is the last for detekt 1.23" --files app/build.gradle.kts,config/detekt/detekt.yml --body "io.nlopez.compose.rules:detekt 0.5.0 and newer are built against detekt 2.0 alphas. With detekt 1.23.8 they load without error and report nothing. 0.4.28 works. detekt 1.23.8 and Kover 0.9.11 print Gradle deprecation warnings (removals in Gradle 10 and 11); they are harmless on Gradle 9."
mobiai brain save knowledge --platform android --area testing --title "Compose test rules v1 are deprecated; use junit4.v2" --body "createComposeRule and createAndroidComposeRule from androidx.compose.ui.test.junit4 are deprecated in the 2026.12 BOM. The v2 versions (androidx.compose.ui.test.junit4.v2) use StandardTestDispatcher: queued coroutines need explicit synchronization (waitForIdle, mainClock) in tests that relied on immediate execution."
```

- [ ] **Step 2: Commit**

```bash
git add .mobiai/brain
git commit -m "docs(brain): record the build and test toolchain findings"
```

### Task 10: Verify and open the PR

- [ ] **Step 1: Full check**

Run: `./gradlew assembleDebug testDebugUnitTest lint detekt koverVerifyDebug` and `python -m unittest discover -s .claude/hooks/tests`
Expected: BUILD SUCCESSFUL; 13 Kotlin tests and 53 hook tests pass.

- [ ] **Step 2: Each commit builds and passes its tests**

```bash
for c in $(git rev-list --reverse develop..HEAD); do git checkout -q $c && ./gradlew testDebugUnitTest -q && echo "$c ok"; done; git checkout -q feature/build-setup
```

- [ ] **Step 3: Review and PR**

Run `/review-pr` on the branch and fix every blocker and major finding. Push `feature/build-setup` and open a PR into `develop` with `core:mobiai-create-pr`.

## Self-review

- **Spec coverage:**
  - Hilt: Task 5. Konsist: Tasks 1–2. Kover: Task 7. detekt: Task 6. Robolectric for the JVM UI tests: Task 4.
  - Room, Retrofit, Roborazzi and the other libraries are verified (facts table) and arrive with their first use (Scope).
- **Placeholders:** none. Two conditional steps (a remaining detekt finding, coverage under 80 %) say what to do and what not to do.
- **Consistency:**
  - `ShelfAppTestTags.ROOT` is used in Task 4 and defined there.
  - `LayerRules.packageViolation` and `importViolations` have the same signatures in Tasks 1 and 2.
  - The version catalog names match their `libs.*` uses.
