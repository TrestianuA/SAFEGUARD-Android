package com.safeguard.android

import org.junit.Assert.*
import org.junit.Test

class FoniWiseAutonomyTest {
    private fun samples(ma: Double = -780.0, level: Int = 64, temp: Double = 33.0) =
        List(30) { PhoneCheckEvidence(attempted = true, powerSource = 0,
            chargeState = PhoneChargeState.DISCONNECTED,
            batteryReading = BatteryCheckReading(level, temp, 4.0, ma, null)) }
    private fun run(ma: Double = -780.0, level: Int = 64, temp: Double = 33.0, time: Long = 60000L) =
        autonomyRun(samples(ma, level, temp), time, 58000L)

    @Test fun comparisonUsesRealMeanDischargeAndSignedDifference() {
        val before = run()
        val after = run(-490.0, time = 180000L)
        val result = autonomyCompare(before, after, true)
        assertNull(result.limit)
        assertEquals(290.0, result.differenceMa!!, 0.001)
        assertEquals(37.179487, result.reductionPercent!!, 0.001)
        assertTrue(autonomyCompare(after.copy(finishedAt = 60000), before.copy(finishedAt = 180000), true).reductionPercent!! < 0)
    }
    @Test fun invalidSeriesNeverProducesComparisonPercent() {
        val base = run()
        val cases = listOf(
            base.copy(samples = 29) to AutonomyLimit.INCOMPLETE,
            base.copy(valid = 23) to AutonomyLimit.INCOMPLETE,
            base.copy(durationMs = 80000) to AutonomyLimit.INCOMPLETE,
            base.copy(unplugged = false) to AutonomyLimit.POWER,
            base.copy(dischargeOnly = false) to AutonomyLimit.CURRENT,
            base.copy(meanMa = 0.0) to AutonomyLimit.CURRENT,
            base.copy(minLevel = null) to AutonomyLimit.LEVEL,
            base.copy(minTemp = null) to AutonomyLimit.TEMPERATURE
        )
        for ((invalid, reason) in cases) {
            val result = autonomyCompare(base, invalid.copy(finishedAt = 180000), true)
            assertEquals(reason, result.limit)
            assertNull(result.reductionPercent)
        }
        assertEquals(AutonomyLimit.LEVEL, autonomyCompare(base, run(level = 58, time = 180000), true).limit)
        assertEquals(AutonomyLimit.TEMPERATURE, autonomyCompare(base, run(temp = 36.1, time = 180000), true).limit)
        assertEquals(AutonomyLimit.TIME, autonomyCompare(base, run(time = 700000), true).limit)
        assertEquals(AutonomyLimit.CONDITIONS, autonomyCompare(base, run(time = 180000), false).limit)
    }
    @Test fun allSamplesMustBeUnpluggedAndOnlyNegativeCurrentIsAccepted() {
        val readings = samples().toMutableList()
        readings[5] = readings[5].copy(powerSource = -1)
        assertEquals(AutonomyLimit.POWER, autonomyRunLimit(autonomyRun(readings, 60000, 58000)))
        readings[5] = samples(0.0)[0]
        assertEquals(AutonomyLimit.CURRENT, autonomyRunLimit(autonomyRun(readings, 60000, 58000)))
    }
    @Test fun sessionPreservesReferenceUntilExplicitClearAndInvalidatesAfterChange() {
        val session = AutonomySession()
        session.saveBaseline(run())
        session.choose(AutonomyAction.DISPLAY)
        session.confirm(true)
        session.saveAfter(run(-490.0, time = 180000))
        assertNotNull(session.after)
        session.beginAfter()
        assertNull(session.after)
        assertNotNull(session.before)
        session.saveAfter(run(-490.0, time = 180000))
        session.choose(AutonomyAction.APP_USAGE)
        assertNotNull(session.before)
        assertNull(session.after)
        assertFalse(session.confirmed)
        session.clear()
        assertNull(session.before)
        assertNull(session.action)
    }
}
