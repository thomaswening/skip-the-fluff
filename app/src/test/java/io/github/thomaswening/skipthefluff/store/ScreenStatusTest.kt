package io.github.thomaswening.skipthefluff.store

import io.github.thomaswening.skipthefluff.bridge.EngineMessage
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.OffsetDateTime

/** [REQ-042](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-042). */
class ScreenStatusTest {
    @Test
    fun `REQ-042 a screen no fix has acted on is not skipped yet`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixTookEffect(OTHER_FIX), NOON)

        // Act
        val status = record.statusOf(SkippableScreen.STREAK, NOW)

        // Assert
        assertEquals(ScreenStatus.NotSkippedYet, status)
    }

    @Test
    fun `REQ-042 a skipped screen says how many lessons ago`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixTookEffect(HIDE), NOON)
            .afterMessage(EngineMessage.FixTookEffect(PRESS), NOON.plusSeconds(1))
            .afterMessage(EngineMessage.LessonEnded, NOON.plusMinutes(5))
            .afterMessage(EngineMessage.LessonEnded, NOON.plusMinutes(9))

        // Act
        val status = record.statusOf(SkippableScreen.STREAK, NOW)

        // Assert
        assertEquals(ScreenStatus.Skipped(lessonsSince = 2), status)
    }

    @Test
    fun `REQ-042 the last of a screen's fixes to act counts`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixTookEffect("req-051-chest-reward"), NOON)
            .afterMessage(EngineMessage.FixTookEffect("req-051-chest-reward-continue"), NOON)
            .afterMessage(EngineMessage.LessonEnded, NOON.plusMinutes(5))
            .afterMessage(EngineMessage.FixTookEffect("req-051-xp-boost-chest"), NOON.plusMinutes(5))
            .afterMessage(EngineMessage.FixTookEffect("req-051-xp-boost-chest-continue"), NOON.plusMinutes(5))

        // Act
        val status = record.statusOf(SkippableScreen.CHEST_REWARD, NOW)

        // Assert
        assertEquals(ScreenStatus.Skipped(lessonsSince = 0), status)
    }

    @Test
    fun `REQ-042 a press without a hiding on record is a skip`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixTookEffect(PRESS), NOON)

        // Act
        val status = record.statusOf(SkippableScreen.STREAK, NOW)

        // Assert
        assertEquals(ScreenStatus.Skipped(lessonsSince = 0), status)
    }

    @Test
    fun `REQ-042 a listening lesson's ended intro is a skip without a second fix`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixTookEffect("req-010-listening-intro-end"), NOON)

        // Act
        val status = record.statusOf(SkippableScreen.LISTENING_LESSON, NOW)

        // Assert
        assertEquals(ScreenStatus.Skipped(lessonsSince = 0), status)
    }

    @Test
    fun `REQ-042 a hidden screen that was never closed is possibly broken`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixTookEffect(HIDE), NOON)
            .afterMessage(EngineMessage.LessonEnded, NOON.plusMinutes(5))

        // Act
        val status = record.statusOf(SkippableScreen.STREAK, NOW)

        // Assert
        assertEquals(ScreenStatus.PossiblyBroken(lessonsSince = 1), status)
    }

    @Test
    fun `REQ-042 a screen closed five seconds after its hiding is skipped`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixTookEffect(HIDE), NOON)
            .afterMessage(EngineMessage.FixTookEffect(PRESS), NOON.plusSeconds(5))

        // Act
        val status = record.statusOf(SkippableScreen.STREAK, NOW)

        // Assert
        assertEquals(ScreenStatus.Skipped(lessonsSince = 0), status)
    }

    @Test
    fun `REQ-042 a screen closed six seconds after its hiding is possibly broken`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixTookEffect(HIDE), NOON)
            .afterMessage(EngineMessage.FixTookEffect(PRESS), NOON.plusSeconds(6))

        // Act
        val status = record.statusOf(SkippableScreen.STREAK, NOW)

        // Assert
        assertEquals(ScreenStatus.PossiblyBroken(lessonsSince = 0), status)
    }

    @Test
    fun `REQ-042 a press at an earlier showing does not close the last one`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixTookEffect(PRESS), NOON)
            .afterMessage(EngineMessage.LessonEnded, NOON.plusMinutes(5))
            .afterMessage(EngineMessage.FixTookEffect(HIDE), NOON.plusMinutes(5))

        // Act
        val status = record.statusOf(SkippableScreen.STREAK, NOW)

        // Assert
        assertEquals(ScreenStatus.PossiblyBroken(lessonsSince = 0), status)
    }

    @Test
    fun `REQ-042 a hidden screen has five seconds to close before it is possibly broken`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixTookEffect(HIDE), NOON)

        // Act
        val status = record.statusOf(SkippableScreen.STREAK, NOON.plusSeconds(5))

        // Assert
        assertEquals(ScreenStatus.Skipped(lessonsSince = 0), status)
    }

    @Test
    fun `REQ-042 a complete skip after a later lesson ends possibly broken`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixTookEffect(HIDE), NOON)
            .afterMessage(EngineMessage.LessonEnded, NOON.plusMinutes(5))
            .afterMessage(EngineMessage.FixTookEffect(PRESS), NOON.plusMinutes(5))

        // Act
        val status = record.statusOf(SkippableScreen.STREAK, NOW)

        // Assert
        assertEquals(ScreenStatus.Skipped(lessonsSince = 0), status)
    }

    @Test
    fun `REQ-042 a failed fix makes its screen failed`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixTookEffect(HIDE), NOON)
            .afterMessage(EngineMessage.FixTookEffect(PRESS), NOON)
            .afterMessage(EngineMessage.FixFailed(PRESS, "TypeError"), NOON.plusMinutes(1))

        // Act
        val status = record.statusOf(SkippableScreen.STREAK, NOW)

        // Assert
        assertEquals(ScreenStatus.Failed(NOON.plusMinutes(1), isSeen = false), status)
    }

    @Test
    fun `REQ-042 a screen skipped again is no longer failed`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixFailed(HIDE, "TypeError"), NOON)
            .afterMessage(EngineMessage.FixTookEffect(PRESS), NOON.plusMinutes(1))

        // Act
        val status = record.statusOf(SkippableScreen.STREAK, NOW)

        // Assert
        assertEquals(ScreenStatus.Skipped(lessonsSince = 0), status)
    }

    @Test
    fun `REQ-042 a screen hidden again stays failed while its press has not worked`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixFailed(PRESS, "TypeError"), NOON)
            .afterMessage(EngineMessage.FixTookEffect(HIDE), NOON.plusMinutes(1))

        // Act
        val status = record.statusOf(SkippableScreen.STREAK, NOW)

        // Assert
        assertEquals(ScreenStatus.Failed(NOON, isSeen = false), status)
    }

    @Test
    fun `REQ-042 only a switched-on screen has a new failure`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixFailed(HIDE, "TypeError"), NOON)
            .afterMessage(EngineMessage.FixFailed(OTHER_FIX, "TypeError"), NOON)

        // Act
        val newFailures = record.unseenFailures(setOf(SkippableScreen.STREAK, SkippableScreen.LEADERBOARD), NOW)

        // Assert
        assertEquals(setOf(SkippableScreen.STREAK), newFailures)
    }

    @Test
    fun `REQ-042 a failure the learner has seen is not new`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixFailed(HIDE, "TypeError"), NOON)
            .afterFailuresSeen()

        // Act
        val newFailures = record.unseenFailures(setOf(SkippableScreen.STREAK), NOW)

        // Assert
        assertEquals(emptySet<SkippableScreen>(), newFailures)
    }

    private companion object {
        const val HIDE = "req-007-streak-screen"
        const val PRESS = "req-007-streak-screen-continue"
        const val OTHER_FIX = "req-050-daily-quests"
        val NOON: OffsetDateTime = OffsetDateTime.parse("2026-12-22T12:00:00+01:00")
        val NOW: OffsetDateTime = NOON.plusHours(1)
    }
}
