package io.github.thomaswening.skipthefluff.store

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.PixelCopy
import android.view.Window
import java.io.File
import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors

private const val LOG_TAG = "SkipTheFluff"

/** Read by tools/read_fix_record.py too, below files/ in the app's private storage. */
private const val PICTURE_FOLDER = "mark-pictures"

/** Text stays legible, at a fraction of a PNG's size and writing time. */
private const val JPEG_QUALITY = 85

// One thread, so that a picture is written before a later removal of its mark looks for it. It outlives the window.
private val pictureThread = Executors.newSingleThreadExecutor()

/** The debug build takes a picture at each mark ([REQ-036](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-036)). */
internal fun markPictures(context: Context): MarkPictures? =
    WindowPictures(MarkPictureFolder(File(context.applicationContext.filesDir, PICTURE_FOLDER)))

/**
 * Pictures of the app's window alone: no status bar, no notification and no pop-up, which is a window of its own.
 */
private class WindowPictures(private val folder: MarkPictureFolder) : MarkPictures {
    override fun take(window: Window): TakenPicture {
        val copy = copyOf(window)
        return TakenPicture { markTime -> pictureThread.execute { save(copy, markTime) } }
    }

    override fun keepOnly(markTimes: List<Timestamp>) = pictureThread.execute { folder.keepOnly(markTimes) }

    /** What [window] shows now, once Android has copied it, or null if it could not be copied. */
    private fun copyOf(window: Window): CompletableFuture<Bitmap?> {
        val copy = CompletableFuture<Bitmap?>()
        try {
            val bitmap = Bitmap.createBitmap(window.decorView.width, window.decorView.height, Bitmap.Config.ARGB_8888)
            val onCopied = PixelCopy.OnPixelCopyFinishedListener { result -> copy.complete(bitmap.takeIf { result == PixelCopy.SUCCESS }) }
            PixelCopy.request(window, bitmap, onCopied, Handler(Looper.getMainLooper()))
        } catch (nothingDrawn: IllegalArgumentException) {
            Log.w(LOG_TAG, "The window has nothing to take a picture of", nothingDrawn)
            copy.complete(null)
        }
        return copy
    }

    private fun save(copy: CompletableFuture<Bitmap?>, markTime: Timestamp) {
        val bitmap = copy.join()
        if (bitmap == null) {
            Log.w(LOG_TAG, "No picture could be taken for the mark")
            return
        }
        try {
            folder.save(markTime) { output -> bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output) }
        } catch (notWritten: IOException) {
            Log.w(LOG_TAG, "The mark's picture could not be written", notWritten)
        }
    }
}
