package com.safeguard.android

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val resourceNavy = Color(0xFF064D2B)
private val resourceGreen = Color(0xFF087C26)
private val resourcePale = Color(0xFFE7F8DB)
private val resourceData = Color(0xFF72B94C)
private val resourceCache = Color(0xFFB5F52C)
private const val SEVEN_DAYS_MILLIS = 7L * 24L * 60L * 60L * 1000L

private fun rt(en: Boolean, ro: String, english: String) = if (en) english else ro

private fun resourceLifecycle(context: Context): Lifecycle? {
    var current = context
    while (true) {
        if (current is LifecycleOwner) return current.lifecycle
        val next = (current as? ContextWrapper)?.baseContext ?: return null
        if (next === current) return null
        current = next
    }
}

@Suppress("DEPRECATION")
private fun hasResourceAccess(context: Context): Boolean = try {
    val ops = context.getSystemService(AppOpsManager::class.java)
    val mode = if (Build.VERSION.SDK_INT >= 29) {
        ops?.unsafeCheckOpRawNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
    } else {
        ops?.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
    }
    mode == AppOpsManager.MODE_ALLOWED
} catch (_: Exception) { false }

@Suppress("DEPRECATION")
private suspend fun readResourceSnapshot(context: Context, pkg: String, mayRead: suspend () -> Boolean): AppResourceSnapshot? {
    if (!mayRead() || !hasResourceAccess(context)) return null
    val now = System.currentTimeMillis()
    val storage = try {
        // Query only the chosen visible package, on its actual storage volume/current user.
        val info = context.packageManager.getApplicationInfo(pkg, 0)
        val stats = context.getSystemService(StorageStatsManager::class.java)
            ?.queryStatsForPackage(info.storageUuid, pkg, Process.myUserHandle())
        stats?.let { AppResourceStorage.fromAndroid(it.appBytes, it.dataBytes, it.cacheBytes) }
    } catch (_: Exception) { null }
    if (!mayRead() || !hasResourceAccess(context)) return null
    val usage = try {
        // Android returns aggregated stats for multiple packages. Only the selected row is retained.
        val stats = context.getSystemService(UsageStatsManager::class.java)
            ?.queryAndAggregateUsageStats((now - SEVEN_DAYS_MILLIS).coerceAtLeast(0L), now)
            ?.get(pkg)
        stats?.let {
            AppResourceUsage.fromAndroid(it.totalTimeInForeground, it.lastTimeUsed,
                it.firstTimeStamp, it.lastTimeStamp, now)
        }
    } catch (_: Exception) { null }
    return if (mayRead() && hasResourceAccess(context)) AppResourceSnapshot(storage, usage, now) else null
}

private fun resourceDate(value: Long, en: Boolean): String =
    SimpleDateFormat(if (en) "yyyy-MM-dd HH:mm" else "dd.MM.yyyy HH:mm",
        if (en) Locale.UK else Locale("ro", "RO")).format(Date(value))

private fun resourceBytes(value: Long, en: Boolean): String {
    val format = NumberFormat.getNumberInstance(if (en) Locale.UK else Locale("ro", "RO")).apply {
        maximumFractionDigits = 2
    }
    val units = listOf(1_073_741_824L to "GiB", 1_048_576L to "MiB", 1024L to "KiB")
    val unit = units.firstOrNull { value >= it.first }
    return if (unit == null) "${format.format(value)} B"
        else "${format.format(value.toDouble() / unit.first)} ${unit.second}"
}

private fun resourceDuration(value: Long, en: Boolean): String {
    val minutes = value / 60_000L
    if (value > 0 && minutes == 0L) return rt(en, "Sub un minut", "Less than one minute")
    val hours = minutes / 60L
    return if (hours == 0L) "$minutes min"
        else "$hours h ${minutes % 60L} min"
}

@Composable
private fun ResourceHeading(image: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(image, contentDescription = null, tint = resourceGreen, modifier = Modifier.size(24.dp))
        Text(title, color = resourceNavy, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ResourceStorageChart(en: Boolean, storage: AppResourceStorage) {
    Text(rt(en, "Total raportat: ", "Reported total: ") + resourceBytes(storage.totalBytes, en),
        style = MaterialTheme.typography.titleLarge, color = resourceNavy, fontWeight = FontWeight.Bold)
    val parts = listOf(
        Triple(rt(en, "Aplicația", "App"), storage.appBytes, resourceNavy),
        Triple(rt(en, "Date fără cache", "Data excluding cache"), storage.dataWithoutCacheBytes, resourceData),
        Triple(rt(en, "Memorie cache", "Cache"), storage.cacheBytes, resourceCache)
    )
    if (storage.totalBytes > 0L) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            // Decorative chart; the exact values and labels below are the accessible equivalent.
            Canvas(Modifier.size(144.dp)) {
                val stroke = 22.dp.toPx()
                var angle = -90f
                parts.forEach { (_, bytes, color) ->
                    val sweep = (bytes.toDouble() / storage.totalBytes * 360.0).toFloat()
                    if (sweep > 0f) drawArc(color = color, startAngle = angle, sweepAngle = sweep,
                        useCenter = false, topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke), style = Stroke(stroke))
                    angle += sweep
                }
            }
        }
    }
    parts.forEach { (label, bytes, color) ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(12.dp).background(color, RoundedCornerShape(3.dp)))
            Text("$label: ${resourceBytes(bytes, en)}", color = resourceNavy)
        }
    }
    Text(rt(en, "GiB, MiB și KiB sunt unități binare de stocare. Cache-ul este inclus de Android în date; îl afișăm separat, fără a-l număra de două ori. Valorile se referă la volumul raportat pentru aplicație, nu la toate fișierele partajate ale telefonului.",
        "GiB, MiB and KiB are binary storage units. Android includes cache in data; we show it separately without double-counting. Values refer to the app's reported storage volume, not all shared files on the phone."),
        style = MaterialTheme.typography.bodySmall, color = resourceNavy)
    Text(rt(en, "O aplicație voluminoasă nu este automat o problemă. Datele pot include conținut necesar funcționării; nu le șterge doar pe baza dimensiunii.",
        "A large app is not automatically a problem. Data may be needed for normal use; do not delete it based only on size."),
        style = MaterialTheme.typography.bodySmall, color = resourceNavy)
}

/** Optional, foreground-only resource view. No disk storage, event history or network. */
@Composable
internal fun ScanAppResources(en: Boolean, packageName: String) {
    val context = LocalContext.current
    val lifecycle = remember(context) { resourceLifecycle(context) }
    var allowed by remember(packageName) { mutableStateOf(false) }
    var snapshot by remember(packageName) { mutableStateOf<AppResourceSnapshot?>(null) }
    var counter by remember(packageName) { mutableIntStateOf(0) }
    var request by remember(packageName) { mutableStateOf<Int?>(null) }
    var loading by remember(packageName) { mutableStateOf(false) }
    var settingsUnavailable by remember(packageName) { mutableStateOf(false) }

    fun clearReadings() {
        request = null
        snapshot = null
        loading = false
    }

    DisposableEffect(lifecycle, packageName) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                clearReadings()
                allowed = false
            }
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    LaunchedEffect(lifecycle, packageName) {
        // Poll only the own-app access flag while this detail is visible/resumed, never usage data.
        lifecycle?.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (isActive) {
                allowed = hasResourceAccess(context)
                if (!allowed) clearReadings()
                delay(750L)
            }
        }
    }
    LaunchedEffect(request, lifecycle, packageName) {
        val id = request ?: return@LaunchedEffect
        if (lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != true ||
            !hasResourceAccess(context)) {
            allowed = false
            clearReadings()
            return@LaunchedEffect
        }
        loading = true
        snapshot = null
        try {
            val result = withContext(Dispatchers.IO) {
                readResourceSnapshot(context.applicationContext, packageName) {
                    withContext(Dispatchers.Main.immediate) {
                        request == id && lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true
                    }
                }
            }
            if (request == id && lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true && hasResourceAccess(context)) {
                snapshot = result
                if (result == null) allowed = false
            }
        } finally {
            if (request == id) loading = false
        }
    }

    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = resourcePale)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ResourceHeading(Icons.Filled.Storage, rt(en, "Resurse utilizate de aplicație", "App resource usage"))
            Text(rt(en, "Opțional: cu acordul tău, poți consulta spațiul ocupat și statisticile de utilizare raportate de Android. Accesul special permite citirea statisticilor mai multor aplicații; FoniWise păstrează temporar doar valorile aplicației selectate. Nu citește conținutul personal, nu transmite date și nu colectează statistici în fundal. Scanarea obișnuită funcționează și fără acest acces.",
                "Optional: with your permission, view storage and usage statistics reported by Android. Special access allows reading statistics for multiple apps; FoniWise temporarily retains only the selected app's values. It does not read personal content, transmit data or collect statistics in the background. The regular scan works without this access."),
                style = MaterialTheme.typography.bodySmall, color = resourceNavy)
            Text(if (allowed) rt(en, "Acces la statistici: acordat în Android", "Usage access: granted in Android")
                else rt(en, "Acces la statistici: neacordat sau indisponibil", "Usage access: not granted or unavailable"),
                color = resourceNavy, fontWeight = FontWeight.Bold)
            FoniWiseNeonOutlinedButton(onClick = {
                clearReadings()
                settingsUnavailable = try {
                    context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    false
                } catch (_: Exception) { true }
            }, modifier = Modifier.fillMaxWidth()) {
                Text(if (allowed) rt(en, "Gestionează sau retrage accesul", "Manage or revoke access")
                    else rt(en, "Acordă acces în Android", "Grant access in Android"))
            }
            if (settingsUnavailable) Text(rt(en, "Deschide manual Setări și caută Acces la datele de utilizare.",
                "Open Settings manually and search for Usage access."), color = resourceNavy)
            if (allowed) {
                FoniWiseNeonButton(onClick = {
                    counter += 1
                    request = counter
                    loading = true
                }, modifier = Modifier.fillMaxWidth(), enabled = !loading && lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
                    Text(if (loading) rt(en, "Se citesc statisticile…", "Reading statistics…")
                        else if (snapshot != null) rt(en, "Actualizează statisticile", "Refresh statistics")
                        else rt(en, "Citește statisticile aplicației", "Read app statistics"))
                }
            }
            snapshot?.let { result ->
                Text(rt(en, "Citire: ", "Reading: ") + resourceDate(result.readAtMillis, en),
                    style = MaterialTheme.typography.bodySmall, color = resourceNavy)
                HorizontalDivider()
                ResourceHeading(Icons.Filled.Storage, rt(en, "Spațiu ocupat", "Storage used"))
                val storage = result.storage
                if (storage != null) ResourceStorageChart(en, storage)
                else Text(rt(en, "Android nu a furnizat o citire validă pentru spațiul ocupat.", "Android did not provide a valid storage reading."), color = resourceNavy)
                HorizontalDivider()
                ResourceHeading(Icons.Filled.AccessTime, rt(en, "Timp de utilizare în prim-plan", "Foreground usage time"))
                Text(rt(en, "Interval solicitat: ultimele 7 zile", "Requested range: last 7 days"), color = resourceNavy)
                val usage = result.usage
                if (usage == null) Text(rt(en, "Nu există statistici disponibile pentru această aplicație în intervalul solicitat. Nu înseamnă zero utilizare.",
                    "No statistics are available for this app in the requested range. This does not mean zero usage."), color = resourceNavy)
                else {
                    Text(resourceDuration(usage.foregroundMillis, en), style = MaterialTheme.typography.titleLarge,
                        color = resourceNavy, fontWeight = FontWeight.Bold)
                    Text(rt(en, "Ultima utilizare raportată: ", "Last reported use: ") +
                        (usage.lastUsedMillis?.let { resourceDate(it, en) } ?: rt(en, "Indisponibilă", "Unavailable")), color = resourceNavy)
                    if (usage.intervalStartMillis != null && usage.intervalEndMillis != null) {
                        Text(rt(en, "Interval agregat raportat: ", "Reported aggregate interval: ") +
                            resourceDate(usage.intervalStartMillis, en) + " – " + resourceDate(usage.intervalEndMillis, en),
                            style = MaterialTheme.typography.bodySmall, color = resourceNavy)
                    }
                }
                Text(rt(en, "Android poate extinde intervalul la perioadele sale de agregare. Este o valoare orientativă de activitate în prim-plan, nu un cronometru exact și nu consum de baterie.",
                    "Android may expand the range to its aggregation periods. This is an approximate foreground activity total, not an exact timer or battery consumption."),
                    style = MaterialTheme.typography.bodySmall, color = resourceNavy)
                FoniWiseNeonOutlinedButton(onClick = { clearReadings() }, modifier = Modifier.fillMaxWidth()) {
                    Text(rt(en, "Elimină citirea din această pagină", "Clear reading from this page"))
                }
            }
            HorizontalDivider()
            ResourceHeading(Icons.Filled.BatteryStd, rt(en, "Consum de baterie", "Battery usage"))
            Text(rt(en, "FoniWise nu poate citi consumul individual complet prin API-urile obișnuite. Consultă informațiile disponibile în setările aplicației sau ale bateriei din Android.",
                "FoniWise cannot read complete per-app battery consumption through ordinary APIs. Check the available information in Android app or battery settings."),
                style = MaterialTheme.typography.bodySmall, color = resourceNavy)
            ResourceHeading(Icons.Filled.Memory, rt(en, "Memorie RAM", "RAM"))
            Text(rt(en, "Android restricționează citirea memoriei altor aplicații. RAM-ul ocupat variază în timpul funcționării; nu îl estimăm din spațiul de stocare.",
                "Android restricts reading other apps' memory. RAM usage changes during operation; we do not estimate it from storage size."),
                style = MaterialTheme.typography.bodySmall, color = resourceNavy)
            Text(rt(en, "Citirile sunt temporare și dispar la părăsirea paginii, trecerea în fundal sau când este detectată retragerea accesului. Nu schimbăm setări și nu ștergem fișierele aplicației.",
                "Readings are temporary and disappear when leaving the page, moving to the background or when access revocation is detected. We do not change settings or delete the app's files."),
                style = MaterialTheme.typography.bodySmall, color = resourceNavy)
        }
    }
}
