package com.rosenlabs.shelf.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertEquals
import org.junit.Test

/** Applies [LayerRules] to every production Kotlin file. A failure lists each offending file and import. */
class ArchitectureTest {

    private val files = Konsist.scopeFromProduction().files

    @Test
    fun `every file is in the app package, core or the feature layout`() {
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
    fun `classes and interfaces follow the naming rules`() {
        val scope = Konsist.scopeFromProduction()
        val classes = scope.classes().map { declaration ->
            val publicFunctions = declaration.functions(includeNested = false).filter { it.hasPublicOrDefaultModifier }
            NamingRules.ClassFacts(
                packageName = declaration.packagee?.name.orEmpty(),
                name = declaration.name,
                publicFunctions = publicFunctions.map { it.name },
                hasOperatorInvoke = publicFunctions.any { it.name == "invoke" && it.hasOperatorModifier },
            )
        }
        val interfaces = scope.interfaces().map { declaration ->
            NamingRules.ClassFacts(
                packageName = declaration.packagee?.name.orEmpty(),
                name = declaration.name,
                publicFunctions = declaration.functions(includeNested = false).map { it.name },
                hasOperatorInvoke = false,
            )
        }
        val violations = (classes + interfaces).flatMap { facts ->
            NamingRules.violations(facts).map { "${facts.name}: $it" }
        }

        assertEquals(emptyList<String>(), violations)
    }
}
