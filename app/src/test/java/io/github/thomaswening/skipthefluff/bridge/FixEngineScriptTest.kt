package io.github.thomaswening.skipthefluff.bridge

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests of where the fix engine runs and what it is started with
 * ([ADR-0002](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0002-fix-engine.md), points 1 and 6;
 * [ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 4).
 */
class FixEngineScriptTest {
    @Test
    fun `the engine and its listener are registered for the website and its subdomains over HTTPS only`() {
        // Assert
        assertEquals(setOf("https://duolingo.com", "https://*.duolingo.com"), ENGINE_ORIGINS)
    }

    @Test
    fun `the listener's name is the channel name the engine looks for`() {
        // Assert
        assertEquals("skipTheFluffApp", APP_CHANNEL_NAME)
    }

    @Test
    fun `the engine is wrapped in a function and started with its configuration`() {
        // Act
        val script = fixEngineScript(ENGINE_SOURCE, EXERCISE_MARKERS, LESSON_MARKERS, emptyMap())

        // Assert
        assertEquals(
            "(function () {\n$ENGINE_SOURCE\nstartFixEngine({\"exerciseMarkers\":$EXERCISE_MARKERS,\"lessonMarkers\":$LESSON_MARKERS,\"fixes\":[]});\n})();",
            script,
        )
    }

    @Test
    fun `each fix is passed with its file name without json as its name`() {
        // Act
        val configuration = engineConfigurationJson(EXERCISE_MARKERS, null, mapOf("req-005-app-prompt.json" to FIX))

        // Assert
        assertTrue(configuration.contains("""{"requirement":"REQ-005","action":"hide","name":"req-005-app-prompt"}"""))
    }

    @Test
    fun `the exercise and lesson markers are not passed as fixes`() {
        // Act
        val configuration = engineConfigurationJson(
            EXERCISE_MARKERS,
            LESSON_MARKERS,
            mapOf(EXERCISE_MARKERS_FILE to EXERCISE_MARKERS, LESSON_MARKERS_FILE to LESSON_MARKERS),
        )

        // Assert
        assertEquals("""{"exerciseMarkers":$EXERCISE_MARKERS,"lessonMarkers":$LESSON_MARKERS,"fixes":[]}""", configuration)
    }

    @Test
    fun `without exercise markers no fix is passed`() {
        // Act
        val configuration = engineConfigurationJson(null, null, mapOf("req-005-app-prompt.json" to FIX))

        // Assert
        assertEquals("""{"exerciseMarkers":[],"lessonMarkers":[],"fixes":[]}""", configuration)
    }

    @Test
    fun `with an empty list of exercise markers no fix is passed`() {
        // Act
        val configuration = engineConfigurationJson("[]", null, mapOf("req-005-app-prompt.json" to FIX))

        // Assert
        assertEquals("""{"exerciseMarkers":[],"lessonMarkers":[],"fixes":[]}""", configuration)
    }

    private companion object {
        const val ENGINE_SOURCE = "function startFixEngine(configuration) {}"
        const val EXERCISE_MARKERS = """[{"selector":"[data-test^='challenge']"}]"""
        const val LESSON_MARKERS = """[{"selector":"[data-test='quit-button']"}]"""
        const val FIX = """{"requirement":"REQ-005","action":"hide"}"""
    }
}
