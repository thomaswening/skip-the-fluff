package io.github.thomaswening.skipthefluff.report

import io.github.thomaswening.skipthefluff.store.Mark
import io.github.thomaswening.skipthefluff.store.Timestamp
import kotlinx.serialization.Serializable

/** Room for a long sentence. */
internal const val MAX_SENTENCE_LENGTH = 300

/**
 * How long the sentence may be inside an address, where a Chinese character takes nine. With this limit, the sentence
 * and every screen's status always fit into one issue address.
 */
private const val MAX_ENCODED_SENTENCE_LENGTH = 1_000

/**
 * The report the learner is writing ([REQ-033](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-033)).
 * It is kept apart from the store: what the learner types never enters the record of the fixes.
 *
 * @property sentence what the learner saw, in their own words.
 * @property tickChanges the marks the learner ticked or unticked themselves, by the mark's time.
 * @property openedMarks the times of the marks in the report that was last opened on GitHub, until the learner says
 *   whether they submitted it; null if there is nothing to ask.
 */
@Serializable
internal data class ReportDraft(
    val sentence: String = "",
    val tickChanges: Map<Timestamp, Boolean> = emptyMap(),
    val openedMarks: List<Timestamp>? = null,
) {
    /** Whether [mark] goes into the report. A mark that was in an earlier one does so only if the learner ticks it. */
    fun isTicked(mark: Mark): Boolean = tickChanges[mark.time] ?: (mark.reportedAt == null)

    /** Whether the report would say something about a problem, given the learner's [marks]. */
    fun saysSomething(marks: List<Mark>): Boolean = sentence.isNotBlank() || marks.any(::isTicked)

    /** The draft with what the learner has [typed], cut if it is longer than a report can take. */
    fun withSentence(typed: String): ReportDraft {
        val sentence = (minOf(typed.length, MAX_SENTENCE_LENGTH) downTo 0).asSequence()
            .map(typed::takeWholeCharacters)
            .first { percentEncoded(it).length <= MAX_ENCODED_SENTENCE_LENGTH }
        return copy(sentence = sentence)
    }

    fun withTick(mark: Mark, isTicked: Boolean): ReportDraft = copy(tickChanges = tickChanges + (mark.time to isTicked))

    /** The draft once [report] has been opened on GitHub. The app cannot see whether the learner submits it there. */
    fun afterOpened(report: Report): ReportDraft = copy(openedMarks = report.marks.map { it.time })

    /** The draft once the learner has said that they did not submit it: all they wrote and ticked stays. */
    fun afterNotSubmitted(): ReportDraft = copy(openedMarks = null)
}

/** At most the first [length] characters, without half of an emoji at the end. */
internal fun String.takeWholeCharacters(length: Int): String = take(length).let { if (it.lastOrNull()?.isHighSurrogate() == true) it.dropLast(1) else it }
