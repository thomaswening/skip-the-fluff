package io.github.thomaswening.skipthefluff.store

/**
 * A screen of the website that the app can skip, with one switch in the settings
 * ([REQ-018](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-018)).
 * What the learner sees as one screen can have several fix files, e.g. one that hides it and one that presses its
 * button. They are switched together: hiding a screen without pressing its button could leave a lesson stuck.
 * Listed in the order the settings show them.
 *
 * @property id the screen's name in the store's file. It never changes, or the learner's choice would be lost.
 * @property fixPrefix how the names of the screen's fixes start.
 * @property place where the website shows the screen.
 */
internal enum class SkippableScreen(val id: String, private val fixPrefix: String, val place: Place = Place.AFTER_LESSON) {
    DAILY_QUESTS("dailyQuests", "req-050-"),
    CHEST_REWARD("chestReward", "req-051-"),
    SCORE_PROGRESS("scoreProgress", "req-055-"),
    UNIT_COMPLETE("unitComplete", "req-056-"),
    BADGE_PROGRESS("badgeProgress", "req-057-"),
    LEGENDARY_OFFER("legendaryOffer", "req-052-"),
    STREAK("streak", "req-007-"),
    LEADERBOARD("leaderboard", "req-006-"),
    FRIEND_ACHIEVEMENT("friendAchievement", "req-054-", Place.LEARNING_PATH),
    APP_PROMPT("appPrompt", "req-005-", Place.LEARNING_PATH),
    LISTENING_LESSON("listeningLesson", "req-010-", Place.DURING_LESSON),
    ;

    /** Where the website shows a screen: one group of switches each. */
    enum class Place { AFTER_LESSON, LEARNING_PATH, DURING_LESSON }

    /** Whether the fix [fixName] is one of those that skip this screen. */
    fun isSkippedBy(fixName: String): Boolean = fixName.startsWith(fixPrefix)
}
