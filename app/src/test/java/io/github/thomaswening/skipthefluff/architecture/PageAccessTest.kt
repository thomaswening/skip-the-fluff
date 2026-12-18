package io.github.thomaswening.skipthefluff.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.verify.assertFalse
import org.junit.Test

/**
 * Architecture test for the dependency rule "only the fix engine acts on the page"
 * (https://github.com/thomaswening/skip-the-fluff/blob/main/docs/architecture.md#dependency-rules).
 * Native code never runs JavaScript of its own in the page and never gives the page a native object
 * to call. It searches the text of each production file, comments included, so a comment naming
 * one of these calls fails it too.
 *
 * The fix engine and the listener for its messages are registered in one file only,
 * shell/FixEngineRegistration.kt ([ADR-0002](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0002-fix-engine.md), points 1 and 6).
 */
class PageAccessTest {
    @Test
    fun `no native code runs JavaScript in the page or exposes an object to it`() {
        Konsist.scopeFromProduction()
            .files
            .assertFalse(additionalMessage = "Only the fix engine acts on the page.") { file ->
                PAGE_ACCESS.any(file.text::contains)
            }
    }

    @Test
    fun `only the fix engine's registration puts a script or a listener into the page`() {
        Konsist.scopeFromProduction()
            .files
            .filterNot { file -> file.packagee?.name == REGISTRATION_PACKAGE && file.name == REGISTRATION_FILE }
            .assertFalse(additionalMessage = "Only $REGISTRATION_FILE registers the fix engine and its message listener.") { file ->
                ENGINE_REGISTRATION.any(file.text::contains)
            }
    }

    private companion object {
        const val REGISTRATION_PACKAGE = "io.github.thomaswening.skipthefluff.shell"
        const val REGISTRATION_FILE = "FixEngineRegistration"
        val ENGINE_REGISTRATION = listOf(
            "addDocumentStartJavaScript", // runs a script in every page before the page's own
            "addWebMessageListener", // lets the page send messages to the app
        )
        val PAGE_ACCESS = listOf(
            "evaluateJavascript", // runs a script in the page and returns its result
            "addJavascriptInterface", // lets the page's scripts call a native object
            "\"javascript:", // loadUrl("javascript:…") runs a script in the page
        )
    }
}
