package io.github.thomaswening.skipthefluff.shell

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import io.github.thomaswening.skipthefluff.BuildConfig
import io.github.thomaswening.skipthefluff.R
import io.github.thomaswening.skipthefluff.bridge.EngineMessage
import io.github.thomaswening.skipthefluff.menu.MarkAnswerDialog
import io.github.thomaswening.skipthefluff.menu.MarkConfirmation
import io.github.thomaswening.skipthefluff.menu.MarkQuestionDialog
import io.github.thomaswening.skipthefluff.menu.MenuActions
import io.github.thomaswening.skipthefluff.menu.MenuButton
import io.github.thomaswening.skipthefluff.menu.MenuButtonState
import io.github.thomaswening.skipthefluff.navigation.START_URL
import io.github.thomaswening.skipthefluff.navigation.isWebsiteAddress
import io.github.thomaswening.skipthefluff.navigation.opensInDefaultBrowser
import io.github.thomaswening.skipthefluff.permissions.DeviceAnswer
import io.github.thomaswening.skipthefluff.permissions.answerAfterDialog
import io.github.thomaswening.skipthefluff.permissions.answerDeviceRequest
import io.github.thomaswening.skipthefluff.permissions.tellsWhereToSwitchMicrophoneOn
import io.github.thomaswening.skipthefluff.report.Report
import io.github.thomaswening.skipthefluff.report.ReportDraft
import io.github.thomaswening.skipthefluff.report.ReportFacts
import io.github.thomaswening.skipthefluff.report.ReportVersions
import io.github.thomaswening.skipthefluff.screens.MarksActions
import io.github.thomaswening.skipthefluff.screens.MarksScreen
import io.github.thomaswening.skipthefluff.screens.MissingWebViewFeature
import io.github.thomaswening.skipthefluff.screens.NoConnectionScreen
import io.github.thomaswening.skipthefluff.screens.NoConnectionState
import io.github.thomaswening.skipthefluff.screens.PageAddress
import io.github.thomaswening.skipthefluff.screens.ReportActions
import io.github.thomaswening.skipthefluff.screens.ReportScreen
import io.github.thomaswening.skipthefluff.screens.SettingsScreen
import io.github.thomaswening.skipthefluff.screens.SettingsStatus
import io.github.thomaswening.skipthefluff.screens.UnsupportedWebViewScreen
import io.github.thomaswening.skipthefluff.screens.timeText
import io.github.thomaswening.skipthefluff.store.AppSettings
import io.github.thomaswening.skipthefluff.store.FixRecord
import io.github.thomaswening.skipthefluff.store.LocalStore
import io.github.thomaswening.skipthefluff.store.Mark
import io.github.thomaswening.skipthefluff.store.MarkAnswer
import io.github.thomaswening.skipthefluff.store.SkippableScreen
import io.github.thomaswening.skipthefluff.store.currentTimestamp
import io.github.thomaswening.skipthefluff.store.markPictures
import io.github.thomaswening.skipthefluff.store.statusOf
import io.github.thomaswening.skipthefluff.store.unseenFailures
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/** The WebView's app in the Play Store when the phone does not name its own. */
private const val DEFAULT_WEBVIEW_PACKAGE = "com.google.android.webview"

/** What a report says if the phone does not name the version of its WebView. */
private const val UNKNOWN_VERSION = "unknown"

private const val SAVED_REPORT_DRAFT = "reportDraft"
private const val SAVED_REPORT_IS_OPEN = "isReportOpen"

/**
 * The app's one window. It shows the website full screen in one WebView that lives as long as the
 * window ([ADR-0001](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0001-android-webview.md)).
 * The manifest declares every configuration change, so Android never rebuilds this window and the
 * WebView, with the lesson in it, survives a rotation or a dark-mode switch
 * ([ADR-0003](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0003-lesson-survives-switch.md), point 1).
 * If Android ends the WebView's renderer process anyway, the window replaces the WebView (point 4).
 * If a page of the website cannot be loaded, the window shows its own screen over the WebView
 * ([REQ-044](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-044)).
 * Every WebView gets the fix engine before its first page. A WebView that cannot run it is never shown:
 * the window shows its own screen instead ([REQ-048](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-048)).
 */
class MainActivity : ComponentActivity() {

    // The WebView that shows the website, or null between the loss of its renderer process and the
    // recovery. Compose state, so the screen swaps in the new WebView when it changes.
    private var webView by mutableStateOf<WebView?>(null)

    // The fix engine in the current WebView, to exchange its fixes after a change of the settings.
    private var engineRegistration: FixEngineRegistration? = null

    // What the learner chose on the settings screen, read from the store before the first WebView is created
    // ([REQ-018](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-018)). Compose state, so the switches follow it.
    private var settings by mutableStateOf(AppSettings())

    // The settings screen as it was opened; null while it is closed.
    private var settingsVisit by mutableStateOf<SettingsVisit?>(null)

    // What the fixes did and the learner's marks, as the store holds them now.
    private var fixRecord by mutableStateOf(FixRecord())

    // The list of marks; null while it is closed.
    private var marksVisit by mutableStateOf<MarksVisit?>(null)

    // The report the learner is writing and whether its screen is open
    // ([REQ-033](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-033)).
    private var reportDraft by mutableStateOf(ReportDraft())
    private var isReportOpen by mutableStateOf(false)

    // The last page of the website the WebView showed, kept outside it so that it survives the WebView's loss.
    private var lastWebsiteAddress: String? = null

    // When the current WebView started loading its page, in milliseconds of SystemClock.elapsedRealtime,
    // a clock that keeps counting while the phone sleeps.
    private var pageStartedAtMillis = 0L

    // The renderer losses in a row so far (see lossesInARow), 0 after a recovery has given up.
    private var rendererLossesInARow = 0

    // What to do about a lost renderer process once the window is visible again; null when nothing was lost.
    private var pendingRecovery: RendererRecovery? = null

    // Keeps the record of what the fixes did and the learner's marks
    // ([REQ-042](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-042), [REQ-036](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-036)).
    private val store by lazy { LocalStore(this, onMarksChanged = { markTimes -> pictures?.keepOnly(markTimes) }) }

    // A debug build's pictures of what was on screen at each mark; null in a release, which takes none
    // ([REQ-036](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-036)).
    private val pictures by lazy { markPictures(this) }

    // How the menu button looks, and whether a lesson is on screen, as the fix engine reported it. In a
    // lesson the button is small ([REQ-035](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-035)), the system bars are hidden
    // ([REQ-013](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-013)) and the
    // back gesture never closes the app ([REQ-037](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-037)).
    private var menuButtonState by mutableStateOf(MenuButtonState())

    // The pop-up that asks what was wrong at the last mark; null while it is closed.
    private var markInQuestion by mutableStateOf<Mark?>(null)

    // Whether a mark is being saved, before its pop-up shows.
    private var isMarking = false

    // The path of the website's page shown, e.g. /learn, for the back gesture.
    private var currentPath: String? = null

    // Enabled while the back gesture goes back in the website or a lesson is shown; disabled, Android closes
    // the app.
    private val backInWebsite = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            when (currentBackAction()) {
                BackAction.GO_BACK -> webView?.goBack()
                BackAction.STAY, BackAction.CLOSE_APP -> Unit
            }
        }
    }

    // The website's microphone request while Android's dialog asks the learner; null otherwise.
    private var requestWaitingForLearner: PermissionRequest? = null

    // Whether the bar saying where to switch the microphone on has been shown since the app started
    // ([REQ-049](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-049)).
    // Kept in memory only, so the next start of the app may show it again.
    private var toldWhereToSwitchMicrophoneOn = false

    // Whether that bar is on screen. Compose state, like an observable property in WPF: the screen
    // redraws when it changes.
    private var showsMicrophoneHint by mutableStateOf(false)

    // Whether the no-connection screen covers the website, and what its button reloads
    // ([REQ-044](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-044)).
    // Compose state too. It outlives a lost WebView, so a new WebView still sits beneath the screen.
    private var noConnectionState by mutableStateOf<NoConnectionState>(NoConnectionState.Hidden)

    // Shows Android's permission dialog and calls back with the learner's answer. Registered when the
    // window is created, as Android requires, so the answer arrives even if the window was paused meanwhile.
    // When Android will not show its dialog again, it answers at once without one.
    private val microphoneDialog = registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        val androidShowsDialogAgain = shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)
        if (tellsWhereToSwitchMicrophoneOn(allowed, androidShowsDialogAgain, toldWhereToSwitchMicrophoneOn)) {
            toldWhereToSwitchMicrophoneOn = true
            showsMicrophoneHint = true
        }
        val request = requestWaitingForLearner ?: return@registerForActivityResult
        requestWaitingForLearner = null
        answerWebsite(request, answerAfterDialog(learnerAllowedInDialog = allowed))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The website is drawn behind the system bars, and the padding in WebsiteScreen leaves room for them.
        enableEdgeToEdge()
        val missingFeatures = missingWebViewFeatures(WebViewFeature::isFeatureSupported)
        if (missingFeatures.isNotEmpty()) {
            setContent { UnsupportedWebViewWindow(missingFeatures, ::openWebViewInStore) }
            return
        }
        onBackPressedDispatcher.addCallback(this, backInWebsite)
        savedInstanceState?.let(::restoreReport)
        // The fixes to register depend on the settings, so the website waits the moment it takes to read them.
        lifecycleScope.launch { store.fixRecord.collect(::showFixRecord) }
        lifecycleScope.launch {
            showSettings(store.settings())
            showWebsite(savedInstanceState)
        }
        setContent {
            WebsiteScreen(webView, noConnectionState, ::reloadFailedPage, showsMicrophoneHint, ::onMicrophoneHintClosed) {
                MenuControls()
            }
            settingsVisit?.let { SettingsWindow(settings, it.status, ::changeSettings, ::leaveSettings) }
            marksVisit?.let { MarksWindow(fixRecord.marks, it, marksActions, ::answerFromList) }
            if (isReportOpen) ReportWindow(reportDraft, currentReportFacts(), reportActions)
        }
    }

    // On a restart after Android ended the whole app in the background, the WebView's page history comes
    // back from the saved state. The page is loaded anew, so the lesson is lost
    // ([ADR-0003](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0003-lesson-survives-switch.md), point 4).
    private fun showWebsite(savedInstanceState: Bundle?) {
        val view = createWebView()
        webView = view
        pageStartedAtMillis = SystemClock.elapsedRealtime()
        val restoredHistory = savedInstanceState?.let(view::restoreState)
        if (restoredHistory == null) view.loadUrl(START_URL)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // Without a WebView, after a lost renderer process, the restarted app opens the start page.
        webView?.saveState(outState)
        // Android may end the app while the learner is on GitHub's page.
        outState.putString(SAVED_REPORT_DRAFT, Json.encodeToString(ReportDraft.serializer(), reportDraft))
        outState.putBoolean(SAVED_REPORT_IS_OPEN, isReportOpen)
    }

    private fun restoreReport(savedState: Bundle) {
        savedState.getString(SAVED_REPORT_DRAFT)?.let { reportDraft = Json.decodeFromString(ReportDraft.serializer(), it) }
        isReportOpen = savedState.getBoolean(SAVED_REPORT_IS_OPEN)
    }

    override fun onStart() {
        super.onStart()
        // While the list of marks is open, a deletion there can still be taken back, so the old marks wait.
        if (marksVisit == null) store.deleteOldReports()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Light or dark status bar icons follow a new dark-mode setting. Compose redraws the rest itself.
        enableEdgeToEdge()
    }

    override fun onPause() {
        super.onPause()
        // Stops media and animations. The page's JavaScript, and with it the lesson, keeps running
        // ([ADR-0003](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0003-lesson-survives-switch.md), point 3). The cookies are written to disk now, in case Android ends the app.
        webView?.onPause()
        CookieManager.getInstance().flush()
    }

    override fun onResume() {
        super.onResume()
        webView?.onResume()
        pendingRecovery?.let(::recover)
    }

    override fun onDestroy() {
        webView?.destroy()
        super.onDestroy()
    }

    // Called by WebsiteClient when Android has ended the renderer process. The dead WebView can show
    // nothing more and must leave the screen and be destroyed. The new one is built only while the window
    // is visible: in the background, Android is freeing memory, and a new page would be ended again.
    private fun onRendererLost(deadView: WebView) {
        (deadView.parent as? ViewGroup)?.removeView(deadView)
        deadView.destroy()
        webView = null
        engineRegistration = null
        backInWebsite.isEnabled = false
        // The new WebView loads its page afresh, so no lesson is shown until the engine reports one.
        onLessonStateChanged(isShown = false)
        rendererLossesInARow = lossesInARow(rendererLossesInARow, SystemClock.elapsedRealtime() - pageStartedAtMillis)
        val recovery = recoveryAfterLoss(rendererLossesInARow, lastWebsiteAddress)
        pendingRecovery = recovery
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) recover(recovery)
    }

    // Carries out the recovery that recoveryAfterLoss chose
    // ([ADR-0003](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0003-lesson-survives-switch.md), point 4).
    private fun recover(recovery: RendererRecovery) {
        when (recovery) {
            is RendererRecovery.Reload -> {
                pendingRecovery = null
                val view = createWebView()
                webView = view
                pageStartedAtMillis = SystemClock.elapsedRealtime()
                view.loadUrl(recovery.address)
            }
            RendererRecovery.GiveUp -> {
                // The next return to the app tries again from the start page, with a new count.
                pendingRecovery = RendererRecovery.Reload(START_URL)
                rendererLossesInARow = 0
                Toast.makeText(this, R.string.website_not_loaded, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun createWebView(): WebView {
        val view = WebView(this)
        // Fill the parent, not "as tall as the content", which AndroidView would otherwise assume. With
        // the latter, the WebView reports the CSS unit vh as 0, and the website's lesson layout,
        // sized in vh, slides under its own header (found on the reference device, 10 November 2026).
        view.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        // The website is a JavaScript app that keeps its state in the page's storage.
        view.settings.javaScriptEnabled = true
        view.settings.domStorageEnabled = true
        // [REQ-038](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-038): a
        // listening exercise plays its audio by itself, as in Chrome, instead of waiting for a tap.
        view.settings.mediaPlaybackRequiresUserGesture = false
        // [REQ-016](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-016):
        // the sign-in cookie keeps the learner signed in across restarts.
        CookieManager.getInstance().setAcceptCookie(true)
        // The renderer process stays as important as the app when the app is not visible ([ADR-0003](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0003-lesson-survives-switch.md), point 2).
        view.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
        view.webViewClient = WebsiteClient()
        view.webChromeClient = DeviceRequestClient()
        engineRegistration = registerFixEngine(view, engineScript(), ::onEngineMessage)
        return view
    }

    private fun engineScript(): String = fixEngineScriptFromAssets(assets, settings::isSwitchedOn)

    private fun openSettings() = openSettings(startsAtFailure = false)

    // The menu's notice is answered once the learner has followed it, so the dot goes. The rows stay highlighted
    // until they leave the screen ([REQ-042](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-042)).
    private fun openFailures() {
        openSettings(startsAtFailure = true)
        store.noteFailuresSeen()
    }

    // The statuses stay as they were at the opening: no lesson can end while the screen covers the website.
    private fun openSettings(startsAtFailure: Boolean) {
        val now = currentTimestamp()
        val statuses = SkippableScreen.entries.associateWith { fixRecord.statusOf(it, now) }
        val status = SettingsStatus(statuses, menuButtonState.newFailures, startsAtFailure)
        settingsVisit = SettingsVisit(settings.skippedScreens, status)
    }

    private fun showFixRecord(record: FixRecord) {
        fixRecord = record
        updateWaiting()
    }

    // What the menu button says is waiting. Only a screen that is switched on can have a failure to look at.
    private fun updateWaiting() {
        menuButtonState = menuButtonState.copy(
            markCount = fixRecord.marks.size,
            hasWaitingMark = fixRecord.marks.any(Mark::isWaiting),
            newFailures = fixRecord.unseenFailures(settings.skippedScreens, currentTimestamp()),
        )
    }

    private fun changeSettings(changed: AppSettings) {
        showSettings(changed)
        store.saveSettings(changed) { isSaved ->
            if (!isSaved) Toast.makeText(this, R.string.settings_not_saved, Toast.LENGTH_LONG).show()
        }
    }

    private fun showSettings(shown: AppSettings) {
        settings = shown
        menuButtonState = menuButtonState.copy(showsFlagInLessons = shown.showsFlagInLessons, isEverythingOff = !shown.skipsDistractions)
        updateWaiting()
    }

    // The website is a single page that hardly ever loads anew, so a change of the fixes needs a reload
    // ([REQ-018](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-018)). If the connection was lost meanwhile,
    // the no-connection screen shows, and its button loads the page with the new fixes. Without a WebView,
    // after a lost renderer process, the next one is created with them.
    private fun leaveSettings() {
        val hasChanged = settingsVisit?.skippedScreensBefore != settings.skippedScreens
        settingsVisit = null
        if (!hasChanged) return
        val view = webView ?: return
        engineRegistration?.replaceScript(engineScript())
        if (noConnectionState == NoConnectionState.Hidden) view.reload()
    }

    /**
     * Keeps the WebView on the website and updates where the back gesture leads each time the website's
     * history changes. Shows the no-connection screen when a page cannot be loaded and hides it once one
     * has loaded. Replaces the WebView when its renderer process is gone.
     */
    private inner class WebsiteClient : WebViewClient() {
        override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
            val uri = url?.let(Uri::parse)
            if (uri != null && isWebsiteAddress(uri.scheme, uri.host)) lastWebsiteAddress = url
            currentPath = uri?.path
            updateBackGesture()
        }

        // Called for each navigation the page starts, including window.open, which the website's
        // sign-in buttons use and which the WebView turns into a navigation of its one window.
        // Returning true cancels it. Images, scripts and other resources never pass through here.
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            if (!opensInDefaultBrowser(request.url.host, request.isForMainFrame)) return false
            openInDefaultBrowser(request.url)
            return true
        }

        // The WebView reports a page load as started, then failed if it failed, then finished. Only a load
        // of the whole page passes through onPageStarted and onPageFinished. The website changes its
        // address without a new load as the learner moves around, so most taps start none.
        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
            noConnectionState = noConnectionState.afterLoadStarted()
            // A new page starts without a lesson. The engine starts anew in it and reports the next one.
            onLessonStateChanged(isShown = false)
        }

        override fun onPageFinished(view: WebView, url: String?) {
            noConnectionState = noConnectionState.afterLoadFinished()
        }

        // Called for the page and for each image, script or other part of it that could not be loaded.
        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            val address = PageAddress(request.url.scheme, request.url.host, request.url.toString())
            noConnectionState = noConnectionState.afterLoadFailed(address, request.isForMainFrame)
        }

        // Android ended the renderer process, to free memory or because it crashed. Returning true tells
        // the WebView that the app handles it. Returning false would end the whole app.
        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            onRendererLost(view)
            return true
        }
    }

    /**
     * Passes the website's requests for a device, such as the microphone in a speaking exercise, to
     * the permission bridge ([REQ-038](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-038)).
     * Without this client the WebView refuses every such request.
     */
    private inner class DeviceRequestClient : WebChromeClient() {
        override fun onPermissionRequest(request: PermissionRequest) {
            val wantsMicrophone = PermissionRequest.RESOURCE_AUDIO_CAPTURE in request.resources
            val appHoldsMicrophonePermission = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            answerWebsite(request, answerDeviceRequest(wantsMicrophone, appHoldsMicrophonePermission))
        }

        // The website withdrew its request, e.g. because the learner left the exercise while the dialog
        // was open. The learner's later answer then has no request to go to.
        override fun onPermissionRequestCanceled(request: PermissionRequest) {
            if (request == requestWaitingForLearner) requestWaitingForLearner = null
        }
    }

    private fun answerWebsite(request: PermissionRequest, answer: DeviceAnswer) {
        when (answer) {
            DeviceAnswer.GRANT_MICROPHONE -> request.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
            DeviceAnswer.DENY -> request.deny()
            DeviceAnswer.ASK_LEARNER -> askLearner(request)
        }
    }

    private fun askLearner(request: PermissionRequest) {
        // Android shows one dialog at a time. A second request while it is open is refused, so that it
        // does not wait forever; the website asks again in its next speaking exercise.
        if (requestWaitingForLearner != null) {
            request.deny()
            return
        }
        requestWaitingForLearner = request
        microphoneDialog.launch(Manifest.permission.RECORD_AUDIO)
    }

    // The learner tapped "Reload page" on the no-connection screen. This is the only place that reloads
    // after a failed load: the app never retries by itself
    // ([REQ-044](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-044)).
    // Without a WebView, after a lost renderer process, the renderer recovery loads the page instead.
    private fun reloadFailedPage() {
        val state = noConnectionState as? NoConnectionState.Shown ?: return
        val view = webView ?: return
        if (state.isReloading) return
        noConnectionState = state.afterLoadStarted()
        view.loadUrl(state.reloadUrl)
    }

    private fun onMicrophoneHintClosed(learnerChoseSettings: Boolean) {
        showsMicrophoneHint = false
        if (learnerChoseSettings) openAppSettings()
    }

    // Android's page for this app, where Permissions, then Microphone, switches the microphone on
    // ([REQ-049](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-049)).
    // Every Android phone has it, so unlike the browser it needs no fallback.
    private fun openAppSettings() {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }

    private fun onEngineMessage(message: EngineMessage) {
        store.record(message)
        when (message) {
            EngineMessage.LessonStarted -> onLessonStateChanged(isShown = true)
            EngineMessage.LessonEnded -> onLessonStateChanged(isShown = false)
            is EngineMessage.FixTookEffect, is EngineMessage.FixFailed -> Unit
        }
    }

    // The learner saw something wrong. The mark is saved first, then the pop-up asks what it was
    // ([REQ-036](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-036)).
    // Taps that arrive before the pop-up is there are ignored, so a double tap marks once.
    // The picture is taken at the tap and named after the mark, so it is saved only once the mark is.
    private fun markProblem() {
        if (isMarking) return
        isMarking = true
        val picture = pictures?.take(window)
        store.mark { mark ->
            if (mark != null) picture?.saveFor(mark.time)
            isMarking = false
            markInQuestion = mark
            if (mark == null) tellNotSaved()
        }
    }

    private fun answerMark(mark: Mark, answer: MarkAnswer) {
        markInQuestion = null
        store.answer(mark.time, answer) { isSaved -> confirmMark(isSaved, MarkConfirmation.MARKED) }
    }

    private fun answerMarkLater() {
        markInQuestion = null
        confirmMark(isSaved = true, MarkConfirmation.MARKED)
    }

    // From the pop-up there is no undo, so the deletion is final at once.
    private fun deleteMark(mark: Mark) {
        markInQuestion = null
        store.deleteMarks(setOf(mark.time)) { isSaved ->
            if (isSaved) store.confirmDeletions()
            confirmMark(isSaved, MarkConfirmation.DELETED)
        }
    }

    private val marksActions = MarksActions(
        onOpen = { mark -> marksVisit = marksVisit?.copy(markToAnswer = mark) },
        onCancelAnswer = { marksVisit = marksVisit?.copy(markToAnswer = null) },
        onDelete = ::deleteFromList,
        onUndo = ::undoDeletions,
        onCloseUndo = { marksVisit = marksVisit?.copy(deletedMarks = emptyList()) },
        onLeave = {
            marksVisit = null
            store.confirmDeletions()
        },
    )

    private fun answerFromList(mark: Mark, answer: MarkAnswer) {
        marksVisit = marksVisit?.copy(markToAnswer = null)
        store.answer(mark.time, answer) { isSaved -> if (!isSaved) tellNotSaved() }
    }

    // Deletions one after the other are taken back together, so that the bar needs to offer only one "Undo".
    private fun deleteFromList(marks: List<Mark>) {
        store.deleteMarks(marks.map { it.time }.toSet()) { isSaved ->
            if (isSaved) marksVisit = marksVisit?.let { it.copy(deletedMarks = it.deletedMarks + marks) } else tellNotSaved()
        }
    }

    private fun undoDeletions() {
        val visit = marksVisit ?: return
        store.undoDeletion(visit.deletedMarks) { isSaved ->
            if (isSaved) marksVisit = marksVisit?.copy(deletedMarks = emptyList()) else tellNotSaved()
        }
    }

    private fun confirmMark(isSaved: Boolean, confirmation: MarkConfirmation) {
        if (isSaved) menuButtonState = menuButtonState.copy(confirmation = confirmation) else tellNotSaved()
    }

    private fun tellNotSaved() = Toast.makeText(this, R.string.problem_not_marked, Toast.LENGTH_LONG).show()

    private fun onMarkConfirmed() {
        menuButtonState = menuButtonState.copy(confirmation = null)
    }

    private val menuActions = MenuActions(
        onMark = ::markProblem,
        onOpenMarks = { marksVisit = MarksVisit() },
        onOpenFailures = ::openFailures,
        onReport = { isReportOpen = true },
        onOpenSettings = ::openSettings,
    )

    private val reportActions = ReportActions(
        onChange = { changed -> reportDraft = changed },
        onContinue = ::continueOnGitHub,
        onSubmitted = ::noteReportSubmitted,
        onLeave = { isReportOpen = false },
    )

    private fun currentReportFacts(): ReportFacts {
        val webViewVersion = WebViewCompat.getCurrentWebViewPackage(this)?.versionName ?: UNKNOWN_VERSION
        val versions = ReportVersions(BuildConfig.VERSION_NAME, Build.VERSION.RELEASE, webViewVersion)
        return ReportFacts(fixRecord, settings.skippedScreens, versions, currentTimestamp())
    }

    private fun continueOnGitHub(report: Report) {
        if (openInDefaultBrowser(Uri.parse(report.address))) reportDraft = reportDraft.afterOpened(report)
    }

    private fun noteReportSubmitted() {
        val markTimes = reportDraft.openedMarks.orEmpty().toSet()
        store.noteReported(markTimes) { isSaved -> if (!isSaved) tellNotSaved() }
        reportDraft = ReportDraft()
        isReportOpen = false
    }

    @Composable
    private fun MenuControls() {
        MenuButton(menuButtonState, menuActions, onConfirmed = ::onMarkConfirmed)
        val mark = markInQuestion ?: return
        MarkQuestionDialog(
            answers = mark.possibleAnswers,
            hidesSystemBars = menuButtonState.isLessonShown,
            onAnswer = { answer -> answerMark(mark, answer) },
            onAnswerLater = ::answerMarkLater,
            onDelete = { deleteMark(mark) },
        )
    }

    // Hides the system bars during a lesson and shows them outside one
    // ([REQ-013](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-013)).
    // While they are hidden, a swipe from the screen's edge shows them for a moment, as in a full-screen video.
    private fun onLessonStateChanged(isShown: Boolean) {
        menuButtonState = menuButtonState.copy(isLessonShown = isShown)
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (isShown) bars.hide(WindowInsetsCompat.Type.systemBars()) else bars.show(WindowInsetsCompat.Type.systemBars())
        updateBackGesture()
    }

    private fun currentBackAction(): BackAction =
        backGestureAction(currentPath, webView?.canGoBack() == true, menuButtonState.isLessonShown)

    private fun updateBackGesture() {
        backInWebsite.isEnabled = currentBackAction() != BackAction.CLOSE_APP
    }

    // The Play Store's page of the WebView the phone uses, in the Play Store app if there is one, else in the
    // browser ([REQ-048](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-048)).
    private fun openWebViewInStore() {
        val webViewPackage = WebViewCompat.getCurrentWebViewPackage(this)?.packageName ?: DEFAULT_WEBVIEW_PACKAGE
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$webViewPackage")))
        } catch (noStore: ActivityNotFoundException) {
            openInDefaultBrowser(Uri.parse("https://play.google.com/store/apps/details?id=$webViewPackage"))
        }
    }

    /** Returns whether a browser was there to open [url]. */
    private fun openInDefaultBrowser(url: Uri): Boolean {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url))
            return true
        } catch (noBrowser: ActivityNotFoundException) {
            // No app on the phone opens web pages. The learner stays on the current page and is told
            // why nothing opened and what to do.
            Toast.makeText(this, R.string.no_browser, Toast.LENGTH_LONG).show()
            return false
        }
    }
}

/** The screen of [REQ-048](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-048) inside the system bars, in the system's colours. */
@Composable
private fun UnsupportedWebViewWindow(missing: List<MissingWebViewFeature>, onOpenStore: () -> Unit) {
    val colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colorScheme) {
        Surface(modifier = Modifier.fillMaxSize()) {
            UnsupportedWebViewScreen(missing, onOpenStore, Modifier.safeDrawingPadding())
        }
    }
}

/**
 * One visit to the settings screen.
 * @property skippedScreensBefore the screens skipped at its start. The website is reloaded on leaving only if they have changed.
 * @property status what the fixes had done by then.
 */
private data class SettingsVisit(val skippedScreensBefore: Set<SkippableScreen>, val status: SettingsStatus)

/**
 * One visit to the list of marks.
 * @property deletedMarks the marks that "Undo" brings back.
 * @property markToAnswer the mark whose pop-up is open, or null.
 */
private data class MarksVisit(val deletedMarks: List<Mark> = emptyList(), val markToAnswer: Mark? = null)

/** The settings screen over the website, in the system's colours. The website beneath stays as it is. */
@Composable
private fun SettingsWindow(settings: AppSettings, status: SettingsStatus, onChange: (AppSettings) -> Unit, onLeave: () -> Unit) {
    val colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colorScheme) { SettingsScreen(settings, status, onChange, onLeave) }
}

/** The list of marks over the website, as [SettingsWindow], with the pop-up to answer one of them. */
@Composable
private fun MarksWindow(marks: List<Mark>, visit: MarksVisit, actions: MarksActions, onAnswer: (Mark, MarkAnswer) -> Unit) {
    val colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colorScheme) {
        MarksScreen(marks, visit.deletedMarks.size, actions)
        val mark = visit.markToAnswer ?: return@MaterialTheme
        MarkAnswerDialog(
            markTime = timeText(mark.time),
            answers = mark.possibleAnswers,
            onAnswer = { answer -> onAnswer(mark, answer) },
            onCancel = actions.onCancelAnswer,
        )
    }
}

/** The report over the website, as [SettingsWindow]. */
@Composable
private fun ReportWindow(draft: ReportDraft, facts: ReportFacts, actions: ReportActions) {
    val colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colorScheme) { ReportScreen(draft, facts, actions) }
}

/**
 * The WebView fills the window inside the system bars and the keyboard, in the system's colours.
 *
 * @param webView the WebView to show, or null while none is there after a lost renderer process.
 * @param noConnectionState whether the no-connection screen covers the WebView
 *   ([REQ-044](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-044)).
 * @param onReload called when the learner taps that screen's button.
 * @param showsMicrophoneHint whether to show the bar that says where to switch the microphone on
 *   ([REQ-049](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-049)).
 * @param onMicrophoneHintClosed called once the bar is gone, with whether the learner tapped its button.
 * @param menuButton drawn over the website, and only over it: not over the no-connection screen, where there is nothing to mark and no switch takes effect.
 */
@Composable
private fun WebsiteScreen(
    webView: WebView?,
    noConnectionState: NoConnectionState,
    onReload: () -> Unit,
    showsMicrophoneHint: Boolean,
    onMicrophoneHintClosed: (learnerChoseSettings: Boolean) -> Unit,
    menuButton: @Composable () -> Unit,
) {
    val colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colorScheme) {
        // The surface colours the strips behind the status and navigation bars.
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                // key: a new WebView after a lost renderer process gets a new AndroidView, which shows
                // it. Without a WebView, the window stays empty in the system's colours.
                if (webView != null) key(webView) { AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize()) }
                // Drawn after the WebView, so it covers it. The WebView stays beneath, ready for the reload.
                if (noConnectionState is NoConnectionState.Shown) {
                    NoConnectionScreen(noConnectionState, onReload)
                } else {
                    Box(modifier = Modifier.align(Alignment.TopEnd)) { menuButton() }
                }
                MicrophoneHint(showsMicrophoneHint, onMicrophoneHintClosed, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

/**
 * A bar at the bottom of the screen saying that the microphone is off, with a button to the app's page
 * in Android's settings and a close button
 * ([REQ-049](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-049)).
 * It covers the website's lowest buttons until it disappears by itself after about ten seconds or the
 * learner closes it. Thomas accepted that, so that the lesson goes on (10 November 2026).
 */
@Composable
private fun MicrophoneHint(
    isShown: Boolean,
    onClosed: (learnerChoseSettings: Boolean) -> Unit,
    modifier: Modifier,
) {
    val hostState = remember { SnackbarHostState() }
    val message = stringResource(R.string.microphone_off)
    val settingsLabel = stringResource(R.string.microphone_off_settings)
    // Runs each time isShown changes, like an async handler of a property change. showSnackbar waits
    // until the bar is gone and says why.
    LaunchedEffect(isShown) {
        if (!isShown) return@LaunchedEffect
        val result = hostState.showSnackbar(message, settingsLabel, withDismissAction = true, duration = SnackbarDuration.Long)
        onClosed(result == SnackbarResult.ActionPerformed)
    }
    SnackbarHost(hostState, modifier)
}
