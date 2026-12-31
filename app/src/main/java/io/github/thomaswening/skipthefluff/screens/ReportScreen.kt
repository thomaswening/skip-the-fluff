package io.github.thomaswening.skipthefluff.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.thomaswening.skipthefluff.R
import io.github.thomaswening.skipthefluff.report.Report
import io.github.thomaswening.skipthefluff.report.ReportDraft
import io.github.thomaswening.skipthefluff.report.ReportFacts
import io.github.thomaswening.skipthefluff.report.ReportNames
import io.github.thomaswening.skipthefluff.report.reportOf
import io.github.thomaswening.skipthefluff.store.Mark
import kotlinx.coroutines.delay

private val SPACING = 16.dp

/** The browser covers the app by then, so the question is there when the learner returns and does not flash up before they leave. */
private const val QUESTION_DELAY_MILLIS = 1_000L

/**
 * What the learner does with the report.
 * @property onChange the learner writes, ticks a mark, or says that they did not submit the report.
 * @property onContinue the learner wants to see the report on GitHub.
 * @property onSubmitted the learner says that they submitted it there.
 * @property onLeave the arrow in the bar or the back gesture. What they wrote stays.
 */
internal class ReportActions(
    val onChange: (ReportDraft) -> Unit,
    val onContinue: (Report) -> Unit,
    val onSubmitted: () -> Unit,
    val onLeave: () -> Unit,
)

/**
 * The screen on which the learner writes a problem report, reads all of it and takes it to GitHub
 * ([REQ-033](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-033)).
 * It covers the whole window.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReportScreen(draft: ReportDraft, facts: ReportFacts, actions: ReportActions, modifier: Modifier = Modifier) {
    BackHandler(onBack = actions.onLeave)
    val marks = facts.record.marks
    val report = reportOf(draft, facts, reportNames())
    var wasRefused by remember { mutableStateOf(false) }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.report_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onLeave) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.settings_back)) }
                },
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
            )
        },
        bottomBar = {
            ContinueButton(onClick = {
                wasRefused = !draft.saysSomething(marks)
                if (!wasRefused) actions.onContinue(report)
            })
        },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).verticalScroll(rememberScrollState()).padding(bottom = SPACING)) {
            PublicNotice()
            SentenceField(draft, isRefused = wasRefused && !draft.saysSomething(marks), actions.onChange)
            if (marks.isNotEmpty()) MarkChoices(marks, draft, report.leftOutMarkCount, actions.onChange)
            OtherContents(report)
        }
    }
    if (draft.openedMarks != null) {
        SubmittedQuestion(onSubmitted = actions.onSubmitted, onNotSubmitted = { actions.onChange(draft.afterNotSubmitted()) })
    }
}

@Composable
private fun reportNames(): ReportNames {
    val resources = LocalContext.current.resources
    return ReportNames(screen = { resources.getString(it.title) }, answer = { resources.getString(it.label) })
}

@Composable
private fun ContinueButton(onClick: () -> Unit) {
    Surface {
        Button(
            onClick = onClick,
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(horizontal = SPACING, vertical = 8.dp)
                .fillMaxWidth(),
        ) {
            Text(stringResource(R.string.report_continue))
        }
    }
}

/** First on the screen, so that the learner knows it before they write anything. */
@Composable
private fun PublicNotice() {
    Surface(
        modifier = Modifier.padding(horizontal = SPACING).fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_info), contentDescription = null)
            Column {
                Text(stringResource(R.string.report_public), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.report_public_explanation), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun SentenceField(draft: ReportDraft, isRefused: Boolean, onChange: (ReportDraft) -> Unit) {
    OutlinedTextField(
        value = draft.sentence,
        onValueChange = { typed -> onChange(draft.withSentence(typed)) },
        modifier = Modifier.padding(start = SPACING, end = SPACING, top = SPACING).fillMaxWidth(),
        label = { Text(stringResource(R.string.report_sentence)) },
        placeholder = { Text(stringResource(R.string.report_sentence_example)) },
        supportingText = { Text(stringResource(if (isRefused) R.string.report_says_nothing else R.string.report_sentence_hint)) },
        isError = isRefused,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        minLines = 2,
    )
}

@Composable
private fun MarkChoices(marks: List<Mark>, draft: ReportDraft, leftOutMarkCount: Int, onChange: (ReportDraft) -> Unit) {
    SectionTitle(stringResource(R.string.report_marks))
    if (leftOutMarkCount > 0) {
        Text(
            text = pluralStringResource(R.plurals.report_marks_left_out, leftOutMarkCount, leftOutMarkCount),
            modifier = Modifier.padding(horizontal = SPACING),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    marks.asReversed().forEach { mark ->
        MarkChoice(mark, draft.isTicked(mark), onTick = { isTicked -> onChange(draft.withTick(mark, isTicked)) })
    }
}

/** A row that is one checkbox as a whole, so a tap anywhere on it ticks the mark. */
@Composable
private fun MarkChoice(mark: Mark, isTicked: Boolean, onTick: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text("${dayText(mark.time.toLocalDate())}, ${timeText(mark.time)}") },
        supportingContent = {
            Column {
                Text(stringResource(mark.answer?.label ?: R.string.report_mark_no_answer))
                mark.reportedAt?.let { Text(reportedText(it)) }
            }
        },
        leadingContent = { Checkbox(checked = isTicked, onCheckedChange = null) },
        modifier = Modifier.toggleable(value = isTicked, role = Role.Checkbox, onValueChange = onTick),
    )
}

@Composable
private fun OtherContents(report: Report) {
    var showsText by remember { mutableStateOf(false) }
    SectionTitle(stringResource(R.string.report_other_contents))
    Column(modifier = Modifier.padding(horizontal = SPACING)) {
        Text(stringResource(R.string.report_other_contents_explanation), style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = { showsText = !showsText }) {
            Text(stringResource(if (showsText) R.string.report_hide_text else R.string.report_show_text))
        }
        if (showsText) ReportText(report)
    }
}

@Composable
private fun ReportText(report: Report) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.small) {
        Text(
            text = "${report.title}\n\n${report.body}",
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = SPACING, end = SPACING, top = SPACING, bottom = 4.dp).semantics { heading() },
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleSmall,
    )
}

/** Closing it without an answer means "Not yet", which loses nothing. */
@Composable
private fun SubmittedQuestion(onSubmitted: () -> Unit, onNotSubmitted: () -> Unit) {
    var isShown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(QUESTION_DELAY_MILLIS)
        isShown = true
    }
    if (!isShown) return
    AlertDialog(
        onDismissRequest = onNotSubmitted,
        title = { Text(stringResource(R.string.report_submitted_question)) },
        text = { Text(stringResource(R.string.report_submitted_explanation)) },
        confirmButton = { TextButton(onClick = onSubmitted) { Text(stringResource(R.string.report_submitted)) } },
        dismissButton = { TextButton(onClick = onNotSubmitted) { Text(stringResource(R.string.report_not_submitted)) } },
    )
}
