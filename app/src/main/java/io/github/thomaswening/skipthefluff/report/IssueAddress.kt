package io.github.thomaswening.skipthefluff.report

private const val NEW_ISSUE_PAGE = "https://github.com/thomaswening/skip-the-fluff/issues/new"

/**
 * The longest address GitHub's sign-in page takes. A learner who is not signed in is sent there first, with the issue's
 * address encoded a second time inside its own. Tried on 31 December 2026: 6,680 characters worked, 7,329 gave an error.
 */
private const val MAX_LENGTH_AT_SIGN_IN = 6_500

private const val UNRESERVED_PUNCTUATION = "-._~"

/** The address of GitHub's page for a new issue with this [title] and [body] filled in. */
internal fun newIssueAddress(title: String, body: String): String =
    "$NEW_ISSUE_PAGE?title=${percentEncoded(title)}&body=${percentEncoded(body)}"

/** Whether GitHub accepts [address], also from a learner who has to sign in first. */
internal fun isShortEnough(address: String): Boolean = percentEncoded(address).length <= MAX_LENGTH_AT_SIGN_IN

/**
 * [text] as it appears inside an address. Written here because java.net, which has such a function, is reserved for the
 * update check (NetworkAccessTest).
 */
internal fun percentEncoded(text: String): String = text.encodeToByteArray().joinToString("") { byte ->
    val character = byte.toInt().toChar()
    if (character in 'a'..'z' || character in 'A'..'Z' || character in '0'..'9' || character in UNRESERVED_PUNCTUATION) {
        character.toString()
    } else {
        "%%%02X".format(byte)
    }
}
