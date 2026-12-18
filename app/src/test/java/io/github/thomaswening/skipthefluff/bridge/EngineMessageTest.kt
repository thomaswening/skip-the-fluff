package io.github.thomaswening.skipthefluff.bridge

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Tests of how a message from the page becomes one of the engine's messages or is dropped
 * ([ADR-0002](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0002-fix-engine.md), point 6;
 * [ADR-0007](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0007-testing-fixes.md), point 4).
 * Nothing of the page's content may reach the app ([REQ-042](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-042)).
 */
class EngineMessageTest {
    @Test
    fun `fix took effect becomes its message`() {
        // Act
        val message = parseEngineMessage("""{"type":"fixTookEffect","fix":"req-005-app-prompt"}""")

        // Assert
        assertEquals(EngineMessage.FixTookEffect("req-005-app-prompt"), message)
    }

    @Test
    fun `fix failed becomes its message with the kind of error`() {
        // Act
        val message = parseEngineMessage("""{"type":"fixFailed","fix":"req-005-app-prompt","errorKind":"SyntaxError"}""")

        // Assert
        assertEquals(EngineMessage.FixFailed("req-005-app-prompt", "SyntaxError"), message)
    }

    @Test
    fun `an unknown type is dropped`() {
        // Act
        val message = parseEngineMessage("""{"type":"pageText","fix":"req-005-app-prompt"}""")

        // Assert
        assertNull(message)
    }

    @Test
    fun `text that is not JSON is dropped`() {
        // Act
        val message = parseEngineMessage("fixTookEffect req-005-app-prompt")

        // Assert
        assertNull(message)
    }

    @Test
    fun `JSON that is not an object is dropped`() {
        // Act
        val message = parseEngineMessage("""["fixTookEffect","req-005-app-prompt"]""")

        // Assert
        assertNull(message)
    }

    @Test
    fun `a message without its fix is dropped`() {
        // Act
        val message = parseEngineMessage("""{"type":"fixTookEffect"}""")

        // Assert
        assertNull(message)
    }

    @Test
    fun `fix failed without the kind of error is dropped`() {
        // Act
        val message = parseEngineMessage("""{"type":"fixFailed","fix":"req-005-app-prompt"}""")

        // Assert
        assertNull(message)
    }

    @Test
    fun `a message with an extra field is dropped`() {
        // Act
        val message = parseEngineMessage("""{"type":"fixTookEffect","fix":"req-005-app-prompt","text":"Hello Anna"}""")

        // Assert
        assertNull(message)
    }

    @Test
    fun `a fix name that is page text is dropped`() {
        // Act
        val message = parseEngineMessage("""{"type":"fixTookEffect","fix":"Hello Anna, 42 day streak"}""")

        // Assert
        assertNull(message)
    }

    @Test
    fun `a fix name longer than any fix's is dropped`() {
        // Arrange
        val longName = "a".repeat(65)

        // Act
        val message = parseEngineMessage("""{"type":"fixTookEffect","fix":"$longName"}""")

        // Assert
        assertNull(message)
    }

    @Test
    fun `an error kind that is an error's message is dropped`() {
        // Act
        val message = parseEngineMessage("""{"type":"fixFailed","fix":"req-005-app-prompt","errorKind":"'.x' is not a valid selector"}""")

        // Assert
        assertNull(message)
    }

    @Test
    fun `a fix name that is a number is dropped`() {
        // Act
        val message = parseEngineMessage("""{"type":"fixTookEffect","fix":5}""")

        // Assert
        assertNull(message)
    }

    @Test
    fun `lesson started becomes its message`() {
        // Act
        val message = parseEngineMessage("""{"type":"lessonStarted"}""")

        // Assert
        assertEquals(EngineMessage.LessonStarted, message)
    }

    @Test
    fun `lesson ended becomes its message`() {
        // Act
        val message = parseEngineMessage("""{"type":"lessonEnded"}""")

        // Assert
        assertEquals(EngineMessage.LessonEnded, message)
    }

    @Test
    fun `lesson started with any other field is dropped`() {
        // Act
        val message = parseEngineMessage("""{"type":"lessonStarted","lesson":"Unit 3"}""")

        // Assert
        assertNull(message)
    }
}
