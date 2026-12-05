package com.animarkode.lida.feature.edit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimestampTest {
    @Test
    fun validFormats() {
        listOf("", "0:00", "23:45", "1:23:45", "12:00:00").forEach { assertTrue(it, isValidTimestamp(it)) }
    }

    @Test
    fun invalidFormats() {
        listOf("abc", "90", "1:2:3", "1:60", "1:23:99", "123:00").forEach { assertFalse(it, isValidTimestamp(it)) }
    }

    @Test
    fun parse_validInput_returnsSeconds() {
        assertEquals(0, parseTimestamp("0:00"))
        assertEquals(1450, parseTimestamp("24:10"))
        assertEquals(4360, parseTimestamp("1:12:40"))
    }

    @Test
    fun parse_blankOrInvalid_returnsNull() {
        listOf("", "abc", "1:60", "1:2:3").forEach { assertNull(it, parseTimestamp(it)) }
    }

    @Test
    fun format_underAnHour_usesMinutesAndPaddedSeconds() {
        assertEquals("0:00", formatTimestamp(0))
        assertEquals("0:05", formatTimestamp(5))
        assertEquals("24:10", formatTimestamp(1450))
        assertEquals("59:59", formatTimestamp(3599))
    }

    @Test
    fun format_anHourOrMore_usesHoursAndPaddedMinutes() {
        assertEquals("1:00:00", formatTimestamp(3600))
        assertEquals("1:12:40", formatTimestamp(4360))
        assertEquals("1:01:01", formatTimestamp(3661))
    }

    @Test
    fun format_clampsToValidRange() {
        assertEquals("0:00", formatTimestamp(-5))
        assertEquals("99:59:59", formatTimestamp(Int.MAX_VALUE))
        assertEquals("99:59:59", formatTimestamp(MAX_TIMESTAMP_SECONDS + 1))
    }

    @Test
    fun roundTrip_parseOfFormat_isIdentity() {
        listOf(0, 59, 60, 1450, 3599, 3600, 4360, MAX_TIMESTAMP_SECONDS).forEach {
            assertEquals(it, parseTimestamp(formatTimestamp(it)))
        }
        assertTrue(isValidTimestamp(formatTimestamp(MAX_TIMESTAMP_SECONDS)))
    }

    @Test
    fun split_breaksSecondsIntoHoursMinutesSeconds() {
        assertEquals(TimeParts(1, 12, 40), splitTimestamp(4360))
        assertEquals(TimeParts(0, 0, 0), splitTimestamp(0))
        assertEquals(TimeParts(0, 24, 10), splitTimestamp(1450))
    }

    @Test
    fun maxBoundary_parsesAndFormats() {
        assertEquals(MAX_TIMESTAMP_SECONDS, parseTimestamp("99:59:59"))
        assertEquals("99:59:59", formatTimestamp(MAX_TIMESTAMP_SECONDS))
    }

    @Test
    fun parse_twoDigitMinutesOverAnHour_isAccepted() {
        assertEquals(75 * 60 + 30, parseTimestamp("75:30"))
    }

    @Test
    fun digitsToSeconds_readsHoursMinutesSecondsFromTheRight() {
        assertEquals(4360, digitsToSeconds("11240"))
        assertEquals(1450, digitsToSeconds("2410"))
        assertEquals(5, digitsToSeconds("5"))
        assertNull(digitsToSeconds(""))
    }

    @Test
    fun digitsToSeconds_capsMinutesAndSecondsAt59() {
        assertEquals(59 * 60 + 59, digitsToSeconds("9999"))
    }

    @Test
    fun secondsToDigits_isTheInverse() {
        assertEquals("11240", secondsToDigits(4360))
        assertEquals("2410", secondsToDigits(1450))
        assertEquals("", secondsToDigits(null))
        assertEquals("", secondsToDigits(0))
    }

    @Test
    fun formatDigits_padsToHMmSs() {
        assertEquals("1:12:40", formatDigits("11240"))
        assertEquals("0:24:10", formatDigits("2410"))
        assertEquals("12:00:00", formatDigits("120000"))
    }
}
