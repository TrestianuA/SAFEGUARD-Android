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
import android.view.KeyEvent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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

private val testGreen = Color(0xFF087C26)
private val testNavy = Color(0xFF064D2B)
private val testPale = Color(0xFFE7F8DB)
private const val TEST_COLUMNS = 6
private const val TEST_ROWS = 8
internal const val PHONE_CHECK_COUNT = 15

internal fun phoneTestCell(x: Float, y: Float, width: Float, height: Float): Int? {
    if (!x.isFinite() || !y.isFinite() || !width.isFinite() || !height.isFinite() ||
        width <= 0f || height <= 0f || x < 0f || y < 0f || x >= width || y >= height) return null
    val column = floor(x / width * TEST_COLUMNS).toInt().coerceIn(0, TEST_COLUMNS - 1)
    val row = floor(y / height * TEST_ROWS).toInt().coerceIn(0, TEST_ROWS - 1)
    return row * TEST_COLUMNS + column
}

private fun tr(en: Boolean, ro: String, english: String) = if (en) english else ro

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
internal fun volumeKeyMask(mask: Int, key: Int): Int = when (key) {
    KeyEvent.KEYCODE_VOLUME_UP -> mask or 1
    KeyEvent.KEYCODE_VOLUME_DOWN -> mask or 2
    else -> mask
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
    val volumeMask: Int = 0,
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
    val gpsState: PhoneGpsState? = null,
    val gpsAccuracy: Float? = null,
    val gpsSatellites: Int? = null,
    val gpsUsed: Int? = null,
    val gpsFirstFixMs: Long? = null,
    val gpsMockSeen: Boolean = false,
    val gpsStatusUnavailable: Boolean = false,
    val speakerGeneratorUnavailable: Boolean = false,
    val vibrationUnavailable: Boolean = false,
    val sensorAvailableMask: Int = 0,
    val sensorReadingMask: Int = 0,
    val sensorReactionMask: Int = 0
)
internal enum class PhoneCheckStatus { NOT_DONE, SKIPPED, INCOMPLETE, OBSERVED, REVIEW, UNAVAILABLE }

/** Recorded aggregate results only. Never holds an Activity, hardware resource or active evidence. */
internal class PhoneCheckSession {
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
    override fun onCleared() { session.reset(); super.onCleared() }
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
        2, 3 -> when {
            !e.attempted -> PhoneCheckStatus.NOT_DONE
            (test == 2 && e.speakerGeneratorUnavailable) || (test == 3 && e.vibrationUnavailable) -> PhoneCheckStatus.UNAVAILABLE
            !e.accepted || e.observation == 1 -> PhoneCheckStatus.REVIEW
            e.observation == 0 -> PhoneCheckStatus.OBSERVED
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
        7 -> when {
            !e.attempted -> PhoneCheckStatus.NOT_DONE
            e.available == 0 -> PhoneCheckStatus.UNAVAILABLE
            e.volumeMask and 3 == 3 -> PhoneCheckStatus.OBSERVED
            else -> PhoneCheckStatus.INCOMPLETE
        }
        8 -> when {
            !e.attempted -> PhoneCheckStatus.NOT_DONE
            e.available == 0 -> PhoneCheckStatus.UNAVAILABLE
            e.observation == 1 -> PhoneCheckStatus.REVIEW
            e.count == 2 && e.observation == 0 -> PhoneCheckStatus.OBSERVED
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
        12, 13 -> cameraCheckStatus(e)
        14 -> gpsCheckStatus(e)
        else -> PhoneCheckStatus.NOT_DONE
    }
}
internal val phoneReportPriority = listOf(PhoneCheckStatus.REVIEW, PhoneCheckStatus.INCOMPLETE,
    PhoneCheckStatus.NOT_DONE, PhoneCheckStatus.SKIPPED, PhoneCheckStatus.UNAVAILABLE, PhoneCheckStatus.OBSERVED)
internal fun phoneReportStatuses(results: List<PhoneCheckEvidence?>): List<PhoneCheckStatus> =
    (0 until PHONE_CHECK_COUNT).map { phoneCheckStatus(it, results.getOrNull(it)) }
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
        0 -> tr(en, "Zone cu atingeri detectate: ", "Areas with detected touches: ") + e.count + "/48"
        1 -> tr(en, "Culori afișate: ", "Colors displayed: ") + e.count + "/5. " +
            observation(tr(en, "Nu ai observat probleme vizuale.", "You observed no visual issues."),
                tr(en, "Ai observat o posibilă problemă.", "You observed a possible issue."))
        2, 3 -> if (!e.attempted) tr(en, "Nu ai pornit testul.", "You did not start the check.") else if (test == 2 && e.speakerGeneratorUnavailable)
            tr(en, "Generatorul audio nu a putut fi inițializat. Difuzorul nu a fost verificat.", "The audio generator could not be initialized. The speaker was not checked.") else if (test == 3 && e.vibrationUnavailable)
            tr(en, "Motorul de vibrații nu este disponibil pentru test.", "The vibration motor is unavailable for testing.") else
            (if (e.accepted) tr(en, "Comanda acceptată. ", "Command accepted. ")
                else tr(en, "Comanda neconfirmată. ", "Command not confirmed. ")) +
            (if (test == 2) observation(tr(en, "Ai auzit sunetul.", "You heard the tone."),
                tr(en, "Nu ai auzit sunetul.", "You did not hear the tone."))
            else observation(tr(en, "Ai simțit vibrația.", "You felt the vibration."),
                tr(en, "Nu ai simțit vibrația.", "You did not feel the vibration.")))
        4 -> if (!e.attempted) tr(en, "Citirea nu a fost pornită.", "Reading was not started.") else sensorEvidenceSummary(en, e)
        5 -> tr(en, "Maxim de atingeri simultane observat: ", "Observed maximum simultaneous touches: ") + e.count
        6 -> if (!e.attempted) tr(en, "Citirea nu a fost pornită.", "Reading was not started.") else
            chargeLabel(en, e.chargeState) + ". " + powerLabel(en, e.powerSource) + "."
        7 -> if (!e.attempted) tr(en, "Testul nu a fost pornit.", "The check was not started.") else
            tr(en, "Volum +: ", "Volume up: ") + (if (e.volumeMask and 1 != 0) tr(en, "detectat", "detected") else tr(en, "nedetectat", "not detected")) +
                " · " + tr(en, "Volum −: ", "Volume down: ") + (if (e.volumeMask and 2 != 0) tr(en, "detectat", "detected") else tr(en, "nedetectat", "not detected"))
        8 -> if (!e.attempted) tr(en, "Testul nu a fost pornit.", "The check was not started.") else if (e.available == 0)
            tr(en, "Android nu raportează bliț disponibil.", "Android does not report a flash.")
            else tr(en, "Etape confirmate de utilizator: ", "Steps confirmed by user: ") + e.count + "/2. " +
                observation(tr(en, "Ai confirmat aprinderea și stingerea.", "You confirmed switching on and off."),
                    tr(en, "Ai semnalat o posibilă problemă.", "You reported a possible issue."))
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
                tr(en, " Nu este o măsurătoare a nivelului sonor în cameră.", " Not a room sound-level measurement.")
        }
        12, 13 -> cameraEvidenceLabel(en, e)
        14 -> gpsEvidenceLabel(en, e)
        else -> ""
    }
}
private fun recheckAdvice(en: Boolean, test: Int) = when (test) {
    0 -> tr(en, "Atinge fiecare zonă separat. Folia, TalkBack și gesturile Android pot influența testul.",
        "Tap each area separately. A screen protector, TalkBack and Android gestures can affect the check.")
    1 -> tr(en, "Verifică toate cele cinci culori. Dacă o pată persistă după curățarea delicată a ecranului, solicită service.",
        "Inspect all five colors. If a spot persists after gently cleaning the screen, seek professional service.")
    2 -> tr(en, "Verifică volumul media și deconectează căștile ori dispozitivele audio Bluetooth.",
        "Check media volume and disconnect headphones or Bluetooth audio devices.")
    3 -> tr(en, "Verifică setările de vibrație din Android și repetă testul în condiții potrivite.",
        "Check Android vibration settings and repeat the check under suitable conditions.")
    4 -> tr(en, "Mișcă ușor telefonul, schimbă lumina sau apropie mâna de senzor. Unele modele nu includ toți senzorii.",
        "Move the phone gently, change the light or move a hand near the sensor. Some models lack certain sensors.")
    5 -> tr(en, "Încearcă două sau mai multe degete în interiorul zonei de test, fără gesturi de sistem.",
        "Try two or more fingers inside the test area, avoiding system gestures.")
    6 -> tr(en, "Încearcă un încărcător și un cablu compatibile, în stare bună. Protecțiile bateriei pot suspenda încărcarea; nu forța conectorul.",
        "Try a compatible charger and cable in good condition. Battery protections may pause charging; do not force the connector.")
    7 -> tr(en, "Apasă pe rând butoanele fizice + și −. Unele dispozitive sau servicii de accesibilitate pot intercepta evenimentele.",
        "Press the physical + and − buttons one at a time. Some devices or accessibility services may intercept events.")
    8 -> tr(en, "Închide camera și verifică nivelul bateriei și temperatura. Încearcă lanterna din Setări rapide; dacă problema persistă, solicită service.",
        "Close the camera and check battery level and temperature. Try the flashlight in Quick Settings; seek service if the issue persists.")
    9 -> tr(en, "Conectează-te manual la o rețea Wi-Fi cunoscută. Verifică dacă necesită autentificare și dacă alte dispozitive funcționează pe aceeași rețea. Un VPN poate influența citirea.",
        "Manually connect to a trusted Wi-Fi network. Check whether sign-in is required and whether other devices work on the same network. A VPN may affect the reading.")
    10 -> tr(en, "Verifică Bluetooth în Setări, conectează un accesoriu audio cunoscut și repetă. Alte profiluri, inclusiv unele accesorii LE Audio, pot să nu apară în acest test.",
        "Check Bluetooth in Settings, connect a known audio accessory and retry. Other profiles, including some LE Audio accessories, may not appear in this check.")
    11 -> tr(en, "Verifică permisiunea și comutatorul de microfon din Android, deconectează accesoriile audio și repetă într-un loc liniștit. Verifică și volumul media.",
        "Check Android microphone permission and privacy toggle, disconnect audio accessories and retry in a quiet place. Also check media volume.")
    12, 13 -> tr(en, "Verifică permisiunea camerei, lumina și curățenia lentilei. Închide alte aplicații care folosesc camera și repetă. O cameră cu focalizare fixă poate avea limite la distanță mică.",
        "Check camera permission, lighting and lens cleanliness. Close other apps using the camera and retry. Fixed-focus cameras may have limits at short distances.")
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
    2, 3 -> tr(en, "Comandă Android și confirmarea ta.", "Android command and your confirmation.")
    4 -> tr(en, "Valori primite de la senzorii disponibili.", "Readings from available sensors.")
    6 -> tr(en, "Starea alimentării și încărcării raportată de Android.", "Power and charging state reported by Android.")
    7 -> tr(en, "Evenimente de taste primite de aplicație.", "Key events received by the app.")
    8 -> tr(en, "Caracteristică raportată de Android și confirmarea ta manuală.", "Android-reported feature and your manual confirmation.")
    9 -> tr(en, "Citiri Android; valorile testului de viteză extern sunt introduse manual, dacă există.", "Android readings; external speed test values are entered manually, if present.")
    10 -> tr(en, "Starea adaptorului și profilurilor audio, plus confirmarea ta.", "Adapter and audio profile state, plus your confirmation.")
    11 -> tr(en, "Eșantioane audio locale, starea redării și observația ta.", "Local audio samples, playback state and your observation.")
    12, 13 -> tr(en, "Flux de previzualizare și observația ta vizuală.", "Preview stream and your visual observation.")
    14 -> tr(en, "Poziție nouă și valori estimate raportate de Android, fără coordonate în raport.", "New fix and estimated values reported by Android, without coordinates in the report.")
    else -> ""
}
private fun reportCheckLimit(en: Boolean, index: Int) = when (index) {
    0 -> tr(en, "Nu verifică fiecare punct fizic sau sensibilitatea ecranului.", "Does not check every physical point or screen sensitivity.")
    1 -> tr(en, "Nu verifică automat fiecare pixel, luminozitatea sau fidelitatea culorilor.", "Does not automatically check every pixel, brightness or color accuracy.")
    2 -> tr(en, "Nu măsoară calitatea audio, distorsiunile sau fiecare difuzor.", "Does not measure audio quality, distortion or every speaker.")
    3 -> tr(en, "Nu măsoară forța vibrației; setările Android pot influența răspunsul.", "Does not measure vibration strength; Android settings can affect the response.")
    4 -> tr(en, "Citirile nu confirmă calibrarea sau răspunsul corect al fiecărui senzor.", "Readings do not confirm calibration or correct response of each sensor.")
    5 -> tr(en, "Numărul observat nu certifică limita maximă a ecranului.", "The observed count does not certify the screen's maximum limit.")
    6 -> tr(en, "Nu măsoară puterea încărcării, sănătatea bateriei sau starea conectorului.", "Does not measure charging power, battery health or connector condition.")
    7 -> tr(en, "Evenimentele nu certifică originea fizică sau uzura butoanelor.", "Events do not certify physical origin or button wear.")
    8 -> tr(en, "Nu măsoară intensitatea luminii și nu detectează automat aprinderea.", "Does not measure light intensity or automatically detect switching on.")
    9 -> tr(en, "Nu măsoară nativ viteza internetului, pierderea pachetelor sau raza exactă în metri; citirile pot rata întreruperile.", "Does not natively measure internet speed, packet loss or exact range in meters; readings may miss interruptions.")
    10 -> tr(en, "Nu verifică toate profilurile, accesoriile, raza sau calitatea audio Bluetooth.", "Does not check every profile, accessory, range or Bluetooth audio quality.")
    11 -> tr(en, "Nu verifică separat toate microfoanele sau sensibilitatea calibrată.", "Does not check every microphone individually or calibrated sensitivity.")
    12, 13 -> tr(en, "Nu certifică focalizarea, rezoluția, stabilizarea sau toate lentilele.", "Does not certify focus, resolution, stabilization or all lenses.")
    14 -> tr(en, "Precizia este o estimare Android, nu eroarea reală măsurată; nu certifică navigația.", "Accuracy is an Android estimate, not measured actual error; it does not certify navigation.")
    else -> ""
}

@Composable
private fun PhoneCheckReport(en: Boolean, titles: List<String>, results: List<PhoneCheckEvidence?>,
    onRetest: (Int) -> Unit, onRestart: () -> Unit, onClose: () -> Unit) {
    val statuses = phoneReportStatuses(results)
    val next = phoneReportNext(statuses)
    var confirmRestart by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf<PhoneCheckStatus?>(null) }
    val order = phoneReportOrder(statuses).filter { selectedFilter == null || statuses[it] == selectedFilter }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr(en, "Rezumatul sesiunii", "Session summary"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = testNavy)
        Text(tr(en, "Raport orientativ, nu certificat de funcționare. Cele 15 verificări nu acoperă toate componentele sau defectele ascunse.",
            "Informational report, not a certificate of operation. The 15 checks do not cover every component or hidden fault."), color = testNavy)
        Surface(color = testPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tr(en, "Intrări înregistrate: ", "Recorded entries: ") + results.count { it != null } + "/" + PHONE_CHECK_COUNT,
                    fontWeight = FontWeight.Bold, color = testNavy)
                Text(tr(en, "Alege o stare pentru a vedea numai verificările respective.", "Select a status to see only those checks."), color = testNavy)
                FilterChip(selected = selectedFilter == null, onClick = { selectedFilter = null },
                    label = { Text(tr(en, "Toate verificările", "All checks") + " · " + PHONE_CHECK_COUNT) }, modifier = Modifier.fillMaxWidth())
                phoneReportPriority.forEach { status ->
                    val count = statuses.count { it == status }
                    FilterChip(selected = selectedFilter == status, onClick = { selectedFilter = if (selectedFilter == status) null else status },
                        label = { Text(phoneStatusLabel(en, status) + " · " + count) }, modifier = Modifier.fillMaxWidth(),
                        colors = FilterChipDefaults.filterChipColors(containerColor = Color.White, labelColor = testNavy,
                            selectedContainerColor = testGreen, selectedLabelColor = Color.White))
                    Text(reportStatusMeaning(en, status), style = MaterialTheme.typography.bodySmall, color = testNavy)
                }
            }
        }
        if (next != null) {
            Text(tr(en, "Următoarea verificare sugerată: ", "Suggested next check: ") + titles[next], fontWeight = FontWeight.Bold, color = testNavy)
            Button(onClick = { onRetest(next) }, modifier = Modifier.fillMaxWidth()) {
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
                    Text(evidenceText(en, index, results.getOrNull(index)), color = testNavy)
                    Text(tr(en, "Metoda de verificare: ", "Check method: ") + reportEvidenceSource(en, index), style = MaterialTheme.typography.bodySmall, color = testNavy)
                    Text(tr(en, "Limita verificării: ", "Check limitation: ") + reportCheckLimit(en, index), style = MaterialTheme.typography.bodySmall, color = testNavy)
                    if (status != PhoneCheckStatus.OBSERVED) {
                        Text(tr(en, "Ce poți verifica în continuare", "What to check next"), fontWeight = FontWeight.SemiBold, color = testNavy)
                        Text(recheckAdvice(en, index), color = testNavy)
                    }
                    OutlinedButton(onClick = { onRetest(index) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (status == PhoneCheckStatus.NOT_DONE || status == PhoneCheckStatus.SKIPPED)
                            tr(en, "Efectuează verificarea", "Perform check") else tr(en, "Repetă verificarea", "Repeat check"))
                    }
                }
            }
        }
        Text(tr(en, "Recomandări pentru verificarea telefonului", "Phone check recommendations"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = testNavy)
        Text(tr(en, "Repetă observațiile neclare în condiții potrivite și discută problemele persistente cu un service. Separat, consultă Verificarea confidențialității și ghidul Verificarea telefonului din Scanare de securitate. Raportul hardware nu verifică proprietatea, conturile, urmărirea, istoricul reparațiilor sau sănătatea bateriei. Dacă telefonul a avut un alt proprietar, verifică separat transferul autorizat și conturile anterioare.",
            "Repeat unclear observations under suitable conditions and discuss persistent issues with a repair professional. Separately, review Privacy review and the Phone check guide in Security scan. The hardware report does not verify ownership, accounts, monitoring, repair history or battery health. If the phone had a previous owner, review the authorized transfer and previous accounts separately."), color = testNavy)
        Text(tr(en, "Raportul rămâne doar în memoria sesiunii. Rezultatele înregistrate se păstrează la rotire dacă procesul rămâne activ; ieșirea confirmată din secțiune sau închiderea procesului le elimină. Nu este salvat, exportat sau transmis de FoniWise. Testul extern din browser are propriile reguli.",
            "The report stays only in session memory. Recorded results survive rotation if the process stays alive; confirmed exit from the section or process termination discards them. FoniWise does not save, export or transmit it. The external browser test has its own rules."), style = MaterialTheme.typography.bodySmall, color = testNavy)
        if (confirmRestart) {
            Text(tr(en, "O verificare nouă va șterge toate rezultatele sesiunii curente. Dorești să continui?", "A new check will clear all current session results. Do you want to continue?"), color = testNavy, fontWeight = FontWeight.Bold)
            Button(onClick = onRestart, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Șterge rezultatele și începe", "Clear results and start")) }
            OutlinedButton(onClick = { confirmRestart = false }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Păstrează raportul", "Keep report")) }
        } else Button(onClick = { confirmRestart = true }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Începe o verificare nouă", "Start a new check")) }
        TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Înapoi la teste", "Back to checks")) }
    }
}

@Composable
internal fun FoniWisePhoneTestsPage(english: Boolean, session: PhoneCheckSession, onBack: () -> Unit) {
    var test by remember { mutableIntStateOf(-1) }
    var guided by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf(phoneSessionHasRecordedResults(session.results)) }
    var started by remember { mutableStateOf(phoneSessionHasRecordedResults(session.results)) }
    var retesting by remember { mutableStateOf(false) }
    var reviewingDisplay by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    val results = session.results
    var evidence by remember { mutableStateOf(PhoneCheckEvidence()) }
    fun openTest(index: Int) {
        session.beginAttempt()
        evidence = PhoneCheckEvidence()
        reviewingDisplay = false
        attempt++
        test = index
        report = false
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
    val titles = if (english) listOf("Touchscreen", "Display", "Speaker", "Vibration", "Sensors", "Multitouch", "Charging", "Volume buttons", "Flashlight", "Wi-Fi analyzer", "Bluetooth", "Microphone", "Rear camera", "Front camera", "GPS")
        else listOf("Ecran tactil", "Afișaj", "Difuzor", "Vibrații", "Senzori", "Multitouch", "Încărcare", "Butoane de volum", "Lanternă", "Analizor Wi-Fi", "Bluetooth", "Microfon", "Camera din spate", "Camera frontală", "GPS")
    val descriptions = if (english) listOf(
        "Check which areas receive touch input.", "Look for unusual spots or pixels using solid colors.",
        "Listen to a short test tone.", "Check whether you feel a vibration lasting about 3 seconds.",
        "Observe readings reported by available sensors.", "Check how many simultaneous touches Android reports.",
        "Check whether Android detects power and reports charging.", "Check whether Android delivers volume key events.",
        "Check the flashlight using Android Quick Settings.", "Understand signal strength, link speed and coverage.",
        "Review Bluetooth state and a connected audio accessory.", "Record and play a short local audio sample.",
        "Inspect a live image from the default rear camera.", "Inspect a live image from the front camera.",
        "Check satellite reception and estimated positioning accuracy."
    ) else listOf(
        "Verifică zonele în care sunt detectate atingerile.", "Caută vizual pete sau pixeli neobișnuiți folosind culori uniforme.",
        "Ascultă un sunet scurt de test.", "Verifică dacă simți o vibrație de aproximativ 3 secunde.",
        "Observă valorile raportate de senzorii disponibili.", "Verifică numărul de atingeri simultane raportate de Android.",
        "Verifică dacă Android detectează alimentarea și raportează încărcarea.", "Verifică dacă Android transmite evenimentele butoanelor de volum.",
        "Verifică lanterna folosind Setările rapide Android.", "Înțelege puterea semnalului, viteza legăturii și acoperirea.",
        "Verifică starea Bluetooth și un accesoriu audio conectat.", "Înregistrează și redă local un sunet scurt.",
        "Verifică imaginea în direct a camerei implicite din spate.", "Verifică imaginea în direct a camerei frontale.",
        "Verifică recepția sateliților și precizia estimată a localizării."
    )
    val back: () -> Unit = {
        when {
            reviewingDisplay -> openTest(1)
            test >= 0 && guided -> { session.endAttempt(); test = -1; guided = false; retesting = false; report = true }
            test >= 0 -> { session.endAttempt(); test = -1 }
            report -> report = false
            phoneSessionHasRecordedResults(results) -> confirmExit = true
            else -> { session.reset(); onBack() }
        }
    }
    BackHandler(onBack = back)
    if (confirmExit) AlertDialog(
        onDismissRequest = { confirmExit = false },
        title = { Text(tr(english, "Părăsești verificarea?", "Leave the check?")) },
        text = { Text(tr(english, "Ai rezultate înregistrate în această sesiune. Dacă ieși din secțiune, raportul se pierde. Nu este salvat în fișiere sau transmis.",
            "You have recorded results in this session. Leaving this section discards the report. It is not saved to files or transmitted.")) },
        confirmButton = { TextButton(onClick = { confirmExit = false; session.reset(); onBack() }) {
            Text(tr(english, "Ieși și pierde raportul", "Leave and discard report"))
        } },
        dismissButton = { TextButton(onClick = { confirmExit = false }) {
            Text(tr(english, "Păstrează raportul", "Keep report"))
        } }
    )
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)) {
    val compact = maxHeight < 520.dp || LocalConfiguration.current.fontScale >= 1.3f
    val footerLimit = maxHeight * 0.30f
    Column(Modifier.fillMaxSize()) {
        Surface(color = testNavy, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = back) {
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
                onRestart = { startGuided() }, onClose = { report = false })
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
                    } else when (test) {
                        0 -> TouchCheck(english) { evidence = evidence.copy(count = it) }
                        1 -> DisplayCheck(english) { evidence = evidence.copy(count = it) }
                        2 -> SpeakerCheck(english, evidence) { evidence = it }
                        3 -> VibrationCheck(english, evidence) { evidence = it }
                        4 -> SensorCheck(english) { evidence = it }
                        5 -> MultiTouchCheck(english) { evidence = evidence.copy(count = it) }
                        6 -> ChargingCheck(english, evidence) { evidence = it }
                        7 -> VolumeButtonsCheck(english, evidence) { evidence = it }
                        8 -> FlashlightCheck(english, evidence) { evidence = it }
                        9 -> WifiCheck(english, evidence) { evidence = it }
                        10 -> BluetoothPhoneCheck(english, evidence) { evidence = it }
                        11 -> MicrophonePhoneCheck(english, evidence) { evidence = it }
                        12, 13 -> CameraPhoneCheck(english, front = test == 13, evidence = evidence) { evidence = it }
                        14 -> GpsPhoneCheck(english, evidence) { evidence = it }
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
                    Button(onClick = {
                        if (test == 1 && !reviewingDisplay) reviewingDisplay = true
                        else finish(evidence)
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (test == 1 && !reviewingDisplay) tr(english, "Notează observația", "Record observation")
                            else if (!guided) tr(english, "Înregistrează în raport", "Record in report")
                            else if (retesting || test == results.lastIndex) tr(english, "Înregistrează și vezi raportul", "Record and view report")
                            else tr(english, "Înregistrează și continuă", "Record and continue"))
                    }
                    if (guided && retesting) TextButton(onClick = {
                        session.endAttempt(); test = -1; guided = false; retesting = false; reviewingDisplay = false; report = true
                    }, modifier = Modifier.fillMaxWidth()) { Text(tr(english, "Renunță la această încercare", "Cancel this attempt")) }
                    else if (guided) TextButton(onClick = { finish(PhoneCheckEvidence(skipped = true)) },
                        modifier = Modifier.fillMaxWidth()) { Text(tr(english, "Sari peste test", "Skip check")) }
                }
            }
        } else {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr(english, "Alege o componentă și urmează instrucțiunile. Testele sunt orientative, nu un diagnostic de service.",
                    "Choose a component and follow the instructions. These checks are informational, not a professional diagnosis."), color = testNavy)
                Card(onClick = { if (started) report = true else startGuided() }, modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = testPale)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (started) tr(english, "Continuă verificarea telefonului", "Continue phone check")
                            else tr(english, "Verificare completă a telefonului", "Complete phone check"), fontWeight = FontWeight.Bold, color = testNavy)
                        Text(if (started) tr(english, "Deschide raportul și alege verificarea următoare. Rezultatele curente sunt păstrate.", "Open the report and choose the next check. Current results are retained.")
                            else tr(english, "Parcurge cele 15 teste, pas cu pas, apoi consultă raportul.", "Go through all 15 checks step by step, then review the report."), color = testNavy)
                    }
                }
                 Text(tr(english, "Teste individuale", "Individual checks"), fontWeight = FontWeight.Bold, color = testNavy)
                Text(tr(english, "Poți înregistra rezultatul unui test individual în raport. O nouă înregistrare înlocuiește rezultatul anterior al aceleiași componente.",
                    "You can record an individual check in the report. A new entry replaces the earlier result for the same component."), color = testNavy, style = MaterialTheme.typography.bodySmall)
                if (phoneSessionHasRecordedResults(results)) Text(tr(english, "Raportul rămâne în această sesiune. Rezultatele înregistrate se păstrează la rotire dacă procesul rămâne activ. Ieșirea din secțiune cere confirmare; închiderea procesului poate pierde datele.",
                    "The report stays in this session. Recorded results survive rotation if the process stays alive. Leaving this section requires confirmation; process termination may discard the data."), style = MaterialTheme.typography.bodySmall, color = testNavy)
                titles.forEachIndexed { index, title ->
                    Card(onClick = { guided = false; retesting = false; openTest(index) }, modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = testPale)) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(44.dp).background(testGreen, CircleShape), contentAlignment = Alignment.Center) {
                                Icon(if (index == 0 || index == 1 || index == 5) Icons.Filled.Smartphone else Icons.Filled.Checklist,
                                    contentDescription = null, tint = Color.White)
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
    surface: @Composable (Modifier) -> Unit
) {
    var showSurface by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize().padding(12.dp)) {
        val compact = phoneCompactGraphic(maxHeight.value, LocalConfiguration.current.fontScale)
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (compact) {
                OutlinedButton(onClick = { showSurface = !showSurface }, modifier = Modifier.fillMaxWidth()) {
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
private fun TouchCheck(en: Boolean, onCount: (Int) -> Unit) {
    var touched by remember { mutableStateOf(emptySet<Int>()) }
    // Publish from the same event that changes the grid, not a parent recomposition.
    val publishCount by rememberUpdatedState(onCount)
    GraphicCheckLayout(en, before = {
        Text(tr(en, "Atinge sau glisează peste fiecare pătrat.", "Tap or drag across each square."), color = testNavy)
        Text(tr(en, "Zone detectate: ", "Areas detected: ") + touched.size + " / 48",
            fontWeight = FontWeight.Bold, color = testGreen)
    }, surface = { modifier ->
        Canvas(modifier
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
                                publishCount(next.size)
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
        if (touched.size == 48) Text(tr(en, "Toate cele 48 de zone au primit atingeri.", "All 48 areas received touch input."), color = testGreen)
        Text(tr(en, "Zonele neatinse nu înseamnă automat defect. Se verifică numai suprafața de test; TalkBack și gesturile sistemului pot intercepta atingerile.",
            "Untouched areas do not automatically mean a fault. Only the test area is checked; TalkBack and system gestures may intercept touches."),
            style = MaterialTheme.typography.bodySmall, color = testNavy)
        OutlinedButton(onClick = { touched = emptySet(); publishCount(0) }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Resetează", "Reset")) }
    })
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
            OutlinedButton(onClick = { index = (index + 4) % 5 }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Anterior", "Previous")) }
            Button(onClick = { index = (index + 1) % 5 }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Următor", "Next")) }
        } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { index = (index + 4) % 5 }, modifier = Modifier.weight(1f)) { Text(tr(en, "Anterior", "Previous")) }
            Button(onClick = { index = (index + 1) % 5 }, modifier = Modifier.weight(1f)) { Text(tr(en, "Următor", "Next")) }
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
        OutlinedButton(onClick = { onResult(i) }, modifier = Modifier.fillMaxWidth().semantics { selected = result == i }) {
            Text((if (result == i) "✓ " else "") + label)
        }
    }
    if (result >= 0) Text(tr(en, "Observația ta, nu un diagnostic automat.", "Your observation, not an automatic diagnosis."), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun SpeakerCheck(en: Boolean, evidence: PhoneCheckEvidence, onEvidence: (PhoneCheckEvidence) -> Unit) {
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    val generator = remember { arrayOfNulls<ToneGenerator>(1) }
    var message by remember { mutableStateOf("") }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) runCatching { generator[0]?.stopTone() }
        }
        lifecycle?.addObserver(observer)
        onDispose {
            lifecycle?.removeObserver(observer)
            runCatching { generator[0]?.stopTone() }
            runCatching { generator[0]?.release() }
            generator[0] = null
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr(en, "Redă un sunet de aproximativ 3 secunde. Ține telefonul la o distanță confortabilă; reglează volumul media dacă este necesar.",
            "Play a tone lasting about 3 seconds. Hold the phone at a comfortable distance; adjust media volume if needed."))
        Text(tr(en, "Pentru difuzorul telefonului, deconectează căștile sau dispozitivele audio Bluetooth. Sunetul urmează ieșirea audio Android.",
            "For the phone speaker, disconnect headphones or Bluetooth audio devices. Audio follows Android's current output."))
        Button(onClick = {
            if (generator[0] == null) generator[0] = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 50) }.getOrNull()
            val device = generator[0]
            // Use a continuous tone; TONE_PROP_BEEP is intrinsically only 35 ms.
            val started = runCatching { device?.startTone(ToneGenerator.TONE_DTMF_5, 3000) == true }.getOrDefault(false)
            onEvidence(PhoneCheckEvidence(attempted = true, accepted = started, speakerGeneratorUnavailable = device == null))
            message = when {
                device == null -> tr(en, "Generator audio indisponibil. Poți încerca din nou; aceasta nu dovedește o defecțiune a difuzorului.", "Audio generator unavailable. You can try again; this does not prove a speaker fault.")
                started -> tr(en, "Comanda de redare a pornit. Confirmă dacă ai auzit sunetul.", "Playback command started. Confirm whether you heard the tone.")
                else -> tr(en, "Redarea nu a putut porni. Poți încerca din nou.", "Playback could not start. You can try again.")
            }
            if (device != null && !started) {
                runCatching { device.release() }
                generator[0] = null
            }
        }, modifier = Modifier.fillMaxWidth(), enabled = lifecycle != null) { Text(tr(en, "Redă sunetul", "Play tone")) }
        if (lifecycle == null) Text(tr(en, "Testul nu poate porni în această pagină.", "The check cannot start on this page."))
        if (message.isNotBlank()) Text(message)
        if (evidence.attempted && evidence.accepted && !evidence.speakerGeneratorUnavailable) ManualResult(en, "Am auzit sunetul", "I heard the tone", "Nu am auzit sunetul", "I did not hear the tone",
            evidence.observation) { onEvidence(evidence.copy(observation = it)) }
        Text(tr(en, "Volumul, rutarea audio și setările sistemului pot influența testul. FoniWise nu măsoară calitatea difuzorului.",
            "Volume, audio routing and system settings may affect the check. FoniWise does not measure speaker quality."), style = MaterialTheme.typography.bodySmall)
    }
}

@Suppress("DEPRECATION")
@Composable
private fun VibrationCheck(en: Boolean, evidence: PhoneCheckEvidence, onEvidence: (PhoneCheckEvidence) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    val vibrator = remember(context) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            else context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }.getOrNull()
    }
    val requestedHere = remember { booleanArrayOf(false) }
    var message by remember { mutableStateOf("") }
    fun stopVibration() {
        if (requestedHere[0]) {
            runCatching { vibrator?.cancel() }
            requestedHere[0] = false
        }
    }
    DisposableEffect(lifecycle, vibrator) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) stopVibration()
        }
        lifecycle?.addObserver(observer)
        onDispose {
            lifecycle?.removeObserver(observer)
            stopVibration()
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr(en, "Ține telefonul în mână și apasă butonul pentru o vibrație de aproximativ 3 secunde.",
            "Hold the phone in your hand and tap the button for a vibration lasting about 3 seconds."))
        Button(onClick = {
            stopVibration()
            val supported = runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)
            val requested = supported && lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true &&
                runCatching {
                    checkNotNull(vibrator).vibrate(VibrationEffect.createOneShot(3000L, VibrationEffect.DEFAULT_AMPLITUDE))
                    requestedHere[0] = true
                    true
                }.getOrDefault(false)
            onEvidence(PhoneCheckEvidence(attempted = true, accepted = requested, vibrationUnavailable = !supported))
            message = when {
                !supported -> tr(en, "Motorul de vibrații nu este disponibil pentru test.", "The vibration motor is unavailable for testing.")
                requested -> tr(en, "Comanda de vibrație a fost trimisă. Confirmă dacă ai simțit vibrația.", "The vibration command was sent. Confirm whether you felt the vibration.")
                else -> tr(en, "Comanda de vibrație nu a putut fi trimisă. Verifică setările și repetă testul.", "The vibration command could not be sent. Check settings and retry.")
            }
        }, enabled = lifecycle != null, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Testează vibrația", "Test vibration")) }
        if (message.isNotBlank()) Text(message)
        if (evidence.attempted && evidence.accepted && !evidence.vibrationUnavailable)
            ManualResult(en, "Am simțit vibrația", "I felt the vibration", "Nu am simțit vibrația", "I did not feel the vibration",
                evidence.observation) { onEvidence(evidence.copy(observation = it)) }
        Text(tr(en, "Testul solicită o vibrație unică, cu intensitatea implicită a telefonului, fără să modifice setările Android. Lipsa vibrației nu dovedește o defecțiune.",
            "The check requests a single vibration at the phone's default strength without changing Android settings. No vibration does not prove a fault."), style = MaterialTheme.typography.bodySmall)
    }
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

// Indicative changes from the first valid reading, not calibrated response thresholds.
internal fun sensorReactionObserved(index: Int, first: List<Float>, current: List<Float>): Boolean {
    val expected = if (index in 0..1) 3 else 1
    if (index !in 0..3 || first.size != expected || current.size != expected ||
        first.any { !it.isFinite() } || current.any { !it.isFinite() }) return false
    val threshold = when (index) {
        0 -> 0.3f
        1 -> 0.1f
        2 -> 1f
        else -> 0.1f
    }
    return first.indices.any { kotlin.math.abs(current[it].toDouble() - first[it].toDouble()) >= threshold.toDouble() }
}
internal fun sensorEvidenceSummary(en: Boolean, e: PhoneCheckEvidence): String {
    val names = if (en) listOf("Accelerometer", "Gyroscope", "Light", "Proximity")
        else listOf("Accelerometru", "Giroscop", "Lumină", "Proximitate")
    val reactions = Integer.bitCount(e.sensorReactionMask and e.sensorReadingMask and e.sensorAvailableMask and 15)
    return tr(en, "Senzori disponibili: ", "Available sensors: ") + e.available + "/4. " +
        tr(en, "Citiri primite: ", "Readings received: ") + e.count + "/" + e.available + ". " +
        tr(en, "Variație detectată: ", "Change detected: ") + reactions + "/" + e.count + ". " +
        tr(en, "Neraportați de Android: ", "Not reported by Android: ") + (4 - e.available) + ".\n" +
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
private fun SensorCheck(en: Boolean, onReading: (PhoneCheckEvidence) -> Unit) {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager }
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    val types = listOf(Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GYROSCOPE, Sensor.TYPE_LIGHT, Sensor.TYPE_PROXIMITY)
    val names = if (en) listOf("Accelerometer (m/s²)", "Gyroscope (rad/s)", "Light (lx)", "Proximity (cm)")
        else listOf("Accelerometru (m/s²)", "Giroscop (rad/s)", "Lumină (lx)", "Proximitate (cm)")
    val explanations = if (en) listOf(
        "m/s² means metres per second squared: acceleration along three device axes (X, Y, Z). Gravity contributes even when the phone is still.",
        "rad/s means radians per second: how fast the phone rotates around each device axis. One full turn is about 6.28 radians.",
        "lx means lux: illuminance at the sensor. A higher reading generally means more light reaches it.",
        "cm means centimetres: proximity reported by Android. Some sensors report only near/far values, not an exact distance."
    ) else listOf(
        "m/s² înseamnă metri pe secundă la pătrat: accelerația pe cele trei axe ale telefonului (X, Y, Z). Gravitația contribuie chiar dacă telefonul stă pe loc.",
        "rad/s înseamnă radiani pe secundă: cât de repede se rotește telefonul în jurul fiecărei axe. O rotație completă are aproximativ 6,28 radiani.",
        "lx înseamnă lux: iluminarea la senzor. O valoare mai mare înseamnă, în general, că mai multă lumină ajunge la senzor.",
        "cm înseamnă centimetri: proximitatea raportată de Android. Unii senzori indică doar aproape/departe, nu o distanță exactă."
    )
    val instructions = if (en) listOf(
        "Tilt the phone gently in different directions. At least one of X, Y and Z should change.",
        "Rotate the phone slowly, then stop. Values should change during rotation and generally decrease when still.",
        "Move the phone between light and shade. A higher reading usually means more light; virtual light sensing may not expose a standard reading.",
        "Bring your palm near the upper front of the phone, then move it away. Near/far readings may change, for example from 5 to 0 and back. Some virtual proximity sensors respond differently, especially during calls."
    ) else listOf(
        "Înclină ușor telefonul în direcții diferite. Cel puțin una dintre valorile X, Y și Z ar trebui să se modifice.",
        "Rotește încet telefonul, apoi oprește-l. Valorile ar trebui să varieze în timpul rotirii și, în general, să scadă când telefonul stă pe loc.",
        "Mută telefonul de la lumină la umbră. O valoare mai mare înseamnă de obicei mai multă lumină; funcția virtuală de lumină poate să nu ofere o citire standard.",
        "Apropie palma de partea superioară a ecranului, apoi îndepărteaz-o. Valorile aproape/departe se pot schimba, de exemplu de la 5 la 0 și înapoi. Unii senzori virtuali răspund diferit, mai ales în timpul convorbirilor."
    )
    val sensors = remember(manager) { types.map { manager?.getDefaultSensor(it) } }
    var active by remember { mutableStateOf(false) }
    var attempted by remember { mutableStateOf(false) }
    var readings by remember { mutableStateOf<Map<Int, List<Float>>>(emptyMap()) }
    var firstReadings by remember { mutableStateOf<Map<Int, List<Float>>>(emptyMap()) }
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
                    val expected = if (event.sensor.type == Sensor.TYPE_ACCELEROMETER || event.sensor.type == Sensor.TYPE_GYROSCOPE) 3 else 1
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
                        readings = readings + (type to values)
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
                    runCatching { manager?.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) == true }.getOrDefault(false)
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
        Button(onClick = {
            if (!active) {
                readings = emptyMap(); firstReadings = emptyMap(); reactionMask = 0; attempted = true
                publishSensorCount()
            }
            active = !active
        },
            enabled = lifecycle != null, modifier = Modifier.fillMaxWidth()) {
            Text(if (active) tr(en, "Oprește citirea", "Stop reading") else tr(en, "Pornește citirea", "Start reading"))
        }
        if (attempted) {
            val summary = currentSensorEvidence()
            Text(tr(en, "Disponibili: ", "Available: ") + summary.available + "/4 · " +
                tr(en, "Citiri: ", "Readings: ") + summary.count + "/" + summary.available + " · " +
                tr(en, "Neraportați: ", "Not reported: ") + (4 - summary.available),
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
                        !active && value != null -> tr(en, "Ultima citire: ", "Last reading: ") + sensorReadingText(en, value, i < 2)
                        !active -> tr(en, "Citire oprită", "Reading stopped")
                        type !in registered -> tr(en, "Citire indisponibilă", "Reading unavailable")
                        value == null -> tr(en, "Se așteaptă valori", "Waiting for readings")
                        else -> sensorReadingText(en, value, i < 2)
                    }, color = testNavy)
                    Text(explanations[i], color = testNavy, style = MaterialTheme.typography.bodySmall)
                    if (sensors[i] != null) {
                        Text(tr(en, "Cum verifici?", "How to check?"), color = testNavy, fontWeight = FontWeight.Bold)
                        Text(instructions[i], color = testNavy, style = MaterialTheme.typography.bodyMedium)
                        if (value != null) {
                            val changed = reactionMask and (1 shl i) != 0
                            Text(tr(en, "Citire primită", "Reading received"), color = testGreen, fontWeight = FontWeight.Bold)
                            Text(if (changed) tr(en, "Variație detectată", "Change detected")
                                else tr(en, "Reacție neconfirmată", "Response not confirmed"),
                                color = if (changed) testGreen else Color(0xFF795000), fontWeight = FontWeight.Bold)
                        }
                    } else Text(tr(en, "Telefonul poate să nu includă acest senzor sau să utilizeze o funcție virtuală fără citire standard. Nu este un defect confirmat.",
                        "The phone may not include this sensor or may use a virtual feature without a standard reading. This is not a confirmed fault."),
                        color = testNavy, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Text(tr(en, "Variația este orientativă: comparăm cu prima citire, folosind praguri de 0,3 m/s², 0,1 rad/s, 1 lx și 0,1 cm. Mișcarea sau zgomotul citirilor pot influența rezultatul. O valoare constantă nu dovedește un defect. Starea din raport se bazează pe citirile primite.",
            "Change is indicative: we compare with the first reading using thresholds of 0.3 m/s², 0.1 rad/s, 1 lx and 0.1 cm. Motion or measurement noise may affect the result. A constant value does not prove a fault. Report status is based on readings received."), style = MaterialTheme.typography.bodySmall)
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
        OutlinedButton(onClick = { maximum = points.size; publishCount(maximum) }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Resetează", "Reset")) }
        Text(tr(en, "Maximul observat nu este limita tehnică certificată. Gesturile sistemului și TalkBack pot influența rezultatul.",
            "The observed maximum is not a certified hardware limit. System gestures and TalkBack may affect the result."), style = MaterialTheme.typography.bodySmall)
    })
}


@Composable
private fun ChargingCheck(en: Boolean, evidence: PhoneCheckEvidence, onEvidence: (PhoneCheckEvidence) -> Unit) {
    val context = LocalContext.current
    var level by remember { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr(en, "1. Conectează un încărcător compatibil.\n2. Așteaptă ca telefonul să afișeze starea de încărcare.\n3. Apasă Citește starea. Poți repeta și după deconectare.",
            "1. Connect a compatible charger.\n2. Wait for the phone to show its charging state.\n3. Tap Read status. You can repeat after disconnecting."))
        Button(onClick = {
            val reading = runCatching {
                context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            }.getOrNull()
            val plugged = reading?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
            val status = reading?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val rawLevel = reading?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = reading?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            level = if (rawLevel >= 0 && scale > 0 && rawLevel <= scale) (rawLevel.toDouble() * 100 / scale).toInt() else null
            onEvidence(PhoneCheckEvidence(attempted = true, chargeState = classifyPhoneCharge(plugged, status), powerSource = plugged))
        }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Citește starea", "Read status")) }
        if (evidence.attempted) {
            Surface(color = testPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(chargeLabel(en, evidence.chargeState), color = testNavy, fontWeight = FontWeight.Bold)
                    Text(powerLabel(en, evidence.powerSource), color = testNavy)
                    level?.let { Text(tr(en, "Nivel baterie: ", "Battery level: ") + it + "%", color = testNavy) }
                    Text(tr(en, "Ultima citire, nu monitorizare continuă.", "Last reading, not continuous monitoring."), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Text(recheckAdvice(en, 6), color = testNavy)
        Text(tr(en, "Testul nu măsoară viteza reală de încărcare, puterea în wați, starea bateriei sau integritatea portului. Încărcarea completă, limitele de protecție și temperatura pot influența rezultatul.",
            "This check does not measure charging speed, watts, battery health or port integrity. Full charge, protection limits and temperature may affect the result."), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun VolumeButtonsCheck(en: Boolean, evidence: PhoneCheckEvidence, onEvidence: (PhoneCheckEvidence) -> Unit) {
    val activity = LocalView.current.findViewTreeLifecycleOwner() as? MainActivity
    var listening by remember { mutableStateOf(false) }
    var mask by remember { mutableIntStateOf(0) }
    val currentEvidence by rememberUpdatedState(onEvidence)
    DisposableEffect(activity, listening) {
        val observer: (Int) -> Unit = { key ->
            mask = volumeKeyMask(mask, key)
            currentEvidence(PhoneCheckEvidence(attempted = true, available = 2, volumeMask = mask))
        }
        if (listening && activity != null) activity.phoneVolumeObserver = observer
        onDispose {
            if (activity != null && activity.phoneVolumeObserver === observer) activity.phoneVolumeObserver = null
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr(en, "Pornește testul și apasă pe rând butoanele fizice Volum + și Volum −. Nu le ține apăsate împreună.",
            "Start the check and press the physical Volume up and Volume down buttons one at a time. Do not hold them together."))
        Button(onClick = {
            if (listening) listening = false else {
                mask = 0
                onEvidence(PhoneCheckEvidence(attempted = true, available = if (activity != null) 2 else 0))
                listening = activity != null
            }
        }, modifier = Modifier.fillMaxWidth()) {
            Text(if (listening) tr(en, "Oprește testul", "Stop check") else tr(en, "Pornește un test nou", "Start a new check"))
        }
        if (evidence.attempted && evidence.available == 0) Text(tr(en, "Recepția evenimentelor nu este disponibilă.", "Key-event reception is unavailable."))
        listOf(tr(en, "Volum +", "Volume up") to 1, tr(en, "Volum −", "Volume down") to 2).forEach { (label, bit) ->
            val detected = evidence.volumeMask and bit != 0
            Surface(color = if (detected) testPale else Color(0xFFF3FBF2), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(label, color = testNavy, fontWeight = FontWeight.Bold)
                    Text(if (detected) tr(en, "Eveniment detectat", "Event detected") else tr(en, "Nedetectat încă", "Not yet detected"),
                        color = if (detected) testGreen else testNavy)
                }
            }
        }
        Text(tr(en, "Butoanele pot modifica volumul normal. FoniWise nu blochează evenimentele și nu le înregistrează în afara testului. Un eveniment lipsă poate fi cauzat de sistem, nu neapărat de un defect fizic.",
            "Buttons may change volume normally. FoniWise does not consume events or record them outside the check. Missing events may be caused by the system, not necessarily a physical fault."), style = MaterialTheme.typography.bodySmall)
        Text(recheckAdvice(en, 7), color = testNavy)
    }
}


@Composable
private fun FlashlightCheck(en: Boolean, evidence: PhoneCheckEvidence, onEvidence: (PhoneCheckEvidence) -> Unit) {
    val context = LocalContext.current
    val hasFlash = remember(context) { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr(en, "Verificare manuală, fără acces la cameră. Nu îndrepta lumina spre ochi și nu lăsa lanterna aprinsă inutil.",
            "Manual check, without camera access. Do not point the light into eyes or leave the flashlight on unnecessarily."))
        Button(onClick = { onEvidence(PhoneCheckEvidence(attempted = true, available = if (hasFlash) 1 else 0)) },
            modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Pornește verificarea", "Start check")) }
        if (evidence.attempted && evidence.available == 0) Text(tr(en, "Android nu raportează un bliț disponibil. Aceasta nu confirmă o defecțiune.",
            "Android does not report an available flash. This does not confirm a fault."))
        if (evidence.attempted && evidence.available > 0) {
            Text(tr(en, "1. Deschide Setările rapide prin glisare de sus în jos. Caută Lanterna și aprinde-o. Revino aici și confirmă doar dacă ai văzut lumina.",
                "1. Swipe down to open Quick Settings. Find Flashlight and turn it on. Return here and confirm only if you saw the light."))
            OutlinedButton(onClick = { onEvidence(evidence.copy(count = 1, observation = -1)) }, enabled = evidence.count == 0,
                modifier = Modifier.fillMaxWidth()) {
                Text(if (evidence.count >= 1) tr(en, "✓ Aprindere confirmată", "✓ Switching on confirmed")
                    else tr(en, "Am văzut lumina", "I saw the light"))
            }
            Text(tr(en, "2. Deschide din nou Setările rapide și stinge lanterna. Revino și confirmă dacă lumina s-a stins.",
                "2. Open Quick Settings again and turn the flashlight off. Return and confirm whether the light went out."))
            OutlinedButton(onClick = { onEvidence(evidence.copy(count = 2, observation = 0)) }, enabled = evidence.count == 1,
                modifier = Modifier.fillMaxWidth()) {
                Text(if (evidence.count == 2) tr(en, "✓ Stingere confirmată", "✓ Switching off confirmed")
                    else tr(en, "Lumina s-a stins", "The light went out"))
            }
            OutlinedButton(onClick = { onEvidence(evidence.copy(observation = 1)) }, modifier = Modifier.fillMaxWidth()) {
                Text(tr(en, "Am observat o posibilă problemă", "I observed a possible issue"))
            }
            Text(phoneStatusLabel(en, phoneCheckStatus(8, evidence)), fontWeight = FontWeight.Bold, color = testNavy)
            Text(recheckAdvice(en, 8), color = testNavy)
        }
        Text(tr(en, "Asigură-te că lanterna este stinsă înainte de a continua. FoniWise nu controlează lanterna și nu măsoară intensitatea luminii.",
            "Make sure the flashlight is off before continuing. FoniWise does not control the flashlight or measure its brightness."), style = MaterialTheme.typography.bodySmall)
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
        OutlinedButton(onClick = {
            live = false
            runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Deschide setările Wi-Fi", "Open Wi-Fi settings")) }
        Button(onClick = { read() }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Citește starea", "Read status")) }
        OutlinedButton(onClick = { live = !live }, modifier = Modifier.fillMaxWidth(), enabled = lifecycle != null) {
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
                            Surface(onClick = { chooseSlot(slot) }, color = bg,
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
        OutlinedButton(onClick = {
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
            OutlinedButton(onClick = {
                points = points.filter { it.slot != selectedSlot }
                pointName = ""
                publish(evidence)
            }, enabled = points.any { it.slot == selectedSlot }, modifier = Modifier.fillMaxWidth()) { Text(tr(en, "Șterge punctul selectat", "Clear selected point")) }
            OutlinedButton(onClick = {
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
