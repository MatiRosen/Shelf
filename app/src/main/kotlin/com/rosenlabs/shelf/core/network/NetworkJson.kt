package com.rosenlabs.shelf.core.network

import kotlinx.serialization.json.Json

/** The JSON settings of every API: fields the app does not read are ignored, so an API that adds fields still works. */
val networkJson: Json = Json { ignoreUnknownKeys = true }
