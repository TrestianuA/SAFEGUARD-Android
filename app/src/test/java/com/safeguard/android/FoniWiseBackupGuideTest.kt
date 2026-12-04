package com.safeguard.android

import org.junit.Assert.assertEquals
import org.junit.Test

class FoniWiseBackupGuideTest {
    @Test fun checklistStartsUnconfirmed() {
        assertEquals(9, backupCheckCount(0, 0))
        assertEquals(0, backupCheckCount(0, 1))
        assertEquals(0, backupCheckCount(0, 2))
    }

    @Test fun confirmationAndExclusionAreMutuallyExclusive() {
        var mask = setBackupCheckState(0, 3, 1)
        assertEquals(1, backupCheckCount(mask, 1))
        mask = setBackupCheckState(mask, 3, 2)
        assertEquals(0, backupCheckCount(mask, 1))
        assertEquals(1, backupCheckCount(mask, 2))
        assertEquals(8, backupCheckCount(mask, 0))
        assertEquals(0, setBackupCheckState(mask, 3, 0))
    }

    @Test fun eachCategoryIsIndependentAndInvalidChangesAreIgnored() {
        var mask = 0
        for (index in 0 until BACKUP_CHECK_COUNT) {
            mask = setBackupCheckState(mask, index, if (index % 2 == 0) 1 else 2)
        }
        assertEquals(5, backupCheckCount(mask, 1))
        assertEquals(4, backupCheckCount(mask, 2))
        assertEquals(0, backupCheckCount(mask, 0))
        assertEquals(mask, setBackupCheckState(mask, -1, 1))
        assertEquals(mask, setBackupCheckState(mask, 9, 1))
        assertEquals(mask, setBackupCheckState(mask, 0, 3))
    }
}
