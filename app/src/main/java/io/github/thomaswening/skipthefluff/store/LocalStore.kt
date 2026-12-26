package io.github.thomaswening.skipthefluff.store

import android.content.Context
import android.util.Log
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import io.github.thomaswening.skipthefluff.bridge.EngineMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.DateTimeException

private const val LOG_TAG = "SkipTheFluff"

/** Read by tools/read_fix_record.py too, below files/datastore/ in the app's private storage. */
private const val STORE_FILE = "store.json"

/**
 * Everything the app keeps on the phone, one typed document. A debug build keeps [MarkPictures] beside it
 * ([ADR-0006](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0006-structure-and-build.md), point 5).
 * Every property has a default, so a file written by an older release still loads.
 */
@Serializable
internal data class StoreDocument(val fixRecord: FixRecord = FixRecord(), val settings: AppSettings = AppSettings())

internal object StoreDocumentSerializer : Serializer<StoreDocument> {
    // Unknown fields are skipped and an unknown answer becomes none, so another release's file still loads.
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    override val defaultValue = StoreDocument()

    override suspend fun readFrom(input: InputStream): StoreDocument = try {
        json.decodeFromString(StoreDocument.serializer(), input.readBytes().decodeToString())
    } catch (malformed: SerializationException) {
        throw CorruptionException("The store is not a store document", malformed)
    } catch (malformedTime: DateTimeException) {
        throw CorruptionException("The store holds a malformed time", malformedTime)
    }

    override suspend fun writeTo(t: StoreDocument, output: OutputStream) =
        output.write(json.encodeToString(StoreDocument.serializer(), t).encodeToByteArray())
}

// A file that cannot be read is replaced by an empty document: losing the record is better than an app that does not start.
private val Context.storeDocument: DataStore<StoreDocument> by dataStore(
    fileName = STORE_FILE,
    serializer = StoreDocumentSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler { StoreDocument() },
)

// Outlives the window, so a message that arrives just before the window closes is still written. On the main
// thread, so messages are queued in the order they arrive; DataStore itself writes on a background thread.
private val storeScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

/**
 * The app's local store. Nothing in it leaves the phone ([REQ-020](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-020)).
 *
 * @param onMarksChanged called with the times of the marks kept, after one was added or removed.
 */
internal class LocalStore(context: Context, private val onMarksChanged: (markTimes: List<Timestamp>) -> Unit) {
    private val document = context.applicationContext.storeDocument

    /** The learner's settings, or the default ones if the phone cannot read them now. */
    suspend fun settings(): AppSettings = try {
        document.data.first().settings
    } catch (notRead: IOException) {
        Log.w(LOG_TAG, "The settings could not be read", notRead)
        AppSettings()
    }

    /** Saves [settings], then calls [onResult] with whether that worked. */
    fun saveSettings(settings: AppSettings, onResult: (isSaved: Boolean) -> Unit) {
        storeScope.launch { onResult(updatedDocument { it.copy(settings = settings) } != null) }
    }

    /** Adds [message] with the current time to the fix record. */
    fun record(message: EngineMessage) {
        val time = currentTimestamp()
        storeScope.launch {
            updatedDocument { it.copy(fixRecord = it.fixRecord.afterMessage(message, time, it.settings::isSwitchedOn)) }
        }
    }

    /** Marks the current moment, then calls [onResult] with the question to ask about it, or null if the mark was not saved. */
    fun mark(onResult: (MarkQuestion?) -> Unit) {
        val time = currentTimestamp()
        storeScope.launch {
            val record = updatedMarks { it.afterMark(time) }
            onResult(record?.let { MarkQuestion(it.marks.last().time, it.answersAt(time)) })
        }
    }

    /** Adds [answer] to the mark taken at [markTime], then calls [onResult] with whether it was saved. */
    fun answer(markTime: Timestamp, answer: MarkAnswer, onResult: (isSaved: Boolean) -> Unit) {
        storeScope.launch { onResult(updatedFixRecord { it.afterAnswer(markTime, answer) } != null) }
    }

    /** Removes the mark taken at [markTime], then calls [onResult] with whether that was saved. */
    fun removeMark(markTime: Timestamp, onResult: (isSaved: Boolean) -> Unit) {
        storeScope.launch { onResult(updatedMarks { it.afterRemoval(markTime) } != null) }
    }

    /** As [updatedFixRecord], for a [change] that adds or removes a mark. */
    private suspend fun updatedMarks(change: (FixRecord) -> FixRecord): FixRecord? {
        val record = updatedFixRecord(change)
        if (record != null) onMarksChanged(record.marks.map { it.time })
        return record
    }

    private suspend fun updatedFixRecord(change: (FixRecord) -> FixRecord): FixRecord? =
        updatedDocument { it.copy(fixRecord = change(it.fixRecord)) }?.fixRecord

    /** The changed document, or null if it could not be saved. A full disk must not end the lesson, so it is only logged. */
    private suspend fun updatedDocument(change: (StoreDocument) -> StoreDocument): StoreDocument? = try {
        document.updateData(change)
    } catch (notWritten: IOException) {
        Log.w(LOG_TAG, "The store could not be written", notWritten)
        null
    }
}

/** What to ask about the mark taken at [markTime]: the [answers] in the order to show them. */
internal data class MarkQuestion(val markTime: Timestamp, val answers: List<MarkAnswer>)
