package com.safeguard.android

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.os.SystemClock
import android.telephony.CellInfo
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.CellSignalStrengthNr
import android.telephony.TelephonyManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val mobileNavy = Color(0xFF064D2B)
private val mobileGreen = Color(0xFF087C26)
private val mobilePale = Color(0xFFE7F8DB)
private fun mt(en: Boolean, ro: String, english: String) = if (en) english else ro
internal enum class MobileRat { LTE, NR }
internal enum class MobileState { NO_RADIO, PERMISSION, LOCATION_OFF, UNAVAILABLE, NO_REGISTERED, UNSUPPORTED, READ }
internal data class MobileCell(val rat: MobileRat, val rsrp: Int?, val rsrq: Int?, val snr: Int?, val stamp: Long?, val ageMs: Long?)
internal data class MobileSnapshot(val state: MobileState, val registered: Int = 0, val cells: List<MobileCell> = emptyList())
internal data class MobileSeries(val slots: Int, val valid: Int, val rat: MobileRat?, val min: Int?, val max: Int?, val complete: Boolean)
internal data class MobileReport(val snapshot: MobileSnapshot, val series: MobileSeries? = null, val pointA: MobileCell? = null, val pointB: MobileCell? = null)
internal fun mobileMetric(raw: Int, min: Int, max: Int): Int? = raw.takeIf { it in min..max && it != Int.MAX_VALUE }
internal fun mobileAge(stamp: Long?, now: Long): Long? = stamp?.takeIf { it > 0 && it <= now }?.let { now - it }
internal fun mobileFresh(cell: MobileCell): Boolean = cell.rsrp != null && cell.stamp != null && cell.ageMs != null && cell.ageMs in 0..15000L
internal fun mobileUnique(snapshot: MobileSnapshot): MobileCell? =
    snapshot.cells.singleOrNull()?.takeIf { snapshot.state == MobileState.READ && snapshot.registered == 1 && mobileFresh(it) }
internal fun mobileSeriesPoint(snapshot: MobileSnapshot, previousStamp: Long?, rat: MobileRat?): MobileCell? =
    mobileUnique(snapshot)?.takeIf { (previousStamp == null || it.stamp!! > previousStamp) && (rat == null || rat == it.rat) }
internal fun mobileSeriesSummary(points: List<MobileCell?>, complete: Boolean): MobileSeries {
    val valid = points.filterNotNull()
    val values = valid.mapNotNull { it.rsrp }
    return MobileSeries(points.size, values.size, valid.map { it.rat }.distinct().singleOrNull(),
        values.minOrNull(), values.maxOrNull(), complete && points.size == 30)
}
internal fun mobilePointDelta(a: MobileCell?, b: MobileCell?): Int? {
    if (a == null || b == null || !mobileFresh(a) || !mobileFresh(b) || a.rat != b.rat || b.stamp!! <= a.stamp!!) return null
    return b.rsrp!! - a.rsrp!!
}
internal fun mobileCheckStatus(e: PhoneCheckEvidence): PhoneCheckStatus {
    if (!e.attempted) return PhoneCheckStatus.NOT_DONE
    val snap = e.mobileReport?.snapshot ?: return PhoneCheckStatus.UNAVAILABLE
    return when (snap.state) {
        MobileState.NO_RADIO, MobileState.PERMISSION, MobileState.LOCATION_OFF, MobileState.UNAVAILABLE, MobileState.UNSUPPORTED -> PhoneCheckStatus.UNAVAILABLE
        MobileState.NO_REGISTERED -> PhoneCheckStatus.INCOMPLETE
        MobileState.READ -> if (snap.cells.any(::mobileFresh)) PhoneCheckStatus.OBSERVED else PhoneCheckStatus.INCOMPLETE
    }
}
private fun stateLabel(en: Boolean, state: MobileState) = when (state) {
    MobileState.NO_RADIO -> mt(en, "Telefonie mobilă indisponibilă", "Mobile radio unavailable")
    MobileState.PERMISSION -> mt(en, "Permisiunea de localizare precisă nu este acordată", "Precise location permission not granted")
    MobileState.LOCATION_OFF -> mt(en, "Localizarea Android este oprită", "Android location is off")
    MobileState.UNAVAILABLE -> mt(en, "Citiri radio indisponibile", "Radio readings unavailable")
    MobileState.NO_REGISTERED -> mt(en, "Nicio celulă înregistrată raportată", "No registered cell reported")
    MobileState.UNSUPPORTED -> mt(en, "Nicio celulă LTE/NR înregistrată raportată", "No registered LTE/NR cell reported")
    MobileState.READ -> mt(en, "Citiri radio primite", "Radio readings received")
}
private fun ratLabel(rat: MobileRat) = if (rat == MobileRat.LTE) "4G / LTE" else "5G / NR"
private fun metricLabel(en: Boolean, v: Int?, unit: String) = v?.let { "$it $unit" } ?: mt(en, "Indisponibil", "Unavailable")
private fun cellText(en: Boolean, cell: MobileCell): String {
    val nr = cell.rat == MobileRat.NR
    return ratLabel(cell.rat) + "\n" +
        (if (nr) "SS-RSRP" else "RSRP") + ": " + metricLabel(en, cell.rsrp, "dBm") + "\n" +
        (if (nr) "SS-RSRQ" else "RSRQ") + ": " + metricLabel(en, cell.rsrq, "dB") + "\n" +
        (if (nr) "SS-SINR" else "RSSNR") + ": " + metricLabel(en, cell.snr, "dB") + "\n" +
        mt(en, "Vechime la citire: ", "Age when read: ") + (cell.ageMs?.let { "${it / 1000}s" } ?: mt(en, "necunoscută", "unknown")) +
        if (mobileFresh(cell)) "" else "\n" + mt(en, "Citire veche sau insuficientă pentru comparație.", "Old or insufficient reading for comparison.")
}
internal fun mobileReportText(en: Boolean, report: MobileReport?): String {
    if (report == null) return mt(en, "Citirea nu a fost pornită.", "Reading was not started.")
    val snap = report.snapshot
    return stateLabel(en, snap.state) + "\n" + mt(en, "Celule înregistrate raportate: ", "Reported registered cells: ") + snap.registered +
        snap.cells.joinToString("") { "\n\n" + cellText(en, it) } +
        (report.series?.let { "\n\n" + mt(en, "Serie: ", "Series: ") + it.slots + "/30 · " +
            (if (it.complete) mt(en, "finalizată", "completed") else mt(en, "parțială", "partial")) +
            "\n" + mt(en, "Citiri distincte, comparabile ca tehnologie: ", "Distinct readings of the same technology: ") + it.valid +
            "\n" + mt(en, "Interval RSRP: ", "RSRP range: ") + metricLabel(en, it.min, "dBm") + " … " + metricLabel(en, it.max, "dBm")
        } ?: "") +
        (report.pointA?.let { "\n\nA: " + ratLabel(it.rat) + " · " + metricLabel(en, it.rsrp, "dBm") } ?: "") +
        (report.pointB?.let { "\nB: " + ratLabel(it.rat) + " · " + metricLabel(en, it.rsrp, "dBm") } ?: "") +
        (mobilePointDelta(report.pointA, report.pointB)?.let { "\n" + mt(en, "Diferență B − A: ", "Difference B − A: ") + "$it dB" } ?: "")
}
private fun hasFine(context: Context) = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
@Suppress("DEPRECATION")
private fun locationOn(context: Context): Boolean? = runCatching {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    if (Build.VERSION.SDK_INT >= 28) lm.isLocationEnabled else lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
}.getOrNull()
@Suppress("DEPRECATION")
private fun readMobile(context: Context): MobileSnapshot {
    if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)) return MobileSnapshot(MobileState.NO_RADIO)
    if (!hasFine(context)) return MobileSnapshot(MobileState.PERMISSION)
    if (locationOn(context) == false) return MobileSnapshot(MobileState.LOCATION_OFF)
    return try {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager ?: return MobileSnapshot(MobileState.NO_RADIO)
        val all = tm.allCellInfo ?: return MobileSnapshot(MobileState.UNAVAILABLE)
        val registered = all.filter { it.isRegistered }
        if (registered.isEmpty()) return MobileSnapshot(MobileState.NO_REGISTERED)
        val now = SystemClock.elapsedRealtime()
        val cells = registered.mapNotNull { cell ->
            val stamp = (if (Build.VERSION.SDK_INT >= 30) cell.timestampMillis else cell.timeStamp / 1000000L).takeIf { it > 0 && it <= now }
            val age = mobileAge(stamp, now)
            when {
                cell is CellInfoLte -> {
                    val s = cell.cellSignalStrength
                    MobileCell(MobileRat.LTE, mobileMetric(s.rsrp, -140, -43), mobileMetric(s.rsrq, -43, 20),
                        mobileMetric(s.rssnr, -20, 30), stamp, age)
                }
                Build.VERSION.SDK_INT >= 29 && cell is CellInfoNr -> {
                    val s = cell.cellSignalStrength as? CellSignalStrengthNr ?: return@mapNotNull null
                    MobileCell(MobileRat.NR, mobileMetric(s.ssRsrp, -156, -31), mobileMetric(s.ssRsrq, -43, 20),
                        mobileMetric(s.ssSinr, -23, 40), stamp, age)
                }
                else -> null
            }
        }.take(8)
        MobileSnapshot(if (cells.isEmpty()) MobileState.UNSUPPORTED else MobileState.READ, registered.size, cells)
    } catch (_: SecurityException) {
        MobileSnapshot(if (!hasFine(context)) MobileState.PERMISSION else MobileState.UNAVAILABLE)
    } catch (_: Exception) { MobileSnapshot(MobileState.UNAVAILABLE) }
}

@Composable
internal fun MobileNetworkCheck(en: Boolean, evidence: PhoneCheckEvidence, onEvidence: (PhoneCheckEvidence) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    val publish by rememberUpdatedState(onEvidence)
    var mode by remember { mutableIntStateOf(0) }
    var points by remember { mutableStateOf<List<MobileCell?>>(emptyList()) }
    var a by remember { mutableStateOf<MobileCell?>(null) }
    var b by remember { mutableStateOf<MobileCell?>(null) }
    var details by remember { mutableStateOf(false) }
    val report = evidence.mobileReport
    val latestReport by rememberUpdatedState(report)
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        // User explicitly starts a read after permission is granted; no automatic scan.
        if (!hasFine(context)) publish(PhoneCheckEvidence(attempted = true, mobileReport = MobileReport(MobileSnapshot(MobileState.PERMISSION))))
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) mode = 0
            if (event == Lifecycle.Event.ON_RESUME && !hasFine(context)) {
                points = emptyList(); a = null; b = null
                if (latestReport != null) publish(PhoneCheckEvidence(attempted = true, mobileReport = MobileReport(MobileSnapshot(MobileState.PERMISSION))))
            }
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    LaunchedEffect(mode) {
        val active = mode
        if (active == 0) return@LaunchedEffect
        if (active == 2) points = emptyList()
        var stamp: Long? = null
        var rat: MobileRat? = null
        for (i in 0 until (if (active == 2) 30 else 1)) {
            if (mode != active || lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != true) break
            val result = withContext(Dispatchers.IO) { readMobile(context) }
            if (mode != active || lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != true) break
            val snap = if (!hasFine(context) && result.state != MobileState.NO_RADIO) MobileSnapshot(MobileState.PERMISSION) else result
            if (snap.state == MobileState.PERMISSION) { a = null; b = null; points = emptyList() }
            if (active == 2 && snap.state != MobileState.PERMISSION) {
                val point = mobileSeriesPoint(snap, stamp, rat)
                if (point != null) { stamp = point.stamp; rat = point.rat }
                points = points + point
            }
            publish(PhoneCheckEvidence(attempted = true, mobileReport = MobileReport(snap,
                if (active == 2) mobileSeriesSummary(points, points.size == 30) else null, a, b)))
            if (snap.state in listOf(MobileState.PERMISSION, MobileState.NO_RADIO, MobileState.LOCATION_OFF)) break
            if (active == 2 && i < 29) delay(2000L)
        }
        mode = 0
    }
    fun start(value: Int) {
        if (mode != 0 || lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != true) return
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)) {
            a = null; b = null; points = emptyList()
            publish(PhoneCheckEvidence(attempted = true, mobileReport = MobileReport(MobileSnapshot(MobileState.NO_RADIO))))
            return
        }
        if (!hasFine(context)) {
            a = null; b = null; points = emptyList()
            publish(PhoneCheckEvidence(attempted = true, mobileReport = MobileReport(MobileSnapshot(MobileState.PERMISSION))))
            permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            return
        }
        points = emptyList()
        // Clear displayed snapshot during a new attempt; keep comparison points only.
        publish(PhoneCheckEvidence(attempted = true, mobileReport = MobileReport(MobileSnapshot(MobileState.UNAVAILABLE), pointA = a, pointB = b)))
        mode = value
    }
    fun currentCandidate(): MobileCell? = latestReport?.snapshot?.let(::mobileUnique)?.takeIf {
        hasFine(context) && locationOn(context) != false &&
            mobileAge(it.stamp, SystemClock.elapsedRealtime())?.let { age -> age <= 15000L } == true
    }
    fun savePoints() {
        val snap = report?.snapshot ?: return
        publish(PhoneCheckEvidence(attempted = true, mobileReport = MobileReport(snap, report.series, a, b)))
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(mt(en, "Află cât de puternic și cât de curat este semnalul mobil raportat de telefon. Pentru aceste citiri Android solicită localizarea precisă. FoniWise nu citește coordonate, nu extrage identificatori ai celulelor sau SIM-ului și nu transmite date.",
            "See the strength and quality of the mobile signal reported by your phone. Android requires precise location for these readings. FoniWise does not read coordinates, extract cell or SIM identifiers, or transmit data."))
        FoniWiseNeonButton(onClick = { start(1) }, enabled = mode == 0 && lifecycle != null, modifier = Modifier.fillMaxWidth()) { Text(mt(en, "Citește semnalul", "Read signal")) }
        FoniWiseNeonOutlinedButton(onClick = { if (mode == 2) mode = 0 else start(2) }, enabled = mode != 1 && lifecycle != null, modifier = Modifier.fillMaxWidth()) {
            Text(if (mode == 2) mt(en, "Oprește monitorizarea", "Stop monitoring") else mt(en, "Monitorizează aproximativ 1 minut", "Monitor for about 1 minute"))
        }
        if (mode == 1) Text(mt(en, "Se citește…", "Reading…"))
        if (mode == 2) {
            LinearProgressIndicator(progress = { points.size / 30f }, modifier = Modifier.fillMaxWidth())
            Text("${points.size}/30")
        }
        report?.let {
            Surface(color = mobilePale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(mt(en, "Rezultat", "Result"), fontWeight = FontWeight.Bold, color = mobileNavy)
                    Text(mobileReportText(en, it), color = mobileNavy)
                }
            }
        }
        if (points.any { it != null }) {
            Text(mt(en, "Evoluția puterii RSRP", "RSRP trend"), fontWeight = FontWeight.Bold, color = mobileNavy)
            val values = points.mapNotNull { it?.rsrp }
            val low = values.minOrNull() ?: -140
            val high = values.maxOrNull() ?: -43
            val span = (high - low).coerceAtLeast(10)
            Canvas(Modifier.fillMaxWidth().height(108.dp).background(Color(0xFFF3FBF2)).semantics {
                contentDescription = mt(en, "Grafic RSRP, minim ", "RSRP graph, minimum ") + "$low dBm, " + mt(en, "maxim ", "maximum ") + "$high dBm"
            }) {
                fun point(i: Int, v: Int) = Offset(6f + (size.width - 12f).coerceAtLeast(1f) * i / 29f,
                    size.height - 6f - (size.height - 12f).coerceAtLeast(1f) * (v-low) / span)
                points.forEachIndexed { i, p ->
                    p?.rsrp?.let { v ->
                        val xy = point(i,v)
                        points.getOrNull(i-1)?.rsrp?.let { drawLine(mobileGreen, point(i-1,it), xy, 2.dp.toPx()) }
                        drawCircle(mobileGreen, 2.dp.toPx(), xy)
                    }
                }
            }
            Text("$low … $high dBm · 0–58 s", color = mobileNavy)
        }
        Text(mt(en, "Compară două locuri", "Compare two locations"), fontWeight = FontWeight.Bold)
        Text(mt(en, "Citește semnalul în locul A, salvează punctul, apoi repetă în locul B. Păstrează același SIM și aceeași configurare. Nu compara direct LTE cu NR. Deplasarea trebuie să fie sigură.",
            "Read signal at location A, save the point, then repeat at B. Keep the same SIM and configuration. Do not compare LTE directly with NR. Move only when safe."))
        val candidate = currentCandidate()
        var expired by remember { mutableStateOf(false) }
        FoniWiseNeonOutlinedButton(onClick = {
            val current = currentCandidate()
            expired = current == null
            if (current != null) { a = current; b = null; savePoints() }
        }, enabled = mode == 0 && candidate != null, modifier = Modifier.fillMaxWidth()) { Text(mt(en, "Salvează punctul A (înlocuiește comparația)", "Save point A (replaces comparison)")) }
        FoniWiseNeonOutlinedButton(onClick = {
            val current = currentCandidate()
            expired = mobilePointDelta(a, current) == null
            if (!expired) { b = current; savePoints() }
        }, enabled = mode == 0 && mobilePointDelta(a, candidate) != null, modifier = Modifier.fillMaxWidth()) { Text(mt(en, "Salvează punctul B", "Save point B")) }
        LaunchedEffect(report?.snapshot) { expired = false }
        if (expired) Text(mt(en, "Citirea nu mai este potrivită pentru comparație; citește din nou semnalul.", "The reading is no longer suitable for comparison; read the signal again."), color = mobileNavy)
        if (a != null) FoniWiseNeonOutlinedButton(onClick = { a = null; b = null; savePoints() }, enabled = mode == 0, modifier = Modifier.fillMaxWidth()) { Text(mt(en, "Șterge punctele", "Clear points")) }
        Text(mt(en, "Android poate returna citiri din cache. Actualizările nu sunt garantate; citirile repetate cu același marcaj temporal nu sunt numărate ca noi.", "Android may return cached readings. Updates are not guaranteed; repeated timestamps are not counted as new."), style = MaterialTheme.typography.bodySmall)
        Text(mt(en, "Un RSRP mai puțin negativ indică putere recepționată mai mare. Calitatea și interferențele contează și ele; puterea nu garantează viteza internetului.", "A less negative RSRP indicates greater received power. Quality and interference also matter; power does not guarantee internet speed."))
        FoniWiseNeonTextButton(onClick = { details = !details }) { Text(if (details) mt(en, "Ascunde detaliile", "Hide details") else mt(en, "Află mai multe", "Learn more")) }
        if (details) Text(mt(en, "RSRP/SS-RSRP = puterea semnalului de referință; RSRQ/SS-RSRQ = calitatea acestuia; RSSNR/SS-SINR = raportul semnalului față de zgomot, respectiv zgomot și interferențe. Citim celulele înregistrate raportate de Android. Pe dual-SIM pot exista mai multe; nu atribuim o citire unui SIM sau conexiunii de date. Seria acceptă doar câte o celulă înregistrată cu RSRP valid, aceeași tehnologie, vechime la citire de cel mult 15 s și marcaj temporal strict crescător. Punctele lipsă nu sunt interpolate. Aceste reguli nu garantează aceeași celulă sau operator. Android poate furniza valori din cache, fără actualizare garantată. Nu testăm apeluri, viteza internetului ori distanța de acoperire.",
            "RSRP/SS-RSRP = reference signal power; RSRQ/SS-RSRQ = reference signal quality; RSSNR/SS-SINR = signal relative to noise, or noise and interference. We read registered cells reported by Android. Dual-SIM may expose several; we do not assign readings to a SIM or data connection. The series accepts only a single registered cell with valid RSRP, same technology, age at reading at most 15 s and strictly increasing timestamp. Missing points are not interpolated. These rules do not guarantee the same cell or operator. Android may return cached data without guaranteed updates. No call, internet speed or coverage distance test."))
        Text(mt(en, "Citirile sunt locale, orientative și pot lipsi. Monitorizarea se oprește în fundal. Nu schimbăm setările și nu generăm trafic de test.", "Readings are local, indicative and may be missing. Monitoring stops in the background. We do not change settings or generate test traffic."), style = MaterialTheme.typography.bodySmall)
    }
}
