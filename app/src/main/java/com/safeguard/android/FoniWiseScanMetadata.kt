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
    null -> sm(en, "Neraportată", "Not reported")
}

/** A label for the reported installer of record only. Not a signature or provenance check. */
internal fun scanInstallerLabel(pkg: String?, en: Boolean): String = when (pkg) {
    null, "" -> scanMetadataUnavailable(en)
    "com.android.vending" -> "Google Play (com.android.vending)"
    "com.sec.android.app.samsungapps" -> "Galaxy Store (com.sec.android.app.samsungapps)"
    else -> pkg
}

internal fun scanAppTypeLabel(system: Boolean?, en: Boolean): String = when (system) {
    true -> sm(en, "Aplicație de sistem", "System app")
    false -> sm(en, "Aplicație non-sistem", "Non-system app")
    null -> scanMetadataUnavailable(en)
}

internal fun scanAppEnabledLabel(enabled: Boolean?, en: Boolean): String = when (enabled) {
    true -> sm(en, "Activată", "Enabled")
    false -> sm(en, "Dezactivată", "Disabled")
    null -> sm(en, "Indisponibilă", "Unavailable")
}
