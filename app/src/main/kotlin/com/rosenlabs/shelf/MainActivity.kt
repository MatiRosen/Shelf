package com.rosenlabs.shelf

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.rosenlabs.shelf.core.designsystem.theme.ShelfTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShelfTheme {
                Surface(
                    modifier = Modifier.fillMaxSize().testTag(ShelfAppTestTags.ROOT),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    ShelfNavHost()
                }
            }
        }
    }
}
