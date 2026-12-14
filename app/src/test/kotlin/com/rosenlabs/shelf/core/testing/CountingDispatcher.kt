package com.rosenlabs.shelf.core.testing

import kotlinx.coroutines.CoroutineDispatcher
import kotlin.coroutines.CoroutineContext

/**
 * Runs every block at once, on the caller's thread, and counts them: it shows what a class moves to the dispatcher
 * it was given instead of running it where it was called.
 */
class CountingDispatcher : CoroutineDispatcher() {
    var dispatches = 0
        private set

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        dispatches++
        block.run()
    }
}
