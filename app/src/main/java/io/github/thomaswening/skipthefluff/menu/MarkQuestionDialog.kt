package io.github.thomaswening.skipthefluff.menu

import android.os.SystemClock
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.thomaswening.skipthefluff.R
import io.github.thomaswening.skipthefluff.store.MarkAnswer

/** The second tap of an accidental double tap on the flag lands beside the pop-up. Within this time it does not close it. */
private const val DOUBLE_TAP_MILLIS = 500L

/**
 * The pop-up after a tap on the flag. The mark is saved already, so every way out of it but "Remove mark" keeps it
 * ([REQ-036](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-036)).
 *
 * @param answers what the learner can choose, in this order.
 * @param hidesSystemBars whether a lesson is shown, in which the system bars stay hidden behind the pop-up too.
 * @param onAnswer called with the answer the learner tapped.
 * @param onSkip called when the learner closes the pop-up without an answer.
 * @param onRemove called when the learner took the mark by accident.
 */
@Composable
internal fun MarkQuestionDialog(
    answers: List<MarkAnswer>,
    hidesSystemBars: Boolean,
    onAnswer: (MarkAnswer) -> Unit,
    onSkip: () -> Unit,
    onRemove: () -> Unit,
) {
    val shownAtMillis = remember { SystemClock.elapsedRealtime() }
    AlertDialog(
        onDismissRequest = { if (SystemClock.elapsedRealtime() - shownAtMillis > DOUBLE_TAP_MILLIS) onSkip() },
        title = { Text(stringResource(R.string.mark_question)) },
        text = {
            if (hidesSystemBars) HideSystemBarsOfDialog()
            AnswerList(answers, onAnswer)
        },
        confirmButton = { TextButton(onClick = onSkip) { Text(stringResource(R.string.mark_question_skip)) } },
        dismissButton = { TextButton(onClick = onRemove) { Text(stringResource(R.string.mark_question_remove)) } },
    )
}

@Composable
private fun AnswerList(answers: List<MarkAnswer>, onAnswer: (MarkAnswer) -> Unit) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        answers.forEach { answer ->
            Box(
                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onAnswer(answer) }.heightIn(min = TOUCH_TARGET),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(stringResource(answer.label), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

// The pop-up is a window of its own. Without this, it would bring the system bars back during a lesson
// ([REQ-013](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-013)).
@Composable
private fun HideSystemBarsOfDialog() {
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window ?: return
    SideEffect {
        val bars = WindowCompat.getInsetsController(window, view)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(WindowInsetsCompat.Type.systemBars())
    }
}

private val MarkAnswer.label: Int
    get() = when (this) {
        MarkAnswer.DAILY_QUESTS -> R.string.mark_answer_daily_quests
        MarkAnswer.CHEST_REWARD -> R.string.mark_answer_chest_reward
        MarkAnswer.SCORE_PROGRESS -> R.string.mark_answer_score_progress
        MarkAnswer.UNIT_COMPLETE -> R.string.mark_answer_unit_complete
        MarkAnswer.BADGE_PROGRESS -> R.string.mark_answer_badge_progress
        MarkAnswer.LEGENDARY_OFFER -> R.string.mark_answer_legendary_offer
        MarkAnswer.FRIEND_ACHIEVEMENT -> R.string.mark_answer_friend_achievement
        MarkAnswer.STREAK -> R.string.mark_answer_streak
        MarkAnswer.LEADERBOARD -> R.string.mark_answer_leaderboard
        MarkAnswer.APP_PROMPT -> R.string.mark_answer_app_prompt
        MarkAnswer.STUCK -> R.string.mark_answer_stuck
        MarkAnswer.NEW_DISTRACTION -> R.string.mark_answer_new_distraction
        MarkAnswer.SOMETHING_ELSE -> R.string.mark_answer_something_else
    }
