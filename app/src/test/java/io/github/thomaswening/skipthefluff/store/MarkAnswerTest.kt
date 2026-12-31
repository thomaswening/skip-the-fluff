package io.github.thomaswening.skipthefluff.store

import io.github.thomaswening.skipthefluff.bridge.MARKER_FILES
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** [REQ-036](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-036). A new fix whose screen has no answer fails here: add it to MarkAnswer. */
class MarkAnswerTest {
    @Test
    fun `REQ-036 the screen of every shipped fix is exactly one answer`() {
        // Act
        val answerCounts = shippedFixNames().associateWith { fixName -> MarkAnswer.entries.count { it.screen?.isSkippedBy(fixName) == true } }

        // Assert
        assertEquals(shippedFixNames().associateWith { 1 }, answerCounts)
    }

    private fun shippedFixNames(): List<String> {
        val files = File("../fixes").listFiles { file -> file.extension == "json" && file.name !in MARKER_FILES }.orEmpty()
        check(files.isNotEmpty()) { "no fix files found: the test must run in app/" }
        return files.map { it.nameWithoutExtension }
    }
}
