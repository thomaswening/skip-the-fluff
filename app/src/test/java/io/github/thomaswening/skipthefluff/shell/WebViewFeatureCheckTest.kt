package io.github.thomaswening.skipthefluff.shell

import androidx.webkit.WebViewFeature
import io.github.thomaswening.skipthefluff.screens.MissingWebViewFeature
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tests of what the feature check decides when the WebView lacks a feature
 * ([REQ-048](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-048)).
 */
class WebViewFeatureCheckTest {
    @Test
    fun `a WebView with both features lacks nothing`() {
        // Act
        val missing = missingWebViewFeatures { true }

        // Assert
        assertEquals(emptyList<MissingWebViewFeature>(), missing)
    }

    @Test
    fun `a WebView without scripts before the page lacks them`() {
        // Act
        val missing = missingWebViewFeatures { it != WebViewFeature.DOCUMENT_START_SCRIPT }

        // Assert
        assertEquals(listOf(MissingWebViewFeature.SCRIPTS_BEFORE_PAGE), missing)
    }

    @Test
    fun `a WebView without the message listener lacks it`() {
        // Act
        val missing = missingWebViewFeatures { it != WebViewFeature.WEB_MESSAGE_LISTENER }

        // Assert
        assertEquals(listOf(MissingWebViewFeature.MESSAGES_FROM_PAGE), missing)
    }

    @Test
    fun `a WebView without either lacks both`() {
        // Act
        val missing = missingWebViewFeatures { false }

        // Assert
        assertEquals(listOf(MissingWebViewFeature.SCRIPTS_BEFORE_PAGE, MissingWebViewFeature.MESSAGES_FROM_PAGE), missing)
    }
}
