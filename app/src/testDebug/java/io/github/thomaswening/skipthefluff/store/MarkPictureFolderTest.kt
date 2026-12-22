package io.github.thomaswening.skipthefluff.store

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.OffsetDateTime

/** The debug build's picture files ([REQ-036](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-036)). */
class MarkPictureFolderTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val pictures by lazy { MarkPictureFolder(pictureFolder()) }

    @Test
    fun `REQ-036 a picture is named after its mark's time`() {
        // Act
        savePicture(NOON)

        // Assert
        assertEquals(listOf(NOON_PICTURE), pictureNames())
    }

    @Test
    fun `REQ-036 only the pictures of the marks kept stay`() {
        // Arrange
        savePicture(NOON)
        savePicture(LATER)

        // Act
        pictures.keepOnly(listOf(NOON))

        // Assert
        assertEquals(listOf(NOON_PICTURE), pictureNames())
    }

    @Test
    fun `REQ-036 a picture that fails halfway leaves nothing behind`() {
        // Act
        assertThrows(IOException::class.java) {
            pictures.save(NOON) { output ->
                output.write(PICTURE_BYTES)
                false
            }
        }

        // Assert
        assertEquals(emptyList<String>(), pictureNames())
    }

    @Test
    fun `REQ-036 without any picture there is nothing to delete`() {
        // Act
        pictures.keepOnly(listOf(NOON))

        // Assert
        assertEquals(emptyList<String>(), pictureNames())
    }

    private fun savePicture(markTime: OffsetDateTime) = pictures.save(markTime) { output ->
        output.write(PICTURE_BYTES)
        true
    }

    private fun pictureFolder() = File(temporaryFolder.root, "mark-pictures")

    private fun pictureNames(): List<String> = pictureFolder().list().orEmpty().sorted()

    private companion object {
        val NOON: OffsetDateTime = OffsetDateTime.parse("2026-12-22T12:00:05+01:00")
        val LATER: OffsetDateTime = OffsetDateTime.parse("2026-12-22T12:05:00+01:00")
        const val NOON_PICTURE = "2026-12-22T12-00-05+01-00.jpg"
        val PICTURE_BYTES = byteArrayOf(1, 2, 3)
    }
}
