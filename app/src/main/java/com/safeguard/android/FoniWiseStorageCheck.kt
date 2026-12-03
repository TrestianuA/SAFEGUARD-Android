package com.safeguard.android

import android.os.StatFs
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
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.Files
import java.util.Locale
import kotlin.random.Random

private val storageGreen = Color(0xFF087C26)
private val storageNavy = Color(0xFF064D2B)
private val storagePale = Color(0xFFE7F8DB)
private fun st(en: Boolean, ro: String, english: String) = if (en) english else ro
internal const val STORAGE_PROBE_BYTES = 4 * 1024 * 1024
internal const val STORAGE_RESERVE_BYTES = 256L * 1024 * 1024
internal const val STORAGE_PROBE_LIMIT_NS = 6_000_000_000L
internal const val STORAGE_PROBE_NAME = "foniwise-storage-probe-v1.tmp"
private const val STORAGE_BLOCK = 64 * 1024
private val storageProbeLock = Mutex()

internal enum class StorageProbeState {
    RUNNING, COMPLETE, THERMAL_UNAVAILABLE, THERMAL_STOP, BATTERY_UNAVAILABLE, BATTERY_STOP,
    SPACE_UNAVAILABLE, SPACE_LOW, TIME_LIMIT, INTERRUPTED, BUSY, MISMATCH, ERROR, CLEANUP_ERROR
}
internal data class StorageProbeResult(val state: StorageProbeState, val writeNs: Long? = null, val readNs: Long? = null)
internal fun storageSpaceGuard(available: Long?): StorageProbeState? = when {
    available == null || available < 0 -> StorageProbeState.SPACE_UNAVAILABLE
    available < STORAGE_RESERVE_BYTES + STORAGE_PROBE_BYTES -> StorageProbeState.SPACE_LOW
    else -> null
}
internal fun storageRateMiBps(ns: Long?): Double? =
    ns?.takeIf { it in 1..STORAGE_PROBE_LIMIT_NS }?.let { 4.0 * 1_000_000_000.0 / it }
internal fun storageProbeValid(result: StorageProbeResult): Boolean =
    result.state == StorageProbeState.COMPLETE && storageRateMiBps(result.writeNs) != null &&
        storageRateMiBps(result.readNs) != null &&
        result.writeNs!! + result.readNs!! <= STORAGE_PROBE_LIMIT_NS

private class StorageAbort(val state: StorageProbeState) : Exception()

// Only the reserved app-cache filename is accessed. Caller serializes attempts.
internal fun runStorageProbeFile(
    directory: File,
    freeBytes: () -> Long?,
    safety: () -> StorageProbeState?,
    checkActive: () -> Unit,
    nowNs: () -> Long
): StorageProbeResult {
    val file = File(directory, STORAGE_PROBE_NAME)
    var owned = false
    var cleanupFailed = false
    var result = StorageProbeResult(StorageProbeState.ERROR)
    val started = nowNs()
    fun check() {
        checkActive()
        val elapsed = nowNs() - started
        if (elapsed < 0 || elapsed >= STORAGE_PROBE_LIMIT_NS) throw StorageAbort(StorageProbeState.TIME_LIMIT)
    }
    fun guard() {
        check()
        safety()?.let { throw StorageAbort(it) }
        check()
    }
    try {
        check()
        if (Files.isSymbolicLink(file.toPath())) throw StorageAbort(StorageProbeState.CLEANUP_ERROR)
        if (file.exists() && (!file.isFile || !file.delete())) throw StorageAbort(StorageProbeState.CLEANUP_ERROR)
        guard()
        storageSpaceGuard(freeBytes())?.let { throw StorageAbort(it) }
        check()
        val payload = Random(314159).nextBytes(STORAGE_PROBE_BYTES)
        val readback = ByteArray(STORAGE_PROBE_BYTES)
        guard()
        if (!file.createNewFile()) throw StorageAbort(StorageProbeState.ERROR)
        owned = true
        val wStart = nowNs()
        FileOutputStream(file).use { output ->
            var offset = 0
            while (offset < payload.size) {
                check()
                val count = minOf(STORAGE_BLOCK, payload.size - offset)
                output.write(payload, offset, count)
                offset += count
            }
            check()
            output.fd.sync()
            check()
        }
        val writeNs = nowNs() - wStart
        guard()
        val rStart = nowNs()
        FileInputStream(file).use { input ->
            var offset = 0
            while (offset < readback.size) {
                check()
                val count = input.read(readback, offset, minOf(STORAGE_BLOCK, readback.size - offset))
                if (count <= 0) throw StorageAbort(StorageProbeState.MISMATCH)
                offset += count
            }
            if (input.read() != -1) throw StorageAbort(StorageProbeState.MISMATCH)
        }
        val readNs = nowNs() - rStart
        check()
        if (!payload.contentEquals(readback)) throw StorageAbort(StorageProbeState.MISMATCH)
        guard()
        val complete = StorageProbeResult(StorageProbeState.COMPLETE, writeNs, readNs)
        result = if (storageProbeValid(complete)) complete else StorageProbeResult(StorageProbeState.TIME_LIMIT)
    } catch (cancel: CancellationException) {
        throw cancel
    } catch (abort: StorageAbort) {
        result = StorageProbeResult(abort.state)
    } catch (_: Exception) {
        result = StorageProbeResult(StorageProbeState.ERROR)
    } finally {
        if (owned) cleanupFailed = runCatching { file.exists() && !file.delete() }.getOrDefault(true)
    }
    return if (cleanupFailed) StorageProbeResult(StorageProbeState.CLEANUP_ERROR) else result
}

private fun storageSafety(context: android.content.Context): StorageProbeState? {
    val battery = readBatteryCheck(context)
    return when (performanceGuard(battery.batteryReading?.thermalStatus, battery.batteryReading?.level, battery.powerSource)) {
        PerformanceState.THERMAL_UNAVAILABLE -> StorageProbeState.THERMAL_UNAVAILABLE
        PerformanceState.THERMAL_STOP -> StorageProbeState.THERMAL_STOP
        PerformanceState.BATTERY_UNAVAILABLE -> StorageProbeState.BATTERY_UNAVAILABLE
        PerformanceState.BATTERY_STOP -> StorageProbeState.BATTERY_STOP
        null -> null
        else -> StorageProbeState.ERROR
    }
}
private suspend fun measureStorageProbe(context: android.content.Context): StorageProbeResult = withContext(Dispatchers.IO) {
    if (!storageProbeLock.tryLock()) return@withContext StorageProbeResult(StorageProbeState.BUSY)
    try {
        val scope = currentCoroutineContext()
        val dir = context.cacheDir
        runStorageProbeFile(dir,
            freeBytes = { runCatching { StatFs(dir.absolutePath).availableBytes }.getOrNull() },
            safety = { storageSafety(context) },
            checkActive = { scope.ensureActive() },
            nowNs = { SystemClock.elapsedRealtimeNanos() })
    } finally {
        storageProbeLock.unlock()
    }
}
internal fun storageProbeCheckStatus(e: PhoneCheckEvidence): PhoneCheckStatus = when {
    !e.attempted -> PhoneCheckStatus.NOT_DONE
    e.storageProbe?.state in listOf(StorageProbeState.THERMAL_UNAVAILABLE, StorageProbeState.BATTERY_UNAVAILABLE, StorageProbeState.SPACE_UNAVAILABLE) -> PhoneCheckStatus.UNAVAILABLE
    e.storageProbe?.state in listOf(StorageProbeState.MISMATCH, StorageProbeState.ERROR, StorageProbeState.CLEANUP_ERROR) -> PhoneCheckStatus.REVIEW
    e.storageProbe?.let { storageProbeValid(it) } == true -> PhoneCheckStatus.OBSERVED
    else -> PhoneCheckStatus.INCOMPLETE
}
private fun storageNumber(en: Boolean, value: Double): String =
    String.format(if (en) Locale.US else Locale.forLanguageTag("ro-RO"), "%.2f", value)
internal fun storageProbeResultText(en: Boolean, result: StorageProbeResult?): String {
    if (result == null) return st(en, "Măsurarea nu a fost pornită.", "Measurement was not started.")
    val label = when (result.state) {
        StorageProbeState.RUNNING -> st(en, "Măsurare în curs.", "Measurement in progress.")
        StorageProbeState.COMPLETE -> st(en, "Conținutul recitit corespunde; fișierul temporar a fost eliminat.", "Readback content matches; the temporary file was removed.")
        StorageProbeState.THERMAL_UNAVAILABLE -> st(en, "Starea termică nu este disponibilă.", "Thermal status unavailable.")
        StorageProbeState.THERMAL_STOP -> st(en, "Limitare termică moderată sau mai mare; măsurarea a fost oprită.", "Moderate or greater thermal throttling; measurement stopped.")
        StorageProbeState.BATTERY_UNAVAILABLE -> st(en, "Nivelul sau sursa de alimentare nu este disponibilă.", "Battery level or power source unavailable.")
        StorageProbeState.BATTERY_STOP -> st(en, "Este necesar cel puțin 20% baterie și încărcător deconectat.", "At least 20% battery and unplugged power required.")
        StorageProbeState.SPACE_UNAVAILABLE -> st(en, "Spațiul liber nu poate fi citit.", "Free space cannot be read.")
        StorageProbeState.SPACE_LOW -> st(en, "Spațiu insuficient pentru rezerva de siguranță; nu s-a pornit scrierea.", "Insufficient space for safety reserve; writing was not started.")
        StorageProbeState.TIME_LIMIT -> st(en, "Limita de timp a fost atinsă; nu este dovada unui defect.", "Time limit reached; not evidence of a fault.")
        StorageProbeState.INTERRUPTED -> st(en, "Măsurare întreruptă. Eliminarea fișierului este încercată la oprirea operației.", "Measurement interrupted. File removal is attempted when the operation stops.")
        StorageProbeState.BUSY -> st(en, "O operație anterioară se încheie; nu se pornește alta.", "A previous operation is finishing; another will not start.")
        StorageProbeState.MISMATCH -> st(en, "Conținutul recitit nu a corespuns. Repetă verificarea; nu este un diagnostic.", "Readback content did not match. Repeat the check; this is not a diagnosis.")
        StorageProbeState.ERROR -> st(en, "Operația nu a putut fi finalizată.", "The operation could not be completed.")
        StorageProbeState.CLEANUP_ERROR -> st(en, "Eliminarea fișierului temporar nu a fost confirmată. O nouă încercare nu scrie dacă nu poate elimina fișierul propriu rămas.", "Temporary file removal could not be confirmed. A new attempt will not write if the remaining app-owned file cannot be removed.")
    }
    if (!storageProbeValid(result)) return if (result.state == StorageProbeState.COMPLETE)
        st(en, "Date de măsurare incomplete.", "Incomplete measurement data.") else label
    return label + "\n" + st(en, "Scriere cu sincronizare: ", "Write with sync: ") + storageNumber(en, storageRateMiBps(result.writeNs)!!) + " MiB/s (" + storageNumber(en, result.writeNs!! / 1_000_000.0) + " ms)" +
        "\n" + st(en, "Recitire imediată: ", "Immediate readback: ") + storageNumber(en, storageRateMiBps(result.readNs)!!) + " MiB/s (" + storageNumber(en, result.readNs!! / 1_000_000.0) + " ms)" +
        "\n" + st(en, "Citirea poate folosi memoria cache. Rezultatele nu reprezintă viteza brută a cipului.", "Reading may use the cache. Results do not represent raw chip speed.")
}

@Composable
internal fun StoragePhoneCheck(en: Boolean, evidence: PhoneCheckEvidence, onEvidence: (PhoneCheckEvidence) -> Unit) {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    val publish by rememberUpdatedState(onEvidence)
    var running by remember { mutableStateOf(false) }
    val job = remember { arrayOfNulls<Job>(1) }
    fun complete(result: StorageProbeResult) {
        publish(PhoneCheckEvidence(attempted = true, storageProbe = result))
        running = false
    }
    fun interrupt() {
        if (running) {
            job[0]?.cancel()
            complete(StorageProbeResult(StorageProbeState.INTERRUPTED))
        }
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) interrupt() }
        lifecycle?.addObserver(observer)
        onDispose {
            lifecycle?.removeObserver(observer)
            job[0]?.cancel()
        }
    }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        job[0] = currentCoroutineContext()[Job]
        val result = try {
            if (lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != true) StorageProbeResult(StorageProbeState.INTERRUPTED)
            else measureStorageProbe(context)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            StorageProbeResult(StorageProbeState.ERROR)
        }
        if (running) complete(result)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(st(en, "Scriere și recitire controlată", "Controlled write and readback"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = storageNavy)
        Text(st(en, "Se scrie o singură dată un fișier de test de 4 MiB (4.194.304 octeți) în memoria cache privată a aplicației, se recitește și se compară conținutul. Nu accesăm fișierele tale.",
            "One 4 MiB (4,194,304 bytes) test file is written in the app's private cache, read back and checked. We do not access your files."), color = storageNavy)
        Text(st(en, "Pornim numai cu cel puțin 256 MiB rezervă după scriere, baterie de minimum 20%, fără încărcător și cu stare termică Android sub limitare moderată. Nu porni dacă telefonul este cald.",
            "We start only with at least 256 MiB reserve after writing, at least 20% battery, unplugged and Android thermal status below moderate throttling. Do not start if the phone is hot."), color = storageNavy)
        FoniWiseNeonButton(onClick = {
            if (lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
                publish(PhoneCheckEvidence(attempted = true, storageProbe = StorageProbeResult(StorageProbeState.RUNNING)))
                running = true
            }
        }, enabled = !running, modifier = Modifier.fillMaxWidth()) { Text(st(en, "Pornește analiza stocării", "Start storage analysis")) }
        if (running) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = storageGreen)
            FoniWiseNeonOutlinedButton(onClick = { interrupt() }, modifier = Modifier.fillMaxWidth()) { Text(st(en, "Oprește măsurarea", "Stop measurement")) }
        }
        evidence.storageProbe?.let { result ->
            Surface(color = storagePale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(st(en, "Rezultat", "Result"), fontWeight = FontWeight.Bold, color = storageNavy)
                    Text(storageProbeResultText(en, result), color = storageNavy)
                    if (storageProbeValid(result)) {
                        val write = storageRateMiBps(result.writeNs)!!
                        val read = storageRateMiBps(result.readNs)!!
                        val max = maxOf(write, read)
                        listOf(st(en, "Scriere cu sincronizare", "Write with sync") to write,
                            st(en, "Recitire imediată", "Immediate readback") to read).forEach { (label, rate) ->
                            Text(label + " — " + storageNumber(en, rate) + " MiB/s", color = storageNavy)
                            LinearProgressIndicator(progress = { (rate / max).toFloat() }, modifier = Modifier.fillMaxWidth(), color = storageGreen, trackColor = Color(0xFFD4E5D2))
                        }
                        Text(st(en, "Bare pe aceeași scară de viteză; 1 MiB = 1.048.576 octeți. Citirea și scrierea nu au aceeași metodă, deoarece scrierea include sincronizarea.",
                            "Bars use the same throughput scale; 1 MiB = 1,048,576 bytes. Reading and writing use different methods because writing includes sync."), color = storageNavy, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        if (!running && evidence.attempted) FoniWiseNeonOutlinedButton(onClick = { publish(PhoneCheckEvidence()) }, modifier = Modifier.fillMaxWidth()) {
            Text(st(en, "Resetează rezultatul", "Reset result"))
        }
        Text(st(en, "Limita de 6 secunde este verificată între operații; o operație I/O blocată nu poate fi întreruptă instantaneu. La oprire sau ieșire se încearcă eliminarea fișierului, iar o încercare ulterioară elimină doar fișierul propriu rămas. Nu se măsoară uzura, sănătatea cipului, toate zonele de stocare sau viteza maximă.",
            "The 6-second limit is checked between operations; blocked I/O cannot be interrupted instantly. On stopping or leaving, removal is attempted, and a later attempt removes only the remaining app-owned file. Wear, chip health, all storage areas and maximum speed are not measured."), style = MaterialTheme.typography.bodySmall, color = storageNavy)
    }
}
