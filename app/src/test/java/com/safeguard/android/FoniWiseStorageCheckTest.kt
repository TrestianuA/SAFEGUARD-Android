package com.safeguard.android

import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CancellationException
import org.junit.Assert.*
import org.junit.Test

class FoniWiseStorageCheckTest {
    @Test fun reserveAndRateAreExplicitAndBounded() {
        assertNull(storageSpaceGuard(STORAGE_RESERVE_BYTES + STORAGE_PROBE_BYTES))
        assertEquals(StorageProbeState.SPACE_LOW, storageSpaceGuard(STORAGE_RESERVE_BYTES + STORAGE_PROBE_BYTES - 1))
        assertEquals(StorageProbeState.SPACE_UNAVAILABLE, storageSpaceGuard(null))
        assertNull(storageRateMiBps(0))
        assertEquals(40.0, storageRateMiBps(100_000_000L)!!, 0.0001)
        assertFalse(storageProbeValid(StorageProbeResult(StorageProbeState.COMPLETE, 4_000_000_000L, 3_000_000_000L)))
        val valid = StorageProbeResult(StorageProbeState.COMPLETE, 100_000_000L, 200_000_000L)
        assertTrue(storageProbeValid(valid))
        assertEquals(PhoneCheckStatus.OBSERVED, phoneCheckStatus(17, PhoneCheckEvidence(attempted = true, storageProbe = valid)))
        assertTrue(storageProbeResultText(false, valid).contains("40,00 MiB/s"))
        assertTrue(storageProbeResultText(true, valid).contains("40.00 MiB/s"))
        assertEquals(PhoneCheckStatus.REVIEW, phoneCheckStatus(17, PhoneCheckEvidence(attempted = true, storageProbe = StorageProbeResult(StorageProbeState.MISMATCH))))
    }

    @Test fun actualFileRoundTripDeletesOnlyOwnedFile() {
        val directory = Files.createTempDirectory("foniwise-probe-test").toFile()
        try {
            val unrelated = File(directory, "unrelated.txt").apply { writeText("keep") }
            File(directory, STORAGE_PROBE_NAME).writeText("old")
            var ticks = 0L
            val result = runStorageProbeFile(directory, { Long.MAX_VALUE }, { null }, {}, { ++ticks * 1000L })
            assertTrue(storageProbeValid(result))
            assertFalse(File(directory, STORAGE_PROBE_NAME).exists())
            assertEquals("keep", unrelated.readText())
        } finally { directory.deleteRecursively() }
    }

    @Test fun lowSpaceAndCancellationDoNotLeaveProbeFile() {
        val directory = Files.createTempDirectory("foniwise-probe-test").toFile()
        try {
            var ticks = 0L
            val low = runStorageProbeFile(directory, { 0L }, { null }, {}, { ++ticks * 1000L })
            assertEquals(StorageProbeState.SPACE_LOW, low.state)
            assertFalse(File(directory, STORAGE_PROBE_NAME).exists())
            var checks = 0
            try {
                runStorageProbeFile(directory, { Long.MAX_VALUE }, { null }, {
                    if (++checks > 20) throw CancellationException("test")
                }, { ++ticks * 1000L })
                fail("Cancellation must propagate")
            } catch (_: CancellationException) {}
            assertFalse(File(directory, STORAGE_PROBE_NAME).exists())
        } finally { directory.deleteRecursively() }
    }

    @Test fun refusesReservedDirectoryWithoutDeletingIt() {
        val directory = Files.createTempDirectory("foniwise-probe-test").toFile()
        try {
            val reserved = File(directory, STORAGE_PROBE_NAME).apply { mkdir() }
            val result = runStorageProbeFile(directory, { Long.MAX_VALUE }, { null }, {}, { 0L })
            assertEquals(StorageProbeState.CLEANUP_ERROR, result.state)
            assertTrue(reserved.isDirectory)
        } finally { directory.deleteRecursively() }
    }
}
