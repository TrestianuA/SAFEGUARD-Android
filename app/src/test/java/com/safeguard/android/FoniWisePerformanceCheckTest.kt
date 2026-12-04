package com.safeguard.android

import org.junit.Assert.*
import org.junit.Test

class FoniWisePerformanceCheckTest {
    @Test fun boundedWorkloadIsDeterministicAcrossBlocks() {
        val seed = 0x13579BDF
        assertEquals(seed, performanceBlock(seed, 0))
        assertEquals(performanceBlock(seed, 8192), performanceBlock(performanceBlock(seed, 4096), 4096))
        assertNotEquals(seed, performanceBlock(seed, 4096))
    }

    @Test fun guardSeparatesUnavailableAndUnsafeConditions() {
        assertNull(performanceGuard(PhoneThermalStatus.NONE, 20, 0))
        assertNull(performanceGuard(PhoneThermalStatus.LIGHT, 80, 0))
        assertEquals(PerformanceState.THERMAL_UNAVAILABLE, performanceGuard(null, 80, 0))
        assertEquals(PerformanceState.THERMAL_STOP, performanceGuard(PhoneThermalStatus.MODERATE, 80, 0))
        assertEquals(PerformanceState.BATTERY_UNAVAILABLE, performanceGuard(PhoneThermalStatus.NONE, null, 0))
        assertEquals(PerformanceState.BATTERY_UNAVAILABLE, performanceGuard(PhoneThermalStatus.NONE, 80, -1))
        assertEquals(PerformanceState.BATTERY_STOP, performanceGuard(PhoneThermalStatus.NONE, 19, 0))
        assertEquals(PerformanceState.BATTERY_STOP, performanceGuard(PhoneThermalStatus.NONE, 80, 1))
    }

    @Test fun medianAndClassificationRequireCompleteValidSeries() {
        assertEquals(20.0, performanceMedian(listOf(30.0, 10.0, 20.0))!!, 0.0001)
        assertNull(performanceMedian(listOf(1.0, 2.0)))
        assertNull(performanceMedian(listOf(1.0, Double.NaN, 2.0)))
        assertNull(performanceMedian(listOf(1.0, 0.0, 2.0)))
        assertNull(performanceMedian(listOf(1.0, 401.0, 2.0)))
        val valid = PhoneCheckEvidence(attempted = true, performance = PerformanceResult(PerformanceState.COMPLETE, listOf(30.0, 10.0, 20.0)))
        assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(16, valid))
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(16, valid.copy(performance = PerformanceResult(PerformanceState.INTERRUPTED))))
        assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(16, valid.copy(performance = PerformanceResult(PerformanceState.THERMAL_UNAVAILABLE))))
        assertTrue(performanceResultText(false, valid.performance).contains("20,00 ms"))
        assertTrue(performanceResultText(true, valid.performance).contains("20.00 ms"))
    }
}
