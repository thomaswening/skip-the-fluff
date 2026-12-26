package io.github.thomaswening.skipthefluff.menu

import org.junit.Assert.assertEquals
import org.junit.Test

/** [REQ-035](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-035). */
class MenuButtonStateTest {
    @Test
    fun `REQ-035 outside a lesson the button opens the menu`() {
        // Assert
        assertEquals(MenuButtonKind.Menu, MenuButtonState(isLessonShown = false).kind)
    }

    @Test
    fun `REQ-035 in a lesson the button is the flag`() {
        // Assert
        assertEquals(MenuButtonKind.Flag, MenuButtonState(isLessonShown = true).kind)
    }

    @Test
    fun `REQ-035 in a lesson there is no button when the learner does not want the flag`() {
        // Assert
        assertEquals(MenuButtonKind.Hidden, MenuButtonState(isLessonShown = true, showsFlagInLessons = false).kind)
    }

    @Test
    fun `REQ-035 outside a lesson the menu stays when the learner does not want the flag`() {
        // Assert
        assertEquals(MenuButtonKind.Menu, MenuButtonState(isLessonShown = false, showsFlagInLessons = false).kind)
    }

    @Test
    fun `REQ-036 after a mark the button says what was done`() {
        // Act
        val state = MenuButtonState(confirmation = MarkConfirmation.MARKED)

        // Assert
        assertEquals(MenuButtonKind.Confirmation(MarkConfirmation.MARKED), state.kind)
    }
}
