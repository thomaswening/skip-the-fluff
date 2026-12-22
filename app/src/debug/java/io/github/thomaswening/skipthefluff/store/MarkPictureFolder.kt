package io.github.thomaswening.skipthefluff.store

import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.time.format.DateTimeFormatter

/**
 * The folder with one picture per mark, each named after its mark's time, e.g. `2026-12-22T14-29-05+01-00.jpg`.
 * Marks never share a time ([FixRecord.afterMark]), so neither do pictures share a name.
 */
internal class MarkPictureFolder(private val folder: File) {
    /**
     * Saves the picture that [writePicture] writes for the mark taken at [markTime]. [writePicture] returns whether it succeeded.
     * @throws IOException if the picture could not be written. No part of it is left behind.
     */
    fun save(markTime: Timestamp, writePicture: (OutputStream) -> Boolean) {
        folder.mkdirs()
        val file = File(folder, pictureName(markTime))
        try {
            val isWritten = file.outputStream().use(writePicture)
            if (!isWritten) throw IOException("The picture could not be encoded")
        } catch (notWritten: IOException) {
            file.delete()
            throw notWritten
        }
    }

    /** Deletes every picture but those of the marks taken at [markTimes]. */
    fun keepOnly(markTimes: List<Timestamp>) {
        val keptNames = markTimes.map(::pictureName).toSet()
        folder.listFiles().orEmpty().filterNot { it.name in keptNames }.forEach(File::delete)
    }

    // The mark's time as the store writes it, without the colons, which a file name on Windows cannot hold.
    // tools/read_fix_record.py builds the same name.
    private fun pictureName(markTime: Timestamp) = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(markTime).replace(':', '-') + ".jpg"
}
