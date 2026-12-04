package com.safeguard.android

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val privacyGreen = Color(0xFF087C26)
private val privacyNavy = Color(0xFF064D2B)
private val privacyPale = Color(0xFFE7F8DB)
private fun p(en: Boolean, ro: String, english: String) = if (en) english else ro

@Composable
private fun PrivacyPage(title: String, en: Boolean, back: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    BackHandler(onBack = back)
    Column(Modifier.fillMaxSize().background(Color.White)) {
        Surface(color = privacyNavy, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FoniWiseNeonIconButton(onClick = back, focusBackground = privacyNavy) { Icon(Icons.Filled.ArrowBack, p(en, "Înapoi", "Back"), tint = Color.White) }
                Text(title, Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.titleLarge)
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}
@Composable
private fun PrivacyTile(title: String, description: String, onClick: () -> Unit) {
    FoniWiseNeonCard(onClick = onClick, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = privacyPale)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontWeight = FontWeight.Bold, color = privacyNavy)
                Text(description, color = privacyNavy, style = MaterialTheme.typography.bodyMedium)
            }
            Icon(Icons.Filled.ChevronRight, null, tint = privacyNavy)
        }
    }
}

@Composable
internal fun FoniWisePrivacyGuide(en: Boolean, scan: ScanReport?, onBack: () -> Unit,
    onSettings: (String) -> Unit, onApp: (String) -> Unit) {
    var topic by rememberSaveable { mutableIntStateOf(-1) }
    val titles = if (en) listOf("Location", "Microphone", "Camera", "Device administrators", "Accessibility services",
        "Accounts and sharing", "Google Play Protect", "VPN connections")
        else listOf("Acces la localizare", "Acces la microfon", "Acces la cameră", "Administratori dispozitiv",
            "Servicii de accesibilitate", "Conturi și partajare", "Google Play Protect", "Conexiuni VPN")
    val descriptions = if (en) listOf(
        "Who has location permission, including in the background?",
        "Who is allowed to record audio?", "Who is allowed to use the camera?",
        "Which services have management privileges?", "Which services can interact with the interface?",
        "Who can access your account or shared location?", "Use Android's official app protection.", "Review VPN profiles."
    ) else listOf(
        "Cine are permisiune de localizare, inclusiv în fundal?", "Cine are permisiune de înregistrare audio?",
        "Cine are permisiune de utilizare a camerei?", "Ce servicii au drepturi de administrare?",
        "Ce servicii pot interacționa cu interfața?", "Cine poate accesa contul sau locația partajată?",
        "Folosește protecția oficială Android pentru aplicații.", "Verifică profilurile VPN."
    )
    val steps = if (en) listOf(
        "In Settings, find Privacy or Security and privacy, then Permission manager and Location. Check permissions allowed all the time. On Android 12 or later, if available, the Privacy dashboard shows recent use. Also review location sharing in your own Google account or Maps.",
        "In Settings, open Permission manager > Microphone. On supported Android versions, the Privacy dashboard shows recent use. The green privacy indicator can identify current camera or microphone access. A granted permission is not proof of recording.",
        "In Settings, open Permission manager > Camera. Review recent use in the Privacy dashboard if available. A granted permission is not proof that images were captured.",
        "Search Settings for Device admin apps or device management. Recognize each administrator. Work or school profiles can be legitimate; do not remove management without authorization.",
        "Open Accessibility > Installed services or Installed apps. Some services help people with disabilities; others can control or observe the interface. Check unfamiliar enabled services without disabling essential assistance.",
        "Review accounts in Settings. In your own Google account, check signed-in devices, recent security activity and location sharing. Review shared accounts and the previous owner's authorized removal. Use a separate trusted device if you suspect monitoring.",
        "Open Google Play Store, tap your profile and select Play Protect, then review the scan. Availability varies by device. A clean result cannot guarantee that no monitoring exists.",
        "Open Settings > Network and internet or Connections > VPN. Review configured and active VPNs, including always-on VPN. A VPN can be legitimate; an unfamiliar profile needs explanation, not an automatic threat label."
    ) else listOf(
        "În Setări caută Confidențialitate sau Securitate și confidențialitate, apoi Manager permisiuni și Locație. Verifică mai ales accesul permis permanent. Pe Android 12 sau mai nou, dacă este disponibil, Panoul de confidențialitate arată utilizarea recentă. Verifică și partajarea locației în propriul cont Google sau Maps.",
        "În Setări deschide Manager permisiuni > Microfon. Pe versiunile compatibile, Panoul de confidențialitate arată utilizarea recentă. Indicatorul verde poate identifica accesul curent la cameră sau microfon. Permisiunea acordată nu dovedește înregistrarea.",
        "În Setări deschide Manager permisiuni > Cameră. Consultă utilizarea recentă în Panoul de confidențialitate, dacă există. Permisiunea acordată nu dovedește capturarea imaginilor.",
        "Caută în Setări Aplicații administrator dispozitiv sau Administrare dispozitiv. Verifică dacă recunoști fiecare administrator. Profilurile de serviciu sau școală pot fi legitime; nu elimina administrarea fără autorizare.",
        "Deschide Accesibilitate > Servicii instalate sau Aplicații instalate. Unele ajută persoanele cu dizabilități, altele pot controla sau observa interfața. Verifică serviciile active necunoscute fără să dezactivezi asistența esențială.",
        "Verifică în Setări conturile. În propriul cont Google verifică dispozitivele conectate, activitatea de securitate și partajarea locației. Verifică accesul partajat și eliminarea autorizată a contului fostului proprietar. Dacă suspectezi monitorizare, folosește un alt dispozitiv sigur.",
        "Deschide Google Play Store, apasă profilul și alege Play Protect, apoi consultă scanarea. Disponibilitatea diferă între modele. Un rezultat fără avertismente nu garantează absența monitorizării.",
        "În Setări deschide Rețea și internet sau Conexiuni > VPN. Verifică profilurile configurate și active, inclusiv VPN permanent. Un VPN poate fi legitim; un profil necunoscut necesită explicații, nu o etichetă automată de amenințare."
    )
    val actions = listOf("android.settings.PRIVACY_SETTINGS", "android.settings.PRIVACY_SETTINGS", "android.settings.PRIVACY_SETTINGS",
        "android.settings.SECURITY_SETTINGS", "android.settings.ACCESSIBILITY_SETTINGS", "android.settings.SYNC_SETTINGS", "", "android.settings.VPN_SETTINGS")
    val back: () -> Unit = { if (topic >= 0) topic = -1 else onBack() }
    key(topic) {
        PrivacyPage(titles.getOrNull(topic) ?: p(en, "Verificarea confidențialității", "Privacy review"), en, back) {
            if (topic !in titles.indices) {
                Text(p(en, "Verifică posibilitățile de acces la telefon. Aceste verificări nu pot confirma sau exclude urmărirea.",
                    "Review possible access to the phone. These checks cannot confirm or rule out monitoring."), color = privacyNavy)
                titles.forEachIndexed { index, title -> PrivacyTile(title, descriptions[index]) { topic = index } }
                Text(p(en, "Dacă suspectezi urmărire abuzivă, schimbările pot alerta persoana care monitorizează. Folosește un dispozitiv sigur și păstrează dovezile înainte de modificări sau resetare.",
                    "If you suspect abusive monitoring, changes may alert the person monitoring you. Use a safe device and preserve evidence before making changes or resetting."), color = privacyNavy)
            } else {
                Text(descriptions[topic], fontWeight = FontWeight.Bold, color = privacyNavy)
                Text(steps[topic], color = privacyNavy)
                if (actions[topic].isNotEmpty()) FoniWiseNeonOutlinedButton(onClick = { onSettings(actions[topic]) }, modifier = Modifier.fillMaxWidth()) {
                    Text(p(en, "Deschide Setări", "Open Settings"))
                }
                if (topic in 0..4) {
                    HorizontalDivider()
                    Text(p(en, "Rezultate din ultima scanare locală", "Results from the last local scan"), fontWeight = FontWeight.Bold, color = privacyNavy)
                    if (scan == null) {
                        Text(p(en, "Nu există o scanare în această sesiune. Revino la Scanare securitate și pornește-o cu acordul tău.",
                            "No scan exists in this session. Return to Security scan and start it with your consent."))
                    } else if (topic <= 2) {
                        val labels = when (topic) {
                            0 -> setOf("Locație precisă", "Locație aproximativă", "Locație în fundal")
                            1 -> setOf("Microfon")
                            else -> setOf("Cameră")
                        }
                        val apps = scan.permissionApps.filter { app -> app.grantedPermissions.any { it in labels } }
                        Text(p(en, "Doar aplicații terțe vizibile cu permisiuni acordate la momentul scanării; nu istoric de utilizare.",
                            "Only visible third-party apps with granted permissions at scan time; not usage history."), style = MaterialTheme.typography.bodySmall)
                        val coverage = scan.coverageFor(ScanCheck.PERMISSIONS)
                        Text(coverage.label(en), fontWeight = FontWeight.SemiBold, color = privacyNavy)
                        if (coverage.hasUnknown()) Text(p(en, "Verificarea generală a permisiunilor a fost incompletă. Lista de mai jos poate omite aplicații; verifică și în Setări.",
                            "The overall permission review was incomplete. The list below may omit apps; also review Settings."))
                        if (apps.isEmpty()) Text(p(en, "Nicio aplicație terță confirmată prin citirile disponibile în această categorie. Aceasta nu exclude monitorizarea.",
                            "No third-party app confirmed by available readings in this category. This does not rule out monitoring."))
                        apps.forEach { app ->
                            val detail = app.grantedPermissions.filter { it in labels }.joinToString(" · ") {
                                if (!en) it else when (it) {
                                    "Locație precisă" -> "Precise location"
                                    "Locație aproximativă" -> "Approximate location"
                                    "Locație în fundal" -> "Background location"
                                    "Microfon" -> "Microphone"
                                    "Cameră" -> "Camera"
                                    else -> it
                                }
                            }
                            PrivacyTile(app.appLabel, detail) { onApp(app.packageName) }
                        }
                    } else {
                        val label = if (topic == 3) "Administrator dispozitiv activ" else "Serviciu Accessibility activ"
                        val items = scan.specialAccess.filter { it.category == label }
                        val coverage = scan.coverageFor(if (topic == 3) ScanCheck.ADMINS else ScanCheck.ACCESSIBILITY)
                        Text(coverage.label(en), fontWeight = FontWeight.SemiBold, color = privacyNavy)
                        if (coverage.hasUnknown()) Text(p(en, "Rezultatul poate fi incomplet sau indisponibil. Verifică în Setări.",
                            "The result may be incomplete or unavailable. Review Settings."))
                        if (items.isEmpty()) Text(p(en, "Niciun acces confirmat prin citirile disponibile în această categorie. Verifică și în Setări.",
                            "No access confirmed by available readings in this category. Also review Settings."))
                        items.forEach { item -> PrivacyTile(item.appLabel, item.packageName) { onApp(item.packageName) } }
                    }
                }
                Text(p(en, "Denumirile meniurilor diferă între modele. Verificarea confidențialității nu citește istoricul global al camerei, microfonului sau localizării, nu solicită aceste permisiuni și nu schimbă automat setările. Testele hardware separate pot cere acces punctual, numai la alegerea ta.",
                    "Menu names vary by model. Privacy review does not read global camera, microphone or location history, request these permissions or automatically change settings. Separate hardware checks may request specific access only when you choose them."), color = privacyNavy, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
internal fun FoniWiseSecondHandGuide(en: Boolean, onBack: () -> Unit, onHardware: () -> Unit, onPrivacy: () -> Unit, onBackup: () -> Unit) {
    var preparingReset by rememberSaveable { mutableStateOf(false) }
    val back: () -> Unit = { if (preparingReset) preparingReset = false else onBack() }
    key(preparingReset) {
        PrivacyPage(if (preparingReset) p(en, "Pregătirea resetării", "Preparing a reset") else p(en, "Verificarea telefonului", "Phone check"), en, back) {
            if (!preparingReset) {
                Text(p(en, "Verifică telefonul, fie că este nou sau deja utilizat, înainte sau după cumpărare ori atunci când observi o problemă. Testele sunt orientative, nu o garanție.",
                    "Check your phone, whether new or already in use, before or after purchase or whenever you notice a problem. Checks are informational, not a guarantee."), color = privacyNavy)
                PrivacyTile(p(en, "1. Verifică funcționarea componentelor", "1. Check hardware"),
                    p(en, "Deschide testele reale ale telefonului.", "Open the phone's real checks."), onHardware)
                PrivacyTile(p(en, "2. Verifică accesul și confidențialitatea", "2. Review access and privacy"),
                    p(en, "Permisiuni, conturi, administratori, partajare.", "Permissions, accounts, administrators, sharing."), onPrivacy)
                PrivacyTile(p(en, "3. Pregătește resetarea în siguranță", "3. Prepare for a safe reset"),
                    p(en, "Dacă ai nevoie de resetare: copii de siguranță, transfer autorizat dacă este cazul și FRP.", "If a reset is needed: backups, authorized transfer if applicable, and FRP.")) { preparingReset = true }
                PrivacyTile(p(en, "Asistent pentru copii de siguranță", "Backup assistant"),
                    p(en, "Alege o metodă și verifică datele salvate înainte de resetare.", "Choose a method and review saved data before resetting."), onBackup)
                Text(p(en, "4. Pentru utilizare în siguranță: instalează actualizările disponibile, verifică Play Protect și activează autentificarea în doi pași. Dacă telefonul a fost preluat de la alt proprietar, configurează propriul cont după transferul autorizat. Nu restaura automat aplicații necunoscute.",
                    "4. For safe use: install available updates, review Play Protect and enable two-step verification. If the phone was transferred from another owner, set up your own account after the authorized transfer. Do not automatically restore unfamiliar apps."), color = privacyNavy)
            } else {
                Text(p(en, "Atenție: resetarea completă șterge datele personale din memoria internă. Nu o executa doar pentru a încerca un test.",
                    "Warning: factory reset erases personal data from internal storage. Do not perform it just to try a test."), fontWeight = FontWeight.Bold, color = Color(0xFF795000))
                val steps = if (en) listOf(
                    "Confirm that you own the phone or have authorization from its owner. If the phone belonged to someone else, ask the previous owner to complete authorized account removal and transfer.",
                    "Back up important data separately and verify that the copies can be accessed. Some apps, local files and authentication codes may need separate backups.",
                    "Make sure the authorized owner knows the required screen-lock credentials and Google account. FRP (Factory Reset Protection) can require prior account verification. Do not attempt to bypass it.",
                    "Check manufacturer instructions and the selected options for microSD and eSIM. Keep the phone sufficiently charged.",
                    "If abusive tracking is suspected, use a safe device and seek help before changing settings or destroying evidence through a reset.",
                    "Only after these precautions, if you choose to reset, use the manufacturer's official Settings instructions. FoniWise does not open or execute the reset."
                ) else listOf(
                    "Confirmă că telefonul îți aparține sau ai acordul proprietarului. Dacă telefonul a aparținut altei persoane, cere fostului proprietar să finalizeze eliminarea autorizată a conturilor și transferul.",
                    "Salvează separat datele importante și verifică dacă poți accesa copiile. Unele aplicații, fișiere locale și coduri de autentificare necesită copii separate.",
                    "Asigură-te că proprietarul autorizat cunoaște datele de deblocare și contul Google necesar. FRP (Factory Reset Protection, protecția după resetare) poate cere verificarea contului anterior. Nu încerca să ocolești protecția.",
                    "Consultă instrucțiunile producătorului și opțiunile pentru microSD și eSIM. Asigură un nivel suficient de încărcare.",
                    "Dacă suspectezi urmărire abuzivă, folosește un dispozitiv sigur și solicită ajutor înainte să schimbi setări sau să distrugi dovezi prin resetare.",
                    "Doar după aceste măsuri, dacă alegi resetarea, urmează instrucțiunile oficiale ale producătorului în Setări. FoniWise nu deschide și nu execută resetarea."
                )
                steps.forEachIndexed { index, step ->
                    Surface(color = privacyPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("${index + 1}. $step", Modifier.padding(12.dp), color = privacyNavy)
                    }
                }
                FoniWiseNeonOutlinedButton(onClick = onBackup, modifier = Modifier.fillMaxWidth()) {
                    Text(p(en, "Deschide asistentul pentru copii de siguranță", "Open backup assistant"))
                }
                Text(p(en, "Pentru explicații și simulare: Învață despre telefon > Sistem și actualizări > Revenirea la setările din fabrică.",
                    "For explanations and simulation: Learn about your phone > System and updates > Factory reset."), color = privacyNavy)
            }
        }
    }
}
