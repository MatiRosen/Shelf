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
    fun `a use case outside domain fails`() {
        val useCase = facts(DATA, "GetProductsUseCase", listOf("invoke"), hasOperatorInvoke = true)

        assertEquals(listOf("a use case lives in a domain package"), NamingRules.violations(useCase))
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
    fun `a ViewModel in presentation passes`() {
        assertEquals(emptyList<String>(), NamingRules.violations(facts(PRESENTATION, "CatalogViewModel")))
    }

    @Test
    fun `a ViewModel outside presentation fails`() {
        assertEquals(
            listOf("a ViewModel lives in a presentation package"),
            NamingRules.violations(facts(DOMAIN, "CatalogViewModel")),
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
        const val DOMAIN = "com.rosenlabs.shelf.feature.catalog.domain"
        const val DATA = "com.rosenlabs.shelf.feature.catalog.data"
        const val PRESENTATION = "com.rosenlabs.shelf.feature.catalog.presentation"
    }
}
