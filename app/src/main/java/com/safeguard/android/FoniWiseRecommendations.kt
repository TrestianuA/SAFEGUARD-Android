package com.safeguard.android

import java.util.Locale

internal enum class RecommendationCategory { BATTERY, PERFORMANCE, CONNECTIVITY, SECURITY, BACKUP }
internal enum class RecommendationAction { AUTONOMY, PERFORMANCE, BACKUP, SECURITY_STEPS, CACHE, PERMISSIONS_LESSON, APPS_SETTINGS, STORAGE_SETTINGS, WIFI_SETTINGS, BATTERY_SETTINGS, SCAN, TESTS, BATTERY_LESSON, RAM_LESSON, PRIVACY_GUIDE, PHONE_GUIDE, BACKUP_LESSON, RESET_LESSON, TOUCH_CHECK, DISPLAY_CHECK, SENSORS_CHECK, MULTITOUCH_CHECK, MIC_CHECK }
internal fun recommendationCheckId(action: RecommendationAction): Int? = when (action) {
    RecommendationAction.TOUCH_CHECK -> 0
    RecommendationAction.DISPLAY_CHECK -> 1
    RecommendationAction.SENSORS_CHECK -> 4
    RecommendationAction.MULTITOUCH_CHECK -> 5
    RecommendationAction.MIC_CHECK -> 11
    else -> null
}
internal enum class RecommendationPriority { SAFETY, REVIEW, INFORMATION, LIMITED }
internal data class RecommendationDeviceReadings(val lowMemory: Boolean?, val totalBytes: Long?, val availableBytes: Long?)
internal data class RecommendationItem(
    val id: String, val category: RecommendationCategory, val priority: RecommendationPriority,
    val source: String, val finding: String, val meaning: String, val advice: String,
    val action: RecommendationAction? = null, val verification: String? = null
)
private fun rr(en: Boolean, ro: String, english: String) = if (en) english else ro
private fun rn(en: Boolean, value: Double) = String.format(if (en) Locale.US else Locale.forLanguageTag("ro-RO"), "%.1f", value)


/** A display-only summary of the last explicitly shared, valid storage reading. */
internal data class RecommendationStorageOverview(val totalBytes: Long, val freeBytes: Long) {
    val usedBytes: Long get() = totalBytes - freeBytes
    val freeFraction: Double get() = freeBytes.toDouble() / totalBytes
    val usedFraction: Double get() = usedBytes.toDouble() / totalBytes
    fun freePercent(en: Boolean): String = storagePercentLabel(en, freeFraction)
    fun usedPercent(en: Boolean): String = storagePercentLabel(en, usedFraction)
}
internal fun recommendationStorageOverview(device: RecommendationDeviceReadings?): RecommendationStorageOverview? {
    val readings = device ?: return null
    val total = readings.totalBytes ?: return null
    val free = readings.availableBytes ?: return null
    return if (total > 0 && free in 0..total) RecommendationStorageOverview(total, free) else null
}
internal fun storageAmountLabel(en: Boolean, bytes: Long): String = when {
    bytes == 0L -> "0 GiB"
    bytes >= 1073741824L / 10 -> rn(en, bytes / 1073741824.0) + " GiB"
    bytes >= 1048576L / 10 -> rn(en, bytes / 1048576.0) + " MiB"
    else -> bytes.toString() + " B"
}
private fun storagePercentLabel(en: Boolean, fraction: Double): String = when {
    fraction > 0.0 && fraction < 0.001 -> rr(en, "sub ", "under ") + rn(en, 0.1) + "%"
    fraction < 1.0 && fraction > 0.999 -> rr(en, "peste ", "over ") + rn(en, 99.9) + "%"
    else -> rn(en, fraction * 100.0) + "%"
}

/** Pure, deterministic rules over recorded session aggregates and explicitly shared device readings.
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
                rr(en, "Starea de încărcare nu a putut fi stabilită din citirile înregistrate.", "Charging status could not be established from the recorded readings."),
                rr(en, "Android poate furniza unele valori fără să furnizeze starea completă. O valoare lipsă nu indică o baterie defectă.", "Android may provide some values without the complete status. Missing values do not indicate a faulty battery."),
                rr(en, "Dacă ai o problemă de încărcare, verifică indicatorul Android și folosește un accesoriu compatibil, fără a forța conectorul.", "If you have a charging problem, review Android's indicator and use a compatible accessory without forcing the connector."), RecommendationAction.TESTS,
                rr(en, "Când telefonul nu este cald, poți repeta verificarea Baterie și încărcare și înregistra noul rezultat. Dacă starea rămâne indisponibilă, nu trage o concluzie din absența datelor.", "When the phone is not hot, you can repeat Battery and charging and record the new result. If the status remains unavailable, do not draw a conclusion from missing data."))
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
                    rr(en, "Dacă este sigur și util, repetă o singură serie completă și înregistrează rezultatul nou. Pentru evaluarea unei modificări de consum fără încărcător, folosește Asistent pentru autonomie.", "If safe and useful, repeat one complete series and record the new result. To evaluate a discharge change while unplugged, use the battery life assistant."))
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
    // Existing probe reserve, not a generic low-space or device-health threshold.
    val lowSpace = storage?.state == StorageProbeState.SPACE_LOW || (validSpace && storageSpaceGuard(free) == StorageProbeState.SPACE_LOW)
    if (lowSpace) add("space", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Testul de stocare / ultima citire din Android", "Storage check / last Android reading"),
        if (validSpace) rr(en, "La ultima citire mai aveai ", "At the last reading you had ") + storageAmountLabel(en, free!!) + rr(en, " liberi.", " free.")
            + if (storage?.state == StorageProbeState.SPACE_LOW) rr(en, " O încercare de testare a stocării a fost oprită din lipsa spațiului necesar.", " A storage attempt stopped because the required free space was unavailable.") else ""
        else rr(en, "Testul a fost oprit deoarece nu avea suficient spațiu liber pentru a rula în siguranță.", "The check stopped because it did not have enough free space to run safely."),
        rr(en, "Testul are nevoie de cel puțin ", "The check needs at least ") + ((STORAGE_RESERVE_BYTES + STORAGE_PROBE_BYTES) / 1048576L) +
            rr(en, " MiB liberi (aproximativ un sfert de GiB), pentru fișierul temporar și o rezervă de siguranță. Aceasta este condiția testului, nu o limită generală pentru funcționarea telefonului. Ultima citire și oprirea testului pot fi din momente diferite.", " MiB free (about a quarter of a GiB), for its temporary file and safety reserve. This is the check's requirement, not a general limit for phone operation. The last reading and the stopped attempt may be from different times."),
        rr(en, "Deschide setările stocării și vezi ce ocupă spațiul. Verifică mai întâi videoclipurile, fișierele descărcate și aplicațiile nefolosite. Salvează fișierele importante și verifică dacă poți deschide copiile înainte de ștergere. Nu șterge datele aplicațiilor la întâmplare.", "Open storage settings and see what uses space. Review videos, downloads and unused apps first. Back up important files and check that the copies open before deleting. Do not clear app data at random."), RecommendationAction.STORAGE_SETTINGS,
        rr(en, "Revino la citirile Android, apasă «Actualizează stocarea», apoi «Folosește citirile în recomandări». Compară spațiul liber înainte și după. Nu trebuie să repeți testul de scriere doar ca să verifici spațiul eliberat.", "Return to Android readings, tap “Refresh storage”, then “Use these readings in recommendations”. Compare free space before and after. You do not need to repeat the write check just to confirm freed space."))
    else if (validSpace) add("space-info", RecommendationCategory.PERFORMANCE, RecommendationPriority.INFORMATION,
        rr(en, "Ultima citire din Android, trimisă către recomandări", "Last Android reading shared with recommendations"),
        rr(en, "Ai ", "You have ") + storageAmountLabel(en, free!!) + rr(en, " liberi din ", " free out of ") + storageAmountLabel(en, total!!) + ".",
        rr(en, "Spațiul liber este cel rămas pentru fotografii, filmări, aplicații și actualizări. Dacă descarci fișiere mari sau filmezi mult, se poate umple. Verifică spațiul cerut înaintea unei descărcări ori actualizări mari. FoniWise nu poate spune din aceste cifre ce fișiere ocupă spațiul sau dacă o anumită operație va încăpea.", "Free space is what remains for photos, videos, apps and updates. Large downloads or long recordings can fill it. Check the space required before a large download or update. FoniWise cannot tell from these figures which files use space or whether a particular operation will fit."),
        rr(en, "Dacă nu ai nevoie de spațiu și telefonul funcționează normal, nu trebuie să ștergi nimic. Dacă vrei să eliberezi spațiu, deschide setările stocării și verifică, pe rând:\n1. Fotografii și videoclipuri de care nu mai ai nevoie.\n2. Fișiere descărcate și uitate.\n3. Aplicații pe care nu le mai folosești.\n4. Fișiere temporare (cache) ale aplicațiilor care ocupă mult spațiu.\nSalvează fișierele importante și verifică dacă poți deschide copiile înainte de ștergere. Nu confunda «Șterge cache» cu «Șterge date»: a doua opțiune poate șterge setări și informații locale.", "If you do not need space and your phone works normally, you do not need to delete anything. If you want to free space, open storage settings and review, in order:\n1. Photos and videos you no longer need.\n2. Forgotten downloads.\n3. Apps you no longer use.\n4. Temporary files (cache) of apps using lots of space.\nBack up important files and check that the copies open before deleting. Do not confuse “Clear cache” with “Clear data”: the latter may remove settings and local information."), RecommendationAction.STORAGE_SETTINGS,
        rr(en, "Revino la citirile Android, apasă «Actualizează stocarea», apoi «Folosește citirile în recomandări». Compară spațiul liber cu valoarea de mai sus. Mai mult spațiu liber nu înseamnă neapărat un telefon mai rapid.", "Return to Android readings, tap “Refresh storage”, then “Use these readings in recommendations”. Compare free space with the value above. More free space does not necessarily mean a faster phone."))
    if (device?.lowMemory == true) add("ram", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Citiri RAM Android", "Android RAM readings"), rr(en, "Android a raportat presiune asupra memoriei.", "Android reported memory pressure."),
        rr(en, "Activitatea aplicațiilor poate contribui; nu identificăm automat aplicația responsabilă. Memoria RAM folosită pentru cache nu este automat o problemă.", "App activity may contribute; we do not automatically identify the responsible app. RAM used for caching is not automatically a problem."),
        rr(en, "Salvează lucrul și închide normal o aplicație nefolosită. Dacă problema persistă, verifică aplicațiile solicitante sau repornește telefonul după salvarea lucrului. Nu forța închiderea sistematică și nu instala aplicații de curățare RAM doar pe baza citirii.", "Save your work and close one unused app normally. If the issue persists, review demanding apps or restart after saving your work. Do not routinely force-stop apps or install RAM cleaners solely on this reading."), RecommendationAction.APPS_SETTINGS,
        rr(en, "Revino la citirile RAM, actualizează și partajează rezultatul. Observă și dacă aceeași activitate obișnuită răspunde mai bine; dispariția presiunii nu garantează viteză mai mare.", "Return to RAM readings, refresh and share the result. Also observe whether the same ordinary activity responds better; absence of pressure does not guarantee greater speed."))
    if (storage?.state in listOf(StorageProbeState.MISMATCH, StorageProbeState.ERROR, StorageProbeState.CLEANUP_ERROR))
        add("storage-error", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
            rr(en, "Analiza stocării", "Storage analysis"),
            when (storage?.state) {
                StorageProbeState.MISMATCH -> rr(en, "Conținutul citit nu a corespuns fișierului temporar de test.", "The read content did not match the temporary test file.")
                StorageProbeState.CLEANUP_ERROR -> rr(en, "Gestionarea sau eliminarea fișierului temporar de test nu a reușit.", "Handling or removing the temporary test file failed.")
                else -> rr(en, "Operația cu fișierul temporar nu s-a încheiat cu succes.", "The temporary-file operation did not finish successfully.")
            },
            rr(en, "Eroarea este limitată la operația efectuată în spațiul propriu al aplicației; nu dovedește deteriorarea întregii stocări sau pierderea fișierelor personale.", "The error concerns the operation in the app's own storage; it does not prove damage to the entire storage or loss of personal files."),
            rr(en, "Protejează datele importante prin copii de siguranță. Nu repeta insistent testul; dacă erorile persistă și în utilizarea obișnuită, solicită service.", "Protect important data with backups. Do not repeatedly run the check; if errors persist in ordinary use, seek service."), RecommendationAction.BACKUP,
            rr(en, "Verifică accesul la copiile de siguranță. Observă dacă erorile apar și la deschiderea sau salvarea obișnuită a fișierelor; nu provoca alte scrieri pentru a testa o posibilă defecțiune.", "Check access to your backups. Observe whether errors also occur during ordinary file opening or saving; do not generate additional writes to test a possible fault."))
    if (perf?.state in listOf(PerformanceState.TIME_LIMIT, PerformanceState.ERROR))
        add("performance-limit", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
            rr(en, "Performanță controlată", "Controlled performance"),
            if (perf?.state == PerformanceState.TIME_LIMIT) rr(en, "Sarcina scurtă a atins limita de timp.", "The short task reached its time limit.")
            else rr(en, "Sarcina scurtă nu a produs o serie validă.", "The short task did not produce a valid series."),
            rr(en, "Planificarea Android și activitatea concomitentă pot influența timpul; nu există verdict de performanță generală.", "Android scheduling and concurrent activity may affect timing; there is no overall performance verdict."),
            rr(en, "Dacă telefonul pare lent, salvează lucrul, închide normal aplicațiile nefolosite și verifică presiunea RAM și spațiul. Nu forța teste repetate.", "If the phone feels slow, save your work, close unused apps normally and review RAM pressure and free space. Do not force repeated tests."), RecommendationAction.PERFORMANCE,
            rr(en, "Verifică dacă aceeași activitate obișnuită răspunde mai bine după o singură modificare. Compară serii valide doar în condiții similare, dacă este util și sigur; nu porni testul cât timp telefonul este cald.", "Check whether the same ordinary activity responds better after one change. Compare valid series only under similar conditions if useful and safe; do not start the check while the phone is hot."))
    // Explain preventive guards and incomplete attempts without treating them as faults.
    // Thermal stops and the storage reserve have dedicated, deduplicated rules above.
    if (perf != null && (perf.state in listOf(PerformanceState.THERMAL_UNAVAILABLE, PerformanceState.BATTERY_UNAVAILABLE,
            PerformanceState.BATTERY_STOP, PerformanceState.INTERRUPTED) ||
            (perf.state == PerformanceState.COMPLETE && performanceMedian(perf.timesMs) == null)))
        add("performance-incomplete", RecommendationCategory.PERFORMANCE, RecommendationPriority.LIMITED,
            rr(en, "Performanță controlată", "Controlled performance"),
            when (perf.state) {
                PerformanceState.THERMAL_UNAVAILABLE -> rr(en, "Starea termică nu a fost disponibilă.", "Thermal status was unavailable.")
                PerformanceState.BATTERY_UNAVAILABLE -> rr(en, "Nivelul bateriei sau alimentarea nu au fost disponibile.", "Battery level or power source was unavailable.")
                PerformanceState.BATTERY_STOP -> rr(en, "Condiția de alimentare nu a fost îndeplinită (minimum 20%, fără încărcător).", "The power condition was not met (at least 20%, unplugged).")
                PerformanceState.INTERRUPTED -> rr(en, "Măsurarea a fost întreruptă.", "Measurement was interrupted.")
                else -> rr(en, "Cele trei runde nu formează o serie validă.", "The three rounds do not form a valid series.")
            },
            rr(en, "Protecțiile și validarea seriei împiedică folosirea unui rezultat neconcludent. Lipsa unui rezultat nu arată cât de rapid sau lent este telefonul.", "Safety guards and series validation prevent use of an inconclusive result. A missing result does not show how fast or slow the phone is."),
            rr(en, "Consultă condițiile testului existent. Nu ocoli protecțiile și nu încerca să obții date termice prin încălzirea telefonului.", "Review the existing check conditions. Do not bypass safeguards or try to obtain thermal data by heating the phone."), RecommendationAction.TESTS,
            rr(en, "Poți continua utilizarea obișnuită fără test. Repetă doar dacă este util, condițiile de protecție sunt îndeplinite și telefonul nu este cald.", "You can continue normal use without the check. Repeat only if useful, the safety conditions are met and the phone is not hot."))
    if (storage != null && (storage.state in listOf(StorageProbeState.THERMAL_UNAVAILABLE, StorageProbeState.BATTERY_UNAVAILABLE,
            StorageProbeState.BATTERY_STOP, StorageProbeState.SPACE_UNAVAILABLE, StorageProbeState.TIME_LIMIT, StorageProbeState.INTERRUPTED, StorageProbeState.BUSY) ||
            (storage.state == StorageProbeState.COMPLETE && !storageProbeValid(storage))))
        add("storage-incomplete", RecommendationCategory.PERFORMANCE, RecommendationPriority.LIMITED,
            rr(en, "Analiza stocării", "Storage analysis"),
            when (storage.state) {
                StorageProbeState.THERMAL_UNAVAILABLE -> rr(en, "Starea termică nu a fost disponibilă.", "Thermal status was unavailable.")
                StorageProbeState.BATTERY_UNAVAILABLE -> rr(en, "Nivelul bateriei sau alimentarea nu au fost disponibile.", "Battery level or power source was unavailable.")
                StorageProbeState.BATTERY_STOP -> rr(en, "Condiția de alimentare nu a fost îndeplinită (minimum 20%, fără încărcător).", "The power condition was not met (at least 20%, unplugged).")
                StorageProbeState.SPACE_UNAVAILABLE -> rr(en, "Spațiul liber nu a putut fi verificat.", "Free space could not be verified.")
                StorageProbeState.TIME_LIMIT -> rr(en, "Operația a atins limita de timp.", "The operation reached its time limit.")
                StorageProbeState.INTERRUPTED -> rr(en, "Operația a fost întreruptă.", "The operation was interrupted.")
                StorageProbeState.BUSY -> rr(en, "O altă încercare ocupa testul.", "Another attempt was using the check.")
                else -> rr(en, "Duratele disponibile nu formează un rezultat valid.", "The available durations do not form a valid result.")
            },
            rr(en, "Nu există o măsurare validă a operației temporare. Nu putem estima viteza generală, starea memoriei flash sau cauza unei eventuale încetiniri.", "There is no valid measurement of the temporary operation. We cannot estimate overall speed, flash health or the cause of any slowdown."),
            rr(en, "Nu ocoli condițiile de protecție și nu repeta insistent scrieri. Dacă ai nevoie de spațiu, verifică citirile Android și protejează datele importante înainte de ștergere.", "Do not bypass safeguards or repeatedly write data. If you need space, review Android readings and protect important data before deleting anything."), RecommendationAction.PERFORMANCE,
            rr(en, "Actualizează citirile dacă ai modificat spațiul disponibil. Nu este necesar să repeți testul de scriere pentru a confirma spațiul eliberat.", "Refresh readings if available space has changed. Repeating the write check is not required to confirm freed space."))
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
    if (delta != null) add("mobile-compare", RecommendationCategory.CONNECTIVITY, RecommendationPriority.INFORMATION,
        rr(en, "Analizor rețea mobilă", "Mobile network analyzer"),
        rr(en, "Diferență RSRP B−A în punctele comparabile: ", "RSRP difference B−A in comparable points: ") + (if (delta > 0) "+" else "") + delta + " dB.",
        rr(en, "Pozitiv: semnal mai puternic la B; negativ: la A; zero: aceeași valoare. Nu confirmă aceeași celulă sau același SIM și nu certifică viteza ori acoperirea.", "Positive: stronger signal at B; negative: at A; zero: the same reading. This does not confirm the same cell or SIM and does not certify speed or coverage."),
        rr(en, "Dacă ai probleme de conectivitate, încearcă punctul cu semnal mai puternic, dacă există, într-un loc sigur, și observă dacă utilizarea reală se îmbunătățește.", "If you have connectivity problems, try the point with stronger signal, if any, in a safe place and observe whether actual use improves."))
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
    val bt = e(10)?.takeIf { it.attempted && !it.permissionDenied && it.bluetoothState != PhoneBluetoothState.PERMISSION_DENIED }
    if (bt != null && bluetoothCheckStatus(bt) == PhoneCheckStatus.REVIEW) add("bluetooth", RecommendationCategory.CONNECTIVITY, RecommendationPriority.REVIEW,
        "Bluetooth", rr(en, "A fost înregistrată o posibilă problemă privind accesoriul.", "A possible accessory issue was recorded."),
        rr(en, "Accesoriul, profilul audio și conexiunea pot influența rezultatul.", "The accessory, audio profile and connection may affect the result."),
        rr(en, "Verifică încărcarea accesoriului și încearcă un accesoriu audio cunoscut. Evită resetarea tuturor conexiunilor fără motiv.", "Check the accessory charge and try a known audio accessory. Avoid resetting all connections without reason."))

    fun limited(id: String, source: String, finding: String, meaning: String, advice: String,
        action: RecommendationAction = RecommendationAction.TESTS) {
        add(id, RecommendationCategory.CONNECTIVITY, RecommendationPriority.LIMITED, source, finding, meaning, advice, action)
    }
    val wifiSource = rr(en, "Analizor Wi-Fi", "Wi-Fi analyzer")
    if (wifi != null && !wifiWeak && !wifiInterrupted && wifi.wifiState != PhoneWifiState.WIFI_UNVALIDATED && wifi.wifiState != PhoneWifiState.WIFI_CAPTIVE_PORTAL) {
        val reason = when (wifi.wifiState) {
            PhoneWifiState.NO_ACTIVE_NETWORK -> rr(en, "Android nu a raportat o rețea activă.", "Android reported no active network.")
            PhoneWifiState.OTHER_TRANSPORT -> rr(en, "Conexiunea activă nu era Wi-Fi.", "The active connection was not Wi-Fi.")
            PhoneWifiState.UNKNOWN, null -> rr(en, "Starea Wi-Fi nu a fost disponibilă.", "Wi-Fi status was unavailable.")
            PhoneWifiState.WIFI_VALIDATED -> if (wifiSignal == null) rr(en, "Semnalul nu a fost disponibil, deși conexiunea era validată.", "Signal strength was unavailable despite a validated connection.") else null
            else -> null
        }
        if (reason != null) limited("wifi-limited", wifiSource, reason,
            rr(en, "Datele nu stabilesc viteza internetului sau o defecțiune.", "The data establish neither internet speed nor a fault."),
            rr(en, "Consultă rețeaua selectată dacă dorești să verifici Wi-Fi. Nu schimba conexiunea dacă folosești intenționat alt transport.", "Review the selected network if you want to check Wi-Fi. Do not change connections if you intentionally use another transport."), RecommendationAction.WIFI_SETTINGS)
    }
    val mobileSource = rr(en, "Analizor rețea mobilă", "Mobile network analyzer")
    if (delta == null && (mobile?.pointA != null || mobile?.pointB != null)) limited("mobile-compare-limited", mobileSource,
        rr(en, "Punctele A/B nu permit o comparație validă.", "Points A/B do not permit a valid comparison."),
        rr(en, "O citire poate lipsi, poate fi veche, repetată sau din altă tehnologie. Nu se calculează diferența.", "A reading may be missing, stale, repeated or from a different technology. No difference is calculated."),
        rr(en, "Repetă comparația numai dacă te interesează două puncte, în condiții sigure.", "Repeat the comparison only if you want to compare two locations, under safe conditions."))
    if (e(15)?.attempted == true) {
        val reason = when (mobile?.snapshot?.state) {
            MobileState.NO_RADIO -> rr(en, "Radio mobil indisponibil.", "Mobile radio unavailable.")
            MobileState.LOCATION_OFF -> rr(en, "Localizarea Android era oprită.", "Android location was off.")
            MobileState.UNSUPPORTED -> rr(en, "Nu s-a raportat o celulă LTE/NR înregistrată.", "No registered LTE/NR cell was reported.")
            MobileState.UNAVAILABLE, null -> rr(en, "Citirile radio nu au fost disponibile.", "Radio readings were unavailable.")
            MobileState.READ -> if (mobile?.snapshot?.cells?.any(::mobileFresh) != true) rr(en, "Nicio citire RSRP recentă utilizabilă.", "No recent usable RSRP reading.") else null
            else -> null
        }
        if (reason != null) limited("mobile-limited", mobileSource, reason,
            rr(en, "Accesul Android și tehnologia limitează analiza; nu este dovada unui defect al telefonului, SIM-ului sau operatorului.", "Android access and technology limit the review; this does not establish a phone, SIM or carrier fault."),
            rr(en, "Dacă serviciul funcționează, nu este necesară o schimbare. Dacă ai dificultăți, verifică serviciul în mod obișnuit; alegi tu dacă repeți citirea.", "If service works, no change is needed. If you have difficulty, check ordinary service; you decide whether to repeat the reading."))
    }
    val series = mobile?.series
    if (series != null && (!series.complete || series.valid != series.slots || series.slots != 30 || series.rat == null || series.min == null || series.max == null || series.min > series.max))
        limited("mobile-series-limited", mobileSource,
            rr(en, "Citiri utilizabile în serie: ", "Usable readings in series: ") + series.valid + "/" + series.slots + ".",
            rr(en, "Seria este parțială sau are goluri. Citirile vechi, repetate ori ambigue nu sunt eșantioane noi. Nu măsurăm întreruperile de internet.", "The series is partial or has gaps. Stale, repeated or ambiguous readings are not new samples. This does not measure internet outages."),
            rr(en, "Nu interpreta golurile ca pierderi de semnal sau defecte.", "Do not interpret gaps as signal loss or faults."))
    if (gps != null && gps.gpsState in listOf(PhoneGpsState.NO_FEATURE, PhoneGpsState.APPROXIMATE_ONLY, PhoneGpsState.DISABLED, PhoneGpsState.STOPPED, PhoneGpsState.ERROR, PhoneGpsState.MOCK_ONLY))
        limited("gps-limited", "GPS", gpsStateLabel(en, gps.gpsState),
            rr(en, "Încercarea nu confirmă o poziție GPS reală. Nu dovedește o defecțiune sau urmărirea.", "The attempt does not confirm a real GPS fix. It does not prove a fault or tracking."),
            rr(en, "Dacă ai nevoie de navigație, consultă setările de localizare. Nu acorda permisiuni doar pentru test.", "If you need navigation, review location settings. Do not grant permissions merely for the check."))
    if (bt != null && bluetoothCheckStatus(bt) != PhoneCheckStatus.REVIEW) {
        val reason = when (bt.bluetoothState) {
            PhoneBluetoothState.NO_FEATURE -> rr(en, "Bluetooth indisponibil conform Android.", "Bluetooth unavailable according to Android.")
            PhoneBluetoothState.OFF -> rr(en, "Bluetooth era oprit.", "Bluetooth was off.")
            PhoneBluetoothState.TRANSITION -> rr(en, "Bluetooth era în curs de pornire sau oprire.", "Bluetooth was turning on or off.")
            PhoneBluetoothState.ON_NO_AUDIO_PROFILE -> rr(en, "Niciun profil audio conectat raportat.", "No connected audio profile reported.")
            PhoneBluetoothState.UNKNOWN, null -> rr(en, "Starea Bluetooth era indisponibilă.", "Bluetooth status was unavailable.")
            PhoneBluetoothState.AUDIO_PROFILE_CONNECTED -> if (bt.observation == 2) rr(en, "Observația audio a fost neconcludentă.", "The audio observation was inconclusive.") else null
            else -> null
        }
        if (reason != null) limited("bluetooth-limited", "Bluetooth", reason,
            rr(en, "Verificarea privește profilurile audio accesibile Android, nu toate accesoriile sau raza Bluetooth. Nu confirmă o defecțiune.", "The check concerns audio profiles accessible to Android, not all accessories or Bluetooth range. It does not establish a fault."),
            rr(en, "Dacă nu folosești Bluetooth, nu trebuie să îl activezi. Pentru o problemă audio, verifică accesoriul și ieșirea selectată.", "If you do not use Bluetooth, you do not need to turn it on. For an audio issue, check the accessory and selected output."))
    }
    // Only enrich connectivity items; retain all other categories and priority ordering.
    for (i in items.indices) {
        val item = items[i]
        if (item.category != RecommendationCategory.CONNECTIVITY) continue
        val verification = when {
            item.id == "wifi-portal" -> rr(en, "După autentificarea legitimă, verifică validarea Android și accesul la o pagină obișnuită. Nu ignora avertismentele de securitate.", "After legitimate sign-in, check Android validation and access to an ordinary page. Do not ignore security warnings.")
            item.id.startsWith("wifi") -> rr(en, "Repetă verificarea în același loc și pe aceeași rețea și compară aceeași activitate obișnuită. Înregistrează noul rezultat dacă dorești.", "Repeat the check in the same place and on the same network and compare the same ordinary activity. Record the new result if desired.")
            item.id.startsWith("mobile") -> rr(en, "Repetă citirea în condiții similare, în siguranță. Pentru A/B păstrează configurația și folosește citiri distincte, proaspete, cu aceeași tehnologie. Înregistrează rezultatul nou.", "Repeat the reading under similar conditions, safely. For A/B keep the configuration and use distinct, fresh readings with the same technology. Record the new result.")
            item.id.startsWith("gps") -> rr(en, "Dacă este util, repetă verificarea staționar, în aer liber, cu cerul vizibil. Precizia afișată este estimată, nu eroarea reală. Înregistrează rezultatul nou.", "If useful, repeat the check while stationary outdoors with a clear view of the sky. Displayed accuracy is estimated, not actual error. Record the new result.")
            else -> rr(en, "Verifică același accesoriu și aceeași funcție audio, apoi înregistrează observația nouă. Nu testa la volum ridicat.", "Check the same accessory and audio function, then record the new observation. Do not test at high volume.")
        }
        items[i] = item.copy(action = item.action ?: RecommendationAction.TESTS, verification = verification)
    }
    val touch = e(0)
    if (touch != null && (touch.count in 1..47 || (touch.touchTrace?.gaps ?: 0) > 0)) add("touch", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Ecran tactil", "Touchscreen"),
        rr(en, "Zone detectate: ", "Detected areas: ") + touch.count + "/48. " + (touch.touchTrace?.let { rr(en, "Marcaje orientative de discontinuitate: ", "Indicative discontinuity markers: ") + it.gaps + "." } ?: ""),
        rr(en, "Zonele neatinse și pauzele din glisare nu dovedesc pixeli tactili defecți; folia și gesturile de sistem pot influența rezultatul.", "Untouched areas and drag pauses do not prove faulty touch pixels; a protector and system gestures may affect results."),
        rr(en, "Dacă dificultatea persistă în utilizarea obișnuită, curăță delicat ecranul, verifică folia și solicită service dacă aceeași zonă nu răspunde repetat.", "If difficulty persists in ordinary use, gently clean the screen, check the protector and seek service if the same area repeatedly fails to respond."), RecommendationAction.TOUCH_CHECK,
        rr(en, "Repetă opțional glisarea normală în aceleași zone, fără apăsare excesivă; compară observațiile și înregistrează noul rezultat.", "Optionally repeat a normal drag over the same areas without excessive pressure; compare observations and record the new result."))
    val display = e(1)
    if (display != null && phoneCheckStatus(1, display) == PhoneCheckStatus.REVIEW) add("display", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Afișaj", "Display"), rr(en, "Ai înregistrat o posibilă anomalie vizuală.", "You recorded a possible visual anomaly."),
        rr(en, "Observația manuală nu confirmă cauza și nu măsoară fiecare pixel.", "Manual observation does not confirm the cause or measure every pixel."),
        rr(en, "Verifică dacă semnul este vizibil și în alte aplicații după curățare delicată. Dacă persistă, solicită o evaluare de service.", "Check whether the mark is visible in other apps after gentle cleaning. If it persists, seek professional assessment."), RecommendationAction.DISPLAY_CHECK,
        rr(en, "Reverifică aceleași culori la o luminozitate confortabilă; notează dacă semnul persistă și înregistrează noul rezultat.", "Review the same colors at comfortable brightness; note whether the mark persists and record the new result."))
    val sensors = e(4)?.takeIf { it.attempted }
    if (sensors != null && sensors.available > 0 && sensors.count < sensors.available) add("sensors", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Senzori", "Sensors"), rr(en, "Reacții observate: ", "Observed responses: ") + sensors.count + "/" + sensors.available,
        rr(en, "Poziția, lumina sau lipsa unei mișcări potrivite pot afecta reacția; citirile nu certifică calibrarea.", "Position, light or unsuitable motion may affect response; readings do not certify calibration."),
        rr(en, "Dacă o funcție dependentă de senzori nu merge normal, verifică dacă husa sau folia acoperă zona senzorilor. Nu utiliza magneți puternici.", "If a sensor-dependent feature does not work normally, check whether a case or protector covers the sensor area. Do not use strong magnets."), RecommendationAction.SENSORS_CHECK,
        rr(en, "Urmează instrucțiunile fiecărui senzor disponibil, în condiții comparabile; nu forța reacția. Înregistrează noul rezultat.", "Follow the instructions for each available sensor under comparable conditions; do not force a response. Record the new result."))
    val multi = e(5)
    if (multi?.count == 1) add("multitouch", RecommendationCategory.PERFORMANCE, RecommendationPriority.LIMITED,
        "Multitouch", rr(en, "A fost observată o singură atingere simultană.", "One simultaneous touch was observed."),
        rr(en, "Nu cunoaștem limita maximă reală a ecranului din această observație.", "This observation does not establish the screen's true maximum."),
        rr(en, "Dacă gesturile cu două degete nu funcționează, verifică dacă aplicația le acceptă și dacă gesturile Android le interceptează.", "If two-finger gestures do not work, check whether the app supports them and whether Android gestures intercept them."), RecommendationAction.MULTITOUCH_CHECK,
        rr(en, "Repetă opțional gestul cu două degete în zona de test, fără presiune excesivă. Compară numărul observat și înregistrează noul rezultat.", "Optionally repeat the two-finger gesture in the check area without excessive pressure. Compare the observed count and record the new result."))
    val mic = e(11)?.takeIf { it.attempted && !it.permissionDenied && !it.mediaError }
    val audio = mic?.audioSummary
    if (audio != null && audio.samples > 0 && audio.fullScaleSamples in 1..audio.samples) add("mic-clipping", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Microfon", "Microphone"), rr(en, "Eșantioane la limita digitală: ", "Full-scale samples: ") + audio.fullScaleSamples + "/" + audio.samples,
        rr(en, "Poate exista saturație digitală, dar nu cunoaștem sensibilitatea calibrată sau cauza.", "Digital clipping may be present, but calibrated sensitivity and cause are unknown."),
        rr(en, "În vorbirea obișnuită păstrează o distanță normală și evită acoperirea microfonului. Nu provoca sunete puternice pentru test.", "When speaking normally, keep a normal distance and avoid covering the microphone. Do not generate loud sounds for testing."), RecommendationAction.MIC_CHECK,
        rr(en, "Repetă opțional o captură locală scurtă cu voce normală și aceeași distanță, numai cu acordul tău. Compară observațiile și înregistrează noul rezultat, nu sunetul.", "Optionally repeat a short local recording with normal speech and the same distance, only with your consent. Compare observations and record the new result, not audio."))
    else if (mic != null && microphoneCheckStatus(mic) == PhoneCheckStatus.REVIEW) add("mic-review", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Microfon", "Microphone"), rr(en, "Ai înregistrat o posibilă problemă audio.", "A possible audio issue was recorded."),
        rr(en, "Profilul audio, accesoriile și mediul pot influența sunetul.", "Audio profile, accessories and surroundings may affect sound."),
        rr(en, "Verifică accesoriile audio și comutatorul Android al microfonului. Dacă problema persistă în aplicații diferite, solicită service.", "Check audio accessories and Android's microphone toggle. If the issue persists across different apps, seek service."), RecommendationAction.MIC_CHECK,
        rr(en, "Dacă este util, repetă testul la volum confortabil, cu acord explicit pentru microfon. Compară observația și înregistrează noul rezultat, nu sunetul.", "If useful, repeat the check at comfortable volume with explicit microphone consent. Compare the observation and record the new result, not audio."))
    if (scan != null) {
        val special = scan.specialAccess.size
        val sensitive = scan.permissionApps.size
        val coverage = ScanCheck.values().associateWith { scan.coverageFor(it).state }
        val checked = coverage.count { it.value == ScanCoverageState.CHECKED }
        val partial = coverage.filterValues { it == ScanCoverageState.PARTIAL }.keys
        val unavailable = coverage.filterValues { it == ScanCoverageState.UNAVAILABLE }.keys
        val notApplicable = coverage.count { it.value == ScanCoverageState.NOT_APPLICABLE }
        val unknown = partial.size + unavailable.size
        val source = rr(en, "Scanare de securitate locală", "Local security scan")
        val recheck = rr(en, "Dacă ai făcut o modificare în siguranță, repetă scanarea la alegerea ta și compară aceleași categorii. Verifică dacă funcția necesară a aplicației continuă să meargă. O listă mai scurtă nu dovedește siguranța telefonului.",
            "If you made a change safely, rerun the scan if you choose and compare the same categories. Check that the app's necessary function still works. A shorter list does not prove phone safety.")
        if (special > 0 || sensitive > 0) {
            // Aggregate only, use the same permission labels and settings targets as the local scanner.
            val location = scan.permissionApps.count { app -> app.grantedPermissions.any { it in setOf("Locație precisă", "Locație aproximativă", "Locație în fundal") } }
            val background = scan.permissionApps.count { "Locație în fundal" in it.grantedPermissions }
            val microphone = scan.permissionApps.count { "Microfon" in it.grantedPermissions }
            val camera = scan.permissionApps.count { "Cameră" in it.grantedPermissions }
            val detail = listOf(
                rr(en, "Locație", "Location") to location,
                rr(en, "Locație în fundal", "Background location") to background,
                rr(en, "Microfon", "Microphone") to microphone,
                rr(en, "Cameră", "Camera") to camera
            ).filter { it.second > 0 }.joinToString(" · ") { (label, n) -> "$label: $n" }
            val accessChecks = listOf(
                SettingsTarget.ACCESSIBILITY to ScanCheck.ACCESSIBILITY,
                SettingsTarget.NOTIFICATION_LISTENERS to ScanCheck.NOTIFICATIONS,
                SettingsTarget.DEVICE_SECURITY to ScanCheck.ADMINS,
                SettingsTarget.OVERLAY to ScanCheck.OVERLAY,
                SettingsTarget.UNKNOWN_APP_SOURCES to ScanCheck.INSTALL,
                SettingsTarget.ALL_FILES_ACCESS to ScanCheck.ALL_FILES,
                SettingsTarget.USAGE_ACCESS to ScanCheck.USAGE
            )
            val accessDetail = accessChecks.map { (target, check) ->
                rr(en, check.ro, check.en) to scan.specialAccess.count { it.settingsTarget == target }
            }.filter { it.second > 0 }.joinToString(" · ") { (label, n) -> "$label: $n" }
            add("security-access", RecommendationCategory.SECURITY, RecommendationPriority.REVIEW, source,
                rr(en, "Accesări speciale raportate: ", "Reported special access entries: ") + special + rr(en, "; aplicații cu permisiuni sensibile: ", "; apps with sensitive permissions: ") + sensitive + "." +
                    (if (detail.isNotEmpty()) "\n" + rr(en, "Aplicații terțe vizibile cu permisiuni acordate (categoriile se pot suprapune): ", "Visible third-party apps with granted permissions (categories can overlap): ") + detail else "") +
                    (if (accessDetail.isNotEmpty()) "\n" + rr(en, "Intrări de acces special: ", "Special access entries: ") + accessDetail else ""),
                rr(en, "O permisiune sau accesare specială nu dovedește o amenințare. Analiza acoperă numai datele accesibile. Permisiunea acordată nu dovedește utilizarea efectivă; accesul poate fi legitim. Intrările speciale nu sunt un număr de aplicații unice.",
                    "A permission or special access does not prove a threat. The review covers only accessible data. A granted permission does not prove actual use; access may be legitimate. Special access entries are not a count of unique apps."),
                rr(en, "Consultă constatările scanării și verifică dacă recunoști aplicațiile și scopul accesului. Nu revoca permisiuni necesare, servicii de accesibilitate ori administrarea autorizată fără a înțelege efectul. Dacă suspectezi monitorizare abuzivă, schimbările pot alerta persoana; folosește un dispozitiv sigur și caută sprijin înainte de modificări.",
                    "Review scan findings and check whether you recognize the apps and purpose of access. Do not revoke necessary permissions, accessibility services or authorized management without understanding the effect. If you suspect abusive monitoring, changes may alert the person; use a safe device and seek support before making changes."), RecommendationAction.SCAN, recheck)
        }
        if (unknown > 0) {
            val partialNames = partial.joinToString(" · ") { rr(en, it.ro, it.en) }
            val unavailableNames = unavailable.joinToString(" · ") { rr(en, it.ro, it.en) }
            add("security-coverage", RecommendationCategory.SECURITY, RecommendationPriority.LIMITED, source,
                rr(en, "Categorii parțiale sau indisponibile: ", "Partial or unavailable categories: ") + unknown + "/" + coverage.size + "." +
                    (if (partial.isNotEmpty()) "\n" + rr(en, "Parțiale: ", "Partial: ") + partialNames else "") +
                    (if (unavailable.isNotEmpty()) "\n" + rr(en, "Indisponibile: ", "Unavailable: ") + unavailableNames else "") +
                    "\n" + rr(en, "Verificate în limitele analizei: ", "Checked within scope: ") + checked +
                    rr(en, "; nu se aplică: ", "; not applicable: ") + notApplicable + ".",
                rr(en, "Lipsa citirilor nu dovedește nici siguranță, nici o amenințare. Categoriile neaplicabile nu sunt verificări eșuate. Vizibilitatea Android limitează inventarul chiar și când citirile disponibile au reușit.",
                    "Missing readings prove neither safety nor a threat. Not-applicable categories are not failed checks. Android visibility limits the inventory even when available readings succeeded."),
                rr(en, "Consultă categoriile incomplete manual dacă dorești; nu acorda permisiuni doar pentru a elimina această stare. Ghidul existent explică localizarea, microfonul, camera, administratorii și accesibilitatea.",
                    "Review incomplete categories manually if desired; do not grant permissions merely to remove this state. The existing guide explains location, microphone, camera, administrators and accessibility."), RecommendationAction.PRIVACY_GUIDE,
                rr(en, "Dacă repeți scanarea, compară acoperirea aceleiași categorii, nu doar numărul de intrări. O acoperire diferită poate schimba lista fără ca setările să se fi modificat.",
                    "If you rerun the scan, compare coverage of the same category, not just the number of entries. Different coverage may change the list without any settings changing."))
        } else if (checked > 0 && special == 0 && sensitive == 0) {
            add("security-no-findings", RecommendationCategory.SECURITY, RecommendationPriority.INFORMATION, source,
                rr(en, "Nicio intrare de acces special sau aplicație cu permisiuni sensibile nu a fost raportată în citirile disponibile.", "No special access entries or apps with sensitive permissions were reported in available readings."),
                rr(en, "Nu este o certificare de siguranță. Analiza nu detectează toate amenințările, nu citește datele aplicațiilor și nu confirmă sau exclude monitorizarea.", "This is not a safety certification. The review does not detect all threats, read app data, or confirm or rule out monitoring."),
                rr(en, "Dacă nu ai o problemă concretă, nu este necesară o modificare pe baza acestui rezultat. Ghidurile de protecție rămân opționale.", "If you have no specific concern, no change is necessary based on this result. Protection guides remain optional."), RecommendationAction.SECURITY_STEPS,
                rr(en, "Verifică periodic setările pe care le folosești, fără a interpreta absența intrărilor ca dovadă de siguranță.", "Review settings you use periodically, without treating absence of entries as proof of safety."))
        }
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
internal enum class RecommendationPathIcon { MEMORY, STORAGE, TEMPERATURE, APPS, NETWORK, FILES, ACCESS }
internal data class RecommendationPathEntry(val title: String, val description: String, val icon: RecommendationPathIcon? = null)
internal data class RecommendationPathDetail(
    val explanationTitle: String, val causes: List<RecommendationPathEntry>,
    val steps: List<RecommendationPathEntry>, val verificationTitle: String,
    val checks: List<String>, val warning: String, val actionLabel: String
)
internal data class RecommendationPracticalPath(
    val title: String, val explanation: String, val advice: String, val verification: String,
    val action: RecommendationAction, val detail: RecommendationPathDetail? = null
)
internal fun batteryPracticalPaths(en: Boolean): List<RecommendationPracticalPath> = listOf(
    RecommendationPracticalPath(
        rr(en, "Telefonul se descarcă repede", "The phone discharges quickly"),
        rr(en, "Consumul depinde de ecran, aplicații, conectivitate și activitate. Un singur curent instantaneu nu arată cât va dura bateria într-o zi.", "Discharge depends on the display, apps, connectivity and activity. A single instantaneous current reading does not show how long the battery will last in a day."),
        rr(en, "Când telefonul nu este cald, alege o singură modificare: luminozitate confortabilă, economisirea energiei sau o opțiune pentru o aplicație neesențială. Nu restricționa aplicațiile necesare apelurilor, alarmelor sau securității.", "When the phone is not hot, choose one change: comfortable brightness, battery saver or an option for a nonessential app. Do not restrict apps needed for calls, alarms or security."),
        rr(en, "Folosește Asistent pentru autonomie pentru o măsurare înainte și după, fără încărcător și în condiții comparabile. Păstrează schimbarea numai dacă te ajută.", "Use the battery life assistant for a before-and-after measurement while unplugged and under comparable conditions. Keep the change only if it helps."), RecommendationAction.AUTONOMY),
    RecommendationPracticalPath(
        rr(en, "Încărcarea pare lentă sau se întrerupe", "Charging seems slow or interrupted"),
        rr(en, "Telefonul poate limita încărcarea aproape de nivelul stabilit, din cauza temperaturii sau a condițiilor de alimentare. Puterea netă măsurată la baterie diferă de puterea adaptorului.", "The phone may limit charging near its configured level or due to temperature or power conditions. Net power measured at the battery differs from adapter power."),
        rr(en, "Verifică limitele de încărcare în setări. Când telefonul nu este cald, încearcă un singur cablu sau adaptor compatibil, în stare bună. Nu forța conectorul.", "Review charging limits in settings. When the phone is not hot, try one compatible cable or adapter in good condition. Do not force the connector."),
        rr(en, "În Baterie și încărcare, verifică starea și o serie cu sursa neschimbată, apoi observă nivelul în timp. Înregistrează noul rezultat pentru o interpretare actualizată.", "In Battery and charging, review status and a series with the power source unchanged, then observe the level over time. Record the new result for an updated interpretation."), RecommendationAction.TESTS),
    RecommendationPracticalPath(
        rr(en, "Telefonul se încălzește", "The phone gets hot"),
        rr(en, "Temperatura bateriei și limitarea termică Android sunt informații diferite. Nicio limitare raportată nu garantează că telefonul este rece.", "Battery temperature and Android thermal throttling are different information. No reported throttling does not guarantee that the phone is cool."),
        rr(en, "Dacă telefonul este neobișnuit de fierbinte, oprește activitățile solicitante și întrerupe încărcarea dacă poți face acest lucru în siguranță. Lasă-l să se răcească natural; nu provoca încălzirea pentru test.", "If the phone is unusually hot, stop demanding activity and disconnect charging if it is safe to do so. Let it cool naturally; do not deliberately heat it for a check."),
        rr(en, "Numai după răcire, urmărește dacă problema reapare în utilizarea normală. Nu porni teste de performanță sau stocare cât timp telefonul este cald; dacă încălzirea neobișnuită persistă, solicită service.", "Only after cooling, observe whether the issue recurs in normal use. Do not start performance or storage checks while the phone is hot; if unusual heating persists, seek service."), RecommendationAction.BATTERY_LESSON)
)


internal fun performancePracticalPaths(en: Boolean): List<RecommendationPracticalPath> = listOf(
    RecommendationPracticalPath(
        rr(en, "Telefonul răspunde lent", "The phone responds slowly"),
        rr(en, "Aplicațiile se deschid greu, tastatura răspunde cu întârziere sau meniurile se blochează? Încearcă să separi problema telefonului de o problemă a unei aplicații sau a conexiunii. Iată cauzele posibile, nu un diagnostic.", "Do apps open slowly, does the keyboard lag, or do menus freeze? Try to distinguish a phone problem from an app or connection problem. Here are possible causes, not a diagnosis."),
        rr(en, "Începe cu verificări simple, fără să schimbi mai multe lucruri deodată. Salvează întâi ce lucrezi.", "Start with simple checks, without changing several things at once. Save your work first."),
        rr(en, "După fiecare modificare, încearcă aceeași activitate, în condiții similare. Dacă ai actualizat citirile, folosește butonul «Folosește citirile în recomandări». Testul controlat măsoară o sarcină scurtă, nu viteza tuturor aplicațiilor.", "After each change, try the same activity under similar conditions. If you refreshed readings, use “Use these readings in recommendations”. The controlled check measures a short task, not the speed of every app."), RecommendationAction.PERFORMANCE,
        RecommendationPathDetail(
            explanationTitle = rr(en, "De ce poate deveni telefonul lent?", "Why might your phone become slow?"),
            causes = listOf(
                RecommendationPathEntry(rr(en, "Memoria RAM", "RAM"), rr(en, "RAM este memoria de lucru folosită de aplicații. Android reutilizează memoria liberă, astfel că o valoare mare a RAM ocupate nu înseamnă automat o problemă. Contează dacă Android semnalează lipsă de memorie.", "RAM is the working memory used by apps. Android reuses free memory, so high RAM usage is not automatically a problem. What matters is whether Android reports low memory."), RecommendationPathIcon.MEMORY),
                RecommendationPathEntry(rr(en, "Spațiul de stocare", "Storage space"), rr(en, "Când rămâne foarte puțin spațiu, salvarea fișierelor și actualizarea aplicațiilor pot deveni dificile. Spațiul eliberat nu se transformă în RAM.", "When very little space remains, saving files and updating apps can become difficult. Freeing storage does not create more RAM."), RecommendationPathIcon.STORAGE),
                RecommendationPathEntry(rr(en, "Temperatura", "Temperature"), rr(en, "În timpul jocurilor, filmării sau încărcării, telefonul se poate încălzi. Dacă temperatura crește prea mult, Android poate reduce performanța pentru protecție.", "Gaming, recording video or charging can warm the phone. If temperature rises too far, Android may reduce performance to protect it."), RecommendationPathIcon.TEMPERATURE),
                RecommendationPathEntry(rr(en, "O anumită aplicație", "A particular app"), rr(en, "Dacă doar o aplicație se blochează, problema poate fi în acea aplicație, nu în întregul telefon.", "If only one app freezes, the issue may be with that app rather than the whole phone."), RecommendationPathIcon.APPS),
                RecommendationPathEntry(rr(en, "Conexiunea la internet", "Internet connection"), rr(en, "Dacă meniurile funcționează normal, dar paginile web sau videoclipurile se încarcă greu, verifică și conexiunea.", "If menus work normally but websites or videos load slowly, check the connection too."), RecommendationPathIcon.NETWORK)
            ),
            steps = listOf(
                RecommendationPathEntry(rr(en, "Identifică momentul în care apare problema", "Identify when the problem occurs"), rr(en, "Observă dacă întârzierea apare la tastatură, la deschiderea meniurilor sau doar într-o aplicație. Încearcă și o activitate care nu necesită internet.", "Notice whether the delay affects the keyboard, menus or just one app. Also try an activity that does not need internet.")),
                RecommendationPathEntry(rr(en, "Consultă spațiul liber", "Review free space"), rr(en, "În citirile Android din FoniWise, apasă «Actualizează stocarea». Dacă ai nevoie de spațiu, verifică mai întâi fișierele mari și copiile de siguranță.", "In FoniWise Android readings, tap “Refresh storage”. If you need space, review large files and backups first.")),
                RecommendationPathEntry(rr(en, "Verifică memoria de lucru", "Check working memory"), rr(en, "Apasă «Actualizează RAM». Dacă Android semnalează lipsă de memorie, închide normal o aplicație nefolosită. Nu închide forțat serviciile esențiale.", "Tap “Refresh RAM”. If Android reports low memory, close one unused app normally. Do not force-stop essential services.")),
                RecommendationPathEntry(rr(en, "Verifică temperatura", "Check temperature"), rr(en, "Dacă telefonul este neobișnuit de cald, oprește activitățile solicitante și lasă-l să se răcească natural. Nu porni teste solicitante cât timp este cald.", "If the phone is unusually hot, stop demanding activities and let it cool naturally. Do not run demanding checks while hot.")),
                RecommendationPathEntry(rr(en, "Repornește numai dacă problema persistă", "Restart only if the problem persists"), rr(en, "După ce ai salvat lucrul, o repornire poate rezolva unele probleme temporare. Nu este necesar să resetezi telefonul.", "After saving your work, restarting may resolve some temporary problems. A factory reset is not necessary."))
            ),
            verificationTitle = rr(en, "Cum îți dai seama dacă telefonul funcționează mai bine?", "How can you tell if your phone works better?"),
            checks = listOf(
                rr(en, "Aplicațiile se deschid mai repede?", "Do apps open faster?"),
                rr(en, "Tastatura răspunde mai bine?", "Is the keyboard more responsive?"),
                rr(en, "Meniurile sunt mai fluide?", "Do menus respond more smoothly?"),
                rr(en, "Blocările apar mai rar?", "Do freezes occur less often?")
            ),
            warning = rr(en, "Evită aplicațiile care promit accelerare miraculoasă sau eliberarea automată a RAM. Dacă problema persistă, poți consulta verificările suplimentare FoniWise doar când telefonul nu este cald.", "Avoid apps promising miraculous speed-ups or automatic RAM clearing. If the problem persists, consult additional FoniWise checks only when the phone is not hot."),
            actionLabel = rr(en, "Verifică memoria și stocarea telefonului", "Check your phone's memory and storage")
        )),
    RecommendationPracticalPath(
        rr(en, "Nu mai am suficient spațiu", "I am running out of space"),
        rr(en, "Dacă nu mai poți salva fotografii, descărca fișiere sau instala actualizări, verifică spațiul liber. Stocarea păstrează datele și după oprirea telefonului; RAM este memoria de lucru temporară. Sunt lucruri diferite.", "If you can no longer save photos, download files or install updates, check free space. Storage retains data after the phone is turned off; RAM is temporary working memory. They are different."),
        rr(en, "Nu șterge nimic doar pentru că un număr pare mare. Începe cu ceea ce recunoști și poți recupera.", "Do not delete anything just because a number looks large. Start with content you recognize and can recover."),
        rr(en, "Revino la citirile Android din FoniWise, apasă «Actualizează stocarea», apoi «Folosește citirile în recomandări». Compară spațiul liber cu citirea anterioară. Nu trebuie să pornești testul de scriere pentru a confirma spațiul eliberat.", "Return to FoniWise Android readings, tap “Refresh storage”, then “Use these readings in recommendations”. Compare free space with the previous reading. You do not need to start the write check to confirm freed space."), RecommendationAction.STORAGE_SETTINGS,
        RecommendationPathDetail(
            explanationTitle = rr(en, "De ce se umple spațiul telefonului?", "Why does your phone's storage fill up?"),
            causes = listOf(
                RecommendationPathEntry(rr(en, "Fotografii și filmări", "Photos and videos"), rr(en, "Filmările lungi și imaginile la rezoluție mare pot ocupa mult spațiu. Mai multe copii ale aceluiași material se pot aduna în timp.", "Long videos and high-resolution pictures can use substantial space. Multiple copies of the same material can accumulate over time."), RecommendationPathIcon.STORAGE),
                RecommendationPathEntry(rr(en, "Descărcări și conținut offline", "Downloads and offline content"), rr(en, "Documentele, muzica și filmele descărcate rămân pe telefon până când le elimini sau aplicația le gestionează.", "Downloaded documents, music and movies remain on the phone until you remove them or the app manages them."), RecommendationPathIcon.FILES),
                RecommendationPathEntry(rr(en, "Aplicații și datele lor", "Apps and their data"), rr(en, "Jocurile, conversațiile cu fișiere atașate și datele salvate de aplicații pot ocupa mai mult spațiu decât aplicația instalată inițial.", "Games, conversations with attachments and saved app data can take more space than the original app installation."), RecommendationPathIcon.APPS),
                RecommendationPathEntry(rr(en, "Fișiere temporare", "Temporary files"), rr(en, "Cache-ul ajută aplicațiile să se deschidă mai repede. Se poate reface după golire și nu este același lucru cu datele personale.", "Cache helps apps open faster. It can rebuild after clearing and is not the same as personal data."), RecommendationPathIcon.FILES)
            ),
            steps = listOf(
                RecommendationPathEntry(rr(en, "Consultă setările stocării", "Review storage settings"), rr(en, "Deschide setările Android și vezi ce categorii ocupă spațiu. FoniWise citește totalul și spațiul liber, nu conținutul fișierelor tale.", "Open Android storage settings and see which categories use space. FoniWise reads total and free space, not your file contents.")),
                RecommendationPathEntry(rr(en, "Protejează fișierele importante", "Protect important files"), rr(en, "Copiază fotografiile și documentele importante într-un loc separat. Deschide câteva fișiere din copie și verifică dacă poți accesa contul necesar. Sincronizarea singură nu garantează o copie independentă.", "Copy important photos and documents to a separate location. Open representative files from the copy and check that you can access the required account. Sync alone does not guarantee an independent backup.")),
                RecommendationPathEntry(rr(en, "Revizuiește fișierele și aplicațiile nefolosite", "Review unused files and apps"), rr(en, "Începe cu videoclipuri, descărcări și conținut offline de care nu mai ai nevoie. Înainte de dezinstalarea unei aplicații, verifică dacă păstrează date importante doar pe telefon.", "Start with videos, downloads and offline content you no longer need. Before uninstalling an app, check whether it holds important data only on the phone.")),
                RecommendationPathEntry(rr(en, "Verifică fișierele temporare", "Review temporary files"), rr(en, "Pentru o aplicație care ocupă mult spațiu poți consulta opțiunea de golire a cache-ului. Nu selecta «Șterge date» sau «Golire stocare» în loc de cache.", "For an app using lots of space, review its clear-cache option. Do not select “Clear data” or “Clear storage” instead of cache."))
            ),
            verificationTitle = rr(en, "Cum verifici cât spațiu ai eliberat?", "How do you check how much space you freed?"),
            checks = listOf(
                rr(en, "Ai acum suficient spațiu pentru operația dorită?", "Is there now enough space for the task you want?"),
                rr(en, "Fișierele importante și copiile lor se pot deschide?", "Can your important files and their backups be opened?"),
                rr(en, "Aplicațiile necesare funcționează în continuare normal?", "Do the apps you need still work normally?")
            ),
            warning = rr(en, "Mai mult spațiu liber nu înseamnă automat mai multă RAM sau un telefon mai rapid. Nu goli datele aplicațiilor la întâmplare și nu reseta telefonul doar pentru a elibera spațiu.", "More free space does not automatically mean more RAM or a faster phone. Do not clear app data at random or factory-reset just to free space."),
            actionLabel = rr(en, "Vezi ce ocupă spațiul telefonului", "See what uses your phone's storage")
        )),
    RecommendationPracticalPath(
        rr(en, "O aplicație ocupă prea mult spațiu", "An app uses too much space"),
        rr(en, "În setările Android, spațiul ocupat de o aplicație poate include aplicația însăși, datele ei și fișiere temporare. Este important să le deosebești înainte să alegi o opțiune de ștergere.", "In Android settings, an app's storage can include the app itself, its data and temporary files. It is important to distinguish them before choosing a deletion option."),
        rr(en, "Dacă aplicația funcționează bine și ai suficient spațiu, nu este necesar să îi golești cache-ul. Dacă ai o problemă concretă, procedează astfel:", "If the app works well and you have enough space, you do not need to clear its cache. If you have a specific problem, proceed as follows:"),
        rr(en, "Verifică spațiul liber și deschide din nou aplicația. Unele imagini sau fișiere temporare pot fi descărcate din nou, inclusiv prin date mobile dacă nu ești pe Wi-Fi.", "Check free space and reopen the app. Some images or temporary files may download again, including over mobile data if you are not on Wi-Fi."), RecommendationAction.CACHE,
        RecommendationPathDetail(
            explanationTitle = rr(en, "Ce ocupă spațiul unei aplicații?", "What uses an app's storage?"),
            causes = listOf(
                RecommendationPathEntry(rr(en, "Aplicația instalată", "Installed app"), rr(en, "Programul și resursele sale, de exemplu grafica unui joc, ocupă spațiu chiar dacă nu îl folosești.", "The program and its resources, such as game graphics, use space even if you are not using it."), RecommendationPathIcon.APPS),
                RecommendationPathEntry(rr(en, "Datele aplicației", "App data"), rr(en, "Pot include conturi, setări, conversații locale, progres în joc sau fișiere descărcate. Ștergerea lor poate face aplicația să pornească precum la prima utilizare și poate pierde date.", "They may include accounts, settings, local conversations, game progress or downloads. Clearing them may return the app to its initial state and may lose data."), RecommendationPathIcon.FILES),
                RecommendationPathEntry(rr(en, "Cache-ul", "Cache"), rr(en, "Sunt copii temporare refolosibile, precum miniaturi de imagini. Aplicația le poate recrea, iar prima deschidere poate dura mai mult.", "These are reusable temporary copies, such as image thumbnails. The app can rebuild them, and its first launch may take longer."), RecommendationPathIcon.STORAGE)
            ),
            steps = listOf(
                RecommendationPathEntry(rr(en, "Alege aplicația potrivită", "Choose the relevant app"), rr(en, "În Setări → Aplicații, selectează aplicația care ocupă mult spațiu. Denumirile meniurilor diferă între telefoane.", "In Settings → Apps, select the app using lots of space. Menu names vary between phones.")),
                RecommendationPathEntry(rr(en, "Consultă detaliile de stocare", "Review storage details"), rr(en, "Deschide Stocare și observă separat dimensiunea aplicației, datele și cache-ul, dacă Android le afișează.", "Open Storage and review the app size, data and cache separately if Android displays them.")),
                RecommendationPathEntry(rr(en, "Protejează informațiile importante", "Protect important information"), rr(en, "Dacă ai de gând să elimini conținut din aplicație, verifică accesul la cont, copii și fișiere. Pentru descărcările offline poți folosi opțiunile din aplicație.", "If you plan to remove content from the app, check account access, backups and files. For offline downloads you can use the app's own options.")),
                RecommendationPathEntry(rr(en, "Golește doar cache-ul, dacă este util", "Clear only cache, if useful"), rr(en, "Apasă «Șterge cache» sau «Golire cache» dacă aceasta este opțiunea dorită. Nu apăsa «Șterge date» ori «Golire stocare»: aceste acțiuni pot elimina setări, autentificări și conținut local.", "Tap “Clear cache” if that is the option you intend. Do not tap “Clear data” or “Clear storage”: these actions can remove settings, sign-ins and local content."))
            ),
            verificationTitle = rr(en, "Cum verifici dacă golirea cache-ului a ajutat?", "How can you tell if clearing cache helped?"),
            checks = listOf(
                rr(en, "Spațiul liber a crescut?", "Did free space increase?"),
                rr(en, "Aplicația pornește și funcționează normal?", "Does the app start and work normally?"),
                rr(en, "Problema inițială s-a ameliorat?", "Did the original problem improve?")
            ),
            warning = rr(en, "Nu goli cache-ul repetat fără motiv. Dacă problema revine, verifică opțiunile aplicației și cauza, nu presupune că ștergerea datelor este soluția.", "Do not repeatedly clear cache without a reason. If the issue returns, review the app's options and the cause rather than assuming clearing data is the solution."),
            actionLabel = rr(en, "Deschide ghidul pentru golirea cache-ului", "Open the guide to clearing cache")
        )),
    RecommendationPracticalPath(
        rr(en, "Apar erori la salvarea fișierelor", "File saving errors occur"),
        rr(en, "Dacă o fotografie nu se salvează, un document nu se poate deschide sau o aplicație afișează o eroare, nu înseamnă automat că memoria telefonului este defectă. Protejează întâi datele importante.", "If a photo does not save, a document cannot open, or an app displays an error, this does not automatically mean the phone's storage is faulty. Protect important data first."),
        rr(en, "În această situație, prioritatea este păstrarea datelor, nu obținerea unui rezultat favorabil la test.", "In this situation, the priority is preserving data, not obtaining a favorable test result."),
        rr(en, "Verifică accesul la copia separată și urmărește dacă eroarea reapare în utilizarea normală. Nu executa scrieri repetate pentru a testa o posibilă defecțiune; un test ulterior reușit nu garantează integritatea tuturor datelor.", "Check access to the separate backup and observe whether the error recurs in ordinary use. Do not perform repeated writes to test a possible fault; a later successful check does not guarantee all data is intact."), RecommendationAction.BACKUP,
        RecommendationPathDetail(
            explanationTitle = rr(en, "De ce pot apărea erori la salvare?", "Why might saving files fail?"),
            causes = listOf(
                RecommendationPathEntry(rr(en, "Spațiu insuficient", "Not enough space"), rr(en, "O aplicație poate avea nevoie de spațiu suplimentar pentru fișier și pentru operațiile sale temporare. Verifică spațiul disponibil.", "An app may need extra space for the file and its temporary operations. Check available space."), RecommendationPathIcon.STORAGE),
                RecommendationPathEntry(rr(en, "O problemă a aplicației", "An app issue"), rr(en, "Dacă eroarea apare doar într-o aplicație, cauza poate ține de aceasta sau de fișierul respectiv.", "If the error occurs in only one app, it may relate to that app or the particular file."), RecommendationPathIcon.APPS),
                RecommendationPathEntry(rr(en, "Acces la fișier sau destinație", "Access to a file or destination"), rr(en, "Android controlează unde poate salva o aplicație. Un dosar inaccesibil sau un card microSD indisponibil, dacă există, poate împiedica salvarea.", "Android controls where an app can save. An inaccessible folder or unavailable microSD card, if present, may prevent saving."), RecommendationPathIcon.ACCESS),
                RecommendationPathEntry(rr(en, "Operație întreruptă sau eroare de stocare", "Interrupted operation or storage error"), rr(en, "O operație poate fi întreruptă ori poate eșua. Un test cu fișier temporar nu poate identifica singur cauza sau starea tuturor fișierelor personale.", "An operation may be interrupted or fail. A temporary-file check alone cannot identify the cause or the condition of all personal files."), RecommendationPathIcon.FILES)
            ),
            steps = listOf(
                RecommendationPathEntry(rr(en, "Salvează o copie separată", "Make a separate backup"), rr(en, "Dacă fișierele încă pot fi citite, copiază mai întâi fotografiile, documentele și alte date importante într-un loc de încredere. Nu muta sau șterge originalele în timpul copierii.", "If files can still be read, first copy photos, documents and other important data to a trusted location. Do not move or delete the originals during copying.")),
                RecommendationPathEntry(rr(en, "Verifică dacă ai acces la copie", "Check access to the backup"), rr(en, "Deschide câteva fișiere reprezentative din copia separată. Asigură-te că ai acces la conturile sau parolele necesare, fără să le introduci în FoniWise.", "Open representative files from the separate backup. Ensure you have access to required accounts or passwords without entering them in FoniWise.")),
                RecommendationPathEntry(rr(en, "Observă unde apare eroarea", "Notice where the error occurs"), rr(en, "Notează mesajul și dacă problema apare la o singură aplicație, la un anumit dosar sau în mai multe activități. Consultă spațiul liber și destinația, fără să provoci scrieri suplimentare.", "Note the message and whether it occurs in one app, a particular folder or several activities. Review free space and the destination without creating additional writes.")),
                RecommendationPathEntry(rr(en, "Solicită ajutor dacă eroarea persistă", "Seek help if the error persists"), rr(en, "Dacă fișierele devin inaccesibile sau erorile continuă în utilizarea normală, protejează ce date mai poți accesa și solicită service. Nu începe cu resetarea telefonului.", "If files become inaccessible or errors continue during normal use, protect any data you can still access and seek professional service. Do not start with a factory reset."))
            ),
            verificationTitle = rr(en, "Cum verifici dacă datele sunt protejate?", "How do you check whether your data is protected?"),
            checks = listOf(
                rr(en, "Poți deschide fișierele importante din copie?", "Can you open important files from the backup?"),
                rr(en, "Știi în ce aplicație sau loc a apărut eroarea?", "Do you know which app or location produced the error?"),
                rr(en, "Ai notat dacă eroarea reapare în utilizarea normală?", "Have you noted whether the error recurs during normal use?")
            ),
            warning = rr(en, "Nu reseta telefonul și nu încerca teste repetate de stocare ca prim pas. O resetare poate șterge datele; o copie verificată este mai importantă decât un rezultat de test.", "Do not factory-reset or repeat storage checks as a first step. A reset can erase data; a verified backup matters more than a test result."),
            actionLabel = rr(en, "Deschide asistentul pentru copii de siguranță", "Open the backup assistant")
        ))
)

internal fun connectivityPracticalPaths(en: Boolean): List<RecommendationPracticalPath> = listOf(
    RecommendationPracticalPath(
        rr(en, "Wi-Fi lent sau instabil", "Slow or unstable Wi-Fi"),
        rr(en, "Puterea semnalului, viteza legăturii Wi-Fi și accesul la internet descriu lucruri diferite. Un semnal puternic nu garantează internet rapid.", "Signal strength, Wi-Fi link speed and internet access describe different things. A strong signal does not guarantee fast internet."),
        rr(en, "Încearcă aceeași activitate aproape de router și, dacă ai acces, pe alt dispozitiv din aceeași rețea. Schimbă o singură condiție; nu reseta routerul sau setările ca prim pas.", "Try the same activity near the router and, if available, on another device on the same network. Change one condition; do not reset the router or settings as a first step."),
        rr(en, "Repetă Analizor Wi-Fi în aceleași condiții și înregistrează rezultatul. Compară utilizarea reală; viteza legăturii nu este viteza internetului.", "Repeat the Wi-Fi analyzer under the same conditions and record the result. Compare real use; link speed is not internet speed."), RecommendationAction.WIFI_SETTINGS),
    RecommendationPracticalPath(
        rr(en, "Wi-Fi conectat, dar fără internet", "Wi-Fi connected but no internet"),
        rr(en, "Telefonul poate fi conectat la router fără internet validat; o rețea publică poate solicita autentificare.", "The phone can be connected to a router without validated internet; a public network may require sign-in."),
        rr(en, "Verifică rețeaua aleasă și dacă alte dispozitive au acces. Autentifică-te doar dacă recunoști rețeaua și pagina. Nu ignora avertismentele de securitate.", "Check the selected network and whether other devices have access. Sign in only if you recognize the network and page. Do not ignore security warnings."),
        rr(en, "Verifică din nou validarea Android și accesul la o pagină obișnuită. Dacă problema este comună, consultă administratorul sau furnizorul.", "Check Android validation and access to an ordinary page again. If the issue is shared, consult the administrator or provider."), RecommendationAction.WIFI_SETTINGS),
    RecommendationPracticalPath(
        rr(en, "Date mobile slabe sau indisponibile", "Weak or unavailable mobile data"),
        rr(en, "RSRP descrie puterea semnalului de referință LTE/5G, nu viteza internetului. Android poate furniza citiri vechi sau din mai multe celule.", "RSRP describes LTE/5G reference signal power, not internet speed. Android may supply cached readings or readings from several cells."),
        rr(en, "Consultă modul avion, datele mobile, SIM-ul ales și acoperirea operatorului. Nu modifica APN, nu reseta rețeaua și nu comuta tehnologia la întâmplare. Ține cont de roaming.", "Review airplane mode, mobile data, the selected SIM and carrier coverage. Do not change APN, reset the network or switch technology at random. Consider roaming."),
        rr(en, "Într-un loc sigur, folosește citirea existentă și comparația A/B doar dacă ai puncte comparabile. Încearcă aceeași activitate și înregistrează rezultatul; nu porni trafic costisitor.", "In a safe place, use the existing reading and A/B comparison only with comparable points. Try the same activity and record the result; do not initiate costly data traffic."), RecommendationAction.TESTS),
    RecommendationPracticalPath(
        rr(en, "Localizarea GPS întârzie", "GPS location is delayed"),
        rr(en, "Clădirile și vizibilitatea cerului influențează recepția. Precizia raportată este estimată, nu eroarea reală.", "Buildings and sky visibility affect reception. Reported accuracy is estimated, not actual error."),
        rr(en, "Dacă dorești navigație, consultă localizarea și permisiunea aplicației. Încearcă staționar în aer liber, într-un loc sigur; nu acorda permisiuni doar pentru test.", "If you want navigation, review location and app permission. Try outdoors while stationary in a safe place; do not grant permissions merely for the check."),
        rr(en, "Repetă verificarea GPS în condiții similare și observă dacă obții poziția. Înregistrează rezultatul; o singură citire nu certifică precizia.", "Repeat the GPS check under similar conditions and observe whether a fix is obtained. Record the result; one reading does not certify accuracy."), RecommendationAction.TESTS),
    RecommendationPracticalPath(
        rr(en, "Accesoriul Bluetooth nu funcționează", "Bluetooth accessory does not work"),
        rr(en, "Asocierea, profilul audio și ieșirea selectată sunt distincte. Un accesoriu non-audio poate funcționa fără un profil audio raportat.", "Pairing, the audio profile and selected output are distinct. A non-audio accessory can work without a reported audio profile."),
        rr(en, "Verifică încărcarea și dacă accesoriul este conectat la alt dispozitiv. Alege ieșirea audio potrivită și încearcă la volum confortabil; evită resetarea conexiunilor.", "Check charge and whether the accessory is connected to another device. Select the appropriate audio output and try at comfortable volume; avoid resetting connections."),
        rr(en, "Repetă aceeași funcție audio cu același accesoriu și înregistrează observația. Dacă este posibil, compară cu un accesoriu cunoscut, fără a testa la volum ridicat.", "Repeat the same audio function with the same accessory and record the observation. If possible, compare with a known accessory, without testing at high volume."), RecommendationAction.TESTS)
)

internal fun securityPracticalPaths(en: Boolean): List<RecommendationPracticalPath> = listOf(
    RecommendationPracticalPath(
        rr(en, "Cine are acces la cameră, microfon și locație?", "Who has access to camera, microphone and location?"),
        rr(en, "Permisiunea permite anumite operații; nu arată când sau dacă au fost efectuate. Panoul de confidențialitate poate afișa utilizarea recentă pe versiunile compatibile.", "Permission allows certain operations; it does not show when or whether they occurred. The privacy dashboard may show recent use on supported versions."),
        rr(en, "Consultă ghidul de confidențialitate și managerul de permisiuni. Verifică motivul accesului; modifică doar permisiunea unei aplicații pe care o cunoști, dacă înțelegi consecințele.", "Review the privacy guide and permission manager. Check why access is needed; change only a permission of an app you know, if you understand the consequences."),
        rr(en, "Verifică setarea și funcția necesară a aplicației. Dacă alegi să repeți scanarea, compară aceleași categorii și acoperirea lor; permisiunea nu dovedește utilizarea efectivă.", "Check the setting and the app's necessary function. If you choose to rerun the scan, compare the same categories and coverage; permission does not prove actual use."), RecommendationAction.PRIVACY_GUIDE),
    RecommendationPracticalPath(
        rr(en, "Nu recunosc o accesare specială", "I do not recognize a special access entry"),
        rr(en, "Accesibilitatea, accesul la notificări, administrarea și alte accesări speciale pot avea scopuri legitime. O intrare necunoscută nu înseamnă automat aplicație periculoasă.", "Accessibility, notification access, management and other special access can have legitimate purposes. An unfamiliar entry does not automatically mean a dangerous app."),
        rr(en, "Consultă scanarea și explicațiile existente. Verifică identitatea și rolul aplicației; nu dezactiva TalkBack, servicii esențiale sau administrarea de serviciu/școală fără autorizare. Dacă suspectezi monitorizare abuzivă, folosește întâi un dispozitiv sigur.", "Review the scan and existing explanations. Check the app's identity and role; do not disable TalkBack, essential services or work/school management without authorization. If you suspect abusive monitoring, use a safe device first."),
        rr(en, "După o modificare sigură și autorizată, verifică funcția afectată și, opțional, repetă scanarea. O listă mai scurtă nu garantează protecția.", "After a safe and authorized change, check the affected function and optionally rerun the scan. A shorter list does not guarantee protection."), RecommendationAction.SCAN),
    RecommendationPracticalPath(
        rr(en, "Vreau să îmbunătățesc protecția telefonului", "I want to improve phone protection"),
        rr(en, "Blocarea ecranului, actualizările de securitate și controlul accesărilor speciale reduc riscuri diferite. Niciuna nu garantează protecția absolută.", "Screen lock, security updates and special access controls reduce different risks. None guarantees absolute protection."),
        rr(en, "Folosește asistentul în trei pași și verifică manual setările. Înainte de actualizări importante, verifică dacă ai o copie accesibilă a datelor; păstrează metoda de recuperare a contului.", "Use the three-step assistant and review settings manually. Before major updates, check that you have an accessible backup; retain your account recovery method."),
        rr(en, "Confirmă personal blocarea ecranului și actualizările în Android. FoniWise nu pretinde că citește setările inaccesibile.", "Confirm screen lock and updates yourself in Android. FoniWise does not claim to read inaccessible settings."), RecommendationAction.SECURITY_STEPS),
    RecommendationPracticalPath(
        rr(en, "Am primit un mesaj sau un link suspect", "I received a suspicious message or link"),
        rr(en, "Mesajele frauduloase pot imita persoane și instituții cunoscute. Un aspect familiar sau HTTPS nu confirmă identitatea expeditorului.", "Fraudulent messages can imitate familiar people and institutions. A familiar appearance or HTTPS does not verify the sender's identity."),
        rr(en, "Nu deschide linkul și nu furniza parole sau coduri. Verifică solicitarea printr-un canal oficial ales independent. Dacă ai instalat o aplicație, consultă lista de aplicații și protecția oficială Play Protect; nu instala un instrument necunoscut de curățare.", "Do not open the link or provide passwords or codes. Verify the request through an independently chosen official channel. If you installed an app, review the app list and official Play Protect; do not install an unfamiliar cleaning tool."),
        rr(en, "Dacă ai transmis date, contactează serviciul afectat prin canalul oficial și verifică activitatea contului de pe un dispozitiv sigur. Scanarea locală nu confirmă că un mesaj sau un site este sigur.", "If you disclosed data, contact the affected service through its official channel and review account activity from a safe device. The local scan cannot certify that a message or website is safe."), RecommendationAction.PRIVACY_GUIDE),
    RecommendationPracticalPath(
        rr(en, "Suspectez monitorizare sau acces la cont", "I suspect monitoring or account access"),
        rr(en, "Partajarea locației, conturile conectate și unele servicii pot permite acces fără să apară în toate citirile locale. FoniWise nu poate confirma sau exclude urmărirea.", "Location sharing, signed-in accounts and some services can allow access without appearing in all local readings. FoniWise cannot confirm or rule out monitoring."),
        rr(en, "Dacă există riscul monitorizării abuzive, folosește un alt dispozitiv sigur, caută sprijin de încredere și păstrează dovezile în siguranță. Nu revoca accesul, schimba parole sau reseta telefonul în grabă: schimbările pot alerta persoana care monitorizează.", "If abusive monitoring is a risk, use another safe device, seek trusted support and preserve evidence safely. Do not rush to revoke access, change passwords or reset the phone: changes may alert the person monitoring it."),
        rr(en, "Numai când este sigur, consultă ghidul existent despre conturi, partajare, VPN și accesări speciale. Absența unei intrări sau o scanare fără avertismente nu exclude monitorizarea.", "Only when safe, consult the existing guide about accounts, sharing, VPN and special access. Absence of an entry or a scan without warnings does not rule out monitoring."), RecommendationAction.PRIVACY_GUIDE)
)

// These optional paths never imply that FoniWise has inspected or validated a backup.
internal fun backupPracticalPaths(en: Boolean): List<RecommendationPracticalPath> = listOf(
    RecommendationPracticalPath(
        rr(en, "Vreau să fac o copie de siguranță", "I want to make a backup"),
        rr(en, "Sincronizarea poate transmite și ștergerile; o copie independentă păstrează o versiune separată. Nicio singură metodă nu acoperă obligatoriu toate aplicațiile.", "Sync can also propagate deletions; an independent backup keeps a separate version. No single method necessarily covers every app."),
        rr(en, "Alege o metodă în asistentul existent. Include fotografii, documente, contacte, mesaje și datele aplicațiilor importante. Păstrează, când este posibil, două copii independente, dintre care una în afara telefonului.", "Choose a method in the existing assistant. Include photos, documents, contacts, messages and important app data. Where possible, retain two independent copies, one outside the phone."),
        rr(en, "Consultă data ultimei copii în serviciul folosit și deschide câteva fișiere copiate. Confirmă separat categoriile din lista asistentului. O bifă nu dovedește integritatea copiei.", "Review the last backup date in the service used and open a few copied files. Confirm categories separately in the assistant checklist. A check mark does not prove backup integrity."), RecommendationAction.BACKUP),
    RecommendationPracticalPath(
        rr(en, "Vreau să previn pierderea datelor", "I want to prevent data loss"),
        rr(en, "Defectarea, pierderea telefonului, ștergerea accidentală sau pierderea accesului la cont pot afecta datele. Spațiul liber nu arată dacă există copii.", "Device failure, loss, accidental deletion or loss of account access can affect data. Free storage does not show whether backups exist."),
        rr(en, "Identifică informațiile pe care nu le poți înlocui. Copiază-le în locuri independente, actualizează periodic copiile și păstrează accesul la conturile necesare. Nu elimina originalele doar pentru că sincronizarea este activă.", "Identify irreplaceable information. Copy it to independent locations, update backups periodically and retain access to required accounts. Do not remove originals merely because sync is enabled."),
        rr(en, "Verifică periodic fișiere reprezentative, accesul la cont și data copiilor. Dacă o categorie lipsește, completează copia înainte de ștergere sau schimbarea telefonului.", "Periodically check representative files, account access and backup dates. If a category is missing, complete the backup before deleting data or changing phones."), RecommendationAction.BACKUP_LESSON),
    RecommendationPracticalPath(
        rr(en, "Vreau să recuperez date dintr-o copie", "I want to restore data from a backup"),
        rr(en, "Restaurarea depinde de existența copiei, versiunea Android, aplicație, cont și cheile necesare. Nu orice copie include toate datele.", "Restoration depends on backup availability, Android version, app, account and required keys. Not every backup contains all data."),
        rr(en, "Consultă metoda de restaurare din asistent și instrucțiunile oficiale ale serviciului. Păstrează datele actuale înainte de restaurare; evită suprascrierea originalelor. Dacă suspectezi monitorizare abuzivă, folosește un dispozitiv sigur și caută sprijin înainte de schimbări.", "Review the restoration method in the assistant and the service's official instructions. Preserve current data before restoring; avoid overwriting originals. If you suspect abusive monitoring, use a safe device and seek support before making changes."),
        rr(en, "Când metoda permite, verifică selectiv o copie într-un loc separat. Confirmă că fișierele se deschid și datele necesare există; nu reseta telefonul doar pentru a testa restaurarea.", "When supported, check selected copied data in a separate location. Confirm files open and required data are present; do not reset the phone merely to test restoration."), RecommendationAction.BACKUP),
    RecommendationPracticalPath(
        rr(en, "Schimb telefonul sau mă pregătesc de resetare", "I am changing phones or preparing for a reset"),
        rr(en, "Resetarea poate elimina datele locale; transferul nu acoperă întotdeauna toate aplicațiile. Protecția FRP poate solicita contul autorizat anterior.", "Reset can remove local data; transfer does not always cover every app. Factory reset protection may require the previously authorized account."),
        rr(en, "Folosește ghidul de verificare a telefonului și pregătire pentru resetare. Verifică manual copiile, accesul la conturi, autentificarea în doi pași, eSIM și cardul microSD dacă se aplică. Nu continua dacă lipsește ceva important sau dacă nu ai autorizarea necesară.", "Use the phone check and reset preparation guide. Manually check backups, account access, two-step authentication, eSIM and microSD where applicable. Do not proceed if important data or required authorization is missing."),
        rr(en, "Verifică datele și accesul pe noul dispozitiv, dacă este disponibil, înainte de a șterge telefonul vechi. FoniWise nu pornește și nu execută resetarea.", "Check data and access on the new device, if available, before erasing the old phone. FoniWise does not initiate or perform a reset."), RecommendationAction.PHONE_GUIDE),
    RecommendationPracticalPath(
        rr(en, "Vreau să protejez accesul la date și copii", "I want to protect access to data and backups"),
        rr(en, "Criptarea și autentificarea protejează accesul, dar pierderea parolei sau a cheii poate împiedica recuperarea. Copiile pot conține informații sensibile.", "Encryption and authentication protect access, but losing a password or key may prevent recovery. Backups can contain sensitive information."),
        rr(en, "Folosește blocarea ecranului, autentificarea în doi pași unde este disponibilă și protecția copiilor conform serviciului ales. Păstrează separat metodele de recuperare, fără a le introduce în FoniWise. Dacă suspectezi monitorizare abuzivă, folosește întâi un dispozitiv sigur; schimbările pot alerta persoana care monitorizează.", "Use screen lock, two-step authentication where available and backup protection according to the chosen service. Keep recovery methods separately, without entering them into FoniWise. If you suspect abusive monitoring, use a safe device first; changes may alert the person monitoring it."),
        rr(en, "Confirmă că poți accesa contul și debloca o copie autorizată fără a expune parole sau coduri. Verifică manual partajările și dispozitivele conectate când este sigur.", "Confirm that you can access the account and unlock an authorized backup without exposing passwords or codes. Manually review sharing and signed-in devices when safe."), RecommendationAction.PRIVACY_GUIDE)
)

// Keep only destinations not already available in the displayed contextual cards.
// Contextual cards retain their own buttons even when two situations share a destination.
internal fun supplementaryRecommendationActions(category: RecommendationCategory,
    contextualActions: Set<RecommendationAction>): List<RecommendationAction> {
    val actions = when (category) {
        RecommendationCategory.BATTERY -> listOf(RecommendationAction.AUTONOMY, RecommendationAction.BATTERY_SETTINGS, RecommendationAction.BATTERY_LESSON)
        RecommendationCategory.PERFORMANCE -> listOf(RecommendationAction.PERFORMANCE, RecommendationAction.CACHE, RecommendationAction.RAM_LESSON, RecommendationAction.STORAGE_SETTINGS, RecommendationAction.BACKUP)
        RecommendationCategory.CONNECTIVITY -> listOf(RecommendationAction.WIFI_SETTINGS, RecommendationAction.TESTS)
        RecommendationCategory.SECURITY -> listOf(RecommendationAction.SECURITY_STEPS, RecommendationAction.PERMISSIONS_LESSON, RecommendationAction.APPS_SETTINGS, RecommendationAction.SCAN, RecommendationAction.PRIVACY_GUIDE)
        RecommendationCategory.BACKUP -> listOf(RecommendationAction.BACKUP, RecommendationAction.BACKUP_LESSON,
            RecommendationAction.PHONE_GUIDE, RecommendationAction.RESET_LESSON, RecommendationAction.PRIVACY_GUIDE)
    }
    return actions.filterNot { it in contextualActions }
}

// Navigation identifiers are independent of language and destination action.
internal data class RecommendationPathLink(val id: String, val question: String, val icon: String, val path: RecommendationPracticalPath)
private data class RecommendationPathLabel(val id: String, val question: String, val icon: String)
internal fun recommendationPathLinks(en: Boolean, category: RecommendationCategory): List<RecommendationPathLink> {
    val paths = when (category) {
        RecommendationCategory.BATTERY -> batteryPracticalPaths(en)
        RecommendationCategory.PERFORMANCE -> performancePracticalPaths(en)
        RecommendationCategory.CONNECTIVITY -> connectivityPracticalPaths(en)
        RecommendationCategory.SECURITY -> securityPracticalPaths(en)
        RecommendationCategory.BACKUP -> backupPracticalPaths(en)
    }
    val labels = when (category) {
        RecommendationCategory.BATTERY -> listOf(
            RecommendationPathLabel("battery-drain", rr(en, "De ce se descarcă repede bateria?", "Why does the battery drain quickly?"), "BatteryChargingFull"),
            RecommendationPathLabel("charging-slow", rr(en, "De ce se încarcă greu sau se oprește încărcarea?", "Why is charging slow or interrupted?"), "BatteryChargingFull"),
            RecommendationPathLabel("phone-hot", rr(en, "De ce se încălzește telefonul?", "Why does the phone get hot?"), "Warning")
        )
        RecommendationCategory.PERFORMANCE -> listOf(
            RecommendationPathLabel("phone-slow", rr(en, "De ce poate deveni telefonul lent?", "Why might your phone become slow?"), "Smartphone"),
            RecommendationPathLabel("space-low", rr(en, "Cum pot elibera spațiu fără să pierd date?", "How can I free space without losing data?"), "Storage"),
            RecommendationPathLabel("app-space", rr(en, "Ce pot șterge și ce trebuie să păstrez?", "What can I delete and what should I keep?"), "Apps"),
            RecommendationPathLabel("file-errors", rr(en, "De ce apar erorile și cum îmi protejez datele?", "Why do errors occur and how can I protect my data?"), "Description")
        )
        RecommendationCategory.CONNECTIVITY -> listOf(
            RecommendationPathLabel("wifi-slow", rr(en, "De ce este Wi-Fi lent sau instabil?", "Why is Wi-Fi slow or unstable?"), "Wifi"),
            RecommendationPathLabel("wifi-no-internet", rr(en, "De ce sunt conectat la Wi-Fi, dar nu am internet?", "Why am I connected to Wi-Fi but have no internet?"), "Wifi"),
            RecommendationPathLabel("mobile-data", rr(en, "Ce pot verifica dacă datele mobile nu funcționează?", "What can I check if mobile data does not work?"), "Wifi"),
            RecommendationPathLabel("gps-delay", rr(en, "De ce durează găsirea poziției?", "Why does finding my location take time?"), "LocationOn"),
            RecommendationPathLabel("bluetooth", rr(en, "De ce nu funcționează accesoriul Bluetooth?", "Why does my Bluetooth accessory not work?"), "Bluetooth")
        )
        RecommendationCategory.SECURITY -> listOf(
            RecommendationPathLabel("privacy-access", rr(en, "Cum verific cine are acces la cameră, microfon și locație?", "How can I review camera, microphone and location access?"), "Security"),
            RecommendationPathLabel("special-access", rr(en, "Ce înseamnă accesul special al unei aplicații?", "What does special app access mean?"), "Security"),
            RecommendationPathLabel("phone-protection", rr(en, "Cum îmi pot proteja mai bine telefonul?", "How can I better protect my phone?"), "Security"),
            RecommendationPathLabel("suspect-message", rr(en, "Cum reacționez la un mesaj sau link suspect?", "How should I respond to a suspicious message or link?"), "Warning"),
            RecommendationPathLabel("suspect-monitoring", rr(en, "Ce pot face dacă suspectez monitorizarea?", "What can I do if I suspect monitoring?"), "Security")
        )
        RecommendationCategory.BACKUP -> listOf(
            RecommendationPathLabel("make-backup", rr(en, "Cum fac o copie de siguranță?", "How can I make a backup?"), "CloudUpload"),
            RecommendationPathLabel("prevent-loss", rr(en, "Cum evit pierderea datelor?", "How can I prevent data loss?"), "CloudUpload"),
            RecommendationPathLabel("restore-backup", rr(en, "Cum recuperez datele dintr-o copie?", "How can I restore data from a backup?"), "CloudUpload"),
            RecommendationPathLabel("change-phone", rr(en, "Ce trebuie să verific înainte de schimbare sau resetare?", "What should I check before changing phones or resetting?"), "Smartphone"),
            RecommendationPathLabel("protect-backup", rr(en, "Cum protejez accesul la date și copii?", "How can I protect access to data and backups?"), "Security")
        )
    }
    check(labels.size == paths.size)
    return labels.zip(paths).map { (label, path) -> RecommendationPathLink(label.id, label.question, label.icon, path) }
}
internal fun recommendationGuideKey(id: String): String = "guide:$id"
internal fun recommendationResultKey(id: String): String = "result:$id"
