package io.github.thomaswening.skipthefluff.menu

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.thomaswening.skipthefluff.R
import kotlinx.coroutines.delay

/** How long the button says that a mark was taken. Long enough to be noticed, short enough not to linger over an exercise. */
private const val CONFIRMATION_MILLIS = 1_500L

/** Android's smallest comfortable touch target. The button drawn inside it is smaller. */
internal val TOUCH_TARGET = 48.dp

/**
 * Where the button sits and how it looks, measured on the reference device's screenshots.
 * In a lesson it sits right below the header with the close control and the hearts, where the exercise's title is.
 * Outside one it sits right below the learning path's unit banner, beside the path.
 */
private enum class ButtonLook(val distanceFromTop: Dp, val diameter: Dp, val iconSize: Dp, val opacity: Float) {
    IN_LESSON(distanceFromTop = 60.dp, diameter = 28.dp, iconSize = 16.dp, opacity = 0.45f),
    OUTSIDE_LESSON(distanceFromTop = 160.dp, diameter = 36.dp, iconSize = 20.dp, opacity = 0.85f),
}

/**
 * What the menu button shows.
 * @property isLessonShown whether a lesson is on screen.
 * @property showsFlagInLessons whether the learner wants the button during a lesson.
 * @property isEverythingOff whether the learner has switched off all fixes at once, which the menu then says.
 * @property confirmation what the button says was just done, or null. It takes no tap while it says so.
 */
internal data class MenuButtonState(
    val isLessonShown: Boolean = false,
    val showsFlagInLessons: Boolean = true,
    val isEverythingOff: Boolean = false,
    val confirmation: MarkConfirmation? = null,
) {
    /** Which button to draw now. */
    val kind: MenuButtonKind
        get() = when {
            confirmation != null -> MenuButtonKind.Confirmation(confirmation)
            !isLessonShown -> MenuButtonKind.Menu
            showsFlagInLessons -> MenuButtonKind.Flag
            else -> MenuButtonKind.Hidden
        }
}

/** What the button over the website is at the moment. */
internal sealed interface MenuButtonKind {
    /** Outside a lesson: opens the menu. */
    data object Menu : MenuButtonKind

    /** In a lesson: marks a problem. */
    data object Flag : MenuButtonKind

    /** In a lesson, when the learner does not want the flag. */
    data object Hidden : MenuButtonKind

    /** For a moment after a mark, in place of the button: says what was done. */
    data class Confirmation(val confirmation: MarkConfirmation) : MenuButtonKind
}

/** What the button confirms once the pop-up is closed: the mark is kept, or it is gone. */
internal enum class MarkConfirmation(val text: Int) {
    MARKED(R.string.problem_marked),
    REMOVED(R.string.mark_removed),
}

/**
 * The button over the website ([REQ-035](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-035)).
 * Outside a lesson it opens the menu. In a lesson, one tap marks a problem
 * ([REQ-036](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-036)).
 *
 * @param onMark called when the learner marks a problem, with the flag or from the menu.
 * @param onOpenSettings called when the learner chooses the settings in the menu.
 * @param onConfirmed called once the confirmation has been shown long enough.
 */
@Composable
internal fun MenuButton(
    state: MenuButtonState,
    onMark: () -> Unit,
    onOpenSettings: () -> Unit,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = if (state.isLessonShown) ButtonLook.IN_LESSON else ButtonLook.OUTSIDE_LESSON
    Box(modifier = modifier.padding(top = look.distanceFromTop).heightIn(min = TOUCH_TARGET), contentAlignment = Alignment.CenterEnd) {
        when (val kind = state.kind) {
            MenuButtonKind.Menu -> ButtonWithMenu(look, state.isEverythingOff, onMark, onOpenSettings)
            MenuButtonKind.Flag -> RoundButton(look, R.drawable.ic_mark_problem, R.string.mark_problem, onMark)
            MenuButtonKind.Hidden -> Unit
            is MenuButtonKind.Confirmation -> ConfirmationLabel(kind.confirmation, onConfirmed)
        }
    }
}

@Composable
private fun ButtonWithMenu(look: ButtonLook, isEverythingOff: Boolean, onMark: () -> Unit, onOpenSettings: () -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    fun closeThen(action: () -> Unit) {
        isOpen = false
        action()
    }
    Box {
        RoundButton(look, R.drawable.ic_menu, R.string.menu_open, onClick = { isOpen = true })
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            if (isEverythingOff) {
                MenuEntry(R.string.menu_all_fixes_off, R.drawable.ic_info, onClick = { closeThen(onOpenSettings) })
                HorizontalDivider()
            }
            MenuEntry(R.string.mark_problem, R.drawable.ic_mark_problem, onClick = { closeThen(onMark) })
            MenuEntry(R.string.menu_settings, R.drawable.ic_settings, onClick = { closeThen(onOpenSettings) })
        }
    }
}

@Composable
private fun MenuEntry(@StringRes text: Int, @DrawableRes icon: Int, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(text)) },
        onClick = onClick,
        leadingIcon = { Icon(painterResource(icon), contentDescription = null) },
    )
}

@Composable
private fun RoundButton(look: ButtonLook, @DrawableRes icon: Int, @StringRes description: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(TOUCH_TARGET)) {
        Box(
            // The website has its own light and dark mode, which need not match the phone's. The outline keeps the
            // button visible on either.
            modifier = Modifier
                .alpha(look.opacity)
                .size(look.diameter)
                .background(MaterialTheme.colorScheme.inverseSurface, CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.inverseOnSurface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = stringResource(description),
                modifier = Modifier.size(look.iconSize),
                tint = MaterialTheme.colorScheme.inverseOnSurface,
            )
        }
    }
}

@Composable
private fun ConfirmationLabel(confirmation: MarkConfirmation, onConfirmed: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(CONFIRMATION_MILLIS)
        onConfirmed()
    }
    Row(
        modifier = Modifier
            .padding(end = 6.dp)
            .background(MaterialTheme.colorScheme.inverseSurface, CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_mark_problem),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.inverseOnSurface,
        )
        Text(stringResource(confirmation.text), color = MaterialTheme.colorScheme.inverseOnSurface, style = MaterialTheme.typography.labelLarge)
    }
}
