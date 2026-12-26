package io.github.thomaswening.skipthefluff.store

import kotlinx.serialization.Serializable

/**
 * What the learner chose on the settings screen ([REQ-018](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-018)).
 *
 * @property skipsDistractions the switch for everything. Off, no screen is skipped, and [screenChoices] waits unchanged.
 * @property screenChoices whether to skip a screen, by [SkippableScreen.id], for the screens the learner has switched.
 *   Text instead of the enum, so that a file with a screen of another release still loads.
 * @property showsFlagInLessons whether the button that marks a problem shows during a lesson
 *   ([REQ-035](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-035)).
 */
@Serializable
internal data class AppSettings(
    val skipsDistractions: Boolean = true,
    val screenChoices: Map<String, Boolean> = emptyMap(),
    val showsFlagInLessons: Boolean = true,
) {
    /** The screens the app skips now. */
    val skippedScreens: Set<SkippableScreen>
        get() = if (skipsDistractions) SkippableScreen.entries.filter(::isChosen).toSet() else emptySet()

    /** Whether the learner wants [screen] skipped, whatever [skipsDistractions] says. Every screen is until they switch it off. */
    private fun isChosen(screen: SkippableScreen): Boolean = screenChoices[screen.id] ?: true

    /** The settings once the learner has switched [screen]. */
    fun withChoice(screen: SkippableScreen, isSkipped: Boolean): AppSettings = copy(screenChoices = screenChoices + (screen.id to isSkipped))

    /** Whether the fix [fixName] is switched on. */
    fun isSwitchedOn(fixName: String): Boolean = skippedScreens.any { it.isSkippedBy(fixName) }
}
