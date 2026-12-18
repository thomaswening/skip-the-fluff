package io.github.thomaswening.skipthefluff.bridge

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * A message from the fix engine to the app ([ADR-0002](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0002-fix-engine.md), point 6).
 * A closed type: only [parseEngineMessage] creates one, so nothing of the page's content reaches the app
 * ([ADR-0006](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0006-structure-and-build.md), point 4).
 */
sealed interface EngineMessage {
    /** A fix hid at least one element it had not hidden before. */
    data class FixTookEffect internal constructor(val fixName: String) : EngineMessage

    /**
     * A fix threw and is switched off for the rest of the page
     * ([REQ-042](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-042)).
     * @property errorKind the name of the error's type, e.g. `SyntaxError`, never its message.
     */
    data class FixFailed internal constructor(val fixName: String, val errorKind: String) : EngineMessage

    /**
     * A lesson is now on screen ([REQ-013](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-013),
     * [REQ-037](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-037)).
     */
    data object LessonStarted : EngineMessage

    /** The lesson is no longer on screen. */
    data object LessonEnded : EngineMessage
}

/** The message types, as the engine's MessageType names them. */
private const val TYPE_FIX_TOOK_EFFECT = "fixTookEffect"
private const val TYPE_FIX_FAILED = "fixFailed"
private const val TYPE_LESSON_STARTED = "lessonStarted"
private const val TYPE_LESSON_ENDED = "lessonEnded"

private const val FIELD_TYPE = "type"
private const val FIELD_FIX = "fix"
private const val FIELD_ERROR_KIND = "errorKind"

/** A fix's name is its file name without `.json`, e.g. `req-005-app-prompt`: lower-case words joined by hyphens. */
private val FIX_NAME = Regex("[a-z0-9]+(-[a-z0-9]+)*")

/** An error kind is the name of a JavaScript error type, e.g. `TypeError`, or `unknown`. */
private val ERROR_KIND = Regex("[A-Za-z]+")

/** Longer names are no fix's or error type's, so a message carrying one is dropped. */
private const val MAX_NAME_LENGTH = 64

/**
 * The message the engine sent as [text], or null for anything else: text that is not JSON, an unknown
 * type, a missing or extra field, or a field that does not look like a fix's name or an error type's name.
 * Dropping instead of trimming keeps page content out of the app even if the page imitates the engine.
 */
fun parseEngineMessage(text: String): EngineMessage? {
    val fields = runCatching { Json.parseToJsonElement(text) }.getOrNull() as? JsonObject ?: return null
    val type = fields.stringField(FIELD_TYPE)
    if (type == TYPE_LESSON_STARTED || type == TYPE_LESSON_ENDED) return lessonMessage(type, fields)
    val fixName = fields.stringField(FIELD_FIX)?.takeIf(::isFixName) ?: return null
    return when (type) {
        TYPE_FIX_TOOK_EFFECT -> fields.takeIf { it.keys == setOf(FIELD_TYPE, FIELD_FIX) }
            ?.let { EngineMessage.FixTookEffect(fixName) }
        TYPE_FIX_FAILED -> {
            val errorKind = fields.stringField(FIELD_ERROR_KIND)?.takeIf(::isErrorKind) ?: return null
            fields.takeIf { it.keys == setOf(FIELD_TYPE, FIELD_FIX, FIELD_ERROR_KIND) }
                ?.let { EngineMessage.FixFailed(fixName, errorKind) }
        }
        else -> null
    }
}

/** A lesson message carries its type and nothing else. */
private fun lessonMessage(type: String, fields: JsonObject): EngineMessage? = when {
    fields.keys != setOf(FIELD_TYPE) -> null
    type == TYPE_LESSON_STARTED -> EngineMessage.LessonStarted
    else -> EngineMessage.LessonEnded
}

private fun JsonObject.stringField(name: String): String? =
    (this[name] as? JsonPrimitive)?.takeIf(JsonPrimitive::isString)?.content

private fun isFixName(text: String) = text.length <= MAX_NAME_LENGTH && FIX_NAME.matches(text)

private fun isErrorKind(text: String) = text.length <= MAX_NAME_LENGTH && ERROR_KIND.matches(text)
