package com.safeguard.android

import android.app.AppOpsManager
import org.junit.Assert.*
import org.junit.Test

class SecurityScanCoverageTest {
    @Test fun confirmedNegativeIsCheckedNotUnavailable() {
        val counter = ScanCoverageCounter()
        assertFalse(counter.record(false))
        assertEquals(ScanCoverageState.CHECKED, counter.snapshot().state)
        assertFalse(counter.snapshot().hasUnknown())
    }

    @Test fun failedReadIsUnavailableNotConfirmedNegative() {
        val counter = ScanCoverageCounter()
        assertFalse(counter.record(null))
        assertEquals(ScanCoverage(0, 1), counter.snapshot())
        assertEquals(ScanCoverageState.UNAVAILABLE, counter.snapshot().state)
        assertTrue(counter.snapshot().hasUnknown())
    }

    @Test fun partialCoveragePreservesPositiveAndNegativeReads() {
        val counter = ScanCoverageCounter()
        assertTrue(counter.record(true))
        assertFalse(counter.record(false))
        assertFalse(counter.record(null))
        assertEquals(ScanCoverage(2, 1), counter.snapshot())
        assertEquals(ScanCoverageState.PARTIAL, counter.snapshot().state)
    }

    @Test fun noApplicableTargetsIsNotUnavailableOrChecked() {
        val coverage = ScanCoverageCounter().snapshot(false)
        assertEquals(ScanCoverageState.NOT_APPLICABLE, coverage.state)
        assertFalse(coverage.hasUnknown())
    }

    @Test fun uncertainAppOpsModesNeverBecomeConfirmedNegatives() {
        assertEquals(true, classifyScanOpMode(AppOpsManager.MODE_ALLOWED))
        assertEquals(false, classifyScanOpMode(AppOpsManager.MODE_IGNORED))
        assertNull(classifyScanOpMode(AppOpsManager.MODE_ERRORED))
        assertNull(classifyScanOpMode(AppOpsManager.MODE_DEFAULT))
        assertNull(classifyScanOpMode(AppOpsManager.MODE_FOREGROUND))
        assertNull(classifyScanOpMode(Int.MAX_VALUE))
    }

    @Test fun missingCoverageIsConservativelyUnavailable() {
        val report = ScanReport("Test", "14", 34, "2025-01-01", 0, 0, emptyList(), emptyList())
        assertEquals(ScanCoverageState.UNAVAILABLE, report.coverageFor(ScanCheck.ADMINS).state)
        assertEquals("Verificare indisponibilă", report.coverageFor(ScanCheck.ADMINS).label(false))
        assertEquals("Check unavailable", report.coverageFor(ScanCheck.ADMINS).label(true))
    }
}
