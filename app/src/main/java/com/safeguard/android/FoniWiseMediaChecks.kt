package com.safeguard.android

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sqrt
import java.util.Locale

private val mediaGreen = Color(0xFF087C26)
private val mediaNavy = Color(0xFF064D2B)
private val mediaPale = Color(0xFFE7F8DB)
private fun m(en: Boolean, ro: String, english: String) = if (en) english else ro
internal enum class PhoneBluetoothState { NO_FEATURE, PERMISSION_DENIED, OFF, TRANSITION, ON_NO_AUDIO_PROFILE, AUDIO_PROFILE_CONNECTED, UNKNOWN }
internal fun classifyPhoneBluetooth(supported: Boolean, permission: Boolean, adapterState: Int?, connectedAudio: Boolean?): PhoneBluetoothState = when {
    !supported -> PhoneBluetoothState.NO_FEATURE
    !permission -> PhoneBluetoothState.PERMISSION_DENIED
    adapterState == BluetoothAdapter.STATE_OFF -> PhoneBluetoothState.OFF
    adapterState == BluetoothAdapter.STATE_TURNING_ON || adapterState == BluetoothAdapter.STATE_TURNING_OFF -> PhoneBluetoothState.TRANSITION
    adapterState != BluetoothAdapter.STATE_ON || connectedAudio == null -> PhoneBluetoothState.UNKNOWN
    connectedAudio -> PhoneBluetoothState.AUDIO_PROFILE_CONNECTED
    else -> PhoneBluetoothState.ON_NO_AUDIO_PROFILE
}
internal fun bluetoothCheckStatus(e: PhoneCheckEvidence): PhoneCheckStatus = when {
    !e.attempted -> PhoneCheckStatus.NOT_DONE
    e.bluetoothState == PhoneBluetoothState.NO_FEATURE || e.bluetoothState == PhoneBluetoothState.PERMISSION_DENIED -> PhoneCheckStatus.UNAVAILABLE
    e.observation == 1 -> PhoneCheckStatus.REVIEW
    e.bluetoothState == PhoneBluetoothState.AUDIO_PROFILE_CONNECTED && e.observation == 0 -> PhoneCheckStatus.OBSERVED
    else -> PhoneCheckStatus.INCOMPLETE
}
internal fun microphoneCheckStatus(e: PhoneCheckEvidence): PhoneCheckStatus = when {
    !e.attempted -> PhoneCheckStatus.NOT_DONE
    e.available == 0 || e.permissionDenied -> PhoneCheckStatus.UNAVAILABLE
    e.observation == 1 || e.mediaError -> PhoneCheckStatus.REVIEW
    e.audioSamples > 0 && e.audioPeak > 0 && e.accepted && e.observation == 0 -> PhoneCheckStatus.OBSERVED
    else -> PhoneCheckStatus.INCOMPLETE
}
internal enum class MediaConfirmationStep { BLUETOOTH_OBSERVATION, MICROPHONE_PLAYBACK, MICROPHONE_OBSERVATION }

// Guidance only: never changes the evidence or the classification of a test.
internal fun mediaConfirmationStep(id: Int?, e: PhoneCheckEvidence): MediaConfirmationStep? {
    if (!e.attempted || e.skipped || e.permissionDenied || e.mediaError) return null
    return when {
        id == 10 && e.bluetoothState == PhoneBluetoothState.AUDIO_PROFILE_CONNECTED && e.observation !in 0..2 ->
            MediaConfirmationStep.BLUETOOTH_OBSERVATION
        id == 11 && e.available > 0 && e.audioSamples > 0 && !e.accepted ->
            MediaConfirmationStep.MICROPHONE_PLAYBACK
        id == 11 && e.available > 0 && e.audioSamples > 0 && e.accepted && e.observation !in 0..2 ->
            MediaConfirmationStep.MICROPHONE_OBSERVATION
        else -> null
    }
}

internal fun mediaConfirmationMessage(en: Boolean, step: MediaConfirmationStep): String = when (step) {
    MediaConfirmationStep.BLUETOOTH_OBSERVATION -> m(en,
        "Profilul audio este conectat. După ce asculți un sunet cunoscut, alege «Accesoriul redă sunet», «Am observat o problemă» sau «Nu sunt sigur».",
        "The audio profile is connected. After listening to familiar audio, choose “Accessory plays audio”, “I observed a problem” or “Not sure”.")
    MediaConfirmationStep.MICROPHONE_PLAYBACK -> m(en,
        "Sunetul a fost captat. Apasă «Ascultă înregistrarea» și așteaptă terminarea redării, apoi alege ce ai observat.",
        "Audio was captured. Tap “Play recording” and wait for playback to finish, then choose what you observed.")
    MediaConfirmationStep.MICROPHONE_OBSERVATION -> m(en,
        "Redarea s-a terminat. Alege «Vocea se aude clar», «Sunet absent sau neclar» sau «Nu sunt sigur».",
        "Playback has finished. Choose “Voice is clear”, “Sound absent or unclear” or “Not sure”.")
}

internal fun pcmPeak(samples: ShortArray, length: Int): Int {
    var peak = 0
    for (i in 0 until length.coerceIn(0, samples.size)) peak = maxOf(peak, abs(samples[i].toInt()))
    return peak
}
internal fun peakPercent(peak: Int): Int = (peak.coerceIn(0, 32768) * 100 / 32768)

// Derived digital statistics only: no audio or temporal envelope in the session report.
internal data class MicrophoneSignalSummary(val rmsPercent: Double, val fullScaleSamples: Int, val samples: Int)
internal fun microphoneSignalSummary(samples: ShortArray, length: Int): MicrophoneSignalSummary? {
    val n = length.coerceIn(0, samples.size)
    if (n == 0) return null
    var energy = 0.0
    var extremes = 0
    for (i in 0 until n) {
        val v = samples[i].toInt()
        energy += v.toDouble() * v
        if (v == -32768 || v == 32767) extremes++
    }
    return MicrophoneSignalSummary(sqrt(energy / n) * 100.0 / 32768.0, extremes, n)
}

internal data class MicrophoneEnvelope(val low: Int, val high: Int)
// PCM sample time, not UI polling time. Include the final partial window.
internal fun microphoneEnvelope(samples: ShortArray, length: Int): List<MicrophoneEnvelope> {
    val n = length.coerceIn(0, minOf(samples.size, MAX_SAMPLES))
    return (0 until n step 1600).map { start ->
        var low = 32767
        var high = -32768
        for (i in start until minOf(start + 1600, n)) {
            val v = samples[i].toInt()
            low = minOf(low, v)
            high = maxOf(high, v)
        }
        MicrophoneEnvelope(low, high)
    }
}

internal fun microphoneSummaryText(en: Boolean, summary: MicrophoneSignalSummary): String {
    val locale = if (en) Locale.US else Locale.forLanguageTag("ro-RO")
    val rms = String.format(locale, "%.1f", summary.rmsPercent)
    return m(en, "Nivel efectiv digital (RMS): ", "Digital effective level (RMS): ") + rms + "%\n" +
        m(en, "Eșantioane la limita digitală: ", "Samples at digital limit: ") + summary.fullScaleSamples + " / " + summary.samples + "\n" +
        if (summary.fullScaleSamples > 0)
            m(en, "Posibilă saturație: există valori la limita digitală; sunetul poate fi distorsionat. Repetă vorbind normal, puțin mai departe.",
                "Possible clipping: samples reach the digital limit; sound may be distorted. Retry speaking normally, slightly farther away.")
        else m(en, "Nicio valoare la limita digitală în această captură. Aceasta nu exclude distorsiunea.",
            "No samples at the digital limit in this capture. This does not rule out distortion.")
}

@Composable
private fun MicrophoneEnvelopeGraph(en: Boolean, windows: List<MicrophoneEnvelope>, capturedSamples: Int) {
    if (windows.isEmpty() || capturedSamples <= 0) return
    Text(m(en, "Forma semnalului — amplitudine minimă și maximă la fiecare 100 ms", "Signal shape — minimum and maximum amplitude every 100 ms"),
        fontWeight = FontWeight.Bold, color = mediaNavy)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("+100%", color = mediaNavy, style = MaterialTheme.typography.bodySmall)
        Text(m(en, "Scară digitală fixă", "Fixed digital scale"), color = mediaNavy, style = MaterialTheme.typography.bodySmall)
    }
    Canvas(Modifier.fillMaxWidth().height(100.dp)) {
        fun y(value: Int) = size.height * (1f - (value + 32768) / 65536f)
        drawLine(mediaNavy.copy(alpha = 0.5f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = 1.dp.toPx())
        windows.forEachIndexed { index, window ->
            val start = index * 1600
            val end = minOf(start + 1600, capturedSamples)
            val step = (end - start).toFloat() / capturedSamples * size.width
            val x = (start + (end - start) / 2f) / capturedSamples * size.width
            val top = y(window.high)
            val bottom = y(window.low)
            if (top == bottom) drawCircle(mediaGreen, radius = 1.dp.toPx(), center = Offset(x, top))
            else drawLine(mediaGreen, Offset(x, top), Offset(x, bottom), strokeWidth = minOf(3.dp.toPx(), step * 0.8f))
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("-100% · 0 ms", color = mediaNavy, style = MaterialTheme.typography.bodySmall)
        Text((capturedSamples * 1000 / SAMPLE_RATE).toString() + " ms", color = mediaNavy, style = MaterialTheme.typography.bodySmall)
    }
    val low = windows.minOf { it.low }
    val high = windows.maxOf { it.high }
    Text(m(en, "Interval digital observat (PCM): ", "Observed digital range (PCM): ") + low + " … " + high,
        color = mediaNavy, style = MaterialTheme.typography.bodySmall)
    Text(m(en, "Linia centrală este zero. Liniile verticale arată intervalul valorilor citite, nu frecvența sau volumul din cameră.",
        "The centre line is zero. Vertical lines show the range of recorded samples, not frequency or room sound level."), style = MaterialTheme.typography.bodySmall, color = mediaNavy)
}
internal fun bluetoothLabel(en: Boolean, state: PhoneBluetoothState?) = when (state) {
    PhoneBluetoothState.NO_FEATURE -> m(en, "Bluetooth nu este disponibil", "Bluetooth is unavailable")
    PhoneBluetoothState.PERMISSION_DENIED -> m(en, "Permisiunea nu a fost acordată", "Permission was not granted")
    PhoneBluetoothState.OFF -> m(en, "Bluetooth oprit", "Bluetooth off")
    PhoneBluetoothState.TRANSITION -> m(en, "Bluetooth își schimbă starea", "Bluetooth state is changing")
    PhoneBluetoothState.ON_NO_AUDIO_PROFILE -> m(en, "Bluetooth pornit; niciun profil audio verificat nu este conectat", "Bluetooth on; no checked audio profile connected")
    PhoneBluetoothState.AUDIO_PROFILE_CONNECTED -> m(en, "Profil audio Bluetooth conectat", "Bluetooth audio profile connected")
    else -> m(en, "Stare necunoscută", "Unknown state")
}
internal fun mediaObservation(en: Boolean, observation: Int) = when (observation) {
    0 -> m(en, "Funcționare confirmată de utilizator", "Operation confirmed by user")
    1 -> m(en, "Posibilă problemă observată", "Possible issue observed")
    2 -> m(en, "Utilizatorul nu este sigur", "User is unsure")
    else -> m(en, "Fără confirmare manuală", "No manual confirmation")
}
@Composable
private fun MediaObservation(en: Boolean, observation: Int, positive: String, negative: String, onChange: (Int) -> Unit) {
    listOf(positive, negative, m(en, "Nu sunt sigur", "Not sure")).forEachIndexed { index, label ->
        FoniWiseNeonOutlinedButton(active = observation == index, onClick = { onChange(index) }, modifier = Modifier.fillMaxWidth().semantics { selected = observation == index }) {
            Text((if (observation == index) "✓ " else "") + label)
        }
    }
}
@Composable
internal fun BluetoothPhoneCheck(en: Boolean, evidence: PhoneCheckEvidence, onEvidence: (PhoneCheckEvidence) -> Unit) {
    val context = LocalContext.current
    val currentEvidence by rememberUpdatedState(onEvidence)
    val feature = remember(context) { context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH) }
    val permission = Manifest.permission.BLUETOOTH_CONNECT
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    var permissionNotice by remember { mutableStateOf(false) }
    fun read() {
        if (lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != true) return
        val allowed = Build.VERSION.SDK_INT < 31 || context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
        val state = if (!feature || !allowed) classifyPhoneBluetooth(feature, allowed, null, null) else runCatching {
            val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
            val adapterState = adapter?.state
            val connected = if (adapterState == BluetoothAdapter.STATE_ON) {
                val profiles = listOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET)
                profiles.any { adapter?.getProfileConnectionState(it) == BluetoothProfile.STATE_CONNECTED }
            } else null
            classifyPhoneBluetooth(true, true, adapterState, connected)
        }.getOrDefault(PhoneBluetoothState.UNKNOWN)
        currentEvidence(PhoneCheckEvidence(attempted = true, bluetoothState = state))
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionNotice = granted
        if (!granted) currentEvidence(PhoneCheckEvidence(attempted = true, bluetoothState = PhoneBluetoothState.PERMISSION_DENIED))
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(m(en, "Conectează manual căști sau o boxă Bluetooth de încredere în Setări Android. FoniWise verifică starea adaptorului și două profiluri audio clasice.",
            "Manually connect trusted Bluetooth headphones or a speaker in Android Settings. FoniWise checks adapter state and two classic audio profiles."), color = mediaNavy)
        Text(m(en, "Un profil este un set de reguli pentru o funcție Bluetooth: A2DP transmite sunet media, iar Headset este folosit pentru convorbiri. Alte tipuri de accesorii pot să nu fie detectate aici.",
            "A profile is a set of rules for a Bluetooth function: A2DP carries media audio, while Headset is used for calls. Other accessory types may not be detected here."), color = mediaNavy)
        FoniWiseNeonOutlinedButton(onClick = {
            runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
        }, modifier = Modifier.fillMaxWidth()) { Text(m(en, "Deschide setările Bluetooth", "Open Bluetooth settings")) }
        Text(m(en, "Pe Android 12 sau mai nou, accesul la dispozitive din apropiere este necesar pentru această citire. Nu căutăm dispozitive, nu citim numele sau adresele lor și nu asociem automat accesorii.",
            "On Android 12 or later, Nearby devices access is needed for this reading. We do not scan devices, read names or addresses, or pair accessories automatically."), style = MaterialTheme.typography.bodyMedium)
        FoniWiseNeonButton(onClick = {
            permissionNotice = false
            if (feature && Build.VERSION.SDK_INT >= 31 && context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) request.launch(permission)
            else read()
        }, modifier = Modifier.fillMaxWidth()) { Text(m(en, "Verifică Bluetooth", "Check Bluetooth")) }
        if (permissionNotice) Text(m(en, "Permisiune acordată. Apasă din nou pentru verificare.", "Permission granted. Tap again to check."))
        if (evidence.attempted) {
            Surface(color = mediaPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(bluetoothLabel(en, evidence.bluetoothState), fontWeight = FontWeight.Bold, color = mediaNavy)
                    Text(m(en, "Ultima citire, nu monitorizare continuă.", "Last reading, not continuous monitoring."), style = MaterialTheme.typography.bodySmall)
                }
            }
            if (evidence.bluetoothState == PhoneBluetoothState.AUDIO_PROFILE_CONNECTED) {
                Text(m(en, "Pasul final: ascultă un material audio cunoscut prin accesoriul conectat, apoi selectează una dintre cele trei observații de mai jos înainte de a înregistra rezultatul.",
                    "Final step: listen to familiar audio through the connected accessory, then select one of the three observations below before recording the result."), fontWeight = FontWeight.SemiBold, color = mediaNavy)
                MediaObservation(en, evidence.observation, m(en, "Accesoriul redă sunet", "Accessory plays audio"),
                    m(en, "Am observat o problemă", "I observed a problem")) { currentEvidence(evidence.copy(observation = it)) }
            }
            if (evidence.bluetoothState == PhoneBluetoothState.PERMISSION_DENIED) Text(m(en, "Poți continua fără acest test. Dacă dorești, acordă permisiunea din Setări > Aplicații > FoniWise > Permisiuni.",
                "You may continue without this check. If desired, grant permission in Settings > Apps > FoniWise > Permissions."))
        }
        Text(m(en, "Nu măsurăm raza, viteza, calitatea audio, toate profilurile Bluetooth sau funcționarea fiecărui accesoriu. Lipsa unui profil conectat nu înseamnă că telefonul este defect.",
            "We do not measure range, speed, audio quality, all Bluetooth profiles or every accessory. A missing connected profile does not mean the phone is faulty."), style = MaterialTheme.typography.bodySmall)
    }
}

private const val SAMPLE_RATE = 16000
private const val MAX_RECORD_MS = 5000L
private const val MAX_SAMPLES = 80000

@Composable
internal fun MicrophonePhoneCheck(en: Boolean, evidence: PhoneCheckEvidence, onBusyChange: (Boolean) -> Unit, onEvidence: (PhoneCheckEvidence) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalView.current.findViewTreeLifecycleOwner()?.lifecycle
    val supported = remember(context) { context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE) }
    val currentEvidence by rememberUpdatedState(onEvidence)
    val currentBusyChange by rememberUpdatedState(onBusyChange)
    val operationJob = remember { arrayOfNulls<Job>(1) }
    var mode by remember { mutableIntStateOf(0) } // 0 idle, 1 capture, 2 playback
    fun changeMode(next: Int) {
        mode = next
        currentBusyChange(next != 0)
    }
    var clip by remember { mutableStateOf<ShortArray?>(null) }
    var livePeak by remember { mutableIntStateOf(0) }
    var envelope by remember { mutableStateOf(emptyList<MicrophoneEnvelope>()) }
    var envelopeSamples by remember { mutableIntStateOf(0) }
    var elapsed by remember { mutableIntStateOf(0) }
    var notice by remember { mutableIntStateOf(0) }
    fun clearClip() {
        clip?.fill(0)
        clip = null
        livePeak = 0
        envelope = emptyList()
        envelopeSamples = 0
        elapsed = 0
    }
    fun permissionGranted() = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    fun discardForPermissionLoss() {
        clearClip()
        notice = 2
        currentEvidence(PhoneCheckEvidence(attempted = true, available = 1, permissionDenied = true))
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notice = if (granted) 1 else 2
        if (!granted) currentEvidence(PhoneCheckEvidence(attempted = true, available = 1, permissionDenied = true))
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                operationJob[0]?.cancel()
                changeMode(0)
                clearClip()
                notice = 3
            }
        }
        lifecycle?.addObserver(observer)
        onDispose {
            lifecycle?.removeObserver(observer)
            operationJob[0]?.cancel()
            clip?.fill(0)
        }
    }
    LaunchedEffect(mode) {
        if (mode == 0) return@LaunchedEffect
        operationJob[0] = currentCoroutineContext()[Job]
        if (lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) != true) {
            changeMode(0)
            return@LaunchedEffect
        }
        if (mode == 1) {
            val samples = ShortArray(MAX_SAMPLES)
            var recorder: AudioRecord? = null
            var count = 0
            var peak = 0
            try {
                check(permissionGranted())
                val minimum = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                check(minimum > 0)
                val device = AudioRecord(MediaRecorder.AudioSource.MIC, SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, maxOf(minimum, 4096))
                recorder = device
                check(device.state == AudioRecord.STATE_INITIALIZED)
                device.startRecording()
                check(device.recordingState == AudioRecord.RECORDSTATE_RECORDING)
                val start = SystemClock.elapsedRealtime()
                while (count < samples.size && SystemClock.elapsedRealtime() - start < MAX_RECORD_MS &&
                    lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
                    check(permissionGranted())
                    val n = device.read(samples, count, minOf(1600, samples.size - count), AudioRecord.READ_NON_BLOCKING)
                    check(n >= 0)
                    if (n > 0) {
                        var chunkPeak = 0
                        for (i in count until count + n) chunkPeak = maxOf(chunkPeak, abs(samples[i].toInt()))
                        count += n
                        peak = maxOf(peak, chunkPeak)
                        livePeak = chunkPeak
                        val complete = count / 1600 * 1600
                        if (complete > envelopeSamples) {
                            envelope = microphoneEnvelope(samples, complete)
                            envelopeSamples = complete
                        }
                    }
                    elapsed = (SystemClock.elapsedRealtime() - start).toInt().coerceIn(0, 5000)
                    delay(20)
                }
                check(permissionGranted())
                check(count > 0)
                if (lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
                    clip = samples.copyOf(count)
                    livePeak = peak
                    elapsed = count * 1000 / SAMPLE_RATE
                    envelope = microphoneEnvelope(samples, count)
                    envelopeSamples = count
                    currentEvidence(PhoneCheckEvidence(attempted = true, available = 1, audioSamples = count, audioPeak = peak,
                        audioSummary = microphoneSignalSummary(samples, count)))
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                if (!permissionGranted()) discardForPermissionLoss() else {
                    clearClip()
                    notice = 4
                    currentEvidence(PhoneCheckEvidence(attempted = true, available = 1, mediaError = true))
                }
            } finally {
                runCatching { recorder?.stop() }
                runCatching { recorder?.release() }
                samples.fill(0)
            }
        } else if (mode == 2) {
            val data = clip
            var track: AudioTrack? = null
            try {
                check(permissionGranted())
                check(data != null && data.isNotEmpty())
                val device = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                    .setAudioFormat(AudioFormat.Builder().setSampleRate(SAMPLE_RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(data.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC).build()
                track = device
                check(device.state == AudioTrack.STATE_NO_STATIC_DATA || device.state == AudioTrack.STATE_INITIALIZED)
                check(device.write(data, 0, data.size, AudioTrack.WRITE_NON_BLOCKING) == data.size)
                device.play()
                check(device.playState == AudioTrack.PLAYSTATE_PLAYING)
                val deadline = SystemClock.elapsedRealtime() + data.size * 1000L / SAMPLE_RATE + 1500L
                while (SystemClock.elapsedRealtime() < deadline && device.playbackHeadPosition < data.size) {
                    check(permissionGranted())
                    delay(50)
                }
                check(permissionGranted())
                check(device.playbackHeadPosition >= data.size)
                currentEvidence(evidence.copy(accepted = true, observation = -1, mediaError = false))
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                if (!permissionGranted()) discardForPermissionLoss() else {
                    notice = 5
                    currentEvidence(evidence.copy(accepted = false, observation = -1, mediaError = true))
                }
            } finally {
                runCatching { track?.stop() }
                runCatching { track?.release() }
            }
        }
        changeMode(0)
    }
    // A clip waiting to be played must not survive a detected permission loss.
    LaunchedEffect(clip != null, mode) {
        while (clip != null && mode == 0) {
            if (!permissionGranted()) {
                discardForPermissionLoss()
                break
            }
            delay(250)
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(m(en, "Într-un loc liniștit, deconectează accesoriile audio și rostește câteva cuvinte fără informații personale. Înregistrarea durează maximum 5 secunde; apoi o poți asculta.",
            "In a quiet place, disconnect audio accessories and say a few words without personal information. Recording lasts up to 5 seconds; then you can listen to it."), color = mediaNavy)
        Text(m(en, "Cerem acces la microfon doar când alegi acest test. Sunetul brut rămâne temporar în RAM (memoria de lucru), nu într-un fișier și nu este transmis. La ieșire sau când aplicația trece în fundal îl eliminăm.",
            "Microphone access is requested only when you choose this check. Raw audio stays temporarily in RAM (working memory), not in a file, and is not transmitted. Leaving or backgrounding the app discards it."), color = mediaNavy)
        if (!supported) Text(m(en, "Android nu raportează un microfon disponibil.", "Android does not report a microphone."))
        FoniWiseNeonButton(onClick = {
            notice = 0
            clearClip()
            currentEvidence(PhoneCheckEvidence())
            when {
                !supported -> currentEvidence(PhoneCheckEvidence(attempted = true, available = 0))
                context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED -> request.launch(Manifest.permission.RECORD_AUDIO)
                lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true -> {
                    currentEvidence(PhoneCheckEvidence(attempted = true, available = 1))
                    changeMode(1)
                }
                else -> notice = 4
            }
        }, enabled = mode == 0, modifier = Modifier.fillMaxWidth()) {
            Text(m(en, "Pornește înregistrarea (5 secunde)", "Start recording (5 seconds)"))
        }
        if (mode != 0) {
            Text(if (mode == 1) m(en, "Se înregistrează…", "Recording…") else m(en, "Se redă…", "Playing…"), fontWeight = FontWeight.Bold, color = mediaNavy)
            FoniWiseNeonOutlinedButton(onClick = {
                operationJob[0]?.cancel()
                changeMode(0)
                clearClip()
                currentEvidence(PhoneCheckEvidence(attempted = true, available = 1))
            }, modifier = Modifier.fillMaxWidth()) { Text(m(en, "Oprește și elimină înregistrarea", "Stop and discard recording")) }
        }
        if (notice != 0) Text(when (notice) {
            1 -> m(en, "Permisiune acordată. Apasă din nou pentru a porni înregistrarea.", "Permission granted. Tap again to start recording.")
            2 -> m(en, "Permisiune refuzată. Poți continua fără test sau o poți acorda din Setări.", "Permission denied. Continue without this check or grant it in Settings.")
            3 -> m(en, "Înregistrarea a fost eliminată la întreruperea paginii.", "Recording discarded when the page was interrupted.")
            4 -> m(en, "Nu s-a putut finaliza înregistrarea. Verifică accesul la microfon și repetă.", "Recording could not be completed. Check microphone access and retry.")
            else -> m(en, "Redarea nu a putut fi confirmată. Verifică ruta audio și volumul.", "Playback could not be confirmed. Check audio routing and volume.")
        }, color = mediaNavy)
        Surface(color = mediaPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(m(en, "Nivel relativ al semnalului audio", "Relative audio signal level"), fontWeight = FontWeight.Bold, color = mediaNavy)
                if (mode == 1 || clip != null) {
                    Text(peakPercent(livePeak).toString() + "%", style = MaterialTheme.typography.titleLarge, color = mediaNavy)
                    LinearProgressIndicator(progress = { livePeak / 32768f }, color = mediaGreen, modifier = Modifier.fillMaxWidth())
                    Text(m(en, "Durată aproximativă: ", "Approximate duration: ") + elapsed + " ms", color = mediaNavy)
                    MicrophoneEnvelopeGraph(en, envelope, envelopeSamples)
                    if (mode != 1) evidence.audioSummary?.let {
                        Text(microphoneSummaryText(en, it), color = mediaNavy)
                        Text(m(en, "RMS rezumă nivelul efectiv al semnalului digital; nu este media procentelor de vârf. Android poate aplica procesare audio. Valorile nu sunt calibrate în dB SPL și nu măsoară sensibilitatea microfonului.",
                            "RMS summarises the effective digital signal level; it is not the average of peak percentages. Android may apply audio processing. Values are not calibrated in dB SPL and do not measure microphone sensitivity."), style = MaterialTheme.typography.bodySmall, color = mediaNavy)
                    }
                } else Text(m(en, "Nicio înregistrare disponibilă", "No recording available"), color = mediaNavy)
                Text(m(en, "Procentul arată amplitudinea maximă a valorilor digitale citite, nu volumul în decibeli din cameră. ms înseamnă milisecunde; 1000 ms = o secundă.",
                    "The percentage indicates the largest digital sample amplitude, not room sound level in decibels. ms means milliseconds; 1000 ms = one second."), style = MaterialTheme.typography.bodySmall, color = mediaNavy)
            }
        }
        if (clip != null && mode == 0) {
            Text(if (evidence.accepted) m(en, "Pasul final: confirmă ce ai auzit, apoi înregistrează rezultatul.", "Final step: confirm what you heard, then record the result.")
                else m(en, "Pasul următor: ascultă înregistrarea până la final. Opțiunile de confirmare vor apărea după redare.", "Next step: listen to the entire recording. Confirmation options will appear after playback."), fontWeight = FontWeight.SemiBold, color = mediaNavy)
            FoniWiseNeonButton(onClick = {
                currentEvidence(evidence.copy(accepted = false, observation = -1, mediaError = false))
                changeMode(2)
            }, modifier = Modifier.fillMaxWidth()) { Text(m(en, "Ascultă înregistrarea", "Play recording")) }
            if (evidence.accepted) MediaObservation(en, evidence.observation,
                m(en, "Vocea se aude clar", "Voice is clear"), m(en, "Sunet absent sau neclar", "Sound absent or unclear")) {
                currentEvidence(evidence.copy(observation = it))
            }
            FoniWiseNeonOutlinedButton(onClick = {
                clearClip()
                currentEvidence(PhoneCheckEvidence(attempted = true, available = 1))
            }, modifier = Modifier.fillMaxWidth()) { Text(m(en, "Elimină înregistrarea", "Discard recording")) }
        }
        Text(m(en, "Testul folosește ruta de microfon aleasă de Android și ruta media curentă. Nu verifică separat toate microfoanele, nu măsoară sensibilitatea calibrată și nu dovedește o defecțiune. Poți refuza permisiunea sau sări peste test.",
            "The check uses Android's selected microphone route and current media route. It does not check every microphone separately, measure calibrated sensitivity or prove a fault. You may deny permission or skip the check."), style = MaterialTheme.typography.bodySmall)
    }
}
