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
internal fun scanInstallerLabel(pkg: String?, en: Boolean): String = when (pkg) {
    null, "" -> scanMetadataUnavailable(en)
    "com.android.vending" -> "Google Play"
    "com.sec.android.app.samsungapps" -> "Galaxy Store"
    else -> pkg
}

internal fun scanAppTypeLabel(system: Boolean?, en: Boolean): String = when (system) {
    true -> sm(en, "Aplicație de sistem", "System app")
    false -> sm(en, "Aplicație care nu face parte din sistem", "App that is not part of the system")
    null -> scanMetadataUnavailable(en)
}

internal fun scanAppEnabledLabel(enabled: Boolean?, en: Boolean): String = when (enabled) {
    true -> sm(en, "Activată", "Enabled")
    false -> sm(en, "Dezactivată", "Disabled")
    null -> sm(en, "Indisponibilă", "Unavailable")
}

internal fun scanAppTypeExplanation(system: Boolean?, en: Boolean): String? = when (system) {
    true -> sm(en, "Face parte dintre aplicațiile incluse în sistemul telefonului. Poate primi actualizări.",
        "It is one of the apps included in the phone's system. It may receive updates.")
    false -> sm(en, "Nu face parte din sistemul telefonului.", "It is not part of the phone's system.")
    null -> null
}

internal fun scanAppStatusExplanation(enabled: Boolean?, en: Boolean): String = when (enabled) {
    true -> sm(en, "Aplicația este activată în Android. Acest lucru nu înseamnă că funcționează în acest moment.",
        "The app is enabled in Android. This does not mean it is running right now.")
    false -> sm(en, "Aplicația nu este activată pentru utilizarea obișnuită în acest moment.",
        "The app is not enabled for normal use at this time.")
    null -> sm(en, "Android nu a oferit această informație.", "Android did not provide this information.")
}

internal fun scanSourceExplanation(pkg: String?, en: Boolean): String =
    if (pkg.isNullOrBlank()) sm(en, "Android nu a oferit această informație. Acest lucru nu înseamnă că aplicația este nesigură.",
        "Android did not provide this information. This does not mean the app is unsafe.")
    else sm(en, "Informație oferită de Android. Sursa poate fi diferită de locul primei instalări și nu garantează că aplicația este sigură.",
        "Information provided by Android. The source may differ from where the app was first installed and does not guarantee that the app is safe.")
