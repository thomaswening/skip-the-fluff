import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tests of the check of the fix files at build time
 * ([ADR-0002](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0002-fix-engine.md), point 5;
 * [REQ-023](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-023)).
 */
class FixFileCheckTest {
    @Test
    fun `a well-formed fix with exercise markers passes`() {
        // Act
        val problems = fixFileProblems(mapOf(FIX_FILE to VALID_FIX, EXERCISE_MARKERS_FILE to VALID_MARKERS), REQUIREMENTS)

        // Assert
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun `no files pass`() {
        // Act
        val problems = fixFileProblems(emptyMap(), REQUIREMENTS)

        // Assert
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun `well-formed lesson markers next to a fix pass`() {
        // Act
        val problems = fixFileProblems(
            mapOf(FIX_FILE to VALID_FIX, EXERCISE_MARKERS_FILE to VALID_MARKERS, LESSON_MARKERS_FILE to VALID_MARKERS),
            REQUIREMENTS,
        )

        // Assert
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun `an empty list of lesson markers is reported`() {
        // Act
        val problems = fixFileProblems(mapOf(LESSON_MARKERS_FILE to "[]"), REQUIREMENTS)

        // Assert
        assertEquals(listOf("lesson-markers.json: must hold at least one marker"), problems)
    }

    @Test
    fun `a fix without exercise markers is reported`() {
        // Act
        val problems = fixFileProblems(mapOf(FIX_FILE to VALID_FIX), REQUIREMENTS)

        // Assert
        assertEquals(listOf("exercise-markers.json: missing; without it no fix may act (REQ-012)"), problems)
    }

    @Test
    fun `an empty list of exercise markers is reported`() {
        // Act
        val problems = checkMarkers("[]")

        // Assert
        assertEquals(listOf("exercise-markers.json: must hold at least one marker"), problems)
    }

    @Test
    fun `an exercise marker without selector is reported`() {
        // Act
        val problems = checkMarkers("""[{"text":"Check"}]""")

        // Assert
        assertEquals(listOf("exercise-markers.json: marker 1: selector must be a text that is not empty"), problems)
    }

    @Test
    fun `text that is not JSON is reported`() {
        // Act
        val problems = checkFix("""{"requirement": "REQ-005",""")

        // Assert
        assertEquals(listOf("$FIX_FILE: not valid JSON"), problems)
    }

    @Test
    fun `a misspelt field is reported as unknown and missing`() {
        // Act
        val problems = checkFix(VALID_FIX.replace("\"markers\"", "\"marker\""))

        // Assert
        assertEquals(listOf("$FIX_FILE: unknown fields: marker", "$FIX_FILE: missing fields: markers"), problems)
    }

    @Test
    fun `a requirement that does not exist is reported`() {
        // Act
        val problems = fixFileProblems(mapOf("req-$UNDEFINED_NUMBER-made-up.json" to VALID_FIX.replace("REQ-005", UNDEFINED_REQUIREMENT), EXERCISE_MARKERS_FILE to VALID_MARKERS), REQUIREMENTS)

        // Assert
        assertEquals(listOf("req-$UNDEFINED_NUMBER-made-up.json: requirement $UNDEFINED_REQUIREMENT is not defined in docs/requirements.md"), problems)
    }

    @Test
    fun `a file name that names another requirement is reported`() {
        // Act
        val problems = fixFileProblems(mapOf("req-006-app-prompt.json" to VALID_FIX, EXERCISE_MARKERS_FILE to VALID_MARKERS), REQUIREMENTS)

        // Assert
        assertEquals(listOf("req-006-app-prompt.json: file name must start with req-005"), problems)
    }

    @Test
    fun `a file name without the requirement is reported`() {
        // Act
        val problems = fixFileProblems(mapOf("app-prompt.json" to VALID_FIX, EXERCISE_MARKERS_FILE to VALID_MARKERS), REQUIREMENTS)

        // Assert
        assertEquals(listOf("app-prompt.json: file name must look like req-005-app-prompt.json"), problems)
    }

    @Test
    fun `a press fix is accepted`() {
        // Act
        val problems = checkFix(VALID_FIX.replace("\"hide\"", "\"press\""))

        // Assert
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun `an action the engine has not built is reported`() {
        // Act
        val problems = checkFix(VALID_FIX.replace("\"hide\"", "\"swipe\""))

        // Assert
        assertEquals(listOf("$FIX_FILE: action must be one of: hide, press, endAudio"), problems)
    }

    @Test
    fun `an empty list of markers is reported`() {
        // Act
        val problems = checkFix(VALID_FIX.replace(VALID_MARKERS, "[]"))

        // Assert
        assertEquals(listOf("$FIX_FILE: markers must hold at least one marker"), problems)
    }

    @Test
    fun `a marker with an empty text is reported`() {
        // Act
        val problems = checkFix(VALID_FIX.replace(VALID_MARKERS, """[{"selector":"div","text":""}]"""))

        // Assert
        assertEquals(listOf("$FIX_FILE: marker 1: text, if given, must be a text that is not empty"), problems)
    }

    @Test
    fun `disputed as text is reported`() {
        // Act
        val problems = checkFix(VALID_FIX.replace("\"disputed\":false", "\"disputed\":\"false\""))

        // Assert
        assertEquals(listOf("$FIX_FILE: disputed must be true or false"), problems)
    }

    @Test
    fun `an endAudio fix for the listening lesson is accepted`() {
        // Act
        val problems = checkEndAudioFix(VALID_END_AUDIO_FIX)

        // Assert
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun `an endAudio fix for another requirement is reported`() {
        // Act
        val problems = checkFix(VALID_END_AUDIO_FIX.replace("REQ-010", "REQ-005"))

        // Assert
        assertEquals(listOf("$FIX_FILE: action endAudio is allowed for REQ-010 only (REQ-012)"), problems)
    }

    @Test
    fun `an endAudio fix without its own fields is reported`() {
        // Act
        val problems = checkEndAudioFix(VALID_FIX.replace("REQ-005", "REQ-010").replace("\"hide\"", "\"endAudio\""))

        // Assert
        assertEquals(listOf("$END_AUDIO_FILE: missing fields: audio, cover"), problems)
    }

    @Test
    fun `an empty address and an empty cover are reported`() {
        // Act
        val problems = checkEndAudioFix(VALID_END_AUDIO_FIX.replace("\"mixed\"", "\"\"").replace("[\"canvas\"]", "[]"))

        // Assert
        assertEquals(listOf("$END_AUDIO_FILE: audio must be a text that is not empty", "$END_AUDIO_FILE: cover must be a list of selectors"), problems)
    }

    @Test
    fun `a waiting indicator as text is reported`() {
        // Act
        val problems = checkEndAudioFix(VALID_END_AUDIO_FIX.replace("\"waitingIndicator\":true", "\"waitingIndicator\":\"true\""))

        // Assert
        assertEquals(listOf("$END_AUDIO_FILE: waitingIndicator must be true or false"), problems)
    }

    @Test
    fun `a hide fix with a field of endAudio is reported`() {
        // Act
        val problems = checkFix(VALID_FIX.replace("\"disputed\"", "\"audio\":\"mixed\",\"disputed\""))

        // Assert
        assertEquals(listOf("$FIX_FILE: unknown fields: audio"), problems)
    }

    @Test
    fun `a marker that must be visible is accepted`() {
        // Act
        val problems = checkFix(VALID_FIX.replace(VALID_MARKERS, """[{"selector":"div","visible":true}]"""))

        // Assert
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun `a marker whose visible is text is reported`() {
        // Act
        val problems = checkFix(VALID_FIX.replace(VALID_MARKERS, """[{"selector":"div","visible":"no"}]"""))

        // Assert
        assertEquals(listOf("$FIX_FILE: marker 1: visible, if given, must be true or false"), problems)
    }

    private fun checkEndAudioFix(fixText: String) =
        fixFileProblems(mapOf(END_AUDIO_FILE to fixText, EXERCISE_MARKERS_FILE to VALID_MARKERS), REQUIREMENTS)

    private fun checkFix(fixText: String) =
        fixFileProblems(mapOf(FIX_FILE to fixText, EXERCISE_MARKERS_FILE to VALID_MARKERS), REQUIREMENTS)

    private fun checkMarkers(markersText: String) =
        fixFileProblems(mapOf(EXERCISE_MARKERS_FILE to markersText), REQUIREMENTS)

    private companion object {
        const val FIX_FILE = "req-005-app-prompt.json"
        const val VALID_MARKERS = """[{"selector":"[data-test^='challenge']"}]"""
        const val VALID_FIX =
            """{"requirement":"REQ-005","disputed":false,"markers":$VALID_MARKERS,"action":"hide"}"""
        const val END_AUDIO_FILE = "req-010-listening-intro-end.json"
        const val VALID_END_AUDIO_FIX =
            """{"requirement":"REQ-010","disputed":false,"markers":$VALID_MARKERS,"action":"endAudio","audio":"mixed","cover":["canvas"],"waitingIndicator":true}"""
        val REQUIREMENTS = setOf("REQ-005", "REQ-006", "REQ-010")

        // Built from parts, so the docs check does not take it for a requirement this test names.
        const val UNDEFINED_NUMBER = "099"
        const val UNDEFINED_REQUIREMENT = "REQ-$UNDEFINED_NUMBER"
    }
}
