package com.rosenlabs.shelf.architecture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LayerRulesTest {

    @Test
    fun `allows the app package, core and the feature layout`() {
        listOf(
            "com.rosenlabs.shelf",
            "com.rosenlabs.shelf.core.designsystem.theme",
            "com.rosenlabs.shelf.feature.cart.data",
            "com.rosenlabs.shelf.feature.cart.data.remote",
            "com.rosenlabs.shelf.feature.cart.data.local",
            "com.rosenlabs.shelf.feature.cart.domain.model",
            "com.rosenlabs.shelf.feature.cart.domain.repository",
            "com.rosenlabs.shelf.feature.cart.domain.usecase",
            "com.rosenlabs.shelf.feature.cart.presentation",
            "com.rosenlabs.shelf.feature.cart.presentation.screen",
            "com.rosenlabs.shelf.feature.productdetail.di",
        ).forEach { assertNull(it, LayerRules.packageViolation(it)) }
    }

    @Test
    fun `rejects packages outside core and the feature layout`() {
        listOf(
            "com.rosenlabs.shelf.ui.theme",
            "com.rosenlabs.shelf.data",
            "com.rosenlabs.shelf.utils",
            "com.rosenlabs.shelf.feature.cart",
            "com.rosenlabs.shelf.feature.cart.ui",
            "com.rosenlabs.shelf.feature.cart.domain",
            "com.rosenlabs.shelf.feature.cart.domain.usecases",
            "com.rosenlabs.shelf.feature.cart.data.dto",
            "com.rosenlabs.shelf.feature.cart.data.remote.api",
            "com.rosenlabs.shelf.feature.cart.presentation.screen.components",
            "com.rosenlabs.shelf.feature.cart.di.modules",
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
    fun `the domain never sees Paging`() {
        // Paging is a loading strategy, so it stays in presentation: the domain reads pages by offset and limit.
        // androidx is already forbidden in the domain; this keeps Paging out if that rule is ever loosened.
        val violations = LayerRules.importViolations(
            packageName = "com.rosenlabs.shelf.feature.catalog.domain",
            imports = listOf("androidx.paging.PagingData", "androidx.paging.PagingSource"),
        )

        assertEquals(2, violations.size)
    }

    @Test
    fun `domain uses only domain code from its feature and from core`() {
        val violations = LayerRules.importViolations(
            packageName = "com.rosenlabs.shelf.feature.cart.domain",
            imports = listOf(
                "com.rosenlabs.shelf.feature.cart.data.CartEntity",
                "com.rosenlabs.shelf.feature.cart.presentation.screen.CartUiState",
                "com.rosenlabs.shelf.core.network.ApiClient",
                "com.rosenlabs.shelf.core.domain.Money",
                "com.rosenlabs.shelf.feature.catalog.domain.model.Product",
            ),
        )

        assertEquals(
            listOf(
                "com.rosenlabs.shelf.feature.cart.data.CartEntity",
                "com.rosenlabs.shelf.feature.cart.presentation.screen.CartUiState",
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
    fun `presentation does not reach the database or the network through core`() {
        val violations = LayerRules.importViolations(
            packageName = "com.rosenlabs.shelf.feature.catalog.presentation",
            imports = listOf(
                "com.rosenlabs.shelf.core.database.ShelfDatabase",
                "com.rosenlabs.shelf.core.network.FakeStoreApi",
                "com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme",
                "com.rosenlabs.shelf.core.domain.Money",
            ),
        )

        assertEquals(
            listOf("com.rosenlabs.shelf.core.database.ShelfDatabase", "com.rosenlabs.shelf.core.network.FakeStoreApi"),
            violations.map { it.substringBefore(":") },
        )
    }

    @Test
    fun `data never imports presentation`() {
        val violations = LayerRules.importViolations(
            packageName = "com.rosenlabs.shelf.feature.cart.data",
            imports = listOf(
                "com.rosenlabs.shelf.feature.cart.presentation.screen.CartUiState",
                "com.rosenlabs.shelf.feature.cart.domain.repository.CartRepository",
                "androidx.room.Dao",
            ),
        )

        assertEquals(
            listOf("com.rosenlabs.shelf.feature.cart.presentation.screen.CartUiState"),
            violations.map { it.substringBefore(":") },
        )
    }

    @Test
    fun `a feature uses only the domain of another feature`() {
        val violations = LayerRules.importViolations(
            packageName = "com.rosenlabs.shelf.feature.cart.di",
            imports = listOf(
                "com.rosenlabs.shelf.feature.catalog.data.local.ProductDao",
                "com.rosenlabs.shelf.feature.catalog.presentation.list.CatalogTestTags",
                "com.rosenlabs.shelf.feature.catalog.di.CatalogModule",
                "com.rosenlabs.shelf.feature.catalog.domain.model.Product",
                "com.rosenlabs.shelf.feature.cart.data.OfflineFirstCartRepository",
            ),
        )

        assertEquals(
            listOf(
                "com.rosenlabs.shelf.feature.catalog.data.local.ProductDao",
                "com.rosenlabs.shelf.feature.catalog.presentation.list.CatalogTestTags",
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
                "com.rosenlabs.shelf.feature.catalog.presentation.list.CatalogRoute",
                "dagger.hilt.android.HiltAndroidApp",
            ),
        )

        assertEquals(emptyList<String>(), violations)
    }

    @Test
    fun `finds framework and project code used by its full name`() {
        val code = listOf(
            "package com.rosenlabs.shelf.feature.cart.domain",
            "",
            "import java.math.BigDecimal",
            "",
            "class Clock {",
            "    fun now() = android.os.SystemClock.elapsedRealtime()",
            "    fun cart(): com.rosenlabs.shelf.feature.cart.data.CartEntity? = null",
            "    fun total(): BigDecimal = BigDecimal.ZERO",
            "}",
        ).joinToString("\n")

        assertEquals(
            listOf("android.os.SystemClock.elapsedRealtime", "com.rosenlabs.shelf.feature.cart.data.CartEntity"),
            LayerRules.qualifiedReferences(code),
        )
    }

    @Test
    fun `skips the package line, imports, comments and literals when looking for full names`() {
        val code = listOf(
            "package com.rosenlabs.shelf.feature.cart.domain",
            "import android.content.Context",
            "/** Unlike [android.content.Context], this is pure Kotlin. */",
            "class Label {",
            "    // androidx.room.Entity belongs to the data layer.",
            "    val text = \"see android.os.Build or https://androidx.dev\"",
            "    val raw = \"\"\"dagger.Module\"\"\"",
            "    val quote = '\"'",
            "    val after = 1 // retrofit2.http.GET",
            "}",
        ).joinToString("\n")

        assertEquals(emptyList<String>(), LayerRules.qualifiedReferences(code))
    }

    @Test
    fun `finds full names inside string templates`() {
        val code = listOf(
            "package com.rosenlabs.shelf.feature.cart.domain",
            "class Label(count: Int) {",
            "    val text = \"SDK \${android.os.Build.VERSION.SDK_INT}, \$count items, see androidx.room\"",
            "}",
        ).joinToString("\n")

        assertEquals(listOf("android.os.Build.VERSION.SDK_INT"), LayerRules.qualifiedReferences(code))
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

    @Test
    fun `finds the features each feature uses, from its imports and full names`() {
        val files = listOf(
            LayerRules.FileFacts(
                packageName = "com.rosenlabs.shelf.feature.cart.domain",
                usedNames = listOf(
                    "com.rosenlabs.shelf.feature.catalog.domain.repository.ProductRepository",
                    "com.rosenlabs.shelf.feature.cart.domain.model.CartItem",
                    "kotlinx.coroutines.flow.Flow",
                ),
            ),
            LayerRules.FileFacts(
                packageName = "com.rosenlabs.shelf.feature.cart.presentation",
                usedNames = listOf("com.rosenlabs.shelf.feature.exchangerate.domain.model.ExchangeRate"),
            ),
            LayerRules.FileFacts(
                packageName = "com.rosenlabs.shelf",
                usedNames = listOf("com.rosenlabs.shelf.feature.cart.presentation.screen.CartRoute"),
            ),
        )

        assertEquals(mapOf("cart" to setOf("catalog", "exchangerate")), LayerRules.featureDependencies(files))
    }

    @Test
    fun `reports each cycle between features once, from its first feature`() {
        val cycles = LayerRules.featureCycles(
            mapOf(
                "cart" to setOf("catalog"),
                "catalog" to setOf("cart", "exchangerate"),
                "exchangerate" to setOf("rates"),
                "rates" to setOf("exchangerate"),
            ),
        )

        assertEquals(listOf("cart -> catalog -> cart", "exchangerate -> rates -> exchangerate"), cycles)
    }

    @Test
    fun `allows features that depend on each other in one direction`() {
        val dependencies = mapOf(
            "cart" to setOf("catalog", "exchangerate"),
            "catalog" to setOf("exchangerate"),
            "exchangerate" to emptySet(),
        )

        assertEquals(emptyList<String>(), LayerRules.featureCycles(dependencies))
    }
}
