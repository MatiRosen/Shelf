package com.rosenlabs.shelf.architecture

/**
 * The naming rules of the `new-feature` skill, as pure functions of what a class declares.
 *
 * Tested with examples in [NamingRulesTest]; [ArchitectureTest] applies them to every production class.
 */
object NamingRules {

    /** What [ArchitectureTest] reads from a class. */
    data class ClassFacts(
        val packageName: String,
        val name: String,
        val publicFunctions: List<String>,
        val hasOperatorInvoke: Boolean,
    )

    /** One reason for each naming rule that the class described by [facts] breaks. */
    fun violations(facts: ClassFacts): List<String> = buildList {
        val layers = facts.packageName.split('.')
        if (facts.name.endsWith("Impl")) add("name an implementation after how it works, never *Impl")
        if (facts.name.endsWith("UseCase")) {
            if ("domain" !in layers) add("a use case lives in a domain package")
            if (facts.publicFunctions != listOf("invoke") || !facts.hasOperatorInvoke) {
                add("a use case has exactly one public function: operator fun invoke")
            }
        }
        if (facts.name.endsWith("ViewModel") && "presentation" !in layers) {
            add("a ViewModel lives in a presentation package")
        }
    }
}
