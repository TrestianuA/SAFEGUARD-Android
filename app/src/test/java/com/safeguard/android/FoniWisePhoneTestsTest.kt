package com.safeguard.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        for (index in 0..5) {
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

    @Test fun sensorAbsenceIsNotAFailureAndPartialReadingsStayIncomplete() {
        assertEquals(PhoneCheckStatus.UNAVAILABLE, phoneCheckStatus(4, PhoneCheckEvidence(attempted = true)))
        assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(4, PhoneCheckEvidence(attempted = true, available = 3)))
        assertEquals(PhoneCheckStatus.INCOMPLETE, phoneCheckStatus(4, PhoneCheckEvidence(attempted = true, available = 3, count = 2)))
        assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(4, PhoneCheckEvidence(attempted = true, available = 3, count = 3)))
    }
}
