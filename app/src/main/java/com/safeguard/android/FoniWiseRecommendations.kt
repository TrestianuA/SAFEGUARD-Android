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
        rr(en, "În timpul unei verificări, Android a raportat că telefonul era solicitat din punct de vedere termic sau FoniWise a oprit testul preventiv. Când telefonul se încălzește, sistemul poate reduce viteza, luminozitatea ori încărcarea pentru protecție. Rezultatul descrie momentul verificării, nu temperatura de acum. Nu arată singur dacă bateria este defectă. Dacă telefonul este neobișnuit de fierbinte, nu aștepta o măsurătoare pentru a te proteja.", "During a check, Android reported thermal stress or FoniWise stopped the check as a precaution. When the phone gets hot, the system may reduce speed, brightness or charging to protect it. The result describes the time of the check, not the current temperature. It does not by itself show whether the battery is faulty. If the phone is unusually hot, do not wait for a reading before taking precautions."),
        rr(en, "Dacă telefonul este încă neobișnuit de cald, oprește activitățile solicitante și deconectează încărcătorul dacă este sigur. Lasă-l să se răcească natural, într-un loc ferit de soare. Nu porni teste de performanță sau stocare cât timp este cald. Dacă observi umflare, fum sau miros neobișnuit, nu îl mai folosi ori încărca și solicită ajutor specializat.", "If the phone is still unusually hot, stop demanding activities and unplug it if safe. Let it cool naturally out of sunlight. Do not run performance or storage checks while hot. If you notice swelling, smoke or an unusual smell, stop using or charging it and seek professional help."),
        verification = rr(en, "Numai după răcire, observă dacă încălzirea reapare în utilizarea obișnuită, de exemplu la apeluri sau navigarea în meniuri. Poți consulta Baterie și încărcare fără să provoci încălzirea. Nu folosi gheață, apă ori frigiderul pentru răcire. Dacă încălzirea neobișnuită persistă, solicită service.", "Only after cooling, observe whether heating recurs in ordinary use, for example during calls or menu navigation. You can review Battery and charging without deliberately heating the phone. Do not use ice, water or a refrigerator to cool it. If unusual heating persists, seek professional assessment."))
    if (battery?.chargeState == PhoneChargeState.NOT_CHARGING) add("charging", RecommendationCategory.BATTERY, RecommendationPriority.REVIEW,
        rr(en, "Baterie și încărcare", "Battery and charging"),
        rr(en, "Alimentare conectată, dar Android nu a raportat încărcare.", "External power was connected but Android did not report charging."),
        rr(en, "Telefonul a detectat alimentarea, însă Android a raportat că bateria nu se încărca în acel moment. Unele telefoane opresc încărcarea la limita aleasă în setări sau când temperatura nu permite încărcarea. Un cablu, adaptor sau conector nepotrivit poate contribui. Citirea nu stabilește care dintre acestea este cauza și nu dovedește o baterie defectă.", "The phone detected external power, but Android reported that the battery was not charging at that moment. Some phones pause charging at a configured limit or when temperature does not permit charging. An unsuitable cable, adapter or connector can contribute. This reading does not establish which cause applies or prove a faulty battery."),
        rr(en, "1. Verifică dacă nivelul bateriei a ajuns la limita de încărcare pe care ai ales-o în setările telefonului, dacă funcția există.\n\n2. Dacă telefonul este cald, întrerupe încărcarea când este sigur și lasă-l să se răcească natural.\n\n3. Când este rece, încearcă un singur cablu sau adaptor compatibil, în stare bună. Nu folosi accesorii deteriorate și nu forța conectorul. Nu introduce obiecte în port.\n\n4. Dacă încărcarea continuă să se întrerupă în utilizarea normală, solicită service.", "1. Check whether the battery reached a charging limit you selected in phone settings, if supported.\n\n2. If the phone is hot, disconnect charging when safe and let it cool naturally.\n\n3. When cool, try one compatible cable or adapter in good condition. Do not use damaged accessories or force the connector. Do not insert objects into the port.\n\n4. If charging keeps stopping in ordinary use, seek service."), RecommendationAction.BATTERY_SETTINGS,
        rr(en, "După răcire, schimbă un singur element, de exemplu cablul. Verifică indicatorul Android și dacă nivelul bateriei crește în timp. Compară aceeași activitate și sursă de alimentare; puterea netă la baterie nu este puterea nominală a adaptorului.", "After cooling, change one element, such as the cable. Check Android's charging indicator and whether the battery level rises over time. Compare the same activity and power source; net battery power is not the adapter's rated power."))
    // These are interpretations of existing session evidence, not new measurements or health thresholds.
    if (battery != null) {
        val source = rr(en, "Baterie și încărcare", "Battery and charging")
        val current = battery.batteryReading?.currentMa?.takeIf { it.isFinite() }
        val series = battery.batterySeries
        if (battery.chargeState == null || battery.chargeState == PhoneChargeState.UNKNOWN)
            add("battery-state-limited", RecommendationCategory.BATTERY, RecommendationPriority.LIMITED, source,
                rr(en, "Starea de încărcare nu a putut fi stabilită din citirile înregistrate.", "Charging status could not be established from the recorded readings."),
                rr(en, "Android poate raporta nivelul bateriei sau alte valori fără să furnizeze starea completă a încărcării. FoniWise nu poate spune din aceste date dacă bateria primește energie. O informație lipsă nu indică automat o defecțiune; poate fi o limită a modelului sau a citirii.", "Android may report battery level or other values without providing the complete charging status. FoniWise cannot tell from these data whether the battery is receiving energy. Missing information does not indicate a fault; it may be a limitation of the model or reading."),
                rr(en, "1. Dacă telefonul funcționează normal, nu trebuie să modifici nimic doar pentru acest mesaj.\n\n2. Dacă ai o problemă de încărcare, verifică indicatorul Android și nivelul bateriei în timp. Consultă limitele de încărcare, dacă există.\n\n3. Folosește un accesoriu compatibil, în stare bună, numai când telefonul nu este cald. Nu forța conectorul și nu ocoli protecțiile.", "1. If your phone works normally, you do not need to change anything just because of this message.\n\n2. If charging is a concern, check Android's indicator and the battery level over time. Review charging limits if available.\n\n3. Use a compatible accessory in good condition only when the phone is not hot. Do not force the connector or bypass protections."), RecommendationAction.TESTS,
                rr(en, "Când telefonul nu este cald, poți repeta Baterie și încărcare și înregistra noul rezultat. Dacă starea rămâne indisponibilă, folosește observațiile din utilizarea obișnuită; nu interpreta lipsa datelor drept defecțiune.", "When the phone is not hot, you can repeat Battery and charging and record the new result. If the status remains unavailable, use observations from ordinary use; do not interpret missing data as a fault."))
        if (battery.chargeState == PhoneChargeState.FULL && battery.powerSource > 0)
            add("battery-full", RecommendationCategory.BATTERY, RecommendationPriority.INFORMATION, source,
                rr(en, "Android a raportat baterie încărcată complet în momentul citirii.", "Android reported a full battery at the time of the reading."),
                rr(en, "Când Android raportează bateria ca plină, curentul net poate fi foarte mic sau zero. Telefonul poate folosi energia adaptorului fără să mai încarce bateria. Nivelul de încărcare arată câtă încărcare mai este disponibilă, ca procent, nu capacitatea originală a bateriei. Această citire nu măsoară capacitatea rămasă în raport cu cea inițială, uzura sau sănătatea bateriei.", "When Android reports the battery as full, net current may be very small or zero. The phone may use adapter power without further charging the battery. Charge level describes the currently available charge, not the battery's original capacity. This reading does not measure remaining capacity relative to original capacity, wear or battery health."),
                rr(en, "1. Dacă telefonul funcționează normal, nu trebuie să forțezi încărcarea suplimentară.\n\n2. Dacă nivelul afișat nu este cel așteptat, verifică opțiunile de protecție sau limitare a încărcării, dacă există. Nu dezactiva protecțiile doar pentru a obține 100%.\n\n3. Dacă te preocupă durata de folosire, consultă Asistent pentru autonomie; acesta compară consumul în condiții similare, nu măsoară uzura.", "1. If the phone works normally, do not force additional charging.\n\n2. If the displayed level is unexpected, review battery protection or charging limit options if supported. Do not disable protections just to reach 100%.\n\n3. If you are concerned about battery life, review the battery life assistant; it compares consumption under similar conditions, not wear."), RecommendationAction.BATTERY_SETTINGS,
                rr(en, "În utilizarea obișnuită, urmărește dacă telefonul se încarcă până la limita aleasă și dacă indicatorul se schimbă normal după deconectare. Nu este necesar un test suplimentar dacă nu ai o problemă.", "During ordinary use, notice whether the phone charges to your chosen limit and whether its indicator changes normally after unplugging. No additional check is needed if you have no problem."))
        if (battery.chargeState == PhoneChargeState.CHARGING && battery.powerSource > 0 && current != null && current <= 0.0)
            add("battery-current", RecommendationCategory.BATTERY, RecommendationPriority.REVIEW, source,
                rr(en, "Android a raportat încărcare, dar citirea instantanee a curentului net a fost ", "Android reported charging, but the instantaneous net-current reading was ") + rn(en, current) + " mA.",
                rr(en, "mA (miliamperi) este unitatea de măsură a curentului electric. Citirea este curentul net la baterie într-un singur moment: energia folosită de telefon poate reduce încărcarea netă. Zero sau o valoare negativă, deși Android raportează încărcare, poate apărea când consumul este mare, încărcarea este limitată sau citirea este întârziată. O singură valoare nu identifică o defecțiune și nu arată puterea nominală a adaptorului.", "mA (milliamps) measures electric current. This is net battery current at one moment: energy used by the phone may reduce net charging. Zero or negative current while Android reports charging can occur with high consumption, charging limits or delayed readings. One value does not identify a fault or show the adapter's rated power."),
                rr(en, "1. Verifică dacă nivelul bateriei crește în timpul folosirii obișnuite, nu doar valoarea în mA.\n\n2. Consultă limita de încărcare și oprește o activitate solicitantă dacă nu ai nevoie de ea. Schimbă un singur lucru.\n\n3. Dacă telefonul este cald, lasă-l să se răcească natural. Încearcă un accesoriu compatibil, în stare bună, numai când este rece. Nu forța portul și nu efectua teste când este cald.", "1. Check whether the battery level rises in ordinary use, not just the mA reading.\n\n2. Review the charging limit and stop a demanding activity if you do not need it. Change one thing at a time.\n\n3. If the phone is hot, let it cool naturally. Try a compatible accessory in good condition only when cool. Do not force the port or run checks while hot."), RecommendationAction.TESTS,
                rr(en, "Dacă este util și sigur, repetă o serie cu aceeași sursă de alimentare și activitate similară. Compară nivelul bateriei în timp, nu doar un eșantion de curent. Nu estima timpul de încărcare dintr-o singură valoare. Dacă problema persistă, solicită service.", "If useful and safe, repeat a series with the same power source and similar activity. Compare the battery level over time, not just one current sample. Do not estimate charging time from a single value. If the issue persists, seek service."))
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
                    rr(en, "O serie este un grup de citiri repetate, nu o singură măsurătoare. Dacă alimentarea s-a schimbat, citirile lipsesc sau seria este incompletă, media poate amesteca situații diferite. De exemplu, conectarea încărcătorului în timpul testului schimbă sensul consumului. Motivul afișat mai sus explică limita; datele nu permit o concluzie despre autonomie, încărcător sau uzura bateriei.", "A series is a group of repeated readings, not a single measurement. If the power source changed, readings are missing or the series is incomplete, the average may mix different situations. For example, plugging in during the check changes the meaning of consumption. The reason shown above explains the limitation; these data do not establish battery life, charger condition or battery wear."),
                    rr(en, "1. Dacă vrei să compari două măsurări, păstrează aceeași sursă de alimentare și o activitate similară.\n\n2. Lasă seria să se încheie, fără să schimbi încărcătorul în timpul ei. Oprește dacă telefonul devine neobișnuit de cald.\n\n3. Dacă Android nu furnizează curentul necesar, acceptă limita telefonului. Nu este obligatoriu să repeți testul și nu ocoli protecțiile.", "1. If you want to compare two readings, keep the same power source and similar activity.\n\n2. Let the series finish without changing the charger during it. Stop if the phone becomes unusually hot.\n\n3. If Android does not provide the required current, accept the phone's limitation. Repeating the check is optional; do not bypass protections."), RecommendationAction.TESTS,
                    rr(en, "Dacă este sigur și util, repetă o singură serie completă și înregistrează rezultatul nou. Pentru compararea consumului înainte și după o modificare, fără încărcător, folosește Asistent pentru autonomie. Nu compara o serie incompletă cu una completă.", "If safe and useful, repeat one complete series and record the new result. To compare consumption before and after a change while unplugged, use the battery life assistant. Do not compare an incomplete series with a complete one."))
            }
        }
    }
    if (autonomy != null) {
        val percent = autonomy.reductionPercent
        if (autonomy.limit == null && percent != null && percent.isFinite()) add("autonomy", RecommendationCategory.BATTERY, RecommendationPriority.INFORMATION,
            rr(en, "Asistent pentru autonomie", "Battery life assistant"),
            batteryAutonomyFinding(en, percent),
            rr(en, "Procentul compară curentul mediu de descărcare al bateriei (în miliamperi, mA) în cele două intervale măsurate. Astfel, observi dacă bateria a furnizat mai mult sau mai puțin curent după modificare. O valoare pozitivă înseamnă consum mai mic după modificare; una negativă înseamnă consum mai mare, iar zero înseamnă aceeași valoare în limita citirilor. De exemplu, o reducere de 10% în test nu înseamnă automat 10% mai multe ore de folosire. Rezultatul depinde de condițiile confirmate de tine și nu dovedește cauza, autonomia zilnică sau uzura bateriei.", "The percentage compares mean battery discharge current (in milliamps, mA) during the two measured intervals. This shows whether the battery supplied more or less current after the change. A positive value means lower consumption after the change; a negative value means higher consumption, and zero means the same reading within measurement limits. For example, a 10% reduction in the check does not automatically mean 10% more hours of use. The result depends on the conditions you confirmed and does not establish causation, daily battery life or battery wear."),
            rr(en, "1. Verifică ce ai schimbat: de exemplu luminozitatea ecranului sau economisirea energiei.\n\n2. Păstrează modificarea numai dacă rezultatul se repetă și funcțiile de care ai nevoie merg normal. Nu restricționa apelurile, alarmele sau aplicațiile de securitate.\n\n3. Dacă telefonul consumă mai mult sau modificarea îți îngreunează folosirea, revino la setarea anterioară. Nu încerca să obții un procent favorabil prin schimbări multiple.", "1. Review what you changed, such as screen brightness or battery saver.\n\n2. Keep the change only if the result repeats and necessary features work normally. Do not restrict calls, alarms or security apps.\n\n3. If consumption rises or the change makes use harder, restore the previous setting. Do not try to obtain a favorable percentage through multiple changes."), RecommendationAction.AUTONOMY,
            rr(en, "Repetă comparația numai când telefonul nu este cald, fără încărcător și în condiții similare. Verifică și utilizarea reală: poți folosi telefonul confortabil? Un rezultat mai bun într-un interval scurt nu garantează un câștig zilnic; un consum mai mare nu dovedește o baterie uzată.", "Repeat the comparison only when the phone is not hot, unplugged and under similar conditions. Check real use too: can you use the phone comfortably? A better result in a short interval does not guarantee a daily gain; higher consumption does not prove a worn battery."))
        else add("autonomy-limited", RecommendationCategory.BATTERY, RecommendationPriority.LIMITED,
            rr(en, "Asistent pentru autonomie", "Battery life assistant"), rr(en, "Comparația nu este concludentă.", "The comparison is inconclusive."),
            rr(en, "Pentru o comparație utilă, cele două măsurări trebuie să fie suficient de apropiate ca nivel al bateriei, temperatură, durată și activitate. Dacă o condiție lipsește, nu putem spune dacă diferența vine de la setarea schimbată sau de la alt factor. Motivul exact este afișat mai jos. Aceste limite sunt reguli ale comparației, nu praguri de sănătate a bateriei.", "For a useful comparison, the two readings need sufficiently similar battery level, temperature, duration and activity. If a condition is missing, we cannot tell whether the difference came from the changed setting or another factor. The specific reason is shown below. These limits are comparison rules, not battery health thresholds.") +
                (autonomy.limit?.let { " " + autonomyLimitLabel(en, it) } ?: rr(en, " Nu este disponibil un procent utilizabil pentru comparație.", " No usable comparison percentage is available.")),
            rr(en, "1. Citește motivul indicat și corectează numai condiția respectivă, dacă este posibil.\n\n2. Măsoară fără încărcător, numai când telefonul nu este cald. Păstrează aceeași activitate și schimbă o singură setare. Nu încălzi sau răci artificial telefonul pentru a obține valori apropiate.\n\n3. Dacă Android nu oferă citiri valide, acceptă limita dispozitivului. Nu este obligatoriu să repeți comparația.", "1. Read the indicated reason and correct only that condition, if possible.\n\n2. Measure unplugged and only when the phone is not hot. Keep the same activity and change one setting. Do not artificially heat or cool the phone to match readings.\n\n3. If Android does not provide valid readings, accept the device limitation. Repeating the comparison is optional."), RecommendationAction.AUTONOMY,
            rr(en, "Dacă îți este util, reia măsurările înainte și după, în condiții comparabile, și confirmă doar ceea ce ai păstrat într-adevăr identic. Nu estima câștigul de autonomie sau uzura dintr-o comparație nevalidă.", "If useful, repeat the before-and-after readings in comparable conditions and confirm only what you actually kept the same. Do not estimate battery life gains or wear from an invalid comparison."))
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
        rr(en, "Citiri RAM Android", "Android RAM readings"), rr(en, "La ultima citire, Android a semnalat că memoria de lucru disponibilă era redusă.", "At the last reading, Android reported low available working memory."),
        rr(en, "RAM este memoria de lucru folosită de aplicații. La ultima citire, Android a semnalat că memoria disponibilă era redusă. Dacă tastatura întârzie, aplicațiile se reîncarcă atunci când revii la ele sau comutarea este dificilă, lipsa memoriei poate contribui. Android păstrează și informații utile în RAM; memoria ocupată nu înseamnă automat o problemă. FoniWise nu identifică aplicația responsabilă și nu afișează aici o cantitate exactă de RAM liberă.", "RAM is the working memory used by apps. At the last reading, Android reported low available memory. If the keyboard lags, apps reload when you return to them or switching is difficult, low memory may contribute. Android also keeps useful information in RAM; occupied memory is not automatically a problem. FoniWise does not identify the responsible app or display an exact amount of free RAM here."),
        rr(en, "Salvează lucrul. Dacă telefonul funcționează normal, nu închide aplicații doar pentru a schimba o cifră.\n\n1. Dacă observi încetiniri, închide normal o singură aplicație nefolosită.\n\n2. Dacă problema apare într-o anumită aplicație, consultă Setări aplicații și verifică dacă există o actualizare disponibilă. Nu modifica permisiuni la întâmplare.\n\n3. Dacă problema persistă în mai multe aplicații, salvează lucrul și repornește telefonul. Nu forța oprirea serviciilor esențiale și nu instala aplicații de curățare RAM.", "Save your work. If the phone works normally, do not close apps just to change a number.\n\n1. If you notice slowdowns, close one unused app normally.\n\n2. If the issue occurs in one app, review Apps settings and check whether an update is available. Do not change permissions at random.\n\n3. If the issue persists across apps, save your work and restart the phone. Do not force-stop essential services or install RAM cleaners."), RecommendationAction.APPS_SETTINGS,
        rr(en, "Revino la citirile Android, apasă «Actualizează RAM» și «Folosește citirile în recomandări». Tastatura răspunde mai bine? Aplicațiile se reîncarcă mai rar? Dispariția avertismentului nu garantează un telefon mai rapid.", "Return to Android readings, tap “Refresh RAM” and “Use these readings in recommendations”. Is the keyboard more responsive? Do apps reload less often? Absence of the warning does not guarantee a faster phone."))
    if (storage?.state in listOf(StorageProbeState.MISMATCH, StorageProbeState.ERROR, StorageProbeState.CLEANUP_ERROR))
        add("storage-error", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
            rr(en, "Analiza stocării", "Storage analysis"),
            when (storage?.state) {
                StorageProbeState.MISMATCH -> rr(en, "Conținutul citit nu a corespuns fișierului temporar de test.", "The read content did not match the temporary test file.")
                StorageProbeState.CLEANUP_ERROR -> rr(en, "Gestionarea sau eliminarea fișierului temporar de test nu a reușit.", "Handling or removing the temporary test file failed.")
                else -> rr(en, "Operația cu fișierul temporar nu s-a încheiat cu succes.", "The temporary-file operation did not finish successfully.")
            },
            rr(en, "Testul folosește un fișier temporar în spațiul propriu al aplicației. Rezultatul indică fie o diferență între conținutul scris și citit, fie o operație nereușită, fie o problemă la gestionarea sau eliminarea fișierului. Un singur test nu stabilește cauza și nu dovedește că fotografiile sau documentele tale sunt deteriorate. Prioritatea este protejarea datelor.", "The check uses a temporary file in the app's own storage. The result indicates either a mismatch between written and read content, an unsuccessful operation, or a problem handling or removing the file. One check does not establish the cause or prove that your photos or documents are damaged. The priority is protecting data."),
            rr(en, "Nu încerca să obții un rezultat favorabil prin repetarea testului.\n\n1. Copiază fișierele importante încă accesibile într-un loc separat, de încredere, fără să ștergi originalele.\n\n2. Deschide câteva fișiere din copie și verifică accesul la conturile necesare. Folosește asistentul pentru copii de siguranță.\n\n3. Notează mesajul și dacă problema apare la deschiderea sau salvarea obișnuită. Nu crea fișiere suplimentare doar pentru test.\n\n4. Dacă erorile persistă sau datele devin inaccesibile, solicită service. Nu începe cu resetarea telefonului.", "Do not try to obtain a favorable result by repeating the check.\n\n1. Copy important files that are still accessible to a separate trusted location without deleting originals.\n\n2. Open representative files from the backup and check access to required accounts. Use the backup assistant.\n\n3. Note the message and whether the problem occurs during ordinary opening or saving. Do not create additional files just for testing.\n\n4. If errors persist or data become inaccessible, seek service. Do not start with a factory reset."), RecommendationAction.BACKUP,
            rr(en, "Poți deschide fișierele importante din copia separată? Știi unde a apărut eroarea și dacă reapare în utilizarea normală? Un test ulterior reușit nu garantează integritatea tuturor datelor. Nu provoca alte scrieri.", "Can you open important files from the separate backup? Do you know where the error occurred and whether it returns in ordinary use? A later successful check does not guarantee all data is intact. Do not generate additional writes."))
    if (perf?.state in listOf(PerformanceState.TIME_LIMIT, PerformanceState.ERROR))
        add("performance-limit", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
            rr(en, "Performanță controlată", "Controlled performance"),
            if (perf?.state == PerformanceState.TIME_LIMIT) rr(en, "Sarcina scurtă a atins limita de timp.", "The short task reached its time limit.")
            else rr(en, "Testul scurt nu a oferit măsurători care pot fi folosite pentru comparație.", "The short check did not provide readings usable for comparison."),
            rr(en, "FoniWise măsoară o sarcină scurtă, controlată, nu viteza tuturor aplicațiilor. Dacă sarcina a durat prea mult sau nu a produs o serie validă, Android poate fi ocupat cu alte activități, de exemplu actualizări. Modul în care Android distribuie timpul de lucru poate influența măsurarea. Acest rezultat nu dovedește că telefonul este lent ori defect.", "FoniWise measures a short controlled task, not the speed of every app. If the task took too long or did not produce a valid series, Android may have been busy with other activity, such as updates. How Android allocates processing time may influence the reading. This result does not prove that the phone is slow or faulty."),
            rr(en, "Pornește de la problema pe care o observi în utilizarea zilnică, nu de la un scor.\n\n1. Observă dacă întârzierea există la tastatură, meniuri sau aplicații. Dacă numai paginile web se încarcă greu, verifică și conexiunea.\n\n2. Salvează lucrul, închide normal o aplicație nefolosită dacă este necesar și consultă citirile RAM și spațiul liber.\n\n3. Dacă telefonul este cald, lasă-l să se răcească natural. Nu forța teste repetate; consultă ghidul «Telefonul răspunde lent» dacă problema persistă.", "Start with the problem you notice in daily use, not a score.\n\n1. Notice whether the keyboard, menus or apps lag. If only websites load slowly, check the connection too.\n\n2. Save your work, close one unused app normally if needed, and review RAM readings and free space.\n\n3. If the phone is hot, let it cool naturally. Do not force repeated checks; review the slow-phone guide if the issue persists."), RecommendationAction.PERFORMANCE,
            rr(en, "După o singură modificare încearcă aceeași activitate. Compară numai serii valide, în condiții similare, când telefonul nu este cald și toate protecțiile sunt respectate. Nu compara un test întrerupt cu unul complet.", "After one change retry the same activity. Compare only valid series under similar conditions, when the phone is not hot and all safeguards are met. Do not compare an interrupted check with a completed one."))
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
            rr(en, "Motivul de mai sus explică de ce FoniWise nu folosește măsurarea pentru o concluzie. Testul verifică starea termică raportată de Android și alimentarea pentru a evita solicitarea telefonului în condiții nepotrivite; are nevoie și de trei runde utilizabile. O valoare lipsă, o întrerupere sau o măsurare nevalidă nu arată cât de rapid sau lent este telefonul.", "The reason above explains why FoniWise does not use this reading for a conclusion. The check reviews Android-reported thermal status and power to avoid stressing the phone under unsuitable conditions; it also needs three usable rounds. A missing value, interruption or invalid reading does not show how fast or slow the phone is."),
            rr(en, "Urmează doar pașii corespunzători motivului afișat. Repetarea testului este opțională.\n\n1. Dacă bateria este sub 20% sau încărcătorul este conectat, așteaptă până când ai cel puțin 20% și poți deconecta încărcătorul în siguranță.\n\n2. Dacă telefonul este cald, lasă-l să se răcească natural. Dacă Android nu raportează informația de temperatură sau alimentare necesară, acceptă limita dispozitivului. Nu ocoli protecțiile și nu provoca încălzirea.\n\n3. Dacă testul a fost întrerupt sau rundele nu au fost utilizabile, poți continua utilizarea obișnuită fără să repeți testul.", "Follow only the steps relevant to the displayed reason. Repeating the check is optional.\n\n1. If the battery is below 20% or a charger is connected, wait until you have at least 20% and can safely unplug it.\n\n2. If the phone is hot, let it cool naturally. If Android does not report the required thermal or power information, accept the device limitation. Do not bypass safeguards or deliberately heat the phone.\n\n3. If the check was interrupted or rounds were unusable, you can continue normal use without repeating it."), RecommendationAction.TESTS,
            rr(en, "Dacă îți este util, încearcă o singură dată când toate condițiile sunt îndeplinite și înregistrează rezultatul nou. Dacă motivul rămâne, nu interpreta lipsa unui rezultat drept defecțiune.", "If useful, try once when all conditions are met and record the new result. If the reason persists, do not interpret a missing result as a fault."))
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
            rr(en, "FoniWise încearcă o operație scurtă cu un fișier temporar, nu verifică toate datele telefonului. Motivul poate fi o protecție neîndeplinită, o întrerupere, o altă încercare în curs sau durate inutilizabile. Nu avem o măsurare validă și nu putem stabili viteza generală, starea memoriei interne sau cauza unei eventuale încetiniri.", "FoniWise attempts a short operation with a temporary file; it does not check all phone data. The reason may be an unmet safeguard, interruption, another attempt in progress or unusable timings. We have no valid measurement and cannot establish overall speed, internal storage health or the cause of any slowdown."),
            rr(en, "Urmează doar pașii corespunzători motivului afișat. Nu este necesar să forțezi un test.\n\n1. Dacă bateria este sub 20% sau încărcătorul este conectat, nu porni testul până când ai cel puțin 20% și telefonul este deconectat. Dacă este cald, lasă-l să se răcească natural.\n\n2. Dacă spațiul liber nu a putut fi verificat, consultă citirile Android. Nu șterge date pentru a forța testul; verifică întâi copiile dacă vrei să eliberezi spațiu.\n\n3. Dacă există o altă încercare, las-o să se încheie. Dacă informațiile de protecție lipsesc, acceptă limita dispozitivului. Nu ocoli protecțiile și nu repeta scrieri insistente.\n\n4. Dacă ai probleme reale la salvare, consultă ghidul «Apar erori la salvarea fișierelor» și protejează datele.", "Follow only the steps relevant to the displayed reason. You do not need to force a check.\n\n1. If battery is below 20% or a charger is connected, do not start until you have at least 20% and the phone is unplugged. If hot, let it cool naturally.\n\n2. If free space could not be verified, review Android readings. Do not delete data to force the check; review backups first if you want to free space.\n\n3. If another attempt is running, let it finish. If safeguard information is missing, accept the device limitation. Do not bypass safeguards or repeatedly write data.\n\n4. If you have actual saving problems, review the file-saving errors guide and protect your data."), RecommendationAction.PERFORMANCE,
            rr(en, "Pentru spațiu liber, apasă «Actualizează stocarea», apoi «Folosește citirile în recomandări». Nu este necesar să repeți testul de scriere pentru a confirma spațiul eliberat. Dacă telefonul funcționează normal, poți lăsa testul nefinalizat.", "For free space, tap “Refresh storage”, then “Use these readings in recommendations”. Repeating the write check is not required to confirm freed space. If the phone works normally, you can leave the check incomplete."))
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
        val explanation = when (item.id) {
            "wifi-portal" -> rr(en, "Telefonul este conectat local, dar Android a detectat o pagină de autentificare (portal captiv). De exemplu, o rețea de vizitatori poate cere acceptarea condițiilor. Aceasta nu înseamnă că routerul sau telefonul este defect.", "The phone is connected locally, but Android detected a sign-in page (captive portal). For example, a guest network may require accepting terms. This does not mean the router or phone is faulty.") to rr(en, "1. Confirmă că rețeaua este cea dorită și cunoscută.\n\n2. Consultă instrucțiunile administratorului; verifică pagina înainte de a introduce informații.\n\n3. Dacă nu o recunoști, alege o conexiune de încredere. Nu ignora avertismentele și nu folosi pagina pentru parole sensibile.", "1. Confirm the network is known and intended.\n\n2. Review administrator instructions; verify the page before entering information.\n\n3. If you do not recognize it, choose a trusted connection. Do not ignore warnings or use the page for sensitive passwords.")
            "wifi" -> rr(en, "dBm descrie puterea semnalului: o valoare mai puțin negativă înseamnă semnal mai puternic. De exemplu, −50 dBm este mai puternic decât −75 dBm. Pragul de −67 dBm este orientativ. Un eșantion fără validare sau fără aceeași rețea nu măsoară durata întreruperii. Distanța, pereții, aglomerarea, routerul sau furnizorul pot contribui. FoniWise nu măsoară aici viteza internetului sau pierderea pachetelor.", "dBm describes signal strength: a less negative value means a stronger signal. For example, −50 dBm is stronger than −75 dBm. The −67 dBm boundary is indicative. A sample without validation or the same network does not measure outage duration. Distance, walls, congestion, the router or provider may contribute. This does not measure internet speed or packet loss.") to rr(en, "1. Încearcă aceeași activitate lângă router și în locul problematic, pe aceeași rețea.\n\n2. În Analizor Wi-Fi compară citirile proaspete și seria de stabilitate, dacă dorești.\n\n3. Compară cu alt dispozitiv pe aceeași rețea; dacă problema este comună, discută cu administratorul sau furnizorul.\n\n4. Nu schimba mai multe setări simultan și nu reseta echipamentul ca prim pas.", "1. Try the same activity near the router and at the problem location on the same network.\n\n2. In the Wi-Fi analyzer compare fresh readings and the stability series if desired.\n\n3. Compare with another device on the same network; if the issue is shared, consult the administrator or provider.\n\n4. Do not change multiple settings at once or reset equipment as a first step.")
            "wifi-limited" -> rr(en, "Starea disponibilă nu oferă toate informațiile despre legătura Wi-Fi. Telefonul poate folosi intenționat date mobile sau Android poate omite semnalul, chiar dacă internetul funcționează. Nu se poate stabili viteza sau o defecțiune din date lipsă.", "The available status does not provide all information about the Wi-Fi link. The phone may intentionally use mobile data or Android may omit signal strength even when internet works. Missing data cannot establish speed or a fault.") to rr(en, "1. Verifică rețeaua selectată numai dacă dorești Wi-Fi.\n\n2. Dacă folosești intenționat alt transport și funcționează, nu modifica nimic.\n\n3. Dacă ai dificultăți, deschide Analizor Wi-Fi și repetă o citire când conexiunea dorită este activă.", "1. Review the selected network only if you want Wi-Fi.\n\n2. If you intentionally use another transport and it works, change nothing.\n\n3. If you have difficulty, open the Wi-Fi analyzer and repeat a reading when the intended connection is active.")
            "mobile-compare" -> rr(en, "RSRP este puterea semnalului de referință LTE/5G. Diferența în dB este B minus A: pozitiv înseamnă semnal mai puternic la B, negativ la A, zero aceeași valoare în citiri. Nu este diferență procentuală de viteză. Două citiri comparabile nu confirmă aceeași celulă sau același SIM și nu certifică acoperirea.", "RSRP is LTE/5G reference signal power. The difference in dB is B minus A: positive means stronger at B, negative at A, zero the same reading. It is not a percentage speed difference. Comparable readings do not confirm the same cell or SIM or certify coverage.") to rr(en, "1. Dacă ai o problemă, încearcă punctul cu semnal mai puternic, dacă există, într-un loc sigur.\n\n2. Păstrează configurația și încearcă aceeași activitate obișnuită, dacă planul permite.\n\n3. Compară experiența reală; un semnal mai bun nu garantează internet mai rapid.", "1. If there is a problem, try the stronger-signal point, if any, in a safe place.\n\n2. Keep configuration unchanged and try the same ordinary activity if your plan permits.\n\n3. Compare actual experience; stronger signal does not guarantee faster internet.")
            "mobile-no-registration" -> rr(en, "Android nu a furnizat o celulă înregistrată pentru analiza radio. Poate fi o limită de acoperire, a stării radioului sau a accesului la informație. Acest rezultat nu dovedește că SIM-ul, telefonul sau operatorul are o defecțiune.", "Android did not supply a registered cell for radio analysis. Coverage, radio state or information access may be limiting. This result does not prove a SIM, phone or carrier fault.") to rr(en, "1. Dacă serviciul funcționează normal, nu trebuie să schimbi nimic pentru acest mesaj.\n\n2. Dacă nu ai serviciu mobil, verifică modul avion, SIM-ul ales și acoperirea operatorului.\n\n3. Într-un loc sigur, verifică din nou utilizarea obișnuită; nu reseta setările rețelei doar pe baza citirii.", "1. If service works normally, change nothing just for this message.\n\n2. If there is no mobile service, review airplane mode, selected SIM and carrier coverage.\n\n3. In a safe place, check ordinary use again; do not reset network settings solely because of this reading.")
            "mobile-compare-limited" -> rr(en, "Pentru diferența RSRP sunt necesare două citiri utilizabile, distincte, din aceeași tehnologie. Un punct poate lipsi, citirea poate fi veche sau repetată, iar LTE și 5G nu trebuie amestecate în această comparație. Aplicația nu inventează o diferență când datele nu permit calculul.", "An RSRP difference requires two usable, distinct readings of the same technology. A point may be missing, a reading stale or repeated, and LTE and 5G must not be mixed in this comparison. The app does not invent a difference when data do not support it.") to rr(en, "1. Compară doar dacă te interesează două locuri.\n\n2. Staționar și în siguranță, citește din nou la fiecare punct și salvează numai o citire proaspătă.\n\n3. Păstrează configurația; dacă valorile rămân indisponibile, nu forța actualizarea modemului sau schimbarea tehnologiei.", "1. Compare only if you are interested in two locations.\n\n2. While safely stationary, read again at each point and save only a fresh reading.\n\n3. Keep configuration unchanged; if readings remain unavailable, do not force modem refresh or a technology change.")
            "mobile-limited" -> rr(en, "Analizorul folosește citirile LTE/5G expuse de Android. Radioul, localizarea, suportul tehnologic ori memoria cache pot limita accesul la valori recente. Lipsa unei citiri nu este echivalentă cu semnal zero sau defect de SIM, telefon ori operator.", "The analyzer uses LTE/5G readings exposed by Android. Radio, location, technology support or caching may limit access to fresh values. A missing reading is not equivalent to zero signal or a SIM, phone or carrier fault.") to rr(en, "1. Dacă serviciul funcționează, nu modifica nimic doar pentru acest mesaj.\n\n2. Dacă ai probleme, consultă serviciul mobil și acoperirea operatorului.\n\n3. Alege dacă repeți citirea; accesul precis este necesar pentru acest analizor, dar nu trebuie acordat doar pentru a elimina mesajul.", "1. If service works, change nothing just for this message.\n\n2. If there is a problem, review mobile service and carrier coverage.\n\n3. Decide whether to repeat the reading; precise access is needed for this analyzer, but need not be granted just to remove the message.")
            "mobile-series-limited" -> rr(en, "Numărul indică pozițiile din serie cu citiri utilizabile. O valoare veche, repetată sau ambiguă nu este un eșantion nou. Golurile pot proveni din modul în care Android furnizează informația și nu măsoară întreruperi de internet sau pierderi de semnal.", "The count indicates series positions with usable readings. A stale, repeated or ambiguous value is not a new sample. Gaps may reflect how Android provides information and do not measure internet outages or signal loss.") to rr(en, "1. Dacă dorești, repetă seria staționar, în condiții similare și sigure.\n\n2. Compară numai valorile utilizabile, nu transforma golurile în zero.\n\n3. Dacă citirile rămân limitate, observă funcționarea reală; nu forța rețeaua pentru a completa graficul.", "1. If desired, repeat the series while stationary in similar, safe conditions.\n\n2. Compare only usable readings; do not turn gaps into zero.\n\n3. If readings remain limited, observe actual use; do not force the network to fill the chart.")
            "gps-timeout" -> rr(en, "În cele 60 de secunde ale testului nu s-a primit o poziție nouă acceptată. Clădirile, vizibilitatea cerului și condițiile de recepție pot întârzia rezultatul. Aceasta nu dovedește că receptorul GPS este defect și nu măsoară eroarea reală de poziție.", "Within the check's 60 seconds no accepted fresh fix was received. Buildings, sky visibility and reception conditions may delay the result. This does not prove a faulty GPS receiver or measure actual position error.") to rr(en, "1. Dacă navigația funcționează normal, nu este necesară o modificare doar pentru acest rezultat.\n\n2. Dacă ai o problemă, verifică localizarea și accesul aplicației necesare.\n\n3. Dacă alegi să repeți testul, stai în aer liber, într-un loc sigur, cu cerul vizibil. Nu folosi telefonul în mers.", "1. If navigation works normally, no change is needed solely because of this result.\n\n2. If there is a problem, review location and the needed app's access.\n\n3. If you choose to repeat the check, remain outdoors in a safe place with a clear sky. Do not use the phone while moving.")
            "gps-limited" -> rr(en, "Starea înregistrată explică de ce testul nu a confirmat o poziție nouă reală: de exemplu, localizare oprită, acces aproximativ, întrerupere ori date neutilizabile. Nu dovedește o defecțiune sau urmărirea. Precizia afișată, când există, este estimată de Android.", "The recorded state explains why the check did not confirm a real fresh fix: for example location off, approximate access, interruption or unusable data. It does not prove a fault or tracking. Displayed accuracy, when available, is Android's estimate.") to rr(en, "1. Dacă nu ai nevoie de navigație, nu este necesar să activezi localizarea pentru test.\n\n2. Dacă ai nevoie, consultă setările și permisiunea aplicației folosite; alege accesul precis numai când este necesar.\n\n3. Repetă opțional staționar, în condiții sigure; dacă accesul rămâne indisponibil, păstrează rezultatul neconcludent.", "1. If navigation is not needed, you need not enable location for this check.\n\n2. If needed, review settings and the app's permission; choose precise access only when necessary.\n\n3. Optionally repeat while stationary under safe conditions; if access remains unavailable, keep the result inconclusive.")
            "bluetooth" -> rr(en, "Rezultatul reflectă observația audio înregistrată sau o stare nereușită a verificării, nu o confirmare automată a defectului. Accesoriul, profilul audio, ieșirea selectată, încărcarea și compatibilitatea pot contribui.", "The result reflects a recorded audio observation or unsuccessful check state, not automatic confirmation of a fault. Accessory, audio profile, selected output, charge and compatibility may contribute.") to rr(en, "1. Verifică alimentarea și conexiunea accesoriului; poate fi conectat la alt dispozitiv.\n\n2. Alege ieșirea audio potrivită și redă sunet obișnuit la volum confortabil.\n\n3. Dacă repeți testul, citește profilul și selectează observația care descrie ce ai auzit. Compară cu un accesoriu cunoscut dacă este posibil; nu reseta toate conexiunile.", "1. Check accessory power and connection; it may be connected to another device.\n\n2. Select the intended audio output and play ordinary audio at comfortable volume.\n\n3. If repeating the check, read the profile and select the observation describing what you heard. Compare with a known accessory if possible; do not reset all connections.")
            "bluetooth-limited" -> rr(en, "Verificarea privește profilurile audio accesibile Android și observația ta. Un accesoriu non-audio sau un profil LE Audio neacoperit poate funcționa fără profilul raportat. O observație incertă, lipsa unui profil sau Bluetooth oprit nu confirmă o defecțiune.", "The check concerns audio profiles accessible to Android and your observation. A non-audio accessory or uncovered LE Audio profile may work without the reported profile. An uncertain observation, missing profile or Bluetooth being off does not establish a fault.") to rr(en, "1. Dacă nu folosești Bluetooth, nu trebuie să îl activezi.\n\n2. Pentru o problemă audio, verifică accesoriul, conexiunea și ieșirea selectată.\n\n3. Dacă alegi să repeți, ascultă la volum confortabil și înregistrează observația reală, inclusiv «Nu sunt sigur» dacă este cazul.", "1. If you do not use Bluetooth, you need not enable it.\n\n2. For an audio issue, review the accessory, connection and selected output.\n\n3. If you choose to repeat, listen at comfortable volume and record your actual observation, including 'Not sure' if applicable.")
            else -> item.meaning to item.advice
        }
        items[i] = item.copy(meaning = explanation.first, advice = explanation.second,
            action = item.action ?: RecommendationAction.TESTS, verification = verification)
    }
    val touch = e(0)
    if (touch != null && (touch.count in 1..47 || (touch.touchTrace?.gaps ?: 0) > 0)) add("touch", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Ecran tactil", "Touchscreen"),
        rr(en, "Zone detectate: ", "Detected areas: ") + touch.count + "/48. " + (touch.touchTrace?.let { rr(en, "Posibile pauze în traseul glisării: ", "Possible pauses in the drag trace: ") + it.gaps + "." } ?: ""),
        rr(en, "Cele 48 de zone reprezintă grila de verificare FoniWise, nu 48 de pixeli sau componente fizice. O zonă neacoperită poate însemna că degetul nu a trecut pe acolo; marcajele arată posibile pauze în traseul detectat. Folia, umezeala, gesturile de sistem sau mișcarea degetului pot influența testul. Numerele nu confirmă o defecțiune.", "The 48 areas are FoniWise's check grid, not 48 pixels or physical components. An untouched area may mean your finger did not pass over it; markers indicate possible pauses in the detected trace. A protector, moisture, system gestures or finger movement may influence the check. These numbers do not confirm a fault."),
        rr(en, "Verifică dacă observi aceeași dificultate în folosirea obișnuită.\n\n1. Cu mâinile uscate, curăță delicat ecranul conform instrucțiunilor producătorului; nu folosi obiecte ascuțite.\n\n2. Verifică dacă folia este deteriorată sau desprinsă, fără să o îndepărtezi forțat.\n\n3. Încearcă tastatura ori derularea în zona care pare să nu răspundă. Dacă aceeași zonă nu răspunde repetat în mai multe aplicații, solicită service.", "Check whether you notice the same difficulty in ordinary use.\n\n1. With dry hands, gently clean the screen according to manufacturer instructions; do not use sharp objects.\n\n2. Check whether the protector is damaged or lifting, without forcing it off.\n\n3. Try the keyboard or scrolling in the area that seems unresponsive. If the same area repeatedly fails across apps, seek service."), RecommendationAction.TOUCH_CHECK,
        rr(en, "Poți reverifica prin glisare normală în aceleași zone, fără apăsare excesivă. Compară zona care nu răspunde, nu doar totalul; înregistrează noul rezultat. Un traseu complet nu garantează orice atingere în orice condiții.", "You can recheck with a normal drag over the same areas, without excessive pressure. Compare the unresponsive area, not just the total; record the new result. A complete trace does not guarantee every touch in every condition."))
    val display = e(1)
    if (display != null && phoneCheckStatus(1, display) == PhoneCheckStatus.REVIEW) add("display", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Afișaj", "Display"), rr(en, "Ai înregistrat o posibilă anomalie vizuală.", "You recorded a possible visual anomaly."),
        rr(en, "Ai semnalat manual ceva neobișnuit pe ecran, de exemplu un punct, o pată sau o linie. FoniWise afișează culori pentru a te ajuta să observi ecranul, dar nu fotografiază și nu măsoară fiecare pixel. Semnul poate depinde de conținut, de suprafața ecranului sau de afișaj; observația nu stabilește cauza.", "You manually reported something unusual on the screen, such as a dot, patch or line. FoniWise displays colors to help you observe the screen, but does not photograph or measure each pixel. The mark may depend on content, the screen surface or the display; the observation does not establish the cause."),
        rr(en, "Compară semnul în condiții normale, fără să apeși pe ecran.\n\n1. Curăță delicat ecranul conform instrucțiunilor producătorului.\n\n2. Verifică dacă semnul apare în meniuri și alte aplicații, în același loc.\n\n3. Reverifică aceleași culori la luminozitate confortabilă. Nu încerca să repari pixelii prin apăsare.\n\n4. Dacă semnul persistă sau împiedică folosirea telefonului, solicită o evaluare de service.", "Compare the mark under normal conditions, without pressing on the screen.\n\n1. Gently clean the screen according to manufacturer instructions.\n\n2. Check whether the mark appears in menus and other apps, in the same place.\n\n3. Recheck the same colors at comfortable brightness. Do not try to repair pixels by pressing them.\n\n4. If the mark persists or interferes with phone use, seek professional assessment."), RecommendationAction.DISPLAY_CHECK,
        rr(en, "Este semnul vizibil în același loc, pe aceleași culori și în alte aplicații? Notează ce observi și înregistrează noul rezultat dacă repeți testul. Observația manuală nu confirmă tipul defecțiunii.", "Is the mark visible in the same place, on the same colors and in other apps? Note what you see and record the new result if you repeat the check. Manual observation does not confirm the type of fault."))
    val sensors = e(4)?.takeIf { it.attempted }
    if (sensors != null && sensors.available > 0 && sensors.count < sensors.available) add("sensors", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Senzori", "Sensors"), rr(en, "Reacții observate: ", "Observed responses: ") + sensors.count + "/" + sensors.available,
        rr(en, "Numerele arată câți dintre senzorii disponibili în test au avut o reacție observată, nu câți sunt buni sau defecți. Senzorii ajută telefonul să reacționeze la mișcare, poziție, lumină sau apropiere, în funcție de componente. Un senzor poate avea nevoie de mișcarea potrivită sau de schimbarea condițiilor. FoniWise nu certifică precizia ori calibrarea acestora.", "The numbers show how many sensors available in the check produced an observed response, not how many are good or faulty. Sensors help the phone respond to movement, position, light or proximity, depending on its components. A sensor may need suitable movement or a change in conditions. FoniWise does not certify their accuracy or calibration."),
        rr(en, "Identifică întâi funcția care îți creează dificultăți.\n\n1. Observă dacă rotirea automată sau stingerea ecranului în apel funcționează, dacă telefonul oferă funcția respectivă.\n\n2. Verifică setarea funcției și dacă husa sau folia acoperă zona senzorilor.\n\n3. Urmează instrucțiunile fiecărui senzor disponibil, în condiții obișnuite. Nu scutura telefonul, nu utiliza magneți puternici și nu forța reacția.", "First identify the feature causing difficulty.\n\n1. Notice whether auto-rotation or screen blanking during a call works, if the phone offers that feature.\n\n2. Review the feature setting and whether the case or protector covers the sensor area.\n\n3. Follow each available sensor's instructions under normal conditions. Do not shake the phone, use strong magnets or force a response."), RecommendationAction.SENSORS_CHECK,
        rr(en, "Compară reacția aceluiași senzor în condiții similare și dacă funcția din utilizarea zilnică răspunde normal. Înregistrează noul rezultat dacă repeți testul. Dacă aceeași funcție nu răspunde repetat, solicită service; lipsa unei reacții nu dovedește singură o defecțiune.", "Compare the same sensor's response in similar conditions and whether its everyday feature works normally. Record the new result if you repeat the check. If the same feature repeatedly fails, seek service; lack of a response alone does not prove a fault."))
    val multi = e(5)
    if (multi?.count == 1) add("multitouch", RecommendationCategory.PERFORMANCE, RecommendationPriority.LIMITED,
        "Multitouch", rr(en, "A fost observată o singură atingere simultană.", "One simultaneous touch was observed."),
        rr(en, "Multitouch înseamnă detectarea mai multor atingeri simultane, de exemplu când mărești o fotografie cu două degete. În încercarea înregistrată s-a observat o singură atingere simultană; aceasta nu stabilește limita reală a ecranului. Aplicația, gesturile Android și modul de atingere pot influența rezultatul.", "Multitouch means detecting multiple touches at once, for example when zooming a photo with two fingers. The recorded attempt observed one simultaneous touch; this does not establish the screen's true limit. The app, Android gestures and the way you touch the screen may influence the result."),
        rr(en, "Nu apăsa mai tare pe ecran pentru a crește numărul de atingeri.\n\n1. Într-o aplicație care acceptă mărirea imaginilor, încearcă gestul obișnuit cu două degete.\n\n2. Dacă nu funcționează, verifică dacă aplicația acceptă gestul sau dacă Android îl interceptează. Nu dezactiva serviciile de accesibilitate necesare.\n\n3. Dacă dorești, deschide Multitouch și așază două degete simultan în zona de test, fără presiune excesivă.", "Do not press harder to increase the touch count.\n\n1. In an app that supports image zooming, try the usual two-finger gesture.\n\n2. If it does not work, check whether the app supports the gesture or Android intercepts it. Do not disable accessibility services you need.\n\n3. If you wish, open multitouch and place two fingers in the check area at the same time without excessive pressure."), RecommendationAction.MULTITOUCH_CHECK,
        rr(en, "Observă dacă ambele atingeri sunt detectate simultan și dacă mărirea funcționează în aplicațiile care o acceptă. Înregistrează rezultatul nou. Dacă problema persistă în mai multe aplicații, poți solicita service; numărul observat nu este limita garantată a ecranului.", "Notice whether both touches are detected together and zoom works in apps that support it. Record the new result. If the issue persists across apps, seek service; the observed count is not the screen's guaranteed limit."))
    val mic = e(11)?.takeIf { it.attempted && !it.permissionDenied && !it.mediaError }
    val audio = mic?.audioSummary
    if (audio != null && audio.samples > 0 && audio.fullScaleSamples in 1..audio.samples) add("mic-clipping", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Microfon", "Microphone"), rr(en, "Valori audio ajunse la limita înregistrării: ", "Audio values reaching the recording limit: ") + audio.fullScaleSamples + "/" + audio.samples,
        rr(en, "Numerele arată câte valori din captura audio au ajuns la limita numerică a înregistrării. Când semnalul atinge această limită, unele detalii se pot pierde, iar vocea poate suna aspru sau distorsionat. Distanța, mediul și procesarea audio pot contribui. Nu cunoaștem sensibilitatea calibrată a microfonului sau cauza exactă; nu măsurăm intensitatea sonoră în decibeli fizici.", "The numbers show how many values in the audio capture reached its numerical recording limit. When the signal reaches this limit, some detail may be lost and speech may sound harsh or distorted. Distance, surroundings and audio processing may contribute. The microphone's calibrated sensitivity and exact cause are unknown; this is not a measurement of physical sound level in decibels."),
        rr(en, "Nu provoca sunete puternice pentru test.\n\n1. Vorbește normal, la o distanță confortabilă, într-un loc liniștit.\n\n2. Verifică dacă husa sau degetele acoperă microfonul. Nu introduce obiecte în orificii.\n\n3. Dacă dorești să repeți verificarea, acordă explicit permisiunea necesară, efectuează o captură locală scurtă cu voce normală și ascultă redarea la volum confortabil.", "Do not generate loud sounds for testing.\n\n1. Speak normally at a comfortable distance in a quiet place.\n\n2. Check whether the case or fingers cover the microphone. Do not insert objects into openings.\n\n3. If you choose to repeat the check, explicitly grant the required permission, make a short local recording with normal speech and listen at comfortable volume."), RecommendationAction.MIC_CHECK,
        rr(en, "Compară vocea la aceeași distanță și în același mediu. Auzi vocea clar? Mai apare distorsiunea? Dacă repeți testul, ascultă până la final și înregistrează observația și rezultatul, nu sunetul. Dacă problema persistă în mai multe aplicații, solicită service.", "Compare speech at the same distance and in the same surroundings. Is speech clear? Does distortion persist? If you repeat the check, listen to the end and record the observation and result, not audio. If the issue persists across apps, seek service."))
    else if (mic != null && microphoneCheckStatus(mic) == PhoneCheckStatus.REVIEW) add("mic-review", RecommendationCategory.PERFORMANCE, RecommendationPriority.REVIEW,
        rr(en, "Microfon", "Microphone"), rr(en, "Ai înregistrat o posibilă problemă audio.", "A possible audio issue was recorded."),
        rr(en, "Rezultatul reflectă observația audio înregistrată de tine, nu confirmarea automată a unei defecțiuni. Dacă vocea este slabă, neclară sau nu se aude, accesoriile, ieșirea audio selectată, permisiunile și mediul pot influența experiența. O problemă la redare nu dovedește că microfonul este cauza.", "The result reflects your recorded audio observation, not automatic confirmation of a fault. If speech is quiet, unclear or inaudible, accessories, selected output, permissions and surroundings may affect the experience. A playback problem does not prove the microphone is the cause."),
        rr(en, "Începe cu verificări simple, fără să resetezi conexiunile sau să modifici setări la întâmplare.\n\n1. Verifică accesoriile audio conectate și dacă folosești microfonul și ieșirea dorite.\n\n2. Consultă accesul Android la microfon și comutatorul de confidențialitate, dacă există. Acordă acces numai unei aplicații de încredere când ai nevoie de funcție, nu doar pentru a elimina un avertisment.\n\n3. Verifică dacă husa acoperă microfonul, fără să introduci obiecte în orificii.\n\n4. Dacă dorești, repetă captura locală cu acord explicit și voce normală; ascultă până la final la volum confortabil. Dacă problema persistă în aplicații diferite, solicită service.", "Start with simple checks without resetting connections or changing settings at random.\n\n1. Check connected audio accessories and whether you use the intended microphone and output.\n\n2. Review Android microphone access and privacy toggle if present. Grant access only to a trusted app when you need the feature, not just to remove a warning.\n\n3. Check whether the case covers the microphone without inserting objects into openings.\n\n4. If you wish, repeat the local recording with explicit consent and normal speech; listen to the end at comfortable volume. If the issue persists across apps, seek service."), RecommendationAction.MIC_CHECK,
        rr(en, "Poți auzi vocea clar în aceleași condiții? Ai ascultat redarea completă și ai ales observația care descrie ce ai auzit? Înregistrează noul rezultat, nu sunetul. Nu interpreta o captură neascultată drept confirmare.", "Can you hear speech clearly under the same conditions? Did you listen to complete playback and choose the observation describing what you heard? Record the new result, not audio. Do not treat an unreviewed recording as confirmation."))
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
internal enum class RecommendationPathIcon { MEMORY, STORAGE, TEMPERATURE, APPS, NETWORK, FILES, ACCESS, DISPLAY, BATTERY, CHARGING }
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
        rr(en, "Telefonul se descarcă repede", "The phone discharges quickly"), rr(en, "Dacă bateria scade mai repede decât te aștepți, compară mai întâi cu modul în care folosești telefonul. Nivelul rămas este diferit de consumul pe moment și de uzura bateriei. O singură valoare de curent nu prezice durata de folosire într-o zi.", "If the battery drains faster than expected, first consider how you use the phone. Remaining charge differs from instantaneous consumption and battery wear. One current reading cannot predict daily battery life."), rr(en, "Începe cu o singură modificare, nu cu oprirea tuturor funcțiilor.", "Start with one change, not by turning off every feature."), rr(en, "Compară consumul în asistent numai dacă măsurările sunt valide și condițiile sunt comparabile. În plus, urmărește nivelul bateriei în timpul unei activități obișnuite similare. Nu extrapola direct un procent din test la ore de autonomie.", "Compare consumption in the assistant only when readings are valid and conditions comparable. Also notice battery level during similar ordinary activity. Do not directly extrapolate a test percentage into hours of battery life."), RecommendationAction.AUTONOMY,
        RecommendationPathDetail(
            explanationTitle = rr(en, "De ce se descarcă repede bateria?", "Why does the battery drain quickly?"),
            causes = listOf(
                RecommendationPathEntry(rr(en, "Ecranul și luminozitatea", "Display and brightness"), rr(en, "Ecranul aprins mult timp, mai ales la luminozitate ridicată, poate crește consumul.", "Keeping the display on for long periods, especially at high brightness, may increase consumption."), RecommendationPathIcon.DISPLAY),
                RecommendationPathEntry(rr(en, "Aplicații și activitate", "Apps and activity"), rr(en, "Jocurile, filmările, navigația și unele aplicații active în fundal folosesc energie. Actualizările pot crește temporar consumul.", "Gaming, recording, navigation and some background apps use energy. Updates may temporarily increase consumption."), RecommendationPathIcon.APPS),
                RecommendationPathEntry(rr(en, "Conexiunea la rețea", "Network connection"), rr(en, "În zonele cu semnal slab telefonul poate consuma mai mult încercând să păstreze conexiunea.", "In weak-signal areas the phone may use more energy maintaining connectivity."), RecommendationPathIcon.NETWORK),
                RecommendationPathEntry(rr(en, "Temperatura și vechimea bateriei", "Temperature and battery age"), rr(en, "Temperatura și îmbătrânirea bateriei pot influența durata de utilizare. FoniWise nu măsoară aici capacitatea reală sau uzura.", "Temperature and battery aging may affect battery life. FoniWise does not measure actual capacity or wear here."), RecommendationPathIcon.TEMPERATURE)
            ),
            steps = listOf(
                RecommendationPathEntry(rr(en, "Observă ce consumă energia", "Notice what uses energy"), rr(en, "Consultă setările bateriei și vezi ce aplicații sunt listate, dacă telefonul afișează aceste date. Compară cu activitatea ta; lista nu dovedește o problemă.", "Review battery settings and the listed apps if your phone displays them. Compare with your use; the list does not prove a problem.")),
                RecommendationPathEntry(rr(en, "Alege o modificare utilă", "Choose one useful change"), rr(en, "Încearcă luminozitate confortabilă, timp mai scurt de stingere a ecranului sau economisirea energiei. Nu restricționa apelurile, alarmele sau aplicațiile de securitate.", "Try comfortable brightness, a shorter screen timeout or battery saver. Do not restrict calls, alarms or security apps.")),
                RecommendationPathEntry(rr(en, "Măsoară înainte și după", "Measure before and after"), rr(en, "Când telefonul nu este cald, folosește asistentul fără încărcător, păstrând aceeași activitate. Schimbă doar setarea aleasă între măsurări.", "When the phone is not hot, use the assistant unplugged with the same activity. Change only your chosen setting between readings.")),
                RecommendationPathEntry(rr(en, "Păstrează ce te ajută", "Keep what helps"), rr(en, "Dacă o modificare afectează funcțiile necesare, revino la setarea anterioară.", "If a change affects needed features, restore the previous setting."))
            ),
            verificationTitle = rr(en, "Cum verifici dacă bateria se descarcă mai lent?", "How do you check if the battery drains more slowly?"),
            checks = listOf(rr(en, "Consumul măsurat a scăzut în condiții similare?", "Did measured consumption fall under similar conditions?"),
                rr(en, "Telefonul funcționează confortabil?", "Is the phone still comfortable to use?"),
                rr(en, "Apelurile, alarmele și funcțiile necesare merg normal?", "Do calls, alarms and needed features still work?")),
            warning = rr(en, "Nu instala aplicații care promit recuperarea capacității bateriei. Dacă autonomia scade brusc, apar opriri neașteptate sau încălzire neobișnuită, solicită evaluare de service.", "Do not install apps promising to restore battery capacity. If battery life drops suddenly, unexpected shutdowns occur or unusual heating appears, seek professional assessment."),
            actionLabel = rr(en, "Deschide Asistentul pentru autonomie", "Open the battery life assistant")
        )),
    RecommendationPracticalPath(
        rr(en, "Încărcarea pare lentă sau se întrerupe", "Charging seems slow or interrupted"), rr(en, "Dacă telefonul este conectat, dar nivelul bateriei crește greu, cauza poate fi consumul telefonului, protecția bateriei sau accesoriile. Puterea nominală a adaptorului nu este aceeași cu puterea netă măsurată la baterie.", "If the phone is plugged in but the battery level rises slowly, consumption, battery protection or accessories may contribute. Rated adapter power is not the same as measured net battery power."), rr(en, "Începe cu verificări simple, fără să forțezi conectorul sau protecțiile.", "Start with simple checks without forcing the connector or bypassing protections."), rr(en, "În lista verificărilor alege Baterie și încărcare; verifică starea și, dacă este sigur, o serie cu sursa neschimbată și activitate similară. Compară nivelul bateriei în timp și înregistrează noul rezultat. Nu estima timpul de încărcare dintr-o singură citire.", "In the checks list choose Battery and charging; review status and, if safe, a series with unchanged power and similar activity. Compare battery level over time and record the new result. Do not estimate charging time from one reading."), RecommendationAction.TESTS,
        RecommendationPathDetail(
            explanationTitle = rr(en, "De ce se încarcă greu sau se oprește încărcarea?", "Why is charging slow or interrupted?"),
            causes = listOf(
                RecommendationPathEntry(rr(en, "Temperatura", "Temperature"), rr(en, "Încărcarea poate încetini sau se poate opri când telefonul este cald, pentru protecție.", "Charging may slow or pause when the phone is hot, for protection."), RecommendationPathIcon.TEMPERATURE),
                RecommendationPathEntry(rr(en, "Limita și nivelul bateriei", "Charging limit and level"), rr(en, "Unele telefoane limitează încărcarea la o valoare aleasă sau încetinesc aproape de încărcarea completă.", "Some phones limit charging to a chosen level or slow down near full charge."), RecommendationPathIcon.BATTERY),
                RecommendationPathEntry(rr(en, "Cablul, adaptorul și portul", "Cable, adapter and port"), rr(en, "Accesoriile incompatibile sau deteriorate și conectarea instabilă pot influența încărcarea.", "Incompatible or damaged accessories and an unstable connection may affect charging."), RecommendationPathIcon.CHARGING),
                RecommendationPathEntry(rr(en, "Consumul în timpul încărcării", "Consumption while charging"), rr(en, "Jocurile sau filmarea pot folosi o parte din energia furnizată. Curentul net la baterie nu măsoară direct puterea adaptorului.", "Gaming or recording may use some supplied energy. Net battery current does not directly measure adapter power."), RecommendationPathIcon.APPS)
            ),
            steps = listOf(
                RecommendationPathEntry(rr(en, "Verifică indicatorul și limita", "Check the indicator and limit"), rr(en, "Consultă starea încărcării și setările bateriei, dacă există o limită activă.", "Review charging status and battery settings if a charging limit is active.")),
                RecommendationPathEntry(rr(en, "Verifică temperatura", "Check temperature"), rr(en, "Dacă este neobișnuit de cald, oprește încărcarea când este sigur și lasă telefonul să se răcească natural.", "If unusually hot, stop charging when safe and let the phone cool naturally.")),
                RecommendationPathEntry(rr(en, "Încearcă un accesoriu compatibil", "Try a compatible accessory"), rr(en, "Când este rece, schimbă doar cablul sau adaptorul cu unul compatibil, în stare bună. Nu utiliza accesorii deteriorate și nu introduce obiecte în port.", "When cool, change only the cable or adapter to a compatible one in good condition. Do not use damaged accessories or insert objects into the port.")),
                RecommendationPathEntry(rr(en, "Observă încărcarea normală", "Observe ordinary charging"), rr(en, "Redu temporar o activitate solicitantă dacă nu ai nevoie de ea; urmărește dacă nivelul bateriei crește în timp.", "Temporarily reduce a demanding activity if you do not need it; watch whether the battery level rises over time."))
            ),
            verificationTitle = rr(en, "Cum verifici dacă încărcarea s-a îmbunătățit?", "How do you check whether charging improved?"),
            checks = listOf(rr(en, "Indicatorul arată încărcare stabilă?", "Does the indicator show stable charging?"),
                rr(en, "Nivelul crește până la limita aleasă?", "Does the level rise toward the chosen limit?"),
                rr(en, "Încărcarea funcționează fără încălzire neobișnuită?", "Does charging work without unusual heating?")),
            warning = rr(en, "Dacă problema persistă cu accesorii compatibile sau observi deteriorare, umflare, fum ori miros neobișnuit, oprește folosirea și încărcarea dacă este sigur și solicită ajutor specializat. Nu forța încărcarea.", "If problems persist with compatible accessories or you notice damage, swelling, smoke or an unusual smell, stop use and charging if safe and seek professional help. Do not force charging."),
            actionLabel = rr(en, "Mergi la verificări — Baterie și încărcare", "Go to checks — Battery and charging")
        )),
    RecommendationPracticalPath(
        rr(en, "Telefonul se încălzește", "The phone gets hot"), rr(en, "Telefonul poate deveni cald în timpul unor activități solicitante. Încălzirea neobișnuită, persistentă sau însoțită de semne de deteriorare necesită atenție. Temperatura bateriei și starea termică Android sunt informații diferite; absența unei limitări raportate nu garantează că telefonul este rece.", "A phone can become warm during demanding activity. Unusual or persistent heating, or heating accompanied by signs of damage, needs attention. Battery temperature and Android thermal status are different; absence of reported throttling does not guarantee that the phone is cool."), rr(en, "Dacă telefonul este neobișnuit de fierbinte, protecția are prioritate față de măsurători.", "If the phone is unusually hot, protection comes before measurements."), rr(en, "Numai după răcire, urmărește dacă încălzirea reapare în utilizarea normală. Nu este necesar să provoci o nouă încălzire. Dacă problema persistă, solicită o evaluare de service.", "Only after cooling, observe whether heating recurs in ordinary use. Do not deliberately cause new heating. If the issue persists, seek professional assessment."), RecommendationAction.BATTERY_LESSON,
        RecommendationPathDetail(
            explanationTitle = rr(en, "De ce se încălzește telefonul?", "Why does the phone get hot?"),
            causes = listOf(
                RecommendationPathEntry(rr(en, "Activități solicitante", "Demanding activities"), rr(en, "Jocurile, filmările, navigația și actualizările pot solicita procesorul și bateria.", "Gaming, recording, navigation and updates can demand processing and battery power."), RecommendationPathIcon.APPS),
                RecommendationPathEntry(rr(en, "Mediul", "Surroundings"), rr(en, "Soarele direct și locurile fierbinți pot îngreuna răcirea naturală.", "Direct sunlight and hot environments can make natural cooling harder."), RecommendationPathIcon.TEMPERATURE),
                RecommendationPathEntry(rr(en, "Încărcarea", "Charging"), rr(en, "Încărcarea poate produce căldură; activitatea intensă în același timp poate crește solicitarea.", "Charging can produce heat; demanding activity at the same time may increase stress."), RecommendationPathIcon.CHARGING),
                RecommendationPathEntry(rr(en, "Protecția Android", "Android protection"), rr(en, "Sistemul poate reduce performanța sau încărcarea. O astfel de limitare nu identifică singură cauza și nu dovedește o defecțiune.", "The system may reduce performance or charging. Such a limitation does not identify the cause or prove a fault."), RecommendationPathIcon.TEMPERATURE)
            ),
            steps = listOf(
                RecommendationPathEntry(rr(en, "Oprește activitățile solicitante", "Stop demanding activities"), rr(en, "Întrerupe jocurile, filmarea sau testele și deconectează încărcătorul dacă poți face acest lucru în siguranță.", "Stop games, recording or checks and unplug the charger if safe.")),
                RecommendationPathEntry(rr(en, "Lasă telefonul să se răcească natural", "Let the phone cool naturally"), rr(en, "Ține-l într-un loc ferit de soare, bine aerisit, departe de surse de căldură. Nu folosi apă, gheață sau frigider.", "Keep it out of sunlight in a ventilated place away from heat sources. Do not use water, ice or a refrigerator.")),
                RecommendationPathEntry(rr(en, "Nu provoca încălzirea", "Do not deliberately heat the phone"), rr(en, "Nu porni teste de performanță sau stocare cât timp telefonul este cald. Nu încerca să obții o valoare prin încălzire artificială.", "Do not run performance or storage checks while the phone is hot. Do not deliberately heat it to obtain a reading.")),
                RecommendationPathEntry(rr(en, "Recunoaște semnele de risc", "Recognize warning signs"), rr(en, "Dacă apar umflare, fum sau miros neobișnuit, nu îl mai folosi ori încărca; solicită ajutor specializat și nu manipula o baterie deteriorată.", "If swelling, smoke or an unusual smell appears, stop using or charging it; seek professional help and do not handle a damaged battery."))
            ),
            verificationTitle = rr(en, "Cum îți dai seama dacă încălzirea s-a redus?", "How can you tell whether heating has decreased?"),
            checks = listOf(rr(en, "Telefonul s-a răcit natural?", "Did the phone cool naturally?"),
                rr(en, "Rămâne confortabil în utilizarea obișnuită?", "Does it remain comfortable in ordinary use?"),
                rr(en, "Încălzirea neobișnuită reapare fără o activitate solicitantă?", "Does unusual heating recur without demanding activity?")),
            warning = rr(en, "Nu continua testarea sau încărcarea unui telefon neobișnuit de fierbinte ori deteriorat. O citire aparent normală nu înlocuiește semnele observate de tine.", "Do not continue testing or charging an unusually hot or damaged phone. An apparently normal reading does not replace signs you observe."),
            actionLabel = rr(en, "Află mai multe despre baterie și temperatură", "Learn about battery and temperature")
        ))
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
        rr(en, "Repetă Analizor Wi-Fi în aceleași condiții și înregistrează rezultatul. Compară utilizarea reală; viteza legăturii nu este viteza internetului.", "Repeat the Wi-Fi analyzer under the same conditions and record the result. Compare real use; link speed is not internet speed."), RecommendationAction.WIFI_SETTINGS,
        RecommendationPathDetail(
            explanationTitle = rr(en, "De ce merge greu sau se întrerupe Wi-Fi?", "Why is Wi-Fi slow or interrupted?"),
            causes = listOf(
                RecommendationPathEntry(rr(en, "Distanță și obstacole", "Distance and obstacles"), rr(en, "Pereții, etajele și distanța pot slăbi semnalul dintre telefon și router, chiar dacă internetul furnizorului funcționează.", "Walls, floors and distance can weaken the signal between phone and router even when the provider's internet works."), RecommendationPathIcon.NETWORK),
                RecommendationPathEntry(rr(en, "Mai multe dispozitive active", "Several active devices"), rr(en, "Descărcările și transmisiunile video simultane împart resursele rețelei; un semnal bun nu garantează suficientă capacitate.", "Simultaneous downloads and video streams share network resources; a good signal does not guarantee sufficient capacity."), RecommendationPathIcon.APPS),
                RecommendationPathEntry(rr(en, "Banda Wi-Fi", "Wi-Fi band"), rr(en, "Banda de 2,4 GHz poate ajunge mai departe, dar poate fi mai aglomerată; 5 GHz poate oferi performanță bună la distanță mică. Rezultatul depinde de loc și echipament.", "The 2.4 GHz band may reach farther but be busier; 5 GHz may work well nearby. Results depend on location and equipment."), RecommendationPathIcon.NETWORK),
                RecommendationPathEntry(rr(en, "Internet sau aplicație", "Internet or app"), rr(en, "Dacă problema apare pe toate dispozitivele, serviciul de internet sau routerul poate contribui. Dacă apare într-o singură aplicație, poate fi legată de serviciul acelei aplicații.", "If all devices are affected, the internet service or router may contribute. If only one app is affected, its service may be involved."), RecommendationPathIcon.APPS)
            ),
            steps = listOf(
                RecommendationPathEntry(rr(en, "Observă problema", "Identify the problem"), rr(en, "Notează dacă pagina se încarcă greu, videoclipul se oprește sau conexiunea dispare. Verifică dacă problema apare într-o singură aplicație.", "Notice whether a page loads slowly, video pauses or the connection disappears. Check whether only one app is affected.")),
                RecommendationPathEntry(rr(en, "Compară două locuri", "Compare two locations"), rr(en, "În Analizor Wi-Fi, salvează o citire lângă router și una în locul cu dificultăți, pe aceeași rețea. dBm descrie semnalul: −50 este mai puternic decât −75.", "In the Wi-Fi analyzer, save a reading near the router and one at the problem location on the same network. dBm describes signal: −50 is stronger than −75.")),
                RecommendationPathEntry(rr(en, "Verifică dacă problema este comună", "Check whether the issue is shared"), rr(en, "Încearcă aceeași activitate pe alt dispozitiv conectat la aceeași rețea, dacă ai acces. Nu modifica mai multe setări simultan.", "Try the same activity on another device on the same network if available. Do not change several settings at once.")),
                RecommendationPathEntry(rr(en, "Alege o singură modificare", "Choose one change"), rr(en, "Încearcă un loc mai apropiat de router sau o bandă disponibilă potrivită, dacă o poți alege. Discută cu administratorul înainte de a reporni ori muta echipamentul comun.", "Try moving closer to the router or selecting a suitable available band if you can. Discuss restarting or moving shared equipment with its administrator."))
            ),
            verificationTitle = rr(en, "Cum verifici dacă Wi-Fi s-a îmbunătățit?", "How do you check if Wi-Fi improved?"),
            checks = listOf(rr(en, "Aceeași activitate funcționează mai fluent în locul comparat?", "Does the same activity work more smoothly at the compared location?"),
                rr(en, "Seria de citiri arată aceeași rețea și validare Android mai consecventă?", "Does the reading series show the same network and more consistent Android validation?"),
                rr(en, "Problema persistă și pe alt dispozitiv?", "Does the issue persist on another device?")),
            warning = rr(en, "Nu instala acceleratoare Wi-Fi și nu reseta routerul ca prim pas. Un test de viteză extern este opțional și consumă trafic; viteza legăturii Wi-Fi nu este viteza internetului.", "Do not install Wi-Fi boosters or reset the router as a first step. An external speed test is optional and uses data; Wi-Fi link speed is not internet speed."),
            actionLabel = rr(en, "Deschide setările Wi-Fi", "Open Wi-Fi settings")
        )),
    RecommendationPracticalPath(
        rr(en, "Wi-Fi conectat, dar fără internet", "Wi-Fi connected but no internet"),
        rr(en, "Telefonul poate fi conectat la router fără internet validat; o rețea publică poate solicita autentificare.", "The phone can be connected to a router without validated internet; a public network may require sign-in."),
        rr(en, "Verifică rețeaua aleasă și dacă alte dispozitive au acces. Autentifică-te doar dacă recunoști rețeaua și pagina. Nu ignora avertismentele de securitate.", "Check the selected network and whether other devices have access. Sign in only if you recognize the network and page. Do not ignore security warnings."),
        rr(en, "Verifică din nou validarea Android și accesul la o pagină obișnuită. Dacă problema este comună, consultă administratorul sau furnizorul.", "Check Android validation and access to an ordinary page again. If the issue is shared, consult the administrator or provider."), RecommendationAction.WIFI_SETTINGS,
        RecommendationPathDetail(
            explanationTitle = rr(en, "De ce apare Wi-Fi conectat fără internet?", "Why is Wi-Fi connected without internet?"),
            causes = listOf(
                RecommendationPathEntry(rr(en, "Conectare locală", "Local connection"), rr(en, "Telefonul poate comunica cu routerul fără ca routerul să aibă acces la internet.", "The phone may communicate with the router even if the router has no internet access."), RecommendationPathIcon.NETWORK),
                RecommendationPathEntry(rr(en, "Pagină de autentificare", "Sign-in page"), rr(en, "Unele rețele pentru vizitatori cer acceptarea condițiilor sau autentificare înainte de acces.", "Some guest networks require accepting terms or signing in before access."), RecommendationPathIcon.ACCESS),
                RecommendationPathEntry(rr(en, "Serviciu indisponibil", "Service unavailable"), rr(en, "Routerul sau furnizorul poate avea o întrerupere. Alte dispozitive din aceeași rețea pot fi afectate.", "The router or provider may have an outage. Other devices on the same network may be affected."), RecommendationPathIcon.NETWORK),
                RecommendationPathEntry(rr(en, "Validare și configurare", "Validation and configuration"), rr(en, "Android verifică accesul la internet prin propriile mecanisme; filtrarea rețelei ori o configurare specială poate influența rezultatul.", "Android checks internet access through its own mechanisms; network filtering or special configuration may affect the result."), RecommendationPathIcon.APPS)
            ),
            steps = listOf(
                RecommendationPathEntry(rr(en, "Confirmă rețeaua", "Confirm the network"), rr(en, "Verifică în setări că ai ales rețeaua pe care intenționai să o folosești. Nu te conecta automat la o rețea necunoscută cu nume asemănător.", "Check settings to confirm you selected the intended network. Do not automatically join an unfamiliar network with a similar name.")),
                RecommendationPathEntry(rr(en, "Verifică accesul obișnuit", "Check ordinary access"), rr(en, "Încearcă o pagină obișnuită, fără date sensibile. Verifică dacă telefonul folosește Wi-Fi sau a trecut pe date mobile.", "Try an ordinary page without sensitive data. Check whether the phone is using Wi-Fi or has switched to mobile data.")),
                RecommendationPathEntry(rr(en, "Recunoaște autentificarea", "Recognize sign-in"), rr(en, "Dacă rețeaua cunoscută solicită autentificare, verifică pagina și instrucțiunile administratorului. Nu introduce parole personale pe pagini suspecte.", "If a known network requires sign-in, verify the page and administrator instructions. Do not enter personal passwords on suspicious pages.")),
                RecommendationPathEntry(rr(en, "Separă cauza locală", "Separate local causes"), rr(en, "Dacă mai multe dispozitive nu au acces, contactează administratorul sau furnizorul. Nu schimba DNS, VPN ori alte setări la întâmplare.", "If several devices lack access, contact the administrator or provider. Do not change DNS, VPN or other settings at random."))
            ),
            verificationTitle = rr(en, "Cum verifici dacă internetul este disponibil din nou?", "How do you check if internet access is restored?"),
            checks = listOf(rr(en, "Android raportează validarea conexiunii?", "Does Android report connection validation?"),
                rr(en, "Pagina obișnuită se deschide pe Wi-Fi, fără trecere pe date mobile?", "Does an ordinary page open on Wi-Fi without switching to mobile data?"),
                rr(en, "Celelalte dispozitive funcționează și ele normal?", "Do other devices also work normally?")),
            warning = rr(en, "Nu ignora avertismentele de securitate și nu dezactiva protecțiile pentru a obține validarea. Pentru operațiuni sensibile folosește o conexiune de încredere.", "Do not ignore security warnings or disable protections to obtain validation. Use a trusted connection for sensitive tasks."),
            actionLabel = rr(en, "Verifică rețeaua în setări", "Review the network in settings")
        )),
    RecommendationPracticalPath(
        rr(en, "Date mobile slabe sau indisponibile", "Weak or unavailable mobile data"),
        rr(en, "RSRP descrie puterea semnalului de referință LTE/5G, nu viteza internetului. Android poate furniza citiri vechi sau din mai multe celule.", "RSRP describes LTE/5G reference signal power, not internet speed. Android may supply cached readings or readings from several cells."),
        rr(en, "Consultă modul avion, datele mobile, SIM-ul ales și acoperirea operatorului. Nu modifica APN, nu reseta rețeaua și nu comuta tehnologia la întâmplare. Ține cont de roaming.", "Review airplane mode, mobile data, the selected SIM and carrier coverage. Do not change APN, reset the network or switch technology at random. Consider roaming."),
        rr(en, "Într-un loc sigur, folosește citirea existentă și comparația A/B doar dacă ai puncte comparabile. Încearcă aceeași activitate și înregistrează rezultatul; nu porni trafic costisitor.", "In a safe place, use the existing reading and A/B comparison only with comparable points. Try the same activity and record the result; do not initiate costly data traffic."), RecommendationAction.TESTS,
        RecommendationPathDetail(
            explanationTitle = rr(en, "De ce funcționează greu sau lipsesc datele mobile?", "Why is mobile data slow or unavailable?"),
            causes = listOf(
                RecommendationPathEntry(rr(en, "Acoperire și obstacole", "Coverage and obstacles"), rr(en, "În interior, subsoluri sau între clădiri, semnalul radio poate fi mai slab decât în aer liber.", "Indoors, underground or between buildings, radio signal may be weaker than outdoors."), RecommendationPathIcon.NETWORK),
                RecommendationPathEntry(rr(en, "Rețea aglomerată", "Busy network"), rr(en, "Mai mulți utilizatori pot împărți capacitatea unei celule, chiar când puterea semnalului este bună.", "Many users can share a cell's capacity even when signal strength is good."), RecommendationPathIcon.NETWORK),
                RecommendationPathEntry(rr(en, "SIM și serviciu", "SIM and service"), rr(en, "Datele mobile pot fi oprite, poate fi ales alt SIM sau planul poate avea restricții. Roamingul poate avea costuri.", "Mobile data may be off, another SIM may be selected or the plan may have restrictions. Roaming may incur charges."), RecommendationPathIcon.ACCESS),
                RecommendationPathEntry(rr(en, "Citiri Android limitate", "Limited Android readings"), rr(en, "Analizorul citește LTE/5G unde Android expune valori recente. Citiri vechi sau din mai multe celule nu permit comparație sigură.", "The analyzer reads LTE/5G where Android exposes recent values. Stale readings or multiple cells may prevent reliable comparison."), RecommendationPathIcon.APPS)
            ),
            steps = listOf(
                RecommendationPathEntry(rr(en, "Verifică serviciul", "Review service"), rr(en, "Consultă modul avion, datele mobile și SIM-ul ales pentru date. Verifică planul și eventualele întreruperi ale operatorului.", "Review airplane mode, mobile data and the selected data SIM. Check your plan and any carrier outages.")),
                RecommendationPathEntry(rr(en, "Citește semnalul", "Read signal strength"), rr(en, "Dacă dorești, deschide Analizor rețea mobilă și citește valorile disponibile. RSRP este puterea semnalului de referință; dBm descrie nivelul, nu viteza internetului.", "If you wish, open the mobile network analyzer and read available values. RSRP is reference signal power; dBm describes its level, not internet speed.")),
                RecommendationPathEntry(rr(en, "Compară locuri în siguranță", "Compare locations safely"), rr(en, "Staționar, salvează A și B numai cu citiri proaspete, distincte, din aceeași tehnologie. Menține configurația telefonului; aplicația nu confirmă aceeași celulă sau SIM.", "While stationary, save A and B only with fresh, distinct readings of the same technology. Keep phone configuration unchanged; the app does not confirm the same cell or SIM.")),
                RecommendationPathEntry(rr(en, "Testează utilizarea necesară", "Check needed use"), rr(en, "Încearcă aceeași activitate obișnuită dacă planul permite. Dacă problema persistă în mai multe locuri, consultă operatorul înainte de modificări avansate.", "Try the same ordinary activity if your plan permits. If the problem persists in multiple locations, consult the carrier before advanced changes."))
            ),
            verificationTitle = rr(en, "Cum verifici dacă datele mobile funcționează mai bine?", "How do you check if mobile data works better?"),
            checks = listOf(rr(en, "Există o citire nouă utilizabilă, nu doar una din cache?", "Is there a fresh usable reading rather than a cached one?"),
                rr(en, "În punctul comparat, aceeași activitate funcționează mai bine?", "Does the same activity work better at the compared point?"),
                rr(en, "Apelurile și funcțiile necesare rămân disponibile?", "Do calls and needed features remain available?")),
            warning = rr(en, "Nu modifica APN, nu reseta rețeaua și nu forța tehnologia radio pentru a obține valori mai bune. Nu porni teste costisitoare de trafic sau roaming; permisiunea precisă este opțională pentru analiză.", "Do not change APN, reset networking or force radio technology to obtain better values. Do not start costly data or roaming tests; precise location permission is optional for analysis."),
            actionLabel = rr(en, "Deschide verificările telefonului", "Open phone checks")
        )),
    RecommendationPracticalPath(
        rr(en, "Localizarea GPS întârzie", "GPS location is delayed"),
        rr(en, "Clădirile și vizibilitatea cerului influențează recepția. Precizia raportată este estimată, nu eroarea reală.", "Buildings and sky visibility affect reception. Reported accuracy is estimated, not actual error."),
        rr(en, "Dacă dorești navigație, consultă localizarea și permisiunea aplicației. Încearcă staționar în aer liber, într-un loc sigur; nu acorda permisiuni doar pentru test.", "If you want navigation, review location and app permission. Try outdoors while stationary in a safe place; do not grant permissions merely for the check."),
        rr(en, "Repetă verificarea GPS în condiții similare și observă dacă obții poziția. Înregistrează rezultatul; o singură citire nu certifică precizia.", "Repeat the GPS check under similar conditions and observe whether a fix is obtained. Record the result; one reading does not certify accuracy."), RecommendationAction.TESTS,
        RecommendationPathDetail(
            explanationTitle = rr(en, "De ce întârzie obținerea unei poziții GPS?", "Why is obtaining a GPS fix delayed?"),
            causes = listOf(
                RecommendationPathEntry(rr(en, "Vizibilitatea cerului", "Sky visibility"), rr(en, "Acoperișurile, clădirile înalte și unele geamuri pot atenua sau reflecta semnalele sateliților.", "Roofs, tall buildings and some windows can weaken or reflect satellite signals."), RecommendationPathIcon.NETWORK),
                RecommendationPathEntry(rr(en, "Localizare și permisiuni", "Location and permissions"), rr(en, "Localizarea poate fi oprită sau aplicația poate avea doar acces aproximativ. Testul GPS necesită acces precis numai dacă alegi să îl folosești.", "Location may be off or the app may have only approximate access. The GPS check requires precise access only if you choose to use it."), RecommendationPathIcon.ACCESS),
                RecommendationPathEntry(rr(en, "Timp până la poziție", "Time to a fix"), rr(en, "Prima poziție nouă poate necesita timp; condițiile și informațiile de asistență ale sistemului influențează durata.", "A first fresh fix can take time; conditions and system assistance information affect its duration."), RecommendationPathIcon.NETWORK),
                RecommendationPathEntry(rr(en, "Precizie estimată", "Estimated accuracy"), rr(en, "Valoarea în metri este o estimare furnizată de Android, nu distanța reală până la poziția corectă.", "The value in meters is an estimate provided by Android, not actual distance from the correct position."), RecommendationPathIcon.DISPLAY)
            ),
            steps = listOf(
                RecommendationPathEntry(rr(en, "Verifică situația", "Check the situation"), rr(en, "Observă dacă dificultatea apare doar în interior sau și într-un loc deschis. Nu folosi telefonul în timp ce conduci sau traversezi.", "Notice whether the problem occurs only indoors or also in an open location. Do not use the phone while driving or crossing a road.")),
                RecommendationPathEntry(rr(en, "Consultă setările necesare", "Review needed settings"), rr(en, "Dacă dorești navigație, verifică localizarea și permisiunile aplicației folosite. Nu acorda acces doar pentru a elimina un mesaj FoniWise.", "If you want navigation, review location and permissions for the app you use. Do not grant access just to remove a FoniWise message.")),
                RecommendationPathEntry(rr(en, "Repetă în aer liber", "Repeat outdoors"), rr(en, "Dacă alegi testul GPS, stai într-un loc sigur, cu cerul vizibil. Pornește manual testul; așteaptă o poziție nouă, fără a deplasa telefonul în trafic.", "If you choose the GPS check, remain in a safe location with a clear sky. Start manually and wait for a fresh fix without moving through traffic.")),
                RecommendationPathEntry(rr(en, "Compară folosirea reală", "Compare actual use"), rr(en, "Verifică dacă aplicația de navigație necesară funcționează normal. Dacă problema persistă în condiții potrivite, consultă producătorul sau service-ul.", "Check whether the navigation app you need works normally. If the problem persists in suitable conditions, consult the manufacturer or service."))
            ),
            verificationTitle = rr(en, "Cum verifici dacă localizarea s-a îmbunătățit?", "How do you check if location improved?"),
            checks = listOf(rr(en, "Testul obține o poziție nouă în condiții similare?", "Does the check obtain a fresh fix in similar conditions?"),
                rr(en, "Timpul și precizia estimată sunt potrivite pentru utilizarea ta?", "Are the time and estimated accuracy suitable for your use?"),
                rr(en, "Aplicația de navigație funcționează normal?", "Does the navigation app work normally?")),
            warning = rr(en, "Lipsa unei poziții în cele 60 de secunde ale testului nu dovedește o defecțiune sau urmărirea. Nu furniza coordonate și nu acorda localizare în fundal pentru acest test.", "No fix within the check's 60 seconds does not prove a fault or tracking. Do not provide coordinates or grant background location for this check."),
            actionLabel = rr(en, "Deschide verificările și alege GPS", "Open checks and choose GPS")
        )),
    RecommendationPracticalPath(
        rr(en, "Accesoriul Bluetooth nu funcționează", "Bluetooth accessory does not work"),
        rr(en, "Asocierea, profilul audio și ieșirea selectată sunt distincte. Un accesoriu non-audio poate funcționa fără un profil audio raportat.", "Pairing, the audio profile and selected output are distinct. A non-audio accessory can work without a reported audio profile."),
        rr(en, "Verifică încărcarea și dacă accesoriul este conectat la alt dispozitiv. Alege ieșirea audio potrivită și încearcă la volum confortabil; evită resetarea conexiunilor.", "Check charge and whether the accessory is connected to another device. Select the appropriate audio output and try at comfortable volume; avoid resetting connections."),
        rr(en, "Repetă aceeași funcție audio cu același accesoriu și înregistrează observația. Dacă este posibil, compară cu un accesoriu cunoscut, fără a testa la volum ridicat.", "Repeat the same audio function with the same accessory and record the observation. If possible, compare with a known accessory, without testing at high volume."), RecommendationAction.TESTS,
        RecommendationPathDetail(
            explanationTitle = rr(en, "De ce nu funcționează accesoriul Bluetooth?", "Why does the Bluetooth accessory not work?"),
            causes = listOf(
                RecommendationPathEntry(rr(en, "Alimentarea accesoriului", "Accessory power"), rr(en, "Bateria descărcată sau un accesoriu oprit poate împiedica conectarea ori redarea.", "A depleted battery or switched-off accessory may prevent connection or playback."), RecommendationPathIcon.BATTERY),
                RecommendationPathEntry(rr(en, "Asocierea și conexiunea", "Pairing and connection"), rr(en, "Un accesoriu asociat este memorat de telefon; nu este neapărat conectat acum. Poate fi conectat la alt telefon sau calculator.", "A paired accessory is remembered by the phone; it may not be connected now. It may be connected to another phone or computer."), RecommendationPathIcon.NETWORK),
                RecommendationPathEntry(rr(en, "Profil și ieșire audio", "Profile and audio output"), rr(en, "Profilul audio arată tipul de conexiune, iar ieșirea selectată stabilește unde se aude sunetul. Un ceas sau o tastatură nu are nevoie de profil audio.", "An audio profile describes the connection type, while selected output determines where sound plays. A watch or keyboard need not have an audio profile."), RecommendationPathIcon.APPS),
                RecommendationPathEntry(rr(en, "Distanță și compatibilitate", "Distance and compatibility"), rr(en, "Obstacolele, compatibilitatea și interferențele pot influența funcționarea; testul nu măsoară raza maximă.", "Obstacles, compatibility and interference may affect operation; the check does not measure maximum range."), RecommendationPathIcon.NETWORK)
            ),
            steps = listOf(
                RecommendationPathEntry(rr(en, "Verifică accesoriul", "Check the accessory"), rr(en, "Asigură-te că este pornit și suficient încărcat. Verifică dacă este conectat la alt dispozitiv.", "Make sure it is on and sufficiently charged. Check whether it is connected to another device.")),
                RecommendationPathEntry(rr(en, "Consultă conexiunea", "Review the connection"), rr(en, "Verifică asocierea și conexiunea în setările Android. Alege ieșirea audio dorită dacă folosești căști sau difuzor.", "Review pairing and connection in Android settings. Select the intended audio output if using headphones or a speaker.")),
                RecommendationPathEntry(rr(en, "Ascultă și confirmă", "Listen and confirm"), rr(en, "Redă un sunet obișnuit la volum confortabil; în testul Bluetooth citește profilul și alege observația care descrie ce ai auzit.", "Play ordinary audio at a comfortable volume; in the Bluetooth check read the profile and choose the observation describing what you heard.")),
                RecommendationPathEntry(rr(en, "Izolează problema", "Isolate the issue"), rr(en, "Dacă este posibil, compară cu un accesoriu audio cunoscut și aceeași funcție. Consultă instrucțiunile accesoriului înainte de a modifica asocierile.", "If possible, compare with a known audio accessory and the same function. Consult accessory instructions before changing pairings."))
            ),
            verificationTitle = rr(en, "Cum verifici dacă accesoriul funcționează din nou?", "How do you check if the accessory works again?"),
            checks = listOf(rr(en, "Accesoriul potrivit este conectat și selectat ca ieșire?", "Is the intended accessory connected and selected as output?"),
                rr(en, "Sunetul se aude normal la volum confortabil?", "Is audio normal at comfortable volume?"),
                rr(en, "Ai înregistrat observația corectă în test, dacă l-ai folosit?", "Did you record the correct observation in the check if you used it?")),
            warning = rr(en, "Nu crește volumul la maximum și nu reseta toate conexiunile. Lipsa unui profil audio nu dovedește defectul unui accesoriu non-audio sau LE Audio neacoperit de test.", "Do not turn volume to maximum or reset all connections. No audio profile does not prove a fault in a non-audio accessory or LE Audio device not covered by the check."),
            actionLabel = rr(en, "Deschide verificările și alege Bluetooth", "Open checks and choose Bluetooth")
        ))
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

internal fun performanceRecommendationTitle(en: Boolean, id: String): String? = when (id) {
    "space-info" -> rr(en, "Spațiul de stocare al telefonului", "Your phone's storage space")
    "space" -> rr(en, "Spațiul liber necesar testului de stocare", "Free space needed for the storage check")
    "ram" -> rr(en, "Memoria RAM disponibilă pentru aplicații", "Working memory available for apps")
    "storage-error" -> rr(en, "O eroare la verificarea stocării", "An error in the storage check")
    "performance-limit" -> rr(en, "Testul de viteză nu a oferit un rezultat utilizabil", "The speed check did not produce a usable result")
    "performance-incomplete" -> rr(en, "De ce nu s-a putut finaliza verificarea vitezei?", "Why could the speed check not be completed?")
    "storage-incomplete" -> rr(en, "De ce nu s-a putut finaliza testul stocării?", "Why could the storage check not be completed?")
    "touch" -> rr(en, "Cum răspunde ecranul la atingere", "How your touchscreen responds")
    "display" -> rr(en, "Un semn observat pe afișaj", "A mark noticed on the display")
    "sensors" -> rr(en, "Reacțiile senzorilor telefonului", "Your phone's sensor responses")
    "multitouch" -> rr(en, "Atingerea ecranului cu două degete", "Using two fingers on the touchscreen")
    "mic-clipping" -> rr(en, "Sunetul înregistrat poate fi distorsionat", "Recorded sound may be distorted")
    "mic-review" -> rr(en, "O problemă observată la verificarea microfonului", "An issue noticed during the microphone check")
    else -> null
}

internal fun batteryRecommendationTitle(en: Boolean, id: String): String? = when (id) {
    "thermal" -> rr(en, "Încălzire semnalată sau test oprit preventiv", "Heat reported or check stopped as a precaution")
    "charging" -> rr(en, "Încărcător conectat, dar încărcarea nu a fost indicată", "Charger connected, but charging was not indicated")
    "battery-state-limited" -> rr(en, "Nu avem informația completă despre încărcare", "Charging information is incomplete")
    "battery-full" -> rr(en, "Bateria a fost raportată ca încărcată complet", "The battery was reported as fully charged")
    "battery-current" -> rr(en, "Încărcarea raportată și curentul măsurat diferă", "Reported charging and measured current differ")
    "battery-series-limited" -> rr(en, "Măsurarea consumului nu poate fi comparată corect", "The consumption reading cannot be compared reliably")
    "autonomy" -> rr(en, "Cum s-a schimbat consumul bateriei", "How battery consumption changed")
    "autonomy-limited" -> rr(en, "De ce nu putem interpreta comparația de autonomie?", "Why can't we interpret the battery life comparison?")
    else -> null
}

// Only called for finite percentages from an already valid comparison.
internal fun batteryAutonomyFinding(en: Boolean, percent: Double): String = when {
    percent > 0.0 && percent < 0.05 -> rr(en, "Consum mediu mai mic cu mai puțin de 0,1%.", "Mean discharge lower by less than 0.1%.")
    percent < 0.0 && percent > -0.05 -> rr(en, "Consum mediu mai mare cu mai puțin de 0,1%.", "Mean discharge higher by less than 0.1%.")
    percent > 0.0 -> rr(en, "Consum mediu mai mic cu ", "Mean discharge lower by ") + rn(en, percent) + "%."
    percent < 0.0 -> rr(en, "Consum mediu mai mare cu ", "Mean discharge higher by ") + rn(en, kotlin.math.abs(percent)) + "%."
    else -> rr(en, "Același consum mediu înainte și după (0%).", "Same mean discharge before and after (0%).")
}

internal fun connectivityRecommendationTitle(en: Boolean, id: String): String? = when (id) {
    "wifi-portal" -> rr(en, "Rețeaua cere autentificare", "Network requires sign-in")
    "wifi" -> rr(en, "Semnal Wi-Fi slab sau validare întreruptă", "Weak Wi-Fi signal or interrupted validation")
    "wifi-limited" -> rr(en, "Citirea Wi-Fi nu este completă", "Wi-Fi reading is incomplete")
    "mobile-compare" -> rr(en, "Comparația semnalului mobil A/B", "Mobile signal comparison A/B")
    "mobile-no-registration" -> rr(en, "Nicio celulă mobilă disponibilă pentru analiză", "No mobile cell available for analysis")
    "mobile-compare-limited" -> rr(en, "Punctele A/B nu pot fi comparate", "A/B points cannot be compared")
    "mobile-limited" -> rr(en, "Citirile rețelei mobile sunt limitate", "Mobile network readings are limited")
    "mobile-series-limited" -> rr(en, "Seria de semnal mobil are citiri lipsă", "Mobile signal series has missing readings")
    "gps-timeout" -> rr(en, "Poziția GPS nu a fost obținută în timpul testului", "GPS fix was not obtained during the check")
    "gps-limited" -> rr(en, "Încercarea GPS este neconcludentă", "GPS attempt is inconclusive")
    "bluetooth" -> rr(en, "Accesoriul audio necesită reverificare", "Audio accessory needs rechecking")
    "bluetooth-limited" -> rr(en, "Verificarea audio Bluetooth nu este completă", "Bluetooth audio check is incomplete")
    else -> null
}
