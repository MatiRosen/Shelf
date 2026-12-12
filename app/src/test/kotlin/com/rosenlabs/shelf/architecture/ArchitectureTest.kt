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
}
