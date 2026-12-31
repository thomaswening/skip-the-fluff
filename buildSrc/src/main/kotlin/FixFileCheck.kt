import groovy.json.JsonSlurperClassic

/**
 * The check of the fix files at build time ([ADR-0002](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0002-fix-engine.md), point 5):
 * a malformed fix file fails the build instead of failing on the phone. What each rule means and the cases
 * it reports: https://github.com/thomaswening/skip-the-fluff/blob/main/docs/development.md#fix-file-check.
 */

/** The file that holds the exercise markers. It is no fix. */
const val EXERCISE_MARKERS_FILE = "exercise-markers.json"

/** The file that holds the lesson markers. It is no fix. */
const val LESSON_MARKERS_FILE = "lesson-markers.json"

private val MARKER_FILES = setOf(EXERCISE_MARKERS_FILE, LESSON_MARKERS_FILE)

private const val END_AUDIO = "endAudio"

/** The actions the engine has built ([ADR-0002](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0002-fix-engine.md), point 4; [ADR-0008](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0008-ending-audio.md)). */
private val BUILT_ACTIONS = setOf("hide", "press", END_AUDIO)

/** The one requirement whose fixes may end a sound ([REQ-012](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-012)). */
private const val END_AUDIO_REQUIREMENT = "REQ-010"

/** A fix's file name: `req-`, the requirement's number, then lower-case words joined by hyphens. */
private val FIX_FILE_NAME = Regex("req-(\\d{3})(-[a-z0-9]+)+\\.json")

private val REQUIREMENT_ID = Regex("REQ-\\d{3}")

private val FIX_FIELDS = setOf("requirement", "disputed", "markers", "action")
private val END_AUDIO_FIELDS = setOf("audio", "cover")
private const val WAITING_INDICATOR_FIELD = "waitingIndicator"
private val MARKER_FIELDS = setOf("selector", "text", "visible")

/**
 * Every problem in the files of fixes/, each as one line that names the file; empty when all are well-formed.
 *
 * @param files every `.json` file of fixes/: file name to text.
 * @param requirementIds the IDs defined in docs/requirements.md, e.g. `REQ-` and three digits.
 */
fun fixFileProblems(files: Map<String, String>, requirementIds: Set<String>): List<String> {
    val problems = mutableListOf<String>()
    if (files.keys.any { it !in MARKER_FILES } && EXERCISE_MARKERS_FILE !in files) {
        problems += "$EXERCISE_MARKERS_FILE: missing; without it no fix may act (REQ-012)"
    }
    for ((fileName, text) in files.toSortedMap()) {
        val json = parseJsonOrNull(text)
        val fileProblems = when {
            json == null -> listOf("not valid JSON")
            fileName in MARKER_FILES -> markerFileProblems(json)
            else -> fixProblems(fileName, json, requirementIds)
        }
        problems += fileProblems.map { "$fileName: $it" }
    }
    return problems
}

private fun markerFileProblems(json: Any): List<String> {
    val markers = json as? List<*> ?: return listOf("must be a list of markers")
    if (markers.isEmpty()) return listOf("must hold at least one marker")
    return markerListProblems(markers)
}

private fun fixProblems(fileName: String, json: Any, requirementIds: Set<String>): List<String> {
    val fix = json as? Map<*, *> ?: return listOf("must be an object")
    val problems = mutableListOf<String>()
    val fileNameMatch = FIX_FILE_NAME.matchEntire(fileName)
    if (fileNameMatch == null) problems += "file name must look like req-005-app-prompt.json"
    val endsAudio = fix["action"] == END_AUDIO
    val requiredFields = if (endsAudio) FIX_FIELDS + END_AUDIO_FIELDS else FIX_FIELDS
    val allowedFields = if (endsAudio) requiredFields + WAITING_INDICATOR_FIELD else requiredFields
    val unknownFields = fix.keys.map(Any?::toString).toSet() - allowedFields
    if (unknownFields.isNotEmpty()) problems += "unknown fields: ${unknownFields.sorted().joinToString()}"
    val missingFields = requiredFields - fix.keys.map(Any?::toString).toSet()
    if (missingFields.isNotEmpty()) problems += "missing fields: ${missingFields.sorted().joinToString()}"

    val requirement = fix["requirement"] as? String
    when {
        requirement == null || !REQUIREMENT_ID.matches(requirement) -> if ("requirement" in fix) problems += "requirement must look like REQ-005"
        requirement !in requirementIds -> problems += "requirement $requirement is not defined in docs/requirements.md"
        fileNameMatch != null && requirement != "REQ-${fileNameMatch.groupValues[1]}" -> problems += "file name must start with req-${requirement.removePrefix("REQ-")}"
    }
    fix["disputed"]?.let { if (it !is Boolean) problems += "disputed must be true or false" }
    fix["markers"]?.let { markers ->
        when {
            markers !is List<*> -> problems += "markers must be a list"
            markers.isEmpty() -> problems += "markers must hold at least one marker"
            else -> problems += markerListProblems(markers)
        }
    }
    fix["action"]?.let { if (it !in BUILT_ACTIONS) problems += "action must be one of: ${BUILT_ACTIONS.joinToString()}" }
    if (endsAudio) problems += endAudioProblems(fix)
    return problems
}

private fun endAudioProblems(fix: Map<*, *>): List<String> {
    val problems = mutableListOf<String>()
    if (fix["requirement"] != END_AUDIO_REQUIREMENT) problems += "action $END_AUDIO is allowed for $END_AUDIO_REQUIREMENT only (REQ-012)"
    fix["audio"]?.let { if ((it as? String).isNullOrBlank()) problems += "audio must be a text that is not empty" }
    fix["cover"]?.let { cover ->
        val isSelectorList = cover is List<*> && cover.isNotEmpty() && cover.all { !(it as? String).isNullOrBlank() }
        if (!isSelectorList) problems += "cover must be a list of selectors"
    }
    fix[WAITING_INDICATOR_FIELD]?.let { if (it !is Boolean) problems += "$WAITING_INDICATOR_FIELD must be true or false" }
    return problems
}

private fun markerListProblems(markers: List<*>): List<String> =
    markers.flatMapIndexed { index, marker -> markerProblems(marker).map { "marker ${index + 1}: $it" } }

private fun markerProblems(json: Any?): List<String> {
    val marker = json as? Map<*, *> ?: return listOf("must be an object")
    val problems = mutableListOf<String>()
    val unknownFields = marker.keys.map(Any?::toString).toSet() - MARKER_FIELDS
    if (unknownFields.isNotEmpty()) problems += "unknown fields: ${unknownFields.sorted().joinToString()}"
    if ((marker["selector"] as? String).isNullOrBlank()) problems += "selector must be a text that is not empty"
    if ("text" in marker && (marker["text"] as? String).isNullOrBlank()) problems += "text, if given, must be a text that is not empty"
    if ("visible" in marker && marker["visible"] !is Boolean) problems += "visible, if given, must be true or false"
    return problems
}

/** The parsed JSON as maps, lists, strings, numbers and booleans, or null if the text is not JSON. Gradle ships this parser; its classic version refuses truncated text, which the newer one accepts. */
private fun parseJsonOrNull(text: String): Any? = runCatching { JsonSlurperClassic().parseText(text) }.getOrNull()
