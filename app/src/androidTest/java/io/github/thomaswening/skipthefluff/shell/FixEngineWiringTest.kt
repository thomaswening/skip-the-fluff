package io.github.thomaswening.skipthefluff.shell

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.thomaswening.skipthefluff.bridge.EngineMessage
import io.github.thomaswening.skipthefluff.bridge.fixEngineScript
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * The wiring in the real WebView ([ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 5):
 * the engine shipped in the APK, registered by the app's own code, runs in a page of the website's origin
 * and its message reaches the app. The page is served from inside the test, so the test touches no network.
 * Run by hand on the emulator stf-test: https://github.com/thomaswening/skip-the-fluff/blob/main/docs/development.md#instrumented-test.
 */
@RunWith(AndroidJUnit4::class)
class FixEngineWiringTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val messages = LinkedBlockingQueue<EngineMessage>()
    private var webView: WebView? = null

    @After
    fun destroyWebView() {
        instrumentation.runOnMainSync { webView?.destroy() }
    }

    @Test
    fun engineRunsOnTheWebsiteAndFixTookEffectReachesTheApp() {
        // Act
        loadTestPage(WEBSITE_PAGE)

        // Assert
        assertEquals(EngineMessage.FixTookEffect(TEST_FIX_NAME), messages.poll(MESSAGE_TIMEOUT_SECONDS, TimeUnit.SECONDS))
    }

    @Test
    fun lessonStartedReachesTheApp() {
        // Act
        loadTestPage(WEBSITE_LESSON_PAGE)

        // Assert
        assertEquals(EngineMessage.LessonStarted, messages.poll(MESSAGE_TIMEOUT_SECONDS, TimeUnit.SECONDS))
    }

    @Test
    fun engineDoesNotRunOnAnotherSite() {
        // Act
        loadTestPage(OTHER_SITE_PAGE)

        // Assert
        assertTrue(messages.poll(SILENCE_SECONDS, TimeUnit.SECONDS) == null)
    }

    /** Loads [address] with the shipped engine and one test fix registered as the app registers them. */
    private fun loadTestPage(address: String) {
        val context = instrumentation.targetContext
        val engineSource = context.assets.open(ENGINE_ASSET).bufferedReader().use { it.readText() }
        val script = fixEngineScript(engineSource, EXERCISE_MARKERS, LESSON_MARKERS, mapOf("$TEST_FIX_NAME.json" to TEST_FIX))
        instrumentation.runOnMainSync {
            val view = WebView(context)
            view.settings.javaScriptEnabled = true
            view.webViewClient = TestPageServer()
            registerFixEngine(view, script) { messages.add(it) }
            view.loadUrl(address)
            webView = view
        }
    }

    /** Answers the test page's address with the test page, and every other request with nothing. */
    private class TestPageServer : WebViewClient() {
        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse {
            val body = TEST_PAGES[request.url.toString()]
            val isTestPage = body != null
            val status = if (isTestPage) HTTP_OK else HTTP_NOT_FOUND
            return WebResourceResponse("text/html", "utf-8", status, if (isTestPage) "OK" else "Not Found", emptyMap(), body.orEmpty().byteInputStream())
        }
    }

    private companion object {
        const val ENGINE_ASSET = "engine/fix-engine.js"
        const val WEBSITE_PAGE = "https://www.duolingo.com/skip-the-fluff-wiring-test"
        const val OTHER_SITE_PAGE = "https://example.com/skip-the-fluff-wiring-test"
        const val WEBSITE_LESSON_PAGE = "https://www.duolingo.com/skip-the-fluff-wiring-test-lesson"
        const val LESSON_MARKERS = """[{"selector":"#lesson-close"}]"""
        const val TEST_FIX_NAME = "wiring-test-prompt"
        const val EXERCISE_MARKERS = """[{"selector":"[data-test^='challenge']"}]"""
        const val TEST_FIX = """{"requirement":"REQ-005","disputed":false,"markers":[{"selector":"#prompt","text":"Made-up prompt"}],"action":"hide","possiblyBrokenAfterLessons":5}"""
        const val TEST_PAGE = """<!DOCTYPE html><html><body><div id="prompt">Made-up prompt</div></body></html>"""
        const val TEST_LESSON_PAGE = """<!DOCTYPE html><html><body><button id="lesson-close">Made-up close</button></body></html>"""
        val TEST_PAGES = mapOf(WEBSITE_PAGE to TEST_PAGE, OTHER_SITE_PAGE to TEST_PAGE, WEBSITE_LESSON_PAGE to TEST_LESSON_PAGE)
        const val HTTP_OK = 200
        const val HTTP_NOT_FOUND = 404
        const val MESSAGE_TIMEOUT_SECONDS = 20L
        const val SILENCE_SECONDS = 5L
    }
}
