package io.github.thomaswening.skipthefluff.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.thomaswening.skipthefluff.R
import io.github.thomaswening.skipthefluff.store.AppSettings
import io.github.thomaswening.skipthefluff.store.SkippableScreen

private val SPACING = 16.dp

/** Material's opacity for a control that takes no tap. */
private const val DISABLED_OPACITY = 0.38f

/**
 * The settings screen ([REQ-018](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-018)):
 * a switch for everything, one switch per screen the app can skip, and one for the flag during lessons.
 * It covers the whole window. Each switch takes effect in [settings] at once, so there is nothing to save.
 *
 * @param onChange called with the new settings on each tap.
 * @param onLeave called by the arrow in the bar and by the back gesture.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(settings: AppSettings, onChange: (AppSettings) -> Unit, onLeave: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onLeave)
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
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(innerPadding)) {
            MainSwitch(settings, onChange)
            SkippableScreen.Place.entries.forEach { place ->
                GroupTitle(place.title)
                SkippableScreen.entries.filter { it.place == place }.forEach { ScreenSwitch(it, settings, onChange) }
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
private fun ScreenSwitch(screen: SkippableScreen, settings: AppSettings, onChange: (AppSettings) -> Unit) {
    SwitchRow(
        title = screen.title,
        explanation = screen.explanation,
        isOn = screen in settings.skippedScreens,
        onSwitch = { isOn -> onChange(settings.withChoice(screen, isSkipped = isOn)) },
        isEnabled = settings.skipsDistractions,
    )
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
) {
    ListItem(
        headlineContent = { Text(stringResource(title)) },
        supportingContent = explanation?.let { { Text(stringResource(it)) } },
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
    }

private val SkippableScreen.title: Int
    get() = when (this) {
        SkippableScreen.DAILY_QUESTS -> R.string.screen_daily_quests
        SkippableScreen.CHEST_REWARD -> R.string.screen_chest_reward
        SkippableScreen.SCORE_PROGRESS -> R.string.screen_score_progress
        SkippableScreen.UNIT_COMPLETE -> R.string.screen_unit_complete
        SkippableScreen.BADGE_PROGRESS -> R.string.screen_badge_progress
        SkippableScreen.LEGENDARY_OFFER -> R.string.screen_legendary_offer
        SkippableScreen.FRIEND_ACHIEVEMENT -> R.string.screen_friend_achievement
        SkippableScreen.STREAK -> R.string.screen_streak
        SkippableScreen.LEADERBOARD -> R.string.screen_leaderboard
        SkippableScreen.APP_PROMPT -> R.string.screen_app_prompt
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
    }
