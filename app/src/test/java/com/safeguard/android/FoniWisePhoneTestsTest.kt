package com.safeguard.android

import android.bluetooth.BluetoothAdapter
import android.os.BatteryManager
import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class FoniWisePhoneTestsTest {
    @Test fun everyCellCenterMapsToItsOwnCell() {
        for (row in 0 until 8) for (column in 0 until 6) {
            assertEquals(row * 6 + column, phoneTestCell(column * 60f + 30f, row * 50f + 25f, 360f, 400f))
        }
    }

    @Test fun edgesAndInvalidCoordinatesAreHandled() {
        assertEquals(0, phoneTestCell(0f, 0f, 360f, 400f))
        assertEquals(47, phoneTestCell(359.99f, 399.99f, 360f, 400f))
        assertNull(phoneTestCell(360f, 0f, 360f, 400f))
        assertNull(phoneTestCell(0f, 400f, 360f, 400f))
        assertNull(phoneTestCell(-1f, 0f, 360f, 400f))
        assertNull(phoneTestCell(0f, -1f, 360f, 400f))
        assertNull(phoneTestCell(Float.NaN, 0f, 360f, 400f))
        assertNull(phoneTestCell(0f, 0f, 0f, 400f))
    }

    @Test fun mappingAdaptsToDifferentScreenProportions() {
        for ((width, height) in listOf(320f to 600f, 412f to 220f, 701f to 337f)) {
            for (row in 0 until 8) for (column in 0 until 6) {
                val x = (column + 0.5f) * width / 6f
                val y = (row + 0.5f) * height / 8f
                assertEquals(row * 6 + column, phoneTestCell(x, y, width, height))
            }
        }
    }

    @Test fun skippedAndUntestedChecksNeverReceiveObservedStatus() {
        for (index in 0 until PHONE_CHECK_COUNT) {
            assertEquals(PhoneCheckStatus.NOT_DONE, phoneCheckStatus(index, null))
            assertEquals(PhoneCheckStatus.NOT_DONE, phoneCheckStatus(index, PhoneCheckEvidence()))
            assertEquals(PhoneCheckStatus.SKIPPED, phoneCheckStatus(index, PhoneCheckEvidence(count = 48, skipped = true)))
        }
    }

    @Test fun touchscreenAndMultitouchUseActualCounts() {
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(0, PhoneCheckEvidence(count = 47)))
        assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(0, PhoneCheckEvidence(count = 48)))
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(5, PhoneCheckEvidence(count = 1)))
        assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(5, PhoneCheckEvidence(count = 2)))
    }

    @Test fun displayRequiresFiveColorsAndManualObservation() {
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(1, PhoneCheckEvidence(count = 5)))
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(1, PhoneCheckEvidence(count = 4, observation = 0)))
        assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(1, PhoneCheckEvidence(count = 1, observation = 1)))
        assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(1, PhoneCheckEvidence(count = 5, observation = 0)))
    }

    @Test fun audioAndHapticsRequireCommandAndUserConfirmation() {
        for (index in listOf(2, 3)) {
            assertEquals(PhoneCheckStatus.NOT_DONE, phoneCheckStatus(index, PhoneCheckEvidence(observation = 0)))
            assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(index, PhoneCheckEvidence(attempted = true, observation = 0)))
            assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(index, PhoneCheckEvidence(attempted = true, accepted = true, observation = 1)))
            assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(index, PhoneCheckEvidence(attempted = true, accepted = true, observation = 2)))
            assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(index, PhoneCheckEvidence(attempted = true, accepted = true, observation = 0)))
        }
    }

    @Test fun unavailableVibrationMotorIsDistinctFromNegativeObservation() {
        val unavailable = PhoneCheckEvidence(attempted = true, vibrationUnavailable = true)
        assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(3, unavailable))
        assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(3, unavailable.copy(accepted = true, observation = 0)))
        assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(3, PhoneCheckEvidence(attempted = true, accepted = true, observation = 1)))
        assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(3, PhoneCheckEvidence(attempted = true)))
        assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(3, PhoneCheckEvidence(attempted = true, accepted = true, observation = 0)))
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(3, PhoneCheckEvidence(attempted = true, accepted = true, observation = 2)))
        assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(2, unavailable))
    }

    @Test fun sensorAbsenceIsNotAFailureAndPartialReadingsStayIncomplete() {
        assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(4, PhoneCheckEvidence(attempted = true)))
        assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(4, PhoneCheckEvidence(attempted = true, available = 3)))
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(4, PhoneCheckEvidence(attempted = true, available = 3, count = 2)))
        assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(4, PhoneCheckEvidence(attempted = true, available = 3, count = 3)))
    }

    @Test fun chargingStateSeparatesPowerAndCharging() {
        assertNull(classifyPhoneCharge(-1, BatteryManager.BATTERY_STATUS_CHARGING))
        assertEquals(PhoneChargeState.DISCONNECTED, classifyPhoneCharge(0, BatteryManager.BATTERY_STATUS_CHARGING))
        assertEquals(PhoneChargeState.CHARGING, classifyPhoneCharge(BatteryManager.BATTERY_PLUGGED_USB, BatteryManager.BATTERY_STATUS_CHARGING))
        assertEquals(PhoneChargeState.FULL, classifyPhoneCharge(BatteryManager.BATTERY_PLUGGED_AC, BatteryManager.BATTERY_STATUS_FULL))
        assertEquals(PhoneChargeState.NOT_CHARGING, classifyPhoneCharge(BatteryManager.BATTERY_PLUGGED_AC, BatteryManager.BATTERY_STATUS_NOT_CHARGING))
        assertEquals(PhoneChargeState.NOT_CHARGING, classifyPhoneCharge(BatteryManager.BATTERY_PLUGGED_AC, BatteryManager.BATTERY_STATUS_DISCHARGING))
        assertEquals(PhoneChargeState.UNKNOWN, classifyPhoneCharge(BatteryManager.BATTERY_PLUGGED_WIRELESS, BatteryManager.BATTERY_STATUS_UNKNOWN))
    }

    @Test fun chargingReportNeverTreatsDisconnectedOrUnknownAsObserved() {
        assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(6, PhoneCheckEvidence(attempted = true)))
        for (state in listOf(PhoneChargeState.DISCONNECTED, PhoneChargeState.UNKNOWN)) {
            assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(6, PhoneCheckEvidence(attempted = true, chargeState = state)))
        }
        assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(6, PhoneCheckEvidence(attempted = true, chargeState = PhoneChargeState.NOT_CHARGING)))
        for (state in listOf(PhoneChargeState.CHARGING, PhoneChargeState.FULL)) {
            assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(6, PhoneCheckEvidence(attempted = true, chargeState = state)))
        }
    }

    @Test fun volumeEventsRequireBothDirectionsWithoutCountingRepeatedKeys() {
        val up = volumeKeyMask(0, KeyEvent.KEYCODE_VOLUME_UP)
        assertEquals(1, up)
        assertEquals(up, volumeKeyMask(up, KeyEvent.KEYCODE_VOLUME_UP))
        assertEquals(up, volumeKeyMask(up, KeyEvent.KEYCODE_POWER))
        val down = volumeKeyMask(0, KeyEvent.KEYCODE_VOLUME_DOWN)
        assertEquals(2, down)
        assertEquals(3, volumeKeyMask(up, KeyEvent.KEYCODE_VOLUME_DOWN))
        assertEquals(3, volumeKeyMask(down, KeyEvent.KEYCODE_VOLUME_UP))
        assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(7, PhoneCheckEvidence(attempted = true)))
        for (mask in 0..2) assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(7, PhoneCheckEvidence(attempted = true, available = 2, volumeMask = mask)))
        assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(7, PhoneCheckEvidence(attempted = true, available = 2, volumeMask = 3)))
    }

    @Test fun flashlightRequiresBothManualConfirmations() {
        assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(8, PhoneCheckEvidence(attempted = true)))
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(8, PhoneCheckEvidence(attempted = true, available = 1, count = 1)))
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(8, PhoneCheckEvidence(attempted = true, available = 1, count = 2)))
        assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(8, PhoneCheckEvidence(attempted = true, available = 1, observation = 1)))
        assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(8, PhoneCheckEvidence(attempted = true, available = 1, count = 2, observation = 0)))
    }

    @Test fun wifiClassificationDistinguishesActiveTransportAndValidation() {
        assertEquals(PhoneWifiState.NO_ACTIVE_NETWORK, classifyPhoneWifi(false, false, false, false, false))
        assertEquals(PhoneWifiState.UNKNOWN, classifyPhoneWifi(true, false, false, false, false))
        assertEquals(PhoneWifiState.OTHER_TRANSPORT, classifyPhoneWifi(true, true, false, true, false))
        assertEquals(PhoneWifiState.WIFI_UNVALIDATED, classifyPhoneWifi(true, true, true, false, false))
        assertEquals(PhoneWifiState.WIFI_CAPTIVE_PORTAL, classifyPhoneWifi(true, true, true, false, true))
        assertEquals(PhoneWifiState.WIFI_VALIDATED, classifyPhoneWifi(true, true, true, true, false))
    }

    @Test fun wifiReportNeverTreatsAnotherTransportAsValidatedWifi() {
        assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(9, PhoneCheckEvidence(attempted = true)))
        for (state in listOf(PhoneWifiState.NO_ACTIVE_NETWORK, PhoneWifiState.OTHER_TRANSPORT, PhoneWifiState.UNKNOWN)) {
            assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(9, PhoneCheckEvidence(attempted = true, wifiState = state)))
        }
        for (state in listOf(PhoneWifiState.WIFI_UNVALIDATED, PhoneWifiState.WIFI_CAPTIVE_PORTAL)) {
            assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(9, PhoneCheckEvidence(attempted = true, wifiState = state)))
        }
        assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(9, PhoneCheckEvidence(attempted = true, wifiState = PhoneWifiState.WIFI_VALIDATED)))
    }

    @Test fun wifiSignalRatingsRespectThresholdsAndRejectInvalidReadings() {
        for (invalid in listOf(Int.MIN_VALUE, -127, 0, 1, Int.MAX_VALUE)) {
            assertNull(wifiRssiOrNull(invalid))
            assertNull(wifiSignalQuality(invalid))
        }
        assertEquals(-126, wifiRssiOrNull(-126))
        assertEquals(WifiSignalQuality.EXCELLENT, wifiSignalQuality(-40))
        assertEquals(WifiSignalQuality.EXCELLENT, wifiSignalQuality(-50))
        assertEquals(WifiSignalQuality.VERY_GOOD, wifiSignalQuality(-51))
        assertEquals(WifiSignalQuality.VERY_GOOD, wifiSignalQuality(-60))
        assertEquals(WifiSignalQuality.GOOD, wifiSignalQuality(-61))
        assertEquals(WifiSignalQuality.GOOD, wifiSignalQuality(-67))
        assertEquals(WifiSignalQuality.WEAK, wifiSignalQuality(-68))
        assertEquals(WifiSignalQuality.WEAK, wifiSignalQuality(-75))
        assertEquals(WifiSignalQuality.VERY_WEAK, wifiSignalQuality(-76))
        assertEquals(WifiSignalQuality.VERY_WEAK, wifiSignalQuality(-90))
    }

    @Test fun wifiLinkAndFrequencyDoNotDisplayUnknownAsRealMeasurements() {
        for (invalid in listOf(-1, 0)) {
            assertNull(wifiLinkOrNull(invalid))
            assertNull(wifiFrequencyOrNull(invalid))
        }
        assertEquals(433, wifiLinkOrNull(433))
        assertEquals(5180, wifiFrequencyOrNull(5180))
    }

    @Test fun bluetoothStateAndManualConfirmationStayDistinct() {
        assertEquals(PhoneBluetoothState.NO_FEATURE, classifyPhoneBluetooth(false, false, null, null))
        assertEquals(PhoneBluetoothState.PERMISSION_DENIED, classifyPhoneBluetooth(true, false, null, null))
        assertEquals(PhoneBluetoothState.OFF, classifyPhoneBluetooth(true, true, BluetoothAdapter.STATE_OFF, null))
        assertEquals(PhoneBluetoothState.TRANSITION, classifyPhoneBluetooth(true, true, BluetoothAdapter.STATE_TURNING_ON, null))
        assertEquals(PhoneBluetoothState.UNKNOWN, classifyPhoneBluetooth(true, true, BluetoothAdapter.STATE_ON, null))
        assertEquals(PhoneBluetoothState.ON_NO_AUDIO_PROFILE, classifyPhoneBluetooth(true, true, BluetoothAdapter.STATE_ON, false))
        assertEquals(PhoneBluetoothState.AUDIO_PROFILE_CONNECTED, classifyPhoneBluetooth(true, true, BluetoothAdapter.STATE_ON, true))
        val connected = PhoneCheckEvidence(attempted = true, bluetoothState = PhoneBluetoothState.AUDIO_PROFILE_CONNECTED)
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(10, connected))
        assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(10, connected.copy(observation = 1)))
        assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(10, connected.copy(observation = 0)))
        assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(10, connected.copy(bluetoothState = PhoneBluetoothState.PERMISSION_DENIED)))
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(10, connected.copy(bluetoothState = PhoneBluetoothState.OFF, observation = 0)))
    }

    @Test fun microphoneRequiresCapturePlaybackAndManualConfirmation() {
        val captured = PhoneCheckEvidence(attempted = true, available = 1, audioSamples = 80000, audioPeak = 3000)
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(11, captured))
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(11, captured.copy(accepted = true)))
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(11, captured.copy(accepted = true, audioPeak = 0, observation = 0)))
        assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(11, captured.copy(accepted = true, observation = 0)))
        assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(11, captured.copy(mediaError = true)))
        assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(11, captured.copy(observation = 1)))
        assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(11, captured.copy(permissionDenied = true)))
        assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(11, captured.copy(available = 0)))
    }

    @Test fun pcmPeakIncludesNegativeFullScaleAndOnlyValidSamples() {
        val samples = shortArrayOf(0, -1234, 100, Short.MIN_VALUE)
        assertEquals(0, pcmPeak(samples, 0))
        assertEquals(1234, pcmPeak(samples, 3))
        assertEquals(32768, pcmPeak(samples, 4))
        assertEquals(100, peakPercent(32768))
        assertEquals(50, peakPercent(16384))
        assertEquals(0, peakPercent(0))
    }

    @Test fun cameraChecksRequirePreviewAndVisualConfirmation() {
        for (index in 12..13) {
            val attempt = PhoneCheckEvidence(attempted = true, available = 1)
            assertEquals(PhoneCheckStatus.NOT_DONE, phoneCheckStatus(index, null))
            assertEquals(PhoneCheckStatus.NOT_DONE, phoneCheckStatus(index, PhoneCheckEvidence()))
            assertEquals(PhoneCheckStatus.SKIPPED, phoneCheckStatus(index, attempt.copy(skipped = true)))
            assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(index, attempt.copy(available = 0)))
            assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(index, attempt.copy(permissionDenied = true)))
            assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(index, attempt))
            assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(index, attempt.copy(observation = 0)))
            assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(index, attempt.copy(accepted = true)))
            assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(index, attempt.copy(accepted = true, observation = 2)))
            assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(index, attempt.copy(accepted = true, observation = 0)))
            assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(index, attempt.copy(accepted = true, observation = 1)))
            assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(index, attempt.copy(accepted = true, observation = 0, mediaError = true)))
        }
    }

    @Test fun gpsRejectsStaleAndFutureSamples() {
        assertFalse(gpsFreshSample(100L, 99L, 200L))
        assertTrue(gpsFreshSample(100L, 100L, 200L))
        assertTrue(gpsFreshSample(100L, 200L, 200L))
        assertFalse(gpsFreshSample(100L, 201L, 200L))
        assertFalse(gpsFreshSample(-1L, 100L, 200L))
    }

    @Test fun gpsAccuracyRejectsInvalidValues() {
        assertNull(gpsAccuracyOrNull(null))
        assertNull(gpsAccuracyOrNull(Float.NaN))
        assertNull(gpsAccuracyOrNull(Float.POSITIVE_INFINITY))
        assertNull(gpsAccuracyOrNull(-1f))
        assertEquals(4.5f, gpsAccuracyOrNull(4.5f)!!, 0f)
        assertEquals(0f, gpsAccuracyOrNull(0f)!!, 0f)
    }

    @Test fun gpsReportDoesNotTreatSatelliteCountsOrTimeoutAsFix() {
        val attempt = PhoneCheckEvidence(attempted = true, gpsState = PhoneGpsState.WAITING, gpsSatellites = 12, gpsUsed = 7)
        assertEquals(PhoneCheckStatus.NOT_DONE, phoneCheckStatus(14, null))
        assertEquals(PhoneCheckStatus.SKIPPED, phoneCheckStatus(14, attempt.copy(skipped = true)))
        for (state in listOf(PhoneGpsState.NO_FEATURE, PhoneGpsState.DENIED, PhoneGpsState.APPROXIMATE_ONLY)) {
            assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(14, attempt.copy(gpsState = state)))
        }
        for (state in listOf(PhoneGpsState.WAITING, PhoneGpsState.DISABLED, PhoneGpsState.TIMEOUT, PhoneGpsState.STOPPED, PhoneGpsState.MOCK_ONLY, PhoneGpsState.RECEIVED)) {
            assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(14, attempt.copy(gpsState = state)))
        }
        assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(14, attempt.copy(gpsState = PhoneGpsState.ERROR)))
        assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(14, attempt.copy(gpsState = PhoneGpsState.RECEIVED, gpsFirstFixMs = 2500L)))
    }

    @Test fun wifiStabilityCountsOnlyOriginalNetworkAndValidReadings() {
        val samples = listOf(
            WifiStabilitySample(true, true, -50),
            WifiStabilitySample(true, false, -72),
            WifiStabilitySample(false, true, -25),
            WifiStabilitySample(true, true, -127),
            WifiStabilitySample(true, true, null))
        val s = summarizeWifiStability(samples, false)
        assertEquals(5, s.total)
        assertEquals(4, s.sameWifi)
        assertEquals(3, s.validated)
        assertEquals(2, s.rssiCount)
        assertEquals(-72, s.minRssi)
        assertEquals(-50, s.maxRssi)
        assertFalse(s.complete)
        assertTrue(wifiStabilityNeedsReview(s))
        val current = PhoneCheckEvidence(attempted = true, wifiState = PhoneWifiState.WIFI_VALIDATED, wifiStability = s)
        assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(9, current))
    }

    @Test fun wifiStabilityCompletionDoesNotInventSignalOrNetworkQuality() {
        val samples = List(WIFI_STABILITY_SAMPLES) { WifiStabilitySample(true, true, null) }
        val s = summarizeWifiStability(samples, true)
        assertTrue(s.complete)
        assertEquals(WIFI_STABILITY_SAMPLES, s.validated)
        assertNull(s.minRssi)
        assertNull(s.maxRssi)
        assertFalse(wifiStabilityNeedsReview(s))
        assertFalse(summarizeWifiStability(samples.dropLast(1), true).complete)
        assertFalse(wifiStabilityNeedsReview(null))
        assertFalse(wifiStabilityNeedsReview(summarizeWifiStability(emptyList(), false)))
    }

    @Test fun wifiExternalNumbersSupportBothDecimalFormatsWithoutInvalidValues() {
        assertEquals(247.6, parseWifiManualNumber("247,6")!!, 0.0001)
        assertEquals(96.4, parseWifiManualNumber("96.4")!!, 0.0001)
        assertEquals(0.0, parseWifiManualNumber("0")!!, 0.0001)
        for (invalid in listOf("", " ", "-1", "NaN", "Infinity", "1e4", "1.2.3", "1000001", "12 Mbps", "1,2345")) {
            assertNull(parseWifiManualNumber(invalid))
        }
        val e = PhoneCheckEvidence(attempted = true, wifiState = PhoneWifiState.NO_ACTIVE_NETWORK,
            wifiExternalSpeed = WifiExternalSpeed(247.6, null, 12.0, null))
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(9, e))
    }

    @Test fun reportDistinguishesAllSixStatusesAndPrioritizesReview() {
        val entries = List<PhoneCheckEvidence?>(PHONE_CHECK_COUNT) { null }.toMutableList()
        entries[0] = PhoneCheckEvidence(count = 48)
        entries[1] = PhoneCheckEvidence(count = 5, observation = 1)
        entries[2] = PhoneCheckEvidence(skipped = true)
        entries[3] = PhoneCheckEvidence(attempted = true, accepted = true)
        entries[4] = PhoneCheckEvidence(attempted = true, available = 0)
        val statuses = phoneReportStatuses(entries)
        assertEquals(PHONE_CHECK_COUNT, statuses.size)
        assertEquals(6, statuses.toSet().size)
        assertEquals(listOf(1, 3, 5), phoneReportOrder(statuses).take(3))
        assertEquals(1, phoneReportNext(statuses))
        assertEquals(0, phoneReportOrder(statuses).last())
    }

    @Test fun reportHandlesMissingEntriesAndNoPendingCheck() {
        assertEquals(List(PHONE_CHECK_COUNT) { PhoneCheckStatus.NOT_DONE }, phoneReportStatuses(emptyList()))
        assertEquals(0, phoneReportNext(phoneReportStatuses(emptyList())))
        assertNull(phoneReportNext(List(PHONE_CHECK_COUNT) { PhoneCheckStatus.OBSERVED }))
        assertNull(phoneReportNext(emptyList()))
    }

    @Test fun recordingIndividualOrRepeatedCheckReplacesOnlySelectedEntry() {
        val first = recordPhoneCheck(List<PhoneCheckEvidence?>(PHONE_CHECK_COUNT) { null }, 0, PhoneCheckEvidence(count = 48))
        val second = recordPhoneCheck(first, 7, PhoneCheckEvidence(attempted = true, available = 1, volumeMask = 3))
        assertEquals(2, second.count { it != null })
        assertEquals(first[0], second[0])
        assertNull(first[7])
        val repeated = recordPhoneCheck(second, 0, PhoneCheckEvidence(count = 20))
        assertEquals(48, second[0]?.count)
        assertEquals(20, repeated[0]?.count)
        assertEquals(second[7], repeated[7])
        assertEquals(second, recordPhoneCheck(second, -1, PhoneCheckEvidence()))
        assertEquals(second, recordPhoneCheck(second, PHONE_CHECK_COUNT, PhoneCheckEvidence()))
    }

    @Test fun unavailableSpeakerGeneratorIsDistinctFromFailedPlayback() {
        val unavailable = PhoneCheckEvidence(attempted = true, speakerGeneratorUnavailable = true)
        assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(2, unavailable))
        assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(2, unavailable.copy(observation = 0)))
        assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(2, PhoneCheckEvidence(attempted = true)))
        assertEquals(PhoneCheckStatus.NOT_DONE, phoneCheckStatus(2, PhoneCheckEvidence()))
        assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(3, unavailable))
    }

    @Test fun sensorVariationIsSeparateFromReadingAvailability() {
        assertFalse(sensorReactionObserved(3, listOf(5f), listOf(5f)))
        assertTrue(sensorReactionObserved(3, listOf(5f), listOf(0f)))
        assertTrue(sensorReactionObserved(0, listOf(0f, 0f, 9.8f), listOf(1f, 0f, 9.8f)))
        assertFalse(sensorReactionObserved(0, listOf(0f, 0f, 9.8f), listOf(0.01f, 0f, 9.8f)))
        assertTrue(sensorReactionObserved(1, listOf(0f, 0f, 0f), listOf(0f, 0.5f, 0f)))
        assertTrue(sensorReactionObserved(2, listOf(10f), listOf(20f)))
        assertFalse(sensorReactionObserved(2, listOf(10f), listOf(Float.NaN)))
        assertFalse(sensorReactionObserved(0, listOf(1f), listOf(2f)))
        assertFalse(sensorReactionObserved(-1, listOf(1f), listOf(2f)))
        val evidence = PhoneCheckEvidence(attempted = true, available = 2, count = 2,
            sensorAvailableMask = 9, sensorReadingMask = 9, sensorReactionMask = 1)
        assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(4, evidence))
        assertTrue(sensorEvidenceSummary(false, evidence).contains("Proximitate: citire primită; reacție neconfirmată"))
        assertTrue(sensorEvidenceSummary(true, evidence).contains("Gyroscope: not reported by Android"))
        assertTrue(sensorEvidenceSummary(true, evidence).contains("Accelerometer: reading received; change detected"))
    }

    @Test fun sensorReadingsUseSelectedLanguageAndLabelAxes() {
        val readings = listOf(1.25f, -2.5f, 9.81f)
        assertEquals("X: 1,25 · Y: -2,50 · Z: 9,81", sensorReadingText(false, readings, true))
        assertEquals("X: 1.25 · Y: -2.50 · Z: 9.81", sensorReadingText(true, readings, true))
        assertEquals("12,50", sensorReadingText(false, listOf(12.5f), false))
        assertEquals("unavailable", sensorReadingText(true, listOf(Float.NaN), false))
        assertEquals("indisponibil", sensorReadingText(false, listOf(Float.POSITIVE_INFINITY), false))
    }

    @Test fun leavingSectionRequiresConfirmationForAnyRecordedResult() {
        val empty = List<PhoneCheckEvidence?>(PHONE_CHECK_COUNT) { null }
        assertFalse(phoneSessionHasRecordedResults(empty))
        assertTrue(phoneSessionHasRecordedResults(recordPhoneCheck(empty, 0, PhoneCheckEvidence(count = 48))))
        assertTrue(phoneSessionHasRecordedResults(recordPhoneCheck(empty, 2, PhoneCheckEvidence(skipped = true))))
        assertTrue(phoneSessionHasRecordedResults(recordPhoneCheck(empty, 5, PhoneCheckEvidence())))
    }

    @Test fun permissionLossCannotBeReportedAsSuccessfulMediaCheck() {
        val audio = PhoneCheckEvidence(attempted = true, available = 1, audioSamples = 16000,
            audioPeak = 1000, accepted = true, observation = 0, permissionDenied = true)
        assertEquals(PhoneCheckStatus.UNAVAILABLE, microphoneCheckStatus(audio))
        assertEquals(PhoneCheckStatus.UNAVAILABLE, cameraCheckStatus(audio))
        assertEquals(PhoneCheckStatus.UNAVAILABLE, cameraCheckStatus(audio.copy(mediaError = true)))
        val bluetooth = PhoneCheckEvidence(attempted = true,
            bluetoothState = PhoneBluetoothState.PERMISSION_DENIED, observation = 0)
        assertEquals(PhoneCheckStatus.UNAVAILABLE, bluetoothCheckStatus(bluetooth))
        assertEquals(PhoneCheckStatus.UNAVAILABLE, gpsCheckStatus(PhoneCheckEvidence(
            attempted = true, gpsState = PhoneGpsState.DENIED, gpsFirstFixMs = 1000L)))
        assertEquals(PhoneCheckStatus.UNAVAILABLE, gpsCheckStatus(PhoneCheckEvidence(
            attempted = true, gpsState = PhoneGpsState.APPROXIMATE_ONLY, gpsFirstFixMs = 1000L)))
    }

    @Test fun graphicCompactLayoutRespondsToHeightOrFontScale() {
        assertFalse(phoneCompactGraphic(320f, 1.0f))
        assertFalse(phoneCompactGraphic(600f, 1.29f))
        assertTrue(phoneCompactGraphic(319f, 1.0f))
        assertTrue(phoneCompactGraphic(600f, 1.3f))
        assertTrue(phoneCompactGraphic(180f, 2.0f))
    }
    @Test fun sessionInterruptionPreservesRecordedEvidenceButNeverRecordsActiveAttempt() {
        val session = PhoneCheckSession()
        session.beginAttempt()
        session.record(0, PhoneCheckEvidence(count = 48))
        session.beginAttempt()
        session.interruptAttempt()
        assertTrue(session.interrupted)
        assertEquals(48, session.results[0]?.count)
        session.record(0, PhoneCheckEvidence(count = 1))
        assertEquals(48, session.results[0]?.count)
        assertNull(session.results[1])
        session.beginAttempt()
        assertFalse(session.interrupted)
        session.record(1, PhoneCheckEvidence(skipped = true))
        assertTrue(session.results[1]?.skipped == true)
    }

    @Test fun sessionResetDiscardsResultsAndInterruption() {
        val session = PhoneCheckSession()
        session.beginAttempt()
        session.record(2, PhoneCheckEvidence(skipped = true))
        session.beginAttempt()
        session.interruptAttempt()
        session.reset()
        assertFalse(session.interrupted)
        assertFalse(phoneSessionHasRecordedResults(session.results))
        session.record(0, PhoneCheckEvidence(count = 48))
        assertNull(session.results[0])
    }
    @Test fun recordedTouchProgressClassifiesAndSuggestsNextCheck() {
        val session = PhoneCheckSession()
        session.beginAttempt()
        session.record(0, PhoneCheckEvidence(count = 48))
        val statuses = phoneReportStatuses(session.results)
        assertEquals(PhoneCheckStatus.OBSERVED, statuses[0])
        assertEquals(1, statuses.count { it == PhoneCheckStatus.OBSERVED })
        assertEquals(14, statuses.count { it == PhoneCheckStatus.NOT_DONE })
        assertEquals(1, phoneReportNext(statuses))
    }

    @Test fun replacingTouchResultUsesCurrentAttemptCountNotOldSuccess() {
        val session = PhoneCheckSession()
        session.beginAttempt()
        session.record(0, PhoneCheckEvidence(count = 48))
        session.beginAttempt()
        session.record(0, PhoneCheckEvidence(count = 47))
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(0, session.results[0]))
        session.beginAttempt()
        session.record(0, PhoneCheckEvidence(count = 0))
        assertEquals(PhoneCheckStatus.NOT_DONE, phoneCheckStatus(0, session.results[0]))
    }
}
