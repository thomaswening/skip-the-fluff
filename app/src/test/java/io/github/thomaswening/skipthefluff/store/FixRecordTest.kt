package io.github.thomaswening.skipthefluff.store

import io.github.thomaswening.skipthefluff.bridge.EngineMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
    fun `REQ-042 a lesson does not count towards a fix that is switched off`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixTookEffect(FIX), NOON)
            .afterMessage(EngineMessage.FixTookEffect(OTHER_FIX), NOON)

        // Act
        val afterLesson = record.afterMessage(EngineMessage.LessonEnded, LATER, isSwitchedOn = { it != FIX })

        // Assert
        val lessonsSince = afterLesson.statuses.mapValues { (_, status) -> status.lastEffect?.lessonsSince }
        assertEquals(mapOf(FIX to 0, OTHER_FIX to 1), lessonsSince)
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
    fun `REQ-036 a mark in the same second as others gets the next free second`() {
        // Arrange
        val record = FixRecord().afterMark(NOON).afterMark(NOON.plusSeconds(1))

        // Act
        val marked = record.afterMark(NOON)

        // Assert
        assertEquals(listOf(NOON, NOON.plusSeconds(1), NOON.plusSeconds(2)), marked.marks.map { it.time })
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

    @Test
    fun `REQ-036 an answer is added to its own mark only`() {
        // Arrange
        val record = FixRecord().afterMark(NOON).afterMark(LATER)

        // Act
        val answered = record.afterAnswer(LATER, MarkAnswer.DAILY_QUESTS)

        // Assert
        assertEquals(listOf(Mark(NOON, emptyMap()), Mark(LATER, emptyMap(), MarkAnswer.DAILY_QUESTS)), answered.marks)
    }

    @Test
    fun `REQ-036 a deleted mark goes and the others stay`() {
        // Arrange
        val record = FixRecord().afterMark(NOON).afterMark(LATER)

        // Act
        val afterDeletion = record.afterDeletion(setOf(LATER))

        // Assert
        assertEquals(listOf(Mark(NOON, emptyMap())), afterDeletion.marks)
    }

    @Test
    fun `REQ-036 deleting a mark keeps the record of the fixes`() {
        // Arrange
        val record = FixRecord().afterMessage(EngineMessage.FixTookEffect(FIX), NOON).afterMark(NOON)

        // Act
        val afterDeletion = record.afterDeletion(setOf(NOON))

        // Assert
        assertEquals(record.copy(marks = emptyList()), afterDeletion)
    }

    @Test
    fun `REQ-036 undo brings a deleted mark back to its place with its answer`() {
        // Arrange
        val record = FixRecord().afterMark(NOON).afterAnswer(NOON, MarkAnswer.STUCK).afterMark(LATER)

        // Act
        val afterUndo = record.afterDeletion(setOf(NOON)).afterUndo(record.marks.take(1))

        // Assert
        assertEquals(record, afterUndo)
    }

    @Test
    fun `REQ-036 a mark names the screens skipped in the two minutes before it, in their order`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixTookEffect("req-007-streak-screen"), NOON)
            .afterMessage(EngineMessage.FixTookEffect("req-056-unit-complete"), NOON.plusSeconds(1))
            .afterMessage(EngineMessage.FixTookEffect("req-056-unit-complete-continue"), NOON.plusSeconds(1))
            .afterMessage(EngineMessage.FixTookEffect("req-050-daily-quests"), NOON.plusSeconds(2))

        // Act
        val mark = record.afterMark(NOON.plusSeconds(121)).marks.single()

        // Assert
        assertEquals(listOf(SkippableScreen.UNIT_COMPLETE, SkippableScreen.DAILY_QUESTS), mark.screensSkippedBefore)
    }

    @Test
    fun `REQ-036 the screen skipped just before a mark is offered first as its answer`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixTookEffect("req-007-streak-screen"), NOON)
            .afterMessage(EngineMessage.FixTookEffect("req-056-unit-complete"), LATER)

        // Act
        val mark = record.afterMark(LATER.plusMinutes(2)).marks.single()

        // Assert
        assertEquals(listOf(MarkAnswer.UNIT_COMPLETE) + (MarkAnswer.entries - MarkAnswer.UNIT_COMPLETE), mark.possibleAnswers)
    }

    @Test
    fun `REQ-042 a failure the learner has seen stays seen when the fix fails again`() {
        // Arrange
        val record = FixRecord().afterMessage(EngineMessage.FixFailed(FIX, "TypeError"), NOON).afterFailuresSeen()

        // Act
        val afterFailure = record.afterMessage(EngineMessage.FixFailed(FIX, "TypeError"), LATER)

        // Assert
        assertEquals(FixFailure(LATER, "TypeError", isSeen = true), afterFailure.statuses.getValue(FIX).lastFailure)
    }

    @Test
    fun `REQ-042 a failure is new again once the fix has worked in between`() {
        // Arrange
        val record = FixRecord().afterMessage(EngineMessage.FixFailed(FIX, "TypeError"), NOON).afterFailuresSeen()
            .afterMessage(EngineMessage.FixTookEffect(FIX), LATER)

        // Act
        val afterFailure = record.afterMessage(EngineMessage.FixFailed(FIX, "TypeError"), LATER.plusMinutes(1))

        // Assert
        assertEquals(FixFailure(LATER.plusMinutes(1), "TypeError", isSeen = false), afterFailure.statuses.getValue(FIX).lastFailure)
    }

    @Test
    fun `REQ-036 a mark without an answer waits`() {
        // Assert
        assertTrue(Mark(NOON, emptyMap()).isWaiting)
    }

    @Test
    fun `REQ-036 a mark with an answer does not wait`() {
        // Assert
        assertFalse(Mark(NOON, emptyMap(), MarkAnswer.STUCK).isWaiting)
    }

    @Test
    fun `REQ-036 a reported mark does not wait, even without an answer`() {
        // Assert
        assertFalse(Mark(NOON, emptyMap(), reportedAt = LATER).isWaiting)
    }

    @Test
    fun `REQ-036 only the marks in a submitted report note it`() {
        // Arrange
        val record = FixRecord().afterMark(NOON).afterMark(LATER)

        // Act
        val afterReport = record.afterReport(setOf(NOON), LATER)

        // Assert
        assertEquals(listOf(LATER, null), afterReport.marks.map { it.reportedAt })
    }

    @Test
    fun `REQ-036 a mark is deleted a week after its report`() {
        // Arrange
        val record = FixRecord().afterMark(NOON).afterReport(setOf(NOON), LATER)

        // Act
        val aWeekLater = record.withoutOldReports(LATER.plusDays(7))

        // Assert
        assertEquals(emptyList<Mark>(), aWeekLater.marks)
    }

    @Test
    fun `REQ-036 a mark stays until a week after its report`() {
        // Arrange
        val record = FixRecord().afterMark(NOON).afterReport(setOf(NOON), LATER)

        // Act
        val justBefore = record.withoutOldReports(LATER.plusDays(7).minusSeconds(1))

        // Assert
        assertEquals(record, justBefore)
    }

    @Test
    fun `REQ-036 a mark that was in no report is never deleted by itself`() {
        // Arrange
        val record = FixRecord().afterMark(NOON)

        // Act
        val aYearLater = record.withoutOldReports(NOON.plusYears(1))

        // Assert
        assertEquals(record, aYearLater)
    }

    private companion object {
        const val FIX = "req-050-daily-quests"
        const val OTHER_FIX = "req-005-app-prompt"
        val NOON: OffsetDateTime = OffsetDateTime.parse("2026-12-22T12:00:00+01:00")
        val LATER: OffsetDateTime = OffsetDateTime.parse("2026-12-22T12:05:00+01:00")
    }
}
