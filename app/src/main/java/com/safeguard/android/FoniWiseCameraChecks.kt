package com.safeguard.android

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Observer
import androidx.lifecycle.findViewTreeLifecycleOwner

private val cameraGreen = Color(0xFF087C26)
private val cameraNavy = Color(0xFF064D2B)
private val cameraPale = Color(0xFFE7F8DB)
private fun ct(en: Boolean, ro: String, english: String) = if (en) english else ro

internal fun cameraCheckStatus(e: PhoneCheckEvidence): PhoneCheckStatus = when {
    !e.attempted -> PhoneCheckStatus.NOT_DONE
    e.permissionDenied || e.available == 0 -> PhoneCheckStatus.UNAVAILABLE
    e.mediaError || e.observation == 1 -> PhoneCheckStatus.REVIEW
    e.accepted && e.observation == 0 -> PhoneCheckStatus.OBSERVED
    else -> PhoneCheckStatus.INCOMPLETE
}
internal fun cameraEvidenceLabel(en: Boolean, e: PhoneCheckEvidence): String = when {
    !e.attempted -> ct(en, "Previzualizarea nu a fost pornită.", "Preview was not started.")
    e.permissionDenied -> ct(en, "Permisiunea camerei nu a fost acordată.", "Camera permission was not granted.")
    e.available == 0 -> ct(en, "Camera selectată nu este disponibilă conform Android.", "Selected camera is unavailable according to Android.")
    else -> (if (e.accepted) ct(en, "Flux de previzualizare observat. ", "Preview stream observed. ")
        else ct(en, "Flux de previzualizare neconfirmat. ", "Preview stream not confirmed. ")) +
        mediaObservation(en, e.observation) +
        (if (e.mediaError) ct(en, " Pornire sau flux cu probleme.", " Startup or stream issue.") else "") +
        ct(en, " Inspecție vizuală, nu diagnostic optic.", " Visual inspection, not optical diagnosis.")
}

@Composable
internal fun CameraPhoneCheck(en: Boolean, front: Boolean, evidence: PhoneCheckEvidence, onEvidence: (PhoneCheckEvidence) -> Unit) {
    val context = LocalContext.current
    val owner = LocalView.current.findViewTreeLifecycleOwner()
    val lifecycle = owner?.lifecycle
    val currentEvidence by rememberUpdatedState(onEvidence)
    val feature = remember(context, front) {
        context.packageManager.hasSystemFeature(if (front) PackageManager.FEATURE_CAMERA_FRONT else PackageManager.FEATURE_CAMERA)
    }
    var active by remember { mutableStateOf(false) }
    var streaming by remember { mutableStateOf(false) }
    var notice by remember { mutableIntStateOf(0) }
    var focusNotice by remember { mutableIntStateOf(0) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    fun permissionGranted() = context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    fun newPreviewView() = PreviewView(context).apply {
        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        scaleType = PreviewView.ScaleType.FIT_CENTER
    }
    var view by remember(context) { mutableStateOf(newPreviewView()) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notice = if (granted) 1 else 2
        if (!granted) currentEvidence(PhoneCheckEvidence(attempted = true, available = 1, permissionDenied = true))
    }
    // Binding is confined to the active test. Pausing closes the exact use case,
    // and a late provider callback cannot reopen it.
    DisposableEffect(active, owner, view, front) {
        if (!active || owner == null) {
            onDispose { }
        } else {
            var closed = false
            var provider: ProcessCameraProvider? = null
            var preview: Preview? = null
            val executor = ContextCompat.getMainExecutor(context)
            val boundView = view
            val streamObserver = Observer<PreviewView.StreamState> { state ->
                if (!closed && active && permissionGranted() &&
                    lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
                    streaming = state == PreviewView.StreamState.STREAMING
                    if (streaming) currentEvidence(PhoneCheckEvidence(attempted = true, available = 1, accepted = true))
                }
            }
            fun closePreview() {
                if (closed) return
                closed = true
                boundView.previewStreamState.removeObserver(streamObserver)
                preview?.let { runCatching { provider?.unbind(it) } }
                camera = null
                streaming = false
            }
            val pauseObserver = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_PAUSE) {
                    closePreview()
                    active = false
                    notice = 3
                }
            }
            lifecycle?.addObserver(pauseObserver)
            boundView.previewStreamState.observe(owner, streamObserver)
            try {
                val future = ProcessCameraProvider.getInstance(context)
                future.addListener({
                    if (!closed && active) {
                        try {
                            check(lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true)
                            check(permissionGranted())
                            val p = future.get()
                            provider = p
                            val selector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                            if (!p.hasCamera(selector)) {
                                currentEvidence(PhoneCheckEvidence(attempted = true, available = 0))
                                notice = 4
                                closePreview()
                                active = false
                            } else {
                                val useCase = Preview.Builder().build()
                                preview = useCase
                                useCase.setSurfaceProvider(boundView.surfaceProvider)
                                camera = p.bindToLifecycle(owner, selector, useCase)
                            }
                        } catch (_: Exception) {
                            currentEvidence(PhoneCheckEvidence(attempted = true, available = 1, mediaError = true))
                            notice = 5
                            closePreview()
                            active = false
                        }
                    }
                }, executor)
            } catch (_: Exception) {
                currentEvidence(PhoneCheckEvidence(attempted = true, available = 1, mediaError = true))
                notice = 5
                closePreview()
                active = false
            }
            onDispose {
                lifecycle?.removeObserver(pauseObserver)
                closePreview()
            }
        }
    }
    // The OS enforces permissions; also stop our own active session if loss is detected.
    LaunchedEffect(active) {
        while (active) {
            if (!permissionGranted()) {
                active = false
                notice = 2
                currentEvidence(PhoneCheckEvidence(attempted = true, available = 1, permissionDenied = true))
                break
            }
            kotlinx.coroutines.delay(250)
        }
    }
    LaunchedEffect(active, streaming) {
        if (active && !streaming) {
            kotlinx.coroutines.delay(10000)
            if (active && !streaming) {
                notice = 6
                currentEvidence(evidence.copy(attempted = true, available = 1, mediaError = true, observation = -1))
                active = false
            }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (front) ct(en, "Verifică imaginea camerei frontale în lumină bună.", "Check the front camera image in good light.")
            else ct(en, "Verifică imaginea camerei din spate în lumină bună.", "Check the rear camera image in good light."), fontWeight = FontWeight.Bold, color = cameraNavy)
        Text(ct(en, "Accesul la cameră se solicită numai când pornești testul. Afișăm imaginea în direct; nu facem fotografii, nu înregistrăm video și nu transmitem imagini.",
            "Camera access is requested only when you start the check. We show a live preview; we do not take photos, record video or transmit images."), color = cameraNavy)
        Button(onClick = {
            notice = 0
            focusNotice = 0
            currentEvidence(PhoneCheckEvidence())
            when {
                !feature -> currentEvidence(PhoneCheckEvidence(attempted = true, available = 0))
                context.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED -> request.launch(Manifest.permission.CAMERA)
                lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true -> {
                    currentEvidence(PhoneCheckEvidence(attempted = true, available = 1))
                    view = newPreviewView()
                    active = true
                }
                else -> notice = 5
            }
        }, enabled = !active, modifier = Modifier.fillMaxWidth()) { Text(ct(en, "Pornește previzualizarea", "Start preview")) }
        if (active) {
            key(view) {
                AndroidView(factory = { view }, modifier = Modifier.fillMaxWidth().height(260.dp).background(Color.Black))
            }
            Text(if (streaming) ct(en, "Imagine în direct", "Live preview") else ct(en, "Se așteaptă imaginea…", "Waiting for preview…"),
                color = cameraNavy, fontWeight = FontWeight.Bold)
            if (streaming) {
                OutlinedButton(onClick = {
                    val current = camera
                    if (active && permissionGranted() && lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true &&
                        current != null && view.width > 0 && view.height > 0) {
                        runCatching {
                            val point = view.meteringPointFactory.createPoint(view.width / 2f, view.height / 2f)
                            val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF).build()
                            if (current.cameraInfo.isFocusMeteringSupported(action)) {
                                current.cameraControl.startFocusAndMetering(action)
                                focusNotice = 1
                            } else focusNotice = 2
                        }.onFailure { focusNotice = 3 }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text(ct(en, "Solicită focalizarea în centru", "Request center focus")) }
                if (focusNotice != 0) Text(when (focusNotice) {
                    1 -> ct(en, "Comanda de focalizare a fost solicitată. Verifică vizual claritatea; succesul focalizării nu a fost măsurat.", "Focus was requested. Visually inspect sharpness; focus success was not measured.")
                    2 -> ct(en, "Focalizarea la cerere nu este disponibilă. Unele camere au focalizare fixă.", "Requested focus is unavailable. Some cameras have fixed focus.")
                    else -> ct(en, "Comanda de focalizare nu a putut fi trimisă.", "Focus request could not be sent.")
                }, style = MaterialTheme.typography.bodySmall)
            }
            OutlinedButton(onClick = { active = false }, modifier = Modifier.fillMaxWidth()) { Text(ct(en, "Oprește camera", "Stop camera")) }
        }
        if (notice != 0) Text(when (notice) {
            1 -> ct(en, "Permisiune acordată. Apasă din nou pentru a porni camera.", "Permission granted. Tap again to start the camera.")
            2 -> ct(en, "Permisiune refuzată. Poți continua fără acest test.", "Permission denied. You may continue without this check.")
            3 -> ct(en, "Camera a fost oprită la întreruperea paginii.", "Camera stopped when the page was interrupted.")
            4 -> ct(en, "Camera selectată nu este disponibilă.", "Selected camera is unavailable.")
            6 -> ct(en, "Nu am confirmat fluxul în 10 secunde. Repetă testul.", "Preview was not confirmed within 10 seconds. Retry the check.")
            else -> ct(en, "Previzualizarea nu a putut porni. Verifică permisiunea și repetă.", "Preview could not start. Check permission and retry.")
        }, color = cameraNavy)
        if (evidence.attempted) {
            Surface(color = cameraPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(cameraEvidenceLabel(en, evidence), color = cameraNavy)
                    if (evidence.accepted) {
                        Text(ct(en, "Privește un obiect cu text sau detalii, la distanță normală, apoi verifică petele persistente, distorsiunile și claritatea. Focalizarea înseamnă ajustarea imaginii pentru a vedea detaliile clar.",
                            "Look at an object with text or detail at a normal distance, then inspect persistent spots, distortion and sharpness. Focus means adjusting the image so details appear sharp."), color = cameraNavy)
                        listOf(ct(en, "Imaginea se vede normal", "Image looks normal"), ct(en, "Am observat o problemă", "I observed a problem"), ct(en, "Nu sunt sigur", "Not sure")).forEachIndexed { index, label ->
                            OutlinedButton(onClick = { currentEvidence(evidence.copy(observation = index)) }, modifier = Modifier.fillMaxWidth().semantics { selected = evidence.observation == index }) {
                                Text((if (evidence.observation == index) "✓ " else "") + label)
                            }
                        }
                    }
                }
            }
        }
        Text(ct(en, "Testul verifică numai camera frontală sau camera implicită din spate selectată de Android. Nu testează toate lentilele, rezoluția fotografiilor, stabilizarea sau fidelitatea culorilor. Lumina slabă și focalizarea fixă pot influența imaginea.",
            "This check covers only the front or default rear camera selected by Android. It does not test every lens, photo resolution, stabilization or color accuracy. Low light and fixed focus can affect the image."), style = MaterialTheme.typography.bodySmall)
    }
}
