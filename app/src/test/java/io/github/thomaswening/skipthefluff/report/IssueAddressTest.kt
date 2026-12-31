package io.github.thomaswening.skipthefluff.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** [REQ-033](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-033). */
class IssueAddressTest {
    @Test
    fun `REQ-033 the address opens a new issue in the project's repository`() {
        // Act
        val address = newIssueAddress(title = "a", body = "b")

        // Assert
        assertEquals("https://github.com/thomaswening/skip-the-fluff/issues/new?title=a&body=b", address)
    }

    @Test
    fun `REQ-033 characters with a meaning in an address are encoded`() {
        // Act
        val address = newIssueAddress(title = "50 % & #1?", body = "a+b=c\nÜ")

        // Assert
        assertEquals("title=50%20%25%20%26%20%231%3F&body=a%2Bb%3Dc%0A%C3%9C", address.substringAfter('?'))
    }

    @Test
    fun `REQ-033 an address that GitHub accepted is short enough`() {
        // Assert
        assertTrue(isShortEnough("a".repeat(6_500)))
    }

    @Test
    fun `REQ-033 a sign carries the length it has after the second encoding`() {
        // Assert
        assertFalse(isShortEnough("%".repeat(2_200)))
    }
}
