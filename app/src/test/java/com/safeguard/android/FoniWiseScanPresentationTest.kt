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

    @Test fun appMetadataHasConservativeBilingualFallbacks() {
        val missing = ScanInstallInfo(null, null)
        assertNull(missing.description)
        assertNull(missing.enabled)
        assertNull(missing.systemApp)
        assertEquals("Indisponibilă", scanCategoryLabel(missing.category, false))
        assertEquals("Unavailable", scanCategoryLabel(missing.category, true))
        assertEquals("Unavailable", scanInstallerLabel(null, true))
        assertEquals("Aplicația este activată? Indisponibil", scanAppEnabledLabel(null, false))
        assertEquals("Is the app enabled? Unavailable", scanAppEnabledLabel(null, true))
        assertEquals("Is it part of the phone's system? Unavailable", scanAppTypeLabel(null, true))
        assertEquals("Face parte din sistemul telefonului? Indisponibil", scanAppTypeLabel(null, false))
        assertEquals("Aplicația este activată? Nu", scanAppEnabledLabel(false, false))
        assertEquals("Is the app enabled? No", scanAppEnabledLabel(false, true))
        assertEquals("Aplicația este activată? Da", scanAppEnabledLabel(true, false))
        assertEquals("Is the app enabled? Yes", scanAppEnabledLabel(true, true))
        assertEquals("Is it part of the phone's system? No", scanAppTypeLabel(false, true))
        assertEquals("Face parte din sistemul telefonului? Nu", scanAppTypeLabel(false, false))
        assertEquals("Face parte din sistemul telefonului? Da", scanAppTypeLabel(true, false))
        assertEquals("Is it part of the phone's system? Yes", scanAppTypeLabel(true, true))
        assertEquals("Este o aplicație separată de sistemul Android.", scanAppTypeExplanation(false, false))
        assertEquals("It is an app separate from the Android system.", scanAppTypeExplanation(false, true))
        assertEquals("Este inclusă în sistemul telefonului și poate primi actualizări.", scanAppTypeExplanation(true, false))
        assertEquals("It is included in the phone's system and may receive updates.", scanAppTypeExplanation(true, true))
        assertNull(scanAppTypeExplanation(null, true))
        assertTrue(ScanDeclaredCategory.values().all { scanCategoryLabel(it, false).isNotBlank() && scanCategoryLabel(it, true).isNotBlank() })
    }

    @Test fun installerLabelDoesNotGuessFromSimilarPackageNames() {
        assertEquals("Google Play", scanInstallerLabel("com.android.vending", false))
        assertEquals("Galaxy Store", scanInstallerLabel("com.sec.android.app.samsungapps", true))
        assertEquals("com.android.vending.fake", scanInstallerLabel("com.android.vending.fake", true))
        assertEquals("other.installer", scanInstallerLabel("other.installer", false))
    }

    @Test fun metadataIsPlainBoundedAndBlankIsUnavailable() {
        assertNull(scanMetadataText(null, 1200))
        assertNull(scanMetadataText("   ", 1200))
        assertEquals("abc", scanMetadataText(" a\u0000b\u202Ec ", 1200))
        assertEquals("abcd…", scanMetadataText("abcdef", 4))
        assertEquals("1.2.3", scanMetadataText(" 1.2.3 ", 160))
    }

    @Test fun plainLanguageExplanationsPreserveUncertainty() {
        assertNull(scanAppTypeExplanation(null, false))
        assertEquals("Aplicația poate fi utilizată. Acest lucru nu înseamnă că funcționează în acest moment.", scanAppStatusExplanation(true, false))
        assertEquals("The app can be used. This does not mean it is running right now.", scanAppStatusExplanation(true, true))
        assertEquals("Aplicația este dezactivată în Android.", scanAppStatusExplanation(false, false))
        assertEquals("The app is disabled in Android.", scanAppStatusExplanation(false, true))
        assertEquals("Android nu a oferit această informație.", scanAppStatusExplanation(null, false))
        assertEquals("Android did not provide this information.", scanAppStatusExplanation(null, true))
        assertTrue(scanSourceExplanation(null, false).contains("nu înseamnă că aplicația este nesigură"))
        assertTrue(scanSourceExplanation("com.android.vending", true).contains("does not guarantee"))
        assertTrue(scanSourceExplanation("com.android.vending", false).contains("primei instalări"))
        assertEquals("Locație precisă", scanPermissionTexts.getValue("Locație precisă").ro)
        assertTrue(scanPermissionTexts.getValue("Locație aproximativă").roDetail.contains("prin această permisiune"))
    }

    @Test fun metadataVisibilityOmitsUnknownOptionalFieldsButKeepsSource() {
        val sourceOnly = setOf(ScanMetadataField.SOURCE)
        assertEquals(sourceOnly, scanVisibleMetadataFields(null))
        assertEquals(sourceOnly, scanVisibleMetadataFields(ScanInstallInfo(null, null)))
        assertEquals(sourceOnly, scanVisibleMetadataFields(ScanInstallInfo(0L, -1L, versionName = " ", description = "\t", installerPackage = " ")))
        assertEquals("Indisponibil", scanInstallerLabel(" ", false))
        assertEquals("Unavailable", scanInstallerLabel(" ", true))
        assertTrue(scanSourceExplanation(" ", false).contains("nu înseamnă că aplicația este nesigură"))
    }

    @Test fun metadataVisibilityKeepsFalseStatesAndIndependentOptionalFields() {
        val source = ScanMetadataField.SOURCE
        val base = ScanInstallInfo(null, null)
        assertEquals(setOf(source, ScanMetadataField.DESCRIPTION), scanVisibleMetadataFields(base.copy(description = "Example")))
        assertEquals(setOf(source, ScanMetadataField.CATEGORY), scanVisibleMetadataFields(base.copy(category = ScanDeclaredCategory.MAPS)))
        assertEquals(setOf(source, ScanMetadataField.VERSION), scanVisibleMetadataFields(base.copy(versionName = "1.2")))
        assertEquals(setOf(source, ScanMetadataField.SYSTEM), scanVisibleMetadataFields(base.copy(systemApp = false)))
        assertEquals(setOf(source, ScanMetadataField.ENABLED), scanVisibleMetadataFields(base.copy(enabled = false)))
        assertEquals(setOf(source, ScanMetadataField.INSTALL_DATE), scanVisibleMetadataFields(base.copy(firstInstallMillis = 1L)))
        assertEquals(setOf(source, ScanMetadataField.UPDATE_DATE), scanVisibleMetadataFields(base.copy(lastUpdateMillis = 1L)))
        val all = ScanInstallInfo(1L, 2L, "1.2", ScanDeclaredCategory.MAPS, "com.android.vending", false, true, "Example")
        assertEquals(ScanMetadataField.values().toSet(), scanVisibleMetadataFields(all))
        assertEquals("Sunt afișate informațiile disponibile prin Android. Unele informații pot lipsi.", scanMetadataMissingNote(false))
        assertEquals("Available information from Android is shown. Some information may be missing.", scanMetadataMissingNote(true))
    }

}
