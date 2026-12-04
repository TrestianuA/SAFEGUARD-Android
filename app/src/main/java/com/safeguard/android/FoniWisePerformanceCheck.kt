package com.safeguard.android

import android.os.SystemClock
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

private val perfGreen = Color(0xFF087C26)
private val perfNavy = Color(0xFF064D2B)
private val perfPale = Color(0xFFE7F8DB)
private fun p(en: Boolean, ro: String, english: String) = if (en) english else ro
internal const val PERF_ROUNDS = 3
internal const val PERF_STEPS = 2_000_000
internal const val PERF_MAX_ROUND_NS = 400_000_000L
internal enum class PerformanceState { RUNNING, COMPLETE, THERMAL_UNAVAILABLE, THERMAL_STOP, BATTERY_UNAVAILABLE, BATTERY_STOP, TIME_LIMIT, INTERRUPTED, ERROR }
internal data class PerformanceResult(val state: PerformanceState, val timesMs: List<Double> = emptyList())

internal fun performanceGuard(thermal: PhoneThermalStatus?, level: Int?, source: Int): PerformanceState? = when {
    thermal == null -> PerformanceState.THERMAL_UNAVAILABLE
    thermal >= PhoneThermalStatus.MODERATE -> PerformanceState.THERMAL_STOP
    level == null || level !in 0..100 || source < 0 -> PerformanceState.BATTERY_UNAVAILABLE
    level < 20 || source != 0 -> PerformanceState.BATTERY_STOP
    else -> null
}
internal fun performanceMedian(times: List<Double>): Double? =
    times.takeIf { it.size == PERF_ROUNDS && it.all { v -> v.isFinite() && v > 0 && v <= PERF_MAX_ROUND_NS / 1_000_000.0 } }?.sorted()?.get(1)

// Same fixed integer recurrence in every round. No input files or device identifiers.
internal fun performanceBlock(seed: Int, steps: Int): Int {
    var value = seed
    repeat(steps) {
        value = value xor (value shl 13)
        value = value xor (value ushr 17)
        value = value xor (value shl 5)
    }
    return value
}
private data class PerformanceRound(val timeMs: Double, val checksum: Int)
private suspend fun measurePerformanceRound(): PerformanceRound? = withContext(Dispatchers.Default) {
    val start = SystemClock.elapsedRealtimeNanos()
    var value = 0x13579BDF
    var remaining = PERF_STEPS
    while (remaining > 0) {
        currentCoroutineContext().ensureActive()
        if (SystemClock.elapsedRealtimeNanos() - start >= PERF_MAX_ROUND_NS) return@withContext null
        val steps = minOf(remaining, 4096)
        value = performanceBlock(value, steps)
        remaining -= steps
    }
    val elapsed = SystemClock.elapsedRealtimeNanos() - start
    if (elapsed <= 0 || elapsed > PERF_MAX_ROUND_NS) null else PerformanceRound(elapsed / 1_000_000.0, value)
}

internal fun performanceCheckStatus(e: PhoneCheckEvidence): PhoneCheckStatus = when {
    !e.attempted -> PhoneCheckStatus.NOT_DONE
    e.performance?.state == PerformanceState.THERMAL_UNAVAILABLE || e.performance?.state == PerformanceState.BATTERY_UNAVAILABLE -> PhoneCheckStatus.UNAVAILABLE
    e.performance?.state == PerformanceState.COMPLETE && performanceMedian(e.performance.timesMs) != null -> PhoneCheckStatus.OBSERVED
    else -> PhoneCheckStatus.INCOMPLETE
}
private fun perfNumber(en: Boolean, value: Double): String =
    String.format(if (en) Locale.US else Locale.forLanguageTag("ro-RO"), "%.2f", value)
internal fun performanceResultText(en: Boolean, result: PerformanceResult?): String {
    if (result == null) return p(en, "Măsurarea nu a fost pornită.", "Measurement was not started.")
    val label = when (result.state) {
        PerformanceState.RUNNING -> p(en, "Măsurare în curs.", "Measurement in progress.")
        PerformanceState.COMPLETE -> p(en, "Seria a fost finalizată.", "Series completed.")
        PerformanceState.THERMAL_UNAVAILABLE -> p(en, "Starea termică nu este disponibilă; măsurarea nu continuă.", "Thermal status unavailable; measurement does not continue.")
        PerformanceState.THERMAL_STOP -> p(en, "Limitare termică moderată sau mai mare; măsurarea nu continuă.", "Moderate or greater thermal throttling; measurement does not continue.")
        PerformanceState.BATTERY_UNAVAILABLE -> p(en, "Nivelul sau sursa de alimentare nu este disponibilă; măsurarea nu continuă.", "Battery level or power source unavailable; measurement does not continue.")
        PerformanceState.BATTERY_STOP -> p(en, "Este necesar un nivel de cel puțin 20% și telefonul deconectat de la alimentare.", "At least 20% battery and an unplugged phone are required.")
        PerformanceState.TIME_LIMIT -> p(en, "Limita de timp a fost atinsă. Nu este dovada unui defect.", "Time limit reached. This is not evidence of a fault.")
        PerformanceState.INTERRUPTED -> p(en, "Măsurare întreruptă; nicio serie completă.", "Measurement interrupted; no complete series.")
        PerformanceState.ERROR -> p(en, "Seria nu a putut fi finalizată.", "The series could not be completed.")
    }
    val median = if (result.state == PerformanceState.COMPLETE) performanceMedian(result.timesMs) else null
    if (median == null) return label
    return label + "\n" + result.timesMs.mapIndexed { i, ms ->
        p(en, "Runda ", "Round ") + (i + 1) + ": " + perfNumber(en, ms) + " ms"
    }.joinToString("\n") + "\n" + p(en, "Mediană: ", "Median: ") + perfNumber(en, median) + " ms" +
        "\n" + p(en, "Timpul include planificarea Android; compară doar în condiții similare. Nu este un scor al telefonului.",
            "Time includes Android scheduling; compare only under similar conditions. This is not a phone score.")
}

@Composable
internal fun PerformancePhoneCheck(en: Boolean, evidence: PhoneCheckEvidence, onEvidence: (PhoneCheckEvidence) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    val publish by rememberUpdatedState(onEvidence)
    var running by remember { mutableStateOf(false) }
    var finishedRounds by remember { mutableIntStateOf(0) }
    val job = remember { arrayOfNulls<Job>(1) }
    fun complete(result: PerformanceResult) {
        publish(PhoneCheckEvidence(attempted = true, performance = result))
        running = false
    }
    fun interrupt() {
        if (running) {
            job[0]?.cancel()
            complete(PerformanceResult(PerformanceState.INTERRUPTED))
        }
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) interrupt()
        }
        lifecycle?.addObserver(observer)
        onDispose {
            lifecycle?.removeObserver(observer)
            job[0]?.cancel()
        }
    }
    fun guard(): PerformanceState? {
        val battery = readBatteryCheck(context)
        return performanceGuard(battery.batteryReading?.thermalStatus, battery.batteryReading?.level, battery.powerSource)
    }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        job[0] = currentCoroutineContext()[Job]
        val result = try {
            withTimeoutOrNull(4000L) {
                val times = mutableListOf<Double>()
                var expected: Int? = null
                for (i in 0 until PERF_ROUNDS) {
                    if (lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != true)
                        return@withTimeoutOrNull PerformanceResult(PerformanceState.INTERRUPTED)
                    guard()?.let { return@withTimeoutOrNull PerformanceResult(it) }
                    val round = measurePerformanceRound() ?: return@withTimeoutOrNull PerformanceResult(PerformanceState.TIME_LIMIT)
                    guard()?.let { return@withTimeoutOrNull PerformanceResult(it) }
                    if (expected != null && round.checksum != expected)
                        return@withTimeoutOrNull PerformanceResult(PerformanceState.ERROR)
                    expected = round.checksum
                    times += round.timeMs
                    finishedRounds = times.size
                    if (i < PERF_ROUNDS - 1) delay(400L)
                }
                PerformanceResult(PerformanceState.COMPLETE, times.toList())
            } ?: PerformanceResult(PerformanceState.TIME_LIMIT)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            PerformanceResult(PerformanceState.ERROR)
        }
        if (running) complete(result)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(p(en, "Cât durează același calcul?", "How long does the same calculation take?"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = perfNavy)
        Text(p(en, "Telefonul execută de trei ori aceeași sarcină de calcul cu un singur fir. Comparăm timpul scurs, nu frecvența procesorului și nici performanța tuturor aplicațiilor.",
            "The phone runs the same single-thread calculation three times. We compare elapsed time, not processor clock speed or the performance of all apps."), color = perfNavy)
        Text(p(en, "Pornește numai când telefonul nu este cald, este deconectat de la încărcător și are cel puțin 20% baterie. Dacă Android nu raportează starea termică sau indică limitare moderată ori mai mare, nu continuăm. Oprește dacă telefonul se încălzește.",
            "Start only when the phone is not hot, is unplugged and has at least 20% battery. We do not continue if Android cannot report thermal status or reports moderate or greater throttling. Stop if the phone warms up."), color = perfNavy)
        FoniWiseNeonButton(onClick = {
            if (lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
                finishedRounds = 0
                publish(PhoneCheckEvidence(attempted = true, performance = PerformanceResult(PerformanceState.RUNNING)))
                running = true
            }
        }, enabled = !running, modifier = Modifier.fillMaxWidth()) { Text(p(en, "Pornește măsurarea scurtă", "Start short measurement")) }
        if (running) {
            Text(p(en, "Runde finalizate: ", "Rounds completed: ") + finishedRounds + "/3", color = perfNavy)
            LinearProgressIndicator(progress = { finishedRounds / 3f }, modifier = Modifier.fillMaxWidth(), color = perfGreen)
            FoniWiseNeonOutlinedButton(onClick = { interrupt() }, modifier = Modifier.fillMaxWidth()) { Text(p(en, "Oprește măsurarea", "Stop measurement")) }
        }
        evidence.performance?.let { result ->
            Surface(color = perfPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(p(en, "Rezultat", "Result"), fontWeight = FontWeight.Bold, color = perfNavy)
                    Text(performanceResultText(en, result), color = perfNavy)
                    if (result.state == PerformanceState.COMPLETE && performanceMedian(result.timesMs) != null) {
                        val max = result.timesMs.maxOrNull() ?: 1.0
                        result.timesMs.forEachIndexed { index, ms ->
                            Text(p(en, "Runda ", "Round ") + (index + 1) + " — " + perfNumber(en, ms) + " ms", color = perfNavy)
                            LinearProgressIndicator(progress = { (ms / max).toFloat() }, modifier = Modifier.fillMaxWidth(), color = perfGreen, trackColor = Color(0xFFD4E5D2))
                        }
                        Text(p(en, "Bare pe aceeași scară; o bară mai scurtă înseamnă timp mai mic. Prima rundă poate include efecte de încălzire a codului.",
                            "Bars use a shared scale; a shorter bar means less time. The first round may include code warm-up effects."), color = perfNavy, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        if (!running && evidence.attempted) FoniWiseNeonOutlinedButton(onClick = {
            finishedRounds = 0
            publish(PhoneCheckEvidence())
        }, modifier = Modifier.fillMaxWidth()) { Text(p(en, "Resetează rezultatul", "Reset result")) }
        Text(p(en, "Maximum 400 ms pentru fiecare rundă, cu pauze între runde și limită totală de 4 secunde. Nu este test de stres, nu rulează în fundal și nu măsoară GPU, RAM, stocarea sau temperatura procesorului. Lipsa unei limitări raportate nu dovedește răcirea telefonului.",
            "Up to 400 ms per round, with pauses and a 4-second overall limit. This is not a stress test, does not run in the background, and does not measure GPU, RAM, storage or CPU temperature. No reported throttling does not prove that the phone is cool."), style = MaterialTheme.typography.bodySmall, color = perfNavy)
    }
}
