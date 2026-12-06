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

data class TimeParts(val hours: Int, val minutes: Int, val seconds: Int) {
    val totalSeconds: Int get() = hours * 3600 + minutes * 60 + seconds
}

/** Splits seconds (clamped to 0..[MAX_TIMESTAMP_SECONDS]) into hours, minutes and seconds. */
fun splitTimestamp(totalSeconds: Int): TimeParts {
    val t = totalSeconds.coerceIn(0, MAX_TIMESTAMP_SECONDS)
    return TimeParts(t / 3600, t / 60 % 60, t % 60)
}

/**
 * Text typed into one hours, minutes or seconds field: blank is 0, a leading zero falls away
 * ("04" → 4), and anything that is not one or two digits up to [max] is rejected (null).
 */
fun parseTimePart(text: String, max: Int): Int? {
    if (text.isEmpty()) return 0
    if (text.length > 2 || !text.all(Char::isDigit)) return null
    return text.toInt().takeIf { it <= max }
}
