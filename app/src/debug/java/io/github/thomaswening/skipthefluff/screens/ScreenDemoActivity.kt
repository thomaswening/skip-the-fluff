package io.github.thomaswening.skipthefluff.screens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.Modifier

/**
 * Debug build only: shows the screen of [REQ-048](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-048)
 * with both features missing, for screenshots. Its button does nothing. Started with
 * `adb shell am start -n io.github.thomaswening.skipthefluff.debug/io.github.thomaswening.skipthefluff.screens.ScreenDemoActivity`.
 */
class ScreenDemoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = colorScheme) {
                UnsupportedWebViewScreen(MissingWebViewFeature.entries, onOpenStore = {}, modifier = Modifier.safeDrawingPadding())
            }
        }
    }
}
