package com.safeguard.android

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Description
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val recNavy = Color(0xFF064D2B)
private val recGreen = Color(0xFF087C26)
private val recPale = Color(0xFFE7F8DB)
private fun rt(en: Boolean, ro: String, english: String) = if (en) english else ro
private fun recPriority(en: Boolean, p: RecommendationPriority) = when (p) {
    RecommendationPriority.SAFETY -> rt(en, "Prioritate de protecție", "Protective priority")
    RecommendationPriority.REVIEW -> rt(en, "Merită atenție", "Worth reviewing")
    RecommendationPriority.INFORMATION -> rt(en, "Observație orientativă", "Indicative observation")
    RecommendationPriority.LIMITED -> rt(en, "Date limitate", "Limited data")
}
private fun recAction(en: Boolean, a: RecommendationAction): String = when (a) {
    RecommendationAction.AUTONOMY -> rt(en, "Asistent pentru autonomie", "Battery life assistant")
    RecommendationAction.PERFORMANCE -> rt(en, "Citiri Android: RAM și stocare", "Android readings: RAM and storage")
    RecommendationAction.BACKUP -> rt(en, "Asistent pentru copii de siguranță", "Backup assistant")
    RecommendationAction.PHONE_GUIDE -> rt(en, "Verificarea telefonului și pregătirea resetării", "Phone check and reset preparation")
    RecommendationAction.BACKUP_LESSON -> rt(en, "Înțelege copiile de siguranță", "Understand backups")
    RecommendationAction.RESET_LESSON -> rt(en, "Înțelege resetarea telefonului", "Understand factory reset")
    RecommendationAction.SECURITY_STEPS -> rt(en, "Asistent de securitate în 3 pași", "Three-step security assistant")
    RecommendationAction.PRIVACY_GUIDE -> rt(en, "Verificarea confidențialității", "Privacy review")
    RecommendationAction.CACHE -> rt(en, "Curățare manuală cache: pași și avertismente", "Manual cache cleaning: steps and warnings")
    RecommendationAction.PERMISSIONS_LESSON -> rt(en, "Înțelege permisiunile aplicațiilor", "Understand app permissions")
    RecommendationAction.APPS_SETTINGS -> rt(en, "Deschide Setări aplicații", "Open Apps settings")
    RecommendationAction.STORAGE_SETTINGS -> rt(en, "Deschide setările stocării", "Open storage settings")
    RecommendationAction.WIFI_SETTINGS -> rt(en, "Deschide setările Wi-Fi", "Open Wi-Fi settings")
    RecommendationAction.BATTERY_SETTINGS -> rt(en, "Deschide setările bateriei", "Open battery settings")
    RecommendationAction.BATTERY_LESSON -> rt(en, "Înțelege bateria", "Understand the battery")
    RecommendationAction.RAM_LESSON -> rt(en, "Înțelege memoria RAM", "Understand RAM")
    RecommendationAction.SCAN -> rt(en, "Consultă scanarea de securitate", "Review the security scan")
    RecommendationAction.TESTS -> rt(en, "Mergi la verificările telefonului", "Go to phone checks")
    RecommendationAction.TOUCH_CHECK -> rt(en, "Reverifică ecranul tactil", "Recheck touchscreen")
    RecommendationAction.DISPLAY_CHECK -> rt(en, "Reverifică afișajul", "Recheck display")
    RecommendationAction.SENSORS_CHECK -> rt(en, "Reverifică senzorii", "Recheck sensors")
    RecommendationAction.MULTITOUCH_CHECK -> rt(en, "Reverifică Multitouch", "Recheck multitouch")
    RecommendationAction.MIC_CHECK -> rt(en, "Reverifică microfonul", "Recheck microphone")
}

private fun recCategoryIcon(c: RecommendationCategory): ImageVector = when (c) {
    RecommendationCategory.BATTERY -> Icons.Filled.BatteryChargingFull
    RecommendationCategory.PERFORMANCE -> Icons.Filled.Storage
    RecommendationCategory.CONNECTIVITY -> Icons.Filled.Wifi
    RecommendationCategory.SECURITY -> Icons.Filled.Security
    RecommendationCategory.BACKUP -> Icons.Filled.CloudUpload
}

private fun recActionIcon(a: RecommendationAction): ImageVector = when (a) {
    RecommendationAction.AUTONOMY, RecommendationAction.BATTERY_SETTINGS, RecommendationAction.BATTERY_LESSON -> Icons.Filled.BatteryChargingFull
    RecommendationAction.PERFORMANCE -> Icons.Filled.Assessment
    RecommendationAction.RAM_LESSON -> Icons.Filled.Storage
    RecommendationAction.CACHE, RecommendationAction.STORAGE_SETTINGS -> Icons.Filled.Storage
    RecommendationAction.BACKUP, RecommendationAction.BACKUP_LESSON -> Icons.Filled.CloudUpload
    RecommendationAction.PHONE_GUIDE, RecommendationAction.RESET_LESSON -> Icons.Filled.Smartphone
    RecommendationAction.SECURITY_STEPS, RecommendationAction.SCAN, RecommendationAction.PRIVACY_GUIDE -> Icons.Filled.Security
    RecommendationAction.PERMISSIONS_LESSON, RecommendationAction.APPS_SETTINGS -> Icons.Filled.Apps
    RecommendationAction.WIFI_SETTINGS -> Icons.Filled.Wifi
    RecommendationAction.TESTS, RecommendationAction.TOUCH_CHECK, RecommendationAction.DISPLAY_CHECK,
    RecommendationAction.SENSORS_CHECK, RecommendationAction.MULTITOUCH_CHECK, RecommendationAction.MIC_CHECK -> Icons.Filled.Smartphone
}

// Preserve the earlier approved guide descriptions as entry-point context.
private fun recGuideSubtitle(en: Boolean, a: RecommendationAction): String = when (a) {
    RecommendationAction.AUTONOMY -> rt(en, "Măsoară, aplică o singură modificare și compară descărcarea bateriei.", "Measure, make one change, then compare battery discharge.")
    RecommendationAction.BATTERY_LESSON -> rt(en, "Lecția existentă: înțelege funcționarea bateriei fără a repeta măsurătorile.", "Existing lesson: understand how the battery works without repeating measurements.")
    RecommendationAction.BATTERY_SETTINGS -> rt(en, "Consultă opțiunile Android; alegi tu dacă modifici ceva.", "Review Android options; you decide whether to change anything.")
    RecommendationAction.PERFORMANCE -> rt(en, "RAM · Stocare · Baterie · Android", "RAM · Storage · Battery · Android")
    RecommendationAction.RAM_LESSON -> rt(en, "Lecția existentă despre memoria de lucru și rolul Android.", "Existing lesson on working memory and Android\u0027s role.")
    RecommendationAction.STORAGE_SETTINGS -> rt(en, "Verifică spațiul disponibil și conținutul înainte de ștergere.", "Review available space and content before deleting.")
    RecommendationAction.BACKUP -> rt(en, "Alege o metodă de backup și verifică datele salvate înainte de resetare.", "Choose a backup method and review saved data before resetting.")
    RecommendationAction.PHONE_GUIDE -> rt(en, "Ghidul existent pentru verificarea telefonului și pregătirea resetării în siguranță.", "Existing guide for checking the phone and preparing safely for reset.")
    RecommendationAction.BACKUP_LESSON -> rt(en, "Lecția și simularea educativă existente despre copii independente și recuperare.", "Existing educational lesson and simulation about independent copies and recovery.")
    RecommendationAction.RESET_LESSON -> rt(en, "Lecția și simularea existente despre efectele resetării, fără operații reale.", "Existing lesson and simulation about reset effects, without real operations.")
    RecommendationAction.SECURITY_STEPS -> rt(en, "Trei verificări manuale: blocarea ecranului, actualizările Android și accesările speciale. FoniWise nu pretinde că citește setări inaccesibile.", "Three manual checks: screen lock, Android updates and special access. FoniWise does not claim to read inaccessible settings.")
    RecommendationAction.PRIVACY_GUIDE -> rt(en, "Localizare, microfon, cameră, accesibilitate, conturi și VPN. Nu confirmă sau exclude monitorizarea.", "Location, microphone, camera, accessibility, accounts and VPN. Does not confirm or rule out monitoring.")
    RecommendationAction.CACHE -> rt(en, "Verificarea cache-ului poate ajuta când o aplicație ocupă prea mult spațiu. Ștergerea cache-ului diferă de ștergerea datelor aplicației.", "Checking an app's cache may help when it uses too much storage. Clearing cache differs from clearing app data.")
    RecommendationAction.PERMISSIONS_LESSON -> rt(en, "Verifică permisiunile de care aplicațiile nu mai au nevoie. Modificarea lor poate afecta unele funcții.", "Review permissions you no longer need. Changing them may affect app features.")
    else -> ""
}


private fun recStorageTitle(en: Boolean, id: String): String? = when (id) {
    "space-info" -> rt(en, "Spațiul de stocare al telefonului", "Your phone's storage space")
    "space" -> rt(en, "Spațiul liber necesar testului de stocare", "Free space needed for the storage check")
    else -> null
}

@Composable
private fun RecommendationStorageGraphic(en: Boolean, overview: RecommendationStorageOverview, compact: Boolean = false) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(rt(en, "Spațiu liber", "Free space"), color = recNavy, style = MaterialTheme.typography.bodySmall)
        Text(storageAmountLabel(en, overview.freeBytes), color = recGreen, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        if (!compact) {
            Text(rt(en, "Spațiu total raportat de Android", "Total space reported by Android"), color = recNavy, style = MaterialTheme.typography.bodySmall)
            Text(storageAmountLabel(en, overview.totalBytes), color = recNavy, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(7.dp)).background(Color.White)) {
            if (overview.usedBytes > 0) Box(Modifier.weight(overview.usedFraction.toFloat()).fillMaxHeight().background(recGreen))
            if (overview.freeBytes > 0) Box(Modifier.weight(overview.freeFraction.toFloat()).fillMaxHeight().background(Color(0xFFB5F52C)))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(12.dp).background(recGreen, RoundedCornerShape(2.dp)))
            Text(rt(en, "Ocupat: ", "Used: ") + overview.usedPercent(en), color = recNavy)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(12.dp).background(Color(0xFFB5F52C), RoundedCornerShape(2.dp)))
            Text(rt(en, "Liber: ", "Free: ") + overview.freePercent(en), color = recNavy)
        }
        if (!compact) Text(rt(en, "GiB și MiB sunt unități de măsură pentru spațiul de stocare; 1 GiB = 1.024 MiB. Datele sunt de la ultima citire, nu dintr-o măsurare în timp real.", "GiB and MiB measure storage space; 1 GiB = 1,024 MiB. These values are from the last reading, not a live measurement."), style = MaterialTheme.typography.bodySmall, color = recNavy)
    }
}


private fun recPathIcon(icon: RecommendationPathIcon): ImageVector = when (icon) {
    RecommendationPathIcon.MEMORY -> Icons.Filled.Assessment
    RecommendationPathIcon.STORAGE -> Icons.Filled.Storage
    RecommendationPathIcon.TEMPERATURE -> Icons.Filled.Warning
    RecommendationPathIcon.APPS -> Icons.Filled.Apps
    RecommendationPathIcon.NETWORK -> Icons.Filled.Wifi
    RecommendationPathIcon.FILES -> Icons.Filled.CloudUpload
    RecommendationPathIcon.ACCESS -> Icons.Filled.Security
    RecommendationPathIcon.DISPLAY -> Icons.Filled.Smartphone
    RecommendationPathIcon.BATTERY -> Icons.Filled.BatteryChargingFull
    RecommendationPathIcon.CHARGING -> Icons.Filled.BatteryChargingFull
}

@Composable
private fun RecommendationExpandedPath(en: Boolean, path: RecommendationPracticalPath,
    detail: RecommendationPathDetail, onAction: (RecommendationAction) -> Unit) {
    Text(detail.explanationTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = recNavy)
    Text(path.explanation, color = recNavy)
    detail.causes.forEach { cause ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            cause.icon?.let { icon ->
                Box(Modifier.size(40.dp).background(Color.White, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                    Icon(recPathIcon(icon), contentDescription = null, tint = recGreen, modifier = Modifier.size(24.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(cause.title, fontWeight = FontWeight.Bold, color = recNavy)
                Text(cause.description, color = recNavy)
            }
        }
    }
    Surface(color = Color.White, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(rt(en, "Ce poți face, pas cu pas?", "What can you do, step by step?"),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = recGreen)
            Text(path.advice, color = recNavy)
            detail.steps.forEachIndexed { index, step ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.widthIn(min = 28.dp).heightIn(min = 28.dp).background(recPale, CircleShape).padding(4.dp),
                        contentAlignment = Alignment.Center) {
                        Text((index + 1).toString(), fontWeight = FontWeight.Bold, color = recNavy)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(step.title, fontWeight = FontWeight.Bold, color = recNavy)
                        Text(step.description, color = recNavy)
                    }
                }
            }
            FoniWiseNeonButton(onClick = { onAction(path.action) }, modifier = Modifier.fillMaxWidth()) {
                Text(detail.actionLabel)
            }
        }
    }
    Text(detail.verificationTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = recNavy)
    Text(path.verification, color = recNavy)
    detail.checks.forEach { question ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Filled.Checklist, contentDescription = null, tint = recGreen, modifier = Modifier.size(20.dp))
            Text(question, modifier = Modifier.weight(1f), color = recNavy)
        }
    }
    HorizontalDivider(color = Color(0xFFC5E9B6))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Icon(Icons.Filled.Warning, contentDescription = null, tint = recGreen, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(rt(en, "De reținut", "Keep in mind"), fontWeight = FontWeight.Bold, color = recNavy)
            Text(detail.warning, style = MaterialTheme.typography.bodySmall, color = recNavy)
        }
    }
}


private fun recRouteIcon(icon: String): ImageVector = when (icon) {
    "BatteryChargingFull" -> Icons.Filled.BatteryChargingFull
    "Warning" -> Icons.Filled.Warning
    "Smartphone" -> Icons.Filled.Smartphone
    "Storage" -> Icons.Filled.Storage
    "Apps" -> Icons.Filled.Apps
    "Description" -> Icons.Filled.Description
    "Wifi" -> Icons.Filled.Wifi
    "LocationOn" -> Icons.Filled.LocationOn
    "Bluetooth" -> Icons.Filled.Bluetooth
    "Security" -> Icons.Filled.Security
    "CloudUpload" -> Icons.Filled.CloudUpload
    else -> Icons.Filled.Smartphone
}
@Composable
private fun RecommendationDetailBack(en: Boolean, onBack: () -> Unit) {
    FoniWiseNeonTextButton(onClick = onBack) {
        Icon(Icons.Filled.ArrowBack, contentDescription = null)
        Text(rt(en, "Înapoi la categorie", "Back to category"))
    }
}
@Composable
private fun RecommendationFindingDetail(en: Boolean, item: RecommendationItem,
    device: RecommendationDeviceReadings?, onAction: (RecommendationAction) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = recPale), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            val storageTitle = recStorageTitle(en, item.id)
            val storageOverview = if (storageTitle != null) recommendationStorageOverview(device) else null
            Text(performanceRecommendationTitle(en, item.id) ?: batteryRecommendationTitle(en, item.id) ?: connectivityRecommendationTitle(en, item.id) ?: securityRecommendationTitle(en, item.id) ?: recPriority(en, item.priority), fontWeight = FontWeight.Bold, color = recNavy)
            Text(rt(en, "Sursă: ", "Source: ") + item.source, style = MaterialTheme.typography.bodySmall, color = recNavy)
            if (storageOverview != null) RecommendationStorageGraphic(en, storageOverview)
            if (item.id != "space-info" || storageOverview == null) {
                Text(rt(en, "Ce am observat", "What was observed"), fontWeight = FontWeight.SemiBold, color = recNavy)
                Text(item.finding, color = recNavy)
            }
            Text(if (item.category in listOf(RecommendationCategory.PERFORMANCE, RecommendationCategory.BATTERY)) rt(en, "Ce înseamnă pentru tine?", "What does this mean for you?") else rt(en, "Ce ar putea însemna", "What it could mean"), fontWeight = FontWeight.SemiBold, color = recNavy)
            Text(item.meaning, color = recNavy)
            Surface(color = Color.White, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (item.category in listOf(RecommendationCategory.PERFORMANCE, RecommendationCategory.BATTERY)) rt(en, "Ce poți face, pas cu pas?", "What can you do, step by step?") else rt(en, "Ce poți face", "What you can do"), fontWeight = FontWeight.Bold, color = recGreen)
                    Text(item.advice, color = recNavy)
                    if (storageTitle != null && item.action == RecommendationAction.STORAGE_SETTINGS) {
                        FoniWiseNeonButton(onClick = { onAction(RecommendationAction.STORAGE_SETTINGS) }, modifier = Modifier.fillMaxWidth()) {
                            Text(rt(en, "Vezi ce ocupă spațiul telefonului", "See what uses your phone's storage"))
                        }
                    }
                    item.verification?.let { verification ->
                        Text(if (item.category in listOf(RecommendationCategory.PERFORMANCE, RecommendationCategory.BATTERY)) rt(en, "Cum verifici dacă soluția a ajutat?", "How can you check if the solution helped?") else rt(en, "Cum verifici efectul", "How to check the effect"), fontWeight = FontWeight.Bold, color = recGreen)
                        Text(verification, color = recNavy)
                    }
                    if (storageTitle != null) {
                        FoniWiseNeonOutlinedButton(onClick = { onAction(RecommendationAction.PERFORMANCE) }, modifier = Modifier.fillMaxWidth()) {
                            Text(rt(en, "Actualizează și compară spațiul", "Refresh and compare storage"))
                        }
                    } else item.action?.let { a -> FoniWiseNeonOutlinedButton(onClick = { onAction(a) }, modifier = Modifier.fillMaxWidth()) { Text(recAction(en, a)) } }
                }
            }
        }
    }
}
@Composable
private fun RecommendationPracticalDetail(en: Boolean, link: RecommendationPathLink, onAction: (RecommendationAction) -> Unit) {
    val path = link.path
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(48.dp).background(recGreen, CircleShape), contentAlignment = Alignment.Center) {
            Icon(recRouteIcon(link.icon), contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Text(path.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = recNavy)
    }
    Text(rt(en, "Ghid opțional, nu o constatare despre telefonul tău.", "Optional guide, not a finding about your phone."), style = MaterialTheme.typography.bodySmall, color = recNavy)
    Card(colors = CardDefaults.cardColors(containerColor = recPale), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            val detail = path.detail
            if (detail != null) {
                RecommendationExpandedPath(en, path, detail, onAction)
            } else {
                Text(rt(en, "De ce se întâmplă acest lucru?", "Why might this happen?"), fontWeight = FontWeight.SemiBold, color = recNavy)
                Text(path.explanation, color = recNavy)
                Text(rt(en, "Ce poți face, pas cu pas?", "What can you do, step by step?"), fontWeight = FontWeight.SemiBold, color = recGreen)
                Text(path.advice, color = recNavy)
                Text(rt(en, "Cum verifici dacă soluția a ajutat?", "How can you check if the solution helped?"), fontWeight = FontWeight.SemiBold, color = recGreen)
                Text(path.verification, color = recNavy)
                FoniWiseNeonOutlinedButton(onClick = { onAction(path.action) }, modifier = Modifier.fillMaxWidth()) {
                    Text(recAction(en, path.action))
                }
            }
        }
    }
}

@Composable
internal fun FoniWiseRecommendationsPage(en: Boolean, category: RecommendationCategory?, detailKey: String?,
    results: List<PhoneCheckEvidence?>, device: RecommendationDeviceReadings?, scan: ScanReport?,
    autonomy: AutonomySession, onCategory: (RecommendationCategory?) -> Unit,
    onDetail: (String?) -> Unit, onClear: () -> Unit, onAction: (RecommendationAction) -> Unit) {
    val before = autonomy.before
    val after = autonomy.after
    val comparison = if (before != null && after != null) autonomyCompare(before, after, autonomy.confirmed) else null
    val items = buildRecommendations(en, results, device, scan, comparison)
    val recorded = results.count { it != null && !it.skipped }
    if (category != null && detailKey != null) {
        RecommendationDetailBack(en) { onDetail(null) }
        val link = recommendationPathLinks(en, category).firstOrNull { recommendationGuideKey(it.id) == detailKey }
        val item = items.firstOrNull { it.category == category && recommendationResultKey(it.id) == detailKey }
        when {
            link != null -> RecommendationPracticalDetail(en, link, onAction)
            item != null -> RecommendationFindingDetail(en, item, device, onAction)
            else -> Text(rt(en, "Rezultatul nu mai este disponibil sau s-a schimbat. Revino la categorie pentru informațiile actuale.",
                "The result is no longer available or has changed. Return to the category for the current information."), color = recNavy)
        }
        return
    }
    var sourcesExpanded by rememberSaveable { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text(rt(en, "Ștergi rezultatele?", "Clear results?")) },
        text = { Text(rt(en, "Se șterg rezultatele verificărilor și raportul din sesiune, inclusiv citirile RAM/stocare partajate. Scanarea și comparația autonomiei rămân neschimbate.",
            "This clears recorded phone checks and their report from the session, including shared RAM/storage readings. Scan and autonomy comparison remain unchanged.")) },
        confirmButton = { FoniWiseNeonTextButton(onClick = { confirmClear = false; onClear() }) { Text(rt(en, "Șterge rezultatele", "Clear results")) } },
        dismissButton = { FoniWiseNeonTextButton(onClick = { confirmClear = false }) { Text(rt(en, "Păstrează rezultatele", "Keep results")) } }
    )
    Text(rt(en, "Recomandări și acțiuni", "Recommendations & Actions"),
        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = recNavy)
    Text(rt(en, "Interpretăm rezultatele disponibile. Tu alegi ce aplici; FoniWise nu modifică automat setările Android.",
        "We interpret available results. You choose what to apply; FoniWise does not change Android settings automatically."), color = recNavy)
    if (category == null) {
        EducationTile(Icons.Filled.Assessment,
            rt(en, "Sursele analizei", "Analysis sources"),
            rt(en, "Verificări disponibile: ", "Available checks: ") + recorded + "/" + PHONE_CHECK_COUNT +
                if (sourcesExpanded) rt(en, " · Ascunde detaliile", " · Hide details") else rt(en, " · Vezi detaliile", " · View details")
        ) { sourcesExpanded = !sourcesExpanded }
        if (sourcesExpanded) {
            Card(colors = CardDefaults.cardColors(containerColor = recPale), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(rt(en, "Verificări disponibile: ", "Available checks: ") + recorded + "/" + PHONE_CHECK_COUNT, color = recNavy)
                    Text(if (device != null) rt(en, "Citiri RAM/stocare partajate", "Shared RAM/storage readings") else rt(en, "Citiri RAM/stocare nepartajate", "RAM/storage readings not shared"), color = recNavy)
                    Text(if (scan != null) rt(en, "Rezultat scanare disponibil în sesiune", "Scan result available in session") else rt(en, "Nicio scanare disponibilă", "No scan available"), color = recNavy)
                    Text(if (comparison != null) rt(en, "Comparație autonomie disponibilă", "Autonomy comparison available") else rt(en, "Nicio comparație autonomie completă", "No completed autonomy comparison"), color = recNavy)
                    Text(rt(en, "Rezultatele testelor sunt disponibile automat în această sesiune. O reverificare înregistrată înlocuiește doar rezultatul componentei respective. Datele pot proveni din momente diferite; nu sunt monitorizare în timp real și nu se salvează pe disc.",
                        "Phone check results are automatically available in this session. A recorded recheck replaces only that component's result. Readings may be from different times; they are not live monitoring and are not saved to disk."), style = MaterialTheme.typography.bodySmall, color = recNavy)
                    if (results.any { it != null } || device != null) FoniWiseNeonOutlinedButton(onClick = { confirmClear = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(rt(en, "Șterge rezultatele testelor și citirile RAM/stocare partajate", "Clear phone check results and shared RAM/storage readings"))
                    }
                }
            }
        }
        if (items.isEmpty()) Text(rt(en, "Nu există acțiuni specifice susținute de datele disponibile. Poți consulta ghidurile; aceasta nu certifică starea telefonului.",
            "No specific actions are supported by the available data. You can review the guides; this does not certify phone condition."), color = recNavy)
        val urgent = items.firstOrNull { it.priority == RecommendationPriority.SAFETY }
        if (urgent != null) FoniWiseNeonCard(onClick = { onCategory(urgent.category) }, colors = CardDefaults.cardColors(containerColor = recPale), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(batteryRecommendationTitle(en, urgent.id) ?: recPriority(en, urgent.priority), fontWeight = FontWeight.Bold, color = recNavy)
                Text(urgent.finding, color = recNavy)
                Text(urgent.advice, color = recNavy)
            }
        }
        RecommendationCategory.values().forEach { c ->
            val categoryItems = items.filter { it.category == c }
            EducationTile(recCategoryIcon(c), recommendationTitle(en, c),
                if (categoryItems.isEmpty()) rt(en, "Fără acțiuni specifice din datele disponibile", "No specific actions from available data")
                else categoryItems.size.toString() + rt(en, " observații · ", " observations · ") + recPriority(en, categoryItems.first().priority)
            ) { onCategory(c) }
        }
        if (recorded == 0) FoniWiseNeonOutlinedButton(onClick = { onAction(RecommendationAction.TESTS) }, modifier = Modifier.fillMaxWidth()) {
            Text(rt(en, "Consultă verificările pentru date suplimentare", "Go to checks for additional data"))
        }
        return
    }
    FoniWiseNeonTextButton(onClick = { onCategory(null) }) {
        Icon(Icons.Filled.ArrowBack, contentDescription = null)
        Text(rt(en, "Înapoi", "Back"))
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(48.dp).background(recGreen, CircleShape), contentAlignment = Alignment.Center) {
            Icon(recCategoryIcon(category), contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Text(recommendationTitle(en, category), modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = recNavy)
    }
    Text(rt(en, "Recomandări personalizate", "Personalized recommendations"), fontWeight = FontWeight.Bold, color = recNavy)
    val categoryItems = items.filter { it.category == category }
    if (categoryItems.isEmpty()) Text(rt(en, "Datele disponibile nu justifică o recomandare personalizată în această categorie. Ghidurile de mai jos sunt opționale, nu constatări despre telefon.",
        "Available data do not justify a personalized recommendation in this category. The guides below are optional, not findings about the phone."), color = recNavy)

    categoryItems.forEach { item ->
        FoniWiseNeonCard(onClick = { onDetail(recommendationResultKey(item.id)) },
            colors = CardDefaults.cardColors(containerColor = recPale), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                val storageTitle = recStorageTitle(en, item.id)
                val storageOverview = if (storageTitle != null) recommendationStorageOverview(device) else null
                Text(performanceRecommendationTitle(en, item.id) ?: batteryRecommendationTitle(en, item.id) ?: connectivityRecommendationTitle(en, item.id) ?: securityRecommendationTitle(en, item.id) ?: recPriority(en, item.priority), fontWeight = FontWeight.Bold, color = recNavy)
                if (storageOverview != null) {
                    RecommendationStorageGraphic(en, storageOverview, compact = true)
                    Text(rt(en, "Ultima citire partajată, nu în timp real.", "Last shared reading, not live."), style = MaterialTheme.typography.bodySmall, color = recNavy)
                }
                if (item.id != "space-info" || storageOverview == null) Text(item.finding, color = recNavy)
                if (item.priority == RecommendationPriority.SAFETY) Text(item.advice, color = recNavy)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(rt(en, "Interpretare și recomandări", "Interpretation and recommendations"),
                        modifier = Modifier.weight(1f), color = recGreen, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = recGreen)
                }
            }
        }
    }
    val links = recommendationPathLinks(en, category)
    val practicalPaths = links.map { it.path }
    if (links.isNotEmpty()) {
        Text(rt(en, "Cu ce problemă te confrunți?", "What problem are you experiencing?"), fontWeight = FontWeight.Bold, color = recNavy)
        Text(rt(en, "Alege situația care te interesează pentru a descoperi cauzele și soluțiile posibile. Ghidurile sunt opționale, nu constatări despre telefon.",
            "Choose a situation to explore possible causes and solutions. These guides are optional, not findings about your phone."), style = MaterialTheme.typography.bodySmall, color = recNavy)
        links.forEach { link ->
            EducationTile(recRouteIcon(link.icon), link.path.title, link.question) {
                onDetail(recommendationGuideKey(link.id))
            }
        }
    }
    val contextualActions = practicalPaths.map { it.action }.toSet() + categoryItems.mapNotNull { it.action } +
        if (categoryItems.any { recStorageTitle(en, it.id) != null }) setOf(RecommendationAction.PERFORMANCE) else emptySet()
    val actions = supplementaryRecommendationActions(category, contextualActions)
    if (category == RecommendationCategory.BACKUP) Text(rt(en, "FoniWise nu citește fișierele, conturile sau starea copiilor tale de siguranță. Nu confirmă existența, integritatea ori posibilitatea restaurării lor. Verifică-le personal înainte de ștergere sau resetare.",
        "FoniWise does not read your files, accounts or backup status. It does not confirm their existence, integrity or recoverability. Check them yourself before deletion or reset."), color = recNavy)
    if (category == RecommendationCategory.PERFORMANCE) Text(rt(en, "Ștergerea cache-ului diferă de ștergerea datelor aplicației. Nu șterge date fără să înțelegi consecințele.",
        "Clearing cache differs from clearing app data. Do not delete data without understanding the consequences."), color = recNavy)
    if (category == RecommendationCategory.SECURITY) Text(rt(en, "Modificarea permisiunilor poate afecta funcțiile aplicațiilor.", "Changing permissions may affect app features."), color = recNavy)
    if (actions.isNotEmpty()) {
        Text(rt(en, "Resurse suplimentare", "Additional resources"), fontWeight = FontWeight.Bold, color = recNavy)
        Text(rt(en, "Disponibile și fără măsurători.", "Available even without measurements."), style = MaterialTheme.typography.bodySmall, color = recNavy)
        actions.forEach { a ->
            EducationTile(recActionIcon(a), recAction(en, a), recGuideSubtitle(en, a)) { onAction(a) }
        }
    }
    Text(rt(en, "Recomandările sunt orientative, nu un diagnostic tehnic. Verifică efectul unei singure modificări în condiții comparabile.",
        "Recommendations are informational, not a technical diagnosis. Verify the effect of one change under comparable conditions."), style = MaterialTheme.typography.bodySmall, color = recNavy)
}
