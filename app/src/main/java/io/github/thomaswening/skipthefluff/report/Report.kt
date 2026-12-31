package io.github.thomaswening.skipthefluff.report

import io.github.thomaswening.skipthefluff.store.FixRecord
import io.github.thomaswening.skipthefluff.store.Mark
import io.github.thomaswening.skipthefluff.store.MarkAnswer
import io.github.thomaswening.skipthefluff.store.ScreenStatus
import io.github.thomaswening.skipthefluff.store.SkippableScreen
import io.github.thomaswening.skipthefluff.store.Timestamp
import io.github.thomaswening.skipthefluff.store.statusOf
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The issue's title when the learner wrote no sentence. */
private const val DEFAULT_TITLE = "Problem report"

/** A title stays readable in GitHub's list of issues. The whole sentence is in the text. */
private const val MAX_TITLE_LENGTH = 80

private val DATE_AND_TIME = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", Locale.UK)

/** An HTML comment: the learner reads it while they edit the issue, and the submitted issue does not show it. */
private val NOTICE = """
    <!-- This issue is public: anyone can read it.
    No screenshot is needed. If you add one, first cover names and profile pictures, also those of friends.
    This note disappears when you submit. -->
""".trimIndent()

/**
 * A problem report as a new GitHub issue ([REQ-033](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-033)).
 * It holds what the learner wrote and what the store holds, never page content or account data.
 *
 * @property marks the marks in it.
 * @property leftOutMarkCount how many of the oldest ticked marks did not fit into the issue's address.
 */
internal data class Report(val title: String, val body: String, val marks: List<Mark>, val leftOutMarkCount: Int) {
    /** The address of GitHub's page for a new issue, filled in with this report. */
    val address: String
        get() = newIssueAddress(title, body)
}

/** What the app knows at the time [now] that belongs in a report. */
internal data class ReportFacts(
    val record: FixRecord,
    val skippedScreens: Set<SkippableScreen>,
    val versions: ReportVersions,
    val now: Timestamp,
)

/** The versions a problem can depend on. */
internal data class ReportVersions(val app: String, val android: String, val webView: String)

/** What the app's own screens call a skipped screen and an answer, so that the report says the same. */
internal class ReportNames(val screen: (SkippableScreen) -> String, val answer: (MarkAnswer) -> String)

/** The report of [draft] with as many of its ticked marks as fit, the newest first. */
internal fun reportOf(draft: ReportDraft, facts: ReportFacts, names: ReportNames): Report {
    val tickedMarks = facts.record.marks.filter(draft::isTicked).sortedByDescending { it.time }
    return (tickedMarks.size downTo 0).asSequence()
        .map { markCount -> report(draft, tickedMarks.take(markCount), leftOutMarkCount = tickedMarks.size - markCount, facts, names) }
        .first { it.marks.isEmpty() || isShortEnough(it.address) }
}

private fun report(draft: ReportDraft, marks: List<Mark>, leftOutMarkCount: Int, facts: ReportFacts, names: ReportNames): Report {
    val sentence = draft.sentence.trim()
    val sections = listOfNotNull(
        NOTICE,
        section("What I saw", listOf(sentence)).takeIf { sentence.isNotEmpty() },
        section("Marks", marks.map { markLine(it, names) }).takeIf { marks.isNotEmpty() },
        section("Versions", versionLines(facts.versions)),
        section("Screens", SkippableScreen.entries.map { "- ${names.screen(it)}: ${statusText(it, facts)}" }),
    )
    return Report(titleOf(sentence), sections.joinToString("\n\n"), marks, leftOutMarkCount)
}

private fun titleOf(sentence: String): String {
    val oneLine = sentence.replace(Regex("\\s+"), " ")
    return when {
        oneLine.isEmpty() -> DEFAULT_TITLE
        oneLine.length <= MAX_TITLE_LENGTH -> oneLine
        else -> oneLine.takeWholeCharacters(MAX_TITLE_LENGTH - 1).trimEnd() + "…"
    }
}

private fun section(heading: String, lines: List<String>): String = "### $heading\n" + lines.joinToString("\n")

private fun versionLines(versions: ReportVersions) =
    listOf("- Skip the Fluff ${versions.app}", "- Android ${versions.android}", "- WebView ${versions.webView}")

private fun markLine(mark: Mark, names: ReportNames): String {
    val answer = mark.answer?.let(names.answer) ?: "no answer"
    val skipped = mark.screensSkippedBefore.joinToString(transform = names.screen).ifEmpty { "nothing" }
    return "- ${DATE_AND_TIME.format(mark.time)}: $answer. Skipped just before: $skipped"
}

private fun statusText(screen: SkippableScreen, facts: ReportFacts): String {
    if (screen !in facts.skippedScreens) return "switched off"
    return when (val status = facts.record.statusOf(screen, facts.now)) {
        ScreenStatus.NotSkippedYet -> "not skipped yet"
        is ScreenStatus.Skipped -> "skipped ${lessonsAgo(status.lessonsSince)}"
        is ScreenStatus.PossiblyBroken -> "possibly broken: hidden ${lessonsAgo(status.lessonsSince)}, but not closed"
        is ScreenStatus.Failed -> "failed on ${DATE_AND_TIME.format(status.time)}${causeOf(screen, status, facts.record)}"
    }
}

private fun lessonsAgo(lessonCount: Int): String = when (lessonCount) {
    0 -> "after the last lesson"
    1 -> "1 lesson ago"
    else -> "$lessonCount lessons ago"
}

/** Which of the screen's fixes failed and the kind of its error, e.g. " (req-050-daily-quests, TypeError)". */
private fun causeOf(screen: SkippableScreen, failed: ScreenStatus.Failed, record: FixRecord): String =
    record.statuses.filterKeys(screen::isSkippedBy).entries
        .firstOrNull { (_, status) -> status.lastFailure?.time == failed.time }
        ?.let { (fixName, status) -> " ($fixName, ${status.lastFailure?.errorKind})" }
        .orEmpty()
