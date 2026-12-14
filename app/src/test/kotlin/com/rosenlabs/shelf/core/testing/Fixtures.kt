package com.rosenlabs.shelf.core.testing

/** Reads a file from `app/src/test/resources`, such as a saved API response. */
object Fixtures {
    fun read(path: String): String =
        requireNotNull(Fixtures::class.java.getResource(path)) { "No fixture at $path" }.readText()
}
