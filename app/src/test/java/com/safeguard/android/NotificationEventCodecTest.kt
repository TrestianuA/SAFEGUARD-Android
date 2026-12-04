package com.safeguard.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationEventCodecTest {
    @Test
    fun keepsOnlyTheNewestOneHundredEvents() {
        val input = (1L..105L).map { NotificationEvent("com.example.app$it", it) }

        val decoded = NotificationEventCodec.decode(NotificationEventCodec.encode(input, 105L), 105L)

        assertEquals(100, decoded.size)
        assertEquals(105L, decoded.first().postedAtMillis)
        assertEquals(6L, decoded.last().postedAtMillis)
    }

    @Test
    fun decodeAlsoCapsStoredRowsAtOneHundred() {
        val encoded = (1L..150L).joinToString("\n") { "$it|com.example.app$it" }

        val decoded = NotificationEventCodec.decode(encoded, 150L)

        assertEquals(100, decoded.size)
        assertEquals(150L, decoded.first().postedAtMillis)
        assertEquals(51L, decoded.last().postedAtMillis)
    }

    @Test
    fun ignoresMalformedRowsAndSortsNewestFirst() {
        val decoded = NotificationEventCodec.decode(
            "broken-row\n200|com.example.new\nnot-a-time|com.example.bad\n100|com.example.old\n300|", 300L
        )

        assertEquals(listOf("com.example.new", "com.example.old"), decoded.map { it.packageName })
        assertTrue(decoded.first().postedAtMillis > decoded.last().postedAtMillis)
    }

    @Test
    fun roundTripsPackageAndTimestampWithoutNotificationContent() {
        val original = listOf(
            NotificationEvent("com.example.mail", 1_700_000_000_000L),
            NotificationEvent("com.example.calendar", 1_700_000_100_000L)
        )

        val decoded = NotificationEventCodec.decode(NotificationEventCodec.encode(original, 1_700_000_100_000L), 1_700_000_100_000L)

        assertEquals(original.reversed(), decoded)
    }

    @Test
    fun expiresOldRowsAtTheNextAccessAndKeepsTheExactBoundary() {
        val now = 1_700_000_000_000L
        val boundary = now - NotificationEventCodec.RETENTION_MILLIS
        val input = listOf(NotificationEvent("old", boundary - 1), NotificationEvent("edge", boundary),
            NotificationEvent("new", now), NotificationEvent("future", now + 1),
            NotificationEvent("zero", 0), NotificationEvent("negative", -1))
        val encoded = NotificationEventCodec.encode(input, now)
        assertEquals(listOf("new", "edge"), NotificationEventCodec.decode(encoded, now).map { it.packageName })
        assertEquals(listOf("new"), NotificationEventCodec.decode(encoded, now + 1).map { it.packageName })
    }

    @Test
    fun malformedAndFutureRowsCannotCrowdOutValidHistory() {
        val now = 1_700_000_000_000L
        val valid = (0L..99L).joinToString("\n") { "${now-it}|valid$it" }
        val future = (1L..150L).joinToString("\n") { "${now+it}|future$it" }
        val raw = "$valid\n$future\n0|zero\n-1|negative\n$now|bad|delimiter\n$now| "
        val result = NotificationEventCodec.decode(raw, now)
        assertEquals(100, result.size)
        assertTrue(result.all { it.packageName.startsWith("valid") })
        assertEquals(result, NotificationEventCodec.decode(NotificationEventCodec.encode(result, now), now))
    }

    @Test
    fun rejectsFormatDelimitersAndEmptyHistory() {
        val now = 1_700_000_000_000L
        val invalid = listOf(NotificationEvent("bad|package", now), NotificationEvent("bad\npackage", now),
            NotificationEvent("bad\rpackage", now), NotificationEvent(" ", now))
        assertEquals("", NotificationEventCodec.encode(invalid, now))
        assertTrue(NotificationEventCodec.decode(null, now).isEmpty())
    }
}
