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
}
