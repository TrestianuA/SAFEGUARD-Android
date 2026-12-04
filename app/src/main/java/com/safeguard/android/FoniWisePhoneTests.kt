package com.safeguard.android

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import kotlinx.coroutines.delay
import android.provider.Settings
import android.os.BatteryManager
import android.os.PowerManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.compose.foundation.border
import java.util.Locale
import kotlin.math.floor
import kotlin.math.hypot
import androidx.compose.ui.input.pointer.PointerId

private val testGreen = Color(0xFF087C26)
private val testNavy = Color(0xFF064D2B)
private val testPale = Color(0xFFE7F8DB)
private const val TEST_COLUMNS = 6
private const val TEST_ROWS = 8
// Stable component identifiers; retired checks 2, 3, 7, 8, 12, 13 are not selectable.
internal val PHONE_CHECK_IDS = listOf(0, 1, 4, 5, 6, 9, 10, 11, 14, 15, 16, 17)
internal val PHONE_CHECK_COUNT = PHONE_CHECK_IDS.size

// Stable component IDs, independent of list order or language.
// Battery, Wi-Fi, storage and smartphone reuse the educational library's symbols.
internal fun phoneCheckIcon(id: Int): ImageVector = when (id) {
    0 -> Icons.Filled.TouchApp
    1 -> Icons.Filled.Smartphone
    4 -> Icons.Filled.Sensors
    5 -> Icons.Filled.Gesture
    6 -> Icons.Filled.BatteryChargingFull
    9 -> Icons.Filled.Wifi
    10 -> Icons.Filled.Bluetooth
    11 -> Icons.Filled.Mic
    14 -> Icons.Filled.GpsFixed
    15 -> Icons.Filled.SignalCellularAlt
    16 -> Icons.Filled.Speed
    17 -> Icons.Filled.Storage
    else -> Icons.Filled.Checklist
}

internal fun phoneTestCell(x: Float, y: Float, width: Float, height: Float): Int? {
    if (!x.isFinite() || !y.isFinite() || !width.isFinite() || !height.isFinite() ||
        width <= 0f || height <= 0f || x < 0f || y < 0f || x >= width || y >= height) return null
    val column = floor(x / width * TEST_COLUMNS).toInt().coerceIn(0, TEST_COLUMNS - 1)
    val row = floor(y / height * TEST_ROWS).toInt().coerceIn(0, TEST_ROWS - 1)
    return row * TEST_COLUMNS + column
}

private fun tr(en: Boolean, ro: String, english: String) = if (en) english else ro

// A trace describes reported pointer movement only; it is not a hardware diagnosis.
internal const val TOUCH_TRACE_MAX_POINTS = 1024
internal data class TouchTracePoint(val x: Float, val y: Float, val timeMs: Long)
internal data class TouchTraceSummary(val points: Int, val durationMs: Long, val gaps: Int, val maxIntervalMs: Long, val maxJumpPercent: Int)
internal fun touchTracePoint(x: Float, y: Float, width: Float, height: Float, timeMs: Long): TouchTracePoint? =
    if (timeMs >= 0 && phoneTestCell(x, y, width, height) != null) TouchTracePoint(x / width, y / height, timeMs) else null
internal fun touchTraceJump(a: TouchTracePoint, b: TouchTracePoint): Double =
    hypot((b.x - a.x).toDouble(), (b.y - a.y).toDouble()) / kotlin.math.sqrt(2.0) * 100
internal fun touchTraceGap(a: TouchTracePoint, b: TouchTracePoint): Boolean =
    b.timeMs - a.timeMs > 150 || touchTraceJump(a, b) > 15.0
internal fun appendTouchTracePoint(points: List<TouchTracePoint>, point: TouchTracePoint): List<TouchTracePoint> {
    val last = points.lastOrNull()
    if (points.size >= TOUCH_TRACE_MAX_POINTS || point.timeMs < 0 ||
        !point.x.isFinite() || !point.y.isFinite() || point.x !in 0f..1f || point.y !in 0f..1f ||
        (last != null && (point.timeMs <= last.timeMs || (point.x == last.x && point.y == last.y)))) return points
    return points + point
}
internal fun touchTraceSummary(points: List<TouchTracePoint>): TouchTraceSummary? {
    if (points.size < 2) return null
    val pairs = points.zipWithNext()
    return TouchTraceSummary(points.size, points.last().timeMs - points.first().timeMs,
        pairs.count { (a, b) -> touchTraceGap(a, b) },
        pairs.maxOf { (a, b) -> b.timeMs - a.timeMs },
        pairs.maxOf { (a, b) -> touchTraceJump(a, b) }.toInt())
}
internal fun touchTraceText(en: Boolean, summary: TouchTraceSummary): String =
    tr(en, "Puncte detectate: ", "Detected points: ") + summary.points +
        " · " + tr(en, "Durată traseu: ", "Trace duration: ") + summary.durationMs + " ms\n" +
        tr(en, "Intervale marcate: ", "Marked intervals: ") + summary.gaps +
        " · " + tr(en, "Interval maxim: ", "Longest interval: ") + summary.maxIntervalMs + " ms\n" +
        tr(en, "Salt maxim în coordonate normalizate: ", "Largest jump in normalized coordinates: ") + summary.maxJumpPercent + "%"

internal enum class WifiSignalQuality { EXCELLENT, VERY_GOOD, GOOD, WEAK, VERY_WEAK }
internal fun wifiRssiOrNull(value: Int): Int? = value.takeIf { it in -126..-1 }
internal fun wifiSignalQuality(value: Int): WifiSignalQuality? = wifiRssiOrNull(value)?.let {
    when {
        it >= -50 -> WifiSignalQuality.EXCELLENT
        it >= -60 -> WifiSignalQuality.VERY_GOOD
        it >= -67 -> WifiSignalQuality.GOOD
        it >= -75 -> WifiSignalQuality.WEAK
        else -> WifiSignalQuality.VERY_WEAK
    }
}
internal fun wifiLinkOrNull(value: Int): Int? = value.takeIf { it > 0 }
internal fun wifiFrequencyOrNull(value: Int): Int? = value.takeIf { it > 0 }

internal enum class PhoneWifiState { NO_ACTIVE_NETWORK, OTHER_TRANSPORT, WIFI_VALIDATED, WIFI_UNVALIDATED, WIFI_CAPTIVE_PORTAL, UNKNOWN }
internal fun classifyPhoneWifi(active: Boolean, capabilitiesKnown: Boolean, wifi: Boolean, validated: Boolean, captivePortal: Boolean): PhoneWifiState = when {
    !active -> PhoneWifiState.NO_ACTIVE_NETWORK
    !capabilitiesKnown -> PhoneWifiState.UNKNOWN
    !wifi -> PhoneWifiState.OTHER_TRANSPORT
    captivePortal -> PhoneWifiState.WIFI_CAPTIVE_PORTAL
    validated -> PhoneWifiState.WIFI_VALIDATED
    else -> PhoneWifiState.WIFI_UNVALIDATED
}
internal enum class PhoneChargeState { DISCONNECTED, CHARGING, FULL, NOT_CHARGING, UNKNOWN }
internal fun classifyPhoneCharge(plugged: Int, status: Int): PhoneChargeState? = when {
    plugged < 0 -> null
    plugged == 0 -> PhoneChargeState.DISCONNECTED
    status == BatteryManager.BATTERY_STATUS_CHARGING -> PhoneChargeState.CHARGING
    status == BatteryManager.BATTERY_STATUS_FULL -> PhoneChargeState.FULL
    status == BatteryManager.BATTERY_STATUS_NOT_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_DISCHARGING -> PhoneChargeState.NOT_CHARGING
    else -> PhoneChargeState.UNKNOWN
}
// Session-local evidence; never infer a hardware diagnosis.
internal data class PhoneCheckEvidence(
    val count: Int = 0,
    val available: Int = 0,
    val attempted: Boolean = false,
    val accepted: Boolean = false,
    val observation: Int = -1, // 0 positive, 1 possible issue, 2 unsure, -1 none
    val skipped: Boolean = false,
    val chargeState: PhoneChargeState? = null,
    val powerSource: Int = -1,
    val batteryReading: BatteryCheckReading? = null,
    val batterySeries: BatteryCheckSeries? = null,
    val mobileReport: MobileReport? = null,
    val wifiState: PhoneWifiState? = null,
    val wifiRssi: Int? = null,
    val wifiLinkMbps: Int? = null,
    val wifiFrequencyMhz: Int? = null,
    val wifiPointCount: Int = 0,
    val wifiCoverageMin: Int? = null,
    val wifiCoverageMax: Int? = null,
    val wifiStability: WifiStabilitySummary? = null,
    val wifiExternalSpeed: WifiExternalSpeed? = null,
    val bluetoothState: PhoneBluetoothState? = null,
    val permissionDenied: Boolean = false,
    val mediaError: Boolean = false,
    val audioSamples: Int = 0,
    val audioPeak: Int = 0,
    val audioSummary: MicrophoneSignalSummary? = null,
    val gpsState: PhoneGpsState? = null,
    val gpsAccuracy: Float? = null,
    val gpsSatellites: Int? = null,
    val gpsUsed: Int? = null,
    val gpsFirstFixMs: Long? = null,
    val gpsMockSeen: Boolean = false,
    val gpsStatusUnavailable: Boolean = false,
    val sensorAvailableMask: Int = 0,
    val sensorReadingMask: Int = 0,
    val sensorReactionMask: Int = 0,
    val touchTrace: TouchTraceSummary? = null,
    val performance: PerformanceResult? = null,
    val storageProbe: StorageProbeResult? = null
)
internal enum class PhoneCheckStatus { NOT_DONE, SKIPPED, INCOMPLETE, OBSERVED, REVIEW, UNAVAILABLE }

/** Recorded aggregate results only. Never holds an Activity, hardware resource or active evidence. */
internal class PhoneCheckSession {
    val autonomy = AutonomySession()
    // One session source for recorded hardware aggregates. Never persisted.
    val recommendationResults: List<PhoneCheckEvidence?>
        get() = if (results.any { it != null }) results else emptyList()
    var recommendationDevice by mutableStateOf<RecommendationDeviceReadings?>(null)
        private set
    fun shareDeviceReadings(readings: RecommendationDeviceReadings) { recommendationDevice = readings }
    fun clearRecommendationInputs() { reset(); recommendationDevice = null }
    var results by mutableStateOf(List<PhoneCheckEvidence?>(PHONE_CHECK_COUNT) { null })
        private set
    var interrupted by mutableStateOf(false)
        private set
    private var activeAttempt = false

    fun beginAttempt() { activeAttempt = true; interrupted = false }
    fun endAttempt() { activeAttempt = false }
    fun interruptAttempt() {
        if (activeAttempt) interrupted = true
        activeAttempt = false
    }
    fun record(index: Int, evidence: PhoneCheckEvidence) {
        if (!activeAttempt || index !in results.indices) return
        results = recordPhoneCheck(results, index, evidence)
        endAttempt()
    }
    fun reset() {
        results = List(PHONE_CHECK_COUNT) { null }
        activeAttempt = false
        interrupted = false
    }
}

/** Retained only by the Activity ViewModelStore, not saved state or disk. */
internal class PhoneCheckSessionViewModel : ViewModel() {
    val session = PhoneCheckSession()
    override fun onCleared() { session.reset(); session.clearRecommendationInputs(); session.autonomy.clear(); super.onCleared() }
}

internal fun phoneCheckStatus(test: Int, e: PhoneCheckEvidence?): PhoneCheckStatus {
    if (e == null) return PhoneCheckStatus.NOT_DONE
    if (e.skipped) return PhoneCheckStatus.SKIPPED
    return when (test) {
        0 -> when {
            e.count == 48 -> PhoneCheckStatus.OBSERVED
            e.count > 0 -> PhoneCheckStatus.INCOMPLETE
            else -> PhoneCheckStatus.NOT_DONE
        }
        1 -> when {
            e.count == 0 -> PhoneCheckStatus.NOT_DONE
            e.observation == 1 -> PhoneCheckStatus.REVIEW
            e.count == 5 && e.observation == 0 -> PhoneCheckStatus.OBSERVED
            else -> PhoneCheckStatus.INCOMPLETE
        }
        4 -> when {
            !e.attempted -> PhoneCheckStatus.NOT_DONE
            e.available == 0 -> PhoneCheckStatus.UNAVAILABLE
            e.count == e.available -> PhoneCheckStatus.OBSERVED
            e.count == 0 -> PhoneCheckStatus.REVIEW
            else -> PhoneCheckStatus.INCOMPLETE
        }
        5 -> when {
            e.count >= 2 -> PhoneCheckStatus.OBSERVED
            e.count == 1 -> PhoneCheckStatus.INCOMPLETE
            else -> PhoneCheckStatus.NOT_DONE
        }
        6 -> when {
            !e.attempted -> PhoneCheckStatus.NOT_DONE
            e.chargeState == null -> PhoneCheckStatus.UNAVAILABLE
            e.chargeState == PhoneChargeState.CHARGING || e.chargeState == PhoneChargeState.FULL -> PhoneCheckStatus.OBSERVED
            e.chargeState == PhoneChargeState.NOT_CHARGING -> PhoneCheckStatus.REVIEW
            else -> PhoneCheckStatus.INCOMPLETE
        }
        9 -> when {
            !e.attempted -> PhoneCheckStatus.NOT_DONE
            e.wifiState == null -> PhoneCheckStatus.UNAVAILABLE
            e.wifiState == PhoneWifiState.WIFI_VALIDATED && wifiStabilityNeedsReview(e.wifiStability) -> PhoneCheckStatus.REVIEW
            e.wifiState == PhoneWifiState.WIFI_VALIDATED -> PhoneCheckStatus.OBSERVED
            e.wifiState == PhoneWifiState.WIFI_UNVALIDATED || e.wifiState == PhoneWifiState.WIFI_CAPTIVE_PORTAL -> PhoneCheckStatus.REVIEW
            else -> PhoneCheckStatus.INCOMPLETE
        }
        10 -> bluetoothCheckStatus(e)
        11 -> microphoneCheckStatus(e)
        14 -> gpsCheckStatus(e)
        15 -> mobileCheckStatus(e)
        16 -> performanceCheckStatus(e)
        17 -> storageProbeCheckStatus(e)
        else -> PhoneCheckStatus.NOT_DONE
    }
}
internal val phoneReportPriority = listOf(PhoneCheckStatus.REVIEW, PhoneCheckStatus.INCOMPLETE,
    PhoneCheckStatus.NOT_DONE, PhoneCheckStatus.SKIPPED, PhoneCheckStatus.UNAVAILABLE, PhoneCheckStatus.OBSERVED)
internal fun phoneReportStatuses(results: List<PhoneCheckEvidence?>): List<PhoneCheckStatus> =
    PHONE_CHECK_IDS.mapIndexed { position, id -> phoneCheckStatus(id, results.getOrNull(position)) }
internal fun phoneReportOrder(statuses: List<PhoneCheckStatus>): List<Int> =
    statuses.indices.sortedWith(compareBy<Int> { phoneReportPriority.indexOf(statuses[it]) }.thenBy { it })
internal fun phoneReportNext(statuses: List<PhoneCheckStatus>): Int? =
    phoneReportOrder(statuses).firstOrNull { statuses[it] != PhoneCheckStatus.OBSERVED }
internal fun phoneSessionHasRecordedResults(results: List<PhoneCheckEvidence?>): Boolean = results.any { it != null }

internal fun recordPhoneCheck(results: List<PhoneCheckEvidence?>, index: Int, evidence: PhoneCheckEvidence): List<PhoneCheckEvidence?> =
    if (index !in results.indices) results else results.toMutableList().also { it[index] = evidence }
private fun phoneStatusLabel(en: Boolean, status: PhoneCheckStatus) = when (status) {
    PhoneCheckStatus.NOT_DONE -> tr(en, "Neefectuat", "Not performed")
    PhoneCheckStatus.SKIPPED -> tr(en, "Sărit", "Skipped")
    PhoneCheckStatus.INCOMPLETE -> tr(en, "Verificare incompletă", "Incomplete check")
    PhoneCheckStatus.OBSERVED -> tr(en, "Rezultat observat", "Result observed")
    PhoneCheckStatus.REVIEW -> tr(en, "Necesită reverificare", "Needs rechecking")
    PhoneCheckStatus.UNAVAILABLE -> tr(en, "Indisponibil", "Unavailable")
}
private fun chargeLabel(en: Boolean, state: PhoneChargeState?) = when (state) {
    PhoneChargeState.DISCONNECTED -> tr(en, "Fără sursă de alimentare detectată", "No power source detected")
    PhoneChargeState.CHARGING -> tr(en, "Android raportează încărcare", "Android reports charging")
    PhoneChargeState.FULL -> tr(en, "Android raportează încărcare completă", "Android reports full charge")
    PhoneChargeState.NOT_CHARGING -> tr(en, "Sursă detectată, bateria nu se încarcă acum", "Power source detected, battery not charging now")
    PhoneChargeState.UNKNOWN -> tr(en, "Sursă detectată, stare de încărcare necunoscută", "Power source detected, charging state unknown")
    null -> tr(en, "Citire indisponibilă", "Reading unavailable")
}
private fun powerLabel(en: Boolean, source: Int): String = when (source) {
    0 -> tr(en, "Fără alimentare externă", "No external power")
    BatteryManager.BATTERY_PLUGGED_AC -> tr(en, "Alimentare de tip AC", "AC power")
    BatteryManager.BATTERY_PLUGGED_USB -> tr(en, "Alimentare USB", "USB power")
    BatteryManager.BATTERY_PLUGGED_WIRELESS -> tr(en, "Alimentare wireless", "Wireless power")
    else -> if (source > 0) tr(en, "Alt tip de alimentare raportat", "Other reported power source")
        else tr(en, "Sursă necunoscută", "Unknown source")
}
private fun wifiLabel(en: Boolean, state: PhoneWifiState?) = when (state) {
    PhoneWifiState.NO_ACTIVE_NETWORK -> tr(en, "Nicio rețea activă raportată", "No active network reported")
    PhoneWifiState.OTHER_TRANSPORT -> tr(en, "Rețeaua activă nu este raportată ca Wi-Fi", "Active network is not reported as Wi-Fi")
    PhoneWifiState.WIFI_VALIDATED -> tr(en, "Wi-Fi activ, internet validat de Android", "Wi-Fi active, internet validated by Android")
    PhoneWifiState.WIFI_UNVALIDATED -> tr(en, "Wi-Fi activ, internet nevalidat de Android", "Wi-Fi active, internet not validated by Android")
    PhoneWifiState.WIFI_CAPTIVE_PORTAL -> tr(en, "Wi-Fi activ, poate necesita autentificare", "Wi-Fi active, sign-in may be required")
    PhoneWifiState.UNKNOWN -> tr(en, "Capabilitățile rețelei nu sunt disponibile", "Network capabilities unavailable")
    null -> tr(en, "Citire indisponibilă", "Reading unavailable")
}
private fun evidenceText(en: Boolean, test: Int, e: PhoneCheckEvidence?): String {
    if (e == null) return tr(en, "Nu există rezultat în această sesiune.", "No result in this session.")
    if (e.skipped) return tr(en, "Ai ales să sari peste test.", "You chose to skip this check.")
    fun observation(yes: String, no: String) = when (e.observation) {
        0 -> yes
        1 -> no
        2 -> tr(en, "Nu ești sigur.", "You are not sure.")
        else -> tr(en, "Fără observație introdusă.", "No observation entered.")
    }
    return when (test) {
        0 -> tr(en, "Zone cu atingeri detectate: ", "Areas with detected touches: ") + e.count + "/48" +
            (e.touchTrace?.let { "\n" + touchTraceText(en, it) + "\n" + tr(en, "Intervalele marcate nu dovedesc o defecțiune.", "Marked intervals do not prove a fault.") }
                ?: "\n" + tr(en, "Fără traseu finalizat.", "No completed trace."))
        1 -> tr(en, "Culori afișate: ", "Colors displayed: ") + e.count + "/5. " +
            observation(tr(en, "Nu ai observat probleme vizuale.", "You observed no visual issues."),
                tr(en, "Ai observat o posibilă problemă.", "You observed a possible issue."))
        4 -> if (!e.attempted) tr(en, "Citirea nu a fost pornită.", "Reading was not started.") else sensorEvidenceSummary(en, e)
        5 -> tr(en, "Maxim de atingeri simultane observat: ", "Observed maximum simultaneous touches: ") + e.count
        6 -> if (!e.attempted) tr(en, "Citirea nu a fost pornită.", "Reading was not started.") else
            chargeLabel(en, e.chargeState) + ". " + powerLabel(en, e.powerSource) + "." + batteryCheckSummary(en, e)
        9 -> if (!e.attempted) tr(en, "Citirea nu a fost pornită.", "Reading was not started.") else
            wifiLabel(en, e.wifiState) +
                (e.wifiRssi?.let { "\n" + tr(en, "Semnal recepționat: ", "Received signal: ") + it + " dBm" } ?: "") +
                (e.wifiLinkMbps?.let { "\n" + tr(en, "Viteza legăturii: ", "Link speed: ") + it + " Mbps" } ?: "") +
                (e.wifiFrequencyMhz?.let { "\n" + tr(en, "Frecvență: ", "Frequency: ") + it + " MHz" } ?: "") +
                "\n" + tr(en, "Puncte de măsurare comparate: ", "Measurement points compared: ") + e.wifiPointCount +
                (if (e.wifiCoverageMin != null && e.wifiCoverageMax != null)
                    "\n" + tr(en, "Interval puncte de acoperire: ", "Coverage points range: ") + e.wifiCoverageMin + " … " + e.wifiCoverageMax + " dBm" else "") +
                wifiExtraEvidenceLabel(en, e)
        10 -> if (!e.attempted) tr(en, "Citirea nu a fost pornită.", "Reading was not started.") else
            bluetoothLabel(en, e.bluetoothState) + ". " + mediaObservation(en, e.observation)
        11 -> when {
            !e.attempted -> tr(en, "Înregistrarea nu a fost pornită.", "Recording was not started.")
            e.permissionDenied -> tr(en, "Permisiunea microfonului nu a fost acordată.", "Microphone permission was not granted.")
            e.available == 0 -> tr(en, "Microfon indisponibil conform Android.", "Microphone unavailable according to Android.")
            else -> tr(en, "Durată audio captată: ", "Captured audio duration: ") + (e.audioSamples * 1000 / 16000) + " ms. " +
                tr(en, "Nivel digital maxim relativ: ", "Relative maximum digital level: ") + peakPercent(e.audioPeak) + "%. " +
                (if (e.accepted) tr(en, "Redare finalizată conform Android. ", "Playback completed according to Android. ")
                    else tr(en, "Redare neconfirmată. ", "Playback not confirmed. ")) + mediaObservation(en, e.observation) +
                (if (e.mediaError) tr(en, " Citire sau redare nereușită.", " Capture or playback failed.") else "") +
                (e.audioSummary?.let { "\n" + microphoneSummaryText(en, it) } ?: "") +
                tr(en, " Nu este o măsurătoare a nivelului sonor în cameră.", " Not a room sound-level measurement.")
        }
        14 -> gpsEvidenceLabel(en, e)
        15 -> mobileReportText(en, e.mobileReport)
        16 -> performanceResultText(en, e.performance)
        17 -> storageProbeResultText(en, e.storageProbe)
        else -> ""
    }
}
private fun recheckAdvice(en: Boolean, test: Int) = when (test) {
    0 -> tr(en, "Atinge fiecare zonă separat. Folia, TalkBack și gesturile Android pot influența testul.",
        "Tap each area separately. A screen protector, TalkBack and Android gestures can affect the check.")
    1 -> tr(en, "Verifică toate cele cinci culori. Dacă o pată persistă după curățarea delicată a ecranului, solicită service.",
        "Inspect all five colors. If a spot persists after gently cleaning the screen, seek professional service.")
    4 -> tr(en, "Mișcă ușor telefonul, schimbă lumina sau apropie mâna de senzor. Unele modele nu includ toți senzorii.",
        "Move the phone gently, change the light or move a hand near the sensor. Some models lack certain sensors.")
    5 -> tr(en, "Încearcă două sau mai multe degete în interiorul zonei de test, fără gesturi de sistem.",
        "Try two or more fingers inside the test area, avoiding system gestures.")
    6 -> tr(en, "Încearcă un încărcător și un cablu compatibile, în stare bună. Protecțiile bateriei pot suspenda încărcarea; nu forța conectorul.",
        "Try a compatible charger and cable in good condition. Battery protections may pause charging; do not force the connector.")
    9 -> tr(en, "Conectează-te manual la o rețea Wi-Fi cunoscută. Verifică dacă necesită autentificare și dacă alte dispozitive funcționează pe aceeași rețea. Un VPN poate influența citirea.",
        "Manually connect to a trusted Wi-Fi network. Check whether sign-in is required and whether other devices work on the same network. A VPN may affect the reading.")
    10 -> tr(en, "Verifică Bluetooth în Setări, conectează un accesoriu audio cunoscut și repetă. Alte profiluri, inclusiv unele accesorii LE Audio, pot să nu apară în acest test.",
        "Check Bluetooth in Settings, connect a known audio accessory and retry. Other profiles, including some LE Audio accessories, may not appear in this check.")
    11 -> tr(en, "Verifică permisiunea și comutatorul de microfon din Android, deconectează accesoriile audio și repetă într-un loc liniștit. Verifică și volumul media.",
        "Check Android microphone permission and privacy toggle, disconnect audio accessories and retry in a quiet place. Also check media volume.")
    15 -> tr(en, "Verifică permisiunea de localizare precisă, localizarea Android și disponibilitatea rețelei. Repetă într-un loc sigur, fără a schimba automat setările.", "Check precise location permission, Android location and network availability. Repeat in a safe place; settings are not changed automatically.")
    16 -> tr(en, "Repetă doar după ce telefonul s-a răcit natural, fără încărcător și în condiții similare. Nu interpreta timpul ca diagnostic.", "Repeat only after the phone has cooled naturally, unplugged and under similar conditions. Do not interpret the time as a diagnosis.")
    17 -> tr(en, "Verifică spațiul liber în Setări și repetă numai în condiții similare. Nu șterge date personale pentru acest test.", "Check free space in Settings and repeat only under similar conditions. Do not delete personal data for this check.")
    14 -> tr(en, "Verifică localizarea și permisiunea precisă. Repetă testul în aer liber, într-un loc sigur, cu vedere deschisă spre cer. Lipsa unei poziții în 60 de secunde nu dovedește o defecțiune.",
        "Check location settings and precise permission. Retry outdoors in a safe place with an open view of the sky. No fix within 60 seconds does not prove a fault.")
    else -> ""
}
private fun reportStatusMeaning(en: Boolean, status: PhoneCheckStatus) = when (status) {
    PhoneCheckStatus.OBSERVED -> tr(en, "Criteriul limitat al testului a fost observat, nu o certificare a componentei.", "The limited check criterion was observed, not a component certification.")
    PhoneCheckStatus.REVIEW -> tr(en, "O citire, o comandă sau o observație necesită verificări suplimentare.", "A reading, command or observation needs further checking.")
    PhoneCheckStatus.INCOMPLETE -> tr(en, "Nu sunt suficiente informații pentru criteriul testului.", "There is not enough evidence for the check criterion.")
    PhoneCheckStatus.NOT_DONE -> tr(en, "Nu există o verificare efectuată și înregistrată.", "No performed check has been recorded.")
    PhoneCheckStatus.SKIPPED -> tr(en, "Ai ales să sari peste această verificare.", "You chose to skip this check.")
    PhoneCheckStatus.UNAVAILABLE -> tr(en, "Accesul, caracteristica sau citirea nu este disponibilă; nu înseamnă automat defect.", "Access, the feature or a reading is unavailable; this does not automatically mean a fault.")
}
private fun reportEvidenceSource(en: Boolean, index: Int) = when (index) {
    0, 5 -> tr(en, "Evenimente de atingere raportate de Android.", "Touch events reported by Android.")
    1 -> tr(en, "Culori afișate și observația ta vizuală.", "Displayed colors and your visual observation.")
    4 -> tr(en, "Valori primite de la senzorii disponibili.", "Readings from available sensors.")
    6 -> tr(en, "Starea alimentării, nivelul, temperatura, tensiunea și curentul bateriei, plus starea termică Android, dacă sunt disponibile.", "Android-reported power state, battery level, temperature, voltage, current and system thermal status where available.")
    9 -> tr(en, "Citiri Android; valorile testului de viteză extern sunt introduse manual, dacă există.", "Android readings; external speed test values are entered manually, if present.")
    10 -> tr(en, "Starea adaptorului și profilurilor audio, plus confirmarea ta.", "Adapter and audio profile state, plus your confirmation.")
    11 -> tr(en, "Eșantioane audio locale, starea redării și observația ta.", "Local audio samples, playback state and your observation.")
    15 -> tr(en, "Citiri radio raportate de Android, fără identități celulare sau coordonate.", "Android-reported radio readings, without cell identities or coordinates.")
    16 -> tr(en, "Timp monoton măsurat pentru aceeași sarcină de calcul cu un singur fir, în aplicație.", "Monotonic elapsed time for the same single-thread calculation in the app.")
    17 -> tr(en, "Timp monoton de scriere cu sincronizare și recitire a unui fișier temporar propriu de 4 MiB, cu verificare de conținut.", "Monotonic elapsed time to write with sync and reread an app-owned 4 MiB temporary file, with content verification.")
    14 -> tr(en, "Poziție nouă și valori estimate raportate de Android, fără coordonate în raport.", "New fix and estimated values reported by Android, without coordinates in the report.")
    else -> ""
}
private fun reportCheckLimit(en: Boolean, index: Int) = when (index) {
    0 -> tr(en, "Nu verifică fiecare punct fizic sau sensibilitatea ecranului.", "Does not check every physical point or screen sensitivity.")
    1 -> tr(en, "Nu verifică automat fiecare pixel, luminozitatea sau fidelitatea culorilor.", "Does not automatically check every pixel, brightness or color accuracy.")
    4 -> tr(en, "Citirile nu confirmă calibrarea sau răspunsul corect al fiecărui senzor.", "Readings do not confirm calibration or correct response of each sensor.")
    5 -> tr(en, "Numărul observat nu certifică limita maximă a ecranului.", "The observed count does not certify the screen's maximum limit.")
    6 -> tr(en, "Puterea netă estimată la baterie nu este puterea încărcătorului. Nu certifică sănătatea bateriei sau conectorul.", "Estimated net battery power is not charger output power. Does not certify battery health or port condition.")
    9 -> tr(en, "Nu măsoară nativ viteza internetului, pierderea pachetelor sau raza exactă în metri; citirile pot rata întreruperile.", "Does not natively measure internet speed, packet loss or exact range in meters; readings may miss interruptions.")
    10 -> tr(en, "Nu verifică toate profilurile, accesoriile, raza sau calitatea audio Bluetooth.", "Does not check every profile, accessory, range or Bluetooth audio quality.")
    11 -> tr(en, "Nu verifică separat toate microfoanele sau sensibilitatea calibrată.", "Does not check every microphone individually or calibrated sensitivity.")
    15 -> tr(en, "Nu certifică viteza internetului, apelurile, acoperirea în metri, SIM-ul sau celula utilizată pentru date.", "Does not certify internet speed, calls, coverage in meters, SIM or the cell carrying data.")
    16 -> tr(en, "Nu măsoară performanța generală, GPU, frecvența CPU sau sănătatea procesorului. Rezultatul depinde de planificarea Android și condiții.", "Does not measure overall performance, GPU, CPU clock or processor health. Results depend on Android scheduling and conditions.")
    17 -> tr(en, "Citirea poate folosi memoria cache. Nu măsoară viteza brută a cipului, uzura, sănătatea sau integritatea întregii stocări.", "Reading may use the cache. Does not measure raw chip speed, wear, health or integrity of the entire storage.")
    14 -> tr(en, "Precizia este o estimare Android, nu eroarea reală măsurată; nu certifică navigația.", "Accuracy is an Android estimate, not measured actual error; it does not certify navigation.")
    else -> ""
}

@Composable
private fun PhoneCheckReport(en: Boolean, titles: List<String>, results: List<PhoneCheckEvidence?>,
    onRetest: (Int) -> Unit, onRestart: () -> Unit, onClose: () -> Unit, onAnalyze: () -> Unit) {
    val statuses = phoneReportStatuses(results)
    val next = phoneReportNext(statuses)
    var confirmRestart by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf<PhoneCheckStatus?>(null) }
    val order = phoneReportOrder(statuses).filter { selectedFilter == null || statuses[it] == selectedFilter }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr(en, "Rezumatul sesiunii", "Session summary"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = testNavy)
        Text(tr(en, "Raport orientativ, nu certificat de funcționare. Cele $PHONE_CHECK_COUNT verificări nu acoperă toate componentele sau defectele ascunse.",
            "Informational report, not a certificate of operation. The $PHONE_CHECK_COUNT checks do not cover every component or hidden fault."), color = testNavy)
        Surface(color = testPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tr(en, "Intrări înregistrate: ", "Recorded entries: ") + results.count { it != null } + "/" + PHONE_CHECK_COUNT,
                    fontWeight = FontWeight.Bold, color = testNavy)
                Text(tr(en, "Alege o stare pentru a vedea numai verificările respective.", "Select a status to see only those checks."), color = testNavy)
                FoniWiseNeonFilterChip(selected = selectedFilter == null, onClick = { selectedFilter = null },
                    label = { Text(tr(en, "Toate verificările", "All checks") + " · " + PHONE_CHECK_COUNT) }, modifier = Modifier.fillMaxWidth())
                phoneReportPriority.forEach { status ->
                    val count = statuses.count { it == status }
                    FoniWiseNeonFilterChip(selected = selectedFilter == status, onClick = { selectedFilter = if (selectedFilter == status) null else status },
                        label = { Text(phoneStatusLabel(en, status) + " · " + count) }, modifier = Modifier.fillMaxWidth(),
                        colors = FilterChipDefaults.filterChipColors(containerColor = Color.White, labelColor = testNavy,
                            selectedContainerColor = testGreen, selectedLabelColor = Color.White),
                        focusBackground = Color.White, selectedFocusBackground = testGreen)
                    Text(reportStatusMeaning(en, status), style = MaterialTheme.typography.bodySmall, color = testNavy)
                }
            }
        }
        if (results.any { it != null && !it.skipped }) {
            FoniWiseNeonButton(onClick = onAnalyze, modifier = Modifier.fillMaxWidth()) {
                Text(tr(en, "Analizează rezultatele", "Analyze results"))
            }
            Text(tr(en, "Deschide Recomandări și acțiuni. Rezultatele înregistrate sunt deja disponibile acolo, numai în memoria sesiunii.",
                "Open Recommendations & Actions. Recorded results are already available there, only in session memory."), style = MaterialTheme.typography.bodySmall, color = testNavy)
        }
        if (next != null) {
            Text(tr(en, "Următoarea verificare sugerată: ", "Suggested next check: ") + titles[next], fontWeight = FontWeight.Bold, color = testNavy)
            FoniWiseNeonButton(onClick = { onRetest(next) }, modifier = Modifier.fillMaxWidth()) {
                Text(tr(en, "Deschide verificarea sugerată", "Open suggested check"))
            }
            Text(tr(en, "Începem cu rezultatele care necesită reverificare. Poți alege orice test sau refuza accesul solicitat.",
                "We prioritize results needing rechecking. You can choose any check or decline requested access."), style = MaterialTheme.typography.bodySmall, color = testNavy)
        } else {
            Text(tr(en, "Toate criteriile limitate ale verificărilor au rezultate observate. Aceasta nu exclude probleme ascunse.",
                "All limited check criteria have observed results. This does not rule out hidden faults."), fontWeight = FontWeight.Bold, color = testNavy)
        }
        Text(tr(en, "Rezultate pe componente", "Results by component"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = testNavy)
        if (order.isEmpty()) Text(tr(en, "Nu există verificări în starea selectată.", "No checks in the selected status."), color = testNavy)
        order.forEach { index ->
            val status = statuses[index]
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFF3FBF2))) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(titles[index], fontWeight = FontWeight.Bold, color = testNavy)
                    Text(phoneStatusLabel(en, status), fontWeight = FontWeight.SemiBold,
                        color = if (status == PhoneCheckStatus.OBSERVED) testGreen else if (status == PhoneCheckStatus.REVIEW) Color(0xFF795000) else testNavy)
                    Text(tr(en, "Ce s-a observat", "What was observed"), fontWeight = FontWeight.SemiBold, color = testNavy)
                    Text(evidenceText(en, PHONE_CHECK_IDS[index], results.getOrNull(index)), color = testNavy)
                    Text(tr(en, "Metoda de verificare: ", "Check method: ") + reportEvidenceSource(en, PHONE_CHECK_IDS[index]), style = MaterialTheme.typography.bodySmall, color = testNavy)
                    Text(tr(en, "Limita verificării: ", "Check limitation: ") + reportCheckLimit(en, PHONE_CHECK_IDS[index]), style = MaterialTheme.typography.bodySmall, color = testNavy)
                    if (status != PhoneCheckStatus.OBSERVED) {
                        Text(tr(en, "Ce poți verifica în continuare", "What to check next"), fontWeight = FontWeight.SemiBold, color = testNavy)
                        Text(recheckAdvice(en, PHONE_CHECK_IDS[index]), color = testNavy)
                    }
                    FoniWiseNeonOutlinedButton(onClick = { onRetest(index) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (status == PhoneCheckStatus.NOT_DONE || status == PhoneCheckStatus.SKIPPED)
                            tr(en, "Efectuează verificarea", "Perform check") else tr(en, "Repetă verificarea", "Repeat check"))
                    }
                }
            }
        }
        Text(tr(en, "Recomandări pentru verificarea telefonului", "Phone check recommendations"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = testNavy)
        Text(tr(en, "Repetă observațiile neclare în condiții potrivite și discută problemele persistente cu un service. Separat, consultă Verificarea confidențialității și ghidul Verificarea telefonului din Scanare de securitate. Raportul hardware nu verifică proprietatea, conturile, urmărirea, istoricul reparațiilor sau sănătatea bateriei. Dacă telefonul a avut un alt proprietar, verifică separat transferul autorizat și conturile anterioare.",
            "Repeat unclear observations under suitable conditions and discuss persistent issues with a repair professional. Separately, review Privacy review and the Phone check guide in Security scan. The hardware report does not verify ownership, accounts, monitoring, repair history or battery health. If the phone had a previous owner, review the authorized transfer and previous accounts separately."), color = testNavy)
        Text(tr(en, "Raportul rămâne doar în memoria sesiunii, inclusiv la navigare și rotire dacă procesul rămâne activ. Poți șterge rezultatele explicit din Recomandări și acțiuni sau începe o verificare nouă. Închiderea procesului le elimină. FoniWise nu le salvează, exportă sau transmite. Testul extern din browser are propriile reguli.",
            "The report stays only in session memory, including navigation and rotation while the process stays alive. You can explicitly clear results in Recommendations & Actions or start a new check. Process termination discards them. FoniWise does not save, export or transmit them. The external browser test has its own rules."), style = MaterialTheme.typography.bodySmall, color = testNavy)
        if (confirmRestart) {
            Text(tr(en, "O verificare completă nouă va șterge toate rezultatele testelor curente, inclusiv din Recomandări și acțiuni. Dorești să continui?", "A new complete check will clear all current phone check results, including in Recommendations & Actions. Do you want to continue?"), color = testNavy, fontWeight = FontWeight.Bold)
            FoniWiseNeonButton(onClick = onRestart, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Șterge rezultatele și începe", "Clear results and start")) }
            FoniWiseNeonOutlinedButton(onClick = { confirmRestart = false }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Păstrează raportul", "Keep report")) }
        } else FoniWiseNeonButton(onClick = { confirmRestart = true }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Începe o verificare nouă", "Start a new check")) }
        FoniWiseNeonTextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Înapoi la teste", "Back to checks")) }
    }
}

@Composable
internal fun FoniWisePhoneTestsPage(english: Boolean, session: PhoneCheckSession, onBack: () -> Unit, onAutonomy: () -> Unit, onAnalyze: () -> Unit,
    initialCheckId: Int? = null, onInitialCheckConsumed: () -> Unit = {}) {
    var test by remember { mutableIntStateOf(-1) }
    var guided by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf(phoneSessionHasRecordedResults(session.results)) }
    var started by remember { mutableStateOf(phoneSessionHasRecordedResults(session.results)) }
    var retesting by remember { mutableStateOf(false) }
    var reviewingDisplay by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var mediaBusy by remember { mutableStateOf(false) }
    var confirmIncompleteMedia by remember { mutableStateOf(false) }
    val results = session.results
    var evidence by remember { mutableStateOf(PhoneCheckEvidence()) }
    fun openTest(index: Int) {
        mediaBusy = false
        confirmIncompleteMedia = false
        session.beginAttempt()
        evidence = PhoneCheckEvidence()
        reviewingDisplay = false
        attempt++
        test = index
        report = false
    }
    LaunchedEffect(initialCheckId) {
        if (initialCheckId != null) {
            val position = PHONE_CHECK_IDS.indexOf(initialCheckId)
            if (position >= 0) openTest(position)
            onInitialCheckConsumed()
        }
    }
    fun startGuided() {
        session.reset()
        started = true
        guided = true
        retesting = false
        openTest(0)
    }
    fun finish(e: PhoneCheckEvidence) {
        if (test !in results.indices) return
        session.record(test, e)
        started = true
        reviewingDisplay = false
        if (!guided || retesting || test == results.lastIndex) {
            report = true; test = -1; guided = false; retesting = false
        } else openTest(test + 1)
    }
    val titles = if (english) listOf("Touchscreen", "Display", "Sensors", "Multitouch", "Battery and charging", "Wi-Fi analyzer", "Bluetooth", "Microphone", "GPS", "Mobile network analyzer", "Controlled performance", "Storage analysis")
        else listOf("Ecran tactil", "Afișaj", "Senzori", "Multitouch", "Baterie și încărcare", "Analizor Wi-Fi", "Bluetooth", "Microfon", "GPS", "Analizor rețea mobilă", "Performanță controlată", "Analiza stocării")
    val descriptions = if (english) listOf(
        "Check touch coverage and observe the reported drag trace.", "Look for unusual spots or pixels using solid colors.",
        "Observe readings reported by available sensors.", "Check how many simultaneous touches Android reports.",
        "Read battery and charging parameters and observe their variation.",
        "Understand signal strength, link speed and coverage.",
        "Review Bluetooth state and a connected audio accessory.", "Record and play local audio; observe its shape, digital level and possible clipping.",
        "Check satellite reception and estimated positioning accuracy.",
        "Observe available LTE and 5G NR signal metrics and compare locations.",
        "Time a short, bounded calculation and compare repeated rounds.",
        "Write and reread a small app-owned temporary file."
    ) else listOf(
        "Verifică zonele tactile și observă traseul de glisare raportat.", "Caută vizual pete sau pixeli neobișnuiți folosind culori uniforme.",
        "Observă valorile raportate de senzorii disponibili.", "Verifică numărul de atingeri simultane raportate de Android.",
        "Citește parametrii bateriei și încărcării și urmărește variația acestora.",
        "Înțelege puterea semnalului, viteza legăturii și acoperirea.",
        "Verifică starea Bluetooth și un accesoriu audio conectat.", "Înregistrează și redă sunet local; urmărește forma, nivelul digital și posibila saturație.",
        "Verifică recepția sateliților și precizia estimată a localizării.",
        "Observă valorile de semnal LTE și 5G NR disponibile și compară locuri.",
        "Măsoară durata unui calcul scurt și compară repetările.",
        "Scrie și recitește un fișier temporar mic, propriu aplicației."
    )
    val back: () -> Unit = {
        when {
            reviewingDisplay -> openTest(1)
            test >= 0 && guided -> { session.endAttempt(); test = -1; guided = false; retesting = false; report = true }
            test >= 0 -> { session.endAttempt(); test = -1 }
            report -> report = false
            else -> { session.endAttempt(); onBack() }
        }
    }
    BackHandler(onBack = back)
    val pendingMediaStep = mediaConfirmationStep(PHONE_CHECK_IDS.getOrNull(test), evidence)
    if (confirmIncompleteMedia && pendingMediaStep != null && !mediaBusy) AlertDialog(
        onDismissRequest = { confirmIncompleteMedia = false },
        title = { Text(tr(english, "Confirmare lipsă", "Missing confirmation")) },
        text = { Text(mediaConfirmationMessage(english, pendingMediaStep) + "\n\n" + tr(english, "Poți reveni la test sau înregistra rezultatul cu informațiile disponibile. Confirmarea nu este obligatorie.", "You can return to the check or record the result with the available information. Confirmation is optional.")) },
        confirmButton = { FoniWiseNeonTextButton(onClick = { confirmIncompleteMedia = false }) { Text(tr(english, "Revino la test", "Return to check")) } },
        dismissButton = { FoniWiseNeonTextButton(onClick = { confirmIncompleteMedia = false; if (!mediaBusy) finish(evidence) }) { Text(tr(english, "Înregistrează fără confirmare", "Record without confirmation")) } }
    )
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)) {
    val compact = maxHeight < 520.dp || LocalConfiguration.current.fontScale >= 1.3f
    val footerLimit = maxHeight * 0.30f
    Column(Modifier.fillMaxSize()) {
        Surface(color = testNavy, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FoniWiseNeonIconButton(onClick = back, focusBackground = testNavy) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = tr(english, "Înapoi", "Back"), tint = Color.White)
                }
                Text(if (report) tr(english, "Raportul verificării", "Check report") else
                    titles.getOrNull(test) ?: tr(english, "Testează telefonul", "Test your phone"),
                    Modifier.weight(1f), color = Color.White, style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
            }
        }
        if (session.interrupted) Text(tr(english, "Verificarea în curs a fost întreruptă. Rezultatele deja înregistrate sunt păstrate. Alege din nou testul pentru a-l reporni.",
            "The active check was interrupted. Previously recorded results are retained. Select the check again to restart it."),
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = testNavy, style = MaterialTheme.typography.bodySmall)
        if (report) {
            PhoneCheckReport(english, titles, results,
                onRetest = { index -> guided = true; retesting = true; openTest(index) },
                onRestart = { startGuided() }, onClose = { report = false }, onAnalyze = onAnalyze)
        } else if (test >= 0) {
            if (guided) Text((if (retesting) tr(english, "Reverificare — testul ", "Recheck — check ")
                else tr(english, "Verificare ghidată — testul ", "Guided check — check ")) + (test + 1) + "/" + PHONE_CHECK_COUNT,
                Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontWeight = FontWeight.Bold, color = testGreen,
                style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                key(test, attempt, reviewingDisplay) {
                    if (reviewingDisplay) {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(tr(english, "Culori afișate: ", "Colors displayed: ") + evidence.count + "/5",
                                color = testNavy, fontWeight = FontWeight.Bold)
                            ManualResult(english, "Nu am observat probleme", "I observed no issues",
                                "Am observat o posibilă problemă", "I observed a possible issue",
                                evidence.observation) { evidence = evidence.copy(observation = it) }
                            Text(tr(english, "Afișarea culorilor nu certifică verificarea fiecărui pixel.",
                                "Displaying the colors does not certify inspection of every pixel."), color = testNavy)
                        }
                    } else when (PHONE_CHECK_IDS.getOrNull(test)) {
                        0 -> TouchCheck(english) { count, trace -> evidence = evidence.copy(count = count, touchTrace = trace) }
                        1 -> DisplayCheck(english) { evidence = evidence.copy(count = it) }
                        4 -> SensorCheck(english) { evidence = it }
                        5 -> MultiTouchCheck(english) { evidence = evidence.copy(count = it) }
                        6 -> ChargingCheck(english, evidence, onAutonomy = { session.endAttempt(); onAutonomy() }) { evidence = it }
                        9 -> WifiCheck(english, evidence) { evidence = it }
                        10 -> BluetoothPhoneCheck(english, evidence) { evidence = it }
                        11 -> MicrophonePhoneCheck(english, evidence, onBusyChange = { mediaBusy = it }) { evidence = it }
                        14 -> GpsPhoneCheck(english, evidence) { evidence = it }
                        15 -> MobileNetworkCheck(english, evidence) { evidence = it }
                        16 -> PerformancePhoneCheck(english, evidence) { evidence = it }
                        17 -> StoragePhoneCheck(english, evidence) { evidence = it }
                        else -> Unit
                    }
                }
            }
            if (test >= 0) {
                HorizontalDivider()
                Column(Modifier.fillMaxWidth().then(if (compact) Modifier.heightIn(max = footerLimit).verticalScroll(rememberScrollState()) else Modifier)
                    .padding(horizontal = 12.dp, vertical = 4.dp)) {
                    if (results.getOrNull(test) != null && (test != 1 || reviewingDisplay)) Text(
                        tr(english, "Înregistrarea înlocuiește rezultatul anterior.", "Recording replaces the previous result."),
                        style = MaterialTheme.typography.bodySmall, color = testNavy)
                    if (PHONE_CHECK_IDS.getOrNull(test) == 11 && mediaBusy) Text(
                        tr(english, "Așteaptă terminarea capturii sau redării înainte de a înregistra rezultatul.", "Wait for recording or playback to finish before recording the result."),
                        style = MaterialTheme.typography.bodySmall, color = Color(0xFF795000))
                    else if (pendingMediaStep != null) Text(mediaConfirmationMessage(english, pendingMediaStep),
                        style = MaterialTheme.typography.bodySmall, color = Color(0xFF795000))
                    FoniWiseNeonButton(onClick = {
                        if (PHONE_CHECK_IDS.getOrNull(test) == 11 && mediaBusy) Unit
                        else if (test == 1 && !reviewingDisplay) reviewingDisplay = true
                        else if (mediaConfirmationStep(PHONE_CHECK_IDS.getOrNull(test), evidence) != null) confirmIncompleteMedia = true
                        else finish(evidence)
                    }, enabled = PHONE_CHECK_IDS.getOrNull(test) != 11 || !mediaBusy, modifier = Modifier.fillMaxWidth()) {
                        Text(if (test == 1 && !reviewingDisplay) tr(english, "Notează observația", "Record observation")
                            else if (!guided) tr(english, "Înregistrează în raport", "Record in report")
                            else if (retesting || test == results.lastIndex) tr(english, "Înregistrează și vezi raportul", "Record and view report")
                            else tr(english, "Înregistrează și continuă", "Record and continue"))
                    }
                    if (guided && retesting) FoniWiseNeonTextButton(onClick = {
                        session.endAttempt(); test = -1; guided = false; retesting = false; reviewingDisplay = false; report = true
                    }, modifier = Modifier.fillMaxWidth()) { Text(tr(english, "Renunță la această încercare", "Cancel this attempt")) }
                    else if (guided) FoniWiseNeonTextButton(onClick = { finish(PhoneCheckEvidence(skipped = true)) },
                        modifier = Modifier.fillMaxWidth()) { Text(tr(english, "Sari peste test", "Skip check")) }
                }
            }
        } else {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr(english, "Alege o componentă și urmează instrucțiunile. Testele sunt orientative, nu un diagnostic de service.",
                    "Choose a component and follow the instructions. These checks are informational, not a professional diagnosis."), color = testNavy)
                FoniWiseNeonCard(onClick = { if (started) report = true else startGuided() }, modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = testPale)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (started) tr(english, "Continuă verificarea telefonului", "Continue phone check")
                            else tr(english, "Verificare completă a telefonului", "Complete phone check"), fontWeight = FontWeight.Bold, color = testNavy)
                        Text(if (started) tr(english, "Deschide raportul și alege verificarea următoare. Rezultatele curente sunt păstrate.", "Open the report and choose the next check. Current results are retained.")
                            else tr(english, "Parcurge cele $PHONE_CHECK_COUNT teste, pas cu pas, apoi consultă raportul.", "Go through all $PHONE_CHECK_COUNT checks step by step, then review the report."), color = testNavy)
                    }
                }
                 Text(tr(english, "Teste individuale", "Individual checks"), fontWeight = FontWeight.Bold, color = testNavy)
                Text(tr(english, "Poți înregistra rezultatul unui test individual în raport. O nouă înregistrare înlocuiește rezultatul anterior al aceleiași componente.",
                    "You can record an individual check in the report. A new entry replaces the earlier result for the same component."), color = testNavy, style = MaterialTheme.typography.bodySmall)
                if (phoneSessionHasRecordedResults(results)) Text(tr(english, "Raportul se păstrează în sesiune, inclusiv când navighezi în alte pagini. Recomandările folosesc automat rezultatele înregistrate. Închiderea procesului le elimină.",
                    "The report is retained in the session, including when you navigate to other pages. Recommendations automatically use recorded results. Process termination discards them."), style = MaterialTheme.typography.bodySmall, color = testNavy)
                titles.forEachIndexed { index, title ->
                    FoniWiseNeonCard(onClick = { guided = false; retesting = false; openTest(index) }, modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = testPale)) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(44.dp).background(testGreen, CircleShape), contentAlignment = Alignment.Center) {
                                Icon(phoneCheckIcon(PHONE_CHECK_IDS[index]),
                                    contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(title, fontWeight = FontWeight.Bold, color = testNavy)
                                Text(descriptions[index], style = MaterialTheme.typography.bodySmall, color = testNavy)
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = testNavy)
                        }
                    }
                }
                Text(tr(english, "Testele pornesc numai la alegerea ta. FoniWise păstrează rezultatele în sesiune, fără să le trimită. Testul opțional de viteză în browser este un serviciu extern, cu reguli proprii.",
                    "Checks run only when you choose them. FoniWise keeps results in the session without sending them. The optional browser speed test is an external service with its own rules."), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    }
}

internal fun phoneCompactGraphic(heightDp: Float, fontScale: Float): Boolean =
    heightDp < 320f || fontScale >= 1.3f

/** Keep scroll gestures outside the touch-measurement surface. */
@Composable
private fun GraphicCheckLayout(
    en: Boolean,
    before: @Composable ColumnScope.() -> Unit,
    after: @Composable ColumnScope.() -> Unit,
    surface: @Composable (Modifier) -> Unit,
    forceCompact: Boolean = false
) {
    var showSurface by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize().padding(12.dp)) {
        val compact = forceCompact || phoneCompactGraphic(maxHeight.value, LocalConfiguration.current.fontScale)
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (compact) {
                FoniWiseNeonOutlinedButton(onClick = { showSurface = !showSurface }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (showSurface) tr(en, "Instrucțiuni și comenzi", "Instructions and controls")
                        else tr(en, "Arată suprafața de test", "Show test area"))
                }
                if (showSurface) {
                    surface(Modifier.weight(1f).fillMaxWidth())
                } else Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr(en, "Mod compact: citește instrucțiunile, apoi deschide suprafața de test. Revino aici pentru comenzi. Progresul încercării se păstrează.",
                        "Compact mode: read the instructions, then open the test area. Return here for controls. Progress in this attempt is retained."),
                        color = testNavy, style = MaterialTheme.typography.bodySmall)
                    before()
                    after()
                }
            } else {
                before()
                surface(Modifier.weight(1f).fillMaxWidth())
                after()
            }
        }
    }
}

@Composable
private fun TouchCheck(en: Boolean, onReading: (Int, TouchTraceSummary?) -> Unit) {
    var touched by remember { mutableStateOf(emptySet<Int>()) }
    // Publish from the same event that changes the grid, not a parent recomposition.
    val publish by rememberUpdatedState(onReading)
    var traceMode by remember { mutableStateOf(false) }
    var tracePoints by remember { mutableStateOf(emptyList<TouchTracePoint>()) }
    var traceSummary by remember { mutableStateOf<TouchTraceSummary?>(null) }
    var traceNotice by remember { mutableIntStateOf(0) } // 0 none, 1 active, 2 complete, 3 interrupted, 4 insufficient
    fun clearTrace() {
        tracePoints = emptyList()
        traceSummary = null
        traceNotice = 0
    }
    GraphicCheckLayout(en, before = {
        FoniWiseNeonOutlinedButton(onClick = {
            if (traceNotice == 1) { clearTrace(); publish(touched.size, null) }
            traceMode = !traceMode
        }, modifier = Modifier.fillMaxWidth()) {
            Text(if (traceMode) tr(en, "Revino la cele 48 de zone", "Return to the 48 areas")
                else tr(en, "Analizează glisarea", "Analyze drag"))
        }
        Text(if (traceMode) tr(en, "Deschide suprafața, glisează lent cu un deget fără să-l ridici, apoi ridică-l. Revino la Instrucțiuni și comenzi pentru rezultate. Repetă în altă direcție.",
            "Open the test area, drag slowly with one finger without lifting it, then lift. Return to Instructions and controls for results. Repeat in another direction.")
            else tr(en, "Atinge sau glisează peste fiecare pătrat.", "Tap or drag across each square."), color = testNavy)
        Text(tr(en, "Zone detectate: ", "Areas detected: ") + touched.size + " / 48",
            fontWeight = FontWeight.Bold, color = testGreen)
    }, surface = { modifier ->
        if (traceMode) {
            Canvas(modifier
                .background(testPale)
                .semantics { contentDescription = tr(en, "Suprafață pentru traseul unui deget", "Single-finger trace area") }
                .pointerInput(Unit) {
                    var active: PointerId? = null
                    try {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (active == null) {
                                    val down = pressed.singleOrNull()?.takeIf { !it.previousPressed && !it.isConsumed }
                                    if (down != null) {
                                        val point = touchTracePoint(down.position.x, down.position.y, size.width.toFloat(), size.height.toFloat(), down.uptimeMillis)
                                        if (point != null) {
                                            clearTrace()
                                            tracePoints = listOf(point)
                                            traceNotice = 1
                                            active = down.id
                                            publish(touched.size, null)
                                        }
                                    }
                                } else {
                                    val change = event.changes.firstOrNull { it.id == active }
                                    if (change == null || change.isConsumed || pressed.any { it.id != active } ||
                                        touchTracePoint(change.position.x, change.position.y, size.width.toFloat(), size.height.toFloat(), change.uptimeMillis) == null) {
                                        traceNotice = 3
                                        active = null
                                        traceSummary = null
                                        publish(touched.size, null)
                                    } else if (!change.pressed) {
                                        traceSummary = touchTraceSummary(tracePoints)
                                        traceNotice = if (traceSummary == null) 4 else 2
                                        publish(touched.size, traceSummary)
                                        active = null
                                    } else {
                                        val point = touchTracePoint(change.position.x, change.position.y, size.width.toFloat(), size.height.toFloat(), change.uptimeMillis)
                                        if (point != null) tracePoints = appendTouchTracePoint(tracePoints, point)
                                        if (tracePoints.size >= TOUCH_TRACE_MAX_POINTS) {
                                            traceNotice = 3
                                            active = null
                                            traceSummary = null
                                            publish(touched.size, null)
                                        }
                                    }
                                }
                                event.changes.forEach { if (it.pressed) it.consume() }
                            }
                        }
                    } finally {
                        if (traceNotice == 1) {
                            traceNotice = 3
                            traceSummary = null
                        }
                    }
                }) {
                fun pos(p: TouchTracePoint) = Offset(p.x * size.width, p.y * size.height)
                val gapColor = Color(0xFF9A4E00)
                for ((a, b) in tracePoints.zipWithNext()) {
                    if (touchTraceGap(a, b)) {
                        drawCircle(gapColor, 4.dp.toPx(), pos(a), style = Stroke(2.dp.toPx()))
                        drawCircle(gapColor, 4.dp.toPx(), pos(b), style = Stroke(2.dp.toPx()))
                    } else drawLine(testNavy, pos(a), pos(b), strokeWidth = 2.dp.toPx())
                }
                tracePoints.firstOrNull()?.let { drawCircle(testGreen, 4.dp.toPx(), pos(it)) }
                tracePoints.lastOrNull()?.let { drawCircle(testNavy, 3.dp.toPx(), pos(it)) }
                drawRect(testNavy, style = Stroke(1.dp.toPx()))
            }
        } else Canvas(modifier
            .semantics { contentDescription = tr(en, "Suprafață test tactil, 48 de zone", "Touch test area, 48 zones") }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val hits = event.changes.filter { it.pressed }.mapNotNull {
                            phoneTestCell(it.position.x, it.position.y, size.width.toFloat(), size.height.toFloat())
                        }
                        if (hits.isNotEmpty()) {
                            val next = touched + hits
                            if (next != touched) {
                                touched = next
                                publish(next.size, traceSummary)
                            }
                        }
                        event.changes.forEach { if (it.pressed) it.consume() }
                    }
                }
            }) {
            val w = size.width / TEST_COLUMNS
            val h = size.height / TEST_ROWS
            for (r in 0 until TEST_ROWS) for (c in 0 until TEST_COLUMNS) {
                val p = Offset(c * w, r * h)
                drawRect(if (r * TEST_COLUMNS + c in touched) testGreen else testPale, p, Size(w, h))
                drawRect(testNavy, p, Size(w, h), style = Stroke(width = 1.dp.toPx()))
            }
        }
    }, after = {
        if (traceMode) {
            Text(when (traceNotice) {
                1 -> tr(en, "Se urmărește glisarea…", "Tracking drag…")
                2 -> tr(en, "Traseu finalizat.", "Trace completed.")
                3 -> tr(en, "Traseu întrerupt; repetă cu un singur deget în interiorul zonei.", "Trace interrupted; retry with one finger inside the area.")
                4 -> tr(en, "Prea puține puncte; repetă prin glisare.", "Too few points; retry by dragging.")
                else -> tr(en, "Niciun traseu finalizat.", "No completed trace.")
            }, color = testNavy, style = MaterialTheme.typography.bodySmall)
            traceSummary?.let { Text(touchTraceText(en, it), color = testNavy, style = MaterialTheme.typography.bodySmall) }
            Text(tr(en, "Marcaje portocalii: peste 150 ms între poziții distincte sau salt peste 15% din diagonala coordonatelor normalizate. Praguri orientative: pauza degetului, viteza și Android pot produce marcaje; nu dovedesc defecte.",
                "Orange markers: over 150 ms between distinct positions or a jump over 15% of the normalized-coordinate diagonal. Indicative thresholds: finger pauses, speed and Android can cause markers; they do not prove faults."),
                color = testNavy, style = MaterialTheme.typography.bodySmall)
            Text(tr(en, "Se păstrează doar pozițiile distincte primite de aplicație. Liniile le unesc grafic, nu certifică punctele dintre ele. Verificarea celor 48 de zone rămâne separată.",
                "Only distinct positions received by the app are retained. Lines connect them visually, not certify the points between them. The 48-area check remains separate."),
                color = testNavy, style = MaterialTheme.typography.bodySmall)
        }
        if (!traceMode && touched.size == 48) Text(tr(en, "Toate cele 48 de zone au primit atingeri.", "All 48 areas received touch input."), color = testGreen)
        if (!traceMode) Text(tr(en, "Zonele neatinse nu înseamnă automat defect. Se verifică numai suprafața de test; TalkBack și gesturile sistemului pot intercepta atingerile.",
            "Untouched areas do not automatically mean a fault. Only the test area is checked; TalkBack and system gestures may intercept touches."),
            style = MaterialTheme.typography.bodySmall, color = testNavy)
        FoniWiseNeonOutlinedButton(onClick = { touched = emptySet(); clearTrace(); publish(0, null) }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Resetează zonele și traseul", "Reset areas and trace")) }
    }, forceCompact = traceMode)
}

@Composable
private fun DisplayCheck(en: Boolean, onCount: (Int) -> Unit) {
    val colors = listOf(Color.White, Color.Black, Color.Red, Color.Green, Color.Blue)
    val names = if (en) listOf("White", "Black", "Red", "Green", "Blue") else listOf("Alb", "Negru", "Roșu", "Verde", "Albastru")
    var index by remember { mutableIntStateOf(0) }
    var visited by remember { mutableStateOf(emptySet<Int>()) }
    val publishCount by rememberUpdatedState(onCount)
    GraphicCheckLayout(en, before = {
        Text(tr(en, "Privește suprafața colorată. Caută puncte, pete sau zone neuniforme. Schimbă culoarea manual.",
            "Look at the colored area for dots, spots or uneven patches. Change color manually."), color = testNavy)
    }, surface = { modifier ->
        var measured by remember { mutableStateOf(false) }
        Box(modifier.background(colors[index]).border(1.dp, testNavy)
            .onSizeChanged { measured = it.width > 0 && it.height > 0 }
            .semantics { contentDescription = names[index] })
        SideEffect {
            if (measured && index !in visited) {
                val next = visited + index
                visited = next
                publishCount(next.size)
            }
        }
    }, after = {
        Text(names[index] + " · " + (index + 1) + "/5", fontWeight = FontWeight.Bold, color = testNavy)
        if (LocalConfiguration.current.fontScale >= 1.3f || LocalConfiguration.current.screenWidthDp < 360) {
            FoniWiseNeonOutlinedButton(onClick = { index = (index + 4) % 5 }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Anterior", "Previous")) }
            FoniWiseNeonButton(onClick = { index = (index + 1) % 5 }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Următor", "Next")) }
        } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FoniWiseNeonOutlinedButton(onClick = { index = (index + 4) % 5 }, modifier = Modifier.weight(1f)) { Text(tr(en, "Anterior", "Previous")) }
            FoniWiseNeonButton(onClick = { index = (index + 1) % 5 }, modifier = Modifier.weight(1f)) { Text(tr(en, "Următor", "Next")) }
        }
        Text(tr(en, "Culori afișate: ", "Colors displayed: ") + visited.size + "/5", color = testNavy)
        Text(tr(en, "Verificare vizuală manuală; aplicația nu detectează automat pixelii defecți. Barele sistemului și comenzile nu fac parte din test.",
            "Manual visual check; the app does not automatically detect faulty pixels. System bars and controls are outside the test area."),
            style = MaterialTheme.typography.bodySmall)
    })
}

@Composable
private fun ManualResult(en: Boolean, positiveRo: String, positiveEn: String, negativeRo: String, negativeEn: String,
    result: Int, onResult: (Int) -> Unit) {
    Text(tr(en, "Ce ai observat?", "What did you observe?"), fontWeight = FontWeight.Bold, color = testNavy)
    listOf(tr(en, positiveRo, positiveEn), tr(en, negativeRo, negativeEn), tr(en, "Nu sunt sigur", "Not sure")).forEachIndexed { i, label ->
        FoniWiseNeonOutlinedButton(active = result == i, onClick = { onResult(i) }, modifier = Modifier.fillMaxWidth().semantics { selected = result == i }) {
            Text((if (result == i) "✓ " else "") + label)
        }
    }
    if (result >= 0) Text(tr(en, "Observația ta, nu un diagnostic automat.", "Your observation, not an automatic diagnosis."), style = MaterialTheme.typography.bodySmall)
}

internal fun sensorReadingText(en: Boolean, value: List<Float>, axes: Boolean): String {
    val locale = if (en) Locale.ENGLISH else Locale.forLanguageTag("ro-RO")
    return value.joinToString(" · ") { number ->
        if (number.isFinite()) String.format(locale, "%.2f", number) else tr(en, "indisponibil", "unavailable")
    }.let { formatted ->
        if (axes && value.size == 3) listOf("X", "Y", "Z").zip(value).joinToString(" · ") { (axis, number) ->
            axis + ": " + if (number.isFinite()) String.format(locale, "%.2f", number) else tr(en, "indisponibil", "unavailable")
        } else formatted
    }
}

internal const val PHONE_SENSOR_COUNT = 5
internal fun phoneSensorAxisCount(index: Int): Int = when (index) {
    0, 1, 4 -> 3
    2, 3 -> 1
    else -> 0
}
internal data class PhoneSensorSample(val timeNs: Long, val values: List<Float>)
// Keep only a bounded, recent history. Actual event timestamps drive the time axis.
internal fun appendPhoneSensorSample(previous: List<PhoneSensorSample>, sample: PhoneSensorSample, axes: Int, onChange: Boolean = false): List<PhoneSensorSample> {
    if (axes !in listOf(1, 3) || sample.timeNs <= 0L || sample.values.size != axes ||
        sample.values.any { !it.isFinite() }) return previous
    val last = previous.lastOrNull()
    if (last != null && (sample.timeNs <= last.timeNs || (!onChange && sample.timeNs - last.timeNs < 200_000_000L))) return previous
    return (previous.filter { sample.timeNs - it.timeNs <= 12_000_000_000L } + sample).takeLast(60)
}
internal fun phoneSensorMagnitude(values: List<Float>): Double? =
    values.takeIf { it.size == 3 && it.all(Float::isFinite) }?.let {
        kotlin.math.sqrt(it.sumOf { v -> v.toDouble() * v.toDouble() })
    }

// Indicative changes from the first valid reading, not calibrated response thresholds.
internal fun sensorReactionObserved(index: Int, first: List<Float>, current: List<Float>): Boolean {
    val expected = phoneSensorAxisCount(index)
    if (expected == 0 || first.size != expected || current.size != expected ||
        first.any { !it.isFinite() } || current.any { !it.isFinite() }) return false
    val threshold = when (index) {
        0 -> 0.3f
        1 -> 0.1f
        2 -> 1f
        4 -> 2f
        else -> 0.1f
    }
    return first.indices.any { kotlin.math.abs(current[it].toDouble() - first[it].toDouble()) >= threshold.toDouble() }
}
internal fun sensorEvidenceSummary(en: Boolean, e: PhoneCheckEvidence): String {
    val names = if (en) listOf("Accelerometer", "Gyroscope", "Light", "Proximity", "Magnetometer")
        else listOf("Accelerometru", "Giroscop", "Lumină", "Proximitate", "Magnetometru")
    val reactions = Integer.bitCount(e.sensorReactionMask and e.sensorReadingMask and e.sensorAvailableMask and ((1 shl PHONE_SENSOR_COUNT) - 1))
    return tr(en, "Senzori disponibili: ", "Available sensors: ") + e.available + "/" + PHONE_SENSOR_COUNT + ". " +
        tr(en, "Citiri primite: ", "Readings received: ") + e.count + "/" + e.available + ". " +
        tr(en, "Variație detectată: ", "Change detected: ") + reactions + "/" + e.count + ". " +
        tr(en, "Neraportați de Android: ", "Not reported by Android: ") + (PHONE_SENSOR_COUNT - e.available) + ".\n" +
        names.mapIndexed { i, name ->
            val bit = 1 shl i
            name + ": " + when {
                e.sensorAvailableMask and bit == 0 -> tr(en, "neraportat de Android", "not reported by Android")
                e.sensorReadingMask and bit == 0 -> tr(en, "fără citire primită", "no reading received")
                e.sensorReactionMask and bit != 0 -> tr(en, "citire primită; variație detectată", "reading received; change detected")
                else -> tr(en, "citire primită; reacție neconfirmată", "reading received; response not confirmed")
            }
        }.joinToString("\n") + "\n" +
        tr(en, "Starea generală se bazează pe primirea citirilor, nu pe confirmarea reacției sau a preciziei. O valoare constantă nu dovedește o defecțiune.",
            "The overall status is based on receiving readings, not confirming response or accuracy. A constant value does not prove a fault.")
}

@Composable
private fun PhoneSensorGraph(en: Boolean, samples: List<PhoneSensorSample>, axes: Int, unit: String) {
    if (samples.isEmpty()) {
        Text(tr(en, "Nu există încă puncte pentru grafic.", "No graph samples yet."), color = testNavy)
        return
    }
    val values = samples.flatMap { it.values }.map { it.toDouble() }
    val low = values.minOrNull() ?: return
    val high = values.maxOrNull() ?: return
    val span = (high - low).coerceAtLeast(0.1)
    val graphLow = low - (span - (high - low)) / 2.0
    val origin = samples.first().timeNs
    val elapsed = (samples.last().timeNs - origin) / 1e9
    val timeSpan = elapsed.coerceAtLeast(1.0)
    val colors = listOf(Color(0xFF087C26), Color(0xFF174E9B), Color(0xFF8A4700))
    val locale = if (en) Locale.US else Locale.forLanguageTag("ro-RO")
    fun fmt(v: Double) = String.format(locale, "%.2f", v)
    Text(tr(en, "Ultimele citiri · ", "Recent readings · ") + samples.size + " · " + fmt(elapsed) + " s", color = testNavy, fontWeight = FontWeight.Bold)
    Canvas(Modifier.fillMaxWidth().height(132.dp).background(Color.White).semantics {
        contentDescription = tr(en, "Grafic cu scară comună. Minim ", "Common-scale graph. Minimum ") +
            fmt(low) + " " + unit + tr(en, ", maxim ", ", maximum ") + fmt(high) + " " + unit
    }) {
        val pad = 8.dp.toPx()
        val w = (size.width - 2 * pad).coerceAtLeast(1f)
        val h = (size.height - 2 * pad).coerceAtLeast(1f)
        repeat(5) { i ->
            val y = pad + h * i / 4
            drawLine(Color(0xFFD4DED3), Offset(pad, y), Offset(pad+w, y), 1.dp.toPx())
        }
        fun point(sample: PhoneSensorSample, axis: Int): Offset {
            val x = ((sample.timeNs - origin) / 1e9 / timeSpan).toFloat().coerceIn(0f,1f)
            val y = ((sample.values[axis].toDouble() - graphLow) / span).toFloat().coerceIn(0f,1f)
            return Offset(pad + w*x, pad + h*(1f-y))
        }
        for (axis in 0 until axes) {
            samples.forEachIndexed { index, sample ->
                val xy = point(sample, axis)
                val previous = samples.getOrNull(index-1)
                if (previous != null && sample.timeNs - previous.timeNs <= 1_000_000_000L)
                    drawLine(colors[axis], point(previous, axis), xy, 2.dp.toPx())
                drawCircle(colors[axis], 2.dp.toPx(), xy)
            }
        }
    }
    for (axis in 0 until axes) {
        val series = samples.map { it.values[axis].toDouble() }
        val label = if (axes == 3) listOf("X","Y","Z")[axis] else tr(en, "Valoare", "Value")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(12.dp).background(colors[axis], CircleShape))
            Text(label + ": " + fmt(series.minOrNull()!!) + " … " + fmt(series.maxOrNull()!!) + " " + unit, color = testNavy)
        }
    }
    Text(tr(en, "Scară verticală comună, adaptată valorilor; timpul provine din evenimentele Android. Păstrăm maximum 60 puncte dintr-o fereastră de până la 12 s raportată la ultima citire. Pauzele de peste 1 s nu sunt unite prin linii. Pentru senzori cu evenimente la schimbare pot exista puține puncte; lipsa lor nu înseamnă defect.",
        "Common vertical scale adapted to readings; time comes from Android events. Up to 60 points in a window of up to 12 s relative to the latest reading. Gaps over 1 s are not joined. On-change sensors may have few points; missing points do not indicate a fault."), color = testNavy, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun SensorCheck(en: Boolean, onReading: (PhoneCheckEvidence) -> Unit) {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager }
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    val types = listOf(Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GYROSCOPE, Sensor.TYPE_LIGHT, Sensor.TYPE_PROXIMITY, Sensor.TYPE_MAGNETIC_FIELD)
    val names = if (en) listOf("Accelerometer (m/s²)", "Gyroscope (rad/s)", "Light (lx)", "Proximity (cm)", "Magnetometer (µT)")
        else listOf("Accelerometru (m/s²)", "Giroscop (rad/s)", "Lumină (lx)", "Proximitate (cm)", "Magnetometru (µT)")
    val explanations = if (en) listOf(
        "m/s² means metres per second squared: acceleration along three device axes (X, Y, Z). Gravity contributes even when the phone is still.",
        "rad/s means radians per second: how fast the phone rotates around each device axis. One full turn is about 6.28 radians.",
        "lx means lux: illuminance at the sensor. A higher reading generally means more light reaches it.",
        "cm means centimetres: proximity reported by Android. Some sensors report only near/far values, not an exact distance.",
        "µT means microtesla: magnetic field components on the X, Y and Z device axes. Their combined magnitude describes the local magnetic field, including nearby interference."
    ) else listOf(
        "m/s² înseamnă metri pe secundă la pătrat: accelerația pe cele trei axe ale telefonului (X, Y, Z). Gravitația contribuie chiar dacă telefonul stă pe loc.",
        "rad/s înseamnă radiani pe secundă: cât de repede se rotește telefonul în jurul fiecărei axe. O rotație completă are aproximativ 6,28 radiani.",
        "lx înseamnă lux: iluminarea la senzor. O valoare mai mare înseamnă, în general, că mai multă lumină ajunge la senzor.",
        "cm înseamnă centimetri: proximitatea raportată de Android. Unii senzori indică doar aproape/departe, nu o distanță exactă.",
        "µT înseamnă microtesla: componentele câmpului magnetic pe axele X, Y și Z ale telefonului. Modulul lor descrie câmpul magnetic local, inclusiv interferențele din apropiere."
    )
    val instructions = if (en) listOf(
        "Tilt the phone gently in different directions. At least one of X, Y and Z should change.",
        "Rotate the phone slowly, then stop. Values should change during rotation and generally decrease when still.",
        "Move the phone between light and shade. A higher reading usually means more light; virtual light sensing may not expose a standard reading.",
        "Bring your palm near the upper front of the phone, then move it away. Near/far readings may change, for example from 5 to 0 and back. Some virtual proximity sensors respond differently, especially during calls.",
        "Turn the phone gently while holding it in the same location, away from metal and magnets. The axis values may change even if the combined magnitude stays similar. Do not bring a strong magnet near the phone."
    ) else listOf(
        "Înclină ușor telefonul în direcții diferite. Cel puțin una dintre valorile X, Y și Z ar trebui să se modifice.",
        "Rotește încet telefonul, apoi oprește-l. Valorile ar trebui să varieze în timpul rotirii și, în general, să scadă când telefonul stă pe loc.",
        "Mută telefonul de la lumină la umbră. O valoare mai mare înseamnă de obicei mai multă lumină; funcția virtuală de lumină poate să nu ofere o citire standard.",
        "Apropie palma de partea superioară a ecranului, apoi îndepărteaz-o. Valorile aproape/departe se pot schimba, de exemplu de la 5 la 0 și înapoi. Unii senzori virtuali răspund diferit, mai ales în timpul convorbirilor.",
        "Rotește ușor telefonul în același loc, departe de metal și magneți. Valorile axelor se pot schimba chiar dacă modulul rămâne asemănător. Nu apropia un magnet puternic de telefon."
    )
    val sensors = remember(manager) { types.map { manager?.getDefaultSensor(it) } }
    var active by remember { mutableStateOf(false) }
    var attempted by remember { mutableStateOf(false) }
    var readings by remember { mutableStateOf<Map<Int, List<Float>>>(emptyMap()) }
    var firstReadings by remember { mutableStateOf<Map<Int, List<Float>>>(emptyMap()) }
    var histories by remember { mutableStateOf<Map<Int, List<PhoneSensorSample>>>(emptyMap()) }
    var expandedGraph by remember { mutableIntStateOf(-1) }
    var reactionMask by remember { mutableIntStateOf(0) }
    var registered by remember { mutableStateOf(emptySet<Int>()) }
    val publishReading by rememberUpdatedState(onReading)
    val availableCount = sensors.count { it != null }
    val availableMask = sensors.indices.fold(0) { mask, i -> if (sensors[i] != null) mask or (1 shl i) else mask }
    fun currentSensorEvidence(): PhoneCheckEvidence {
        val readingMask = types.indices.fold(0) { mask, i -> if (types[i] in readings) mask or (1 shl i) else mask }
        return PhoneCheckEvidence(count = Integer.bitCount(readingMask), available = availableCount, attempted = attempted,
            sensorAvailableMask = availableMask, sensorReadingMask = readingMask, sensorReactionMask = reactionMask)
    }
    fun publishSensorCount() {
        publishReading(currentSensorEvidence())
    }
    DisposableEffect(active, manager, lifecycle) {
        var accepting = false
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (accepting && active && event.sensor.type in registered) {
                    val expected = phoneSensorAxisCount(types.indexOf(event.sensor.type))
                    val values = event.values.take(expected)
                    if (values.size == expected && values.all { it.isFinite() }) {
                        val type = event.sensor.type
                        val first = firstReadings[type]
                        val index = types.indexOf(type)
                        val bit = 1 shl index
                        val oldMask = reactionMask
                        if (first == null) firstReadings = firstReadings + (type to values)
                        else if (reactionMask and bit == 0 && sensorReactionObserved(index, first, values))
                            reactionMask = reactionMask or bit
                        val history = histories[type].orEmpty()
                        val next = appendPhoneSensorSample(history, PhoneSensorSample(event.timestamp, values), expected, onChange = index == 2 || index == 3)
                        if (next !== history) histories = histories + (type to next)
                        if (next !== history || index == 2 || index == 3 || first == null || reactionMask != oldMask) readings = readings + (type to values)
                        if (first == null || reactionMask != oldMask) publishSensorCount()
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        fun stop() {
            accepting = false
            manager?.unregisterListener(listener)
            registered = emptySet()
        }
        fun start() {
            if (active && !accepting && lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
                registered = sensors.filterNotNull().filter {
                    runCatching { manager?.registerListener(listener, it, 200_000) == true }.getOrDefault(false)
                }.map { it.type }.toSet()
                accepting = registered.isNotEmpty()
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> start()
                Lifecycle.Event.ON_PAUSE -> { stop(); active = false }
                else -> Unit
            }
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer); stop() }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr(en, "Pornește citirea. Mișcă ușor telefonul, schimbă lumina din jur sau apropie mâna de senzor. Observă dacă valorile se modifică.",
            "Start reading. Move the phone gently, change surrounding light or move a hand near the sensor. Observe whether readings change."))
        FoniWiseNeonButton(onClick = {
            if (!active) {
                readings = emptyMap(); firstReadings = emptyMap(); histories = emptyMap(); reactionMask = 0; attempted = true
                publishSensorCount()
            }
            active = !active
        },
            enabled = lifecycle != null, modifier = Modifier.fillMaxWidth()) {
            Text(if (active) tr(en, "Oprește citirea", "Stop reading") else tr(en, "Pornește citirea", "Start reading"))
        }
        if (attempted) {
            val summary = currentSensorEvidence()
            Text(tr(en, "Disponibili: ", "Available: ") + summary.available + "/" + PHONE_SENSOR_COUNT + " · " +
                tr(en, "Citiri: ", "Readings: ") + summary.count + "/" + summary.available + " · " +
                tr(en, "Neraportați: ", "Not reported: ") + (PHONE_SENSOR_COUNT - summary.available),
                color = testNavy, fontWeight = FontWeight.Bold)
            Text(tr(en, "Variație detectată: ", "Change detected: ") + Integer.bitCount(reactionMask) + "/" + summary.count,
                color = testNavy, fontWeight = FontWeight.Bold)
        }
        types.forEachIndexed { i, type ->
            Surface(color = testPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(names[i], color = testNavy, fontWeight = FontWeight.Bold)
                    val value = readings[type]
                    Text(when {
                        sensors[i] == null -> tr(en, "Neraportat de Android", "Not reported by Android")
                        !active && value != null -> tr(en, "Ultima citire: ", "Last reading: ") + sensorReadingText(en, value, phoneSensorAxisCount(i) == 3)
                        !active -> tr(en, "Citire oprită", "Reading stopped")
                        type !in registered -> tr(en, "Citire indisponibilă", "Reading unavailable")
                        value == null -> tr(en, "Se așteaptă valori", "Waiting for readings")
                        else -> sensorReadingText(en, value, phoneSensorAxisCount(i) == 3)
                    }, color = testNavy)
                    Text(explanations[i], color = testNavy, style = MaterialTheme.typography.bodySmall)
                    if (sensors[i] != null) {
                        Text(tr(en, "Cum verifici?", "How to check?"), color = testNavy, fontWeight = FontWeight.Bold)
                        Text(instructions[i], color = testNavy, style = MaterialTheme.typography.bodyMedium)
                        if (i == 4 && value != null) phoneSensorMagnitude(value)?.let { magnitude ->
                            Text(tr(en, "Modulul câmpului: ", "Field magnitude: ") + String.format(if (en) Locale.US else Locale.forLanguageTag("ro-RO"), "%.2f µT", magnitude), color = testNavy)
                        }
                        if (value != null) {
                            val changed = reactionMask and (1 shl i) != 0
                            Text(tr(en, "Citire primită", "Reading received"), color = testGreen, fontWeight = FontWeight.Bold)
                            Text(if (changed) tr(en, "Variație detectată", "Change detected")
                                else tr(en, "Reacție neconfirmată", "Response not confirmed"),
                                color = if (changed) testGreen else Color(0xFF795000), fontWeight = FontWeight.Bold)
                            FoniWiseNeonOutlinedButton(onClick = { expandedGraph = if (expandedGraph == i) -1 else i }, modifier = Modifier.fillMaxWidth()) {
                                Text(if (expandedGraph == i) tr(en, "Ascunde graficul", "Hide graph") else tr(en, "Vezi evoluția valorilor", "Show reading trend"))
                            }
                            if (expandedGraph == i) PhoneSensorGraph(en, histories[type].orEmpty(), phoneSensorAxisCount(i), listOf("m/s²", "rad/s", "lx", "cm", "µT")[i])
                        }
                    } else Text(tr(en, "Telefonul poate să nu includă acest senzor sau să utilizeze o funcție virtuală fără citire standard. Nu este un defect confirmat.",
                        "The phone may not include this sensor or may use a virtual feature without a standard reading. This is not a confirmed fault."),
                        color = testNavy, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Text(tr(en, "Variația este orientativă: comparăm cu prima citire, folosind praguri de 0,3 m/s², 0,1 rad/s, 1 lx, 0,1 cm și 2 µT. Mișcarea sau zgomotul citirilor pot influența rezultatul. O valoare constantă nu dovedește un defect. Starea din raport se bazează pe citirile primite.",
            "Change is indicative: we compare with the first reading using thresholds of 0.3 m/s², 0.1 rad/s, 1 lx, 0.1 cm and 2 µT. Motion or measurement noise may affect the result. A constant value does not prove a fault. Report status is based on readings received."), style = MaterialTheme.typography.bodySmall)
        Text(tr(en, "Citirea se oprește când părăsești pagina sau aplicația trece în fundal. Pentru o nouă citire, apasă din nou Pornește citirea. Sunt valori raportate de Android, nu o calibrare sau o evaluare a preciziei. Un senzor absent nu reprezintă automat o problemă.",
            "Reading stops when you leave the page or the app moves into the background. To read again, tap Start reading. These are Android-reported readings, not calibration or an accuracy assessment. An absent sensor does not automatically indicate a problem."), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun MultiTouchCheck(en: Boolean, onCount: (Int) -> Unit) {
    var points by remember { mutableStateOf(emptyList<Offset>()) }
    var maximum by remember { mutableIntStateOf(0) }
    val publishCount by rememberUpdatedState(onCount)
    GraphicCheckLayout(en, before = {
        Text(tr(en, "Atinge suprafața cu mai multe degete simultan.", "Touch the area with several fingers at once."))
        Text(tr(en, "Acum: ", "Now: ") + points.size + "  ·  " + tr(en, "Maxim observat: ", "Observed maximum: ") + maximum,
            color = testGreen, fontWeight = FontWeight.Bold)
    }, surface = { modifier ->
        DisposableEffect(Unit) { onDispose { points = emptyList() } }
        Canvas(modifier.background(testPale)
            .semantics { contentDescription = tr(en, "Suprafață pentru atingeri simultane", "Simultaneous touch test area") }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        points = event.changes.filter { it.pressed && it.position.x >= 0f && it.position.y >= 0f &&
                            it.position.x < size.width && it.position.y < size.height }.map { it.position }
                        val next = maxOf(maximum, points.size)
                        if (next != maximum) {
                            maximum = next
                            publishCount(next)
                        }
                        event.changes.forEach { if (it.pressed) it.consume() }
                    }
                }
            }) {
            points.forEachIndexed { i, point ->
                drawCircle(listOf(testGreen, testNavy, Color(0xFFB5F52C), Color(0xFF3569B5))[i % 4],
                    radius = 22.dp.toPx(), center = point)
                drawCircle(testNavy, radius = 22.dp.toPx(), center = point, style = Stroke(2.dp.toPx()))
            }
        }
    }, after = {
        FoniWiseNeonOutlinedButton(onClick = { maximum = points.size; publishCount(maximum) }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Resetează", "Reset")) }
        Text(tr(en, "Maximul observat nu este limita tehnică certificată. Gesturile sistemului și TalkBack pot influența rezultatul.",
            "The observed maximum is not a certified hardware limit. System gestures and TalkBack may affect the result."), style = MaterialTheme.typography.bodySmall)
    })
}


internal enum class PhoneThermalStatus { NONE, LIGHT, MODERATE, SEVERE, CRITICAL, EMERGENCY, SHUTDOWN }
internal fun classifyPhoneThermal(raw: Int?): PhoneThermalStatus? = when (raw) {
    PowerManager.THERMAL_STATUS_NONE -> PhoneThermalStatus.NONE
    PowerManager.THERMAL_STATUS_LIGHT -> PhoneThermalStatus.LIGHT
    PowerManager.THERMAL_STATUS_MODERATE -> PhoneThermalStatus.MODERATE
    PowerManager.THERMAL_STATUS_SEVERE -> PhoneThermalStatus.SEVERE
    PowerManager.THERMAL_STATUS_CRITICAL -> PhoneThermalStatus.CRITICAL
    PowerManager.THERMAL_STATUS_EMERGENCY -> PhoneThermalStatus.EMERGENCY
    PowerManager.THERMAL_STATUS_SHUTDOWN -> PhoneThermalStatus.SHUTDOWN
    else -> null
}
internal fun thermalNeedsStop(status: PhoneThermalStatus?): Boolean =
    status != null && status >= PhoneThermalStatus.SEVERE
internal fun phoneThermalLabel(en: Boolean, status: PhoneThermalStatus?): String = when (status) {
    null -> tr(en, "Indisponibilă", "Unavailable")
    PhoneThermalStatus.NONE -> tr(en, "Nicio limitare raportată", "No throttling reported")
    PhoneThermalStatus.LIGHT -> tr(en, "Limitare ușoară", "Light throttling")
    PhoneThermalStatus.MODERATE -> tr(en, "Limitare moderată", "Moderate throttling")
    PhoneThermalStatus.SEVERE -> tr(en, "Limitare severă", "Severe throttling")
    PhoneThermalStatus.CRITICAL -> tr(en, "Stare critică", "Critical")
    PhoneThermalStatus.EMERGENCY -> tr(en, "Stare de urgență", "Emergency")
    PhoneThermalStatus.SHUTDOWN -> tr(en, "Oprire termică", "Thermal shutdown")
}
private fun readPhoneThermal(context: Context): PhoneThermalStatus? {
    if (Build.VERSION.SDK_INT < 29) return null
    return runCatching {
        classifyPhoneThermal(context.getSystemService(PowerManager::class.java)?.currentThermalStatus)
    }.getOrNull()
}
internal data class BatteryCheckReading(
    val level: Int?,
    val temperatureC: Double?,
    val voltageV: Double?,
    val currentMa: Double?,
    val averageCurrentMa: Double?,
    val thermalStatus: PhoneThermalStatus? = null
) {
    val netWatts: Double? get() = if (voltageV != null && currentMa != null)
        voltageV * currentMa / 1000.0 else null
}
internal data class BatteryCheckSeries(
    val samples: Int,
    val currentSamples: Int,
    val minCurrentMa: Double?,
    val maxCurrentMa: Double?,
    val meanCurrentMa: Double?,
    val minTempC: Double?,
    val maxTempC: Double?,
    val powerSourceChanged: Boolean,
    val complete: Boolean,
    val thermalSamples: Int = 0,
    val worstThermalStatus: PhoneThermalStatus? = null,
    val stoppedForThermal: Boolean = false
)
internal fun batteryCheckReading(level: Int, scale: Int, temperatureTenths: Int, voltageMv: Int,
    currentUa: Int, averageUa: Int): BatteryCheckReading {
    fun current(raw: Int) = raw.takeUnless { it == Int.MIN_VALUE || it == Int.MAX_VALUE }?.div(1000.0)
    return BatteryCheckReading(
        if (scale > 0 && level in 0..scale) (level.toDouble() * 100 / scale).toInt() else null,
        temperatureTenths.takeIf { it in -1000..1500 }?.div(10.0),
        voltageMv.takeIf { it in 1..30000 }?.div(1000.0),
        current(currentUa), current(averageUa)
    )
}
internal fun batterySeriesSummary(readings: List<Pair<Int, BatteryCheckReading>>, complete: Boolean): BatteryCheckSeries {
    val currents = readings.mapNotNull { it.second.currentMa }
    val temperatures = readings.mapNotNull { it.second.temperatureC }
    val thermal = readings.mapNotNull { it.second.thermalStatus }
    val stoppedForThermal = thermalNeedsStop(thermal.maxOrNull())
    return BatteryCheckSeries(readings.size, currents.size, currents.minOrNull(), currents.maxOrNull(),
        currents.takeIf { it.isNotEmpty() }?.average(), temperatures.minOrNull(), temperatures.maxOrNull(),
        readings.map { it.first }.filter { it >= 0 }.distinct().size > 1, complete && readings.size == 30 && !stoppedForThermal,
        thermal.size, thermal.maxOrNull(), stoppedForThermal)
}
private fun batteryNumber(en: Boolean, value: Double?, unit: String, digits: Int = 1): String =
    value?.takeIf { it.isFinite() }?.let { String.format(if (en) Locale.US else Locale.forLanguageTag("ro-RO"), "%.${digits}f", it) + " " + unit }
        ?: tr(en, "Indisponibil", "Unavailable")
internal fun batteryCheckSummary(en: Boolean, e: PhoneCheckEvidence): String {
    val reading = e.batteryReading ?: return ""
    val series = e.batterySeries
    return "\n" + tr(en, "Nivel baterie: ", "Battery level: ") + (reading.level?.let { "$it%" } ?: tr(en, "Indisponibil", "Unavailable")) +
        "\n" + tr(en, "Temperatură baterie: ", "Battery temperature: ") + batteryNumber(en, reading.temperatureC, "°C") +
        "\n" + tr(en, "Stare termică Android: ", "Android thermal status: ") + phoneThermalLabel(en, reading.thermalStatus) +
        "\n" + tr(en, "Tensiune baterie: ", "Battery voltage: ") + batteryNumber(en, reading.voltageV, "V", 2) +
        "\n" + tr(en, "Curent net instantaneu: ", "Instantaneous net current: ") + batteryNumber(en, reading.currentMa, "mA") +
        "\n" + tr(en, "Curent mediu raportat de Android: ", "Android-reported average current: ") + batteryNumber(en, reading.averageCurrentMa, "mA") +
        "\n" + tr(en, "Putere netă estimată la baterie: ", "Estimated net battery power: ") + batteryNumber(en, reading.netWatts, "W", 2) +
        (series?.let {
            "\n" + tr(en, "Serie: ", "Series: ") + it.samples + "/30 · " +
                (if (it.complete) tr(en, "finalizată", "completed") else tr(en, "parțială", "partial")) +
                "\n" + tr(en, "Citiri de curent: ", "Current readings: ") + it.currentSamples +
                "\n" + tr(en, "Curent mediu al seriei: ", "Series mean current: ") + batteryNumber(en, it.meanCurrentMa, "mA") +
                "\n" + tr(en, "Interval curent: ", "Current range: ") + batteryNumber(en, it.minCurrentMa, "mA") + " … " + batteryNumber(en, it.maxCurrentMa, "mA") +
                "\n" + tr(en, "Interval temperatură: ", "Temperature range: ") + batteryNumber(en, it.minTempC, "°C") + " … " + batteryNumber(en, it.maxTempC, "°C") +
                "\n" + tr(en, "Citiri stare termică: ", "Thermal status readings: ") + it.thermalSamples + "/" + it.samples +
                "\n" + tr(en, "Cea mai ridicată limitare raportată: ", "Highest reported throttling: ") + phoneThermalLabel(en, it.worstThermalStatus) +
                (if (it.stoppedForThermal) "\n" + tr(en, "Monitorizare oprită din cauza stării termice raportate.", "Monitoring stopped due to reported thermal status.") else "") +
                (if (it.powerSourceChanged) "\n" + tr(en, "Sursa de alimentare s-a schimbat în timpul seriei; nu compara direct media cu o serie stabilă.", "Power source changed during the series; do not directly compare its mean with a stable series.") else "")
        } ?: "")
}
internal fun readBatteryCheck(context: Context): PhoneCheckEvidence {
    val intent = runCatching { context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
    val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
    val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val manager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    fun property(id: Int) = runCatching { manager?.getIntProperty(id) ?: Int.MIN_VALUE }.getOrDefault(Int.MIN_VALUE)
    val reading = batteryCheckReading(
        intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1,
        intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1,
        intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE,
        intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1,
        property(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW),
        property(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)
    )
    return PhoneCheckEvidence(attempted = true, chargeState = classifyPhoneCharge(plugged, status),
        powerSource = plugged, batteryReading = reading.copy(thermalStatus = readPhoneThermal(context)))
}

@Composable
private fun BatterySeriesGraph(en: Boolean, values: List<Double?>, title: String, unit: String) {
    val valid = values.filterNotNull()
    if (valid.isEmpty()) return
    val minValue = valid.minOrNull() ?: return
    val maxValue = valid.maxOrNull() ?: return
    val span = (maxValue - minValue).coerceAtLeast(1.0)
    val low = minValue - (span - (maxValue - minValue)) / 2.0
    Text(title, fontWeight = FontWeight.Bold, color = testNavy)
    Text(tr(en, "Maxim: ", "Maximum: ") + batteryNumber(en, maxValue, unit), color = testNavy)
    Canvas(Modifier.fillMaxWidth().height(104.dp).background(Color(0xFFF3FBF2))
        .semantics { contentDescription = title + ". " +
            tr(en, "Minim: ", "Minimum: ") + batteryNumber(en, minValue, unit) + ". " +
            tr(en, "Maxim: ", "Maximum: ") + batteryNumber(en, maxValue, unit) }) {
        val pad = 7.dp.toPx()
        val w = (size.width - 2 * pad).coerceAtLeast(1f)
        val h = (size.height - 2 * pad).coerceAtLeast(1f)
        for (i in 0..4) {
            val y = pad + h * i / 4
            drawLine(Color(0xFFD4DED3), Offset(pad, y), Offset(pad + w, y), 1.dp.toPx())
        }
        fun point(i: Int, value: Double) = Offset(pad + w * i / 29f,
            pad + h * (1.0 - (value - low) / span).toFloat().coerceIn(0f, 1f))
        values.forEachIndexed { index, value ->
            if (value != null) {
                val p = point(index, value)
                val previous = values.getOrNull(index - 1)
                if (previous != null) drawLine(testGreen, point(index - 1, previous), p, 2.dp.toPx())
                drawCircle(testGreen, 2.dp.toPx(), p)
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("0 s", style = MaterialTheme.typography.bodySmall)
        Text("58 s", style = MaterialTheme.typography.bodySmall)
    }
    Text(tr(en, "Minim: ", "Minimum: ") + batteryNumber(en, minValue, unit), color = testNavy)
    Text(tr(en, "Scară adaptată seriei; punctele lipsă nu sunt interpolate.", "Scale adapts to the series; missing points are not interpolated."), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun ChargingCheck(en: Boolean, evidence: PhoneCheckEvidence, onAutonomy: () -> Unit, onEvidence: (PhoneCheckEvidence) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    val publish by rememberUpdatedState(onEvidence)
    var running by remember { mutableStateOf(false) }
    var samples by remember { mutableStateOf<List<Pair<Int, BatteryCheckReading>>>(emptyList()) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) running = false
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    LaunchedEffect(running) {
        if (running) {
            for (i in 0 until 30) {
                if (!running || lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != true) break
                val fresh = readBatteryCheck(context)
                val reading = fresh.batteryReading ?: break
                samples = samples + (fresh.powerSource to reading)
                publish(fresh.copy(batterySeries = batterySeriesSummary(samples, samples.size == 30)))
                if (thermalNeedsStop(reading.thermalStatus)) break
                if (i < 29) delay(2000)
            }
            running = false
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr(en, "Poți citi bateria fără încărcător. Pentru a verifica încărcarea, conectează un încărcător compatibil și așteaptă să apară starea de încărcare.",
            "You can read battery data without a charger. To check charging, connect a compatible charger and wait for the charging state."))
        FoniWiseNeonButton(onClick = { samples = emptyList(); publish(readBatteryCheck(context)) }, enabled = !running,
            modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Citește starea", "Read status")) }
        FoniWiseNeonOutlinedButton(onClick = {
            if (running) running = false else if (lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
                samples = emptyList()
                publish(PhoneCheckEvidence(attempted = true))
                running = true
            }
        }, enabled = lifecycle != null, modifier = Modifier.fillMaxWidth()) {
            Text(if (running) tr(en, "Oprește monitorizarea", "Stop monitoring") else tr(en, "Monitorizează aproximativ 1 minut", "Monitor for about 1 minute"))
        }
        if (running) {
            LinearProgressIndicator(progress = { samples.size / 30f }, modifier = Modifier.fillMaxWidth())
            Text(tr(en, "Citiri programate: ", "Scheduled readings: ") + samples.size + "/30")
        }
        if (evidence.attempted) {
            Surface(color = testPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(chargeLabel(en, evidence.chargeState), color = testNavy, fontWeight = FontWeight.Bold)
                    Text(powerLabel(en, evidence.powerSource), color = testNavy)
                    Text(batteryCheckSummary(en, evidence).trim(), color = testNavy)
                    Text(tr(en, "Curentul pozitiv indică flux net către baterie, iar cel negativ indică descărcare. Zero poate fi o citire reală. Valori indisponibile nu înseamnă defect.",
                        "Positive current indicates net flow into the battery, negative current indicates discharge. Zero can be a real reading. Unavailable values do not mean a fault."), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (evidence.batteryReading != null) {
            val thermal = evidence.batteryReading.thermalStatus
            val stopped = evidence.batterySeries?.stoppedForThermal == true
            Surface(color = if (thermalNeedsStop(thermal) || stopped) Color(0xFFFFF1D9) else testPale,
                shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr(en, "Analiză termică", "Thermal analysis"), fontWeight = FontWeight.Bold, color = testNavy)
                    Text(phoneThermalLabel(en, thermal), fontWeight = FontWeight.Bold, color = testNavy)
                    Text(when {
                        thermalNeedsStop(thermal) || stopped -> tr(en,
                            "Oprește utilizarea solicitantă și încărcarea dacă poți face acest lucru în siguranță. Lasă telefonul să se răcească natural; nu repeta măsurarea cât timp este fierbinte.",
                            "Stop demanding use and charging if safe to do so. Let the phone cool naturally; do not repeat measurement while it is hot.")
                        thermal == PhoneThermalStatus.LIGHT || thermal == PhoneThermalStatus.MODERATE -> tr(en,
                            "Android raportează limitări termice. Redu sarcina, evită soarele direct și verifică din nou după răcire.",
                            "Android reports thermal throttling. Reduce workload, avoid direct sunlight and check again after cooling.")
                        thermal == null -> tr(en,
                            "Starea termică nu este disponibilă. Poți urmări temperatura bateriei dacă este raportată.",
                            "Thermal status is unavailable. You can observe battery temperature if reported.")
                        else -> tr(en,
                            "Android nu raportează limitări acum. Unele modele pot să nu actualizeze corect această stare; nu dovedește că telefonul este rece.",
                            "Android reports no throttling now. Some models may not update this status correctly; this does not prove the phone is cool.")
                    }, color = testNavy)
                    Text(tr(en, "Temperatura bateriei nu este temperatura procesorului. Starea termică este o categorie de limitare raportată de sistem, nu o temperatură și nu un diagnostic. Dacă telefonul este foarte fierbinte, prezintă umflături, miros neobișnuit sau fum, oprește utilizarea și încărcarea dacă este sigur; solicită ajutor specializat.",
                        "Battery temperature is not CPU temperature. Thermal status is a system-reported throttling category, not a temperature or diagnosis. If the phone is very hot, swollen, has an unusual smell or emits smoke, stop use and charging if safe; seek professional help."), style = MaterialTheme.typography.bodySmall, color = testNavy)
                    Text(tr(en, "Nu efectuăm teste de stres. Starea sistemului este citită pe Android 10 sau mai nou, dacă este disponibilă.", "No stress test is performed. System status is read on Android 10 or later where available."), style = MaterialTheme.typography.bodySmall, color = testNavy)
                }
            }
        }
        FoniWiseNeonOutlinedButton(onClick = onAutonomy, enabled = !running && !thermalNeedsStop(evidence.batteryReading?.thermalStatus), modifier = Modifier.fillMaxWidth()) {
            Text(tr(en, "Asistent autonomie: compară înainte și după", "Battery life assistant: compare before and after"))
        }
        Text(tr(en, "Asistentul efectuează două măsurători separate. Înregistrează mai întâi rezultatul în raport dacă dorești să păstrezi citirea curentă.", "The assistant performs two separate measurements. Record the current result first if you want to retain it in the check report."), style = MaterialTheme.typography.bodySmall)
        BatterySeriesGraph(en, samples.map { it.second.currentMa }, tr(en, "Evoluția curentului net", "Net current trend"), "mA")
        BatterySeriesGraph(en, samples.map { it.second.temperatureC }, tr(en, "Evoluția temperaturii bateriei", "Battery temperature trend"), "°C")
        Text(tr(en, "Pentru comparații, folosește același nivel aproximativ al bateriei, temperatură și condiții de utilizare. Monitorizarea se oprește la ieșire sau în fundal. Nu încălzi intenționat telefonul.",
            "For comparisons, use approximately the same battery level, temperature and usage conditions. Monitoring stops on exit or in the background. Do not deliberately heat the phone."), color = testNavy)
        if (evidence.attempted && evidence.chargeState == PhoneChargeState.NOT_CHARGING) Text(recheckAdvice(en, 6), color = testNavy)
        Text(tr(en, "Puterea netă estimată este tensiunea bateriei înmulțită cu curentul net. Nu este puterea livrată de încărcător. Citirile pot fi întârziate sau limitate de telefon; media seriei nu certifică viteza încărcării, sănătatea bateriei sau portul. Raportul păstrează criteriul verificării încărcării.",
            "Estimated net battery power is battery voltage multiplied by net current. It is not charger output power. Readings may be delayed or limited by the phone; the series mean does not certify charging speed, battery health or the port. The report retains the charging check criterion."), style = MaterialTheme.typography.bodySmall)
    }
}

private data class WifiMeasurementPoint(val slot: Int, val label: String, val rssi: Int)

@Suppress("DEPRECATION")
private fun readWifiEvidence(context: Context): PhoneCheckEvidence {
    return runCatching {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (manager == null) return PhoneCheckEvidence(attempted = true)
        val network = manager.activeNetwork
        val caps = network?.let { manager.getNetworkCapabilities(it) }
        val state = classifyPhoneWifi(network != null, caps != null,
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
            caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
            caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) == true)
        // Never read SSID, BSSID, MAC, IP or request unredacted location-sensitive data.
        // On modern Android, only use the WifiInfo associated with the active network.
        val info = if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true &&
            !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) caps.transportInfo as? WifiInfo
            else (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager)?.connectionInfo
        } else null
        PhoneCheckEvidence(attempted = true, wifiState = state,
            wifiRssi = info?.rssi?.let(::wifiRssiOrNull),
            wifiLinkMbps = info?.linkSpeed?.let(::wifiLinkOrNull),
            wifiFrequencyMhz = info?.frequency?.let(::wifiFrequencyOrNull))
    }.getOrElse { PhoneCheckEvidence(attempted = true) }
}
private fun signalQualityLabel(en: Boolean, quality: WifiSignalQuality?): String = when (quality) {
    WifiSignalQuality.EXCELLENT -> tr(en, "Excelent", "Excellent")
    WifiSignalQuality.VERY_GOOD -> tr(en, "Foarte bun", "Very good")
    WifiSignalQuality.GOOD -> tr(en, "Bun", "Good")
    WifiSignalQuality.WEAK -> tr(en, "Slab", "Weak")
    WifiSignalQuality.VERY_WEAK -> tr(en, "Foarte slab", "Very weak")
    null -> tr(en, "Indisponibil", "Unavailable")
}
private fun signalBarCount(quality: WifiSignalQuality?) = when (quality) {
    WifiSignalQuality.EXCELLENT -> 5
    WifiSignalQuality.VERY_GOOD -> 4
    WifiSignalQuality.GOOD -> 3
    WifiSignalQuality.WEAK -> 2
    WifiSignalQuality.VERY_WEAK -> 1
    null -> 0
}
private fun signalColor(quality: WifiSignalQuality?) = when (quality) {
    WifiSignalQuality.EXCELLENT, WifiSignalQuality.VERY_GOOD, WifiSignalQuality.GOOD -> testGreen
    WifiSignalQuality.WEAK -> Color(0xFF795000)
    WifiSignalQuality.VERY_WEAK -> Color(0xFFA22F2F)
    null -> testNavy
}

@Composable
private fun WifiMetricCard(title: String, value: String, explanation: String) {
    Surface(color = Color(0xFFF3FBF2), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = testNavy)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = testNavy)
            Text(explanation, style = MaterialTheme.typography.bodyMedium, color = testNavy)
        }
    }
}

@Composable
private fun WifiCheck(en: Boolean, evidence: PhoneCheckEvidence, onEvidence: (PhoneCheckEvidence) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    var live by remember { mutableStateOf(false) }
    var points by remember { mutableStateOf(emptyList<WifiMeasurementPoint>()) }
    var pointName by remember { mutableStateOf("") }
    var selectedSlot by remember { mutableIntStateOf(0) }
    var stability by remember { mutableStateOf<WifiStabilitySummary?>(null) }
    var externalSpeed by remember { mutableStateOf<WifiExternalSpeed?>(null) }
    val currentEvidence by rememberUpdatedState(onEvidence)
    val unavailable = tr(en, "Indisponibil", "Unavailable")
    fun publish(base: PhoneCheckEvidence) {
        currentEvidence(base.copy(wifiPointCount = points.size,
            wifiCoverageMin = points.minOfOrNull { it.rssi },
            wifiCoverageMax = points.maxOfOrNull { it.rssi },
            wifiStability = stability, wifiExternalSpeed = externalSpeed))
    }
    fun read() { publish(readWifiEvidence(context)) }
    fun chooseSlot(slot: Int) {
        selectedSlot = slot
        pointName = points.firstOrNull { it.slot == slot }?.label ?: ""
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) live = false
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    LaunchedEffect(live) {
        if (live) {
            while (lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != false) {
                read()
                delay(2000)
            }
            live = false
        }
    }
    val quality = evidence.wifiRssi?.let(::wifiSignalQuality)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr(en, "Află cât de puternic este semnalul Wi-Fi și cum se schimbă în diferite locuri. Valorile sunt raportate de Android, nu simulate.",
            "See how strong your Wi-Fi signal is and how it changes between locations. Values are reported by Android, not simulated."), color = testNavy)
        FoniWiseNeonOutlinedButton(onClick = {
            live = false
            runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Deschide setările Wi-Fi", "Open Wi-Fi settings")) }
        FoniWiseNeonButton(onClick = { read() }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Citește starea", "Read status")) }
        FoniWiseNeonOutlinedButton(onClick = { live = !live }, modifier = Modifier.fillMaxWidth(), enabled = lifecycle != null) {
            Text(if (live) tr(en, "Oprește monitorizarea", "Stop monitoring") else tr(en, "Pornește monitorizarea", "Start monitoring"))
        }
        Text(if (live) tr(en, "Citire aproximativ la fiecare 2 secunde, doar pe această pagină.", "Reading about every 2 seconds, only on this page.")
            else tr(en, "Monitorizarea este oprită. Apasă Citește starea pentru o măsurătoare nouă.", "Monitoring is stopped. Tap Read status for a new reading."),
            style = MaterialTheme.typography.bodySmall)
        if (evidence.attempted) {
            Surface(color = testPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(wifiLabel(en, evidence.wifiState), color = testNavy, fontWeight = FontWeight.Bold)
                    Text(phoneStatusLabel(en, phoneCheckStatus(9, evidence)), color = testNavy)
                    Text(tr(en, "Internet validat înseamnă că Android a confirmat accesul la internet. Nu înseamnă că viteza a fost măsurată.",
                        "Validated internet means Android has confirmed internet access. It does not mean speed was measured."), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Surface(color = testPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr(en, "Puterea semnalului", "Signal strength"), fontWeight = FontWeight.Bold, color = testNavy)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.semantics { contentDescription = signalQualityLabel(en, quality) }) {
                        repeat(5) { bar ->
                            Box(Modifier.width(10.dp).height((12 + bar * 8).dp).background(
                                if (bar < signalBarCount(quality)) signalColor(quality) else Color(0xFFD4DED3),
                                RoundedCornerShape(3.dp)))
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(evidence.wifiRssi?.let { "$it dBm" } ?: unavailable, style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold, color = signalColor(quality))
                        Text(signalQualityLabel(en, quality), color = signalColor(quality), fontWeight = FontWeight.SemiBold)
                    }
                }
                Text(tr(en, "Ce înseamnă dBm?", "What does dBm mean?"), fontWeight = FontWeight.Bold, color = testNavy)
                Text(tr(en, "dBm este o unitate care arată puterea semnalului în raport cu 1 miliwatt. Valorile Wi-Fi sunt de obicei negative: −40 dBm este un semnal mai puternic decât −80 dBm. Cu cât valoarea este mai aproape de zero, cu atât semnalul este mai puternic.",
                    "dBm is a unit of power relative to 1 milliwatt. Wi-Fi values are usually negative: −40 dBm is stronger than −80 dBm. The closer the value is to zero, the stronger the signal."), color = testNavy)
                Text(tr(en, "Calificative orientative: de la excelent (≥ −50 dBm) la foarte slab (< −75 dBm). Ele nu certifică performanța telefonului. Pereții, distanța și interferențele contează.",
                    "Indicative ratings range from excellent (≥ −50 dBm) to very weak (< −75 dBm). They do not certify phone performance. Walls, distance and interference matter."), style = MaterialTheme.typography.bodySmall, color = testNavy)
            }
        }
        WifiMetricCard(tr(en, "Viteza legăturii Wi-Fi", "Wi-Fi link speed"),
            evidence.wifiLinkMbps?.let { "$it Mbps" } ?: unavailable,
            tr(en, "Mbps înseamnă megabiți pe secundă, adică milioane de biți transferabili într-o secundă. Este rata legăturii raportată de telefon, nu viteza reală de descărcare de pe internet.",
                "Mbps means megabits per second, or millions of bits transferable in a second. This is the link rate reported by the phone, not actual internet download speed."))
        WifiMetricCard(tr(en, "Frecvența conexiunii", "Connection frequency"),
            evidence.wifiFrequencyMhz?.let { "$it MHz" } ?: unavailable,
            tr(en, "MHz și GHz indică frecvența undelor radio. 1 GHz = 1000 MHz. În general, banda de 2,4 GHz trece mai bine prin obstacole; benzile de 5 și 6 GHz pot oferi capacitate mai mare, dar rezultatul depinde de echipamente și mediu.",
                "MHz and GHz indicate radio-wave frequency. 1 GHz = 1000 MHz. In general, 2.4 GHz penetrates obstacles better; 5 and 6 GHz bands may offer greater capacity, but results depend on equipment and surroundings."))
        WifiStabilityPanel(en, readLocal = { readWifiEvidence(context) }, onResult = { result ->
            stability = result
            read()
        })
        WifiExternalSpeedPanel(en, onResult = { result ->
            externalSpeed = result
            read()
        })
        Text(tr(en, "Compară acoperirea în locuri diferite", "Compare coverage in different locations"),
            fontWeight = FontWeight.Bold, color = testNavy, style = MaterialTheme.typography.titleMedium)
        Text(tr(en, "Rămâi conectat la aceeași rețea și alege un loc (de exemplu, lângă router sau în dormitor). Măsoară fiecare loc separat. FoniWise nu cunoaște distanța, planul locuinței sau identitatea punctului de acces.",
            "Stay connected to the same network and choose a location (for example, next to the router or in the bedroom). Measure each location separately. FoniWise does not know the distance, floor plan or access point identity."), color = testNavy)
        Text(tr(en, "Schemă de acoperire — 12 puncte poziționate de tine", "Coverage diagram — 12 points placed by you"),
            color = testNavy, fontWeight = FontWeight.Bold)
        Text(tr(en, "Alege o celulă care reprezintă locul în care te afli, numește-o și măsoară. Culorile arată numai citirile efectuate, nu zonele dintre puncte. Grila nu este un plan la scară și nu calculează distanța.",
            "Choose a cell representing your location, name it and measure. Colors show only measured points, not areas between them. The grid is not a scaled floor plan and does not calculate distance."), style = MaterialTheme.typography.bodyMedium)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = if (maxWidth >= 280.dp && LocalConfiguration.current.fontScale <= 1.3f) 3 else 1
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                (0 until 12).toList().chunked(columns).forEach { slots ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        slots.forEach { slot ->
                            val point = points.firstOrNull { it.slot == slot }
                            val q = point?.rssi?.let(::wifiSignalQuality)
                            val bg = when (q) {
                                WifiSignalQuality.EXCELLENT, WifiSignalQuality.VERY_GOOD, WifiSignalQuality.GOOD -> testPale
                                WifiSignalQuality.WEAK -> Color(0xFFF9E8D0)
                                WifiSignalQuality.VERY_WEAK -> Color(0xFFF2C2B9)
                                null -> Color(0xFFF3F4F3)
                            }
                            FoniWiseNeonSurface(active = selectedSlot == slot, onClick = { chooseSlot(slot) }, color = bg,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(if (selectedSlot == slot) 2.dp else 1.dp,
                                    if (selectedSlot == slot) testGreen else Color(0xFFD4DED3)),
                                modifier = Modifier.weight(1f).heightIn(min = 60.dp)) {
                                Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text((if (selectedSlot == slot) "✓ " else "") + tr(en, "Punct ", "Point ") + (slot + 1),
                                        fontWeight = FontWeight.Bold, color = testNavy, style = MaterialTheme.typography.bodySmall)
                                    Text(point?.let { "${it.rssi} dBm" } ?: tr(en, "Nemăsurat", "Unmeasured"),
                                        color = signalColor(q), style = MaterialTheme.typography.bodySmall)
                                    if (point != null) {
                                        Text(point.label, color = testNavy, style = MaterialTheme.typography.bodySmall)
                                        Text(signalQualityLabel(en, q), color = signalColor(q), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(tr(en, "Punct selectat: ", "Selected point: ") + (selectedSlot + 1), color = testNavy, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = pointName, onValueChange = { pointName = it.take(40) }, singleLine = true,
            label = { Text(tr(en, "Numele locului (ex. dormitor)", "Location label (e.g. bedroom)")) }, modifier = Modifier.fillMaxWidth())
        FoniWiseNeonOutlinedButton(onClick = {
            val fresh = readWifiEvidence(context)
            val rssi = fresh.wifiRssi
            if (rssi != null) {
                val point = WifiMeasurementPoint(selectedSlot, pointName.trim().ifBlank {
                    tr(en, "Punctul ", "Point ") + (selectedSlot + 1)
                }, rssi)
                points = (points.filter { it.slot != selectedSlot } + point).sortedBy { it.slot }
                pointName = point.label
            }
            publish(fresh)
        }, modifier = Modifier.fillMaxWidth()) {
            Text(tr(en, "Măsoară punctul selectat", "Measure selected point"))
        }
        if (evidence.attempted && evidence.wifiRssi == null) Text(tr(en, "Puterea semnalului nu este disponibilă; nu se adaugă o valoare inventată.",
            "Signal strength is unavailable; no invented reading is added."), style = MaterialTheme.typography.bodySmall)
        points.forEach { point ->
            val q = wifiSignalQuality(point.rssi)
            Surface(color = Color(0xFFF3FBF2), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(point.label, fontWeight = FontWeight.Bold, color = testNavy)
                        Text(signalQualityLabel(en, q), color = signalColor(q))
                    }
                    Text("${point.rssi} dBm", fontWeight = FontWeight.Bold, color = signalColor(q))
                }
            }
        }
        if (points.isNotEmpty()) {
            FoniWiseNeonOutlinedButton(onClick = {
                points = points.filter { it.slot != selectedSlot }
                pointName = ""
                publish(evidence)
            }, enabled = points.any { it.slot == selectedSlot }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Șterge punctul selectat", "Clear selected point")) }
            FoniWiseNeonOutlinedButton(onClick = {
                points = emptyList()
                pointName = ""
                selectedSlot = 0
                publish(evidence)
            }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Șterge măsurătorile locurilor", "Clear location readings")) }
        }
        Text(tr(en, "Măsurătorile locurilor rămân pe această pagină; raportul reține numărul punctelor, intervalul semnalului și ultima citire. Nu putem deduce raza exactă în metri din dBm. Pozițiile celulelor sunt alese de tine, nu detectate de telefon.",
            "Location readings remain on this page; the report retains point count, signal range and the last reading. Exact range in meters cannot be inferred from dBm. Cell positions are chosen by you, not detected by the phone."), style = MaterialTheme.typography.bodySmall)
        Text(recheckAdvice(en, 9), color = testNavy)
        Text(tr(en, "FoniWise nu efectuează direct trafic de test; testul vitezei din browser este separat, opțional și consumă trafic. Analizorul Wi-Fi nu scanează rețele, nu citește parole sau locație GPS și nu colectează SSID/BSSID. Unele versiuni Android sau VPN-uri pot limita datele disponibile.",
            "FoniWise does not directly generate test traffic; the browser speed test is separate, optional and uses data. The Wi-Fi analyzer does not scan networks, read passwords or GPS location, or collect SSID/BSSID. Some Android versions or VPNs may limit available data."), style = MaterialTheme.typography.bodySmall)
    }
}
