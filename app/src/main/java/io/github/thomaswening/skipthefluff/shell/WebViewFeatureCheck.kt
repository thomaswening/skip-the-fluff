package io.github.thomaswening.skipthefluff.shell

import androidx.webkit.WebViewFeature
import io.github.thomaswening.skipthefluff.screens.MissingWebViewFeature

/** The WebView's name for each feature the fixes need. */
private val FEATURE_NAMES = mapOf(
    MissingWebViewFeature.SCRIPTS_BEFORE_PAGE to WebViewFeature.DOCUMENT_START_SCRIPT,
    MissingWebViewFeature.MESSAGES_FROM_PAGE to WebViewFeature.WEB_MESSAGE_LISTENER,
)

/**
 * What the fixes need and the phone's WebView lacks, empty when it has everything
 * ([REQ-048](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-048)).
 * Checked at every start, because the WebView updates on its own, apart from the app.
 *
 * @param isSupported asks the WebView about one feature by its name; WebViewFeature.isFeatureSupported on the phone.
 */
fun missingWebViewFeatures(isSupported: (featureName: String) -> Boolean): List<MissingWebViewFeature> =
    MissingWebViewFeature.entries.filterNot { isSupported(FEATURE_NAMES.getValue(it)) }
