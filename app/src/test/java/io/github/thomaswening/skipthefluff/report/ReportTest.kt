package io.github.thomaswening.skipthefluff.report

import io.github.thomaswening.skipthefluff.bridge.EngineMessage
import io.github.thomaswening.skipthefluff.store.FixRecord
import io.github.thomaswening.skipthefluff.store.Mark
import io.github.thomaswening.skipthefluff.store.MarkAnswer
import io.github.thomaswening.skipthefluff.store.SkippableScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.OffsetDateTime

/** [REQ-033](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-033). */
class ReportTest {
    @Test
    fun `REQ-033 a report holds the sentence, the marks, the versions and the screens`() {
        // Arrange
        val record = FixRecord().afterMessage(EngineMessage.FixTookEffect(CHEST_FIX), NOON.minusMinutes(1))
            .afterMark(NOON)
            .afterAnswer(NOON, MarkAnswer.STUCK)

        // Act
        val report = reportOf(ReportDraft("The chest came back"), factsOf(record, setOf(SkippableScreen.STREAK)), NAMES)

        // Assert
        val expected = """
            <!-- This issue is public: anyone can read it.
            No screenshot is needed. If you add one, first cover names and profile pictures, also those of friends.
            This note disappears when you submit. -->

            ### What I saw
            The chest came back

            ### Marks
            - 31 December 2026, 12:00: STUCK. Skipped just before: chestReward

            ### Versions
            - Skip the Fluff 0.1.0
            - Android 16
            - WebView 143.0

            ### Screens
            - dailyQuests: switched off
            - chestReward: switched off
            - scoreProgress: switched off
            - unitComplete: switched off
            - badgeProgress: switched off
            - legendaryOffer: switched off
            - streak: not skipped yet
            - leaderboard: switched off
            - friendAchievement: switched off
            - appPrompt: switched off
        """.trimIndent()
        assertEquals(expected, report.body)
    }

    @Test
    fun `REQ-033 a mark without an answer and without a skipped screen says so`() {
        // Act
        val report = reportOf(ReportDraft(), factsOf(FixRecord().afterMark(NOON)), NAMES)

        // Assert
        assertContains(report, "- 31 December 2026, 12:00: no answer. Skipped just before: nothing")
    }

    @Test
    fun `REQ-033 an unticked mark is not in the report`() {
        // Arrange
        val record = FixRecord().afterMark(NOON)
        val draft = ReportDraft().withTick(record.marks.single(), isTicked = false)

        // Act
        val report = reportOf(draft, factsOf(record), NAMES)

        // Assert
        assertEquals(emptyList<Mark>(), report.marks)
    }

    @Test
    fun `REQ-042 a working screen says how many lessons ago it was skipped`() {
        // Arrange
        val record = FixRecord()
            .afterMessage(EngineMessage.FixTookEffect(CHEST_FIX), NOON)
            .afterMessage(EngineMessage.FixTookEffect("$CHEST_FIX-continue"), NOON)
            .afterMessage(EngineMessage.LessonEnded, NOON)
            .afterMessage(EngineMessage.LessonEnded, NOON)

        // Act
        val report = reportOf(ReportDraft(), factsOf(record), NAMES)

        // Assert
        assertContains(report, "- chestReward: skipped 2 lessons ago")
    }

    @Test
    fun `REQ-042 a screen that was hidden but not closed is possibly broken`() {
        // Arrange
        val record = FixRecord().afterMessage(EngineMessage.FixTookEffect(CHEST_FIX), NOON.minusMinutes(1))

        // Act
        val report = reportOf(ReportDraft(), factsOf(record), NAMES)

        // Assert
        assertContains(report, "- chestReward: possibly broken: hidden after the last lesson, but not closed")
    }

    @Test
    fun `REQ-042 a failed screen names the time, the fix and the kind of error`() {
        // Arrange
        val record = FixRecord().afterMessage(EngineMessage.FixFailed(CHEST_FIX, "TypeError"), NOON)

        // Act
        val report = reportOf(ReportDraft(), factsOf(record), NAMES)

        // Assert
        assertContains(report, "- chestReward: failed on 31 December 2026, 12:00 ($CHEST_FIX, TypeError)")
    }

    @Test
    fun `REQ-033 the sentence is the issue's title`() {
        // Act
        val report = reportOf(ReportDraft(" The chest\ncame back "), factsOf(FixRecord()), NAMES)

        // Assert
        assertEquals("The chest came back", report.title)
    }

    @Test
    fun `REQ-033 a long sentence is cut in the title`() {
        // Act
        val report = reportOf(ReportDraft("a".repeat(81)), factsOf(FixRecord()), NAMES)

        // Assert
        assertEquals("a".repeat(79) + "…", report.title)
    }

    @Test
    fun `REQ-033 a report without a sentence has a title of its own`() {
        // Act
        val report = reportOf(ReportDraft(), factsOf(FixRecord().afterMark(NOON)), NAMES)

        // Assert
        assertEquals("Problem report", report.title)
    }

    @Test
    fun `REQ-033 the oldest marks are left out when not all fit`() {
        // Arrange
        val record = recordWithMarks(count = 100)

        // Act
        val report = reportOf(ReportDraft(), factsOf(record), NAMES)

        // Assert
        val newestMarks = record.marks.takeLast(100 - report.leftOutMarkCount).asReversed()
        assertEquals(newestMarks, report.marks)
    }

    @Test
    fun `REQ-033 a report with too many marks still fits into the address`() {
        // Act
        val report = reportOf(ReportDraft(), factsOf(recordWithMarks(count = 100)), NAMES)

        // Assert
        assertTrue(isShortEnough(report.address))
    }

    @Test
    fun `REQ-033 the longest sentence with accents, the longest status of every screen and a mark fit into the address`() {
        // Arrange
        val draft = ReportDraft().withSentence("Die Übung hängt. ".repeat(MAX_SENTENCE_LENGTH))

        // Act
        val report = reportOf(draft, factsOf(recordWithEveryScreenFailed()), NAMES)

        // Assert
        assertEquals(1, report.marks.size)
    }

    @Test
    fun `REQ-033 the longest sentence in a script that takes the most room fits into the address`() {
        // Arrange
        val draft = ReportDraft().withSentence("\u5B9D".repeat(MAX_SENTENCE_LENGTH))

        // Act
        val report = reportOf(draft, factsOf(recordWithEveryScreenFailed()), NAMES)

        // Assert
        assertTrue(isShortEnough(report.address))
    }

    private fun factsOf(record: FixRecord, skippedScreens: Set<SkippableScreen> = SkippableScreen.entries.toSet()) =
        ReportFacts(record, skippedScreens, ReportVersions(app = "0.1.0", android = "16", webView = "143.0"), NOON)

    private fun recordWithMarks(count: Int): FixRecord =
        (1..count).fold(FixRecord()) { record, minute -> record.afterMark(NOON.plusMinutes(minute.toLong())) }

    private fun recordWithEveryScreenFailed(): FixRecord =
        LONGEST_FIX_NAMES.fold(FixRecord()) { record, fix -> record.afterMessage(EngineMessage.FixFailed(fix, "ReferenceError"), NOON) }
            .afterMark(NOON)

    private fun assertContains(report: Report, line: String) =
        assertTrue("$line is not in:\n${report.body}", line in report.body.lines())

    private companion object {
        const val CHEST_FIX = "req-051-chest-reward"
        val NOON: OffsetDateTime = OffsetDateTime.parse("2026-12-31T12:00:00+01:00")
        val NAMES = ReportNames(screen = { it.id }, answer = { it.name })
        val LONGEST_FIX_NAMES = listOf(
            "req-005-app-prompt-close",
            "req-006-leaderboard-welcome-continue",
            "req-007-streak-screen-continue",
            "req-050-daily-quests-continue",
            "req-051-xp-boost-chest-continue",
            "req-052-legendary-offer-decline",
            "req-054-friend-notification-dismiss",
            "req-055-score-progress-continue",
            "req-056-unit-complete-continue",
            "req-057-badge-progress-continue",
        )
    }
}
