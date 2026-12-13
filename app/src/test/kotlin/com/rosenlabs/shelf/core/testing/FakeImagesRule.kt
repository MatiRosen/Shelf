package com.rosenlabs.shelf.core.testing

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import coil3.ColorImage
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.test.FakeImageLoaderEngine
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Makes Coil draw every image as a grey square, at once and without the network, so UI and screenshot tests are
 * fast and give the same pixels every time.
 */
@OptIn(DelicateCoilApi::class)
class FakeImagesRule : TestWatcher() {

    override fun starting(description: Description) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = FakeImageLoaderEngine.Builder().default(ColorImage(Color.LightGray.toArgb())).build()
        SingletonImageLoader.setUnsafe(ImageLoader.Builder(context).components { add(engine) }.build())
    }

    override fun finished(description: Description) = SingletonImageLoader.reset()
}
