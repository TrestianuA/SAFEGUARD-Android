package com.safeguard.android

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import kotlinx.coroutines.delay
import java.util.Locale

private val extraNavy = Color(0xFF064D2B)
private val extraGreen = Color(0xFF087C26)
private val extraPale = Color(0xFFE7F8DB)
private fun wt(en: Boolean, ro: String, english: String) = if (en) english else ro
internal const val WIFI_STABILITY_SAMPLES = 15
internal data class WifiStabilitySample(val sameWifi: Boolean, val validated: Boolean, val rssi: Int?)
internal data class WifiStabilitySummary(val total: Int, val sameWifi: Int, val validated: Int, val rssiCount: Int,
    val minRssi: Int?, val maxRssi: Int?, val complete: Boolean)
internal fun summarizeWifiStability(samples: List<WifiStabilitySample>, complete: Boolean): WifiStabilitySummary {
    val accepted = samples.filter { it.sameWifi }
    val levels = accepted.mapNotNull { it.rssi?.let(::wifiRssiOrNull) }
    return WifiStabilitySummary(samples.size, accepted.size, accepted.count { it.validated }, levels.size,
        levels.minOrNull(), levels.maxOrNull(), complete && samples.size == WIFI_STABILITY_SAMPLES)
}
internal fun wifiStabilityNeedsReview(s: WifiStabilitySummary?): Boolean =
    s != null && s.total > 0 && (s.sameWifi < s.total || s.validated < s.total)
internal data class WifiExternalSpeed(val download: Double?, val upload: Double?, val latency: Double?, val jitter: Double?)
internal fun parseWifiManualNumber(text: String): Double? {
    val trimmed = text.trim()
    if (!trimmed.matches(Regex("[0-9]{1,7}([.,][0-9]{1,3})?"))) return null
    return trimmed.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it in 0.0..1_000_000.0 }
}
private fun metricNumber(en: Boolean, value: Double?) = value?.let {
    String.format(if (en) Locale.US else Locale.forLanguageTag("ro-RO"), "%.1f", it)
} ?: "—"

internal fun wifiExtraEvidenceLabel(en: Boolean, e: PhoneCheckEvidence): String {
    val s = e.wifiStability
    val speed = e.wifiExternalSpeed
    val summary = if (s == null) wt(en, "Stabilitate locală: neefectuată.", "Local stability: not performed.")
        else wt(en, "Stabilitate locală: ", "Local stability: ") +
            (if (s.complete) wt(en, "serie completă", "complete series") else wt(en, "serie parțială", "partial series")) +
            ". " + wt(en, "Aceeași rețea Wi-Fi la ", "Same Wi-Fi at ") + s.sameWifi + "/" + s.total +
            wt(en, " citiri; internet validat la ", " readings; internet validated at ") + s.validated + "/" + s.total +
            wt(en, " citiri. ", " readings. ") +
            (if (s.minRssi != null && s.maxRssi != null) wt(en, "Semnal: ", "Signal: ") + s.minRssi + " … " + s.maxRssi + " dBm (" + s.rssiCount + wt(en, " citiri).", " readings).") else wt(en, "Semnal indisponibil.", "Signal unavailable.")) +
            wt(en, " Nu măsoară pierderile de pachete.", " Does not measure packet loss.")
    val external = if (speed == null) wt(en, "Viteza reală a internetului nu a fost măsurată în FoniWise.", "Actual internet speed was not measured in FoniWise.")
        else wt(en, "Rezultate din test extern, introduse manual (valorile și rețeaua folosită nu sunt verificate de FoniWise): ", "External test results, entered manually (values and network used not verified by FoniWise): ") +
            wt(en, "Descărcare ", "Download ") + metricNumber(en, speed.download) + " Mbps; " +
            wt(en, "încărcare ", "upload ") + metricNumber(en, speed.upload) + " Mbps; " +
            wt(en, "latență ", "latency ") + metricNumber(en, speed.latency) + " ms; jitter " + metricNumber(en, speed.jitter) + " ms."
    return "\n" + summary + "\n" + external
}
private fun activeWifi(context: Context): Network? = runCatching {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
    val network = cm.activeNetwork ?: return null
    val caps = cm.getNetworkCapabilities(network) ?: return null
    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) network else null
}.getOrNull()

@Composable
internal fun WifiStabilityPanel(en: Boolean, readLocal: () -> PhoneCheckEvidence, onResult: (WifiStabilitySummary?) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    val reader by rememberUpdatedState(readLocal)
    val publish by rememberUpdatedState(onResult)
    var running by remember { mutableStateOf(false) }
    var initial by remember { mutableStateOf<Network?>(null) }
    var samples by remember { mutableStateOf(emptyList<WifiStabilitySample>()) }
    var notice by remember { mutableStateOf(false) }
    fun stop() {
        running = false
        if (samples.isNotEmpty()) publish(summarizeWifiStability(samples, false))
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE && running) stop() }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    LaunchedEffect(running) {
        if (running) {
            for (i in 0 until WIFI_STABILITY_SAMPLES) {
                if (!running || lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != true) break
                val before = activeWifi(context)
                val evidence = reader()
                val same = initial != null && before == initial && activeWifi(context) == initial
                samples = samples + WifiStabilitySample(same, same && evidence.wifiState == PhoneWifiState.WIFI_VALIDATED,
                    if (same) evidence.wifiRssi else null)
                publish(summarizeWifiStability(samples, samples.size == WIFI_STABILITY_SAMPLES))
                if (i < WIFI_STABILITY_SAMPLES - 1) delay(2000)
            }
            running = false
        }
    }
    Surface(color = extraPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(wt(en, "Stabilitatea locală a conexiunii", "Local connection stability"), fontWeight = FontWeight.Bold, color = extraNavy)
            Text(wt(en, "Rămâi pe loc. Facem 15 citiri la aproximativ două secunde. Observăm dacă Android păstrează aceeași rețea Wi-Fi activă, validarea internetului și variația semnalului. Nu trimitem trafic de test.",
                "Stay still. We take 15 readings about two seconds apart. We observe whether Android keeps the same active Wi-Fi network, internet validation and signal variation. No test traffic is sent."))
            FoniWiseNeonButton(onClick = {
                initial = activeWifi(context)
                notice = initial == null
                if (!notice && lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
                    samples = emptyList()
                    publish(null)
                    running = true
                }
            }, enabled = !running && lifecycle != null, modifier = Modifier.fillMaxWidth()) {
                Text(wt(en, "Pornește seria de citiri (aprox. 30 s)", "Start readings (about 30 s)"))
            }
            if (notice) Text(wt(en, "Este necesară o rețea Wi-Fi activă, fără VPN. Verifică Setările.", "An active Wi-Fi network without VPN is required. Check Settings."))
            if (running) FoniWiseNeonOutlinedButton(onClick = { stop() }, modifier = Modifier.fillMaxWidth()) { Text(wt(en, "Oprește seria", "Stop readings")) }
            if (samples.isNotEmpty()) {
                val summary = summarizeWifiStability(samples, samples.size == WIFI_STABILITY_SAMPLES)
                LinearProgressIndicator(progress = { samples.size / WIFI_STABILITY_SAMPLES.toFloat() }, modifier = Modifier.fillMaxWidth(), color = extraGreen)
                Text(wt(en, "Citiri: ", "Readings: ") + samples.size + "/" + WIFI_STABILITY_SAMPLES)
                Text(wt(en, "Aceeași rețea Wi-Fi: ", "Same Wi-Fi network: ") + summary.sameWifi + "/" + summary.total)
                Text(wt(en, "Internet validat de Android: ", "Internet validated by Android: ") + summary.validated + "/" + summary.total)
                Text(if (summary.minRssi != null && summary.maxRssi != null)
                    wt(en, "Interval semnal: ", "Signal range: ") + summary.minRssi + " … " + summary.maxRssi + " dBm (" + summary.rssiCount + wt(en, " citiri)", " readings)")
                    else wt(en, "Interval semnal indisponibil", "Signal range unavailable"))
                if (!running) Text(if (summary.complete) wt(en, "Serie completă", "Complete series") else wt(en, "Serie parțială", "Partial series"), fontWeight = FontWeight.Bold)
            }
            Text(wt(en, "Citirile sunt instantanee, nu o supraveghere continuă. Aceeași rețea este identificată prin conexiunea activă raportată de Android, nu prin identificatorul routerului. Nu detectăm toate întreruperile dintre citiri și nu măsurăm pierderile de pachete, latența sau viteza reală.",
                "Readings are snapshots, not continuous surveillance. The same network means the active connection reported by Android, not a router identifier. We do not detect every interruption between readings or measure packet loss, latency or actual speed."), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun WifiExternalSpeedPanel(en: Boolean, onResult: (WifiExternalSpeed?) -> Unit) {
    val context = LocalContext.current
    var consent by remember { mutableStateOf(false) }
    var openError by remember { mutableStateOf(false) }
    var launched by remember { mutableStateOf(false) }
    var fields by remember { mutableStateOf(List(4) { "" }) }
    var saved by remember { mutableStateOf(false) }
    val labels = if (en) listOf("Download (Mbps)", "Upload (Mbps)", "Latency (ms)", "Jitter (ms)")
        else listOf("Descărcare (Mbps)", "Încărcare (Mbps)", "Latență (ms)", "Jitter (ms)")
    Surface(color = Color(0xFFF3FBF2), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(wt(en, "Viteza reală a internetului — test extern", "Actual internet speed — external test"), fontWeight = FontWeight.Bold, color = extraNavy)
            Text(wt(en, "Deschide opțional testul oficial Cloudflare în browser. Cloudflare primește adresa IP și poate prelucra datele de măsurare conform politicii sale de confidențialitate. Testul consumă trafic, iar volumul este controlat de serviciul extern, nu de FoniWise.",
                "Optionally open the official Cloudflare test in your browser. Cloudflare receives your IP address and may process measurement data under its privacy policy. The test uses data; the external service, not FoniWise, controls the amount."))
            Text(wt(en, "Rămâi pe Wi-Fi. Dacă vrei să eviți trecerea pe date mobile, le poți opri manual înainte de test. FoniWise nu poate controla rețeaua folosită de browser. Poți închide testul din browser. FoniWise nu pornește singur trafic, nu citește pagina și nu preia automat rezultatele.",
                "Stay on Wi-Fi. To avoid a switch to mobile data, you can turn it off manually before the test. FoniWise cannot control the network used by the browser. You can close the test in the browser. FoniWise does not initiate test traffic, read the page or retrieve results automatically."))
            FoniWiseNeonOutlinedButton(onClick = {
                openError = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.cloudflare.com/privacypolicy/"))) }.isFailure
            }, modifier = Modifier.fillMaxWidth()) { Text(wt(en, "Politica de confidențialitate Cloudflare (extern)", "Cloudflare privacy policy (external)")) }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Checkbox(checked = consent, onCheckedChange = { consent = it })
                Text(wt(en, "Am înțeles că voi deschide un serviciu extern și că testul poate consuma trafic.", "I understand I will open an external service and the test may use data."), Modifier.weight(1f))
            }
            FoniWiseNeonButton(onClick = {
                openError = activeWifi(context) == null || runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://speed.cloudflare.com/")))
                }.isFailure
                if (!openError) { launched = true; consent = false }
            }, enabled = consent, modifier = Modifier.fillMaxWidth()) { Text(wt(en, "Deschide testul de viteză în browser", "Open speed test in browser")) }
            if (openError) Text(wt(en, "Nu s-a deschis pagina. Verifică rețeaua Wi-Fi fără VPN și disponibilitatea browserului.", "The page did not open. Check Wi-Fi without VPN and browser availability."))
            Text(wt(en, "Descărcare = date primite; încărcare = date trimise. Mbps înseamnă milioane de biți pe secundă. Latența este întârzierea unui răspuns în milisecunde (ms); jitter este variația întârzierii între măsurători.",
                "Download = received data; upload = sent data. Mbps means millions of bits per second. Latency is response delay in milliseconds (ms); jitter is variation in delay between measurements."), style = MaterialTheme.typography.bodyMedium)
            if (launched) {
                HorizontalDivider()
                Text(wt(en, "Notează rezultatele din browser (opțional)", "Note browser results (optional)"), fontWeight = FontWeight.Bold, color = extraNavy)
                Text(wt(en, "Introdu numai valorile afișate de test. Lasă necompletat ce nu ai măsurat. Valorile și rețeaua folosită nu sunt verificate automat.",
                    "Enter only values shown by the test. Leave unmeasured values blank. The values and network used are not verified automatically."))
                labels.forEachIndexed { index, label ->
                    OutlinedTextField(value = fields[index], onValueChange = { value ->
                        fields = fields.toMutableList().also { it[index] = value.take(12) }
                        if (saved) { saved = false; onResult(null) }
                    }, label = { Text(label) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = fields[index].isNotBlank() && parseWifiManualNumber(fields[index]) == null,
                        modifier = Modifier.fillMaxWidth())
                }
                val valid = fields.any { it.isNotBlank() } && fields.all { it.isBlank() || parseWifiManualNumber(it) != null }
                FoniWiseNeonButton(onClick = {
                    val values = fields.map(::parseWifiManualNumber)
                    onResult(WifiExternalSpeed(values[0], values[1], values[2], values[3]))
                    saved = true
                }, enabled = valid, modifier = Modifier.fillMaxWidth()) { Text(wt(en, "Notează în raportul sesiunii", "Record in session report")) }
                if (saved) Text(wt(en, "Valori introduse manual înregistrate.", "Manually entered values recorded."))
                FoniWiseNeonOutlinedButton(onClick = { fields = List(4) { "" }; saved = false; onResult(null) }, modifier = Modifier.fillMaxWidth()) {
                    Text(wt(en, "Șterge valorile introduse", "Clear entered values"))
                }
            }
        }
    }
}
