package com.safeguard.android

import org.junit.Assert.*
import org.junit.Test

class FoniWiseMobileCheckTest {
    private fun cell(rat: MobileRat = MobileRat.LTE, power: Int = -93, stamp: Long = 1000, age: Long = 100) =
        MobileCell(rat, power, -11, 15, stamp, age)
    private fun snap(c: MobileCell) = MobileSnapshot(MobileState.READ, 1, listOf(c))
    @Test fun invalidMetricsAndOldTimestampsNeverBecomeFresh() {
        assertNull(mobileMetric(Int.MAX_VALUE, -140, -43))
        assertNull(mobileMetric(0, -140, -43))
        assertEquals(-93, mobileMetric(-93, -140, -43))
        assertNull(mobileAge(1001, 1000))
        assertNull(mobileAge(0, 1000))
        assertEquals(100L, mobileAge(900, 1000))
        assertFalse(mobileFresh(cell(age = 15001)))
        assertFalse(mobileFresh(cell().copy(rsrp = null)))
    }
    @Test fun seriesRejectsDuplicateOlderAmbiguousAndDifferentTechnologyReadings() {
        val first = cell()
        assertEquals(first, mobileSeriesPoint(snap(first), null, null))
        assertNull(mobileSeriesPoint(snap(first), 1000, MobileRat.LTE))
        assertNull(mobileSeriesPoint(snap(cell(stamp = 900)), 1000, MobileRat.LTE))
        assertNull(mobileSeriesPoint(snap(cell(MobileRat.NR, stamp = 2000)), 1000, MobileRat.LTE))
        assertNull(mobileSeriesPoint(MobileSnapshot(MobileState.READ, 2, listOf(first)), null, null))
        val last = cell(power = -100, stamp = 2000)
        val summary = mobileSeriesSummary(listOf(first, null, last), false)
        assertEquals(2, summary.valid)
        assertEquals(-100, summary.min)
        assertEquals(-93, summary.max)
        assertFalse(summary.complete)
    }
    @Test fun pointComparisonRequiresDistinctFreshSameTechnologyReadings() {
        val a = cell()
        assertEquals(8, mobilePointDelta(a, cell(power = -85, stamp = 2000)))
        assertNull(mobilePointDelta(a, cell(power = -85)))
        assertNull(mobilePointDelta(a, cell(MobileRat.NR, stamp = 2000)))
        assertNull(mobilePointDelta(a, cell(stamp = 2000, age = 16000)))
    }
    @Test fun reportDoesNotEquateUnavailableOrCachedDataWithAnObservedResult() {
        fun evidence(s: MobileSnapshot) = PhoneCheckEvidence(attempted = true, mobileReport = MobileReport(s))
        assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(15, evidence(MobileSnapshot(MobileState.PERMISSION))))
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(15, evidence(MobileSnapshot(MobileState.NO_REGISTERED))))
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(15, evidence(snap(cell(age = 16000)))))
        assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(15, evidence(snap(cell()))))
        val entries = MutableList<PhoneCheckEvidence?>(PHONE_CHECK_COUNT) { null }
        entries[PHONE_CHECK_IDS.indexOf(15)] = evidence(snap(cell()))
        assertEquals(PhoneCheckStatus.OBSERVED, phoneReportStatuses(entries)[PHONE_CHECK_IDS.indexOf(15)])
        assertEquals(PhoneCheckStatus.NOT_DONE, phoneReportStatuses(entries)[PHONE_CHECK_IDS.indexOf(16)])
    }
}
