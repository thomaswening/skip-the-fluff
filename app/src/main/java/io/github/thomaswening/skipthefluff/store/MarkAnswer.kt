package io.github.thomaswening.skipthefluff.store

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * What the learner may say was wrong when they mark a problem, a fixed list so that no page content or typed
 * text enters the record ([REQ-036](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-036)).
 * Listed in the order the pop-up shows them.
 *
 * @property fixPrefix how the names of the screen's fixes start, or null for an answer that names no screen.
 */
@Serializable
internal enum class MarkAnswer(val fixPrefix: String? = null) {
    @SerialName("dailyQuests")
    DAILY_QUESTS("req-050-"),

    @SerialName("chestReward")
    CHEST_REWARD("req-051-"),

    @SerialName("scoreProgress")
    SCORE_PROGRESS("req-055-"),

    @SerialName("unitComplete")
    UNIT_COMPLETE("req-056-"),

    @SerialName("badgeProgress")
    BADGE_PROGRESS("req-057-"),

    @SerialName("legendaryOffer")
    LEGENDARY_OFFER("req-052-"),

    @SerialName("friendAchievement")
    FRIEND_ACHIEVEMENT("req-054-"),

    @SerialName("streak")
    STREAK("req-007-"),

    @SerialName("leaderboard")
    LEADERBOARD("req-006-"),

    @SerialName("appPrompt")
    APP_PROMPT("req-005-"),

    @SerialName("stuck")
    STUCK,

    @SerialName("newDistraction")
    NEW_DISTRACTION,

    @SerialName("somethingElse")
    SOMETHING_ELSE,
    ;

    /** Whether this answer names the screen that the fix [fixName] removes. */
    fun isScreenOf(fixName: String): Boolean = fixPrefix != null && fixName.startsWith(fixPrefix)
}
