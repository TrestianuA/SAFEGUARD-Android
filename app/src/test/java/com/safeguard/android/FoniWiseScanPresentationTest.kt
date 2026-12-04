package com.safeguard.android

import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

class FoniWiseScanPresentationTest {
    private val notice = "Trimitere notificări (nu citire)"
    private fun report(apps: List<PermissionApp>, special: List<SpecialAccessItem> = emptyList()) =
        ScanReport("model", "14", 34, "", apps.size, apps.size, apps, special)

    @Test fun groupsDoNotTreatPostingNotificationsAsReadingOrThreat() {
        assertEquals(ScanAppGroup.NOTIFICATIONS, scanPermissionGroup(listOf(notice)))
        assertEquals(ScanAppGroup.CAMERA, scanPermissionGroup(listOf("Cameră", notice)))
        assertEquals(ScanAppGroup.LOCATION, scanPermissionGroup(listOf("Locație precisă", "Locație aproximativă", notice)))
        assertEquals(ScanAppGroup.MULTIPLE, scanPermissionGroup(listOf("Locație în fundal", notice)))
        assertEquals(ScanAppGroup.MULTIPLE, scanPermissionGroup(listOf("Cameră", "Microfon", notice)))
        assertEquals(ScanAppGroup.MULTIPLE, scanPermissionGroup(listOf("Scanare dispozitive Bluetooth", "Conectare dispozitive Bluetooth", notice)))
        assertEquals(ScanAppGroup.OTHER, scanPermissionGroup(listOf("future permission")))
    }

    @Test fun completeInventoryHasNoFortyAppCapAndNoLostSpecialAccess() {
        val apps = (1..55).map { PermissionApp("App $it", "test.app.$it", listOf(notice)) }
        val special = listOf(
            SpecialAccessItem("category", "App 1", "test.app.1", "description", SettingsTarget.NOTIFICATION_LISTENERS),
            SpecialAccessItem("category", "App 1", "test.app.1", "description", SettingsTarget.ACCESSIBILITY),
            SpecialAccessItem("category", "Special only", "test.special", "description", SettingsTarget.OVERLAY))
        val rows = scanAppRows(report(apps, special))
        assertEquals(56, rows.size)
        assertEquals(55, scanRowsInGroup(rows, ScanAppGroup.NOTIFICATIONS).size)
        val reported = ScanAppGroup.values().filter { it != ScanAppGroup.SPECIAL }.flatMap { scanRowsInGroup(rows, it) }
        assertEquals(apps.map { it.packageName }.toSet(), reported.map { it.packageName }.toSet())
        assertEquals(55, reported.size)
        assertEquals(2, scanRowsInGroup(rows, ScanAppGroup.SPECIAL).size)
        assertEquals(2, rows.single { it.packageName == "test.app.1" }.special.size)
        assertEquals(3, rows.sumOf { it.special.size })
    }

    @Test fun permissionExplanationsAreBilingualAndExplicitAboutNotifications() {
        assertEquals(34, scanPermissionTexts.size)
        assertTrue(scanPermissionTexts.values.all { it.ro.isNotBlank() && it.en.isNotBlank() &&
            it.roDetail.isNotBlank() && it.enDetail.isNotBlank() && it.ro != it.en && it.roDetail != it.enDetail })
        assertTrue(scanPermissionTexts.getValue(notice).enDetail.contains("does not allow reading"))
        assertTrue(scanPermissionTexts.getValue("Fotografii/video selectate").enDetail.contains("does not rule out"))
    }

    @Test fun datesAreLocalizedAndMissingValuesStayUnavailable() {
        val millis = Calendar.getInstance().apply { clear(); set(2023, Calendar.JUNE, 5, 12, 0) }.timeInMillis
        assertEquals("05.06.2023", scanInstallDate(millis, false))
        assertEquals("2023-06-05", scanInstallDate(millis, true))
        assertEquals("Indisponibilă", scanInstallDate(null, false))
        assertEquals("Unavailable", scanInstallDate(0, true))
        assertEquals("Unavailable", scanInstallDate(-1, true))
        assertTrue(report(emptyList()).appInstallInfo.isEmpty())
    }
    @Test fun groupNavigationTitlesAreExplicitBilingualAndKeepCompactSummaries() {
        val groups = ScanAppGroup.values()
        assertEquals(10, groups.size)
        assertTrue(groups.all { it.title(false).startsWith("Aplicații cu ") && it.title(true).startsWith("Apps with ") })
        assertEquals(10, groups.map { it.title(false) }.toSet().size)
        assertEquals(10, groups.map { it.title(true) }.toSet().size)
        assertEquals("Aplicații cu acces la cameră sau microfon", ScanAppGroup.CAMERA.title(false))
        assertEquals("Apps with camera or microphone access", ScanAppGroup.CAMERA.title(true))
        assertEquals("Locație", ScanAppGroup.LOCATION.label(false))
        assertEquals("Location", ScanAppGroup.LOCATION.label(true))
    }

}
