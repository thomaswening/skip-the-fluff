package io.github.thomaswening.skipthefluff.bridge

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The origins the fix engine runs in and the message listener accepts messages from: the website and its
 * subdomains, over HTTPS only ([ADR-0002](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0002-fix-engine.md), points 1 and 6).
 */
val ENGINE_ORIGINS: Set<String> = setOf("https://duolingo.com", "https://*.duolingo.com")

/** The name under which the message listener appears in the page. The same as APP_CHANNEL_NAME in fix-engine.js. */
const val APP_CHANNEL_NAME = "skipTheFluffApp"

/** The file in fixes/ that holds the exercise markers. It is no fix. */
const val EXERCISE_MARKERS_FILE = "exercise-markers.json"

/** The file in fixes/ that holds the lesson markers. It is no fix. */
const val LESSON_MARKERS_FILE = "lesson-markers.json"

/** The files in fixes/ that are no fix. */
val MARKER_FILES: Set<String> = setOf(EXERCISE_MARKERS_FILE, LESSON_MARKERS_FILE)

/** What the name of every file in fixes/ ends with. A fix is named after its file without it. */
internal const val FIX_FILE_EXTENSION = ".json"

/**
 * The script the WebView runs before the website's own: the engine wrapped in a function, so nothing in it
 * becomes a global of the page, and started with its configuration. The wrapping is the one fix-engine.js
 * describes in its header.
 *
 * @param engineSource the text of fix-engine.js.
 * @param exerciseMarkersJson the text of fixes/exercise-markers.json, or null if the app has none.
 * @param lessonMarkersJson the text of fixes/lesson-markers.json, or null if the app has none: then no lesson is ever reported.
 * @param fixFiles the switched-on fix files: file name, e.g. `req-005-app-prompt.json`, to its text.
 */
fun fixEngineScript(engineSource: String, exerciseMarkersJson: String?, lessonMarkersJson: String?, fixFiles: Map<String, String>): String =
    "(function () {\n$engineSource\nstartFixEngine(${engineConfigurationJson(exerciseMarkersJson, lessonMarkersJson, fixFiles)});\n})();"

/**
 * The engine's configuration, `{ exerciseMarkers, lessonMarkers, fixes }`, each fix with its file name without `.json` as
 * `name`. IF there are no exercise markers, THEN no fix is passed: the guard could not see an exercise, and
 * a screen that cannot be told from an exercise must be left alone
 * ([REQ-012](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-012)).
 * The files were checked when the app was built, so a file that does not parse here is a bug that stops the app.
 */
internal fun engineConfigurationJson(exerciseMarkersJson: String?, lessonMarkersJson: String?, fixFiles: Map<String, String>): String {
    val exerciseMarkers = markerList(exerciseMarkersJson)
    val lessonMarkers = markerList(lessonMarkersJson)
    val fixes = if (exerciseMarkers.isEmpty()) {
        emptyList()
    } else {
        fixFiles.toSortedMap().filterKeys { it !in MARKER_FILES }.map { (fileName, text) -> namedFix(fileName, text) }
    }
    val configuration = JsonObject(mapOf("exerciseMarkers" to exerciseMarkers, "lessonMarkers" to lessonMarkers, "fixes" to JsonArray(fixes)))
    return configuration.toString()
}

private fun markerList(json: String?): JsonArray = json?.let { Json.parseToJsonElement(it) as JsonArray } ?: JsonArray(emptyList())

private fun namedFix(fileName: String, text: String): JsonObject {
    val fix = Json.parseToJsonElement(text) as JsonObject
    return JsonObject(fix + ("name" to JsonPrimitive(fileName.removeSuffix(FIX_FILE_EXTENSION))))
}
