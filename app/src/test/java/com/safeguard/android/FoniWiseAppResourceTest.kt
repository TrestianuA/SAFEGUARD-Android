package com.safeguard.android

import org.junit.Assert.*
import org.junit.Test

class FoniWiseAppResourceTest {
    @Test fun cacheIsNotCountedTwice() {
        val result = AppResourceStorage.fromAndroid(360, 2120, 280)!!
        assertEquals(2480L, result.totalBytes)
        assertEquals(1840L, result.dataWithoutCacheBytes)
        assertEquals(280L, result.cacheBytes)
        assertEquals(result.totalBytes, result.appBytes + result.dataWithoutCacheBytes + result.cacheBytes)
    }

    @Test fun zeroAndAllCacheAreValid() {
        assertEquals(0L, AppResourceStorage.fromAndroid(0, 0, 0)!!.totalBytes)
        assertEquals(0L, AppResourceStorage.fromAndroid(1, 200, 200)!!.dataWithoutCacheBytes)
    }

    @Test fun invalidReadingsAndOverflowAreUnavailable() {
        assertNull(AppResourceStorage.fromAndroid(-1, 0, 0))
        assertNull(AppResourceStorage.fromAndroid(0, -1, 0))
        assertNull(AppResourceStorage.fromAndroid(0, 0, -1))
        assertNull(AppResourceStorage.fromAndroid(20, 10, 11))
        assertNull(AppResourceStorage.fromAndroid(Long.MAX_VALUE, 1, 0))
    }

    @Test fun foregroundReadingKeepsActualIntervalAndRejectsFutureLastUse() {
        val valid = AppResourceUsage.fromAndroid(123000, 900, 100, 1200, 1000)!!
        assertEquals(123000L, valid.foregroundMillis)
        assertEquals(900L, valid.lastUsedMillis!!)
        assertEquals(100L, valid.intervalStartMillis!!)
        assertEquals(1200L, valid.intervalEndMillis!!)
        val unknown = AppResourceUsage.fromAndroid(0, 1001, 500, 300, 1000)!!
        assertNull(unknown.lastUsedMillis)
        assertNull(unknown.intervalStartMillis)
        assertNull(unknown.intervalEndMillis)
        assertEquals(0L, unknown.foregroundMillis)
        assertNull(AppResourceUsage.fromAndroid(-1, 0, 0, 0, 1000))
    }
}
