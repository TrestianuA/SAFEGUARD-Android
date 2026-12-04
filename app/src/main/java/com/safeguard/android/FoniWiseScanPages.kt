package com.safeguard.android

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val scanGreen = Color(0xFF087C26)
private val scanNavy = Color(0xFF064D2B)
private val scanPale = Color(0xFFE7F8DB)
private fun sl(en: Boolean, ro: String, english: String) = if (en) english else ro

@Composable
internal fun ScanLocalAppIcon(pkg: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    // Loaded only for visible rows; no disk cache, network, or new inventory.
    val icon by produceState<ImageBitmap?>(null, context, pkg) {
        value = null
        value = withContext(Dispatchers.IO) {
            try {
                val drawable = context.packageManager.getApplicationIcon(pkg).mutate()
                val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                drawable.setBounds(0, 0, 96, 96)
                drawable.draw(Canvas(bitmap))
                bitmap.asImageBitmap()
            } catch (_: Exception) { null }
        }
    }
    Box(modifier.size(42.dp), contentAlignment = Alignment.Center) {
        val image = icon
        if (image != null) Image(image, contentDescription = null, modifier = Modifier.fillMaxSize())
        else Icon(Icons.Filled.Apps, contentDescription = null, tint = scanGreen, modifier = Modifier.size(32.dp))
    }
}

@Composable
internal fun ScanGroupOverview(en: Boolean, report: ScanReport, onGroup: (ScanAppGroup) -> Unit) {
    val rows = remember(report) { scanAppRows(report) }
    val count = rows.count { it.permissions.isNotEmpty() }
    Text(sl(en, "$count aplicații cu permisiuni raportate", "$count apps with reported permissions"),
        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scanNavy)
    Text(sl(en, "Gruparea descrie accesul acordat, nu nivelul de risc. Mai multe permisiuni înseamnă cel puțin două accesări distincte în afara notificărilor sau acces în fundal. Locația precisă și aproximativă sunt tratate împreună. Fiecare aplicație apare într-un singur grup de permisiuni. Accesările speciale sunt prezentate separat și se pot suprapune.",
        "Groups describe granted access, not risk. Multiple permissions means at least two distinct accesses besides notifications or background access. Precise and approximate location are treated together. Each app appears in one permission group. Special access is shown separately and may overlap."),
        style = MaterialTheme.typography.bodySmall, color = scanNavy)
    ScanAppGroup.values().filter { it != ScanAppGroup.SPECIAL }.forEach { group ->
        val list = scanRowsInGroup(rows, group)
        if (list.isNotEmpty()) ScanGroupTile(en, group, list.size, onClick = { onGroup(group) })
    }
}

private fun scanGroupIcon(group: ScanAppGroup): androidx.compose.ui.graphics.vector.ImageVector = when (group) {
    ScanAppGroup.MULTIPLE -> Icons.Filled.Layers
    ScanAppGroup.LOCATION -> Icons.Filled.LocationOn
    ScanAppGroup.CAMERA -> Icons.Filled.CameraAlt
    ScanAppGroup.NEARBY -> Icons.Filled.Bluetooth
    ScanAppGroup.FILES -> Icons.Filled.Folder
    ScanAppGroup.COMMUNICATION -> Icons.Filled.Phone
    ScanAppGroup.ACTIVITY -> Icons.Filled.MonitorHeart
    ScanAppGroup.OTHER -> Icons.Filled.Settings
    ScanAppGroup.NOTIFICATIONS -> Icons.Filled.Notifications
    ScanAppGroup.SPECIAL -> Icons.Filled.Security
}

@Composable
internal fun ScanGroupTile(en: Boolean, group: ScanAppGroup, count: Int, onClick: () -> Unit) {
    FoniWiseNeonCard(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = scanPale), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(scanGroupIcon(group),
                contentDescription = null, tint = scanGreen, modifier = Modifier.size(26.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(group.title(en), fontWeight = FontWeight.Bold, color = scanNavy)
                Text(sl(en, "$count aplicații", "$count apps"), style = MaterialTheme.typography.bodySmall, color = scanNavy)
                if (group == ScanAppGroup.NOTIFICATIONS) Text(sl(en, "Dintre permisiunile verificate, este raportată doar afișarea notificărilor proprii. Această permisiune nu permite citirea notificărilor altor aplicații. Accesările speciale sunt prezentate separat.",
                    "Of the checked permissions, only posting their own notifications is reported. This permission does not allow reading other apps' notifications. Special access is shown separately."),
                    style = MaterialTheme.typography.bodySmall, color = scanNavy)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = scanGreen)
        }
    }
}

private fun scanRowSummary(en: Boolean, row: ScanAppRow, group: ScanAppGroup): String {
    if (group == ScanAppGroup.SPECIAL) return sl(en, "${row.special.size} intrări de acces special", "${row.special.size} special access entries")
    if (group == ScanAppGroup.NOTIFICATIONS) return sl(en, "Poate afișa notificări proprii", "Can show its own notifications")
    return row.permissions.map { label ->
        val family = scanPermissionTexts[label]?.group
        if (family == ScanAppGroup.NOTIFICATIONS) sl(en, "Notificări", "Notifications")
        else family?.label(en) ?: sl(en, "Alt acces raportat", "Other reported access")
    }.distinct().joinToString(" · ")
}

@Composable
internal fun ScanGroupPage(en: Boolean, report: ScanReport, group: ScanAppGroup,
    onBack: () -> Unit, onApp: (String) -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onBack)
    val rows = remember(report, group) { scanRowsInGroup(scanAppRows(report), group) }
    val state = rememberLazyListState()
    Column(Modifier.fillMaxSize().background(Color.White)) {
        Surface(color = scanNavy, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FoniWiseNeonIconButton(onClick = onBack, focusBackground = scanNavy) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = sl(en, "Înapoi", "Back"), tint = Color.White)
                }
                Text(group.title(en), Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.titleLarge)
            }
        }
        LazyColumn(state = state, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text(sl(en, "${rows.size} aplicații · ultima scanare", "${rows.size} apps · last scan"), color = scanNavy)
                Text(if (group == ScanAppGroup.SPECIAL) sl(en, "Accesul special poate fi legitim. Verifică scopul lui înainte de modificări.", "Special access can be legitimate. Review its purpose before changes.")
                    else sl(en, "Accesul acordat nu dovedește utilizarea efectivă. Selectează o aplicație pentru explicații.", "Granted access does not prove actual use. Select an app for explanations."),
                    style = MaterialTheme.typography.bodySmall, color = scanNavy)
            }
            // Default positional keys are stable within this immutable scan snapshot and do not save package names.
            items(rows) { row ->
                FoniWiseNeonCard(onClick = { onApp(row.packageName) }, modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = scanPale), shape = RoundedCornerShape(14.dp)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ScanLocalAppIcon(row.packageName)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(row.appLabel, color = scanNavy, fontWeight = FontWeight.Bold)
                            Text(scanRowSummary(en, row, group), style = MaterialTheme.typography.bodySmall, color = scanNavy)
                            if (group != ScanAppGroup.SPECIAL && row.special.isNotEmpty())
                                Text(sl(en, "Are și accesări speciale raportate", "Also has reported special access"), style = MaterialTheme.typography.bodySmall, color = scanNavy)
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = scanGreen)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ScanAppDetailContent(en: Boolean, row: ScanAppRow, install: ScanInstallInfo?,
    translateSpecial: (String) -> String, onSpecial: (SpecialAccessItem) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ScanLocalAppIcon(row.packageName)
        Column(Modifier.weight(1f)) {
            Text(row.appLabel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = scanNavy)
            Text(row.packageName, style = MaterialTheme.typography.bodySmall, color = scanNavy)
        }
    }
    val visible = remember(install) { scanVisibleMetadataFields(install) }
    val description = ScanMetadataField.DESCRIPTION in visible
    val category = ScanMetadataField.CATEGORY in visible
    val version = ScanMetadataField.VERSION in visible
    val system = ScanMetadataField.SYSTEM in visible
    val enabled = ScanMetadataField.ENABLED in visible
    val installDate = ScanMetadataField.INSTALL_DATE in visible
    val updateDate = ScanMetadataField.UPDATE_DATE in visible
    if (description || category) Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = scanPale)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(sl(en, "Despre aplicație", "About the app"), fontWeight = FontWeight.Bold, color = scanGreen)
            if (description) {
                Text(install?.description.orEmpty(), color = scanNavy)
                Text(sl(en, "Descriere oferită de aplicație, în limba disponibilă. Poate fi scurtată. FoniWise nu confirmă prin această descriere că aplicația este sigură sau că îndeplinește toate funcțiile prezentate.",
                    "Description provided by the app, in the available language. It may be shortened. FoniWise does not use this description to confirm that the app is safe or performs all the functions described."),
                    style = MaterialTheme.typography.bodySmall, color = scanNavy)
            }
            if (category) {
                if (description) HorizontalDivider()
                Text(sl(en, "Categoria aplicației: ", "App category: ") + scanCategoryLabel(install?.category, en), color = scanNavy)
                Text(sl(en, "Categoria te ajută să înțelegi domeniul general de utilizare al aplicației. Nu arată toate funcțiile acesteia.",
                    "The category helps you understand the general purpose of the app. It does not show all its functions."),
                    style = MaterialTheme.typography.bodySmall, color = scanNavy)
            }
        }
    }
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = scanPale)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(sl(en, "Informații despre aplicație", "App information"), fontWeight = FontWeight.Bold, color = scanGreen)
            if (version) Text(sl(en, "Versiunea instalată: ", "Installed version: ") +
                install?.versionName.orEmpty(), color = scanNavy)
            if (system) {
                if (version) HorizontalDivider()
                Text(scanAppTypeLabel(install?.systemApp, en), color = scanNavy)
                scanAppTypeExplanation(install?.systemApp, en)?.let { explanation ->
                    Text(explanation, style = MaterialTheme.typography.bodySmall, color = scanNavy)
                }
            }
            if (enabled) {
                if (version || system) HorizontalDivider()
                Text(scanAppEnabledLabel(install?.enabled, en), color = scanNavy)
                Text(scanAppStatusExplanation(install?.enabled, en),
                    style = MaterialTheme.typography.bodySmall, color = scanNavy)
            }
            if (version || system || enabled) HorizontalDivider()
            Text(sl(en, "Sursa instalării: ", "Installation source: ") + scanInstallerLabel(install?.installerPackage, en), color = scanNavy)
            val sourcePackage = install?.installerPackage
            if (sourcePackage == "com.android.vending" || sourcePackage == "com.sec.android.app.samsungapps") {
                Text(sl(en, "Denumire tehnică: ", "Technical name: ") + sourcePackage,
                    style = MaterialTheme.typography.bodySmall, color = scanNavy)
            }
            Text(scanSourceExplanation(sourcePackage, en),
                style = MaterialTheme.typography.bodySmall, color = scanNavy)
        }
    }
    if (installDate || updateDate) Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = scanPale)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(sl(en, "Instalare și actualizare", "Installation and updates"), fontWeight = FontWeight.Bold, color = scanGreen)
            if (installDate) {
                Text(sl(en, "Data instalării: ", "Installation date: ") + scanInstallDate(install?.firstInstallMillis, en), color = scanNavy)
                Text(sl(en, "Data instalării, conform Android. Dacă ai reinstalat aplicația, această dată se poate schimba.",
                    "Installation date according to Android. If you reinstall the app, this date may change."),
                    style = MaterialTheme.typography.bodySmall, color = scanNavy)
            }
            if (updateDate) {
                if (installDate) HorizontalDivider()
                Text(sl(en, "Ultima actualizare: ", "Last update: ") + scanInstallDate(install?.lastUpdateMillis, en), color = scanNavy)
                Text(sl(en, "Data la care aplicația a fost actualizată ultima dată, conform informațiilor oferite de Android. Se afișează doar ultima actualizare.",
                    "The date of the most recent update, according to Android. Only the latest update is shown."),
                    style = MaterialTheme.typography.bodySmall, color = scanNavy)
            }
        }
    }
    if (visible.size < ScanMetadataField.values().size) {
        Text(scanMetadataMissingNote(en), style = MaterialTheme.typography.bodySmall, color = scanNavy)
    }
    Text(sl(en, "Ce poate accesa aplicația?", "What can the app access?"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scanNavy)
    if (row.permissions.isEmpty()) Text(sl(en, "Nu au fost raportate permisiuni din lista verificată pentru această aplicație. Verificarea nu include aplicațiile de sistem sau FoniWise și poate fi incompletă. Alte accesări pot exista.",
        "No permissions from the checked list were reported for this app. This check excludes system apps and FoniWise itself and may be incomplete. Other access may exist."), color = scanNavy)
    row.permissions.forEach { label ->
        val entry = scanPermissionTexts[label]
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = scanPale)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(entry?.label(en) ?: translateSpecial(label), fontWeight = FontWeight.Bold, color = scanNavy)
                Text(entry?.detail(en) ?: sl(en, "Consultă setările Android pentru acest acces.", "Review Android settings for this access."),
                    style = MaterialTheme.typography.bodySmall, color = scanNavy)
            }
        }
    }
    if (row.special.isNotEmpty()) {
        Text(sl(en, "Accesări speciale", "Special access"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scanNavy)
        row.special.forEach { item ->
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = scanPale)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(translateSpecial(item.category), fontWeight = FontWeight.Bold, color = scanGreen)
                    Text(translateSpecial(item.explanation), color = scanNavy)
                    FoniWiseNeonOutlinedButton(onClick = { onSpecial(item) }) { Text(sl(en, "Verifică în Setări", "Review in Settings")) }
                }
            }
        }
    }
    Text(sl(en, "Permisiunile arată ce poate accesa aplicația în limitele Android, nu dacă sau când a folosit acel acces. Faptul că are o permisiune nu înseamnă că o folosește permanent. Dacă bănuiești că cineva te monitorizează fără acordul tău, folosește un dispozitiv sigur și caută sprijin înainte de a modifica setările.",
        "Permissions show what the app can access within Android limits, not whether or when it used that access. Having a permission does not mean it uses it all the time. If you suspect someone is monitoring you without your consent, use a safe device and seek support before changing settings."),
        style = MaterialTheme.typography.bodySmall, color = scanNavy)
}
