package io.github.thomaswening.skipthefluff.shell

import android.content.res.AssetManager
import android.webkit.WebView
import androidx.webkit.WebViewCompat
import io.github.thomaswening.skipthefluff.bridge.APP_CHANNEL_NAME
import io.github.thomaswening.skipthefluff.bridge.ENGINE_ORIGINS
import io.github.thomaswening.skipthefluff.bridge.EngineMessage
import io.github.thomaswening.skipthefluff.bridge.EXERCISE_MARKERS_FILE
import io.github.thomaswening.skipthefluff.bridge.LESSON_MARKERS_FILE
import io.github.thomaswening.skipthefluff.bridge.MARKER_FILES
import io.github.thomaswening.skipthefluff.bridge.fixEngineScript
import io.github.thomaswening.skipthefluff.bridge.parseEngineMessage

/** Where the build puts the engine and the fix files in the APK's assets (CollectWebAssets in app/build.gradle.kts). */
private const val ENGINE_ASSET = "engine/fix-engine.js"
private const val FIXES_ASSET_FOLDER = "fixes"

/**
 * The only place that puts anything into the page: it registers the fix engine to run before the website's
 * own scripts, and the listener that receives the engine's messages, both for the website's origins only
 * ([ADR-0002](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0002-fix-engine.md), points 1 and 6).
 * PageAccessTest allows these two calls in this file alone. Both apply from the next page load on, so
 * they are registered before the WebView loads its first page.
 *
 * The caller checks first that the WebView offers both ([REQ-048](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-048)).
 *
 * @param script the engine with its configuration, from [fixEngineScriptFromAssets] or a test.
 * @param onMessage called on the main thread with each message the engine sent. Anything else the page sends is dropped.
 */
fun registerFixEngine(webView: WebView, script: String, onMessage: (EngineMessage) -> Unit) {
    WebViewCompat.addDocumentStartJavaScript(webView, script, ENGINE_ORIGINS)
    WebViewCompat.addWebMessageListener(webView, APP_CHANNEL_NAME, ENGINE_ORIGINS) { _, message, _, _, _ ->
        message.data?.let(::parseEngineMessage)?.let(onMessage)
    }
}

/** The engine with every fix shipped in the app switched on. Settings that switch fixes off come in phase 4. */
fun fixEngineScriptFromAssets(assets: AssetManager): String {
    val engineSource = assets.readText(ENGINE_ASSET)
    val fileNames = assets.list(FIXES_ASSET_FOLDER).orEmpty().filter { it.endsWith(".json") }
    fun readIfShipped(fileName: String) = if (fileName in fileNames) assets.readText("$FIXES_ASSET_FOLDER/$fileName") else null
    val fixFiles = fileNames.filter { it !in MARKER_FILES }.associateWith { assets.readText("$FIXES_ASSET_FOLDER/$it") }
    return fixEngineScript(engineSource, readIfShipped(EXERCISE_MARKERS_FILE), readIfShipped(LESSON_MARKERS_FILE), fixFiles)
}

private fun AssetManager.readText(path: String): String = open(path).bufferedReader().use { it.readText() }
