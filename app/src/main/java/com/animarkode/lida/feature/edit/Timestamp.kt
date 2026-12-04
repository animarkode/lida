package com.animarkode.lida.feature.edit

private val TIMESTAMP = Regex("""^\d{1,2}:[0-5]\d(:[0-5]\d)?$""")

/** Largest value `isValidTimestamp` accepts: 99:59:59. */
const val MAX_TIMESTAMP_SECONDS = 99 * 3600 + 59 * 60 + 59

/** Blank is allowed (no timestamp); otherwise `M:SS`, `MM:SS` or `H:MM:SS`. */
fun isValidTimestamp(input: String): Boolean = input.isEmpty() || TIMESTAMP.matches(input)

/** Seconds for a valid, non-blank timestamp; null for blank or invalid input. */
fun parseTimestamp(input: String): Int? {
    if (input.isEmpty() || !isValidTimestamp(input)) return null
    return input.split(':').fold(0) { total, part -> total * 60 + part.toInt() }
}

/** `M:SS` under an hour, else `H:MM:SS`. Clamped to 0..[MAX_TIMESTAMP_SECONDS]. */
fun formatTimestamp(totalSeconds: Int): String {
    val (h, m, s) = splitTimestamp(totalSeconds)
    return if (h == 0) "%d:%02d".format(m, s) else "%d:%02d:%02d".format(h, m, s)
}

data class TimeParts(val hours: Int, val minutes: Int, val seconds: Int)

/** Splits seconds (clamped to 0..[MAX_TIMESTAMP_SECONDS]) into hours, minutes and seconds. */
fun splitTimestamp(totalSeconds: Int): TimeParts {
    val t = totalSeconds.coerceIn(0, MAX_TIMESTAMP_SECONDS)
    return TimeParts(t / 3600, t / 60 % 60, t % 60)
}

internal enum class TimecodeField { HOURS, MINUTES, SECONDS }

/** Largest value one h/m/s box accepts. */
internal val TimecodeField.max: Int get() = if (this == TimecodeField.HOURS) 99 else 59

/**
 * New timecode after typing [text] into one h/m/s box: non-digits are ignored (unchanged),
 * blank is 0, and the value is capped at [TimecodeField.max]. Unset counts as 0.
 */
internal fun applyTimeField(seconds: Int?, field: TimecodeField, text: String): Int? {
    if (!text.all(Char::isDigit)) return seconds
    val value = minOf(text.takeLast(2).toIntOrNull() ?: 0, field.max)
    val p = splitTimestamp(seconds ?: 0)
    val next = when (field) {
        TimecodeField.HOURS -> p.copy(hours = value)
        TimecodeField.MINUTES -> p.copy(minutes = value)
        TimecodeField.SECONDS -> p.copy(seconds = value)
    }
    return next.hours * 3600 + next.minutes * 60 + next.seconds
}
