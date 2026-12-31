package io.github.thomaswening.skipthefluff.store

import androidx.datastore.core.CorruptionException
import io.github.thomaswening.skipthefluff.bridge.EngineMessage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.time.OffsetDateTime

/** The store's file ([ADR-0006](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0006-structure-and-build.md), point 5). tools/read_fix_record.py reads the same format. */
class LocalStoreTest {
    @Test
    fun `REQ-042 the file holds times, fix names and error types as readable JSON`() {
        // Arrange
        val record = FixRecord().afterMessage(EngineMessage.FixFailed("req-005-app-prompt", "TypeError"), NOON)
            .afterMark(NOON)
            .afterAnswer(NOON, MarkAnswer.STUCK)

        // Act
        val text = written(StoreDocument(record))

        // Assert
        val status = """{"req-005-app-prompt":{"lastFailure":{"time":"2026-12-22T12:00:05+01:00","errorKind":"TypeError"}}}"""
        val event = """{"type":"fixFailed","time":"2026-12-22T12:00:05+01:00","fix":"req-005-app-prompt","errorKind":"TypeError"}"""
        val mark = """{"time":"2026-12-22T12:00:05+01:00","statuses":$status,"answer":"stuck"}"""
        assertEquals("""{"fixRecord":{"events":[$event],"statuses":$status,"marks":[$mark]}}""", text)
    }

    @Test
    fun `REQ-043 what was written is read back`() {
        // Arrange
        val document = StoreDocument(FixRecord().afterMessage(EngineMessage.FixTookEffect("req-005-app-prompt"), NOON).afterMark(NOON).afterReport(setOf(NOON), NOON))

        // Act
        val readBack = read(written(document))

        // Assert
        assertEquals(document, readBack)
    }

    @Test
    fun `REQ-043 a file with fields of another release still loads`() {
        // Act
        val document = read("""{"settingOfAnotherRelease":true}""")

        // Assert
        assertEquals(StoreDocument(), document)
    }

    @Test
    fun `REQ-043 an answer of another release loads as a mark without one`() {
        // Act
        val document = read("""{"fixRecord":{"marks":[{"time":"2026-12-22T12:00:05+01:00","statuses":{},"answer":"unknown"}]}}""")

        // Assert
        assertEquals(listOf(Mark(NOON, emptyMap())), document.fixRecord.marks)
    }

    @Test
    fun `REQ-018 the file holds only the settings the learner changed`() {
        // Arrange
        val settings = AppSettings(showsFlagInLessons = false).withChoice(SkippableScreen.STREAK, isSkipped = false)

        // Act
        val text = written(StoreDocument(settings = settings))

        // Assert
        assertEquals("""{"settings":{"screenChoices":{"streak":false},"showsFlagInLessons":false}}""", text)
    }

    @Test
    fun `REQ-043 the settings are read back`() {
        // Arrange
        val document = StoreDocument(settings = AppSettings(skipsDistractions = false).withChoice(SkippableScreen.STREAK, isSkipped = false))

        // Act
        val readBack = read(written(document))

        // Assert
        assertEquals(document, readBack)
    }

    @Test
    fun `REQ-043 a choice for a screen of another release changes no other screen`() {
        // Act
        val document = read("""{"settings":{"screenChoices":{"screenOfAnotherRelease":false}}}""")

        // Assert
        assertEquals(SkippableScreen.entries.toSet(), document.settings.skippedScreens)
    }

    @Test
    fun `text that is no store document is reported as corrupt`() {
        // Act and assert
        assertThrows(CorruptionException::class.java) { read("not JSON") }
    }

    @Test
    fun `a malformed time is reported as corrupt`() {
        // Act and assert
        assertThrows(CorruptionException::class.java) { read("""{"fixRecord":{"marks":[{"time":"noon","statuses":{}}]}}""") }
    }

    private fun written(document: StoreDocument): String {
        val output = ByteArrayOutputStream()
        runBlocking { StoreDocumentSerializer.writeTo(document, output) }
        return output.toString(Charsets.UTF_8.name())
    }

    private fun read(text: String): StoreDocument = runBlocking { StoreDocumentSerializer.readFrom(text.byteInputStream()) }

    private companion object {
        val NOON: OffsetDateTime = OffsetDateTime.parse("2026-12-22T12:00:05+01:00")
    }
}
