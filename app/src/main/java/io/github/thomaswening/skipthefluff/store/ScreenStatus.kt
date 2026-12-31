package io.github.thomaswening.skipthefluff.store

import java.time.Duration

/**
 * How long the website may take to close a screen that a fix has hidden before it counts as not closed. In the
 * record of 22 to 26 December 2026, every screen that closed did so within a second.
 */
private val CLOSING_TIME = Duration.ofSeconds(5)

/**
 * How the name of a fix that closes a screen ends. One that presses a button continues the name of the fix that hides the
 * screen. One that ends a screen's sound (`-end`) also covers it, and has no partner.
 */
private val CLOSING_SUFFIXES = listOf("-continue", "-close", "-decline", "-dismiss", "-end")

/**
 * What the settings say about a screen whose switch is on
 * ([REQ-042](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-042)).
 */
internal sealed interface ScreenStatus {
    /** Not skipped since the record began. */
    data object NotSkippedYet : ScreenStatus

    data class Skipped(val lessonsSince: Int) : ScreenStatus

    /** Hidden, but its button was not pressed, so the lesson may have been stuck on an empty page. */
    data class PossiblyBroken(val lessonsSince: Int) : ScreenStatus

    /** @property isSeen whether the learner has followed the menu's notice about it. */
    data class Failed(val time: Timestamp, val isSeen: Boolean) : ScreenStatus
}

/** The status of [screen] at the time [now], from all the fixes that skip it together. */
internal fun FixRecord.statusOf(screen: SkippableScreen, now: Timestamp): ScreenStatus {
    val screenStatuses = statuses.filterKeys(screen::isSkippedBy)
    val failure = screenStatuses.filter { (fixName, status) -> status.isStillFailed(statuses.closingStatusOf(fixName)) }
        .mapNotNull { (_, status) -> status.lastFailure }
        .maxByOrNull { it.time }
    val notClosed = screenStatuses.filter { (fixName, status) -> status.isLeftOpen(fixName, statuses.closingStatusOf(fixName), now) }
        .mapNotNull { (_, status) -> status.lastEffect }
        .maxByOrNull { it.time }
    val lastSkip = screenStatuses.values.mapNotNull { it.lastEffect }.maxByOrNull { it.time }
    return when {
        failure != null -> ScreenStatus.Failed(failure.time, failure.isSeen)
        notClosed != null -> ScreenStatus.PossiblyBroken(notClosed.lessonsSince)
        lastSkip != null -> ScreenStatus.Skipped(lastSkip.lessonsSince)
        else -> ScreenStatus.NotSkippedYet
    }
}

/** The screens among [screens] whose failure the learner has not looked at yet. */
internal fun FixRecord.unseenFailures(screens: Set<SkippableScreen>, now: Timestamp): Set<SkippableScreen> =
    screens.filter { (statusOf(it, now) as? ScreenStatus.Failed)?.isSeen == false }.toSet()

/** Whether the fix [fixName] presses a screen's button or ends its sound. Every other fix hides a screen. */
internal fun closesScreen(fixName: String): Boolean = CLOSING_SUFFIXES.any(fixName::endsWith)

/** The status of the fix that closes the screen hidden by [hidingFix], or null if it has never acted. */
private fun Map<String, FixStatus>.closingStatusOf(hidingFix: String): FixStatus? =
    CLOSING_SUFFIXES.firstNotNullOfOrNull { this[hidingFix + it] }

/**
 * Whether the fix has not worked since it failed. A press alone also skips a screen: it can come before the hiding.
 * @param closing the status of the fix that closes the same screen, or null if there is none or it has never acted.
 */
private fun FixStatus.isStillFailed(closing: FixStatus?): Boolean {
    val failedAt = lastFailure?.time ?: return false
    return listOfNotNull(lastEffect, closing?.lastEffect).none { it.time > failedAt }
}

/**
 * Whether the screen that the fix [fixName] hid last is still waiting to be closed at the time [now]. A press after a
 * later lesson closed the screen's next showing. A late press after the same lesson does not count: the learner had
 * probably tapped the button themselves.
 */
private fun FixStatus.isLeftOpen(fixName: String, closing: FixStatus?, now: Timestamp): Boolean {
    if (lastEffect == null || closesScreen(fixName)) return false
    if (Duration.between(lastEffect.time, now) <= CLOSING_TIME) return false
    val press = closing?.lastEffect ?: return true
    val isClosedInTime = Duration.between(lastEffect.time, press.time).abs() <= CLOSING_TIME
    val isClosedLaterLesson = press.time > lastEffect.time && press.lessonsSince < lastEffect.lessonsSince
    return !isClosedInTime && !isClosedLaterLesson
}
