package io.github.thomaswening.skipthefluff.store

import android.view.Window

/**
 * Pictures of what was on screen at each mark, in a debug build only
 * ([REQ-036](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-036)).
 * Each build type has its own `markPictures` function: src/debug returns the implementation, src/release returns null,
 * so a release holds no code that takes a picture.
 */
internal interface MarkPictures {
    /** Takes a picture of what [window] shows now. It is kept only once it is saved for its mark. */
    fun take(window: Window): TakenPicture

    /** Deletes every picture whose mark is not among those taken at [markTimes], because it was removed or dropped. */
    fun keepOnly(markTimes: List<Timestamp>)
}

/** A picture that waits for its mark to be saved. Dropped, it leaves nothing behind. */
internal fun interface TakenPicture {
    /** Saves the picture for the mark taken at [markTime], in the background. A failure is only logged. */
    fun saveFor(markTime: Timestamp)
}
