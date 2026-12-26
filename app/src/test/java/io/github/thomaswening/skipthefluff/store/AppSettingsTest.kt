package io.github.thomaswening.skipthefluff.store

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** [REQ-018](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-018). */
class AppSettingsTest {
    @Test
    fun `REQ-018 every screen is skipped until the learner switches it off`() {
        // Assert
        assertEquals(SkippableScreen.entries.toSet(), AppSettings().skippedScreens)
    }

    @Test
    fun `REQ-018 a screen switched off is shown and the others stay skipped`() {
        // Act
        val settings = AppSettings().withChoice(SkippableScreen.STREAK, isSkipped = false)

        // Assert
        assertEquals(SkippableScreen.entries.toSet() - SkippableScreen.STREAK, settings.skippedScreens)
    }

    @Test
    fun `REQ-018 with everything off no screen is skipped`() {
        // Assert
        assertEquals(emptySet<SkippableScreen>(), AppSettings(skipsDistractions = false).skippedScreens)
    }

    @Test
    fun `REQ-018 the learner's choices come back once everything is on again`() {
        // Arrange
        val withEverythingOff = AppSettings().withChoice(SkippableScreen.STREAK, isSkipped = false).copy(skipsDistractions = false)

        // Act
        val settings = withEverythingOff.copy(skipsDistractions = true)

        // Assert
        assertEquals(SkippableScreen.entries.toSet() - SkippableScreen.STREAK, settings.skippedScreens)
    }

    @Test
    fun `REQ-018 one switch turns off every fix of its screen`() {
        // Arrange
        val chestFixes = listOf("req-051-chest-reward", "req-051-chest-reward-continue", "req-051-xp-boost-chest", "req-051-xp-boost-chest-continue")

        // Act
        val settings = AppSettings().withChoice(SkippableScreen.CHEST_REWARD, isSkipped = false)

        // Assert
        assertEquals(emptyList<String>(), chestFixes.filter(settings::isSwitchedOn))
    }

    @Test
    fun `REQ-018 a fix of a screen that is still skipped stays switched on`() {
        // Act
        val settings = AppSettings().withChoice(SkippableScreen.CHEST_REWARD, isSkipped = false)

        // Assert
        assertTrue(settings.isSwitchedOn("req-007-streak-screen"))
    }

    @Test
    fun `REQ-018 with everything off no fix is switched on`() {
        // Assert
        assertFalse(AppSettings(skipsDistractions = false).isSwitchedOn("req-007-streak-screen"))
    }
}
