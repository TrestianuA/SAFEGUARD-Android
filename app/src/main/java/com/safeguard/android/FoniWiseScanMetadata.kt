package com.safeguard.android

/** Plain bounded metadata. No clickable links, no embedded spans or invisible format controls. */
internal fun scanMetadataText(raw: String?, maxChars: Int): String? {
    if (raw == null || maxChars <= 0) return null
    val clean = raw.filter { ch ->
        (!ch.isISOControl() || ch == '\n' || ch == '\t') &&
            Character.getType(ch) != Character.FORMAT.toInt()
    }.trim()
    if (clean.isBlank()) return null
    if (clean.length <= maxChars) return clean
    val end = if (maxChars > 1 && Character.isHighSurrogate(clean[maxChars - 1])) maxChars - 1 else maxChars
    return clean.take(end).trimEnd() + "…"
}

private fun sm(en: Boolean, ro: String, english: String) = if (en) english else ro
internal fun scanMetadataUnavailable(en: Boolean) = sm(en, "Indisponibil", "Unavailable")

internal fun scanCategoryLabel(category: ScanDeclaredCategory?, en: Boolean): String = when (category) {
    ScanDeclaredCategory.GAME -> sm(en, "Jocuri", "Games")
    ScanDeclaredCategory.AUDIO -> sm(en, "Audio", "Audio")
    ScanDeclaredCategory.VIDEO -> sm(en, "Video", "Video")
    ScanDeclaredCategory.IMAGE -> sm(en, "Imagini", "Images")
    ScanDeclaredCategory.SOCIAL -> sm(en, "Socializare", "Social")
    ScanDeclaredCategory.NEWS -> sm(en, "Știri", "News")
    ScanDeclaredCategory.MAPS -> sm(en, "Hărți și navigație", "Maps and navigation")
    ScanDeclaredCategory.PRODUCTIVITY -> sm(en, "Productivitate", "Productivity")
    ScanDeclaredCategory.ACCESSIBILITY -> sm(en, "Accesibilitate", "Accessibility")
    null -> sm(en, "Indisponibilă", "Unavailable")
}

/** A label for the reported installer of record only. Not a signature or provenance check. */
internal fun scanInstallerLabel(pkg: String?, en: Boolean): String = when (pkg?.takeUnless { it.isBlank() }) {
    null -> scanMetadataUnavailable(en)
    "com.android.vending" -> "Google Play"
    "com.sec.android.app.samsungapps" -> "Galaxy Store"
    else -> pkg
}

internal fun scanAppTypeLabel(system: Boolean?, en: Boolean): String =
    sm(en, "Face parte din sistemul telefonului? ", "Is it part of the phone's system? ") + when (system) {
        true -> sm(en, "Da", "Yes")
        false -> sm(en, "Nu", "No")
        null -> scanMetadataUnavailable(en)
    }

internal fun scanAppEnabledLabel(enabled: Boolean?, en: Boolean): String =
    sm(en, "Aplicația este activată? ", "Is the app enabled? ") + when (enabled) {
        true -> sm(en, "Da", "Yes")
        false -> sm(en, "Nu", "No")
        null -> scanMetadataUnavailable(en)
    }

internal fun scanAppTypeExplanation(system: Boolean?, en: Boolean): String? = when (system) {
    true -> sm(en, "Este inclusă în sistemul telefonului și poate primi actualizări.",
        "It is included in the phone's system and may receive updates.")
    false -> sm(en, "Este o aplicație separată de sistemul Android.", "It is an app separate from the Android system.")
    null -> null
}

internal fun scanAppStatusExplanation(enabled: Boolean?, en: Boolean): String = when (enabled) {
    true -> sm(en, "Aplicația poate fi utilizată. Acest lucru nu înseamnă că funcționează în acest moment.",
        "The app can be used. This does not mean it is running right now.")
    false -> sm(en, "Aplicația este dezactivată în Android.", "The app is disabled in Android.")
    null -> sm(en, "Android nu a oferit această informație.", "Android did not provide this information.")
}

internal fun scanSourceExplanation(pkg: String?, en: Boolean): String =
    if (pkg.isNullOrBlank()) sm(en, "Android nu a oferit această informație. Acest lucru nu înseamnă că aplicația este nesigură.",
        "Android did not provide this information. This does not mean the app is unsafe.")
    else sm(en, "Informație oferită de Android. Sursa poate fi diferită de locul primei instalări și nu garantează că aplicația este sigură.",
        "Information provided by Android. The source may differ from where the app was first installed and does not guarantee that the app is safe.")


/** Presentation only: missing optional fields must not create empty rows or cards. */
internal enum class ScanMetadataField {
    DESCRIPTION, CATEGORY, VERSION, SYSTEM, ENABLED, SOURCE, INSTALL_DATE, UPDATE_DATE
}

internal fun scanVisibleMetadataFields(info: ScanInstallInfo?): Set<ScanMetadataField> = buildSet {
    if (!info?.description.isNullOrBlank()) add(ScanMetadataField.DESCRIPTION)
    if (info?.category != null) add(ScanMetadataField.CATEGORY)
    if (!info?.versionName.isNullOrBlank()) add(ScanMetadataField.VERSION)
    if (info?.systemApp != null) add(ScanMetadataField.SYSTEM)
    if (info?.enabled != null) add(ScanMetadataField.ENABLED)
    // Keep an explicit unknown source and its caveat; absence is not evidence of danger.
    add(ScanMetadataField.SOURCE)
    if (info?.firstInstallMillis?.let { it > 0L } == true) add(ScanMetadataField.INSTALL_DATE)
    if (info?.lastUpdateMillis?.let { it > 0L } == true) add(ScanMetadataField.UPDATE_DATE)
}

internal fun scanMetadataMissingNote(en: Boolean) = sm(en,
    "Sunt afișate informațiile disponibile prin Android. Unele informații pot lipsi.",
    "Available information from Android is shown. Some information may be missing.")
