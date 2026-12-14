package com.rosenlabs.shelf.architecture

/**
 * The package and layer rules of CLAUDE.md rules 2 and 3, as pure functions of a package name and its imports, and
 * the rule that features depend on each other without cycles.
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

    /**
     * The packages a feature's files go in: `data` with `remote` and `local`, the three parts of `domain`, one package
     * per screen in `presentation` beside what its screens share, and `di`.
     */
    private val featureLayout = Regex(
        """^com\.rosenlabs\.shelf\.feature\.[a-z0-9]+\.""" +
            """(data(\.(remote|local))?|domain\.(model|repository|usecase)|presentation(\.[a-z0-9]+)?|di)$""",
    )
    private val featureImport = Regex("""^com\.rosenlabs\.shelf\.feature\.([a-z0-9]+)\.(\w+)\..+$""")

    private val layersPrivateToAFeature = setOf("data", "presentation", "di")
    private val frameworkPrefixes = listOf(
        "android.", "androidx.", "dagger.", "retrofit2.", "okhttp3.", "kotlinx.serialization.", "coil3.", "com.google.",
    )
    private val networkAndDatabasePrefixes =
        listOf("retrofit2.", "okhttp3.", "androidx.room.", "$ROOT.core.database.", "$ROOT.core.network.")

    private val packageOrImportLine = Regex("""(?m)^\s*(package|import)\s.*$""")
    private val commentOrLiteral =
        Regex("""\"{3}[\s\S]*?\"{3}|\"(?:\\.|[^\"\\\n])*\"|'(?:\\.|[^'\\\n])*'|/\*[\s\S]*?\*/|//[^\n]*""")
    private val templateExpression = Regex("""\$\{([^{}]*)}""")
    private val qualifiedRoots =
        (frameworkPrefixes.map { it.removeSuffix(".") } + ROOT).joinToString("|") { Regex.escape(it) }
    private val qualifiedName = Regex("""(?<![\w.])(?:$qualifiedRoots)(?:\.\w+)+""")

    /** Why a file cannot be in [packageName], or null when it can. */
    fun packageViolation(packageName: String): String? =
        if (packageName == ROOT || corePackage.matches(packageName) || featureLayout.matches(packageName)) {
            null
        } else {
            "package '$packageName' is outside core and the feature layout: " +
                "data[.remote|.local], domain.{model,repository,usecase}, presentation[.<screen>], di"
        }

    /**
     * One `name: reason` line for each name that a file in [packageName] imports, or uses written out in full
     * (see [qualifiedReferences]), and that breaks a layer rule.
     */
    fun importViolations(packageName: String, imports: List<String>): List<String> =
        imports.mapNotNull { imported -> importViolation(packageName, imported)?.let { "$imported: $it" } }

    /**
     * The framework and project names that [code] uses written out in full instead of importing them, such as
     * `android.os.SystemClock.elapsedRealtime()`. Without this, a full name would get around every import rule.
     * The package line, imports, comments and string and char literals are skipped, except the `${...}` template
     * expressions inside strings, which run as code. A template with braces inside it, such as `${list.map { it }}`,
     * is skipped too.
     */
    fun qualifiedReferences(code: String): List<String> {
        val codeOnly = code.replace(packageOrImportLine, "").replace(commentOrLiteral) { skipped ->
            if (skipped.value.startsWith("\"")) {
                templateExpression.findAll(skipped.value).joinToString(" ", " ", " ") { it.groupValues[1] }
            } else {
                " "
            }
        }
        return qualifiedName.findAll(codeOnly).map { it.value }.distinct().toList()
    }

    /** A production file: its package and every project name it uses (imports and full names). */
    data class FileFacts(val packageName: String, val usedNames: List<String>)

    /**
     * The other features each feature uses. Files outside the feature layers add nothing: the app shell may use every
     * feature, and core uses none.
     */
    fun featureDependencies(files: List<FileFacts>): Map<String, Set<String>> =
        files.mapNotNull { file ->
            val feature = featureLayerPackage.matchEntire(file.packageName)?.groupValues?.get(1)
                ?: return@mapNotNull null
            val used = file.usedNames.mapNotNull { featureImport.matchEntire(it)?.groupValues?.get(1) }
            feature to used.filter { it != feature }.toSet()
        }.groupBy({ it.first }, { it.second }).mapValues { (_, used) -> used.flatten().toSet() }

    /**
     * Every cycle between features, such as `cart -> catalog -> cart`. Each is reported once, from its alphabetically
     * first feature. A feature may use another's domain only when that one does not use it back: the catalog shows the
     * cart's controls through slots the app shell fills, not by importing the cart.
     */
    fun featureCycles(dependencies: Map<String, Set<String>>): List<String> {
        val cycles = sortedSetOf<String>()
        fun walk(start: String, current: String, path: List<String>) {
            for (next in dependencies[current].orEmpty().sorted()) {
                when {
                    next == start -> cycles += (path + start).joinToString(" -> ")
                    next > start && next !in path -> walk(start, next, path + next)
                }
            }
        }
        dependencies.keys.sorted().forEach { walk(it, it, listOf(it)) }
        return cycles.toList()
    }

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
            "presentation must not use network or database code"
        else -> null
    }
}
