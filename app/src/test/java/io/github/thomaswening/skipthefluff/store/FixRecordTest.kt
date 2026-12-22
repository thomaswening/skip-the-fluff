package io.github.thomaswening.skipthefluff.store

import io.github.thomaswening.skipthefluff.bridge.EngineMessage
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.OffsetDateTime

/** [REQ-042](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-042) and [REQ-036](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-036). */
class FixRecordTest {
    @Test
    fun `REQ-042 each message is recorded with its time, oldest first`() {
        // Act
        val record = FixRecord()
            .afterMessage(EngineMessage.LessonStarted, NOON)
            .afterMessage(EngineMessage.LessonEnded, LATER)
            .afterMessage(EngineMessage.FixTookEffect(FIX), LATER)
            .afterMessage(EngineMessage.FixFailed(OTHER_FIX, "TypeError"), LATER)

        // Assert
        val expected = listOf(
            FixEvent.LessonStarted(NOON),
            FixEvent.LessonEnded(LATER),
            FixEvent.FixTookEffect(LATER, FIX),
            FixEvent.FixFailed(LATER, OTHER_FIX, "TypeError"),
        )
        assertEquals(expected, record.events)
    }

    @Test
    fun `REQ-042 each ended lesson counts towards the lessons since a fix took effect`() {
        // Arrange
        val record = FixRecord().afterMessage(EngineMessage.FixTookEffect(FIX), NOON)

        // Act
        val afterTwoLessons = record.afterMessage(EngineMessage.LessonEnded, LATER).afterMessage(EngineMessage.LessonEnded, LATER)

        // Assert
        assertEquals(FixEffect(NOON, lessonsSince = 2), afterTwoLessons.statuses.getValue(FIX).lastEffect)
    }

    @Test
    fun `REQ-042 a fix that takes effect again starts its lesson count anew`() {
        // Arrange
        val record = FixRecord().afterMessage(EngineMessage.FixTookEffect(FIX), NOON).afterMessage(EngineMessage.LessonEnded, NOON)

        // Act
        val afterEffect = record.afterMessage(EngineMessage.FixTookEffect(FIX), LATER)

        // Assert
        assertEquals(FixEffect(LATER, lessonsSince = 0), afterEffect.statuses.getValue(FIX).lastEffect)
    }

    @Test
    fun `REQ-042 a failure keeps the fix's last effect`() {
        // Arrange
        val record = FixRecord().afterMessage(EngineMessage.FixTookEffect(FIX), NOON)

        // Act
        val afterFailure = record.afterMessage(EngineMessage.FixFailed(FIX, "TypeError"), LATER)

        // Assert
        val expected = FixStatus(FixEffect(NOON, lessonsSince = 0), FixFailure(LATER, "TypeError"))
        assertEquals(expected, afterFailure.statuses.getValue(FIX))
    }

    @Test
    fun `REQ-042 the oldest event is dropped once the record is full`() {
        // Arrange
        val fullRecord = FixRecord(events = listOf(FixEvent.LessonStarted(NOON)) + List(MAX_EVENTS - 1) { FixEvent.LessonEnded(NOON) })

        // Act
        val record = fullRecord.afterMessage(EngineMessage.LessonStarted, LATER)

        // Assert
        assertEquals(List(MAX_EVENTS - 1) { FixEvent.LessonEnded(NOON) } + FixEvent.LessonStarted(LATER), record.events)
    }

    @Test
    fun `REQ-036 a mark holds its time and the status of the fixes at that time`() {
        // Arrange
        val record = FixRecord().afterMessage(EngineMessage.FixTookEffect(FIX), NOON)

        // Act
        val marked = record.afterMark(LATER).afterMessage(EngineMessage.LessonEnded, LATER)

        // Assert
        val statusWhenMarked = FixStatus(FixEffect(NOON, lessonsSince = 0))
        assertEquals(listOf(Mark(LATER, mapOf(FIX to statusWhenMarked))), marked.marks)
    }

    @Test
    fun `REQ-036 the oldest mark is dropped once there are too many`() {
        // Arrange
        val fullRecord = FixRecord(marks = List(MAX_MARKS) { Mark(NOON, emptyMap()) })

        // Act
        val record = fullRecord.afterMark(LATER)

        // Assert
        assertEquals(List(MAX_MARKS - 1) { Mark(NOON, emptyMap()) } + Mark(LATER, emptyMap()), record.marks)
    }

    private companion object {
        const val FIX = "req-050-daily-quests"
        const val OTHER_FIX = "req-005-app-prompt"
        val NOON: OffsetDateTime = OffsetDateTime.parse("2026-12-22T12:00:00+01:00")
        val LATER: OffsetDateTime = OffsetDateTime.parse("2026-12-22T12:05:00+01:00")
    }
}
