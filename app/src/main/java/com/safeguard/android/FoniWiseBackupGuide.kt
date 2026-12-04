package com.safeguard.android

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val backupGreen = Color(0xFF087C26)
private val backupNavy = Color(0xFF064D2B)
private val backupPale = Color(0xFFE7F8DB)
private val backupLight = Color(0xFFF3FBF2)
private fun b(en: Boolean, ro: String, english: String) = if (en) english else ro

internal const val BACKUP_CHECK_COUNT = 9
internal fun backupCheckState(mask: Int, index: Int): Int =
    if (index in 0 until BACKUP_CHECK_COUNT) (mask ushr (index * 2)) and 3 else 0
internal fun setBackupCheckState(mask: Int, index: Int, state: Int): Int {
    if (index !in 0 until BACKUP_CHECK_COUNT || state !in 0..2) return mask
    val shift = index * 2
    return (mask and (3 shl shift).inv()) or (state shl shift)
}
internal fun backupCheckCount(mask: Int, state: Int): Int =
    (0 until BACKUP_CHECK_COUNT).count { backupCheckState(mask, it) == state }

private data class BackupMethod(val title: String, val description: String, val steps: List<String>, val limit: String)

private fun backupMethods(en: Boolean): List<BackupMethod> = if (en) listOf(
    BackupMethod("Google Account backup", "Online copy of supported device data and settings.", listOf(
        "Use your own Google Account and a trusted internet connection. Check available account storage.",
        "In Settings, search for Backup or open Google > All services > Backup. Menu names vary.",
        "Review the selected account and data categories. Choose Back up now and wait for completion.",
        "Check the latest backup date and included data. Review photos separately in Google Photos and confirm selected device folders are backed up."
    ), "Not every app supports backup or restore. Photos, downloads, app-specific conversations and authentication credentials may need separate methods."),
    BackupMethod("Backup to a computer", "Local copy of accessible personal files via USB.", listOf(
        "Use your own trusted computer and a USB data cable. Unlock the phone.",
        "Connect the phone. Tap its USB notification and select File transfer, if supported. USB debugging is not required.",
        "On the computer, open the phone storage and COPY accessible folders such as DCIM, Pictures, Download and Documents to a dated folder. Do not cut, move or delete originals.",
        "Open several copied files, check folder counts and sizes, and safely disconnect. Protect the computer and backup with encryption and restricted access."
    ), "File transfer does not capture all private app data, text messages, credentials or Android settings. The computer may require compatible file-transfer software."),
    BackupMethod("Backup to external storage", "Local copy to a compatible USB drive or microSD card.", listOf(
        "Check compatibility, free space and the correct external storage destination. Do not format a drive containing important data.",
        "Connect a compatible USB drive or insert a supported microSD card. Open the phone's trusted file manager.",
        "Select personal files and use Copy, then choose the external storage and a new dated folder. Wait for completion.",
        "Open copied files from the external destination. Eject safely, remove it before factory reset when appropriate, and keep it in a safe place."
    ), "A removable drive can be lost or fail; use encryption where supported and retain another independent copy. This does not capture private app data."),
    BackupMethod("Manufacturer backup tool", "Example: Samsung Smart Switch on compatible Galaxy devices.", listOf(
        "On a supported Samsung phone, look for Smart Switch in Settings > Accounts and backup, or obtain it from Samsung's official source. Other brands have their own tools.",
        "Choose a supported destination. For a computer, use official Smart Switch for Windows or Mac and connect via USB. For compatible external storage, open the external storage backup option in Smart Switch.",
        "Select the categories to copy, check available space, start backup and wait for completion.",
        "Review the completion message and included categories. Protect the resulting backup, and consult the manufacturer's official restore instructions."
    ), "Supported content, devices and menu names differ. Banking apps, protected content and some private app data may not transfer. Downloading tools or updates can require internet."),
    BackupMethod("Save selected data", "Separate backups for important files, contacts and app-specific data.", listOf(
        "In Google Photos, check the selected account, backup status and device folders. Or copy photos separately to trusted external storage.",
        "In Contacts, review where contacts are saved. Use the contacts app's export option if available, or verify account synchronization.",
        "In each messaging app, review its own backup or transfer option. For WhatsApp, look under Settings > Chats > Chat backup; check encrypted backup recovery requirements.",
        "Review account recovery, authentication apps, banking access, local downloads and protected folders. Use official transfer or recovery methods; never enter passwords or recovery codes into FoniWise."
    ), "Sync and backup are different. Deletions can synchronize across devices. A file copy is not a copy of every app's private data."),
    BackupMethod("Restore data", "Recover supported data from a backup you control.", listOf(
        "Identify the correct backup, date, account or external destination. Keep the original backup intact.",
        "Use the same official backup tool or supported restore process. Some Android data can only be restored during initial setup. A backup from a newer Android version may not restore onto an older version.",
        "Sign in only in trusted official apps. Follow app-specific recovery procedures for messages, banking and authentication.",
        "Check that important files open, contacts and messages are present where expected, and essential accounts work. If monitoring is suspected, do not automatically restore unknown apps or unsafe configurations."
    ), "Successful restoration of selected data does not prove that every item was saved. Do not erase your only backup or reset a working device merely to test restoration.")
) else listOf(
    BackupMethod("Backup în contul Google", "Copie online a datelor și setărilor acceptate.", listOf(
        "Folosește propriul cont Google și o conexiune la internet de încredere. Verifică spațiul disponibil în cont.",
        "În Setări caută Copie de siguranță sau deschide Google > Toate serviciile > Copie de siguranță. Denumirile diferă.",
        "Verifică contul selectat și categoriile de date. Alege Realizează copia de siguranță acum și așteaptă finalizarea.",
        "Verifică data ultimei copii și datele incluse. Consultă separat Google Foto și confirmă că folderele dorite sunt salvate."
    ), "Nu toate aplicațiile permit salvarea sau restaurarea. Fotografiile, descărcările, conversațiile și datele de autentificare pot necesita metode separate."),
    BackupMethod("Backup pe calculator", "Copie locală a fișierelor accesibile prin cablu USB.", listOf(
        "Folosește calculatorul propriu, de încredere, și un cablu USB pentru date. Deblochează telefonul.",
        "Conectează telefonul. Apasă notificarea USB și alege Transfer de fișiere, dacă este disponibil. Depanarea USB nu este necesară.",
        "Pe calculator, deschide stocarea telefonului și COPIAZĂ folderele accesibile, de exemplu DCIM, Pictures, Download și Documents, într-un folder cu data salvării. Nu muta și nu șterge originalele.",
        "Deschide câteva fișiere copiate, verifică numărul și dimensiunea lor și deconectează în siguranță. Protejează calculatorul și copia prin criptare și acces restricționat."
    ), "Transferul de fișiere nu salvează toate datele private ale aplicațiilor, SMS-urile, datele de autentificare sau setările Android. Calculatorul poate necesita un program compatibil de transfer."),
    BackupMethod("Backup pe memorie externă", "Copie locală pe stick USB sau card microSD compatibil.", listOf(
        "Verifică compatibilitatea, spațiul liber și destinația corectă. Nu formata o memorie care conține date importante.",
        "Conectează un stick USB compatibil sau introdu un card microSD acceptat. Deschide managerul de fișiere de încredere al telefonului.",
        "Selectează fișierele personale și folosește Copiere, apoi alege memoria externă și un folder nou cu data salvării. Așteaptă finalizarea.",
        "Deschide fișierele copiate de pe memoria externă. Deconectează în siguranță, scoate memoria înainte de resetare când este cazul și păstreaz-o într-un loc sigur."
    ), "Memoria detașabilă se poate pierde sau defecta; folosește criptarea unde este disponibilă și păstrează o altă copie independentă. Metoda nu salvează datele private ale tuturor aplicațiilor."),
    BackupMethod("Backup prin aplicația producătorului", "De exemplu, Samsung Smart Switch pe dispozitive Galaxy compatibile.", listOf(
        "Pe un Samsung compatibil caută Smart Switch în Setări > Conturi și backup sau obține aplicația din sursa oficială Samsung. Alte mărci au instrumente proprii.",
        "Alege o destinație acceptată. Pentru calculator folosește Smart Switch oficial pentru Windows sau Mac și conectează prin USB. Pentru memorie externă compatibilă alege opțiunea de backup extern din Smart Switch.",
        "Selectează categoriile de copiat, verifică spațiul liber, pornește salvarea și așteaptă finalizarea.",
        "Verifică mesajul de finalizare și categoriile incluse. Protejează copia rezultată și consultă instrucțiunile oficiale de restaurare."
    ), "Conținutul acceptat, dispozitivele și meniurile diferă. Aplicațiile bancare, conținutul protejat și unele date private pot să nu fie transferate. Descărcarea aplicației sau actualizărilor poate necesita internet."),
    BackupMethod("Salvarea selectivă a datelor", "Copii separate pentru fișiere, contacte și date importante ale aplicațiilor.", listOf(
        "În Google Foto verifică contul, starea copiei și folderele dispozitivului. Sau copiază fotografiile separat pe o memorie externă sigură.",
        "În Contacte verifică unde sunt salvate contactele. Folosește exportul din aplicația de contacte, dacă există, sau verifică sincronizarea contului.",
        "În fiecare aplicație de mesagerie verifică opțiunea proprie de backup sau transfer. În WhatsApp caută Setări > Conversații > Copie de siguranță; verifică condițiile de recuperare pentru backupul criptat.",
        "Verifică recuperarea conturilor, aplicațiile de autentificare, accesul bancar, descărcările și folderele protejate. Folosește metodele oficiale de transfer sau recuperare; nu introduce parole ori coduri de recuperare în FoniWise."
    ), "Sincronizarea și copia de siguranță sunt diferite. Ștergerile se pot sincroniza între dispozitive. Copierea fișierelor nu salvează datele private ale tuturor aplicațiilor."),
    BackupMethod("Restaurarea datelor", "Recuperarea datelor acceptate dintr-o copie pe care o controlezi.", listOf(
        "Identifică copia corectă, data, contul sau destinația externă. Păstrează copia originală intactă.",
        "Folosește același instrument oficial de backup sau o procedură de restaurare compatibilă. Unele date Android se pot recupera numai la configurarea inițială. O copie dintr-o versiune Android mai nouă poate fi incompatibilă cu una mai veche.",
        "Autentifică-te numai în aplicațiile oficiale de încredere. Urmează procedurile specifice pentru mesagerie, aplicații bancare și autentificare.",
        "Verifică dacă fișierele importante se deschid, contactele și mesajele sunt prezente unde te aștepți și conturile esențiale funcționează. Dacă suspectezi monitorizare, nu restaura automat aplicații necunoscute sau configurări nesigure."
    ), "Restaurarea cu succes a unor date nu dovedește că toate au fost salvate. Nu șterge singura copie și nu reseta un dispozitiv funcțional doar pentru a testa restaurarea.")
)

@Composable
internal fun FoniWiseBackupGuide(en: Boolean, onBack: () -> Unit, onSettings: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(-1) }
    var checks by rememberSaveable { mutableIntStateOf(0) }
    val methods = backupMethods(en)
    val back: () -> Unit = { if (page >= 0) page = -1 else onBack() }
    BackHandler(onBack = back)
    val checklistPage = methods.size
    Column(Modifier.fillMaxSize().background(Color.White)) {
        Surface(color = backupNavy, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FoniWiseNeonIconButton(onClick = back, focusBackground = backupNavy) { Icon(Icons.Filled.ArrowBack, b(en, "Înapoi", "Back"), tint = Color.White) }
                Text(if (page == checklistPage) b(en, "Verifică datele salvate", "Review backed-up data")
                    else methods.getOrNull(page)?.title ?: b(en, "Copii de siguranță", "Backups"),
                    Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.titleLarge)
            }
        }
        key(page) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (page == checklistPage) {
                    BackupChecklist(en, checks, { checks = it })
                } else if (page in methods.indices) {
                    val method = methods[page]
                    Text(method.description, fontWeight = FontWeight.Bold, color = backupNavy)
                    method.steps.forEachIndexed { index, step ->
                        Surface(color = backupLight, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${index + 1}.", color = backupGreen, fontWeight = FontWeight.Bold)
                                Text(step, Modifier.weight(1f), color = backupNavy)
                            }
                        }
                    }
                    Text(b(en, "De reținut", "Keep in mind"), fontWeight = FontWeight.Bold, color = backupNavy)
                    Text(method.limit, color = backupNavy)
                    if (page == 0 || page == 3) FoniWiseNeonOutlinedButton(onClick = onSettings, modifier = Modifier.fillMaxWidth()) {
                        Text(b(en, "Deschide Setări Android", "Open Android Settings"))
                    }
                    FoniWiseNeonButton(onClick = { page = checklistPage }, modifier = Modifier.fillMaxWidth()) {
                        Text(b(en, "Verifică datele salvate", "Review backed-up data"))
                    }
                } else {
                    Text(b(en, "O copie de siguranță (backup) este o copie a datelor păstrată separat de original. Alege metoda în funcție de telefon și echipamente.",
                        "A backup is a copy of data kept separately from the original. Choose a method based on your phone and equipment."), color = backupNavy)
                    methods.forEachIndexed { index, method ->
                        FoniWiseNeonCard(onClick = { page = index }, modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = backupPale)) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(method.title, fontWeight = FontWeight.Bold, color = backupNavy)
                                    Text(method.description, color = backupNavy, style = MaterialTheme.typography.bodyMedium)
                                }
                                Icon(Icons.Filled.ChevronRight, null, tint = backupNavy)
                            }
                        }
                    }
                    FoniWiseNeonButton(onClick = { page = checklistPage }, modifier = Modifier.fillMaxWidth()) {
                        Text(b(en, "Lista de verificare înainte de resetare", "Pre-reset checklist"))
                    }
                    Text(b(en, "Două copii independente", "Two independent copies"), fontWeight = FontWeight.Bold, color = backupNavy)
                    Text(b(en, "Pentru datele importante, păstrează două copii separate, de exemplu într-un cont protejat și pe o memorie externă criptată. Criptarea face datele greu de citit fără cheia potrivită. Păstrează cheia de recuperare separat și în siguranță.",
                        "For important data, keep two separate copies, for example in a protected account and on encrypted external storage. Encryption makes data difficult to read without the right key. Keep recovery keys separately and securely."), color = backupNavy)
                }
                Text(b(en, "Dacă suspectezi monitorizare abuzivă, folosește un dispozitiv sigur pentru a cere ajutor înainte de a copia date sau a modifica setările. Nu restaura automat aplicații necunoscute.",
                    "If you suspect abusive monitoring, use a safe device to seek help before copying data or changing settings. Do not automatically restore unfamiliar apps."), style = MaterialTheme.typography.bodySmall, color = backupNavy)
                Text(b(en, "FoniWise oferă instrucțiuni, nu creează sau verifică automat copiile și nu citește datele tale personale. Confirmările sunt manuale și temporare. Nu efectua o resetare dacă datele importante nu sunt salvate și verificate.",
                    "FoniWise provides guidance; it does not automatically create or verify backups or read your personal data. Confirmations are manual and temporary. Do not reset if important data has not been backed up and checked."), style = MaterialTheme.typography.bodySmall, color = backupNavy)
            }
        }
    }
}

@Composable
private fun BackupChecklist(en: Boolean, checks: Int, onChecks: (Int) -> Unit) {
    val labels = if (en) listOf("Photos and videos", "Contacts", "Documents and downloads", "Texts and call history", "WhatsApp and other conversations",
        "Important app data", "Account and password recovery", "Two-step authentication recovery", "Ability to recover saved data")
        else listOf("Fotografii și videoclipuri", "Contacte", "Documente și descărcări", "SMS-uri și istoricul apelurilor", "Conversații WhatsApp și alte aplicații",
            "Datele aplicațiilor importante", "Recuperarea accesului la conturi și parole", "Recuperarea autentificării în doi pași", "Posibilitatea de a recupera datele salvate")
    val confirmed = backupCheckCount(checks, 1)
    val excluded = backupCheckCount(checks, 2)
    val pending = BACKUP_CHECK_COUNT - confirmed - excluded
    Text(b(en, "Confirmă doar ce ai verificat tu. Alege Nu se aplică numai dacă nu ai acea categorie de date.",
        "Confirm only what you have checked yourself. Choose Not applicable only if you have no data in that category."), color = backupNavy)
    Surface(color = backupPale, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(b(en, "Confirmate: ", "Confirmed: ") + confirmed + "/" + BACKUP_CHECK_COUNT, fontWeight = FontWeight.Bold, color = backupNavy)
            Text(b(en, "Nu se aplică: ", "Not applicable: ") + excluded, color = backupNavy)
            Text(b(en, "Neconfirmate: ", "Not confirmed: ") + pending, color = backupNavy)
            LinearProgressIndicator(progress = { confirmed.toFloat() / BACKUP_CHECK_COUNT }, modifier = Modifier.fillMaxWidth(), color = backupGreen, trackColor = Color.White)
        }
    }
    labels.forEachIndexed { index, label ->
        val state = backupCheckState(checks, index)
        Surface(color = backupLight, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, fontWeight = FontWeight.SemiBold, color = backupNavy)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state == 1, onCheckedChange = { onChecks(setBackupCheckState(checks, index, if (it) 1 else 0)) },
                        modifier = Modifier.semantics { contentDescription = label + ": " + b(en, "Am verificat", "I checked") })
                    Text(b(en, "Am verificat", "I checked"), Modifier.weight(1f), color = backupNavy)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state == 2, onCheckedChange = { onChecks(setBackupCheckState(checks, index, if (it) 2 else 0)) },
                        modifier = Modifier.semantics { contentDescription = label + ": " + b(en, "Nu se aplică", "Not applicable") })
                    Text(b(en, "Nu se aplică", "Not applicable"), Modifier.weight(1f), color = backupNavy)
                }
            }
        }
    }
    Text(if (pending == 0) b(en, "Ai completat lista manuală. Aceasta nu garantează recuperarea tuturor datelor.",
        "You have completed the manual checklist. This does not guarantee recovery of all data.")
        else b(en, "Mai sunt verificări neconfirmate. Verifică-le înainte de resetare.", "Some checks remain unconfirmed. Review them before resetting."),
        fontWeight = FontWeight.Bold, color = if (pending == 0) backupNavy else Color(0xFF795000))
    FoniWiseNeonOutlinedButton(onClick = { onChecks(0) }, modifier = Modifier.fillMaxWidth()) {
        Text(b(en, "Resetează lista", "Reset checklist"))
    }
}

@Composable
internal fun FoniWiseBackupVisual(en: Boolean) {
    var cloud by rememberSaveable { mutableStateOf(false) }
    var external by rememberSaveable { mutableStateOf(false) }
    var lost by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(b(en, "Exemplu informativ", "Illustrative example"), fontWeight = FontWeight.Bold, color = backupNavy)
        Text(b(en, "Imaginează-ți o fotografie. Creează copii virtuale, apoi simulează pierderea originalului. Nu accesăm fișierele reale.",
            "Imagine a photo. Create virtual copies, then simulate losing the original. No real files are accessed."), color = backupNavy)
        BackupIllustrationTile(Icons.Filled.Smartphone, b(en, "Fotografie pe telefon", "Photo on phone"),
            if (lost) b(en, "Original pierdut (simulare)", "Original lost (simulation)") else b(en, "Original disponibil", "Original available"), !lost)
        Text(b(en, "Copii păstrate separat", "Copies kept separately"), fontWeight = FontWeight.Bold, color = backupNavy)
        BackupIllustrationTile(Icons.Filled.Cloud, b(en, "Copie în cloud", "Cloud copy"),
            if (cloud) b(en, "Copie virtuală creată", "Virtual copy created") else b(en, "Nicio copie", "No copy"), cloud)
        FoniWiseNeonOutlinedButton(onClick = { cloud = true }, enabled = !lost && !cloud, modifier = Modifier.fillMaxWidth()) {
            Text(b(en, "Creează copia în cloud", "Create cloud copy"))
        }
        BackupIllustrationTile(Icons.Filled.Storage, b(en, "Copie pe memorie externă", "External storage copy"),
            if (external) b(en, "Copie virtuală creată", "Virtual copy created") else b(en, "Nicio copie", "No copy"), external)
        FoniWiseNeonOutlinedButton(onClick = { external = true }, enabled = !lost && !external, modifier = Modifier.fillMaxWidth()) {
            Text(b(en, "Creează copia externă", "Create external copy"))
        }
        FoniWiseNeonButton(onClick = { lost = true }, enabled = !lost, modifier = Modifier.fillMaxWidth()) {
            Text(b(en, "Simulează pierderea originalului", "Simulate losing the original"))
        }
        if (lost) {
            Text(if (cloud || external) b(en, "Fotografia poate fi recuperată în acest exemplu din copia virtuală disponibilă.",
                "In this example, the photo can be recovered from an available virtual copy.")
                else b(en, "În acest exemplu nu există nicio copie pentru recuperare.", "In this example there is no recovery copy."),
                fontWeight = FontWeight.Bold, color = if (cloud || external) backupNavy else Color(0xFF795000))
            if (cloud || external) FoniWiseNeonOutlinedButton(onClick = { lost = false }, modifier = Modifier.fillMaxWidth()) {
                Text(b(en, "Recuperează fotografia virtuală", "Recover virtual photo"))
            }
        }
        Text(b(en, "În realitate, accesul la cont, integritatea copiei și compatibilitatea restaurării contează. Sincronizarea nu înlocuiește întotdeauna o copie independentă.",
            "In real life, account access, backup integrity and restore compatibility matter. Sync does not always replace an independent backup."), style = MaterialTheme.typography.bodySmall, color = backupNavy)
        FoniWiseNeonOutlinedButton(onClick = { cloud = false; external = false; lost = false }, modifier = Modifier.fillMaxWidth()) {
            Text(b(en, "Resetează simularea", "Reset simulation"))
        }
    }
}
@Composable
private fun BackupIllustrationTile(icon: ImageVector, title: String, status: String, available: Boolean) {
    Surface(color = if (available) backupPale else Color(0xFFF3F4F3), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, null, tint = backupNavy, modifier = Modifier.size(36.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontWeight = FontWeight.Bold, color = backupNavy)
                Text(status, color = backupNavy, style = MaterialTheme.typography.bodyMedium)
            }
            if (available) Icon(Icons.Filled.CheckCircle, null, tint = backupGreen)
        }
    }
}
