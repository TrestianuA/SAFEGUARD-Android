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
        assertTrue(valid.single().finding.contains("higher by 10.0%"))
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

    @Test fun performanceGuardsDoNotBecomeFaultsOrScores() {
        val states = listOf(PerformanceState.THERMAL_UNAVAILABLE, PerformanceState.BATTERY_UNAVAILABLE,
            PerformanceState.BATTERY_STOP, PerformanceState.INTERRUPTED)
        for (state in states) {
            val item = buildRecommendations(true, results(16 to PhoneCheckEvidence(attempted = true,
                performance = PerformanceResult(state)))).single()
            assertEquals("performance-incomplete", item.id)
            assertEquals(RecommendationPriority.LIMITED, item.priority)
            assertNotNull(item.verification)
        }
        val invalid = PhoneCheckEvidence(attempted = true, performance = PerformanceResult(PerformanceState.COMPLETE,
            listOf(10.0, Double.NaN, 30.0)))
        assertEquals("performance-incomplete", buildRecommendations(true, results(16 to invalid)).single().id)
        assertTrue(buildRecommendations(true, results(16 to invalid.copy(skipped = true))).isEmpty())
        assertTrue(buildRecommendations(true, results(16 to invalid.copy(attempted = false))).isEmpty())
        val stopped = invalid.copy(performance = PerformanceResult(PerformanceState.THERMAL_STOP))
        assertEquals("thermal", buildRecommendations(true, results(16 to stopped)).single().id)
    }

    @Test fun storageGuardsAreDistinctFromOperationErrors() {
        val states = listOf(StorageProbeState.THERMAL_UNAVAILABLE, StorageProbeState.BATTERY_UNAVAILABLE,
            StorageProbeState.BATTERY_STOP, StorageProbeState.SPACE_UNAVAILABLE, StorageProbeState.TIME_LIMIT,
            StorageProbeState.INTERRUPTED, StorageProbeState.BUSY)
        for (state in states) {
            val evidence = PhoneCheckEvidence(attempted = true, storageProbe = StorageProbeResult(state))
            val item = buildRecommendations(true, results(17 to evidence)).single()
            assertEquals("storage-incomplete", item.id)
            assertEquals(RecommendationPriority.LIMITED, item.priority)
            assertNotNull(item.verification)
        }
        val invalid = PhoneCheckEvidence(attempted = true, storageProbe = StorageProbeResult(StorageProbeState.COMPLETE, 0, 100000000))
        assertEquals("storage-incomplete", buildRecommendations(true, results(17 to invalid)).single().id)
        val errors = listOf(StorageProbeState.MISMATCH, StorageProbeState.ERROR, StorageProbeState.CLEANUP_ERROR).map { state ->
            buildRecommendations(true, results(17 to invalid.copy(storageProbe = StorageProbeResult(state)))).single()
        }
        assertTrue(errors.all { it.id == "storage-error" && it.action == RecommendationAction.BACKUP })
        assertEquals(3, errors.map { it.finding }.distinct().size)
        val stopped = invalid.copy(storageProbe = StorageProbeResult(StorageProbeState.THERMAL_STOP))
        assertEquals("thermal", buildRecommendations(true, results(17 to stopped)).single().id)
    }

    @Test fun reserveBoundaryAndRamUseExistingAndroidEvidence() {
        val reserve = STORAGE_RESERVE_BYTES + STORAGE_PROBE_BYTES
        val total = reserve * 4
        val below = buildRecommendations(true, emptyList(), RecommendationDeviceReadings(true, total, reserve - 1))
        assertEquals(setOf("space", "ram"), below.map { it.id }.toSet())
        assertTrue(below.all { it.verification != null })
        assertTrue(below.first { it.id == "space" }.meaning.contains("260 MiB"))
        val equal = buildRecommendations(true, emptyList(), RecommendationDeviceReadings(false, total, reserve)).single()
        assertEquals("space-info", equal.id)
        assertEquals(RecommendationPriority.INFORMATION, equal.priority)
        assertTrue(buildRecommendations(true, emptyList(), RecommendationDeviceReadings(null, 0, -1)).isEmpty())
        val attempt = PhoneCheckEvidence(attempted = true, storageProbe = StorageProbeResult(StorageProbeState.SPACE_LOW))
        val historical = buildRecommendations(true, results(17 to attempt),
            RecommendationDeviceReadings(false, total, reserve * 2)).single()
        assertEquals("space", historical.id)
        assertTrue(historical.finding.contains("attempt stopped"))
    }

    @Test fun performancePathsAreOptionalLocalizedAndUseExistingActions() {
        val en = performancePracticalPaths(true)
        val ro = performancePracticalPaths(false)
        assertEquals(listOf(RecommendationAction.PERFORMANCE, RecommendationAction.STORAGE_SETTINGS,
            RecommendationAction.CACHE, RecommendationAction.BACKUP), en.map { it.action })
        assertEquals(en.map { it.action }, ro.map { it.action })
        assertTrue(en.zip(ro).all { (a, b) -> a.title != b.title && a.explanation != b.explanation &&
            a.advice != b.advice && a.verification != b.verification })
        assertTrue(buildRecommendations(true, emptyList()).isEmpty())
    }


    @Test fun wifiLimitsAndExistingBoundaryDoNotEquateSignalWithSpeed() {
        val strong = PhoneCheckEvidence(attempted = true, wifiState = PhoneWifiState.WIFI_VALIDATED, wifiRssi = -67)
        assertTrue(buildRecommendations(true, results(9 to strong)).isEmpty())
        val weak = buildRecommendations(true, results(9 to strong.copy(wifiRssi = -68))).single()
        assertEquals("wifi", weak.id)
        assertTrue(weak.meaning.contains("does not measure internet speed"))
        assertNotNull(weak.verification)
        val missing = buildRecommendations(true, results(9 to strong.copy(wifiRssi = -127))).single()
        assertEquals("wifi-limited", missing.id)
        assertEquals(RecommendationPriority.LIMITED, missing.priority)
        val portal = buildRecommendations(true, results(9 to strong.copy(wifiState = PhoneWifiState.WIFI_CAPTIVE_PORTAL))).single()
        assertEquals("wifi-portal", portal.id)
        assertNotNull(portal.verification)
        assertTrue(buildRecommendations(true, results(9 to strong.copy(attempted = false))).isEmpty())
    }

    @Test fun mobileRegistrationAndPartialSeriesAreNotFaults() {
        val noCell = PhoneCheckEvidence(attempted = true, mobileReport = MobileReport(MobileSnapshot(MobileState.NO_REGISTERED)))
        val item = buildRecommendations(true, results(15 to noCell)).single()
        assertEquals("mobile-no-registration", item.id)
        assertEquals(RecommendationPriority.LIMITED, item.priority)
        assertNotNull(item.verification)
        val partial = MobileSeries(12, 0, null, null, null, false)
        val unavailable = noCell.copy(mobileReport = MobileReport(MobileSnapshot(MobileState.UNAVAILABLE), partial))
        assertEquals(setOf("mobile-limited", "mobile-series-limited"), buildRecommendations(true, results(15 to unavailable)).map { it.id }.toSet())
        val refused = noCell.copy(mobileReport = MobileReport(MobileSnapshot(MobileState.PERMISSION)))
        assertTrue(buildRecommendations(true, results(15 to refused)).isEmpty())
        assertTrue(buildRecommendations(true, results(15 to noCell.copy(skipped = true))).isEmpty())
    }

    @Test fun gpsAndBluetoothDistinguishIncompleteFromObservedProblems() {
        val gps = PhoneCheckEvidence(attempted = true, gpsState = PhoneGpsState.TIMEOUT)
        assertEquals("gps-timeout", buildRecommendations(true, results(14 to gps)).single().id)
        for (state in listOf(PhoneGpsState.DISABLED, PhoneGpsState.STOPPED, PhoneGpsState.MOCK_ONLY, PhoneGpsState.ERROR)) {
            val item = buildRecommendations(true, results(14 to gps.copy(gpsState = state))).single()
            assertEquals("gps-limited", item.id)
            assertEquals(RecommendationPriority.LIMITED, item.priority)
            assertNotNull(item.verification)
        }
        assertTrue(buildRecommendations(true, results(14 to gps.copy(gpsState = PhoneGpsState.DENIED))).isEmpty())
        val bt = PhoneCheckEvidence(attempted = true, bluetoothState = PhoneBluetoothState.AUDIO_PROFILE_CONNECTED, observation = 2)
        assertEquals("bluetooth-limited", buildRecommendations(true, results(10 to bt)).single().id)
        assertEquals("bluetooth", buildRecommendations(true, results(10 to bt.copy(observation = 1))).single().id)
        assertTrue(buildRecommendations(true, results(10 to bt.copy(observation = 0))).isEmpty())
        assertTrue(buildRecommendations(true, results(10 to bt.copy(permissionDenied = true))).isEmpty())
    }

    @Test fun connectivityPathsRemainOptionalBilingualAndUseExistingFlows() {
        val ro = connectivityPracticalPaths(false)
        val en = connectivityPracticalPaths(true)
        assertEquals(5, en.size)
        assertEquals(listOf(RecommendationAction.WIFI_SETTINGS, RecommendationAction.WIFI_SETTINGS,
            RecommendationAction.TESTS, RecommendationAction.TESTS, RecommendationAction.TESTS), en.map { it.action })
        assertEquals(en.map { it.action }, ro.map { it.action })
        assertTrue(en.zip(ro).all { (a, b) -> a.title != b.title && a.explanation != b.explanation &&
            a.advice != b.advice && a.verification != b.verification })
        assertTrue(buildRecommendations(true, emptyList()).isEmpty())
    }


    private fun securityReport(coverage: Map<ScanCheck, ScanCoverage> = emptyMap(),
        apps: List<PermissionApp> = emptyList(), access: List<SpecialAccessItem> = emptyList()) =
        ScanReport("model", "14", 34, "", 3, 2, apps, access, coverage)

    @Test fun securityCoverageDistinguishesPartialUnavailableAndNotApplicable() {
        val coverage = ScanCheck.values().associateWith { ScanCoverage(checked = 1) }.toMutableMap()
        coverage[ScanCheck.PERMISSIONS] = ScanCoverage(checked = 1, unknown = 2)
        coverage[ScanCheck.NOTIFICATIONS] = ScanCoverage(unknown = 1)
        coverage[ScanCheck.ALL_FILES] = ScanCoverage(applicable = false)
        val en = buildRecommendations(true, emptyList(), scan = securityReport(coverage)).single()
        val ro = buildRecommendations(false, emptyList(), scan = securityReport(coverage)).single()
        assertEquals("security-coverage", en.id)
        assertEquals(RecommendationPriority.LIMITED, en.priority)
        assertTrue(en.finding.contains("2/8"))
        assertTrue(en.finding.contains("Partial: Sensitive permissions"))
        assertTrue(en.finding.contains("Unavailable: Notification access"))
        assertTrue(en.finding.contains("not applicable: 1"))
        assertNotEquals(ro.finding, en.finding)
        assertEquals(RecommendationAction.PRIVACY_GUIDE, en.action)
        assertNotNull(en.verification)
    }

    @Test fun securityAccessUsesAggregatesNotNamesOrUsageHistory() {
        val scan = securityReport(apps = listOf(PermissionApp("Private app", "private.package",
            listOf("Locație precisă", "Locație în fundal", "Microfon", "Cameră"))),
            access = listOf(SpecialAccessItem("category", "Private app", "private.package", "private explanation", SettingsTarget.ACCESSIBILITY)))
        val en = buildRecommendations(true, emptyList(), scan = scan)
        val ro = buildRecommendations(false, emptyList(), scan = scan)
        assertEquals(en.map { it.id }, ro.map { it.id })
        val item = en.first { it.id == "security-access" }
        assertTrue(item.finding.contains("Location: 1"))
        assertTrue(item.finding.contains("Background location: 1"))
        assertTrue(item.finding.contains("Microphone: 1"))
        assertTrue(item.finding.contains("Camera: 1"))
        assertTrue(item.finding.contains("Accessibility services: 1"))
        assertTrue(item.meaning.contains("does not prove actual use"))
        assertTrue(item.advice.contains("safe device"))
        assertFalse(en.any { it.toString().contains("private.package") || it.toString().contains("Private app") })
        assertNotNull(item.verification)
    }

    @Test fun securityNoFindingsNeverCertifiesSafety() {
        val full = ScanCheck.values().associateWith { ScanCoverage(checked = 1) }
        val item = buildRecommendations(true, emptyList(), scan = securityReport(full)).single()
        assertEquals("security-no-findings", item.id)
        assertEquals(RecommendationPriority.INFORMATION, item.priority)
        assertTrue(item.meaning.contains("not a safety certification"))
        val unknown = buildRecommendations(true, emptyList(), scan = securityReport()).single()
        assertEquals("security-coverage", unknown.id)
        val na = ScanCheck.values().associateWith { ScanCoverage(applicable = false) }
        assertTrue(buildRecommendations(true, emptyList(), scan = securityReport(na)).isEmpty())
        assertTrue(buildRecommendations(true, emptyList()).isEmpty())
    }

    @Test fun securityPathsOptionalBilingualAndReuseExistingGuides() {
        val en = securityPracticalPaths(true)
        val ro = securityPracticalPaths(false)
        assertEquals(listOf(RecommendationAction.PRIVACY_GUIDE, RecommendationAction.SCAN,
            RecommendationAction.SECURITY_STEPS, RecommendationAction.PRIVACY_GUIDE, RecommendationAction.PRIVACY_GUIDE), en.map { it.action })
        assertEquals(en.map { it.action }, ro.map { it.action })
        assertTrue(en.zip(ro).all { (a, b) -> a.title != b.title && a.explanation != b.explanation &&
            a.advice != b.advice && a.verification != b.verification })
        assertTrue(en.last().advice.contains("another safe device"))
        assertTrue(en.last().advice.contains("may alert"))
        assertTrue(buildRecommendations(true, emptyList()).isEmpty())
    }

    @Test fun recordedChecksAreAutomaticallyAvailableAndOnlyRecheckedEntryChanges() {
        val session = PhoneCheckSession()
        assertTrue(session.recommendationResults.isEmpty())
        session.beginAttempt()
        session.record(0, PhoneCheckEvidence(count = 40))
        session.beginAttempt()
        session.record(1, PhoneCheckEvidence(count = 5, observation = 0))
        assertEquals(40, session.recommendationResults[0]?.count)
        assertEquals(5, session.recommendationResults[1]?.count)
        session.beginAttempt()
        session.endAttempt()
        assertEquals(40, session.recommendationResults[0]?.count)
        session.beginAttempt()
        session.record(0, PhoneCheckEvidence(count = 48))
        assertEquals(48, session.recommendationResults[0]?.count)
        assertEquals(5, session.recommendationResults[1]?.count)
        assertEquals(session.results, session.recommendationResults)
    }

    @Test fun explicitClearAndRestartDiscardHardwareReportAndAnalysisTogether() {
        val session = PhoneCheckSession()
        session.beginAttempt()
        session.record(0, PhoneCheckEvidence(count = 48))
        session.clearRecommendationInputs()
        assertTrue(session.recommendationResults.isEmpty())
        assertFalse(phoneSessionHasRecordedResults(session.results))
        session.beginAttempt()
        session.record(0, PhoneCheckEvidence(count = 40))
        session.reset()
        assertTrue(session.recommendationResults.isEmpty())
        assertFalse(phoneSessionHasRecordedResults(session.results))
    }

    @Test fun backupPathsAreOptionalBilingualAndReuseExistingGuidesAndLesson() {
        val en = backupPracticalPaths(true)
        val ro = backupPracticalPaths(false)
        assertEquals(5, en.size)
        assertEquals(listOf(RecommendationAction.BACKUP, RecommendationAction.BACKUP_LESSON,
            RecommendationAction.BACKUP, RecommendationAction.PHONE_GUIDE, RecommendationAction.PRIVACY_GUIDE), en.map { it.action })
        assertEquals(en.map { it.action }, ro.map { it.action })
        assertTrue(en.zip(ro).all { (a, b) -> a.title != b.title && a.explanation != b.explanation &&
            a.advice != b.advice && a.verification != b.verification })
        assertTrue(en.all { it.title.isNotBlank() && it.explanation.isNotBlank() && it.advice.isNotBlank() && it.verification.isNotBlank() })
        assertTrue(en[2].verification.contains("do not reset"))
        assertTrue(en[3].verification.contains("does not initiate or perform a reset"))
        assertTrue(en[4].advice.contains("safe device"))
    }

    @Test fun sharedReadingsCannotConfirmBackupStatusOrInventBackupFindings() {
        assertTrue(buildRecommendations(true, emptyList()).isEmpty())
        val low = buildRecommendations(false, emptyList(), RecommendationDeviceReadings(true, 10L*1024*1024*1024, 100L*1024*1024))
        assertEquals(setOf("space", "ram"), low.map { it.id }.toSet())
        assertFalse(low.any { it.category == RecommendationCategory.BACKUP })
        val error = buildRecommendations(true, results(17 to PhoneCheckEvidence(attempted = true,
            storageProbe = StorageProbeResult(StorageProbeState.ERROR))))
        assertTrue(error.any { it.action == RecommendationAction.BACKUP })
        assertFalse(error.any { it.category == RecommendationCategory.BACKUP })
    }

    @Test fun contextualRechecksUseStableActiveIdsAndDoNotChangeFindings() {
        val mapping = mapOf(RecommendationAction.TOUCH_CHECK to 0, RecommendationAction.DISPLAY_CHECK to 1,
            RecommendationAction.SENSORS_CHECK to 4, RecommendationAction.MULTITOUCH_CHECK to 5,
            RecommendationAction.MIC_CHECK to 11)
        assertTrue(mapping.all { (action, id) -> recommendationCheckId(action) == id && id in PHONE_CHECK_IDS })
        assertNull(recommendationCheckId(RecommendationAction.TESTS))
        val entries = results(0 to PhoneCheckEvidence(attempted = true, count = 12),
            4 to PhoneCheckEvidence(attempted = true, available = 3, count = 1),
            5 to PhoneCheckEvidence(attempted = true, count = 1))
        val en = buildRecommendations(true, entries)
        val ro = buildRecommendations(false, entries)
        assertEquals(listOf("touch", "sensors", "multitouch"), en.map { it.id })
        assertEquals(listOf(RecommendationAction.TOUCH_CHECK, RecommendationAction.SENSORS_CHECK, RecommendationAction.MULTITOUCH_CHECK), en.map { it.action })
        assertEquals(en.map { it.action }, ro.map { it.action })
        assertTrue(en.zip(ro).all { (a,b) -> a.verification != null && b.verification != null && a.verification != b.verification })
    }


    @Test fun supplementaryResourcesKeepOnlyUncoveredDestinationsInBothLanguages() {
        val expected = mapOf(
            RecommendationCategory.BATTERY to listOf(RecommendationAction.BATTERY_SETTINGS),
            RecommendationCategory.PERFORMANCE to listOf(RecommendationAction.RAM_LESSON),
            RecommendationCategory.CONNECTIVITY to emptyList(),
            RecommendationCategory.SECURITY to listOf(RecommendationAction.PERMISSIONS_LESSON, RecommendationAction.APPS_SETTINGS),
            RecommendationCategory.BACKUP to listOf(RecommendationAction.RESET_LESSON)
        )
        for (en in listOf(false, true)) {
            for ((category, remaining) in expected) {
                val paths = when (category) {
                    RecommendationCategory.BATTERY -> batteryPracticalPaths(en)
                    RecommendationCategory.PERFORMANCE -> performancePracticalPaths(en)
                    RecommendationCategory.CONNECTIVITY -> connectivityPracticalPaths(en)
                    RecommendationCategory.SECURITY -> securityPracticalPaths(en)
                    RecommendationCategory.BACKUP -> backupPracticalPaths(en)
                }
                val contextual = paths.map { it.action }.toSet()
                val original = supplementaryRecommendationActions(category, emptySet())
                val actual = supplementaryRecommendationActions(category, contextual)
                assertEquals(remaining, actual)
                assertEquals(original.toSet(), (actual + original.filter { it in contextual }).toSet())
                assertTrue(actual.none { it in contextual })
                assertTrue(supplementaryRecommendationActions(category, contextual + remaining).isEmpty())
            }
        }
    }

    @Test fun storageOverviewUsesActualBytesAndRejectsInvalidReadings() {
        val total = 504L * 1024 * 1024
        val free = 62L * 1024 * 1024
        val overview = recommendationStorageOverview(RecommendationDeviceReadings(false, total, free))!!
        assertEquals(total - free, overview.usedBytes)
        assertEquals(62.0 / 504, overview.freeFraction, 0.0000001)
        assertEquals("12,3%", overview.freePercent(false))
        assertEquals("87.7%", overview.usedPercent(true))
        assertEquals("0.0%", recommendationStorageOverview(RecommendationDeviceReadings(false, total, 0))!!.freePercent(true))
        assertEquals("100.0%", recommendationStorageOverview(RecommendationDeviceReadings(false, total, total))!!.freePercent(true))
        assertNull(recommendationStorageOverview(null))
        assertNull(recommendationStorageOverview(RecommendationDeviceReadings(false, null, free)))
        assertNull(recommendationStorageOverview(RecommendationDeviceReadings(false, 0, 0)))
        assertNull(recommendationStorageOverview(RecommendationDeviceReadings(false, total, -1)))
        assertNull(recommendationStorageOverview(RecommendationDeviceReadings(false, total, total + 1)))
        assertEquals("1,0 GiB", storageAmountLabel(false, 1073741824))
        assertEquals("1.0 MiB", storageAmountLabel(true, 1048576))
    }

    @Test fun storageAdviceIsConcreteWithoutChangingClassificationOrInventingDiagnosis() {
        val device = RecommendationDeviceReadings(false, 504L * 1073741824 / 10, 62L * 1073741824 / 10)
        val ro = buildRecommendations(false, emptyList(), device).single()
        val en = buildRecommendations(true, emptyList(), device).single()
        assertEquals("space-info", ro.id)
        assertEquals(ro.id, en.id)
        assertEquals(RecommendationPriority.INFORMATION, ro.priority)
        assertEquals(RecommendationAction.STORAGE_SETTINGS, ro.action)
        assertTrue(ro.finding.contains("6,2 GiB"))
        assertTrue(en.finding.contains("6.2 GiB"))
        assertTrue(ro.advice.contains("nu trebuie să ștergi nimic"))
        assertTrue(en.advice.contains("do not need to delete anything"))
        assertTrue(ro.verification!!.contains("Folosește citirile în recomandări"))
        assertTrue(en.verification!!.contains("Use these readings in recommendations"))
        assertTrue(ro.advice.contains("Șterge date"))
        assertTrue(en.advice.contains("Clear data"))
    }

    @Test fun performanceGuidesHaveCompleteLocalizedStructuredContent() {
        val ro = performancePracticalPaths(false)
        val en = performancePracticalPaths(true)
        assertEquals(4, ro.size)
        assertEquals(listOf(5, 4, 3, 4), ro.map { it.detail!!.causes.size })
        assertEquals(listOf(5, 4, 4, 4), ro.map { it.detail!!.steps.size })
        assertEquals(listOf(4, 3, 3, 3), ro.map { it.detail!!.checks.size })
        for ((a, b) in ro.zip(en)) {
            val r = a.detail!!
            val e = b.detail!!
            assertEquals(a.action, b.action)
            assertTrue(r.explanationTitle != e.explanationTitle && r.verificationTitle != e.verificationTitle)
            assertTrue(r.warning.isNotBlank() && e.warning.isNotBlank() && r.warning != e.warning)
            assertTrue(r.actionLabel.isNotBlank() && e.actionLabel.isNotBlank() && r.actionLabel != e.actionLabel)
            assertEquals(r.causes.map { it.icon }, e.causes.map { it.icon })
            assertEquals(r.steps.size, e.steps.size)
            assertEquals(r.checks.size, e.checks.size)
            assertTrue((r.causes + r.steps).all { it.title.isNotBlank() && it.description.isNotBlank() })
            assertTrue((e.causes + e.steps).all { it.title.isNotBlank() && it.description.isNotBlank() })
            assertTrue(r.causes.zip(e.causes).all { (x,y) -> x.title != y.title && x.description != y.description })
            assertTrue(r.steps.zip(e.steps).all { (x,y) -> x.title != y.title && x.description != y.description })
            assertTrue(r.checks.zip(e.checks).all { (x,y) -> x.isNotBlank() && y.isNotBlank() && x != y })
        }
        assertTrue(en[0].detail!!.warning.contains("only when the phone is not hot"))
        assertTrue(en[1].verification.contains("do not need to start the write check"))
        assertTrue(en[2].detail!!.steps.last().description.contains("Clear data"))
        assertTrue(en[3].verification.contains("Do not perform repeated writes"))
        assertTrue(en[3].detail!!.warning.contains("Do not factory-reset"))
        assertEquals(0, listOf(batteryPracticalPaths(true), connectivityPracticalPaths(true),
            securityPracticalPaths(true), backupPracticalPaths(true)).flatten().count { it.detail == null })
    }

    @Test fun practicalGuideRoutesAreUniqueAndLanguageIndependent() {
        val counts = listOf(3, 4, 5, 5, 5)
        val ro = RecommendationCategory.values().map { recommendationPathLinks(false, it) }
        val en = RecommendationCategory.values().map { recommendationPathLinks(true, it) }
        assertEquals(counts, ro.map { it.size })
        assertEquals(22, ro.flatten().map { it.id }.toSet().size)
        assertEquals(ro.flatten().map { it.id }, en.flatten().map { it.id })
        assertEquals(ro.flatten().map { it.path.action }, en.flatten().map { it.path.action })
        assertEquals(ro.flatten().map { it.icon }, en.flatten().map { it.icon })
        assertTrue(ro.flatten().zip(en.flatten()).all { (a,b) -> a.question.isNotBlank() && b.question.isNotBlank() && a.question != b.question })
        assertEquals(performancePracticalPaths(false), ro[1].map { it.path })
        assertEquals("phone-slow", ro[1].first().id)
        assertNotEquals(recommendationGuideKey("space-info"), recommendationResultKey("space-info"))
    }

    @Test fun performanceRecommendationTitlesCoverAllExistingKinds() {
        val ids = listOf("space", "space-info", "ram", "storage-error", "performance-limit",
            "performance-incomplete", "storage-incomplete", "touch", "display", "sensors",
            "multitouch", "mic-clipping", "mic-review")
        val ro = ids.map { performanceRecommendationTitle(false, it)!! }
        val en = ids.map { performanceRecommendationTitle(true, it)!! }
        assertEquals(13, ro.toSet().size)
        assertEquals(13, en.toSet().size)
        assertTrue(ro.zip(en).all { (r,e) -> r.isNotBlank() && e.isNotBlank() && r != e })
        assertNull(performanceRecommendationTitle(false, "thermal"))
    }
    @Test fun expandedPerformanceAdviceRetainsActionsAndEvidence() {
        val ram = buildRecommendations(false, emptyList(), RecommendationDeviceReadings(true, null, null)).single()
        assertEquals("ram", ram.id)
        assertEquals(RecommendationPriority.REVIEW, ram.priority)
        assertEquals(RecommendationAction.APPS_SETTINGS, ram.action)
        assertTrue(ram.advice.contains("1.") && ram.advice.contains("3."))
        assertTrue(ram.verification!!.contains("Actualizează RAM"))
        val storage = buildRecommendations(true, results(17 to PhoneCheckEvidence(attempted = true,
            storageProbe = StorageProbeResult(StorageProbeState.MISMATCH)))).single()
        assertEquals(RecommendationAction.BACKUP, storage.action)
        assertTrue(storage.advice.contains("Do not start with a factory reset") || storage.advice.contains("Do not start with a factory reset."))
        assertTrue(storage.verification!!.contains("does not guarantee"))
        val touch = buildRecommendations(true, results(0 to PhoneCheckEvidence(attempted = true, count = 12))).single()
        assertEquals("touch", touch.id)
        assertEquals(RecommendationAction.TOUCH_CHECK, touch.action)
        assertTrue(touch.finding.contains("12/48"))
        assertTrue(touch.meaning.contains("not 48 pixels"))
        val incomplete = buildRecommendations(true, results(16 to PhoneCheckEvidence(attempted = true,
            performance = PerformanceResult(PerformanceState.BATTERY_STOP)))).single()
        assertEquals(RecommendationPriority.LIMITED, incomplete.priority)
        assertTrue(incomplete.finding.contains("20%"))
        assertTrue(incomplete.advice.contains("Do not bypass safeguards"))
    }

    @Test fun batteryGuidesAreExpandedAndBilingual() {
        val ro = batteryPracticalPaths(false)
        val en = batteryPracticalPaths(true)
        assertEquals(3, ro.size)
        assertEquals(listOf(4,4,4), ro.map { it.detail!!.causes.size })
        assertEquals(listOf(4,4,4), ro.map { it.detail!!.steps.size })
        assertEquals(listOf(3,3,3), ro.map { it.detail!!.checks.size })
        for ((r,e) in ro.zip(en)) {
            assertEquals(r.action, e.action)
            val a = r.detail!!
            val b = e.detail!!
            assertTrue(a.explanationTitle != b.explanationTitle && a.verificationTitle != b.verificationTitle)
            assertTrue(a.causes.zip(b.causes).all { (x,y) -> x.title != y.title && x.description != y.description && x.icon == y.icon })
            assertTrue(a.steps.zip(b.steps).all { (x,y) -> x.description != y.description })
            assertTrue(a.checks.zip(b.checks).all { (x,y) -> x != y })
            assertTrue(a.warning != b.warning && a.actionLabel != b.actionLabel)
        }
    }
    @Test fun batteryRecommendationTitlesAndInterpretationAreConcrete() {
        val ids = listOf("thermal", "charging", "battery-state-limited", "battery-full",
            "battery-current", "battery-series-limited", "autonomy", "autonomy-limited")
        val ro = ids.map { batteryRecommendationTitle(false, it)!! }
        val en = ids.map { batteryRecommendationTitle(true, it)!! }
        assertEquals(8, ro.toSet().size)
        assertEquals(8, en.toSet().size)
        assertTrue(ro.zip(en).all { (r,e) -> r.isNotBlank() && e.isNotBlank() && r != e })
        assertNull(batteryRecommendationTitle(true, "ram"))
        val full = buildRecommendations(true, results(6 to PhoneCheckEvidence(attempted = true,
            chargeState = PhoneChargeState.FULL, powerSource = 1))).single()
        assertEquals(RecommendationAction.BATTERY_SETTINGS, full.action)
        assertNotNull(full.verification)
        val lower = buildRecommendations(true, emptyList(), autonomy = AutonomyComparison(null, 10.0, 5.0)).single()
        assertTrue(lower.meaning.contains("does not automatically mean"))
        assertTrue(lower.verification!!.contains("does not guarantee"))
    }

    @Test fun batteryAutonomySummaryShowsDirectionAndAvoidsMisleadingRounding() {
        assertTrue(batteryAutonomyFinding(false,12.5).contains("mai mic cu 12,5%"))
        assertTrue(batteryAutonomyFinding(true,-8.5).contains("higher by 8.5%"))
        assertTrue(batteryAutonomyFinding(true,0.0).contains("Same mean discharge"))
        assertTrue(batteryAutonomyFinding(true,0.001).contains("lower by less than 0.1%"))
        assertTrue(batteryAutonomyFinding(true,-0.001).contains("higher by less than 0.1%"))
        val invalid = buildRecommendations(true, emptyList(), autonomy = AutonomyComparison(null, 10.0, Double.NaN)).single()
        assertEquals("autonomy-limited", invalid.id)
        assertTrue(invalid.meaning.contains("No usable comparison percentage"))
    }

    @Test fun connectivityGuidesAreExpandedAndBilingual() {
        val ro = connectivityPracticalPaths(false)
        val en = connectivityPracticalPaths(true)
        assertEquals(5, ro.size)
        assertEquals(List(5) { 4 }, ro.map { it.detail!!.causes.size })
        assertEquals(List(5) { 4 }, ro.map { it.detail!!.steps.size })
        assertEquals(List(5) { 3 }, ro.map { it.detail!!.checks.size })
        for ((r,e) in ro.zip(en)) {
            assertEquals(r.action, e.action)
            val a = r.detail!!
            val b = e.detail!!
            assertTrue(a.explanationTitle != b.explanationTitle && a.verificationTitle != b.verificationTitle)
            assertTrue(a.causes.zip(b.causes).all { (x,y) -> x.title != y.title && x.description != y.description && x.icon != null && x.icon == y.icon })
            assertTrue(a.steps.zip(b.steps).all { (x,y) -> x.description != y.description })
            assertTrue(a.checks.zip(b.checks).all { (x,y) -> x != y })
            assertTrue(a.warning != b.warning && a.actionLabel != b.actionLabel)
        }
    }

    @Test fun connectivityRecommendationTitlesAndAdviceKeepRecordedEvidenceAndLimits() {
        val ids = listOf("wifi-portal", "wifi", "wifi-limited", "mobile-compare", "mobile-no-registration",
            "mobile-compare-limited", "mobile-limited", "mobile-series-limited", "gps-timeout", "gps-limited", "bluetooth", "bluetooth-limited")
        val ro = ids.map { connectivityRecommendationTitle(false, it)!! }
        val en = ids.map { connectivityRecommendationTitle(true, it)!! }
        assertEquals(12, ro.toSet().size)
        assertEquals(12, en.toSet().size)
        assertTrue(ro.zip(en).all { (r,e) -> r.isNotBlank() && e.isNotBlank() && r != e })
        assertNull(connectivityRecommendationTitle(true, "thermal"))
        val wifi = buildRecommendations(true, results(9 to PhoneCheckEvidence(attempted = true,
            wifiState = PhoneWifiState.WIFI_VALIDATED, wifiRssi = -72))).single()
        assertEquals("wifi", wifi.id)
        assertEquals(RecommendationPriority.REVIEW, wifi.priority)
        assertEquals(RecommendationAction.WIFI_SETTINGS, wifi.action)
        assertTrue(wifi.finding.contains("-72 dBm"))
        assertTrue(wifi.meaning.contains("does not measure internet speed"))
        assertTrue(wifi.advice.contains("1.") && wifi.advice.contains("4."))
        assertNotNull(wifi.verification)
        val gps = buildRecommendations(true, results(14 to PhoneCheckEvidence(attempted = true,
            gpsState = PhoneGpsState.TIMEOUT))).single()
        assertTrue(gps.meaning.contains("60 seconds"))
        assertEquals(RecommendationAction.TESTS, gps.action)
        val bt = buildRecommendations(true, results(10 to PhoneCheckEvidence(attempted = true,
            bluetoothState = PhoneBluetoothState.AUDIO_PROFILE_CONNECTED, observation = 2))).single()
        assertEquals(RecommendationPriority.LIMITED, bt.priority)
        assertTrue(bt.meaning.contains("does not establish a fault"))
    }


    @Test fun securityGuidesAreExpandedBilingualAndKeepSafetyFirst() {
        val ro = securityPracticalPaths(false)
        val en = securityPracticalPaths(true)
        assertEquals(5, ro.size)
        assertEquals(List(5) { 4 }, ro.map { it.detail!!.causes.size })
        assertEquals(List(5) { 4 }, ro.map { it.detail!!.steps.size })
        assertEquals(List(5) { 3 }, ro.map { it.detail!!.checks.size })
        for ((r,e) in ro.zip(en)) {
            assertEquals(r.action, e.action)
            val a = r.detail!!
            val b = e.detail!!
            assertTrue(a.explanationTitle != b.explanationTitle && a.verificationTitle != b.verificationTitle)
            assertTrue(a.causes.zip(b.causes).all { (x,y) -> x.title != y.title && x.description != y.description && x.icon != null && x.icon == y.icon })
            assertTrue(a.steps.zip(b.steps).all { (x,y) -> x.description != y.description })
            assertTrue(a.checks.zip(b.checks).all { (x,y) -> x != y })
            assertTrue(a.warning != b.warning && a.actionLabel != b.actionLabel)
        }
        assertTrue(en.last().detail!!.steps.first().description.contains("another safe device"))
        assertTrue(en.last().detail!!.warning.contains("cannot confirm or rule out monitoring"))
    }

    @Test fun securityTitlesAndExpandedAdvicePreserveCoverageAndEvidence() {
        val ids = listOf("security-access", "security-coverage", "security-no-findings")
        assertEquals(3, ids.map { securityRecommendationTitle(false, it)!! }.toSet().size)
        assertEquals(3, ids.map { securityRecommendationTitle(true, it)!! }.toSet().size)
        assertTrue(ids.all { securityRecommendationTitle(false, it) != securityRecommendationTitle(true, it) })
        assertNull(securityRecommendationTitle(true, "wifi"))
        val limited = buildRecommendations(true, emptyList(), scan = securityReport()).single()
        assertEquals(RecommendationPriority.LIMITED, limited.priority)
        assertEquals(RecommendationAction.PRIVACY_GUIDE, limited.action)
        assertTrue(limited.meaning.contains("not apps or threats"))
        assertTrue(limited.advice.contains("Do not grant permissions"))
        val full = ScanCheck.values().associateWith { ScanCoverage(checked = 1) }
        val clean = buildRecommendations(true, emptyList(), scan = securityReport(full)).single()
        assertEquals(RecommendationPriority.INFORMATION, clean.priority)
        assertEquals(RecommendationAction.SECURITY_STEPS, clean.action)
        assertTrue(clean.meaning.contains("not a safety certification"))
        assertNotNull(clean.verification)
        val scan = securityReport(full, apps = listOf(PermissionApp("Private app", "private.package",
            listOf("Microfon", "Cameră"))))
        val access = buildRecommendations(true, emptyList(), scan = scan).single()
        assertEquals(RecommendationPriority.REVIEW, access.priority)
        assertEquals(RecommendationAction.SCAN, access.action)
        assertTrue(access.finding.contains("Microphone: 1"))
        assertTrue(access.advice.startsWith("If you suspect abusive monitoring"))
        assertFalse(access.toString().contains("private.package"))
    }


    @Test fun backupGuidesAreExpandedBilingualAndAvoidDestructiveVerification() {
        val ro = backupPracticalPaths(false)
        val en = backupPracticalPaths(true)
        assertEquals(5, ro.size)
        assertEquals(List(5) { 4 }, ro.map { it.detail!!.causes.size })
        assertEquals(List(5) { 4 }, ro.map { it.detail!!.steps.size })
        assertEquals(List(5) { 3 }, ro.map { it.detail!!.checks.size })
        for ((r,e) in ro.zip(en)) {
            assertEquals(r.action, e.action)
            val a = r.detail!!
            val b = e.detail!!
            assertTrue(a.explanationTitle.isNotBlank() && b.explanationTitle.isNotBlank() && a.explanationTitle != b.explanationTitle)
            assertTrue(a.verificationTitle.isNotBlank() && b.verificationTitle.isNotBlank() && a.verificationTitle != b.verificationTitle)
            assertTrue(a.causes.zip(b.causes).all { (x,y) -> x.title.isNotBlank() && y.title.isNotBlank() && x.description.isNotBlank() && y.description.isNotBlank() && x.title != y.title && x.description != y.description && x.icon != null && x.icon == y.icon })
            assertTrue(a.steps.zip(b.steps).all { (x,y) -> x.title.isNotBlank() && y.title.isNotBlank() && x.description.isNotBlank() && y.description.isNotBlank() && x.title != y.title && x.description != y.description })
            assertTrue(a.checks.zip(b.checks).all { (x,y) -> x.isNotBlank() && y.isNotBlank() && x != y })
            assertTrue(a.warning.isNotBlank() && b.warning.isNotBlank() && a.warning != b.warning)
            assertTrue(a.actionLabel.isNotBlank() && b.actionLabel.isNotBlank() && a.actionLabel != b.actionLabel)
        }
        assertTrue(en[0].detail!!.warning.contains("does not perform backups"))
        assertTrue(en[1].detail!!.warning.contains("cannot infer backup status"))
        assertTrue(en[2].detail!!.warning.contains("Do not reset the phone merely to test restoration"))
        assertTrue(en[3].detail!!.steps.first().description.contains("Do not attempt to bypass FRP"))
        assertTrue(en[3].detail!!.warning.contains("Do not reset for testing"))
        assertTrue(en[4].detail!!.warning.contains("FoniWise does not read accounts, keys or backup contents"))
        assertTrue(en[4].detail!!.steps.last().description.contains("another safe device"))
    }

    @Test fun allTwentyTwoGuidesHaveBilingualDetailsAndStableRoutes() {
        val categories = RecommendationCategory.values()
        val ro = categories.flatMap { recommendationPathLinks(false, it) }
        val en = categories.flatMap { recommendationPathLinks(true, it) }
        assertEquals(22, ro.size)
        assertEquals(22, ro.map { it.id }.toSet().size)
        assertEquals(ro.map { it.id }, en.map { it.id })
        assertEquals(ro.map { it.path.action }, en.map { it.path.action })
        assertEquals(ro.map { it.icon }, en.map { it.icon })
        assertTrue(ro.zip(en).all { (r,e) ->
            val a = r.path.detail!!
            val b = e.path.detail!!
            a.causes.isNotEmpty() && a.steps.isNotEmpty() && a.checks.isNotEmpty() &&
                a.causes.size == b.causes.size && a.steps.size == b.steps.size && a.checks.size == b.checks.size &&
                a.warning.isNotBlank() && b.warning.isNotBlank() && a.actionLabel.isNotBlank() && b.actionLabel.isNotBlank()
        })
        assertTrue(buildRecommendations(false, emptyList()).isEmpty())
    }

}
