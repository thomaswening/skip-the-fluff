package io.github.thomaswening.skipthefluff.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.verify.assertFalse
import org.junit.Test

/**
 * Architecture test for the rule "a release takes no pictures of the screen"
 * ([REQ-036](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-036), [REQ-033](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-033)).
 * Only files in src/debug, which a release does not contain, may name one of Android's ways to take one.
 */
class ScreenPictureTest {
    @Test
    fun `REQ-036 only the debug build can take a picture of the screen`() {
        Konsist.scopeFromProduction()
            .files
            .filterNot { it.sourceSetName == DEBUG_SOURCE_SET }
            .assertFalse(additionalMessage = "Only src/$DEBUG_SOURCE_SET takes pictures of the screen.") { file ->
                SCREEN_PICTURES.any(file.text::contains)
            }
    }

    private companion object {
        const val DEBUG_SOURCE_SET = "debug"
        val SCREEN_PICTURES = listOf(
            "PixelCopy", // copies what a window shows
            "drawToBitmap", // draws a view into a picture
            "Canvas(", // a view drawn on a picture's canvas ends up in the picture
            "MediaProjection", // records the whole screen
        )
    }
}
