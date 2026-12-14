package com.rosenlabs.shelf.architecture

/**
 * The naming rules of the `new-feature` skill, as pure functions of what a class or interface declares, and where the
 * end of a name puts a type in a feature's layout (CLAUDE.md rule 3).
 *
 * Tested with examples in [NamingRulesTest]; [ArchitectureTest] applies them to every production class and interface.
 */
object NamingRules {

    /** A type whose name ends in [suffix] lives in a feature's [home] package, or [ArchitectureTest] says [rule]. */
    private class Home(val suffix: String, val home: String, val rule: String)

    private val homes = listOf(
        Home("UseCase", "domain.usecase", "a use case lives in domain.usecase"),
        Home("Dto", "data.remote", "a DTO lives in data.remote"),
        Home("Api", "data.remote", "an API lives in data.remote"),
        Home("Entity", "data.local", "an entity lives in data.local"),
        Home("Dao", "data.local", "a DAO lives in data.local"),
        Home("Database", "data.local", "a feature's database lives in data.local"),
    )

    /** What [ArchitectureTest] reads from a class. */
    data class ClassFacts(
        val packageName: String,
        val name: String,
        val publicFunctions: List<String>,
        val hasOperatorInvoke: Boolean,
    )

    /** One reason for each naming rule that the class described by [facts] breaks. */
    fun violations(facts: ClassFacts): List<String> = buildList {
        val inFeature = facts.packageName.startsWith("com.rosenlabs.shelf.feature.")
        if (facts.name.endsWith("Impl")) add("name an implementation after how it works, never *Impl")
        homes.filter { facts.name.endsWith(it.suffix) && (inFeature || it.suffix == "UseCase") }
            .filterNot { facts.packageName.endsWith(".${it.home}") }
            .forEach { add(it.rule) }
        if (facts.name.endsWith("UseCase") &&
            (facts.publicFunctions != listOf("invoke") || !facts.hasOperatorInvoke)
        ) {
            add("a use case has exactly one public function: operator fun invoke")
        }
        if (facts.name.endsWith("Repository") && ".domain." in "${facts.packageName}." &&
            !facts.packageName.endsWith(".domain.repository")
        ) {
            add("a repository interface lives in domain.repository")
        }
        if (facts.name.endsWith("ViewModel") && !screenPackage.matches(facts.packageName)) {
            add("a ViewModel lives in its screen's package, presentation.<screen>")
        }
    }

    private val screenPackage = Regex("""^.+\.presentation\.[a-z0-9]+$""")
}
