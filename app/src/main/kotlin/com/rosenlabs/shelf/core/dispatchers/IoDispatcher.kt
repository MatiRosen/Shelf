package com.rosenlabs.shelf.core.dispatchers

import javax.inject.Qualifier

/** The dispatcher for blocking I/O, such as starting a network call: `Dispatchers.IO` in the app (CLAUDE.md rule 4). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher
