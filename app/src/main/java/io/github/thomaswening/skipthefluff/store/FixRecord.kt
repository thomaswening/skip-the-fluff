package io.github.thomaswening.skipthefluff.store

import io.github.thomaswening.skipthefluff.bridge.EngineMessage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Period

/** The newest events the record keeps, about three weeks at a hundred a day. Older ones are dropped. */
internal const val MAX_EVENTS = 2_000

/** The newest marks the record keeps. Each holds the status of every fix, so there are fewer of them. */
internal const val MAX_MARKS = 100

/** How long before a mark a screen was skipped "just before it". The counting rule in docs/manual-verification.md uses the same span. */
private val RECENT = Duration.ofMinutes(2)

/** How long a mark stays after its report, so that the learner can still report it again. */
private val REPORTED_MARK_LIFETIME = Period.ofDays(7)

/**
 * What the fixes did and what the learner marked, on this phone only
 * ([REQ-042](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-042),
 * [REQ-036](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-036)).
 * It holds times, names of fixes and names of error types, never page content or account data.
 *
 * @property events the engine's messages, oldest first, at most [MAX_EVENTS].
 * @property statuses each fix that has taken effect or failed, by name. Kept apart from [events], so that a
 *   rare fix keeps its status after its event was dropped.
 * @property marks the moments the learner marked, oldest first, at most [MAX_MARKS].
 */
@Serializable
internal data class FixRecord(
    val events: List<FixEvent> = emptyList(),
    val statuses: Map<String, FixStatus> = emptyMap(),
    val marks: List<Mark> = emptyList(),
) {
    /**
     * The record once the engine has sent [message] at [time].
     *
     * @param isSwitchedOn whether the fix of a name is switched on. A lesson says nothing about a fix that was off, so it
     *   does not count towards that fix's lessons without effect.
     */
    fun afterMessage(message: EngineMessage, time: Timestamp, isSwitchedOn: (fixName: String) -> Boolean = { true }): FixRecord = when (message) {
        EngineMessage.LessonStarted -> withEvent(FixEvent.LessonStarted(time))
        EngineMessage.LessonEnded -> withEvent(FixEvent.LessonEnded(time))
            .copy(statuses = statuses.mapValues { (fixName, status) -> if (isSwitchedOn(fixName)) status.afterLesson() else status })
        is EngineMessage.FixTookEffect -> withEvent(FixEvent.FixTookEffect(time, message.fixName))
            .withStatus(message.fixName) { it.copy(lastEffect = FixEffect(time, lessonsSince = 0)) }
        is EngineMessage.FixFailed -> withEvent(FixEvent.FixFailed(time, message.fixName, message.errorKind))
            .withStatus(message.fixName) { it.afterFailure(time, message.errorKind) }
    }

    /**
     * The record once the learner has marked the moment [time]. The new mark is its last. A mark is known by its time, so
     * if another one has that second already, this one gets the next free second.
     */
    fun afterMark(time: Timestamp): FixRecord {
        val takenTimes = marks.map { it.time }.toSet()
        val freeTime = generateSequence(time) { it.plusSeconds(1) }.first { it !in takenTimes }
        return copy(marks = (marks + Mark(freeTime, statuses)).takeLast(MAX_MARKS))
    }

    /** The record once the learner has said what was wrong at the mark taken at [markTime]. */
    fun afterAnswer(markTime: Timestamp, answer: MarkAnswer): FixRecord =
        copy(marks = marks.map { if (it.time == markTime) it.copy(answer = answer) else it })

    /** The record without the marks taken at [markTimes]. What the fixes did stays. */
    fun afterDeletion(markTimes: Set<Timestamp>): FixRecord = copy(marks = marks.filterNot { it.time in markTimes })

    /** The record once the learner has taken back the deletion of [deletedMarks]: they are where they were. */
    fun afterUndo(deletedMarks: List<Mark>): FixRecord =
        copy(marks = (marks + deletedMarks).distinctBy { it.time }.sortedBy { it.time }.takeLast(MAX_MARKS))

    /** The record once the learner has said at [time] that they submitted a report with the marks taken at [markTimes]. */
    fun afterReport(markTimes: Set<Timestamp>, time: Timestamp): FixRecord =
        copy(marks = marks.map { if (it.time in markTimes) it.copy(reportedAt = time) else it })

    /** The record at the time [now], without the marks that were reported a week ago or earlier. */
    fun withoutOldReports(now: Timestamp): FixRecord =
        copy(marks = marks.filter { it.reportedAt == null || it.reportedAt.plus(REPORTED_MARK_LIFETIME) > now })

    /** The record once the learner has seen on the settings screen which fixes have failed. */
    fun afterFailuresSeen(): FixRecord =
        copy(statuses = statuses.mapValues { (_, status) -> status.copy(lastFailure = status.lastFailure?.copy(isSeen = true)) })

    private fun withEvent(event: FixEvent) = copy(events = (events + event).takeLast(MAX_EVENTS))

    private fun withStatus(fixName: String, change: (FixStatus) -> FixStatus) =
        copy(statuses = statuses + (fixName to change(statuses[fixName] ?: FixStatus())))
}

/** One message of the fix engine and when it arrived. */
@Serializable
internal sealed interface FixEvent {
    val time: Timestamp

    @Serializable
    @SerialName("lessonStarted")
    data class LessonStarted(override val time: Timestamp) : FixEvent

    @Serializable
    @SerialName("lessonEnded")
    data class LessonEnded(override val time: Timestamp) : FixEvent

    @Serializable
    @SerialName("fixTookEffect")
    data class FixTookEffect(override val time: Timestamp, val fix: String) : FixEvent

    @Serializable
    @SerialName("fixFailed")
    data class FixFailed(override val time: Timestamp, val fix: String, val errorKind: String) : FixEvent
}

/** When a fix last took effect and last failed; null for what has not happened since the record began. */
@Serializable
internal data class FixStatus(val lastEffect: FixEffect? = null, val lastFailure: FixFailure? = null) {
    fun afterLesson(): FixStatus = copy(lastEffect = lastEffect?.let { it.copy(lessonsSince = it.lessonsSince + 1) })

    /**
     * The status once the fix has failed at [time]. A broken fix fails anew on every page load. The learner is told
     * again only if it has worked since they saw the failure.
     */
    fun afterFailure(time: Timestamp, errorKind: String): FixStatus {
        val hasWorkedSince = lastFailure != null && lastEffect != null && lastEffect.time > lastFailure.time
        return copy(lastFailure = FixFailure(time, errorKind, isSeen = lastFailure?.isSeen == true && !hasWorkedSince))
    }
}

/** @property lessonsSince the lessons that ended after the fix took effect while it was switched on, those the learner quit included. */
@Serializable
internal data class FixEffect(val time: Timestamp, val lessonsSince: Int)

/**
 * @property errorKind the name of the error's type, e.g. `SyntaxError`, never its message.
 * @property isSeen whether the learner has followed the menu's notice about it to the settings screen.
 */
@Serializable
internal data class FixFailure(val time: Timestamp, val errorKind: String, val isSeen: Boolean = false)

/**
 * A moment at which the learner saw something wrong, with the status of the fixes at that time.
 * @property answer what the learner said was wrong, or null if they did not say.
 * @property reportedAt when the learner said that they had submitted a report with this mark, or null.
 */
@Serializable
internal data class Mark(
    val time: Timestamp,
    val statuses: Map<String, FixStatus>,
    val answer: MarkAnswer? = null,
    val reportedAt: Timestamp? = null,
) {
    /** Whether the mark still needs something from the learner. */
    val isWaiting: Boolean
        get() = answer == null && reportedAt == null

    /** The screens skipped within the two minutes before the mark, in the order they were skipped. */
    val screensSkippedBefore: List<SkippableScreen>
        get() = statuses.entries
            .mapNotNull { (fixName, status) -> status.lastEffect?.let { fixName to it.time } }
            .filter { (_, effectTime) -> Duration.between(effectTime, time) <= RECENT }
            .sortedBy { (_, effectTime) -> effectTime }
            .mapNotNull { (fixName, _) -> SkippableScreen.entries.find { it.isSkippedBy(fixName) } }
            .distinct()

    /** Every answer the learner can give, the screens skipped just before the mark first. */
    val possibleAnswers: List<MarkAnswer>
        get() = MarkAnswer.entries.sortedByDescending { it.screen in screensSkippedBefore }
}
