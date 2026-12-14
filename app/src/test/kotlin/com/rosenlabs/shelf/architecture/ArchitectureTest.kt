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
    fun `no file reaches across layers`() {
        val violations = files.flatMap { file ->
            val usedNames = file.imports.map { it.name } + LayerRules.qualifiedReferences(file.text)
            LayerRules.importViolations(file.packagee?.name.orEmpty(), usedNames)
                .map { "${file.name}.kt uses $it" }
        }

        assertEquals(emptyList<String>(), violations)
    }

    @Test
    fun `features depend on each other without cycles`() {
        val facts = files.map { file ->
            LayerRules.FileFacts(
                packageName = file.packagee?.name.orEmpty(),
                usedNames = file.imports.map { it.name } + LayerRules.qualifiedReferences(file.text),
            )
        }

        assertEquals(emptyList<String>(), LayerRules.featureCycles(LayerRules.featureDependencies(facts)))
    }

    @Test
    fun `classes follow the naming rules`() {
        val violations = Konsist.scopeFromProduction().classes().flatMap { declaration ->
            val publicFunctions = declaration.functions(includeNested = false).filter { it.hasPublicOrDefaultModifier }
            val facts = NamingRules.ClassFacts(
                packageName = declaration.packagee?.name.orEmpty(),
                name = declaration.name,
                publicFunctions = publicFunctions.map { it.name },
                hasOperatorInvoke = publicFunctions.any { it.name == "invoke" && it.hasOperatorModifier },
            )
            NamingRules.violations(facts).map { "${declaration.name}: $it" }
        }

        assertEquals(emptyList<String>(), violations)
    }
}
