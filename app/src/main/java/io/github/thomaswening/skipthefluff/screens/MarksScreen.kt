package io.github.thomaswening.skipthefluff.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.thomaswening.skipthefluff.R
import io.github.thomaswening.skipthefluff.store.Mark

/**
 * What the learner does with the marks.
 * @property onOpen the learner taps a mark to add its answer or change it.
 * @property onCancelAnswer the learner closes that mark's pop-up without a new answer.
 * @property onDelete the learner deletes these marks, which [onUndo] can still take back.
 * @property onUndo the learner takes the deletions back.
 * @property onCloseUndo the learner closes the message that offers this.
 * @property onLeave the arrow in the bar or the back gesture.
 */
internal class MarksActions(
    val onOpen: (Mark) -> Unit,
    val onCancelAnswer: () -> Unit,
    val onDelete: (List<Mark>) -> Unit,
    val onUndo: () -> Unit,
    val onCloseUndo: () -> Unit,
    val onLeave: () -> Unit,
)

/**
 * The list of the marks, the newest first ([REQ-036](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-036)).
 * It covers the whole window.
 *
 * @param marks oldest first, as the record keeps them.
 * @param deletedCount how many deletions can be taken back now.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MarksScreen(marks: List<Mark>, deletedCount: Int, actions: MarksActions, modifier: Modifier = Modifier) {
    BackHandler(onBack = actions.onLeave)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.marks_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onLeave) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.settings_back)) }
                },
                actions = {
                    if (marks.isNotEmpty()) TextButton(onClick = { actions.onDelete(marks) }) { Text(stringResource(R.string.marks_delete_all)) }
                },
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
            )
        },
        snackbarHost = { if (deletedCount > 0) UndoBar(deletedCount, actions) },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        if (marks.isEmpty()) NoMarks(Modifier.padding(innerPadding)) else MarkList(marks, actions, innerPadding)
    }
}

@Composable
private fun MarkList(marks: List<Mark>, actions: MarksActions, contentPadding: PaddingValues) {
    LazyColumn(contentPadding = contentPadding) {
        marks.asReversed().groupBy { it.time.toLocalDate() }.forEach { (date, marksOfDay) ->
            item(key = date.toString()) { DayHeading(dayText(date)) }
            items(marksOfDay, key = { it.time.toString() }) { mark -> MarkRow(mark, actions) }
        }
    }
}

@Composable
private fun DayHeading(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).semantics { heading() },
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleSmall,
    )
}

@Composable
private fun MarkRow(mark: Mark, actions: MarksActions) {
    val time = timeText(mark.time)
    ListItem(
        headlineContent = { Text(momentText(mark, time)) },
        supportingContent = {
            Column {
                AnswerLine(mark)
                mark.reportedAt?.let { Text(reportedText(it)) }
            }
        },
        trailingContent = {
            IconButton(onClick = { actions.onDelete(listOf(mark)) }) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.marks_delete_one, time))
            }
        },
        modifier = Modifier.clickable(role = Role.Button) { actions.onOpen(mark) },
    )
}

@Composable
private fun AnswerLine(mark: Mark) {
    if (mark.answer == null) {
        Text(stringResource(R.string.marks_add_answer), color = MaterialTheme.colorScheme.primary)
    } else {
        Text(stringResource(mark.answer.label))
    }
}

/** The time and what was skipped just before it, e.g. "16:20, just after the chest and the Legendary offer". */
@Composable
private fun momentText(mark: Mark, time: String): String {
    val names = mark.screensSkippedBefore.map { stringResource(it.nameInSentence) }
    return when (names.size) {
        0 -> stringResource(R.string.marks_after_nothing, time)
        1 -> stringResource(R.string.marks_after, time, names.single())
        else -> stringResource(R.string.marks_after_several, time, names.dropLast(1).joinToString(), names.last())
    }
}

@Composable
private fun NoMarks(modifier: Modifier) {
    Box(modifier = modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.TopCenter) {
        Text(stringResource(R.string.marks_none), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

/** Stays until the learner closes it or leaves the list, so there is no hurry to take a deletion back. */
@Composable
private fun UndoBar(deletedCount: Int, actions: MarksActions) {
    Snackbar(
        modifier = Modifier.padding(12.dp).semantics { liveRegion = LiveRegionMode.Polite },
        action = {
            TextButton(onClick = actions.onUndo) { Text(stringResource(R.string.marks_undo), color = SnackbarDefaults.actionColor) }
        },
        dismissAction = {
            IconButton(onClick = actions.onCloseUndo) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.marks_close_undo)) }
        },
    ) {
        Text(pluralStringResource(R.plurals.marks_deleted, deletedCount, deletedCount))
    }
}
