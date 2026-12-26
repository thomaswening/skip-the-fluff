package io.github.thomaswening.skipthefluff.store

import io.github.thomaswening.skipthefluff.bridge.EngineMessage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Duration

/** The newest events the record keeps, about three weeks at a hundred a day. Older ones are dropped. */
internal const val MAX_EVENTS = 2_000

/** The newest marks the record keeps. Each holds the status of every fix, so there are fewer of them. */
internal const val MAX_MARKS = 100

/** How long after a fix acted its screen is offered first. The counting rule in docs/manual-verification.md uses the same span. */
private val RECENT = Duration.ofMinutes(2)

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
            .withStatus(message.fixName) { it.copy(lastFailure = FixFailure(time, message.errorKind)) }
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

    /** The record without the mark taken at [markTime], which the learner took by accident. */
    fun afterRemoval(markTime: Timestamp): FixRecord = copy(marks = marks.filterNot { it.time == markTime })

    /** Every answer the learner can give at [time], the screens whose fixes just took effect first. */
    fun answersAt(time: Timestamp): List<MarkAnswer> {
        val recentFixes = events.filterIsInstance<FixEvent.FixTookEffect>()
            .filter { Duration.between(it.time, time) <= RECENT }
            .map { it.fix }
        return MarkAnswer.entries.sortedByDescending { answer -> recentFixes.any(answer::isScreenOf) }
    }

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
}

/** @property lessonsSince the lessons that ended after the fix took effect while it was switched on, those the learner quit included. */
@Serializable
internal data class FixEffect(val time: Timestamp, val lessonsSince: Int)

/** @property errorKind the name of the error's type, e.g. `SyntaxError`, never its message. */
@Serializable
internal data class FixFailure(val time: Timestamp, val errorKind: String)

/**
 * A moment at which the learner saw something wrong, with the status of the fixes at that time.
 * @property answer what the learner said was wrong, or null if they did not say.
 */
@Serializable
internal data class Mark(val time: Timestamp, val statuses: Map<String, FixStatus>, val answer: MarkAnswer? = null)
