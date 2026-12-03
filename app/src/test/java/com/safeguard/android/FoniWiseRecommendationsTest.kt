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

    @Test fun batteryStatesDoNotConfuseChargeWithBatteryHealth() {
        val noData = results(6 to PhoneCheckEvidence(attempted = true))
        val limited = buildRecommendations(true, noData).single()
        assertEquals("battery-state-limited", limited.id)
        assertEquals(RecommendationPriority.LIMITED, limited.priority)
        assertNotNull(limited.verification)
        val full = buildRecommendations(true, results(6 to PhoneCheckEvidence(attempted = true,
            chargeState = PhoneChargeState.FULL, powerSource = 1))).single()
        assertEquals("battery-full", full.id)
        assertEquals(RecommendationPriority.INFORMATION, full.priority)
        assertTrue(full.meaning.contains("does not measure"))
        val normal = PhoneCheckEvidence(attempted = true, chargeState = PhoneChargeState.CHARGING, powerSource = 1,
            batteryReading = BatteryCheckReading(50, 30.0, 4.0, 100.0, null))
        assertTrue(buildRecommendations(true, results(6 to normal)).isEmpty())
        val unclear = normal.copy(batteryReading = normal.batteryReading!!.copy(currentMa = 0.0))
        val item = buildRecommendations(true, results(6 to unclear)).single()
        assertEquals("battery-current", item.id)
        assertTrue(item.finding.contains("0.0 mA"))
        assertTrue(item.meaning.contains("does not identify a fault"))
        assertEquals("battery-current", buildRecommendations(false, results(6 to unclear)).single().id)
        assertTrue(buildRecommendations(true, results(6 to normal.copy(skipped = true))).isEmpty())
        assertTrue(buildRecommendations(true, results(6 to normal.copy(
            batteryReading = normal.batteryReading!!.copy(currentMa = Double.NaN)))).isEmpty())
    }

    @Test fun incompleteAndMixedBatterySeriesRequireComparableConditions() {
        val complete = BatteryCheckSeries(30, 30, -220.0, -180.0, -200.0, 29.0, 30.0, false, true)
        val evidence = PhoneCheckEvidence(attempted = true, chargeState = PhoneChargeState.DISCONNECTED,
            powerSource = 0, batterySeries = complete)
        assertTrue(buildRecommendations(true, results(6 to evidence)).isEmpty())
        val changed = evidence.copy(batterySeries = complete.copy(powerSourceChanged = true))
        val item = buildRecommendations(true, results(6 to changed)).single()
        assertEquals("battery-series-limited", item.id)
        assertTrue(item.finding.contains("power source changed"))
        assertEquals(RecommendationPriority.LIMITED, item.priority)
        val partial = evidence.copy(batterySeries = complete.copy(samples = 12, currentSamples = 8, complete = false))
        val partialItem = buildRecommendations(true, results(6 to partial)).single()
        assertTrue(partialItem.finding.contains("partial"))
        assertTrue(partialItem.finding.contains("8/12"))
        val unavailable = evidence.copy(batterySeries = complete.copy(currentSamples = 0, meanCurrentMa = null))
        assertTrue(buildRecommendations(true, results(6 to unavailable)).single().finding.contains("No usable"))
        val stopped = evidence.copy(batterySeries = complete.copy(complete = false, stoppedForThermal = true,
            worstThermalStatus = PhoneThermalStatus.SEVERE))
        val safety = buildRecommendations(true, results(6 to stopped)).single()
        assertEquals("thermal", safety.id)
        assertEquals(RecommendationPriority.SAFETY, safety.priority)
        assertNotNull(safety.verification)
    }

    @Test fun autonomyExplainsInvalidComparisonAndRetestWithoutForecast() {
        val limited = buildRecommendations(true, emptyList(), autonomy = AutonomyComparison(AutonomyLimit.TEMPERATURE)).single()
        assertTrue(limited.meaning.contains("3 °C"))
        assertNotNull(limited.verification)
        val valid = buildRecommendations(true, emptyList(), autonomy = AutonomyComparison(null, 10.0, 5.0)).single()
        assertTrue(valid.verification!!.contains("does not guarantee"))
        val invalid = buildRecommendations(true, emptyList(), autonomy = AutonomyComparison(null, 10.0, Double.NaN)).single()
        assertEquals("autonomy-limited", invalid.id)
    }

    @Test fun practicalBatteryPathsAreOptionalLocalizedAndUseExistingFlows() {
        val ro = batteryPracticalPaths(false)
        val en = batteryPracticalPaths(true)
        assertEquals(3, en.size)
        assertEquals(listOf(RecommendationAction.AUTONOMY, RecommendationAction.TESTS, RecommendationAction.BATTERY_LESSON), en.map { it.action })
        assertEquals(ro.map { it.action }, en.map { it.action })
        assertTrue(ro.zip(en).all { (r, e) -> r.title != e.title && r.explanation != e.explanation && r.advice != e.advice && r.verification != e.verification })
        assertTrue(buildRecommendations(true, emptyList()).isEmpty())
        assertTrue(en.last().verification.contains("Only after cooling"))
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
