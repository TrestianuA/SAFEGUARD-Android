package com.safeguard.android

import org.junit.Assert.*
import org.junit.Test

class FoniWiseRecommendationsTest {
    private fun results(vararg entries: Pair<Int, PhoneCheckEvidence>): List<PhoneCheckEvidence?> =
        List(PHONE_CHECK_COUNT) { i -> entries.firstOrNull { it.first == PHONE_CHECK_IDS[i] }?.second }

    @Test fun missingSkippedAndPermissionDeniedDoNotInventFaults() {
        assertTrue(buildRecommendations(false, emptyList()).isEmpty())
        assertTrue(buildRecommendations(true, results(9 to PhoneCheckEvidence(skipped = true, attempted = true,
            wifiState = PhoneWifiState.WIFI_UNVALIDATED, wifiRssi = -90),
            11 to PhoneCheckEvidence(attempted = true, permissionDenied = true, observation = 1),
            14 to PhoneCheckEvidence(attempted = true, gpsState = PhoneGpsState.DENIED))).isEmpty())
    }

    @Test fun thermalIsFirstAndDeduplicatedAcrossChecks() {
        val entries = results(6 to PhoneCheckEvidence(attempted = true,
            batteryReading = BatteryCheckReading(60, 39.0, null, null, null, PhoneThermalStatus.SEVERE)),
            16 to PhoneCheckEvidence(attempted = true, performance = PerformanceResult(PerformanceState.THERMAL_STOP)),
            17 to PhoneCheckEvidence(attempted = true, storageProbe = StorageProbeResult(StorageProbeState.THERMAL_STOP)),
            9 to PhoneCheckEvidence(attempted = true, wifiState = PhoneWifiState.WIFI_VALIDATED, wifiRssi = -82))
        val ro = buildRecommendations(false, entries)
        val en = buildRecommendations(true, entries)
        assertEquals("thermal", ro.first().id)
        assertEquals(1, ro.count { it.id == "thermal" })
        assertEquals(ro.map { it.id }, en.map { it.id })
        assertNotEquals(ro.first().finding, en.first().finding)
        assertTrue(ro.any { it.id == "wifi" })
    }

    @Test fun storageReserveAndRamDoNotTreatNormalSpeedAsProblem() {
        val normal = results(16 to PhoneCheckEvidence(attempted = true, performance = PerformanceResult(PerformanceState.COMPLETE, listOf(10.0, 20.0, 30.0))),
            17 to PhoneCheckEvidence(attempted = true, storageProbe = StorageProbeResult(StorageProbeState.COMPLETE, 100000000, 100000000)))
        assertTrue(buildRecommendations(false, normal).isEmpty())
        val low = buildRecommendations(false, normal, RecommendationDeviceReadings(true, 10L*1024*1024*1024, 100L*1024*1024))
        assertEquals(setOf("space", "ram"), low.map { it.id }.toSet())
        assertTrue(buildRecommendations(false, emptyList(), RecommendationDeviceReadings(false, 0, -1)).isEmpty())
    }

    @Test fun autonomyRequiresValidComparisonAndSecurityIsNotThreatVerdict() {
        val invalid = buildRecommendations(false, emptyList(), autonomy = AutonomyComparison(AutonomyLimit.CONDITIONS, 20.0, 10.0))
        assertEquals("autonomy-limited", invalid.single().id)
        val valid = buildRecommendations(true, emptyList(), autonomy = AutonomyComparison(null, -20.0, -10.0))
        assertEquals("autonomy", valid.single().id)
        assertTrue(valid.single().finding.contains("-10.0"))
        val scan = ScanReport("model", "14", 34, "", 1, 1, listOf(PermissionApp("sample", "package.sample", listOf("permission"))), emptyList())
        val advice = buildRecommendations(true, emptyList(), scan = scan)
        assertEquals(setOf("security-access", "security-coverage"), advice.map { it.id }.toSet())
        assertFalse(advice.any { it.finding.contains("package.sample") })
        assertTrue(advice.first { it.id == "security-access" }.meaning.contains("does not prove a threat"))
    }

    @Test fun explicitSharingResetAndNewReadingInvalidateSharedData() {
        val session = PhoneCheckSession()
        session.beginAttempt()
        session.record(0, PhoneCheckEvidence(count = 40))
        assertTrue(session.recommendationResults.isEmpty())
        session.shareRecommendations()
        assertEquals(40, session.recommendationResults[0]?.count)
        session.beginAttempt()
        session.record(0, PhoneCheckEvidence(count = 48))
        assertTrue(session.recommendationResults.isEmpty())
        session.shareRecommendations()
        session.clearRecommendationInputs()
        assertTrue(session.recommendationResults.isEmpty())
        assertEquals(48, session.results[0]?.count)
        session.shareRecommendations()
        session.reset()
        assertTrue(session.recommendationResults.isEmpty())
    }
}
