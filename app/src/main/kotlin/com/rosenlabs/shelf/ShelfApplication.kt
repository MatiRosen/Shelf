package com.rosenlabs.shelf

import android.app.Application
import android.os.StrictMode
import dagger.hilt.android.HiltAndroidApp

/** Application class: the root of the Hilt dependency graph. */
@HiltAndroidApp
class ShelfApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            // Logs any disk or network access on the main thread (CLAUDE.md rule 11).
            StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build())
        }
    }
}
