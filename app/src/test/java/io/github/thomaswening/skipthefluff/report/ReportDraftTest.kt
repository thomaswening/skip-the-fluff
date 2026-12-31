package io.github.thomaswening.skipthefluff.report

import io.github.thomaswening.skipthefluff.store.Mark
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.OffsetDateTime

/** [REQ-033](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-033). */
class ReportDraftTest {
    @Test
    fun `REQ-033 a mark that was in no report yet is ticked`() {
        // Assert
        assertTrue(ReportDraft().isTicked(NEW_MARK))
    }

    @Test
    fun `REQ-033 a mark that was in a report is not ticked`() {
        // Assert
        assertFalse(ReportDraft().isTicked(REPORTED_MARK))
    }

    @Test
    fun `REQ-033 the learner can untick a new mark`() {
        // Act
        val draft = ReportDraft().withTick(NEW_MARK, isTicked = false)

        // Assert
        assertFalse(draft.isTicked(NEW_MARK))
    }

    @Test
    fun `REQ-033 the learner can tick a reported mark again`() {
        // Act
        val draft = ReportDraft().withTick(REPORTED_MARK, isTicked = true)

        // Assert
        assertTrue(draft.isTicked(REPORTED_MARK))
    }

    @Test
    fun `REQ-033 a sentence alone is enough for a report`() {
        // Assert
        assertTrue(ReportDraft(sentence = "The chest came back").saysSomething(marks = emptyList()))
    }

    @Test
    fun `REQ-033 a ticked mark alone is enough for a report`() {
        // Assert
        assertTrue(ReportDraft().saysSomething(listOf(NEW_MARK)))
    }

    @Test
    fun `REQ-033 blanks and an unticked mark are not enough for a report`() {
        // Assert
        assertFalse(ReportDraft(sentence = "  \n").saysSomething(listOf(REPORTED_MARK)))
    }

    @Test
    fun `REQ-033 an overlong sentence is cut`() {
        // Act
        val draft = ReportDraft().withSentence("a".repeat(MAX_SENTENCE_LENGTH + 1))

        // Assert
        assertEquals(MAX_SENTENCE_LENGTH, draft.sentence.length)
    }

    @Test
    fun `REQ-033 a sentence that takes much room in an address is cut earlier`() {
        // Act
        val draft = ReportDraft().withSentence("\u5B9D".repeat(MAX_SENTENCE_LENGTH))

        // Assert
        assertEquals(111, draft.sentence.length)
    }

    @Test
    fun `REQ-033 the cut leaves no half emoji`() {
        // Act
        val draft = ReportDraft().withSentence("a".repeat(MAX_SENTENCE_LENGTH - 1) + "\uD83D\uDE00")

        // Assert
        assertEquals("a".repeat(MAX_SENTENCE_LENGTH - 1), draft.sentence)
    }

    @Test
    fun `REQ-033 opening a report on GitHub remembers which marks are in it`() {
        // Act
        val draft = ReportDraft().afterOpened(Report("title", "body", listOf(NEW_MARK), leftOutMarkCount = 0))

        // Assert
        assertEquals(listOf(NEW_MARK.time), draft.openedMarks)
    }

    @Test
    fun `REQ-033 a report that was not submitted stays as it was`() {
        // Arrange
        val written = ReportDraft().withSentence("The chest came back").withTick(NEW_MARK, isTicked = false)
        val opened = written.afterOpened(Report("title", "body", emptyList(), leftOutMarkCount = 0))

        // Act
        val draft = opened.afterNotSubmitted()

        // Assert
        assertEquals(written, draft)
    }

    @Test
    fun `REQ-033 the draft survives when Android ends the app`() {
        // Arrange
        val draft = ReportDraft("The chest came back", mapOf(NEW_MARK.time to false), listOf(REPORTED_MARK.time))

        // Act
        val saved = Json.encodeToString(ReportDraft.serializer(), draft)

        // Assert
        assertEquals(draft, Json.decodeFromString(ReportDraft.serializer(), saved))
    }

    private companion object {
        val NOON: OffsetDateTime = OffsetDateTime.parse("2026-12-31T12:00:00+01:00")
        val NEW_MARK = Mark(NOON, emptyMap())
        val REPORTED_MARK = Mark(NOON.minusHours(1), emptyMap(), reportedAt = NOON)
    }
}
