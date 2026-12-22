package io.github.thomaswening.skipthefluff.store

import android.content.Context

/** A release takes no pictures ([REQ-036](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-036)). */
@Suppress("UNUSED_PARAMETER") // the debug build's function needs it
internal fun markPictures(context: Context): MarkPictures? = null
