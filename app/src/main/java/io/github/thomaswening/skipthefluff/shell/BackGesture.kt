package io.github.thomaswening.skipthefluff.shell

/** The path of the learning path, the page the website shows after sign-in. */
private const val LEARNING_PATH = "/learn"

/**
 * Whether Android's back gesture goes back one page in the website (true) or closes the app (false),
 * as [REQ-037](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-037)
 * asks: back in the website's history, except on the learning path, which closes the app.
 * During a lesson, [backGestureAction] never closes the app.
 *
 * @param path the path of the page shown, e.g. `/learn` or `/lesson`, or null if it has none.
 * @param canGoBack whether the WebView has an earlier page in its history.
 */
internal fun goesBackInWebsite(path: String?, canGoBack: Boolean): Boolean =
    canGoBack && !isLearningPath(path)

private fun isLearningPath(path: String?): Boolean =
    path?.trimEnd('/') == LEARNING_PATH

/** What Android's back gesture does ([REQ-037](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-037)). */
internal enum class BackAction {
    /** Goes back one page in the website. During a lesson the website asks first, where the learner would lose something. */
    GO_BACK,

    /** Does nothing: a lesson is shown with no earlier page, and only the lesson's own close control ends it. */
    STAY,

    /** Leaves the gesture to Android, which closes the app. */
    CLOSE_APP,
}

/**
 * What the back gesture does on the page shown. While a lesson is shown it goes back in the website, which asks
 * before it ends a lesson the learner has made progress in. It never closes the app then
 * ([REQ-037](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-037)).
 *
 * @param path the path of the page shown, or null if it has none.
 * @param canGoBack whether the WebView has an earlier page in its history.
 * @param lessonShown whether the fix engine reported a lesson on screen.
 */
internal fun backGestureAction(path: String?, canGoBack: Boolean, lessonShown: Boolean): BackAction = when {
    lessonShown && canGoBack -> BackAction.GO_BACK
    lessonShown -> BackAction.STAY
    goesBackInWebsite(path, canGoBack) -> BackAction.GO_BACK
    else -> BackAction.CLOSE_APP
}
