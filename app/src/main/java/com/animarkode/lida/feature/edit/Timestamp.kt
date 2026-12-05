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

/** Longest digit string the timecode field takes: HHMMSS. */
private const val MAX_TIME_DIGITS = 6

/** Typed timecode digits, read from the right as H…MMSS (minutes and seconds capped at 59); null for blank. */
fun digitsToSeconds(digits: String): Int? {
    if (digits.isEmpty()) return null
    val padded = digits.takeLast(MAX_TIME_DIGITS).padStart(MAX_TIME_DIGITS, '0')
    val hours = padded.substring(0, 2).toInt()
    val minutes = minOf(padded.substring(2, 4).toInt(), 59)
    val seconds = minOf(padded.substring(4, 6).toInt(), 59)
    return hours * 3600 + minutes * 60 + seconds
}

/** The digits [digitsToSeconds] reads back as [seconds]; blank for none or zero. */
fun secondsToDigits(seconds: Int?): String {
    if (seconds == null || seconds <= 0) return ""
    val (h, m, s) = splitTimestamp(seconds)
    return (h * 10_000 + m * 100 + s).toString()
}

/** "11240" → "1:12:40": digits padded to at least H:MM:SS. */
fun formatDigits(digits: String): String {
    val padded = digits.padStart(5, '0')
    return "${padded.dropLast(4)}:${padded.takeLast(4).take(2)}:${padded.takeLast(2)}"
}

/** Keeps digits only, drops leading zeros; null when the result is longer than a timecode can be. */
internal fun cleanTimeDigits(text: String): String? =
    text.filter(Char::isDigit).trimStart('0').takeIf { it.length <= MAX_TIME_DIGITS }
