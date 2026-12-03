package com.safeguard.android

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import java.util.Locale
import kotlinx.coroutines.delay

private val gpsGreen = Color(0xFF087C26)
private val gpsNavy = Color(0xFF064D2B)
private val gpsPale = Color(0xFFE7F8DB)
private const val GPS_LIMIT_MS = 60_000L
private fun gt(en: Boolean, ro: String, english: String) = if (en) english else ro
internal enum class PhoneGpsState { NO_FEATURE, DENIED, APPROXIMATE_ONLY, DISABLED, WAITING, RECEIVED, TIMEOUT, STOPPED, ERROR, MOCK_ONLY }
internal fun gpsAccuracyOrNull(accuracy: Float?): Float? = accuracy?.takeIf { it.isFinite() && it >= 0f }
internal fun gpsFreshSample(startNanos: Long, sampleNanos: Long, nowNanos: Long): Boolean =
    startNanos >= 0 && sampleNanos >= startNanos && sampleNanos <= nowNanos
internal fun gpsCheckStatus(e: PhoneCheckEvidence): PhoneCheckStatus = when {
    !e.attempted -> PhoneCheckStatus.NOT_DONE
    e.gpsState in listOf(PhoneGpsState.NO_FEATURE, PhoneGpsState.DENIED, PhoneGpsState.APPROXIMATE_ONLY) -> PhoneCheckStatus.UNAVAILABLE
    e.gpsState == PhoneGpsState.ERROR -> PhoneCheckStatus.REVIEW
    e.gpsState == PhoneGpsState.RECEIVED && e.gpsFirstFixMs != null -> PhoneCheckStatus.OBSERVED
    else -> PhoneCheckStatus.INCOMPLETE
}
internal fun gpsStateLabel(en: Boolean, state: PhoneGpsState?) = when (state) {
    PhoneGpsState.NO_FEATURE -> gt(en, "Receptor GPS indisponibil conform Android", "GPS receiver unavailable according to Android")
    PhoneGpsState.DENIED -> gt(en, "Permisiunea de localizare nu a fost acordată", "Location permission was not granted")
    PhoneGpsState.APPROXIMATE_ONLY -> gt(en, "Doar localizare aproximativă permisă", "Only approximate location allowed")
    PhoneGpsState.DISABLED -> gt(en, "Localizarea GPS este oprită", "GPS location is disabled")
    PhoneGpsState.WAITING -> gt(en, "Se așteaptă o poziție GPS nouă", "Waiting for a new GPS position")
    PhoneGpsState.RECEIVED -> gt(en, "Poziție GPS nouă primită", "New GPS position received")
    PhoneGpsState.TIMEOUT -> gt(en, "Nicio poziție GPS confirmată în 60 de secunde", "No GPS position confirmed within 60 seconds")
    PhoneGpsState.STOPPED -> gt(en, "Test oprit înainte de confirmarea poziției", "Check stopped before a position was confirmed")
    PhoneGpsState.ERROR -> gt(en, "Citirea GPS nu a putut fi efectuată", "GPS reading could not be completed")
    PhoneGpsState.MOCK_ONLY -> gt(en, "Poziție simulată detectată; ignorată", "Mock position detected; ignored")
    null -> gt(en, "Testul nu a fost pornit", "Check not started")
}
private fun accuracyLabel(en: Boolean, accuracy: Float?) =
    accuracy?.let { String.format(if (en) Locale.US else Locale.forLanguageTag("ro-RO"), "%.1f m", it) }
        ?: gt(en, "Indisponibilă", "Unavailable")
internal fun gpsEvidenceLabel(en: Boolean, e: PhoneCheckEvidence): String {
    if (!e.attempted) return gpsStateLabel(en, null)
    return gpsStateLabel(en, e.gpsState) + "\n" +
        gt(en, "Sateliți raportați: ", "Reported satellites: ") + (e.gpsSatellites?.toString() ?: "—") + "\n" +
        gt(en, "Folosiți pentru poziție: ", "Used in fix: ") + (e.gpsUsed?.toString() ?: "—") + "\n" +
        gt(en, "Precizie orizontală estimată: ", "Estimated horizontal accuracy: ") + accuracyLabel(en, e.gpsAccuracy) + "\n" +
        gt(en, "Timp până la prima poziție primită: ", "Time to first position received: ") +
        (e.gpsFirstFixMs?.let { String.format(if (en) Locale.US else Locale.forLanguageTag("ro-RO"), "%.1f s", it / 1000.0) } ?: "—") +
        (if (e.gpsMockSeen) gt(en, "\nPoziții simulate ignorate.", "\nMock positions ignored.") else "") +
        (if (e.gpsStatusUnavailable) gt(en, "\nCitirea sateliților este indisponibilă.", "\nSatellite status unavailable.") else "") +
        gt(en, "\nNu este un test al erorii reale de poziționare.", "\nThis does not measure actual positioning error.")
}
@Suppress("DEPRECATION")
@Composable
internal fun GpsPhoneCheck(en: Boolean, evidence: PhoneCheckEvidence, onEvidence: (PhoneCheckEvidence) -> Unit) {
    val context = LocalContext.current
    val owner = LocalView.current.findViewTreeLifecycleOwner()
    val lifecycle = owner?.lifecycle
    val currentEvidence by rememberUpdatedState(onEvidence)
    val manager = remember(context) { context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager }
    val feature = remember(context) { context.packageManager.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS) }
    var active by remember { mutableStateOf(false) }
    var startNanos by remember { mutableLongStateOf(0L) }
    var seconds by remember { mutableIntStateOf(0) }
    var permissionGrantedNotice by remember { mutableStateOf(false) }
    var settingsError by remember { mutableStateOf(false) }
    var snapshot by remember { mutableStateOf(PhoneCheckEvidence()) }
    fun publish(value: PhoneCheckEvidence) {
        snapshot = value
        currentEvidence(value)
    }
    fun precise() = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    fun approximate() = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    fun finish() {
        if (snapshot.gpsState == PhoneGpsState.WAITING || snapshot.gpsState == PhoneGpsState.MOCK_ONLY) {
            publish(snapshot.copy(gpsState = PhoneGpsState.STOPPED))
        }
        active = false
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permissionGrantedNotice = precise()
        if (!precise()) publish(PhoneCheckEvidence(attempted = true, gpsState =
            if (approximate()) PhoneGpsState.APPROXIMATE_ONLY else PhoneGpsState.DENIED))
    }
    DisposableEffect(active, owner, manager) {
        if (!active || manager == null || owner == null) {
            onDispose { }
        } else {
            var closed = false
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (closed || !active || !precise() || lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != true ||
                        SystemClock.elapsedRealtimeNanos() - startNanos >= GPS_LIMIT_MS * 1_000_000L) return
                    val now = SystemClock.elapsedRealtimeNanos()
                    if (location.provider != LocationManager.GPS_PROVIDER || !gpsFreshSample(startNanos, location.elapsedRealtimeNanos, now)) return
                    val mock = if (Build.VERSION.SDK_INT >= 31) location.isMock else location.isFromMockProvider
                    if (mock) {
                        publish(snapshot.copy(gpsMockSeen = true, gpsState =
                            if (snapshot.gpsFirstFixMs != null) PhoneGpsState.RECEIVED else PhoneGpsState.MOCK_ONLY))
                        return
                    }
                    // Deliberately never read latitude, longitude, altitude or bearing.
                    val accuracy = gpsAccuracyOrNull(if (location.hasAccuracy()) location.accuracy else null)
                    publish(snapshot.copy(gpsState = PhoneGpsState.RECEIVED, gpsAccuracy = accuracy,
                        gpsFirstFixMs = snapshot.gpsFirstFixMs ?: ((now - startNanos) / 1_000_000L)))
                }
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {
                    if (!closed && active && provider == LocationManager.GPS_PROVIDER) {
                        publish(snapshot.copy(gpsState = PhoneGpsState.DISABLED))
                        active = false
                    }
                }
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            }
            val gnss = object : GnssStatus.Callback() {
                override fun onSatelliteStatusChanged(status: GnssStatus) {
                    if (closed || !active || !precise() || lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != true ||
                        SystemClock.elapsedRealtimeNanos() - startNanos >= GPS_LIMIT_MS * 1_000_000L) return
                    val total = status.satelliteCount
                    val used = (0 until total).count { status.usedInFix(it) }
                    publish(snapshot.copy(gpsSatellites = total, gpsUsed = used))
                }
            }
            fun close() {
                if (closed) return
                closed = true
                runCatching { manager.removeUpdates(listener) }
                runCatching { manager.unregisterGnssStatusCallback(gnss) }
            }
            val pause = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_PAUSE) {
                    close()
                    finish()
                }
            }
            lifecycle?.addObserver(pause)
            try {
                check(precise())
                check(lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true)
                manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, listener, Looper.getMainLooper())
                val registered = runCatching { manager.registerGnssStatusCallback(gnss, Handler(Looper.getMainLooper())) }.getOrDefault(false)
                if (!registered) publish(snapshot.copy(gpsStatusUnavailable = true))
            } catch (_: Exception) {
                close()
                publish(snapshot.copy(gpsState = PhoneGpsState.ERROR))
                active = false
            }
            onDispose {
                lifecycle?.removeObserver(pause)
                close()
            }
        }
    }
    LaunchedEffect(active) {
        if (active) {
            while (true) {
                val elapsed = (SystemClock.elapsedRealtimeNanos() - startNanos) / 1_000_000L
                seconds = (elapsed / 1000L).toInt().coerceIn(0, 60)
                if (!precise()) {
                    publish(snapshot.copy(gpsState = if (approximate()) PhoneGpsState.APPROXIMATE_ONLY else PhoneGpsState.DENIED))
                    active = false
                    break
                }
                if (elapsed >= GPS_LIMIT_MS) {
                    if (snapshot.gpsFirstFixMs == null) publish(snapshot.copy(gpsState = PhoneGpsState.TIMEOUT))
                    active = false
                    break
                }
                delay(200)
            }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(gt(en, "Mergi într-un loc sigur, în aer liber, cu vedere deschisă spre cer. Rămâi pe loc. Nu efectua testul în timp ce conduci.",
            "Go to a safe outdoor place with an open view of the sky. Stay still. Do not run this check while driving."), color = gpsNavy)
        Text(gt(en, "GPS face parte din GNSS, sistemele de navigație prin satelit. Android poate utiliza și alte constelații. Pentru acest test este necesară permisiunea de localizare precisă. Nu citim coordonatele, nu afișăm o hartă și nu salvăm sau transmitem poziția.",
            "GPS is part of GNSS, global navigation satellite systems. Android may also use other constellations. This check needs precise location permission. We do not read coordinates, show a map, or save or send your position."), color = gpsNavy)
        FoniWiseNeonOutlinedButton(onClick = {
            settingsError = runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }.isFailure
        }, enabled = !active, modifier = Modifier.fillMaxWidth()) { Text(gt(en, "Deschide setările de localizare", "Open location settings")) }
        if (settingsError) Text(gt(en, "Deschide manual Setări > Localizare.", "Open Settings > Location manually."))
        FoniWiseNeonButton(onClick = {
            permissionGrantedNotice = false
            seconds = 0
            publish(PhoneCheckEvidence())
            when {
                !feature || manager == null -> publish(PhoneCheckEvidence(attempted = true, gpsState = PhoneGpsState.NO_FEATURE))
                !precise() -> request.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                !runCatching { manager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
                    publish(PhoneCheckEvidence(attempted = true, gpsState = PhoneGpsState.DISABLED))
                lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != true ->
                    publish(PhoneCheckEvidence(attempted = true, gpsState = PhoneGpsState.ERROR))
                else -> {
                    startNanos = SystemClock.elapsedRealtimeNanos()
                    publish(PhoneCheckEvidence(attempted = true, gpsState = PhoneGpsState.WAITING))
                    active = true
                }
            }
        }, enabled = !active, modifier = Modifier.fillMaxWidth()) { Text(gt(en, "Pornește testul GPS (max. 60 s)", "Start GPS check (max. 60 s)")) }
        if (permissionGrantedNotice) Text(gt(en, "Permisiune acordată. Apasă din nou pentru a porni testul.", "Permission granted. Tap again to start the check."))
        if (active) {
            Text(gt(en, "Timp scurs: ", "Elapsed: ") + seconds + "/60 s", color = gpsNavy)
            LinearProgressIndicator(progress = { seconds / 60f }, modifier = Modifier.fillMaxWidth(), color = gpsGreen)
            FoniWiseNeonOutlinedButton(onClick = { finish() }, modifier = Modifier.fillMaxWidth()) { Text(gt(en, "Oprește testul", "Stop check")) }
        }
        if (evidence.attempted) {
            Surface(color = gpsPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(gpsStateLabel(en, evidence.gpsState), color = gpsNavy, fontWeight = FontWeight.Bold)
                    Text(gt(en, "Sateliți raportați", "Reported satellites"), fontWeight = FontWeight.SemiBold)
                    Text((evidence.gpsSatellites?.toString() ?: "—") + " / " + (evidence.gpsUsed?.toString() ?: "—") +
                        gt(en, " folosiți", " used"), style = MaterialTheme.typography.titleLarge, color = gpsNavy)
                    Text(gt(en, "Prima valoare arată sateliții din ultima citire Android; a doua arată câți au fost folosiți în calculul poziției. Aceste informații se pot actualiza separat de poziție.",
                        "The first number is the satellite count in the latest Android status; the second is how many were used for a fix. These can update separately from the position."), style = MaterialTheme.typography.bodyMedium)
                    Text(gt(en, "Precizie orizontală estimată", "Estimated horizontal accuracy"), fontWeight = FontWeight.SemiBold)
                    Text(accuracyLabel(en, evidence.gpsAccuracy), style = MaterialTheme.typography.titleLarge, color = gpsNavy)
                    Text(gt(en, "Android estimează o rază în metri în care se află poziția reală cu aproximativ 68% probabilitate. Nu este o măsurătoare a erorii reale; o rază mai mică indică o estimare mai precisă.",
                        "Android estimates a radius in meters that contains the true position with about 68% probability. It is not a measurement of actual error; a smaller radius indicates a more precise estimate."), style = MaterialTheme.typography.bodyMedium)
                    Text(gt(en, "Timp până la prima poziție primită", "Time to first position received"), fontWeight = FontWeight.SemiBold)
                    Text(evidence.gpsFirstFixMs?.let { String.format(if (en) Locale.US else Locale.forLanguageTag("ro-RO"), "%.1f s", it / 1000.0) } ?: "—",
                        style = MaterialTheme.typography.titleLarge, color = gpsNavy)
                    Text(gt(en, "Timpul este măsurat de la pornirea testului, nu de la pornirea receptorului GPS. O poziție poate fi obținută mai repede dacă receptorul era deja activ.",
                        "Time is measured from the start of this check, not from GPS receiver startup. A fix may arrive sooner if the receiver was already active."), style = MaterialTheme.typography.bodyMedium)
                    if (evidence.gpsMockSeen) Text(gt(en, "Au fost detectate poziții simulate, care nu sunt luate în calcul.", "Mock positions were detected and ignored."))
                    if (evidence.gpsStatusUnavailable) Text(gt(en, "Citirea informațiilor despre sateliți este indisponibilă.", "Satellite status is unavailable."))
                }
            }
        }
        Text(gt(en, "Un rezultat lipsă nu înseamnă automat o defecțiune. Clădirile, obstacolele, poziția sateliților și condițiile de recepție pot influența testul. Poți refuza localizarea precisă sau sări peste test. Android poate utiliza propriile servicii de asistență GPS. FoniWise nu efectuează trafic de rețea și nu solicită acces în fundal.",
            "A missing result does not automatically mean a fault. Buildings, obstructions, satellite geometry and reception conditions can affect the check. You may deny precise location or skip the test. Android may use its own GPS assistance services. FoniWise does not generate network traffic or request background access."), style = MaterialTheme.typography.bodySmall, color = gpsNavy)
    }
}
