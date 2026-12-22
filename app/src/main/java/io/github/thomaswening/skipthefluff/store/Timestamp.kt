package io.github.thomaswening.skipthefluff.store

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** A time on the phone's clock with its UTC offset, stored as text, e.g. `2026-12-22T14:29:05+01:00`. */
internal typealias Timestamp = @Serializable(with = TimestampSerializer::class) OffsetDateTime

/** The phone's time now, to the second. */
internal fun currentTimestamp(): Timestamp = OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS)

internal object TimestampSerializer : KSerializer<OffsetDateTime> {
    override val descriptor = PrimitiveSerialDescriptor("Timestamp", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: OffsetDateTime) = encoder.encodeString(DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(value))

    override fun deserialize(decoder: Decoder): OffsetDateTime = OffsetDateTime.parse(decoder.decodeString())
}
