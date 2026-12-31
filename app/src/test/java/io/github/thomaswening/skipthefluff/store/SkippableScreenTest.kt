package io.github.thomaswening.skipthefluff.store

import io.github.thomaswening.skipthefluff.bridge.MARKER_FILES
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * [REQ-018](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-018) against the shipped fix files.
 * A new fix without a screen, and so without a switch, fails here: add its screen to SkippableScreen.
 */
class SkippableScreenTest {
    @Test
    fun `REQ-018 every shipped fix belongs to exactly one screen`() {
        // Act
        val screenCounts = shippedFixes().associate { file ->
            file.nameWithoutExtension to SkippableScreen.entries.count { it.isSkippedBy(file.nameWithoutExtension) }
        }

        // Assert
        assertEquals(shippedFixes().associate { it.nameWithoutExtension to 1 }, screenCounts)
    }

    /** Every switch starts on. The first disputed fix needs a screen whose switch starts off. */
    @Test
    fun `REQ-018 no shipped fix is disputed`() {
        // Act
        val disputedFixes = shippedFixes().filter { Json.parseToJsonElement(it.readText()).jsonObject.getValue("disputed").jsonPrimitive.boolean }

        // Assert
        assertEquals(emptyList<File>(), disputedFixes)
    }

    /**
     * The "possibly broken" of [REQ-042](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-042) compares the two. A fix that hides a screen
     * without a partner that closes it would always count as broken: give its status a rule of its own first.
     */
    @Test
    fun `REQ-042 every hiding fix has one partner that closes its screen`() {
        // Act
        val closingFixCounts = shippedFixes("hide").associateWith { hidingFix ->
            shippedFixes("press").count { closesScreen(it) && it.substringBeforeLast('-') == hidingFix }
        }

        // Assert
        assertEquals(shippedFixes("hide").associateWith { 1 }, closingFixCounts)
    }

    @Test
    fun `REQ-042 only the fixes that press or end a sound close a screen`() {
        // Act
        val closingFixes = shippedFixes().map { it.nameWithoutExtension }.filter(::closesScreen)

        // Assert
        assertEquals((shippedFixes("press") + shippedFixes("endAudio")).toSet(), closingFixes.toSet())
    }

    private fun shippedFixes(action: String): List<String> =
        shippedFixes().filter { Json.parseToJsonElement(it.readText()).jsonObject.getValue("action").jsonPrimitive.content == action }
            .map { it.nameWithoutExtension }

    private fun shippedFixes(): List<File> {
        val files = File("../fixes").listFiles { file -> file.extension == "json" && file.name !in MARKER_FILES }.orEmpty().toList()
        check(files.isNotEmpty()) { "no fix files found: the test must run in app/" }
        return files
    }
}
