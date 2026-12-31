package io.github.thomaswening.skipthefluff.screens

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.thomaswening.skipthefluff.R
import io.github.thomaswening.skipthefluff.store.Timestamp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The app's texts are in British English, whatever the phone's language, so its dates are too. */
private val DAY_AND_MONTH = DateTimeFormatter.ofPattern("d MMMM", Locale.UK)
private val TIME_24_HOURS = DateTimeFormatter.ofPattern("HH:mm", Locale.UK)
private val TIME_12_HOURS = DateTimeFormatter.ofPattern("h:mm a", Locale.UK)

/** The time of day, e.g. "16:20", or "4:20 pm" if the phone is set to 12 hours. */
@Composable
internal fun timeText(time: Timestamp): String =
    time.format(if (DateFormat.is24HourFormat(LocalContext.current)) TIME_24_HOURS else TIME_12_HOURS)

/** The day as a heading: "Today", "Yesterday" or "24 December". */
@Composable
internal fun dayText(date: LocalDate): String = when (date) {
    LocalDate.now() -> stringResource(R.string.day_today)
    LocalDate.now().minusDays(1) -> stringResource(R.string.day_yesterday)
    else -> date.format(DAY_AND_MONTH)
}

/** When a mark was put in a report, e.g. "Put in a report today" or "Put in a report on 24 December". */
@Composable
internal fun reportedText(reportedAt: Timestamp): String = when (val date = reportedAt.toLocalDate()) {
    LocalDate.now() -> stringResource(R.string.reported_today)
    LocalDate.now().minusDays(1) -> stringResource(R.string.reported_yesterday)
    else -> stringResource(R.string.reported_on_day, date.format(DAY_AND_MONTH))
}

/** The day and the time inside a sentence, e.g. "today, 16:20" or "24 December, 16:20". */
@Composable
internal fun dayAndTimeText(time: Timestamp): String = when (val date = time.toLocalDate()) {
    LocalDate.now() -> stringResource(R.string.time_today, timeText(time))
    LocalDate.now().minusDays(1) -> stringResource(R.string.time_yesterday, timeText(time))
    else -> stringResource(R.string.time_on_day, date.format(DAY_AND_MONTH), timeText(time))
}
