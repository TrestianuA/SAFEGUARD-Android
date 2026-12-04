package com.safeguard.android

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Presentation only: keep the original scanner labels and evidence for recommendations.
internal enum class ScanAppGroup(val ro: String, val en: String) {
    MULTIPLE("Mai multe permisiuni", "Multiple permissions"),
    LOCATION("Locație", "Location"),
    CAMERA("Cameră și microfon", "Camera and microphone"),
    NEARBY("Bluetooth și dispozitive din apropiere", "Bluetooth and nearby devices"),
    FILES("Fișiere, fotografii, contacte și calendar", "Files, photos, contacts and calendar"),
    COMMUNICATION("Apeluri și mesaje", "Calls and messages"),
    ACTIVITY("Activitate fizică și senzori corporali", "Physical activity and body sensors"),
    OTHER("Alte permisiuni", "Other permissions"),
    NOTIFICATIONS("Doar notificări", "Notifications only"),
    SPECIAL("Accesări speciale", "Special access");
    fun label(en: Boolean) = if (en) this.en else ro
    // Explicit navigation titles; compact labels remain in per-app summaries.
    fun title(en: Boolean): String = when (this) {
        MULTIPLE -> if (en) "Apps with multiple permissions" else "Aplicații cu mai multe permisiuni"
        LOCATION -> if (en) "Apps with location access" else "Aplicații cu acces la locație"
        CAMERA -> if (en) "Apps with camera or microphone access" else "Aplicații cu acces la cameră sau microfon"
        NEARBY -> if (en) "Apps with Bluetooth and nearby device access" else "Aplicații cu acces la Bluetooth și dispozitive din apropiere"
        FILES -> if (en) "Apps with access to files, photos, contacts or calendar" else "Aplicații cu acces la fișiere, fotografii, contacte sau calendar"
        COMMUNICATION -> if (en) "Apps with access to calls or messages" else "Aplicații cu acces la apeluri sau mesaje"
        ACTIVITY -> if (en) "Apps with access to physical activity information or body sensors" else "Aplicații cu acces la informații despre activitatea fizică sau la senzori corporali"
        OTHER -> if (en) "Apps with other permissions" else "Aplicații cu alte permisiuni"
        NOTIFICATIONS -> if (en) "Apps with permission only to show notifications" else "Aplicații cu permisiune doar pentru afișarea notificărilor"
        SPECIAL -> if (en) "Apps with special access" else "Aplicații cu accesări speciale"
    }
}
internal data class ScanPermissionText(val group: ScanAppGroup, val ro: String, val en: String, val roDetail: String, val enDetail: String) {
    fun label(en: Boolean) = if (en) this.en else ro
    fun detail(en: Boolean) = if (en) enDetail else roDetail
}
internal val scanPermissionTexts = mapOf(
    "Cameră" to ScanPermissionText(ScanAppGroup.CAMERA, "Poate folosi camera", "Can use the camera", "De exemplu, pentru fotografii sau apeluri video.", "For example, for photos or video calls."),
    "Microfon" to ScanPermissionText(ScanAppGroup.CAMERA, "Poate folosi microfonul", "Can use the microphone", "De exemplu, pentru apeluri sau înregistrări audio.", "For example, for calls or audio recordings."),
    "Locație precisă" to ScanPermissionText(ScanAppGroup.LOCATION, "Locație precisă", "Precise location", "Aplicația poate afla cu precizie unde se află telefonul tău. Precizia depinde de telefon și de condiții.", "The app can obtain the precise location of your phone. Accuracy depends on the phone and conditions."),
    "Locație aproximativă" to ScanPermissionText(ScanAppGroup.LOCATION, "Locație aproximativă", "Approximate location", "Aplicația poate afla zona în care te afli, fără să primească poziția exactă prin această permisiune.", "The app can find the area you are in, without receiving your exact location through this permission."),
    "Locație în fundal" to ScanPermissionText(ScanAppGroup.LOCATION, "Poate accesa locația și când nu folosești activ aplicația", "Can access location even when you are not actively using the app", "Accesul efectiv depinde de restricțiile Android.", "Actual access depends on Android restrictions."),
    "Contacte" to ScanPermissionText(ScanAppGroup.FILES, "Poate vedea contactele salvate", "Can read saved contacts", "De exemplu, nume și numere din agenda telefonului.", "For example, names and numbers in the address book."),
    "Modificare contacte" to ScanPermissionText(ScanAppGroup.FILES, "Poate adăuga sau modifica contacte", "Can add or edit contacts", "Poate include ștergerea contactelor.", "This can include deleting contacts."),
    "Citire SMS" to ScanPermissionText(ScanAppGroup.COMMUNICATION, "Poate citi mesaje SMS", "Can read SMS messages", "În limitele accesului permis de Android.", "Within the access allowed by Android."),
    "Primire SMS" to ScanPermissionText(ScanAppGroup.COMMUNICATION, "Poate primi informații despre SMS-urile sosite", "Can receive incoming SMS information", "Nu este același lucru cu permisiunea de a citi toate SMS-urile salvate.", "This is not the same as permission to read all stored SMS."),
    "Primire MMS" to ScanPermissionText(ScanAppGroup.COMMUNICATION, "Poate primi mesaje multimedia MMS", "Can receive MMS messages", "MMS poate include imagini sau alte fișiere.", "MMS can include images or other files."),
    "Primire mesaje WAP Push" to ScanPermissionText(ScanAppGroup.COMMUNICATION, "Poate primi mesaje de serviciu WAP Push", "Can receive WAP Push service messages", "Un tip de mesaj folosit de unele servicii mobile.", "A message type used by some mobile services."),
    "Trimitere SMS" to ScanPermissionText(ScanAppGroup.COMMUNICATION, "Poate trimite SMS-uri", "Can send SMS messages", "Trimiterea poate implica un cost conform abonamentului.", "Sending may incur charges under your plan."),
    "Citire calendar" to ScanPermissionText(ScanAppGroup.FILES, "Poate vedea evenimentele din calendar", "Can read calendar events", "De exemplu, întâlniri și programări.", "For example, meetings and appointments."),
    "Modificare calendar" to ScanPermissionText(ScanAppGroup.FILES, "Poate adăuga sau modifica evenimente în calendar", "Can add or edit calendar events", "Poate include ștergerea evenimentelor.", "This can include deleting events."),
    "Istoric apeluri" to ScanPermissionText(ScanAppGroup.COMMUNICATION, "Poate vedea istoricul apelurilor", "Can read call history", "De exemplu, numerele apelate și orele apelurilor, unde Android permite.", "For example, dialed numbers and call times, where Android permits."),
    "Modificare istoric apeluri" to ScanPermissionText(ScanAppGroup.COMMUNICATION, "Poate modifica istoricul apelurilor", "Can edit call history", "Poate include ștergerea unor intrări.", "This can include deleting entries."),
    "Stare telefon" to ScanPermissionText(ScanAppGroup.COMMUNICATION, "Poate afla anumite informații despre telefon și rețeaua mobilă", "Can access certain phone and mobile network information", "Accesul la identificatori și alte date depinde de versiunea Android.", "Access to identifiers and other data depends on the Android version."),
    "Numere de telefon" to ScanPermissionText(ScanAppGroup.COMMUNICATION, "Poate afla numărul asociat telefonului, dacă este disponibil", "Can access the phone number if available", "Android sau operatorul poate să nu ofere numărul.", "Android or the carrier may not provide the number."),
    "Inițiere apeluri" to ScanPermissionText(ScanAppGroup.COMMUNICATION, "Poate iniția apeluri telefonice", "Can initiate phone calls", "Apelurile pot avea costuri; Android impune restricții.", "Calls may incur charges; Android imposes restrictions."),
    "Preluare apeluri" to ScanPermissionText(ScanAppGroup.COMMUNICATION, "Poate răspunde la apeluri telefonice", "Can answer phone calls", "În condițiile permise de Android.", "Under conditions allowed by Android."),
    "Senzori corporali" to ScanPermissionText(ScanAppGroup.ACTIVITY, "Poate accesa măsurători ale senzorilor corporali", "Can access body sensor measurements", "De exemplu, pulsul, dacă există un senzor compatibil.", "For example, heart rate, if a compatible sensor is available."),
    "Senzori corporali în fundal" to ScanPermissionText(ScanAppGroup.ACTIVITY, "Poate accesa senzori corporali și în fundal", "Can access body sensors in the background", "În limitele permisiunilor și restricțiilor Android.", "Within Android permissions and restrictions."),
    "Recunoașterea activității fizice" to ScanPermissionText(ScanAppGroup.ACTIVITY, "Poate recunoaște activități precum mersul sau alergarea", "Can recognize activities such as walking or running", "Nu înseamnă automat că înregistrează traseul tău.", "This does not automatically mean it records your route."),
    "Scanare dispozitive Bluetooth" to ScanPermissionText(ScanAppGroup.NEARBY, "Poate căuta dispozitive Bluetooth din apropiere", "Can look for nearby Bluetooth devices", "De exemplu, căști sau accesorii.", "For example, headphones or accessories."),
    "Conectare dispozitive Bluetooth" to ScanPermissionText(ScanAppGroup.NEARBY, "Poate comunica cu dispozitive Bluetooth", "Can communicate with Bluetooth devices", "De exemplu, cu o pereche de căști conectată.", "For example, with connected headphones."),
    "Detectabilitate Bluetooth" to ScanPermissionText(ScanAppGroup.NEARBY, "Poate face telefonul detectabil prin Bluetooth", "Can make the phone discoverable via Bluetooth", "Permite funcții prin care alte dispozitive pot detecta telefonul, în condițiile Android.", "Allows features through which other devices can discover the phone, subject to Android restrictions."),
    "Dispozitive Wi-Fi din apropiere" to ScanPermissionText(ScanAppGroup.NEARBY, "Poate interacționa cu dispozitive Wi-Fi din apropiere", "Can interact with nearby Wi-Fi devices", "În limitele funcțiilor și restricțiilor Android.", "Within Android features and restrictions."),
    "Citire stocare partajată (vechi)" to ScanPermissionText(ScanAppGroup.FILES, "Poate citi fișiere din spațiul partajat (acces de tip vechi)", "Can read shared storage files (legacy access)", "Nu include automat fișierele private ale altor aplicații; efectul depinde de Android.", "Does not automatically include other apps' private files; effect depends on Android."),
    "Modificare stocare partajată (vechi)" to ScanPermissionText(ScanAppGroup.FILES, "Poate modifica fișiere din spațiul partajat (acces de tip vechi)", "Can modify shared storage files (legacy access)", "Efectul depinde de versiunea Android și de aplicație.", "Effect depends on Android version and the app."),
    "Fotografii" to ScanPermissionText(ScanAppGroup.FILES, "Poate accesa fotografii din spațiul partajat", "Can access photos in shared storage", "Accesul efectiv poate fi limitat la selecția permisă de Android.", "Actual access may be limited to the selection allowed by Android."),
    "Videoclipuri" to ScanPermissionText(ScanAppGroup.FILES, "Poate accesa videoclipuri din spațiul partajat", "Can access videos in shared storage", "Accesul efectiv poate fi limitat la selecția permisă de Android.", "Actual access may be limited to the selection allowed by Android."),
    "Fișiere audio" to ScanPermissionText(ScanAppGroup.FILES, "Poate accesa fișiere audio din spațiul partajat", "Can access audio files in shared storage", "De exemplu, muzică sau înregistrări salvate acolo.", "For example, music or recordings stored there."),
    "Fotografii/video selectate" to ScanPermissionText(ScanAppGroup.FILES, "Poate accesa fotografiile și videoclipurile selectate de tine", "Can access photos and videos you selected", "Această permisiune privește selecția, nu exclude alte permisiuni media acordate separat.", "This permission concerns the selection; it does not rule out other separately granted media permissions."),
    "Trimitere notificări (nu citire)" to ScanPermissionText(ScanAppGroup.NOTIFICATIONS, "Poate afișa propriile notificări", "Can show its own notifications", "Această permisiune nu permite citirea notificărilor altor aplicații.", "This permission does not allow reading other apps' notifications.")
)
internal fun scanPermissionGroup(labels: List<String>): ScanAppGroup {
    val distinct = labels.distinct()
    val other = distinct.filter { scanPermissionTexts[it]?.group != ScanAppGroup.NOTIFICATIONS }
    if (other.isEmpty() && distinct.isNotEmpty()) return ScanAppGroup.NOTIFICATIONS
    // Treat approximate + precise location as one access family, not two independent capabilities.
    val effective = if ("Locație precisă" in other) other.filterNot { it == "Locație aproximativă" } else other
    if (effective.size > 1 || "Locație în fundal" in effective || "Senzori corporali în fundal" in effective) return ScanAppGroup.MULTIPLE
    return effective.firstOrNull()?.let { scanPermissionTexts[it]?.group } ?: ScanAppGroup.OTHER
}
internal data class ScanAppRow(val packageName: String, val appLabel: String, val permissions: List<String>, val special: List<SpecialAccessItem>)
internal fun scanAppRows(report: ScanReport): List<ScanAppRow> {
    val permissions = report.permissionApps.groupBy { it.packageName }
    val special = report.specialAccess.groupBy { it.packageName }
    return (permissions.keys + special.keys).distinct().map { pkg ->
        val p = permissions[pkg].orEmpty()
        val a = special[pkg].orEmpty()
        ScanAppRow(pkg, p.firstOrNull()?.appLabel ?: a.firstOrNull()?.appLabel ?: pkg,
            p.flatMap { it.grantedPermissions }.distinct(), a)
    }.sortedWith(compareBy<ScanAppRow> { it.appLabel.lowercase(Locale.ROOT) }.thenBy { it.packageName })
}
internal fun scanRowsInGroup(rows: List<ScanAppRow>, group: ScanAppGroup): List<ScanAppRow> =
    if (group == ScanAppGroup.SPECIAL) rows.filter { it.special.isNotEmpty() }
    else rows.filter { it.permissions.isNotEmpty() && scanPermissionGroup(it.permissions) == group }

internal fun scanInstallDate(millis: Long?, en: Boolean): String =
    millis?.takeIf { it > 0L }?.let {
        SimpleDateFormat(if (en) "yyyy-MM-dd" else "dd.MM.yyyy", Locale.ROOT).format(Date(it))
    } ?: if (en) "Unavailable" else "Indisponibilă"
