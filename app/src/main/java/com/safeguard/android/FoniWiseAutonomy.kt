package com.safeguard.android

import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs

private val autonomyNavy = Color(0xFF064D2B)
private val autonomyGreen = Color(0xFF087C26)
private val autonomyPale = Color(0xFFE7F8DB)
private fun at(en: Boolean, ro: String, english: String) = if (en) english else ro

internal data class AutonomyRun(val samples: Int, val valid: Int, val unplugged: Boolean,
    val dischargeOnly: Boolean, val meanMa: Double?, val minLevel: Int?, val maxLevel: Int?,
    val minTemp: Double?, val maxTemp: Double?, val finishedAt: Long, val durationMs: Long)

internal fun autonomyRun(readings: List<PhoneCheckEvidence>, finishedAt: Long, durationMs: Long): AutonomyRun {
    val currents = readings.mapNotNull { it.batteryReading?.currentMa?.takeIf { v -> v.isFinite() } }
    val levels = readings.mapNotNull { it.batteryReading?.level }
    val temperatures = readings.mapNotNull { it.batteryReading?.temperatureC }
    return AutonomyRun(readings.size, currents.size,
        readings.isNotEmpty() && readings.all { it.powerSource == 0 && it.chargeState == PhoneChargeState.DISCONNECTED },
        currents.isNotEmpty() && currents.all { it < 0.0 },
        currents.takeIf { it.isNotEmpty() }?.map { -it }?.average(),
        levels.minOrNull().takeIf { levels.size == readings.size },
        levels.maxOrNull().takeIf { levels.size == readings.size },
        temperatures.minOrNull().takeIf { temperatures.size == readings.size },
        temperatures.maxOrNull().takeIf { temperatures.size == readings.size }, finishedAt, durationMs)
}

internal enum class AutonomyLimit { INCOMPLETE, POWER, CURRENT, LEVEL, TEMPERATURE, TIME, CONDITIONS }
internal fun autonomyRunLimit(run: AutonomyRun): AutonomyLimit? = when {
    run.samples != 30 || run.valid < 24 || run.durationMs !in 55000L..75000L -> AutonomyLimit.INCOMPLETE
    !run.unplugged -> AutonomyLimit.POWER
    !run.dischargeOnly || run.meanMa == null || !run.meanMa.isFinite() || run.meanMa < 10.0 -> AutonomyLimit.CURRENT
    run.minLevel == null || run.maxLevel == null || run.minLevel !in 0..100 || run.maxLevel !in 0..100 ||
        run.maxLevel - run.minLevel !in 0..5 -> AutonomyLimit.LEVEL
    run.minTemp == null || run.maxTemp == null || !run.minTemp.isFinite() || !run.maxTemp.isFinite() ||
        run.maxTemp - run.minTemp !in 0.0..3.0 -> AutonomyLimit.TEMPERATURE
    else -> null
}
internal data class AutonomyComparison(val limit: AutonomyLimit?, val differenceMa: Double? = null, val reductionPercent: Double? = null)
internal fun autonomyCompare(before: AutonomyRun, after: AutonomyRun, conditionsConfirmed: Boolean): AutonomyComparison {
    val limit = autonomyRunLimit(before) ?: autonomyRunLimit(after)
    if (limit != null) return AutonomyComparison(limit)
    if (!conditionsConfirmed) return AutonomyComparison(AutonomyLimit.CONDITIONS)
    if (after.finishedAt - before.finishedAt !in 55000L..600000L) return AutonomyComparison(AutonomyLimit.TIME)
    if (maxOf(before.maxLevel!!, after.maxLevel!!) - minOf(before.minLevel!!, after.minLevel!!) > 5)
        return AutonomyComparison(AutonomyLimit.LEVEL)
    if (maxOf(before.maxTemp!!, after.maxTemp!!) - minOf(before.minTemp!!, after.minTemp!!) > 3.0)
        return AutonomyComparison(AutonomyLimit.TEMPERATURE)
    val difference = before.meanMa!! - after.meanMa!!
    return AutonomyComparison(null, difference, difference / before.meanMa * 100.0)
}
internal enum class AutonomyAction { DISPLAY, BATTERY_SAVER, APP_USAGE }
internal class AutonomySession {
    var before by mutableStateOf<AutonomyRun?>(null)
        private set
    var after by mutableStateOf<AutonomyRun?>(null)
        private set
    var action by mutableStateOf<AutonomyAction?>(null)
        private set
    var confirmed by mutableStateOf(false)
        private set
    fun saveBaseline(run: AutonomyRun) { clear(); before = run }
    fun choose(value: AutonomyAction) { action = value; confirmed = false; after = null }
    fun confirm(value: Boolean) { confirmed = value; if (!value) after = null }
    fun beginAfter() { after = null }
    fun saveAfter(run: AutonomyRun) { if (before != null && action != null && confirmed) after = run }
    fun clear() { before = null; after = null; action = null; confirmed = false }
}
internal fun autonomyLimitLabel(en: Boolean, limit: AutonomyLimit): String = when (limit) {
    AutonomyLimit.INCOMPLETE -> at(en, "Serie incompletă, prea puține citiri valide sau durată necorespunzătoare.", "Incomplete series, too few valid readings or unsuitable duration.")
    AutonomyLimit.POWER -> at(en, "Alimentare externă prezentă sau necunoscută. Deconectează încărcătorul.", "External power present or unknown. Disconnect the charger.")
    AutonomyLimit.CURRENT -> at(en, "Curentul de descărcare este insuficient, neclar sau indisponibil.", "Discharge current is too low, unclear or unavailable.")
    AutonomyLimit.LEVEL -> at(en, "Nivelurile bateriei lipsesc sau diferă cu peste 5 puncte procentuale.", "Battery levels are missing or differ by more than 5 percentage points.")
    AutonomyLimit.TEMPERATURE -> at(en, "Temperaturile lipsesc sau diferă cu peste 3 °C.", "Temperatures are missing or differ by more than 3 °C.")
    AutonomyLimit.TIME -> at(en, "Seriile sunt prea îndepărtate în timp. Reia măsurarea inițială.", "The series are too far apart in time. Repeat the baseline.")
    AutonomyLimit.CONDITIONS -> at(en, "Condițiile comparabile nu au fost confirmate.", "Comparable conditions were not confirmed.")
}
private fun actionLabel(en: Boolean, action: AutonomyAction): String = when (action) {
    AutonomyAction.DISPLAY -> at(en, "Redu luminozitatea la un nivel confortabil", "Reduce brightness to a comfortable level")
    AutonomyAction.BATTERY_SAVER -> at(en, "Încearcă economisirea energiei", "Try battery saver")
    AutonomyAction.APP_USAGE -> at(en, "Verifică o aplicație cu consum ridicat", "Review one high-usage app")
}
private fun actionAdvice(en: Boolean, action: AutonomyAction): String = when (action) {
    AutonomyAction.DISPLAY -> at(en, "Păstrează ecranul lizibil. Modifică numai luminozitatea; nu schimba celelalte setări.", "Keep the screen readable. Change only brightness; leave other settings unchanged.")
    AutonomyAction.BATTERY_SAVER -> at(en, "Economisirea energiei poate întârzia sincronizări și notificări sau limita performanța. Activeaz-o doar dacă îți este utilă.", "Battery saver may delay sync and notifications or limit performance. Enable it only if useful to you.")
    AutonomyAction.APP_USAGE -> at(en, "În setările bateriei, caută o aplicație neesențială cu consum ridicat. Modifică o singură opțiune permisă de Android. Nu restricționa aplicații necesare apelurilor, alarmelor sau securității.", "In battery settings, find one nonessential app with high usage. Change one Android-supported option. Do not restrict apps needed for calls, alarms or security.")
}
private fun num(en: Boolean, value: Double?) = value?.let {
    String.format(if (en) Locale.US else Locale.forLanguageTag("ro-RO"), "%.1f", it)
} ?: at(en, "Indisponibil", "Unavailable")

@Composable
internal fun FoniWiseAutonomyPage(en: Boolean, session: AutonomySession, onBack: () -> Unit,
    onLesson: () -> Unit, onSettings: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    var phase by remember { mutableIntStateOf(0) } // 1 baseline, 2 after
    var progress by remember { mutableIntStateOf(0) }
    var interrupted by remember { mutableStateOf(false) }
    var thermalInterrupted by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }
    val before = session.before
    val after = session.after
    val action = session.action
    val running = phase != 0
    fun stop() { if (phase != 0) { interrupted = true; phase = 0 } }
    BackHandler { stop(); onBack() }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) stop() }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    LaunchedEffect(phase) {
        val runPhase = phase
        if (runPhase == 0) return@LaunchedEffect
        val started = SystemClock.elapsedRealtime()
        val readings = mutableListOf<PhoneCheckEvidence>()
        for (i in 0 until 30) {
            if (phase != runPhase || lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != true) {
                stop(); return@LaunchedEffect
            }
            val fresh = readBatteryCheck(context)
            if (thermalNeedsStop(fresh.batteryReading?.thermalStatus)) {
                thermalInterrupted = true; stop(); return@LaunchedEffect
            }
            readings.add(fresh)
            progress = readings.size
            if (i < 29) delay(2000L)
        }
        val finished = SystemClock.elapsedRealtime()
        val run = autonomyRun(readings, finished, finished - started)
        if (phase == runPhase) {
            if (runPhase == 1) session.saveBaseline(run) else session.saveAfter(run)
            phase = 0
        }
    }
    fun start(value: Int) {
        if (running || lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != true) return
        if (value == 1) session.clear() else session.beginAfter()
        progress = 0; interrupted = false; thermalInterrupted = false; phase = value
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FoniWiseNeonTextButton(onClick = { stop(); onBack() }) { Text(at(en, "Înapoi", "Back")) }
        Text(at(en, "Asistent pentru autonomie", "Battery life assistant"), style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold, color = autonomyNavy)
        Text(at(en, "Măsoară consumul, schimbă un singur lucru și verifică diferența.", "Measure discharge, change one thing, and check the difference."))
        Text(at(en, "Deconectează alimentarea. Păstrează telefonul în același loc, ecranul aprins și aceeași sarcină; nu utiliza alte aplicații în timpul măsurării.", "Unplug power. Keep the phone in the same place, the screen on and the same workload; do not use other apps during measurement."))
        if (running) {
            Surface(color = autonomyPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(at(en, "Măsurare în curs", "Measuring"), fontWeight = FontWeight.Bold, color = autonomyNavy)
                    LinearProgressIndicator(progress = { progress / 30f }, modifier = Modifier.fillMaxWidth())
                    Text("$progress/30", color = autonomyNavy)
                    FoniWiseNeonOutlinedButton(onClick = { stop() }) { Text(at(en, "Oprește", "Stop")) }
                }
            }
        } else {
            if (thermalInterrupted) Text(at(en, "Oprit din cauza limitării termice severe sau mai ridicate. Seria nu a fost salvată. Lasă telefonul să se răcească natural; nu repeta cât timp este fierbinte.", "Stopped due to severe or higher thermal throttling. The series was not saved. Let the phone cool naturally; do not repeat while it is hot."), color = autonomyNavy)
            else if (interrupted) Text(at(en, "Măsurarea a fost întreruptă; seria nu a fost salvată.", "Measurement was interrupted; the series was not saved."), color = autonomyNavy)
            FoniWiseNeonButton(onClick = { start(1) }, enabled = lifecycle != null, modifier = Modifier.fillMaxWidth()) {
                Text(if (before == null) at(en, "1. Măsoară înainte", "1. Measure before") else at(en, "Reia măsurarea inițială (șterge comparația)", "Repeat baseline (clears comparison)"))
            }
            if (before != null) {
                val baselineLimit = autonomyRunLimit(before)
                Text(at(en, "Înainte: ", "Before: ") + num(en, before.meanMa) + " mA · " + before.valid + "/30",
                    fontWeight = FontWeight.Bold, color = autonomyNavy)
                if (baselineLimit != null) Text(autonomyLimitLabel(en, baselineLimit), color = autonomyNavy)
                else {
                    FoniWiseNeonOutlinedButton(onClick = onLesson, modifier = Modifier.fillMaxWidth()) { Text(at(en, "2. Înțelege bateria — deschide lecția", "2. Understand the battery — open lesson")) }
                    Text(at(en, "Revino din lecție cu Înapoi; măsurarea inițială rămâne în memoria sesiunii.", "Use Back from the lesson; the baseline stays in session memory."), style = MaterialTheme.typography.bodySmall)
                    Text(at(en, "3. Alege o singură modificare", "3. Choose one change"), fontWeight = FontWeight.Bold)
                    AutonomyAction.entries.forEach { option ->
                        FoniWiseNeonFilterChip(selected = action == option, onClick = { session.choose(option) },
                            label = { Text(actionLabel(en, option)) }, modifier = Modifier.fillMaxWidth())
                    }
                    if (action != null) {
                        Text(actionAdvice(en, action))
                        FoniWiseNeonOutlinedButton(onClick = { onSettings(when (action) {
                            AutonomyAction.DISPLAY -> Settings.ACTION_DISPLAY_SETTINGS
                            AutonomyAction.BATTERY_SAVER -> Settings.ACTION_BATTERY_SAVER_SETTINGS
                            AutonomyAction.APP_USAGE -> "android.intent.action.POWER_USAGE_SUMMARY"
                        }) }, modifier = Modifier.fillMaxWidth()) { Text(at(en, "Deschide setările Android", "Open Android settings")) }
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                            value = session.confirmed, role = Role.Checkbox, onValueChange = { session.confirm(it) }),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Box(Modifier.size(48.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                Checkbox(checked = session.confirmed, onCheckedChange = null)
                            }
                            Text(at(en, "Am aplicat doar modificarea aleasă; restul condițiilor sunt comparabile.", "I applied only the selected change; other conditions are comparable."), modifier = Modifier.weight(1f))
                        }
                        FoniWiseNeonButton(onClick = { start(2) }, enabled = session.confirmed && lifecycle != null, modifier = Modifier.fillMaxWidth()) {
                            Text(at(en, "4. Măsoară după", "4. Measure after"))
                        }
                    }
                }
            }
            if (before != null && after != null) {
                val comparison = autonomyCompare(before, after, session.confirmed)
                Text(at(en, "După: ", "After: ") + num(en, after.meanMa) + " mA · " + after.valid + "/30", fontWeight = FontWeight.Bold, color = autonomyNavy)
                Surface(color = autonomyPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(at(en, "Comparație orientativă", "Indicative comparison"), fontWeight = FontWeight.Bold, color = autonomyNavy)
                        val limit = comparison.limit
                        if (limit != null) Text(autonomyLimitLabel(en, limit), color = autonomyNavy)
                        else {
                            val difference = comparison.differenceMa!!
                            val scale = maxOf(before.meanMa!!, after.meanMa!!)
                            Text(at(en, "Înainte", "Before") + ": " + num(en, before.meanMa) + " mA", color = autonomyNavy)
                            LinearProgressIndicator(progress = { (before.meanMa / scale).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(), color = autonomyNavy, trackColor = Color(0xFFD4DED3))
                            Text(at(en, "După", "After") + ": " + num(en, after.meanMa) + " mA", color = autonomyNavy)
                            LinearProgressIndicator(progress = { (after.meanMa / scale).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(), color = if (difference > 0) autonomyGreen else autonomyNavy, trackColor = Color(0xFFD4DED3))
                            Text(at(en, "Diferență înainte − după: ", "Before − after difference: ") + num(en, difference) + " mA", color = autonomyNavy)
                            Text(at(en, "Reducere relativă (semn negativ = creștere): ", "Relative reduction (negative = increase): ") + num(en, comparison.reductionPercent) + "%", fontWeight = FontWeight.Bold, color = if (difference > 0) autonomyGreen else autonomyNavy)
                            Text(at(en, "Valabilă doar pentru aceste intervale. Repetă pentru a verifica dacă diferența se menține; nu demonstrează singură o relație cauzală.", "Applies only to these intervals. Repeat to see if the difference persists; it does not alone establish causation."), color = autonomyNavy)
                        }
                    }
                }
            }
            if (before != null) FoniWiseNeonOutlinedButton(onClick = { session.clear(); interrupted = false; thermalInterrupted = false }, modifier = Modifier.fillMaxWidth()) {
                Text(at(en, "Șterge comparația", "Clear comparison"))
            }
        }
        FoniWiseNeonTextButton(onClick = { showDetails = !showDetails }) { Text(if (showDetails) at(en, "Ascunde detaliile", "Hide details") else at(en, "Află mai multe — metodă și limite", "Learn more — method and limits")) }
        if (showDetails) Text(at(en, "Folosim 30 citiri la aproximativ 2 secunde, minimum 24 valori valide, 55–75 s, fără alimentare, numai curent negativ cu medie de descărcare de minimum 10 mA. Intervalul nivelurilor trebuie să fie cel mult 5 puncte procentuale, al temperaturilor cel mult 3 °C, iar seriile la cel mult 10 minute distanță. Aceste praguri sunt reguli orientative de comparabilitate, nu standarde de diagnostic. Telefonul poate raporta valori întârziate sau indisponibile; sarcina și setările sunt confirmate de tine, nu verificate automat.", "We use 30 readings approximately 2 seconds apart, at least 24 valid values, 55–75 s, no external power, negative current only with mean discharge at least 10 mA. Level range must be at most 5 percentage points, temperature range at most 3 °C, and series at most 10 minutes apart. These are indicative comparability rules, not diagnostic standards. Readings may be delayed or unavailable; you confirm workload and settings, not the app."))
        Text(at(en, "Nu repară bateria și nu estimează autonomia zilnică. Nu schimbă setări automat. Datele rămân temporar în memoria procesului, fără salvare sau transmitere; le poți șterge oricând.", "Does not repair the battery or estimate daily runtime. Does not change settings automatically. Data stays temporarily in process memory, without saving or transmission; you can clear it at any time."), style = MaterialTheme.typography.bodySmall)
    }
}
