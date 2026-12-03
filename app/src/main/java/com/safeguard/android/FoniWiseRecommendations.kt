package com.safeguard.android

import java.util.Locale

internal enum class RecommendationCategory { BATTERY, PERFORMANCE, CONNECTIVITY, SECURITY, BACKUP }
internal enum class RecommendationAction { AUTONOMY, PERFORMANCE, BACKUP, SECURITY_STEPS, CACHE, PERMISSIONS_LESSON, APPS_SETTINGS, STORAGE_SETTINGS, WIFI_SETTINGS, BATTERY_SETTINGS, SCAN, TESTS, BATTERY_LESSON }
internal enum class RecommendationPriority { SAFETY, REVIEW, INFORMATION, LIMITED }
internal data class RecommendationDeviceReadings(val lowMemory: Boolean?, val totalBytes: Long?, val availableBytes: Long?)
internal data class RecommendationItem(
    val id: String, val category: RecommendationCategory, val priority: RecommendationPriority,
    val source: String, val finding: String, val meaning: String, val advice: String,
    val action: RecommendationAction? = null, val verification: String? = null
)
private fun rr(en: Boolean, ro: String, english: String) = if (en) english else ro
private fun rn(en: Boolean, value: Double) = String.format(if (en) Locale.US else Locale.forLanguageTag("ro-RO"), "%.1f", value)

/** Pure, deterministic rules over explicitly shared aggregates and existing session results.
 * No live sensor reads, app/file identifiers, permission requests, diagnosis or network calls. */
internal fun buildRecommendations(en: Boolean, results: List<PhoneCheckEvidence?>,
    device: RecommendationDeviceReadings? = null, scan: ScanReport? = null,
    autonomy: AutonomyComparison? = null): List<RecommendationItem> {
    val items = mutableListOf<RecommendationItem>()
    fun add(id: String, c: RecommendationCategory, p: RecommendationPriority,
        source: String, finding: String, meaning: String, advice: String, action: RecommendationAction? = null,
        verification: String? = null) {
        items += RecommendationItem(id, c, p, source, finding, meaning, advice, action, verification)
    }
    fun e(id: Int): PhoneCheckEvidence? = results.getOrNull(PHONE_CHECK_IDS.indexOf(id))?.takeUnless { it.skipped }
    val battery = e(6)?.takeIf { it.attempted }
    val perf = e(16)?.takeIf { it.attempted }?.performance
    val storage = e(17)?.takeIf { it.attempted }?.storageProbe
    val thermal = listOfNotNull(battery?.batteryReading?.thermalStatus, battery?.batterySeries?.worstThermalStatus).maxOrNull()
    val thermalSources = mutableListOf<String>()
    if (thermal != null && thermal >= PhoneThermalStatus.MODERATE || battery?.batterySeries?.stoppedForThermal == true)
        thermalSources += rr(en, "Baterie și încărcare", "Battery and charging")
    if (perf?.state == PerformanceState.THERMAL_STOP) thermalSources += rr(en, "Performanță", "Performance")
    if (storage?.state == StorageProbeState.THERMAL_STOP) thermalSources += rr(en, "Stocare", "Storage")
    if (thermalSources.isNotEmpty()) add("thermal", RecommendationCategory.BATTERY, RecommendationPriority.SAFETY,
        thermalSources.joinToString(" · "),
        rr(en, "A fost raportată o limitare termică sau oprire preventivă a unui test.", "Thermal throttling or a protective test stop was recorded."),
        rr(en, "Este o observație din sesiune, nu temperatura actuală și nu dovada unei defecțiuni. Android poate limita activitatea pentru protecție.", "This is a session observation, not the current temperature or proof of a fault. Android may limit activity for protection."),
        rr(en, "Oprește activitățile solicitante dacă telefonul este încă cald. Lasă-l să se răcească natural; nu porni teste de performanță sau stocare cât timp este cald.", "If the phone is still hot, stop demanding activity. Let it cool naturally; do not run performance or storage checks while hot."),
        verification = rr(en, "Numai după răcire, observă dacă încălzirea reapare în utilizarea obișnuită. Poți consulta din nou Baterie și încărcare, fără a provoca încălzirea. Dacă problema persistă, solicită o evaluare de service.", "Only after cooling, observe whether heating recurs in ordinary use. You can revisit Battery and charging without deliberately heating the phone. If the problem persists, seek professional assessment."))
    if (battery?.chargeState == PhoneChargeState.NOT_CHARGING) add("charging", RecommendationCategory.BATTERY, RecommendationPriority.REVIEW,
        rr(en, "Baterie și încărcare", "Battery and charging"),
        rr(en, "Alimentare conectată, dar Android nu a raportat încărcare.", "External power was connected but Android did not report charging."),
        rr(en, "Protecțiile bateriei, cablul, adaptorul sau conectorul pot influența încărcarea; cauza nu este stabilită.", "Battery protection, cable, adapter or connector may affect charging; the cause is not established."),
        rr(en, "Verifică limitele de încărcare în setări. Încearcă un cablu și un adaptor compatibile în stare bună, numai când telefonul nu este cald. Nu forța conectorul.", "Review charging limits in Settings. Try a compatible cable and adapter in good condition only when the phone is not hot. Do not force the connector."), RecommendationAction.BATTERY_SETTINGS,
        rr(en, "După răcire, dacă este cazul, schimbă un singur element (de exemplu cablul). Verifică din nou starea încărcării în condiții similare și dacă nivelul bateriei crește în timp. Nu compara direct puterea netă a bateriei cu puterea nominală a adaptorului.", "After cooling if necessary, change one element (for example the cable). Recheck charging status under similar conditions and whether the battery level rises over time. Do not directly compare net battery power with the adapter's rated power."))
    // These are interpretations of existing session evidence, not new measurements or health thresholds.
    if (battery != null) {
        val source = rr(en, "Baterie și încărcare", "Battery and charging")
        val current = battery.batteryReading?.currentMa?.takeIf { it.isFinite() }
        val series = battery.batterySeries
        if (battery.chargeState == null || battery.chargeState == PhoneChargeState.UNKNOWN)
            add("battery-state-limited", RecommendationCategory.BATTERY, RecommendationPriority.LIMITED, source,
                rr(en, "Starea de încărcare nu a putut fi stabilită din citirile partajate.", "Charging status could not be established from the shared readings."),
                rr(en, "Android poate furniza unele valori fără să furnizeze starea completă. O valoare lipsă nu indică o baterie defectă.", "Android may provide some values without the complete status. Missing values do not indicate a faulty battery."),
                rr(en, "Dacă ai o problemă de încărcare, verifică indicatorul Android și folosește un accesoriu compatibil, fără a forța conectorul.", "If you have a charging problem, review Android's indicator and use a compatible accessory without forcing the connector."), RecommendationAction.TESTS,
                rr(en, "Când telefonul nu este cald, poți repeta verificarea Baterie și încărcare și partaja noul rezultat din raport. Dacă starea rămâne indisponibilă, nu trage o concluzie din absența datelor.", "When the phone is not hot, you can repeat Battery and charging and share the new report result. If the status remains unavailable, do not draw a conclusion from missing data."))
        if (battery.chargeState == PhoneChargeState.FULL && battery.powerSource > 0)
            add("battery-full", RecommendationCategory.BATTERY, RecommendationPriority.INFORMATION, source,
                rr(en, "Android a raportat baterie încărcată complet în momentul citirii.", "Android reported a full battery at the time of the reading."),
                rr(en, "O baterie raportată ca plină poate primi puțin curent net sau deloc. Aceasta nu măsoară capacitatea rămasă, uzura sau sănătatea bateriei.", "A battery reported as full may receive little or no net current. This does not measure remaining capacity, wear or battery health."),
                rr(en, "Nu încerca să forțezi încărcarea suplimentară. Consultă setările dacă ai întrebări despre limita de încărcare.", "Do not try to force additional charging. Review settings if you have questions about the charging limit."), RecommendationAction.BATTERY_SETTINGS)
        if (battery.chargeState == PhoneChargeState.CHARGING && battery.powerSource > 0 && current != null && current <= 0.0)
            add("battery-current", RecommendationCategory.BATTERY, RecommendationPriority.REVIEW, source,
                rr(en, "Android a raportat încărcare, dar citirea instantanee a curentului net a fost ", "Android reported charging, but the instantaneous net-current reading was ") + rn(en, current) + " mA.",
                rr(en, "Curentul net la baterie poate varia în funcție de consumul telefonului, limitarea încărcării și momentul citirii. O singură valoare nu identifică o defecțiune sau puterea adaptorului.", "Net battery current may vary with phone activity, charging limits and reading time. One value does not identify a fault or adapter power."),
                rr(en, "Dacă nivelul bateriei nu crește în utilizarea obișnuită, verifică accesoriul compatibil și limitele de încărcare. Nu efectua teste dacă telefonul este cald.", "If the battery level does not rise in ordinary use, check the compatible accessory and charging limits. Do not run checks while the phone is hot."), RecommendationAction.TESTS,
                rr(en, "Repetă, dacă este sigur, o serie cu aceeași sursă de alimentare și activitate similară; compară și nivelul bateriei în timp. Nu folosi un singur eșantion pentru a estima timpul de încărcare.", "If safe, repeat a series with the same power source and similar activity; also compare the battery level over time. Do not estimate charging time from a single sample."))
        if (series != null && !series.stoppedForThermal) {
            val incomplete = !series.complete || series.samples != 30
            val noCurrent = series.currentSamples !in 1..series.samples || series.meanCurrentMa?.isFinite() != true
            val missing = series.currentSamples in 1 until series.samples
            if (series.powerSourceChanged || incomplete || noCurrent || missing) {
                val reasons = listOfNotNull(
                    rr(en, "Sursa de alimentare s-a schimbat în timpul seriei.", "The power source changed during the series.").takeIf { series.powerSourceChanged },
                    rr(en, "Seria este parțială.", "The series is partial.").takeIf { incomplete },
                    rr(en, "Nu există o medie de curent utilizabilă.", "No usable current average is available.").takeIf { noCurrent },
                    (rr(en, "Citiri de curent disponibile: ", "Available current readings: ") + series.currentSamples + "/" + series.samples + ".").takeIf { missing && !noCurrent }
                )
                add("battery-series-limited", RecommendationCategory.BATTERY, RecommendationPriority.LIMITED, source,
                    reasons.joinToString(" "),
                    rr(en, "O medie din condiții diferite sau citiri incomplete nu reprezintă o comparație controlată. Poate descrie doar observațiile disponibile, fără verdict despre autonomie ori încărcător.", "An average from different conditions or incomplete readings is not a controlled comparison. It can only describe available observations, without a verdict about battery life or the charger."),
                    rr(en, "Păstrează aceeași sursă și aceeași activitate dacă vrei să compari două măsurări. Dacă Android nu oferă valorile necesare, acceptă limita dispozitivului.", "Keep the same power source and activity if you want to compare two measurements. If Android does not provide the required values, accept the device limitation."), RecommendationAction.TESTS,
                    rr(en, "Dacă este sigur și util, repetă o singură serie completă și partajează rezultatul nou. Pentru evaluarea unei modificări de consum fără încărcător, folosește Asistent pentru autonomie.", "If safe and useful, repeat one complete series and share the new result. To evaluate a discharge change while unplugged, use the battery life assistant."))
            }
        }
    }
    if (autonomy != null) {
        val percent = autonomy.reductionPercent
        if (autonomy.limit == null && percent != null && percent.isFinite()) add("autonomy", RecommendationCategory.BATTERY, RecommendationPriority.INFORMATION,
            rr(en, "Asistent pentru autonomie", "Battery life assistant"),
            rr(en, "Diferență de consum mediu în comparația validă: ", "Mean discharge change in the valid comparison: ") + rn(en, percent) + "%",
            rr(en, "Un procent pozitiv indică reducerea consumului în fereastra măsurată; unul negativ indică o creștere. Nu prezice autonomia zilnică sau cauzalitatea.", "A positive percentage indicates reduced discharge in the measured window; a negative one indicates an increase. It does not predict daily battery life or causation."),
            rr(en, "Păstrează modificarea doar dacă îți este utilă și rezultatul se repetă în condiții comparabile; revino la setarea anterioară dacă afectează utilizarea.", "Keep the change only if useful and the result repeats under comparable conditions; restore the previous setting if usability suffers."), RecommendationAction.AUTONOMY,
            rr(en, "Repetă aceeași comparație numai în condiții similare. Un rezultat mai bun într-o singură fereastră nu garantează un câștig zilnic; o creștere sau lipsa reducerii nu dovedește o baterie uzată.", "Repeat the same comparison only under similar conditions. A better result in one window does not guarantee a daily gain; an increase or lack of reduction does not prove battery wear."))
        else add("autonomy-limited", RecommendationCategory.BATTERY, RecommendationPriority.LIMITED,
            rr(en, "Asistent pentru autonomie", "Battery life assistant"), rr(en, "Comparația nu este concludentă.", "The comparison is inconclusive."),
            rr(en, "Condițiile sau citirile nu îndeplinesc criteriile existente ale asistentului.", "Conditions or readings do not meet the assistant's existing criteria.") +
                (autonomy.limit?.let { " " + autonomyLimitLabel(en, it) } ?: ""),
            rr(en, "Consultă condițiile comparației înainte de a decide dacă o modificare ajută.", "Review the comparison conditions before deciding whether a change helps."), RecommendationAction.AUTONOMY,
            rr(en, "Corectează doar condiția semnalată, dacă este posibil, și reia măsurările înainte și după. Nu estima câștigul de autonomie dintr-o comparație nevalidă.", "Correct the indicated condition if possible and repeat the before-and-after measurements. Do not estimate battery-life gains from an invalid comparison."))
    }
    val total = device?.totalBytes
    val free = device?.availableBytes
    val validSpace = total != null && free != null && total > 0 && free in 0..total
    // Use the existing probe guard, not a generic device-health score or arbitrary speed threshold.
    val lowSpace = storage?.state == StorageProbeState.SPACE_LOW || (validSpace && storageSpaceGuard(free) == StorageProbeState.SPACE_LOW)
    if (lowSpace) add("space", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Analiza stocării / citiri Android", "Storage analysis / Android readings"),
        if (validSpace) rr(en, "Ultima citire partajată: ", "Last shared reading: ") + rn(en, free!! / 1073741824.0) + " GiB " + rr(en, "liberi.", "free.")
            + if (storage?.state == StorageProbeState.SPACE_LOW) rr(en, " O încercare de stocare a fost oprită din lipsa rezervei necesare.", " A storage attempt stopped because the required reserve was unavailable.") else ""
        else rr(en, "Testul nu a avut spațiul liber necesar pentru rezerva sa de siguranță.", "The test lacked free space for its safety reserve."),
        rr(en, "Pragul este cel al testului temporar, nu o certificare a stocării. Citirile pot proveni din momente diferite.", "This is the temporary test's threshold, not a storage-health certification. Readings may come from different times."),
        rr(en, "Verifică spațiul în Setări. Identifică fișierele mari sau aplicațiile nefolosite și confirmă copiile de siguranță înainte de orice ștergere.", "Review free space in Settings. Identify large files or unused apps and confirm backups before deleting anything."), RecommendationAction.STORAGE_SETTINGS)
    else if (validSpace) add("space-info", RecommendationCategory.PERFORMANCE, RecommendationPriority.INFORMATION,
        rr(en, "Citiri Android partajate", "Shared Android readings"),
        rn(en, free!! / 1073741824.0) + " / " + rn(en, total!! / 1073741824.0) + " GiB " + rr(en, "liberi / total.", "free / total."),
        rr(en, "Citirea nu identifică fișierele sau aplicațiile care ocupă spațiu.", "This reading does not identify which files or apps use space."),
        rr(en, "Nu șterge date doar pe baza acestui număr. Dacă ai nevoie de spațiu, verifică mai întâi conținutul și copiile de siguranță.", "Do not delete data solely because of this number. If you need space, review the content and backups first."), RecommendationAction.STORAGE_SETTINGS)
    if (device?.lowMemory == true) add("ram", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Citiri RAM Android", "Android RAM readings"), rr(en, "Android a raportat presiune asupra memoriei.", "Android reported memory pressure."),
        rr(en, "Activitatea aplicațiilor poate contribui; nu identificăm automat aplicația responsabilă.", "App activity may contribute; we do not automatically identify the responsible app."),
        rr(en, "Închide normal aplicațiile nefolosite; dacă problema persistă, verifică aplicațiile solicitante sau repornește telefonul după salvarea lucrului. Nu forța închiderea sistematică.", "Close unused apps normally; if the issue persists, review demanding apps or restart after saving your work. Do not routinely force-stop apps."), RecommendationAction.APPS_SETTINGS)
    if (storage?.state in listOf(StorageProbeState.MISMATCH, StorageProbeState.ERROR, StorageProbeState.CLEANUP_ERROR))
        add("storage-error", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
            rr(en, "Analiza stocării", "Storage analysis"), rr(en, "Testul fișierului temporar nu s-a încheiat cu succes.", "The temporary-file check did not finish successfully."),
            rr(en, "Eroarea este limitată la operația efectuată; nu dovedește deteriorarea întregii stocări.", "The error is limited to the attempted operation; it does not prove damage to the entire storage."),
            rr(en, "Protejează datele importante prin copii de siguranță. Nu repeta insistent testul; dacă erorile persistă și în utilizarea obișnuită, solicită service.", "Protect important data with backups. Do not repeatedly run the check; if errors persist in ordinary use, seek service."), RecommendationAction.BACKUP)
    if (perf?.state in listOf(PerformanceState.TIME_LIMIT, PerformanceState.ERROR))
        add("performance-limit", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
            rr(en, "Performanță controlată", "Controlled performance"), rr(en, "Sarcina scurtă nu a produs o serie validă.", "The short task did not produce a valid series."),
            rr(en, "Planificarea Android și activitatea concomitentă pot influența timpul; nu există verdict de performanță generală.", "Android scheduling and concurrent activity may affect timing; there is no overall performance verdict."),
            rr(en, "Dacă telefonul pare lent, salvează lucrul, închide normal aplicațiile nefolosite și verifică presiunea RAM și spațiul. Nu forța teste repetate.", "If the phone feels slow, save your work, close unused apps normally and review RAM pressure and free space. Do not force repeated tests."), RecommendationAction.PERFORMANCE)
    val wifi = e(9)?.takeIf { it.attempted }
    val wifiSignal = wifi?.wifiRssi?.let(::wifiRssiOrNull)
    val wifiWeak = wifi?.wifiState in listOf(PhoneWifiState.WIFI_VALIDATED, PhoneWifiState.WIFI_UNVALIDATED, PhoneWifiState.WIFI_CAPTIVE_PORTAL) &&
        wifiSignal != null && wifiSignal < -67 // same weak/very weak boundary as the existing analyzer
    val wifiInterrupted = wifiStabilityNeedsReview(wifi?.wifiStability)
    if (wifi?.wifiState == PhoneWifiState.WIFI_CAPTIVE_PORTAL)
        add("wifi-portal", RecommendationCategory.CONNECTIVITY, RecommendationPriority.REVIEW,
            rr(en, "Analizor Wi-Fi", "Wi-Fi analyzer"), rr(en, "Android a raportat o rețea care cere autentificare.", "Android reported a network requiring sign-in."),
            rr(en, "Conectarea Wi-Fi nu înseamnă acces la internet.", "A Wi-Fi connection does not imply internet access."),
            rr(en, "Autentifică-te numai în rețele cunoscute și verifică pagina înainte de a introduce date. Pentru operațiuni sensibile folosește o conexiune de încredere.", "Sign in only on trusted networks and check the page before entering data. Use a trusted connection for sensitive tasks."), RecommendationAction.WIFI_SETTINGS)
    if (wifiWeak || wifiInterrupted || wifi?.wifiState == PhoneWifiState.WIFI_UNVALIDATED)
        add("wifi", RecommendationCategory.CONNECTIVITY, RecommendationPriority.REVIEW,
            rr(en, "Analizor Wi-Fi", "Wi-Fi analyzer"),
            (if (wifiWeak) rr(en, "Semnal observat: ", "Observed signal: ") + wifiSignal + " dBm. " else "") +
                (if (wifiInterrupted) rr(en, "Seria include eșantioane fără aceeași rețea sau fără validare Android.", "The series includes samples without the same network or Android validation.") else if (wifi?.wifiState == PhoneWifiState.WIFI_UNVALIDATED) rr(en, "Conexiunea nu a fost validată de Android.", "The connection was not validated by Android.") else ""),
            rr(en, "Distanța, obstacolele, routerul sau serviciul de internet pot contribui. Nu măsurăm aici viteza internetului ori pierderea pachetelor.", "Distance, obstacles, the router or internet service may contribute. This does not measure internet speed or packet loss."),
            rr(en, "Compară funcționarea aproape de router și pe alt dispozitiv conectat la aceeași rețea. Verifică dacă problema este locală sau comună; nu schimba setări la întâmplare.", "Compare operation near the router and on another device on the same network. Check if the problem is local or shared; do not change settings at random."), RecommendationAction.WIFI_SETTINGS)
    val mobile = e(15)?.takeIf { it.attempted }?.mobileReport
    val delta = mobilePointDelta(mobile?.pointA, mobile?.pointB)
    if (delta != null && delta != 0) add("mobile-compare", RecommendationCategory.CONNECTIVITY, RecommendationPriority.INFORMATION,
        rr(en, "Analizor rețea mobilă", "Mobile network analyzer"),
        rr(en, "Diferență RSRP B−A în punctele comparabile: ", "RSRP difference B−A in comparable points: ") + (if (delta > 0) "+" else "") + delta + " dB.",
        rr(en, "O valoare pozitivă înseamnă semnal mai puternic la punctul B; aceasta nu certifică viteza sau acoperirea.", "A positive value means stronger signal at point B; this does not certify speed or coverage."),
        rr(en, "Dacă ai probleme de conectivitate, încearcă punctul cu semnal mai puternic, într-un loc sigur, și observă dacă utilizarea reală se îmbunătățește.", "If you have connectivity problems, try the point with stronger signal in a safe place and observe whether actual use improves."))
    if (mobile?.snapshot?.state == MobileState.NO_REGISTERED) add("mobile-no-registration", RecommendationCategory.CONNECTIVITY, RecommendationPriority.LIMITED,
        rr(en, "Analizor rețea mobilă", "Mobile network analyzer"),
        rr(en, "Nu a fost disponibilă o celulă înregistrată pentru analiză.", "No registered cell was available for analysis."),
        rr(en, "Acoperirea, starea radioului și accesul Android pot afecta citirile; nu este dovada unui SIM defect.", "Coverage, radio state and Android access may affect readings; this does not prove a faulty SIM."),
        rr(en, "Dacă nu ai serviciu mobil, verifică modul avion și acoperirea operatorului. Nu reseta setările de rețea doar pe baza acestei observații.", "If you have no mobile service, check airplane mode and carrier coverage. Do not reset network settings solely on this observation."))
    val gps = e(14)?.takeIf { it.attempted }
    if (gps?.gpsState == PhoneGpsState.TIMEOUT) add("gps-timeout", RecommendationCategory.CONNECTIVITY, RecommendationPriority.REVIEW,
        "GPS", rr(en, "Nu s-a obținut o poziție GPS în intervalul testului.", "No GPS fix was obtained within the check window."),
        rr(en, "Clădirile și vizibilitatea cerului pot afecta recepția; lipsa unei poziții nu stabilește un defect.", "Buildings and sky visibility may affect reception; lack of a fix does not establish a fault."),
        rr(en, "Dacă navigația este afectată, verifică localizarea și încearcă în aer liber, într-un loc sigur, fără a folosi telefonul în mers.", "If navigation is affected, review location settings and try outdoors in a safe place, without using the phone while moving."))
    val bt = e(10)?.takeIf { it.attempted }
    if (bt != null && bluetoothCheckStatus(bt) == PhoneCheckStatus.REVIEW) add("bluetooth", RecommendationCategory.CONNECTIVITY, RecommendationPriority.REVIEW,
        "Bluetooth", rr(en, "A fost înregistrată o observație neclară sau negativă privind accesoriul.", "An unclear or negative accessory observation was recorded."),
        rr(en, "Accesoriul, profilul audio și conexiunea pot influența rezultatul.", "The accessory, audio profile and connection may affect the result."),
        rr(en, "Verifică încărcarea accesoriului și încearcă un accesoriu audio cunoscut. Evită resetarea tuturor conexiunilor fără motiv.", "Check the accessory charge and try a known audio accessory. Avoid resetting all connections without reason."))
    val touch = e(0)
    if (touch != null && (touch.count in 1..47 || (touch.touchTrace?.gaps ?: 0) > 0)) add("touch", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Ecran tactil", "Touchscreen"),
        rr(en, "Zone detectate: ", "Detected areas: ") + touch.count + "/48. " + (touch.touchTrace?.let { rr(en, "Marcaje orientative de discontinuitate: ", "Indicative discontinuity markers: ") + it.gaps + "." } ?: ""),
        rr(en, "Zonele neatinse și pauzele din glisare nu dovedesc pixeli tactili defecți; folia și gesturile de sistem pot influența rezultatul.", "Untouched areas and drag pauses do not prove faulty touch pixels; a protector and system gestures may affect results."),
        rr(en, "Dacă dificultatea persistă în utilizarea obișnuită, curăță delicat ecranul, verifică folia și solicită service dacă aceeași zonă nu răspunde repetat.", "If difficulty persists in ordinary use, gently clean the screen, check the protector and seek service if the same area repeatedly fails to respond."))
    val display = e(1)
    if (display != null && phoneCheckStatus(1, display) == PhoneCheckStatus.REVIEW) add("display", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Afișaj", "Display"), rr(en, "Ai înregistrat o posibilă anomalie vizuală.", "You recorded a possible visual anomaly."),
        rr(en, "Observația manuală nu confirmă cauza și nu măsoară fiecare pixel.", "Manual observation does not confirm the cause or measure every pixel."),
        rr(en, "Verifică dacă semnul este vizibil și în alte aplicații după curățare delicată. Dacă persistă, solicită o evaluare de service.", "Check whether the mark is visible in other apps after gentle cleaning. If it persists, seek professional assessment."))
    val sensors = e(4)?.takeIf { it.attempted }
    if (sensors != null && sensors.available > 0 && sensors.count < sensors.available) add("sensors", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Senzori", "Sensors"), rr(en, "Reacții observate: ", "Observed responses: ") + sensors.count + "/" + sensors.available,
        rr(en, "Poziția, lumina sau lipsa unei mișcări potrivite pot afecta reacția; citirile nu certifică calibrarea.", "Position, light or unsuitable motion may affect response; readings do not certify calibration."),
        rr(en, "Dacă o funcție dependentă de senzori nu merge normal, verifică dacă husa sau folia acoperă zona senzorilor. Nu utiliza magneți puternici.", "If a sensor-dependent feature does not work normally, check whether a case or protector covers the sensor area. Do not use strong magnets."))
    val multi = e(5)
    if (multi?.count == 1) add("multitouch", RecommendationCategory.PERFORMANCE, RecommendationPriority.LIMITED,
        "Multitouch", rr(en, "A fost observată o singură atingere simultană.", "One simultaneous touch was observed."),
        rr(en, "Nu cunoaștem limita maximă reală a ecranului din această observație.", "This observation does not establish the screen's true maximum."),
        rr(en, "Dacă gesturile cu două degete nu funcționează, verifică dacă aplicația le acceptă și dacă gesturile Android le interceptează.", "If two-finger gestures do not work, check whether the app supports them and whether Android gestures intercept them."))
    val mic = e(11)?.takeIf { it.attempted && !it.permissionDenied && !it.mediaError }
    val audio = mic?.audioSummary
    if (audio != null && audio.samples > 0 && audio.fullScaleSamples in 1..audio.samples) add("mic-clipping", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Microfon", "Microphone"), rr(en, "Eșantioane la limita digitală: ", "Full-scale samples: ") + audio.fullScaleSamples + "/" + audio.samples,
        rr(en, "Poate exista saturație digitală, dar nu cunoaștem sensibilitatea calibrată sau cauza.", "Digital clipping may be present, but calibrated sensitivity and cause are unknown."),
        rr(en, "În vorbirea obișnuită păstrează o distanță normală și evită acoperirea microfonului. Nu provoca sunete puternice pentru test.", "When speaking normally, keep a normal distance and avoid covering the microphone. Do not generate loud sounds for testing."))
    else if (mic != null && microphoneCheckStatus(mic) == PhoneCheckStatus.REVIEW) add("mic-review", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Microfon", "Microphone"), rr(en, "Ai înregistrat o posibilă problemă audio.", "A possible audio issue was recorded."),
        rr(en, "Profilul audio, accesoriile și mediul pot influența sunetul.", "Audio profile, accessories and surroundings may affect sound."),
        rr(en, "Verifică accesoriile audio și comutatorul Android al microfonului. Dacă problema persistă în aplicații diferite, solicită service.", "Check audio accessories and Android's microphone toggle. If the issue persists across different apps, seek service."))
    if (scan != null) {
        val special = scan.specialAccess.size
        val sensitive = scan.permissionApps.size
        val unknown = ScanCheck.values().count { scan.coverageFor(it).hasUnknown() }
        if (special > 0 || sensitive > 0) add("security-access", RecommendationCategory.SECURITY, RecommendationPriority.REVIEW,
            rr(en, "Scanare de securitate locală", "Local security scan"),
            rr(en, "Accesări speciale raportate: ", "Reported special access entries: ") + special + rr(en, "; aplicații cu permisiuni sensibile: ", "; apps with sensitive permissions: ") + sensitive + ".",
            rr(en, "O permisiune sau accesare specială nu dovedește o amenințare. Analiza acoperă numai datele accesibile.", "A permission or special access does not prove a threat. The review covers only accessible data."),
            rr(en, "Consultă constatările scanării și verifică dacă recunoști aplicațiile și scopul accesului. Nu revoca permisiuni necesare sau servicii de accesibilitate fără a înțelege efectul.", "Review scan findings and check whether you recognize the apps and purpose of access. Do not revoke necessary permissions or accessibility services without understanding the effect."), RecommendationAction.SCAN)
        if (unknown > 0) add("security-coverage", RecommendationCategory.SECURITY, RecommendationPriority.LIMITED,
            rr(en, "Scanare de securitate locală", "Local security scan"),
            rr(en, "Categorii parțiale sau indisponibile: ", "Partial or unavailable categories: ") + unknown + ".",
            rr(en, "Lipsa citirilor nu dovedește nici siguranță, nici o amenințare.", "Missing readings prove neither safety nor a threat."),
            rr(en, "Consultă categoriile incomplete manual dacă dorești; nu acorda permisiuni doar pentru a elimina această stare.", "Review incomplete categories manually if desired; do not grant permissions merely to remove this state."), RecommendationAction.SECURITY_STEPS)
    }
    return items.sortedWith(compareBy<RecommendationItem> { it.priority.ordinal }.thenBy { it.category.ordinal })
}

internal fun recommendationTitle(en: Boolean, c: RecommendationCategory): String = when (c) {
    RecommendationCategory.BATTERY -> rr(en, "Baterie și autonomie", "Battery and autonomy")
    RecommendationCategory.PERFORMANCE -> rr(en, "Performanță și stocare", "Performance and storage")
    RecommendationCategory.CONNECTIVITY -> rr(en, "Internet și conectivitate", "Internet and connectivity")
    RecommendationCategory.SECURITY -> rr(en, "Securitate și confidențialitate", "Security and privacy")
    RecommendationCategory.BACKUP -> rr(en, "Protejarea datelor", "Data protection")
}


// Optional routes chosen by the user, independent of available evidence.
// They do not create findings, new measurements, automatic actions or a diagnosis.
internal data class BatteryPracticalPath(
    val title: String, val explanation: String, val advice: String, val verification: String,
    val action: RecommendationAction
)
internal fun batteryPracticalPaths(en: Boolean): List<BatteryPracticalPath> = listOf(
    BatteryPracticalPath(
        rr(en, "Telefonul se descarcă repede", "The phone discharges quickly"),
        rr(en, "Consumul depinde de ecran, aplicații, conectivitate și activitate. Un singur curent instantaneu nu arată cât va dura bateria într-o zi.", "Discharge depends on the display, apps, connectivity and activity. A single instantaneous current reading does not show how long the battery will last in a day."),
        rr(en, "Când telefonul nu este cald, alege o singură modificare: luminozitate confortabilă, economisirea energiei sau o opțiune pentru o aplicație neesențială. Nu restricționa aplicațiile necesare apelurilor, alarmelor sau securității.", "When the phone is not hot, choose one change: comfortable brightness, battery saver or an option for a nonessential app. Do not restrict apps needed for calls, alarms or security."),
        rr(en, "Folosește Asistent pentru autonomie pentru o măsurare înainte și după, fără încărcător și în condiții comparabile. Păstrează schimbarea numai dacă te ajută.", "Use the battery life assistant for a before-and-after measurement while unplugged and under comparable conditions. Keep the change only if it helps."), RecommendationAction.AUTONOMY),
    BatteryPracticalPath(
        rr(en, "Încărcarea pare lentă sau se întrerupe", "Charging seems slow or interrupted"),
        rr(en, "Telefonul poate limita încărcarea aproape de nivelul stabilit, din cauza temperaturii sau a condițiilor de alimentare. Puterea netă măsurată la baterie diferă de puterea adaptorului.", "The phone may limit charging near its configured level or due to temperature or power conditions. Net power measured at the battery differs from adapter power."),
        rr(en, "Verifică limitele de încărcare în setări. Când telefonul nu este cald, încearcă un singur cablu sau adaptor compatibil, în stare bună. Nu forța conectorul.", "Review charging limits in settings. When the phone is not hot, try one compatible cable or adapter in good condition. Do not force the connector."),
        rr(en, "În Baterie și încărcare, verifică starea și o serie cu sursa neschimbată, apoi observă nivelul în timp. Partajează noul rezultat din raport dacă vrei o interpretare actualizată.", "In Battery and charging, review status and a series with the power source unchanged, then observe the level over time. Share the new report result if you want an updated interpretation."), RecommendationAction.TESTS),
    BatteryPracticalPath(
        rr(en, "Telefonul se încălzește", "The phone gets hot"),
        rr(en, "Temperatura bateriei și limitarea termică Android sunt informații diferite. Nicio limitare raportată nu garantează că telefonul este rece.", "Battery temperature and Android thermal throttling are different information. No reported throttling does not guarantee that the phone is cool."),
        rr(en, "Dacă telefonul este neobișnuit de fierbinte, oprește activitățile solicitante și întrerupe încărcarea dacă poți face acest lucru în siguranță. Lasă-l să se răcească natural; nu provoca încălzirea pentru test.", "If the phone is unusually hot, stop demanding activity and disconnect charging if it is safe to do so. Let it cool naturally; do not deliberately heat it for a check."),
        rr(en, "Numai după răcire, urmărește dacă problema reapare în utilizarea normală. Nu porni teste de performanță sau stocare cât timp telefonul este cald; dacă încălzirea neobișnuită persistă, solicită service.", "Only after cooling, observe whether the issue recurs in normal use. Do not start performance or storage checks while the phone is hot; if unusual heating persists, seek service."), RecommendationAction.BATTERY_LESSON)
)
