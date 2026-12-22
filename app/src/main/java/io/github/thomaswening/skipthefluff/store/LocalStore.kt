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
 * Everything the app keeps on the phone, one typed document
 * ([ADR-0006](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/adr/0006-structure-and-build.md), point 5).
 * Every property has a default, so a file written by an older release still loads.
 */
@Serializable
internal data class StoreDocument(val fixRecord: FixRecord = FixRecord())

internal object StoreDocumentSerializer : Serializer<StoreDocument> {
    private val json = Json { ignoreUnknownKeys = true }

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

/** The app's local store. Nothing in it leaves the phone ([REQ-020](https://github.com/thomaswening/skip-the-fluff/blob/main/docs/requirements.md#req-020)). */
internal class LocalStore(context: Context) {
    private val document = context.applicationContext.storeDocument

    /** Adds [message] with the current time to the fix record. */
    fun record(message: EngineMessage) {
        val time = currentTimestamp()
        storeScope.launch { updateFixRecord { it.afterMessage(message, time) } }
    }

    /** Marks the current moment, then calls [onResult] with whether the mark was saved. */
    fun mark(onResult: (isSaved: Boolean) -> Unit) {
        val time = currentTimestamp()
        storeScope.launch { onResult(updateFixRecord { it.afterMark(time) }) }
    }

    /** Whether the change was saved. A full disk must not end the lesson, so it is only logged. */
    private suspend fun updateFixRecord(change: (FixRecord) -> FixRecord): Boolean = try {
        document.updateData { it.copy(fixRecord = change(it.fixRecord)) }
        true
    } catch (notWritten: IOException) {
        Log.w(LOG_TAG, "The fix record could not be written", notWritten)
        false
    }
}
