package io.github.thomaswening.skipthefluff.store

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * What the learner may say was wrong when they mark a problem, a fixed list so that no page content or typed
 * text enters the record ([REQ-036](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-036)).
 * Listed in the order the pop-up shows them.
 *
 * @property screen the screen the answer names, or null for an answer that names none.
 */
@Serializable
internal enum class MarkAnswer(val screen: SkippableScreen? = null) {
    @SerialName("dailyQuests")
    DAILY_QUESTS(SkippableScreen.DAILY_QUESTS),

    @SerialName("chestReward")
    CHEST_REWARD(SkippableScreen.CHEST_REWARD),

    @SerialName("scoreProgress")
    SCORE_PROGRESS(SkippableScreen.SCORE_PROGRESS),

    @SerialName("unitComplete")
    UNIT_COMPLETE(SkippableScreen.UNIT_COMPLETE),

    @SerialName("badgeProgress")
    BADGE_PROGRESS(SkippableScreen.BADGE_PROGRESS),

    @SerialName("legendaryOffer")
    LEGENDARY_OFFER(SkippableScreen.LEGENDARY_OFFER),

    @SerialName("friendAchievement")
    FRIEND_ACHIEVEMENT(SkippableScreen.FRIEND_ACHIEVEMENT),

    @SerialName("streak")
    STREAK(SkippableScreen.STREAK),

    @SerialName("leaderboard")
    LEADERBOARD(SkippableScreen.LEADERBOARD),

    @SerialName("appPrompt")
    APP_PROMPT(SkippableScreen.APP_PROMPT),

    @SerialName("stuck")
    STUCK,

    @SerialName("newDistraction")
    NEW_DISTRACTION,

    @SerialName("somethingElse")
    SOMETHING_ELSE,
    ;

    /** Whether this answer names the screen that the fix [fixName] removes. */
    fun isScreenOf(fixName: String): Boolean = screen?.isSkippedBy(fixName) == true
}
