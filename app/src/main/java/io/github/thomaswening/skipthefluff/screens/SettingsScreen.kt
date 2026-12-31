package io.github.thomaswening.skipthefluff.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.thomaswening.skipthefluff.R
import io.github.thomaswening.skipthefluff.store.AppSettings
import io.github.thomaswening.skipthefluff.store.ScreenStatus
import io.github.thomaswening.skipthefluff.store.SkippableScreen
import kotlin.math.roundToInt

private val SPACING = 16.dp

/** Material's opacity for a control that takes no tap. */
private const val DISABLED_OPACITY = 0.38f

/** How far below the bar the row of a failed screen comes to rest, so that the row above it still shows. */
private val SPACE_ABOVE_FAILURE = 72.dp

/** What the settings show about the screens' fixes ([REQ-042](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-042)).
 * @property statuses each screen's status. A screen that is switched off needs none.
 * @property newFailures the screens to highlight, because the learner has not seen their failure before.
 * @property startsAtFailure whether to open at the first of them instead of at the top.
 */
internal data class SettingsStatus(
    val statuses: Map<SkippableScreen, ScreenStatus>,
    val newFailures: Set<SkippableScreen> = emptySet(),
    val startsAtFailure: Boolean = false,
)

/**
 * The settings screen ([REQ-018](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-018)):
 * a switch for everything, one switch per screen the app can skip, and one for the flag during lessons.
 * It covers the whole window. Each switch takes effect in [settings] at once, so there is nothing to save.
 *
 * @param status what to say about each screen that is switched on.
 * @param onChange called with the new settings on each tap.
 * @param onLeave called by the arrow in the bar and by the back gesture.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(
    settings: AppSettings,
    status: SettingsStatus,
    onChange: (AppSettings) -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onLeave)
    val scrollState = rememberScrollState()
    val firstFailure = SkippableScreen.entries.firstOrNull { status.startsAtFailure && it in status.newFailures }
    var firstFailureTop by remember { mutableStateOf<Int?>(null) }
    ScrollOnceTo(firstFailureTop, scrollState)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onLeave) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.settings_back)) }
                },
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Column(modifier = Modifier.verticalScroll(scrollState).padding(innerPadding)) {
            MainSwitch(settings, onChange)
            SkippableScreen.Place.entries.forEach { place ->
                GroupTitle(place.title)
                SkippableScreen.entries.filter { it.place == place }.forEach { screen ->
                    ScreenSwitch(
                        screen = screen,
                        settings = settings,
                        status = status,
                        onChange = onChange,
                        modifier = if (screen == firstFailure) Modifier.onPlaced { firstFailureTop = it.positionInParent().y.roundToInt() } else Modifier,
                    )
                }
            }
            GroupTitle(R.string.settings_during_lessons)
            SwitchRow(
                title = R.string.settings_flag,
                explanation = R.string.settings_flag_explanation,
                isOn = settings.showsFlagInLessons,
                onSwitch = { isOn -> onChange(settings.copy(showsFlagInLessons = isOn)) },
            )
        }
    }
}

/** Scrolls to [top], a position in pixels, once it is known. Later changes of the layout leave the learner where they are. */
@Composable
private fun ScrollOnceTo(top: Int?, scrollState: ScrollState) {
    val spaceAbove = with(LocalDensity.current) { SPACE_ABOVE_FAILURE.roundToPx() }
    LaunchedEffect(top != null) {
        if (top != null) scrollState.scrollTo(top - spaceAbove)
    }
}

/** The switch for everything, in a coloured box of its own, as Android's own settings show such a switch. */
@Composable
private fun MainSwitch(settings: AppSettings, onChange: (AppSettings) -> Unit) {
    SwitchRow(
        title = R.string.settings_skip_distractions,
        explanation = if (settings.skipsDistractions) null else R.string.settings_skip_distractions_off,
        isOn = settings.skipsDistractions,
        onSwitch = { isOn -> onChange(settings.copy(skipsDistractions = isOn)) },
        modifier = Modifier.padding(horizontal = SPACING).clip(MaterialTheme.shapes.extraLarge),
        containerColor = MaterialTheme.colorScheme.primaryContainer,
    )
}

/** The switch of one screen. While everything is off it shows as off and takes no tap; the learner's choice comes back with the main switch. */
@Composable
private fun ScreenSwitch(
    screen: SkippableScreen,
    settings: AppSettings,
    status: SettingsStatus,
    onChange: (AppSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isOn = screen in settings.skippedScreens
    val isNewFailure = isOn && screen in status.newFailures
    SwitchRow(
        title = screen.title,
        explanation = screen.explanation,
        isOn = isOn,
        onSwitch = { isSkipped -> onChange(settings.withChoice(screen, isSkipped)) },
        modifier = modifier,
        isEnabled = settings.skipsDistractions,
        containerColor = if (isNewFailure) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface,
        status = status.statuses[screen]?.takeIf { isOn }?.let { { StatusLine(it, isNewFailure) } },
    )
}

@Composable
private fun StatusLine(status: ScreenStatus, isNewFailure: Boolean) {
    when (status) {
        ScreenStatus.NotSkippedYet -> Text(stringResource(R.string.status_not_skipped_yet))
        is ScreenStatus.Skipped -> Text(lessonsAgo(status.lessonsSince, R.string.status_skipped_last_lesson, R.plurals.status_skipped))
        is ScreenStatus.PossiblyBroken ->
            Warning(lessonsAgo(status.lessonsSince, R.string.status_not_closed_last_lesson, R.plurals.status_not_closed))
        is ScreenStatus.Failed ->
            Warning(stringResource(if (isNewFailure) R.string.status_failed_new else R.string.status_failed, dayAndTimeText(status.time)))
    }
}

@Composable
private fun lessonsAgo(lessonCount: Int, @StringRes afterLastLesson: Int, @PluralsRes lessonsAgo: Int): String =
    if (lessonCount == 0) stringResource(afterLastLesson) else pluralStringResource(lessonsAgo, lessonCount, lessonCount)

@Composable
private fun Warning(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(
            painter = painterResource(R.drawable.ic_warning),
            contentDescription = null,
            modifier = Modifier.padding(top = 2.dp).size(16.dp),
            tint = MaterialTheme.colorScheme.error,
        )
        Text(text, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun GroupTitle(@StringRes title: Int) {
    Text(
        text = stringResource(title),
        modifier = Modifier.padding(start = SPACING, end = SPACING, top = SPACING).semantics { heading() },
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleSmall,
    )
}

/** A row that is one switch as a whole, so a tap anywhere on it switches. */
@Composable
private fun SwitchRow(
    @StringRes title: Int,
    @StringRes explanation: Int?,
    isOn: Boolean,
    onSwitch: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    status: (@Composable () -> Unit)? = null,
) {
    ListItem(
        headlineContent = { Text(stringResource(title)) },
        supportingContent = explanation?.let {
            {
                Column {
                    Text(stringResource(it))
                    status?.invoke()
                }
            }
        },
        trailingContent = { Switch(checked = isOn, onCheckedChange = null) },
        colors = ListItemDefaults.colors(containerColor = containerColor),
        modifier = modifier
            .toggleable(value = isOn, enabled = isEnabled, role = Role.Switch, onValueChange = onSwitch)
            .alpha(if (isEnabled) 1f else DISABLED_OPACITY),
    )
}

private val SkippableScreen.Place.title: Int
    get() = when (this) {
        SkippableScreen.Place.AFTER_LESSON -> R.string.settings_after_lesson
        SkippableScreen.Place.LEARNING_PATH -> R.string.settings_learning_path
        SkippableScreen.Place.DURING_LESSON -> R.string.settings_skip_during_lesson
    }

private val SkippableScreen.explanation: Int
    get() = when (this) {
        SkippableScreen.DAILY_QUESTS -> R.string.screen_daily_quests_explanation
        SkippableScreen.CHEST_REWARD -> R.string.screen_chest_reward_explanation
        SkippableScreen.SCORE_PROGRESS -> R.string.screen_score_progress_explanation
        SkippableScreen.UNIT_COMPLETE -> R.string.screen_unit_complete_explanation
        SkippableScreen.BADGE_PROGRESS -> R.string.screen_badge_progress_explanation
        SkippableScreen.LEGENDARY_OFFER -> R.string.screen_legendary_offer_explanation
        SkippableScreen.FRIEND_ACHIEVEMENT -> R.string.screen_friend_achievement_explanation
        SkippableScreen.STREAK -> R.string.screen_streak_explanation
        SkippableScreen.LEADERBOARD -> R.string.screen_leaderboard_explanation
        SkippableScreen.APP_PROMPT -> R.string.screen_app_prompt_explanation
        SkippableScreen.LISTENING_LESSON -> R.string.screen_listening_lesson_explanation
    }
