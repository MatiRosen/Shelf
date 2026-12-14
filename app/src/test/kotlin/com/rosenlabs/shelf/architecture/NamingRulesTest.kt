package com.rosenlabs.shelf.architecture

import org.junit.Assert.assertEquals
import org.junit.Test

class NamingRulesTest {

    private fun facts(
        packageName: String,
        name: String,
        publicFunctions: List<String> = emptyList(),
        hasOperatorInvoke: Boolean = false,
    ) = NamingRules.ClassFacts(packageName, name, publicFunctions, hasOperatorInvoke)

    @Test
    fun `a use case in domain with only operator invoke passes`() {
        val useCase = facts(DOMAIN, "GetProductsUseCase", listOf("invoke"), hasOperatorInvoke = true)

        assertEquals(emptyList<String>(), NamingRules.violations(useCase))
    }

    @Test
    fun `a use case outside domain usecase fails`() {
        listOf(DATA, MODEL).forEach { packageName ->
            val useCase = facts(packageName, "GetProductsUseCase", listOf("invoke"), hasOperatorInvoke = true)

            assertEquals(listOf("a use case lives in domain.usecase"), NamingRules.violations(useCase))
        }
    }

    @Test
    fun `a use case with another public function fails`() {
        val useCase = facts(DOMAIN, "GetProductsUseCase", listOf("invoke", "clear"), hasOperatorInvoke = true)

        assertEquals(
            listOf("a use case has exactly one public function: operator fun invoke"),
            NamingRules.violations(useCase),
        )
    }

    @Test
    fun `a use case whose invoke is not an operator fails`() {
        val useCase = facts(DOMAIN, "GetProductsUseCase", listOf("invoke"), hasOperatorInvoke = false)

        assertEquals(
            listOf("a use case has exactly one public function: operator fun invoke"),
            NamingRules.violations(useCase),
        )
    }

    @Test
    fun `a ViewModel in its screen's package passes`() {
        assertEquals(emptyList<String>(), NamingRules.violations(facts(SCREEN, "CatalogViewModel")))
    }

    @Test
    fun `a ViewModel outside a screen's package fails`() {
        listOf(MODEL, PRESENTATION).forEach { packageName ->
            assertEquals(
                listOf("a ViewModel lives in its screen's package, presentation.<screen>"),
                NamingRules.violations(facts(packageName, "CatalogViewModel")),
            )
        }
    }

    @Test
    fun `network and database types live in data's remote and local packages`() {
        mapOf(
            "ProductDto" to REMOTE,
            "FakeStoreApi" to REMOTE,
            "ProductEntity" to LOCAL,
            "ProductDao" to LOCAL,
            "CatalogDatabase" to LOCAL,
        ).forEach { (name, packageName) ->
            assertEquals(name, emptyList<String>(), NamingRules.violations(facts(packageName, name)))
        }
    }

    @Test
    fun `network and database types elsewhere in a feature fail`() {
        mapOf(
            "ProductDto" to "a DTO lives in data.remote",
            "FakeStoreApi" to "an API lives in data.remote",
            "ProductEntity" to "an entity lives in data.local",
            "ProductDao" to "a DAO lives in data.local",
            "CatalogDatabase" to "a feature's database lives in data.local",
        ).forEach { (name, rule) ->
            assertEquals(name, listOf(rule), NamingRules.violations(facts(DATA, name)))
        }
    }

    @Test
    fun `the app's own database stays in the app package`() {
        assertEquals(emptyList<String>(), NamingRules.violations(facts("com.rosenlabs.shelf", "ShelfDatabase")))
    }

    @Test
    fun `a repository interface lives in domain repository, its implementation in data`() {
        assertEquals(emptyList<String>(), NamingRules.violations(facts(REPOSITORY, "ProductRepository")))
        assertEquals(emptyList<String>(), NamingRules.violations(facts(DATA, "OfflineFirstProductRepository")))
        assertEquals(
            listOf("a repository interface lives in domain.repository"),
            NamingRules.violations(facts(MODEL, "ProductRepository")),
        )
    }

    @Test
    fun `an Impl class fails`() {
        assertEquals(
            listOf("name an implementation after how it works, never *Impl"),
            NamingRules.violations(facts(DATA, "ProductRepositoryImpl")),
        )
    }

    private companion object {
        const val DOMAIN = "com.rosenlabs.shelf.feature.catalog.domain.usecase"
        const val MODEL = "com.rosenlabs.shelf.feature.catalog.domain.model"
        const val REPOSITORY = "com.rosenlabs.shelf.feature.catalog.domain.repository"
        const val DATA = "com.rosenlabs.shelf.feature.catalog.data"
        const val REMOTE = "com.rosenlabs.shelf.feature.catalog.data.remote"
        const val LOCAL = "com.rosenlabs.shelf.feature.catalog.data.local"
        const val PRESENTATION = "com.rosenlabs.shelf.feature.catalog.presentation"
        const val SCREEN = "com.rosenlabs.shelf.feature.catalog.presentation.list"
    }
}
