package io.github.thomaswening.skipthefluff.screens

import io.github.thomaswening.skipthefluff.R
import io.github.thomaswening.skipthefluff.store.MarkAnswer
import io.github.thomaswening.skipthefluff.store.SkippableScreen

/** The screen's name as a title of its own, e.g. "Chest with a reward". */
internal val SkippableScreen.title: Int
    get() = when (this) {
        SkippableScreen.DAILY_QUESTS -> R.string.screen_daily_quests
        SkippableScreen.CHEST_REWARD -> R.string.screen_chest_reward
        SkippableScreen.SCORE_PROGRESS -> R.string.screen_score_progress
        SkippableScreen.UNIT_COMPLETE -> R.string.screen_unit_complete
        SkippableScreen.BADGE_PROGRESS -> R.string.screen_badge_progress
        SkippableScreen.LEGENDARY_OFFER -> R.string.screen_legendary_offer
        SkippableScreen.FRIEND_ACHIEVEMENT -> R.string.screen_friend_achievement
        SkippableScreen.STREAK -> R.string.screen_streak
        SkippableScreen.LEADERBOARD -> R.string.screen_leaderboard
        SkippableScreen.APP_PROMPT -> R.string.screen_app_prompt
        SkippableScreen.LISTENING_LESSON -> R.string.screen_listening_lesson
    }

/** The screen's name inside a sentence, e.g. "the chest". */
internal val SkippableScreen.nameInSentence: Int
    get() = when (this) {
        SkippableScreen.DAILY_QUESTS -> R.string.screen_daily_quests_in_sentence
        SkippableScreen.CHEST_REWARD -> R.string.screen_chest_reward_in_sentence
        SkippableScreen.SCORE_PROGRESS -> R.string.screen_score_progress_in_sentence
        SkippableScreen.UNIT_COMPLETE -> R.string.screen_unit_complete_in_sentence
        SkippableScreen.BADGE_PROGRESS -> R.string.screen_badge_progress_in_sentence
        SkippableScreen.LEGENDARY_OFFER -> R.string.screen_legendary_offer_in_sentence
        SkippableScreen.FRIEND_ACHIEVEMENT -> R.string.screen_friend_achievement_in_sentence
        SkippableScreen.STREAK -> R.string.screen_streak_in_sentence
        SkippableScreen.LEADERBOARD -> R.string.screen_leaderboard_in_sentence
        SkippableScreen.APP_PROMPT -> R.string.screen_app_prompt_in_sentence
        SkippableScreen.LISTENING_LESSON -> R.string.screen_listening_lesson_in_sentence
    }

/** What the learner can say was wrong: a screen's title, or one of the answers that name none. */
internal val MarkAnswer.label: Int
    get() = when (this) {
        MarkAnswer.STUCK -> R.string.mark_answer_stuck
        MarkAnswer.NEW_DISTRACTION -> R.string.mark_answer_new_distraction
        MarkAnswer.SOMETHING_ELSE -> R.string.mark_answer_something_else
        else -> checkNotNull(screen) { "$this names no screen and has no text" }.title
    }
