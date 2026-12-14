package com.rosenlabs.shelf.core.dispatchers

import javax.inject.Qualifier

/** The dispatcher for CPU work that grows with the data: `Dispatchers.Default` in the app (CLAUDE.md rule 4). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher
