package com.safeguard.android

data class PermissionApp(
    val appLabel: String,
    val packageName: String,
    val grantedPermissions: List<String>
)

enum class SettingsTarget {
    APP_DETAILS,
    ACCESSIBILITY,
    NOTIFICATION_LISTENERS,
    DEVICE_SECURITY,
    OVERLAY,
    UNKNOWN_APP_SOURCES,
    ALL_FILES_ACCESS,
    USAGE_ACCESS
}

data class SpecialAccessItem(
    val category: String,
    val appLabel: String,
    val packageName: String,
    val explanation: String,
    val settingsTarget: SettingsTarget
)

data class ScanReport(
    val deviceModel: String,
    val androidRelease: String,
    val sdkInt: Int,
    val securityPatch: String,
    val installedApps: Int,
    val userApps: Int,
    val permissionApps: List<PermissionApp>,
    val specialAccess: List<SpecialAccessItem>,
    val coverage: Map<ScanCheck, ScanCoverage> = emptyMap(),
    val appInstallInfo: Map<String, ScanInstallInfo> = emptyMap()
)

/** Public PackageManager metadata at scan time, not an update log or security verdict. Never persisted. */
data class ScanInstallInfo(
    val firstInstallMillis: Long?,
    val lastUpdateMillis: Long?,
    val versionName: String? = null,
    val category: ScanDeclaredCategory? = null,
    val installerPackage: String? = null,
    val systemApp: Boolean? = null,
    val enabled: Boolean? = null,
    val description: String? = null
)

enum class ScanDeclaredCategory {
    GAME, AUDIO, VIDEO, IMAGE, SOCIAL, NEWS, MAPS, PRODUCTIVITY, ACCESSIBILITY
}


/** Coverage of the limited local review, not a verdict on device safety. */
enum class ScanCheck(val ro: String, val en: String) {
    PERMISSIONS("Permisiuni sensibile", "Sensitive permissions"),
    ACCESSIBILITY("Servicii de accesibilitate", "Accessibility services"),
    NOTIFICATIONS("Acces la notificări", "Notification access"),
    ADMINS("Administratori dispozitiv", "Device administrators"),
    OVERLAY("Afișare peste aplicații", "Display over other apps"),
    INSTALL("Instalare din surse necunoscute", "Install unknown apps"),
    ALL_FILES("Acces la toate fișierele", "All files access"),
    USAGE("Date de utilizare", "Usage access")
}

enum class ScanCoverageState { CHECKED, PARTIAL, UNAVAILABLE, NOT_APPLICABLE }

data class ScanCoverage(val checked: Int = 0, val unknown: Int = 0, val applicable: Boolean = true) {
    val state: ScanCoverageState get() = when {
        !applicable -> ScanCoverageState.NOT_APPLICABLE
        checked == 0 -> ScanCoverageState.UNAVAILABLE
        unknown > 0 -> ScanCoverageState.PARTIAL
        else -> ScanCoverageState.CHECKED
    }
}

internal fun ScanReport.coverageFor(check: ScanCheck): ScanCoverage = coverage[check] ?: ScanCoverage()

internal fun ScanCoverage.label(english: Boolean): String = when (state) {
    ScanCoverageState.CHECKED -> if (english) "Checked within scope" else "Verificat în limitele analizei"
    ScanCoverageState.PARTIAL -> if (english) "Partially checked" else "Verificat parțial"
    ScanCoverageState.UNAVAILABLE -> if (english) "Check unavailable" else "Verificare indisponibilă"
    ScanCoverageState.NOT_APPLICABLE -> if (english) "Not applicable within scope" else "Nu se aplică în limitele analizei"
}

internal fun ScanCoverage.hasUnknown(): Boolean =
    state == ScanCoverageState.PARTIAL || state == ScanCoverageState.UNAVAILABLE

/** Count a failed or indeterminate read separately from a confirmed negative. */
internal class ScanCoverageCounter {
    private var checked = 0
    private var unknown = 0
    fun record(value: Boolean?): Boolean {
        if (value == null) unknown++ else checked++
        return value == true
    }
    fun snapshot(applicable: Boolean = true) = ScanCoverage(checked, unknown, applicable)
}
