package io.github.thomaswening.skipthefluff.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.thomaswening.skipthefluff.R

/** The space around the screen's content and between its lines. */
private val SPACING = 24.dp

/** What the fixes need from the WebView ([REQ-048](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-048)), each with how the screen names it. */
enum class MissingWebViewFeature(@param:StringRes internal val description: Int) {
    /** The fix engine must run before the website's own scripts. */
    SCRIPTS_BEFORE_PAGE(R.string.unsupported_webview_scripts_before_page),

    /** The fix engine tells the app when a fix took effect or failed. */
    MESSAGES_FROM_PAGE(R.string.unsupported_webview_messages_from_page),
}

/**
 * The app's own screen when the phone's WebView lacks what the fixes need
 * ([REQ-048](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-048)).
 * It replaces the website: it says what is missing, offers the WebView's page in the Play Store, and says
 * what to do if no update is offered. It offers no way to continue without fixes. It scrolls, so that a
 * large font size cuts nothing off.
 *
 * @param missing what the WebView lacks, at least one item.
 * @param onOpenStore called when the learner taps the button.
 */
@Composable
internal fun UnsupportedWebViewScreen(missing: List<MissingWebViewFeature>, onOpenStore: () -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(SPACING),
            verticalArrangement = Arrangement.spacedBy(SPACING, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.unsupported_webview_title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(stringResource(R.string.unsupported_webview_missing), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            for (feature in missing) {
                Text("• " + stringResource(feature.description), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            }
            Text(stringResource(R.string.unsupported_webview_update), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            Button(onClick = onOpenStore) { Text(stringResource(R.string.unsupported_webview_open_store)) }
            Text(stringResource(R.string.unsupported_webview_no_update), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
    }
}
