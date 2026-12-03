# FoniWise — matrice de retestare fizică (01.12.2026)

Ramura exclusivă: `test/foniwise-073-integration`. Candidat de cod: `153e03d18950b6c2b19accd47a00caded8c03ed4`. Versiune: 0.7.3-rc1, versionCode 10. Dispozitiv de referință: Samsung Galaxy A13 SM-A137F, Android 14 (API 34).

Matrice derivată din cele 55 intrări DetailedLesson și mapările native visualFor, moreSpecs, legacySpecs, verificate în sursa GitHub. 48 identificatori unici V01–V48. Nu se confundă validarea automată a arhivelor HTML/SVG cu randarea nativă sau testarea fizică. Toate rezultatele fizice pentru candidatul actual sunt **NE (neexecutat)**. Capturile din 29.11.2026 provin dintr-o versiune anterioară.

## 1. Condiții de instalare

- Validare anterioară (6bd5e454): FoniWise 46414771085 / SAFEGUARD 46414778843 / Chromium 46414771038, toate success. Pentru candidatul actual se confirmă separat noua compilare FoniWise 46743763967 și SAFEGUARD 46743778508 (în desfășurare la verificare). Audit 288/288 HTML + 354/354 SVG, inclusiv 30/30 cazuri V29–V31.
- Actualizare prin Android Studio din ZIP-ul ramurii autorizate, într-un director nou; păstrează proiectul anterior și semnătura locală. Nu folosi APK-ul CI ca înlocuitor direct fără verificarea semnăturii.
- Compară SHA-256 al certificatului APK local și APK instalat înainte de actualizare. Dacă diferă sau nu pot fi citite, oprește instalarea; nu dezinstala și nu șterge date. Nu ocoli Play Protect.
- Confirmă versiunea și datele existente după actualizare. Testul de instalare nouă pentru selectorul de limbă se execută separat, pe emulator/profil de test, fără ștergerea datelor de pe A13.

## 2. Verificări transversale

| ID | Test | Rezultat fizic |
|---|---|---|
| F01 | Pornire și actualizare fără pierdere de date; versiune afișată | NE |
| F02 | Instalare nouă: selector RO/EN; alegere, relansare, actualizare cu preferința păstrată | NE |
| F03 | Home: 4 pictograme albe pe medalion verde; aceleași acțiuni pentru cele 4 carduri păstrate; fără Curățare manuală/Manual cleaning | NE |
| F04 | Font Nunito Sans, greutăți, contrast, titluri și texte lungi | NE |
| F05 | Bara Android cu trei butoane și gesturi; contrast și zone de siguranță | NE |
| F06 | Căutare, categorii, întoarcere la poziția anterioară, subiecte conexe | NE |
| F07 | Selector nivel educativ și schimbare RO/EN | NE |
| F08 | V07: 9 combinații, reset 120/60, valori, fallback vertical la text mărit | NE |
| F09 | V28–V31: etichete, lipsa codurilor tehnice, V29 toate 3 selecții și reset | NE |
| F10 | Cache Advisor: acces din Recomandări și acțiuni (inclusiv subpagina Performanță), citire completă, derulare, avertismente, deschidere setări fără ștergere | NE |
| F11 | Scanare și inspector notificări: consimțământ, istoric, singular/plural și dată | NE |
| F12 | TalkBack: ordine focus, nume controale, stări selectate, rezultate și reset | NE |
| F13 | Font mărit, orientare, zoom, derulare, zone tactile, fără suprapuneri | NE |
| F14 | Simulări educative locale fără acces la date reale sau modificări Android | NE |

## 3. Matrice lecții (55 × 2 limbi × 2 niveluri = 220 variante)

Pentru fiecare variantă: deschidere, titlu, definiție, explicație, exemplu practic, reprezentări asociate, etichete traduse, selecții și rezultate unde există, reset dacă este disponibil, lipsa decupajelor, navigare înapoi. Codurile V sunt pentru dezvoltare, nu etichete de interfață. „—” indică lipsa unei reprezentări în cele trei mapări native verificate, nu o eroare și nu o solicitare de a inventa o schemă. NE = neexecutat; PASS/FAIL numai după testul efectiv.

| Nr. | Lecție (titlu RO din sursă) | Concepte mapate | RO simplu | RO aprofundat | EN simplu | EN aprofundat |
|---:|---|---|---|---|---|---|
| 1 | Opțiuni pentru dezvoltatori | V28 | NE | NE | NE | NE |
| 2 | Depanare USB | V29 | NE | NE | NE | NE |
| 3 | Animații | V24 | NE | NE | NE | NE |
| 4 | Bootloader | V25, V30 | NE | NE | NE | NE |
| 5 | Cache | V26, V31, V34 | NE | NE | NE | NE |
| 6 | Dimensiunea textului | V22 | NE | NE | NE | NE |
| 7 | TalkBack | V47 | NE | NE | NE | NE |
| 8 | Mărirea ecranului | V23 | NE | NE | NE | NE |
| 9 | Subtitrări | V48 | NE | NE | NE | NE |
| 10 | Actualizările Android | V45 | NE | NE | NE | NE |
| 11 | Actualizări de securitate | V20 | NE | NE | NE | NE |
| 12 | Firmware | V46 | NE | NE | NE | NE |
| 13 | Google Play Services | V21 | NE | NE | NE | NE |
| 14 | Notificarea | V44 | NE | NE | NE | NE |
| 15 | Canale de notificări | V18 | NE | NE | NE | NE |
| 16 | Notificări silențioase | V44 | NE | NE | NE | NE |
| 17 | Notificări push | V19 | NE | NE | NE | NE |
| 18 | Wi-Fi | V15 | NE | NE | NE | NE |
| 19 | Bluetooth | V41 | NE | NE | NE | NE |
| 20 | NFC | V42 | NE | NE | NE | NE |
| 21 | GPS | V16 | NE | NE | NE | NE |
| 22 | Date mobile | V17 | NE | NE | NE | NE |
| 23 | Hotspot | V43 | NE | NE | NE | NE |
| 24 | DNS | V27 | NE | NE | NE | NE |
| 25 | Phishing | V12, V13 | NE | NE | NE | NE |
| 26 | Smishing | V12, V13 | NE | NE | NE | NE |
| 27 | Vishing | V12, V13 | NE | NE | NE | NE |
| 28 | Coduri QR frauduloase | V12, V13 | NE | NE | NE | NE |
| 29 | Deepfake | V14 | NE | NE | NE | NE |
| 30 | Blocarea ecranului | V38 | NE | NE | NE | NE |
| 31 | Criptare | V04, V05 | NE | NE | NE | NE |
| 32 | Autentificare în doi pași | V39 | NE | NE | NE | NE |
| 33 | Biometrie | V40 | NE | NE | NE | NE |
| 34 | Parolă și PIN | V06 | NE | NE | NE | NE |
| 35 | Permisiunile aplicațiilor | V11 | NE | NE | NE | NE |
| 36 | APK | V35 | NE | NE | NE | NE |
| 37 | Procese în fundal | V36 | NE | NE | NE | NE |
| 38 | Aplicații de sistem | V37 | NE | NE | NE | NE |
| 39 | Dezinstalare | V03 | NE | NE | NE | NE |
| 40 | Ecran tactil | V07 | NE | NE | NE | NE |
| 41 | Camera foto | V08 | NE | NE | NE | NE |
| 42 | Microfon | V09 | NE | NE | NE | NE |
| 43 | Android | — | NE | NE | NE | NE |
| 44 | Procesor | V02 | NE | NE | NE | NE |
| 45 | Senzori | — | NE | NE | NE | NE |
| 46 | Memoria RAM | V26 | NE | NE | NE | NE |
| 47 | Memorie internă | V26, V33 | NE | NE | NE | NE |
| 48 | Memorie cache | V26, V31, V34 | NE | NE | NE | NE |
| 49 | Card microSD | — | NE | NE | NE | NE |
| 50 | Memorie virtuală | — | NE | NE | NE | NE |
| 51 | Bateria | V01 | NE | NE | NE | NE |
| 52 | Cicluri de încărcare | V32 | NE | NE | NE | NE |
| 53 | Încărcare rapidă | — | NE | NE | NE | NE |
| 54 | Capacitate (mAh) | V01 | NE | NE | NE | NE |
| 55 | Degradarea bateriei | V01, V10 | NE | NE | NE | NE |

## 4. Raportarea unei probleme

Identificator test/lecție, dispozitiv, versiune, limbă, nivel, stare, pași de reproducere, rezultat așteptat, rezultat observat și captură fără informații private. Separă observațiile vizuale de erorile funcționale; nu marchează PASS pe baza capturilor unei versiuni anterioare. Nu încărca datele private din telefon în repository.

## 5. Retestare suplimentară — ghiduri practice (02.12.2026)

Candidat nou de cod: `009d1f5ac4654d9146c8fcfbe09d91239cf7d4fa`, neinstalat și fără rezultat CI confirmat la consemnare. Matricea anterioară rămâne reper pentru candidatul instalat dimineața. Utilizatorul aprobă aspectul general și fontul bibliotecii, nu toate rezultatele fizice.

| ID | Verificare RO și EN | Rezultat |
|---|---|---|
| G01 | Cache Advisor: cinci pași, avertismentul lângă acțiune, exemplu informativ complet derulabil, buton Deschide lista aplicațiilor | NE |
| G02 | Deschidere listă → alegere aplicație → Stocare → identificarea Golire cache; revenire în FoniWise cu ghidul disponibil, fără golirea datelor | NE |
| G03 | Asistent securitate: toate cele trei etape, pașii numerotați, deschiderea destinațiilor Android, revenire la etapa curentă, Înapoi/Închide/Finalizează | NE |
| G04 | Dialoguri informative: fără titlurile Ce face?/Ce NU face?, explicațiile și limitele importante păstrate; RO/EN, derulare, font mărit, TalkBack | NE |
| G05 | Regresie bibliotecă, Home, limbă și date locale după actualizarea noului candidat | NE |

## 6. Navigare în pagini separate — 02.12.2026
Candidat de cod `de7e5c94323647abcd4c686a799fd925282a2552`. Testele suplimentare se execută după confirmarea CI și actualizarea locală compatibilă. Nu se transformă rezultate ale versiunilor vechi în PASS pentru candidatul nou.

| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| P01 | Asistent securitate și Cache Advisor: pagină completă, fără fundalul paginii precedente vizibil; titlu și Înapoi; toate instrucțiunile și controalele | NE |
| P02 | Despre, antifraudă, permisiuni, dezvoltatori, RAM, baterie, actualizări: pagini complete, revenire la origine, derulare | NE |
| P03 | Înapoi din antet și Android, revenire din Setări la ghid/etapă, păstrare poziție listă și limbă | NE |
| P04 | Ecran mic, landscape, font mărit, TalkBack; butoane accesibile, fără decupaj | NE |
| P05 | Confirmările explicite scanare, acces notificări, ștergere istoric rămân distincte; anularea nu declanșează acțiuni | NE |

## 7. Testează telefonul — verificări native (02.12.2026)
Candidat `21c5ec3fe1ead9bf60da6e1baf57e43680661cb2`; testele fizice sunt NE până la executarea pe dispozitiv. Separăm datele raportate de Android de observațiile utilizatorului. Nicio măsurătoare educativă simulată nu este tratată ca rezultat fizic.

| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| T01 | Home: 4 carduri, „Testează telefonul” în loc de „Aplicații”; setările aplicațiilor rămân accesibile din Recomandări și acțiuni | NE |
| T02 | Ecran tactil: atingere și glisare, toate cele 48 zone, reset, margini și revenire | NE |
| T03 | Afișaj: alb, negru, roșu, verde, albastru; comutare manuală, fără flash automat; verificare vizuală a suprafeței utile | NE |
| T04 | Difuzor: ton scurt, volum media și ieșire audio, oprire la ieșire, rezultat declarat de utilizator | NE |
| T05 | Vibrații: feedback haptic cu setări activate/dezactivate, observație manuală, fără interpretare automată a defectelor | NE |
| T06 | Senzori: prezență/absență, valori live accelerometru/giroscop/lumină/proximitate, pornire/oprire, fundal și revenire | NE |
| T07 | Multitouch: 1/2/3 sau mai multe degete, ridicare, maxim observat, reset, gesturi sistem | NE |
| T08 | Navigare Înapoi din fiecare test și meniu, RO/EN, ecran mic, landscape, font mărit, TalkBack; suprafață test accesibilă | NE |
| T09 | Fără permisiuni noi, transmisie sau persistență rezultate, fără modificare a setărilor Android; regresie bibliotecă și ghiduri | NE |

## 8. Verificare ghidată și raport — 02.12.2026
Candidat `c957c4631a3bc99b650a1ee53b31dabdf78aceaf`. Testele fizice T01–T09 rămân NE; acestea sunt completări, nu înlocuiesc retestarea individuală.

| ID | Verificare în RO/EN | Rezultat |
|---|---|---|
| R01 | Pornire verificare completă, ordine șase teste, numerotare, întoarcere la meniu și raport parțial | NE |
| R02 | Grilă 0/47/48 zone și reset; raport bazat pe atingeri efective | NE |
| R03 | Afișaj 1/5 și 5/5 culori, observații pozitive/negative/incerte; fără confirmare automată | NE |
| R04 | Sunet și vibrații: fără pornire, comandă acceptată/neconfirmată, observație, repetare și reset observație | NE |
| R05 | Senzori: fără pornire, absență, valori parțiale/toate cele disponibile; fără afirmație de calibrare sau defect | NE |
| R06 | Multitouch 0/1/2+ atingeri, maxim și reset; reflectare în raport | NE |
| R07 | Sărire, raport parțial, repetare a unui test, reluare completă, rezultate neefectuate fără statut favorabil | NE |
| R08 | Font mare, landscape, TalkBack, navigare, lipsa persistenței/transmisiei; regresie teste individuale | NE |

## 9. Extindere la opt verificări — 02.12.2026
Candidat `29e9d03e4eee099b8249c3b6311b802520e3f053`. Utilizatorul nu are acces la calculator și aprobă continuarea dezvoltării cu validarea fizică amânată. T01–T09, R01–R08 și P01–P05 rămân NE; traseul ghidat și raportul au acum opt etape.

| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| E01 | Încărcare: citire la cerere, deconectat/conectat USB sau AC, încărcare, complet, conectat fără încărcare, necunoscut/indisponibil dacă posibil; fără forțare conector | NE |
| E02 | Butoane volum: pornire, +/− separat, apăsări repetate, oprire, reset prin test nou; comportament normal al volumului | NE |
| E03 | Evenimente volum în afara testului, la pierderea focusului/ieșire, TalkBack și interceptare de sistem; fără rezultate fabricate | NE |
| E04 | Verificare ghidată 8/8, sărire/repetare, raport parțial/final, cele șase verificări anterioare; ecran mic, font mare, landscape | NE |

## 10. Lanternă și Wi-Fi — 02.12.2026
Candidat `25b3e353b3033591f2789d5614077fecb42faacb`; validarea fizică rămâne amânată, nu eliminată. Ghidul și raportul cuprind zece teste.

| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| E05 | Lanternă: detectarea caracteristicii bliț, aprindere/stingere manuală în Setări rapide, confirmări separate, problemă observată, reset și lipsa caracteristicii | NE |
| E06 | Wi-Fi: citire la cerere, rețea absentă/alt transport/Wi-Fi validat/nevalidat/portal de autentificare, VPN, revenire din setări | NE |
| E07 | Ghid și raport 10/10, sărire/repetare, RO/EN, accesibilitate, ecran mic, lipsa accesului la cameră/locație și a traficului de test | NE |

## 11. Analizor Wi-Fi — etapa locală și explicații (02.12.2026)
Candidat `dc0eb52d7eade1df6341b8819717786e9a4da725`. Validare fizică NE.

| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| W01 | Citire manuală, RSSI/dBm, viteză legătură/Mbps, frecvență MHz, praguri orientative și câmpuri indisponibile; comparație cu Android | NE |
| W02 | Monitorizare aproximativ 2 s, pornire/oprire, pauză la fundal/ieșire, reconectare, VPN/transport diferit, Android 8–15 după disponibilitate | NE |
| W03 | Locuri denumite manual, captură proaspătă, maximum 12, reset, fără GPS/SSID/BSSID, fără date fictive, raport număr puncte și ultima citire | NE |
| W04 | Explicații dBm/Mbps/MHz/GHz și internet validat, font mare, TalkBack, landscape; stări necunoscute și lipsa accesului INTERNET | NE |

## 12. Lecția 56, V49 și ghidurile de confidențialitate/second-hand — 02.12.2026
Candidat nativ `21c1fe7e75370b9c87fa88d46e0486d5a861181a`. Aprobare explicită de extindere a bibliotecii la 56 lecții și a catalogului la 49 concepte. 224 variante textuale (56×2 limbi×2 niveluri), fără a declara PASS pe baza compilării.

| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| L56 | Categorie Sistem și actualizări, căutare, dicționar, niveluri, text/analogie/exemplu/FRP, regresie 55 lecții | NE |
| V49 | Trei operațiuni simulate, înainte/după, șase categorii, explicații, reset, fără acces real la telefon, font mare, TalkBack | NE |
| C01 | Confidențialitate: 8 destinații, fără scanare/după scanare, filtre locație precisă/aproximativă/fundal, microfon/cameră, administratori/accesibilitate, rezultate vechi și limite | NE |
| C02 | Deschidere Setări/Detalii aplicație, navigare și revenire, Google Play Protect/conturi/VPN manual, fără revocări automate sau solicitări de permisiuni | NE |
| C03 | Telefon second-hand: acces la testele hardware și confidențialitate, Înapoi la ghid, pregătirea resetării, copii/FRP/dovezi, fără lansare ori executare resetare | NE |
| C04 | Ecrane mici, font mare, landscape, TalkBack, RO/EN; regresie Home, scanare cu acord și raport hardware | NE |

## 13. Asistent copii de siguranță, lecția 57 și V50 — 02.12.2026
Candidat nativ `6399b2ebbdbfd31ef6668a6a0a36a68830639016`. Aprobare de extindere la 57 lecții și 50 concepte; 228 variante textuale (57×2 limbi×2 niveluri). Toate verificările fizice precedente rămân NE.

| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| B01 | Acces din Recomandări și acțiuni, ghid second-hand și pregătirea resetării; revenire și destinații independente | NE |
| B02 | Șase metode: Google, calculator USB, memorie externă, producător, selectiv, restaurare; pași, limite, deschidere Setări | NE |
| B03 | Nouă categorii, confirmare manuală, nu se aplică, neconfirmat, exclusivitate, reset, fără garanție automată; TalkBack și font mare | NE |
| B04 | Lecția 57 în Memorie și stocare, căutare, dicționar, două niveluri, RO/EN; V50 opt stări, pierdere virtuală, recuperare condiționată, reset | NE |
| B05 | Verificare pe dispozitiv cu date de test neimportante: copii reale prin instrumentele oficiale, integritate, restaurare fără resetarea telefonului personal; fără permisiuni noi, acces la fișiere sau transmisie FoniWise | NE |

## 14. Bluetooth și microfon — 02.12.2026
Candidat nativ `9c038f1f9890f842df8606f857c156473256c988`. Ghidul hardware cuprinde 12 verificări. Toate verificările fizice precedente rămân NE.

| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| M01 | Bluetooth: caracteristică absentă, oprit/pornit/tranziție, profil A2DP/Headset conectat sau absent, permisiune refuzată/acordată pe API31+, revenire din Setări, observație manuală | NE |
| M02 | Bluetooth: accesorii LE Audio sau non-audio neacoperite, fără scanare/asociere automată/identificatori; lipsa profilului nu este defect | NE |
| M03 | Microfon: cerere explicită RECORD_AUDIO, refuz/acord/revocare, pornire distinctă după acord, captură maxim 5 secunde, nivel relativ, redare, confirmare manuală, lipsă semnal/erori | NE |
| M04 | Microfon: oprire, ștergere, repetare, Înapoi/sărire, ON_PAUSE, schimbare orientare, blocare ecran, eliberare AudioRecord/AudioTrack, fără fișier sau trafic, rutare media | NE |
| M05 | Ghid/raport 12/12, rezultate incomplete și indisponibile, reluare individuală, font mare, TalkBack, ecrane mici și regresie anterioară | NE |

## 15. Camera frontală și camera din spate — 02.12.2026
Candidat nativ `048f751830679a2d62d18bf29f0437ffefdfeac6`. Ghidul hardware cuprinde 14 verificări. Toate verificările fizice precedente rămân NE.

| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| K01 | Camera implicită din spate: disponibilitate, cerere explicită permisiune/refuz/acord, pornire distinctă după acord, flux real, claritate și observație manuală | NE |
| K02 | Camera frontală: aceleași stări; focalizare fixă și cerere AF acceptată/nesuportată fără diagnostic automat | NE |
| K03 | Previzualizare întreruptă, cameră ocupată, comutator confidențialitate, lipsa fluxului după 10 secunde, reluare; rotație, ecrane mici și font mare | NE |
| K04 | Oprire explicită, Înapoi/sărire/înregistrare rezultat, ON_PAUSE și revenire fără repornire automată; callback întârziat nu redeschide camera; fără fotografii, video, fișiere sau transmisie | NE |
| K05 | Ghid/raport 14/14, stări distincte, repetare, RO/EN, TalkBack; regresie confidențialitate, microfon și celelalte teste | NE |

## 16. Test GPS — 02.12.2026
Candidat nativ `ab80b8f58e70c125db10b197346cb2fbda4560c4`. Ghidul hardware cuprinde 15 verificări; toate verificările fizice precedente rămân NE.

| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| GPS01 | Lipsă receptor, localizare dezactivată, acord precis/aproximativ/refuz, pornire distinctă după acord, acces la Setări | NE |
| GPS02 | În aer liber: poziție nouă GPS_PROVIDER, număr sateliți GNSS raportați și folosiți, precizie orizontală estimată, timp de la pornirea testului; fără coordonate afișate | NE |
| GPS03 | Poziție veche/futură/simulată ignorată, lipsă semnal 60 secunde, citire sateliți indisponibilă, eroare sau dezactivare localizare; nicio concluzie automată de defect | NE |
| GPS04 | Oprire explicită, ON_PAUSE, ieșire/raport/sărire, callback întârziat ignorat, removeUpdates și unregisterGnssStatusCallback; fără reluare automată, stocare, transmitere sau acces în fundal | NE |
| GPS05 | Ghid/raport 15 etape, repetare, RO/EN, accesibilitate, font mare, ecrane mici și regresie verificări anterioare | NE |

## 17. Analizor Wi-Fi — stabilitate locală, acoperire și test extern, 02.12.2026
Candidat nativ `4360ebf1b95d7d413648e8b2d8edeed4587f9770`. Toate verificările fizice precedente rămân NE.

| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| W05 | 15 citiri la aproximativ 2 s: aceeași rețea activă Android, validare internet, RSSI valid/min/max, lipsă semnal, schimbare conexiune, VPN, oprire, ON_PAUSE și revenire fără repornire | NE |
| W06 | Grilă 12 puncte: selectare, denumire, citire reală, înlocuire, ștergere individuală/toate, culori și text, punct nemăsurat, font mare/listă, fără coordonate sau interpolare | NE |
| W07 | Test extern: informare IP și trafic, acord explicit, Wi-Fi activ fără VPN la deschidere, browser indisponibil, revenire, fără INTERNET în manifest; verificare manuală a rețelei folosite în browser | NE |
| W08 | Introducere manuală download/upload/latency/jitter, virgulă/punct, câmp gol/invalid, ștergere, raport distinct nevalidat, fără concluzie de defect din rezultate externe | NE |
| W09 | Raport sesiune: rezumat stabilitate complet/parțial, min/max acoperire, recheck când citirile arată schimbare sau pierdere validare; 15 teste, RO/EN, accesibilitate și regresie | NE |

Motorul nativ autorizat de măsurare a vitezei rămâne neimplementat; browserul este o soluție intermediară. Nu declara testul Wi-Fi complet validat.

## 18. Consolidarea raportului celor 15 verificări — 02.12.2026
Candidat nativ `4c19db1ebc507585dd3a9ecb062f210b0e7a5d28`. Toate verificările fizice precedente rămân NE.

| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| Q01 | Raport cu șase stări distincte, număr intrări versus criterii observate, total 15, filtre inclusiv rezultate zero, ordine reverificare/incomplet/neefectuat/sărit/indisponibil/observat | NE |
| Q02 | Sugestie următorul test, alegere manuală, înregistrare individuală, integrare cu ghidul și revenire la raport; nicio certificare | NE |
| Q03 | Reverificare înlocuiește doar intrarea selectată la confirmare; anulare/Înapoi păstrează rezultatul vechi, confirmare înainte de ștergerea sesiunii, continuare din meniu fără ștergere | NE |
| Q04 | Metode, limite și recomandări specifice tuturor testelor; rezultate externe Wi-Fi distincte, inclusiv nevalidate; orientare second-hand spre ghid și confidențialitate | NE |
| Q05 | Font mare, ecrane mici/landscape (inclusiv spațiul util touch/display/multitouch cu noul footer), TalkBack, navigare, fără salvare/export/transmisie, fără schimbări de permisiuni | NE |
| Q06 | Repetare/anulare în timpul camerei, microfonului și GPS, ieșire în fundal; oprire resurse conform testelor anterioare; raport nu preia date brute | NE |

## 19. Audit general — corecție lifecycle senzori și accesibilitate, 02.12.2026
Candidat `7292699b3c44449237e3faf33409af8e963d7547`, CI nou neconfirmat.
| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| A01a | Pornește citirea senzorilor, oprește, repornește de cel puțin trei ori; valori noi și stări de înregistrare coerente | NE |
| A01b | Citire activă, Home/recente/Setări și revenire: listener oprit, fără repornire automată; numai acțiunea utilizatorului reia citirea | NE |
| A01c | Ieșire/repetare/sărire și rotație în timpul citirii; callback-urile tardive nu modifică rezultatul altui test | NE |
| A03a | TalkBack anunță selecția observațiilor la afișaj/difuzor/vibrație; selecția unică, font mare, ambele limbi | NE |
| A07a | Ieșirea din secțiune și recrearea activității: verifică avertismentul și pierderea documentată a raportului, fără persistență implicită | NE |
| A08a | Touch/display/multitouch la font mărit, orientare orizontală și ecran mic: suprafață de test utilă și controale accesibile | NE |
| A06a | Inspector notificări: consimțământ, metadate locale, revocare acces, limita istoricului, ștergere și relansare; fără titlu/conținut | NE |
| A11a | Trasee Home/second-hand/confidențialitate/backup/teste, Înapoi și restaurarea stării; fără dialoguri informative suprapuse | NE |

Auditul general: `docs/foniwise/general-integration-audit.md`. A02, A12, A13 și alte remedieri deschise necesită teste dedicate după implementare. Nu marca PASS înainte de verificare.

## 20. Audit general — A02, acoperirea scanării de securitate, 02.12.2026
Candidat `7515b50b6786d17dbb537ec33300b8fec4a84977`, CI neconfirmat.
| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| A02a | Scanare normală: opt categorii, stări de acoperire distincte, rezultate pozitive și avertismente corecte; absența unei configurări nu certifică siguranța telefonului | NE |
| A02b | Citire permisă/refuzată/indisponibilă, AppOps DEFAULT/FOREGROUND/ERRORED, manager absent și listă parțială; simulări controlate/instrumentare de test, fără schimbări periculoase ale telefonului | NE |
| A02c | Inventar indisponibil, repetare scanare eșuată și reușită: nu se prezintă vechiul rezultat drept actual, fără excepție brută în UI | NE |
| A02d | Ghid confidențialitate: stări și avertismente concordante cu ultima scanare; permisiuni agregate vs categorii speciale; fără solicitare hardware | NE |
| A02e | RO/EN, TalkBack, font mare, ecran mic, derulare, acces la Setări și revenire; nicio permisiune nouă | NE |
6 teste unitare adăugate în SecurityScanCoverageTest.kt, neconfirmate ca executate. Nicio validare fizică nouă.

## 21. Audit A12/A13/A03 — 02.12.2026
CI A01/A02 confirmat success, run 46908720196 și 46910561980. Candidat nou `8ff6c6903062b203a0957070f0d68c9eee86452c`, CI 46911851376 in_progress la verificare.
| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| A12a | Generator audio inițializare eșuată (simulare controlată): indisponibil, nu defect; repetare posibilă | NE |
| A12b | Comandă de redare respinsă => reverificare; comandă acceptată și observație manuală => clasificare corectă; pauză/ieșire oprește sunetul | NE |
| A13a | Accelerometru/giroscop axe X/Y/Z, unități explicate; lumină și proximitate, valori finite, RO/EN separator zecimal corect | NE |
| A13b | Senzor absent sau date invalide nu sunt contabilizate ca citire validă; oprire și repornire manuală | NE |
| A03b | TalkBack anunță selecția observațiilor Bluetooth, microfon, cameră frontală/spate; font mărit, orientare, RO/EN | NE |
Două teste unitare adăugate în FoniWisePhoneTestsTest.kt. Nicio validare fizică nouă.

## 22. Audit A07/A08 — 02.12.2026
CI A12/A13/A03 46911851376 confirmat success. Candidat `a8997121d30dd030ead8348ece06c2efa8d8bac0`. 
| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| A07b | Meniu fără rezultate: ieșire fără dialog; cu rezultat înregistrat/sărit: Înapoi hardware și antet => confirmare; anulare păstrează toate intrările, confirmare ieșire le elimină | NE |
| A07c | Raport -> meniu -> raport și retest anulat păstrează intrările; reset sesiune cere confirmare distinctă; rotația/procesul pot pierde datele, mesaj clar | NE |
| A08b | Touch, display, multitouch în mod normal și compact: comutare comenzi/suprafață păstrează progresul, fără scroll pe suprafața tactilă | NE |
| A08c | Display compact: selectarea culorii ascunse nu crește numărul de culori; suprafața afișată cu dimensiune pozitivă crește numărul numai pentru culoare nouă | NE |
| A08d | Ecran mic/landscape, font 100/130/200%, TalkBack, footer scrollabil: toate comenzile accesibile, suprafață de test utilă | NE |
| A08e | Multitouch: punctele curente dispar la ascunderea suprafeței, maximul se păstrează până la reset; testare reală a evenimentelor | NE |
Două teste unitare adăugate pentru criteriul de confirmare și pragul compact, nu teste UI. CI nou: [{"id":46913161270,"status":"in_progress","conclusion":null}].

## 23. Audit A09 — 02.12.2026
Candidat `9650288ad6872a45e8e812ebe84290b7efdaea2f`. CI anterior A07/A08 46913161270 success confirmat.
| ID | Verificare RO/EN | Rezultat |
|---|---|---|
| A09a | V06: 4/6/8 cifre, grafic logaritmic, combinații și selecție, comparație HTML/SVG/Android | NE |
| A09b | V49: trei moduri, șase categorii, înainte/după, copii online, reset simulare, fără operațiuni reale | NE |
| A09c | V50: opt stări, recuperare permisă doar cu copie disponibilă, reset și fără acces la fișiere reale | NE |
| A09d | Lățimi 320/360/412 px, font mărit, contrast, TalkBack, stări și reset; fidelitate față de arhive | NE |
Browser-audit extins pentru V49/V50 HTML și V06/V49/V50 SVG, execuție Chromium neconfirmată, capturi neinspectate. Fără validare fizică nouă.

### Confirmare web A09 — 02.12.2026
CI 46915357551/job 143581724362 confirmat success, 682/682 (300 HTML și 382 SVG). Artefact 15625665154: 2030 PNG, report.json failures=[], CRC și SHA-256 confirmate; 200 capturi V06/V49/V50 inspectate în planșe, 12/12 reseturi V49/V50 identice pixel cu pixel. Rezultatele A09a–A09d rămân NE pentru testele fizice; auditul web nu le înlocuiește. Urmează A04; fără modificări grafice sau Android.

## 24. A04 — poarta de distribuție Google Play, 02.12.2026
| ID | Verificare înainte de distribuție | Rezultat |
|---|---|---|
| A04a | Stabilirea eligibilității reale QUERY_ALL_PACKAGES, declarație și dovezi, sau alegerea variantei cu vizibilitate limitată; aprobarea Google Play dacă se păstrează | NE |
| A04b | În varianta limitată: rezultate parțiale explicite, inclusiv 0 pachete vizibile, fără falsă reasigurare; regresie etichete și ghiduri | NE / condiționat |
| A04c | Migrare compileSdk/targetSdk 36 și toolchain compatibil; build, unit tests, audit manifest; minSdk păstrat | NE |
| A04d | Android 16 insets, Înapoi, ecrane mari; Android 14/A13, API26, RO/EN, accesibilitate, funcții și date păstrate | NE |
| A04e | Release AAB, semnare/continuitate certificate, versionCode, suport 16 KB și dependințe native | NE |
| A04f | Verificare date/SDK/transferuri, politică publică și în aplicație, Data safety, informare și retenție după A05/A06 | NE |
| A04g | Cerințe de testare/distribuție aplicabile contului Play și revizuire finală | NE |
Analiză documentară A04 efectuată; nu reprezintă aprobarea distribuției.

## A05 — retest explicit permisiuni și resurse, 02.12.2026
| ID | Test fizic/integrare A05 | Rezultat |
|---|---|---|
| A05a | Android 12+ Bluetooth refuz/acord: nicio citire la acord; apăsare repetată în RESUMED; revocare/retest, lipsă hardware | NE |
| A05b | Microfon refuz, acord unic, permanent, revocare în captură/redare/clip în așteptare: stop, clip eliminat, UNAVAILABLE dacă refuz detectat | NE |
| A05c | Microfon Home/Back/lock/rotație, ieșire în timpul capturii/redării, reluare fără repornire automată; indicator microfon și lipsă fișiere audio | NE |
| A05d | Ambele camere refuz/acord/revocare, blocare cameră din Android, timeout, stop în timpul inițializării, navigare rapidă; nicio redeschidere tardivă | NE |
| A05e | Camere Home/Back/lock/rotație, indicator acces și eliberare resursă, fără foto/video generate; reluare numai explicită | NE |
| A05f | GPS refuz/aproximativ/precis, revocare/stop/timeout/Home, poziție simulată, fără coordonate în raport sau fișiere | NE |
| A05g | Verificare trafic, stocare, acord scanare, scanare autorizată întreruptă, inspector distinct A06, Wi-Fi extern distinct A10 | NE |
| A05h | Build, teste unitare, audit manifest candidat 8b731f1a537222942f685f869959e885114a860a | NE — nicio rulare confirmată la verificare |
A05 static efectuat; nicio validare fizică declarată.

## A06 — criterii propuse de validare Inspector notificări, 02.12.2026
| ID | Test A06 propus | Rezultat |
|---|---|---|
| A06a | Limita 100 evenimente, ordonare, invalid/future, expirare la limita temporală aprobată și purjare persistentă | NE |
| A06b | Acord/refuz acces special, metadate exclusiv packageName/postTime, fără extras și propriul pachet exclus | NE |
| A06c | Revocare efectivă: stop/clear la detectare, reactivare fără istoric vechi; deconectare temporară distinctă | NE |
| A06d | Ștergere manuală confirmată/anulată; noi evenimente după clear numai cât accesul rămâne activ | NE |
| A06e | Fundal, Home, kill/restart, reboot, schimbare oră; purjare la reluare, informare transparentă și fără promisiune de ștergere exactă când procesul nu rulează | NE |
| A06f | RO/EN, accesibilitate, fereastră 15 min și prag 5 fără diagnostic malware; audit stocare și manifest final | NE |
A06 analiză preliminară, implementare neîncepută; A05 CI neconfirmat. Perioada de 24h propusă, nu aprobată încă.

### Standard permanent — confidențialitatea Inspectorului notificărilor (A06), 02.12.2026
Regula 100 evenimente/24h și ștergere la revocare detectată aprobată explicit. A06a–f rămân NE, inclusiv limita exactă a ferestrei, purjarea persistentă, deconectare temporară vs revocare, reacordarea accesului, informare RO/EN și ștergerea manuală. Implementare amânată până la CI A05 confirmat.

### A06 — implementare și validare parțială, 02.12.2026
A05h: PASS pentru compilare și unit tests, workflow 46925247471/job 143618029451; audit manifest/semnătură separat al candidatului și A05a–g fizic NE. A06a: codec JVM 6/6 PASS (blob verificat), persistență și integrare NE. A06b–f NE. Candidat A06 a716c5f9fab6dd8123d9af0731f1f3b9cf80aeb5, Gradle CI neconfirmat. Retest explicit: revocare și reacordare fără detectare intermediară, deconectare temporară, acces necunoscut, snapshot la refresh, expirare 24h inclusiv limită și scriere asincronă. Fără declarare test fizic.

## A10 — criterii propuse de integrare test nativ, 02.12.2026
| ID | Criteriu A10 (condiționat de aprobarea integrării) | Rezultat |
|---|---|---|
| A10a | Furnizor autorizat, cost/limită trafic, licență, informare IP și condiții de date aprobate | NE |
| A10b | INTERNET și audit izolare date; acord per test, TLS, domenii autorizate, fără identificatori inutili | NE |
| A10c | Network Wi-Fi original validat, fără VPN/fallback mobil; anulare la pierdere/rețea schimbată | NE |
| A10d | Buget bytes, deadline, timeout, anulare și cleanup, server indisponibil, măsurători valide/limitate | NE |
| A10e | Debite/latență/jitter reale definite, rezultate native vs manuale, fără diagnostic sau scor fals | NE |
| A10f | Teste fizice, trafic și persistență, RO/EN, accesibilitate, Data safety și politica înainte de release | NE |
A10 analiză documentară fără implementare. A06 CI încă neconfirmat. Funcția locală și browserul existent rămân neschimbate.

### Decizie permanentă A10 — test de viteză fără costuri, 02.12.2026
Strategie aprobată: A10a–f condiționale pentru motorul nativ, amânate dacă nu există soluție autorizată, sustenabilă și fără costuri. Nu blochează FoniWise 1.0 cu analizorul local + test browser existent; nu sunt declarate PASS. Testarea fizică a variantei existente rămâne NE și obligatorie. Nu se adaugă INTERNET, nu se contractează servicii sau costuri. A06 CI încă neconfirmat.

## A11 — criterii propuse de validare navigare și sesiune, 02.12.2026
| ID | Criteriu A11 | Rezultat |
|---|---|---|
| A11a | Back sistem și săgeată echivalente pe scanare, Inspector, dicționar, performanță și bibliotecă, inclusiv rădăcini și dialoguri | NE |
| A11b | Second-hand → pregătire resetare → backup → revenire exactă; hardware/privacy/backup și ghiduri independente; scroll și nivel | NE |
| A11c | Rotație/recreate cu raport parțial sau complet; păstrare în memorie a rezultatelor înregistrate, fără pornire automată hardware | NE |
| A11d | Rotație în fiecare tip de test activ, anulare, retest și sesiune nouă; cleanup și rezultat anterior păstrat | NE |
| A11e | Process death, revenire, fără rezultate inventate sau persistență de date sensibile; scanare întreruptă, consimțământ, limbă | NE |
| A11f | TalkBack, semantică selectată, font mare, landscape/split-screen, gesturi, scroll și accesibilitate RO/EN | NE |
A11 analiză statică, remediere neîncepută; A06 CI încă neconfirmat.

### A11 — aprobare explicită și verificare locală suplimentară A06, 02.12.2026
A11a–f: criterii aprobate explicit, implementare și testare NE până la CI A06. A06a: verificare suplimentară Kotlin/JVM 7/7 PASS, blob 77651317fcd6954d6e0f88b336cd7043b1db97fd identic; nu Gradle/JUnit Android, persistență/serviciu/UI NE. A06 CI neconfirmat.

### A06 — confirmare CI prin capturi GitHub furnizate de titular, 02.12.2026
A06: FoniWise Android test APK #598, commit a716c5f, bifă verde în captura titularului, 1m55s; #599–614 succes vizual. CI confirmat la nivel de workflow, detalii job/artefact neaccesibile prin conector. A06a: codec 7/7 local deja consemnat, persistență/serviciu/UI fizic NE; A06b–f fizic NE. A11 aprobat, implementare neîncepută.

### A11 — candidat implementat, validare restantă, 02.12.2026
Candidat d86a70c692eb3f89a4d28597c6e96adcc5ee38cd: A11a/b/c/d/f intervenții în cod, 3 teste unitare noi neexecutate, CI neconfirmat; toate testele fizice A11a–f NE. A11e: raport hardware fără persistență permanentă, scanare sensibilă rămâne temporară; avertisment specific la recreare în timpul scanării restant. Retest explicit rotație în fiecare tip de test, rezultate înregistrate/skip, anulare retest, ieșire/confirmare și nouă sesiune, proces ucis, Back/ghiduri/scroll, TalkBack. Nu declarăm PASS.

### Stabilizare finală FoniWise 1.0 — decizie aprobată și prevalidare A11e, 02.12.2026
A06 #598/run 46930435778/job 143637276019 confirmat direct success pentru candidat a716c5f; unit tests/build/verify/upload success, artefact 15632957642 disponibil. A06 fizic NE. A11 CI neconfirmat, A11e corecție proiectată: indicator de stare fără date de scanare, mesaj întrerupere/rezultat pierdut, fără reluare automată; toate A11a–f fizic NE. Stabilizare 1.0 aprobată, fără extinderi majore.

### A11e — implementare, validare restantă, 02.12.2026
A11 #618 run 46935344827/job 143655366689 success direct și capturi, APK artifact 15634983621. A11e candidat 16b4dd460bfae240810b3e7b3260f4c69607d138: helper de stare 13/13 Kotlin/JVM local, două teste JUnit noi neexecutate în Gradle, CI neconfirmat. Toate A11a–f fizic NE. A11e retest explicit scanare activă la recreare, rezultat anterior pierdut, eșec distinct, cold start fără stare, revenire din Setări, pornire manuală și RO/EN; nu se salvează raportul.

### Candidat consolidat pentru retest fizic — 02.12.2026
Candidat de cod de referință 16b4dd460bfae240810b3e7b3260f4c69607d138, debug 0.7.3-rc1 versionCode10; #629 CI success confirmat vizual, 1m56s, detaliile job/artefact încă neaccesibile prin conector. Actualizările de documente nu schimbă codul. Domeniu 57 lecții × 2 limbi × 2 niveluri = 228 variante, 50 concepte și 15 verificări. Toate criteriile fizice din matrice rămân NE până la execuție efectivă; A04 poartă distribuție, A10 nativ condițional/amânat, nu PASS. Înainte de instalare se confirmă exact candidatul, artefactul și compatibilitatea certificatului cu instalarea existentă; fără dezinstalare, ștergere date sau ocolirea Play Protect. Urmează auditul binar și pregătirea retestării.

### Audit binar candidat de retest — 02.12.2026
SAFEGUARD #682 run 46951307905/job 143713036993, merge temporar b6db5c7 cu tree identic head 72ca6319 și cod identic 16b4dd4; APK 23629268 bytes SHA256 6ca02437a173b01e6b7486c9318af3811d680f860213ebbfc20642a1bea1d5a4, integritate locală CRC/SHA PASS, semnătură v2 verificată în CI, certificat debug SHA256 19e0e6f808b250f2cc33826b03bfad1714c8d7eb81107b657811978206e14bfc. 10 permisiuni conforme raportului, fără INTERNET. 12/12 .so p_align și offset ZIP 16KB static favorabile, release NE. Certificat instalare A13 necomparat; nu se instalează APK CI ca actualizare până la verificare, fără dezinstalare/ștergere date. Toate testele fizice rămân NE; A04 distribuție deschisă.

### Actualizare terminologie înaintea retestării — 02.12.2026
Candidat 9921d104a72ac97423470b0bb7116b57f49d544b; titlu Verificarea telefonului / Phone check, recomandări generale, transfer condiționat; 3 fișiere text RO/EN, fără logică nouă. CI #637 și #686 in_progress la verificare, audit binar nou NE. Retest titlu card și ghid, raport, lecția resetare în ambele limbi, text la font mărit, Back și subghiduri, fără pierderea avertismentelor FRP/backup. Toate testele fizice rămân NE. Testarea fizică și eventualele remedieri preced pregătirea Play conform aprobării titularului.

### Confirmare CI — terminologie generală, 03.12.2026
Candidat 9921d104a72ac97423470b0bb7116b57f49d544b: CI #637 (46962000494) și #686 (46962018617) completed/success, verificat direct. Audit semnătură și permisiuni CI success, verificare locală noului binar și testare fizică NE. Termenii RO/EN verificați în sursă, randarea fizică rămâne NE. Testarea fizică precedă pregătirea Play.

### Retest fizic A13 — observație test tactil, 03.12.2026
Titularul a compilat local candidatul de test după instalarea resursei oficiale Nunito Sans conform tools/install_nunito_sans.sh (descărcare 557,8 KB); captura BUILD SUCCESSFUL în 48s. Avertismente de deprecări pictograme și condiție mereu true, fără eroare blocantă. APK instalat copiat prin adb pull, instrument apksigner din build-tools 36.0.0; capturile confirmă certificate identice SHA-256/SHA-1/MD5 între APK instalat și noul APK local. Titularul a ales Run din Android Studio; raportul său ulterior indică utilizarea testului tactil, fără captură explicită a rezultatului instalării sau a versiunii postinstalare; F01 încă neînchis. Observație utilizator: toate pătrățelele devin verzi, dar aplicația nu înregistrează reușita și cere repetare. Retest tactil: problemă raportată, cauză NE, nu PASS. Recitit FoniWisePhoneTests.kt blob f3b8bd0e487a97986774e2d504b2292837ae530f: TouchCheck publică touched.size prin SideEffect, criteriu e.count==48 => OBSERVED, înregistrare explicită prin finish/session.record la butonul Înregistrează; PhoneCheckReport afișează Repetă verificarea chiar și la OBSERVED, eticheta pozitivă Rezultat observat. Posibilă ambiguitate UX, nu dovadă că rezultatul se pierde după înregistrare. Urmează confirmarea acțiunii finale și stării/numărului raportat (48/48, Rezultat observat sau altă stare) din captură; propunere clarificare reușită a criteriului și înregistrare, opțiune repetare clar voluntară, fără diagnostic absolut sau autoavansare neaprobată. Se investighează și celelalte 14 teste pe baza observațiilor reale. Nicio modificare de cod în această intervenție; pregătirea Play rămâne după testarea fizică și remedieri.

### Retest fizic A13 — defect de transmitere a dovezii și corecție, 03.12.2026
Dovezi capturi 09:42: tactil 48/48 verde, raport 1/15 înregistrate dar 15 neefectuate/0 observat, sugestie tactil; FAIL de integrare raport pe candidatul anterior. Candidat d83423c03ef698ccab94efc7197b88ca0dd98922 corecție publicare dovezi tactil/afișaj/multitouch/senzori; CI #648/#696 in_progress. Retest 48/48, 47/48, reset, individual/ghidat, raport/sugestie; 5 culori și observație, multitouch/reset, senzori start/citire/stop. Toate rezultatele fizice pentru noul candidat NE.

### Confirmare CI și audit static al celor 15 verificări — 03.12.2026
Candidatul d83423c03ef698ccab94efc7197b88ca0dd98922 confirmat în GitHub Actions: FoniWise Android test APK #648/run 47060538253/job 144094622138 completed/success (teste unitare, build, verificare și upload; artefact 15696759731, neexpirat la verificare); SAFEGUARD Android Debug APK #696/run 47060546337/job 144094646644 completed/success (build, teste unitare, audit semnătură/permisiuni și upload; artefact APK 15697556528, raport 15697417507, neexpirate la verificare). Artefactele nu au fost descărcate și binarul nou nu a fost verificat independent local. Compare candidat→ramură înaintea consemnării ahead 3/behind 0, numai checkpoint/audit/matrice, fără cod nou. Toate testele fizice ale candidatului rămân NE.

Retest suplimentar planificat (NE): camere — flux, observație, întrerupere/revenire, oprire, refuz și revocare permisiune, ambele direcții; microfon — înregistrare, redare completă, oprire și eliminare clip, trecere fundal, refuz/revocare; GPS — poziție reală, lipsă semnal, 60s, oprire, refuz/aproximativ și fundal; Wi-Fi — citire, monitorizare, serie completă/parțială, întrerupere, date externe voluntare; toate testele — înregistrare imediată versus după finalizarea citirii, următorul test, anulare, Back, rotație și repetare fără contaminarea dovezii. Raport — intrări versus stări, filtre, 15/15, opțiunea voluntară de repetare. Rezultate fizice încă NE.

Se păstrează 57 lecții, 50 concepte, 15 verificări, RO/EN, Home, Canva, main, manifest, HTML/SVG și strategia A10 fără costuri. Nicio modificare de cod în această etapă; nu s-au rulat noi teste locale sau fizice. Retestul tactil 48/48, 47/48, reset și raport rămâne obligatoriu, alături de restul verificărilor și accesibilitate/stabilitate. Play numai după testarea fizică și remedieri.

### Observație fizică A13 — difuzor și ordinea recomandărilor, 03.12.2026
Titularul transmite două capturi la 13:33, în autobuz: pagina Difuzor indică «Comanda de redare a pornit», opțiunea «Nu am auzit sunetul» selectată; raportul arată 2/15 intrări, Necesită reverificare 1, Neefectuat 14, Rezultat observat 0, următoarea verificare sugerată Difuzor. Confirmă că observația negativă este reflectată în raport, nu dovedește defect hardware sau redare audibilă. Versiunea exactă instalată nu este confirmată prin aceste capturi; nu atribuim retestul candidatului d83423c. Titularul menționează zgomotul ambiental din autobuz. Recitit FoniWisePhoneTests.kt blob 3957832694918543714509b0a05bb4238157eb29: SpeakerCheck ToneGenerator STREAM_MUSIC, nivel relativ 35, TONE_PROP_BEEP 1000 ms, startTone acceptat nu certifică sunetul; phoneCheckStatus(2) observation==1 => REVIEW. phoneReportPriority pune REVIEW înainte de INCOMPLETE/NOT_DONE, phoneReportNext alege primul diferit de OBSERVED, deci recomandarea repetată este conform logicii actuale, nu defect demonstrat de transmitere sau blocare. Back din raport ori filtrul Neefectuat permit alegerea altui test. Propuneri UX, încă neaprobate/neimplementate: acțiune separată de continuare cu următoarea componentă neefectuată, repetare voluntară și revenire la reverificări la final; ton de circa 3 secunde la volum confortabil, fără creștere automată a volumului. Retest difuzor în liniște, cu rutare audio corectă, volum media adecvat și verificarea rezultatului pozitiv/negativ/incert. Observație fizică negativă consemnată, nu PASS sau diagnostic; celelalte teste rămân de validat. Nicio modificare de cod, grafică, manifest, Home, Canva, main sau arhive HTML/SVG. 57/50/15, RO/EN păstrate.

### Difuzor — durată și nivel audio aprobate, 03.12.2026
Titularul aprobă explicit ton de 3 secunde și puțin mai puternic. Modificare limitată la SpeakerCheck în FoniWisePhoneTests.kt, commit 02e7a2fd05b521c8d4e4a66340dc2f020dc7dfed, blob dea26eedc0d7a03ba2fc7fb28341c44f0d524090, recitit identic. Documentația oficială Android ToneGenerator (https://developer.android.com/reference/android/media/ToneGenerator) indică TONE_PROP_BEEP cu durată intrinsecă 35 ms; înlocuit cu TONE_DTMF_5 continuu, startTone(..., 3000), pentru semnal de aproximativ 3 secunde. Nivel relativ al generatorului 35→50 din 100 (alegere moderată de implementare, nu măsurătoare dB și nu modificare automată a volumului media Android). Texte RO/EN actualizate. STREAM_MUSIC, pornirea manuală, oprirea la ON_PAUSE și eliberarea resursei la ieșire, observațiile și criteriile de raport păstrate. CI FoniWise Android test APK #659/run 47098013939 in_progress la verificare; execuție PR pentru candidat încă neidentificată, compilarea și testele noului candidat neconfirmate. Retest fizic NE: durată audibilă aproximativ 3s în liniște, nivel confortabil, rutare media, oprire la ieșire/fundal, reîncercare, confirmări pozitiv/negativ/incert și raport. Nu atribui lipsa sunetului anterior exclusiv bipului scurt sau defectului hardware. Ordinea recomandărilor și celelalte propuneri UX rămân separate, neaprobate în acest mesaj și nemodificate. 57/50/15, Home, Canva, main, manifest, HTML/SVG intacte; fără funcționalități noi.

### Observație fizică A13 — vibrații, 03.12.2026
Titularul transmite capturi la 13:39: pagina Vibrații indică «Android a acceptat solicitarea», opțiunea «Nu am simțit vibrația» selectată; raport 3/15 intrări, Necesită reverificare 2, Neefectuat 13, Rezultat observat 0, următoarea verificare sugerată Difuzor. Observația negativă este reflectată în raport; nu dovedește o defecțiune a motorului și nu confirmă versiunea exactă instalată. Recitit FoniWisePhoneTests.kt blob dea26eedc0d7a03ba2fc7fb28341c44f0d524090: VibrationCheck utilizează View.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS), impuls dependent de implementarea Android și setările haptice, fără durată controlată; accepted nu dovedește vibrație percepută; observation==1 => REVIEW. Manifest blob a51fb5b96dee3dfb33da863b2f38c8274e097d56 nu conține VIBRATE. Conform Android Developers https://developer.android.com/develop/ui/views/haptics/haptics-apis și https://developer.android.com/develop/ui/views/haptics/haptic-feedback, VibrationEffect necesită VIBRATE în manifest. Propunere pentru aprobare: test dedicat motorului, hasVibrator, efect limitat la aproximativ 3s cu amplitudine implicită, fără modificarea setărilor sau ocolirea preferințelor sistemului, pornire manuală, cancel la pauză/ieșire, confirmări existente RO/EN, indisponibil distinct de observație negativă, revizuire audit permisiuni și teste. Nicio schimbare de cod/manifest până la aprobare explicită. Retest în condiții potrivite, inclusiv preferințe haptice, motor disponibil/indisponibil, oprire, raport. 57/50/15, Home, Canva, main și arhive vizuale păstrate.

### Vibrații — test dedicat și permisiune aprobate, 03.12.2026
Titularul aprobă explicit adăugarea permisiunii normale android.permission.VIBRATE și testul continuu de 3 secunde. Candidat atomic ac56af9bf0f83591f184ba7b6593c2724a018dce, tree e6198ad5500cafa5e5ce9024dbb899492c5c678a, părinte 6efadace69a1e11506e530437075993d151bac46, exact 3 fișiere: AndroidManifest.xml blob 6bd5ec2e36b93a1d2ba72ef1314b5ff70f6fd0ee (+2), FoniWisePhoneTests.kt blob b7842b9368953d2bfa8bbe1eb4a3f35d7e387f0a (+63/-22), FoniWisePhoneTestsTest.kt blob c73a25f65d7758e1831a35ffae0a00c0981eae34 (+11). Compare verificat, toate cele 3 fișiere recitite identic pe ramură. Manifest: 10 permisiuni proprii, față de 9 anterior; singura adăugare VIBRATE, fără INTERNET, fără permisiune runtime nouă, fără acces date personale. Numărul permisiunilor APK după merge manifest rămâne de verificat în auditul binar (se așteaptă 11 incluzând permisiunea internă anterioară). Decizia actualizează inventarul A04/A05 și documentația distribuției; nicio modificare la workflow-ul de audit. VibrationCheck folosește VibratorManager.defaultVibrator pe API31+ și VIBRATOR_SERVICE pe API26–30, hasVibrator, VibrationEffect.createOneShot(3000L, DEFAULT_AMPLITUDE), numai la apăsare și în RESUMED, fără repetare automată, fără modificare setări sau atribute de alarmă. Cancel la ON_PAUSE și onDispose și înaintea unei noi încercări dacă a fost solicitată vibrație. Raport: vibrationUnavailable separă UNAVAILABLE de REVIEW; comanda trimisă nu confirmă fizic vibrația, OBSERVED cere confirmare manuală pozitivă. RO/EN actualizate în descriere, pagină și raport; confirmările și aspectul existente păstrate. Test JUnit nou pentru indisponibil/negativ/pozitiv/incert/comandă nereușită și izolare față de difuzor; 39 metode @Test în fișier, număr de cazuri executate încă neconfirmat. Surse Android: https://developer.android.com/reference/android/os/Vibrator și https://developer.android.com/reference/android/os/VibrationEffect. Candidatul anterior difuzor 02e7a2fd: CI #659 run 47098013939 completed/success verificat direct; fizic NE. Candidatul nou: #667 run 47098771913 și #709 run 47098782390 in_progress la verificare, compilare/teste/audit binar încă neconfirmate. Retest fizic NE: 3 secunde, perceptibilitate, setări Android, indisponibil, repetare, oprire la ieșire/fundal, observații și raport. Fără modificare ordinii recomandărilor, Home, Canva, main, HTML/SVG, fără extinderea 57 lecții/50 concepte/15 verificări; RO/EN păstrate.

### Observație fizică A13 — senzori și claritatea instrucțiunilor, 03.12.2026
Titularul transmite capturi la 13:43 și spune că nu înțelege ce trebuie urmărit. Citire activă: accelerometru X 0,08/Y 1,55/Z 9,38 m/s², proximitate 5,00 cm; giroscop și lumină «Neraportat de Android». Raport 4/15 intrări, REVIEW 3, NOT_DONE 12, OBSERVED 0; față de capturile precedente REVIEW +1, NOT_DONE -1, indicând posibilă neconcordanță a dovezii senzorilor (nu avem detaliul cardului Senzori sau identificarea exactă a APK instalat). Nu se afirmă defect hardware, schimbare a valorilor sau eșec al candidatului corectat. Recitit FoniWisePhoneTests.kt b7842b9368953d2bfa8bbe1eb4a3f35d7e387f0a: criteriu 4 OBSERVED dacă attempted și count==available>0; prima citire validă publicată direct prin corecția d83423c. În acest caz, dacă Android raportează doar doi senzori și ambii transmit valori valide, raportul așteptat este 2/2 disponibili, nu 2/4 ca eșec. Retest pe candidat nou: mișcare/înclinare accelerometru, apropiere/îndepărtare mână pentru proximitate, valori variabile și raport detaliat, oprire, reset, RO/EN. Propuneri de clarificare UX pentru aprobare: instrucțiuni individuale cu acțiune și reacție așteptată, indicator per senzor (citire primită/așteptare/neraportat/indisponibil), sumar disponibil vs citit și explicație că citirea nu certifică precizia; eventual observație manuală a variației separată de criteriul actual. Nu schimbăm criteriul, grafica sau codul fără aprobare. 57/50/15, Home, Canva, main, manifest și HTML/SVG nemodificate în această intervenție.

### Retest senzori A13 — variația valorilor și specificațiile modelului, 03.12.2026
Titularul confirmă că la mișcare/rotire numai accelerometrul își schimbă valorile; proximitatea rămâne 5 cm, giroscopul și lumina nu furnizează valori. Accelerometru: reacție observată de titular; proximitate: citire prezentă, variație neconfirmată; ceilalți doi senzori: neraportați de Android, nu defect demonstrat. Specificații oficiale Samsung pentru SM-A137F (https://www.samsung.com/ro/business/smartphones/galaxy-a/galaxy-a13-white-128gb-sm-a137fzwkeue/) listează accelerometru, amprente, geomagnetic, Virtual Light Sensing și Virtual Proximity Sensing; nu listează giroscop. Funcțiile virtuale pot să nu expună o citire standard utilizabilă în test sau să nu reacționeze ca un senzor fizic dedicat; nu presupunem algoritmul exact ori defect. Propunere de retest separat: acoperire/descoperire în zona frontală și verificarea stingerii/reaprinderii ecranului la apropierea/îndepărtarea de ureche în timpul unei convorbiri obișnuite, fără difuzor activ. Recitit FoniWisePhoneTests.kt b7842b9368953d2bfa8bbe1eb4a3f35d7e387f0a: criteriul actual verifică recepția de valori valide de la senzorii disponibili, nu variația sau precizia. Propunere UX pentru aprobare: separare citire primită/reacție observată/neraportat/rezultat neclar, instrucțiuni individuale și mențiune senzori virtuali; nu clasificăm automat o valoare constantă ca defect. Eventuală schimbare a criteriului de raport necesită acord distinct. Nu modificăm cod, manifest, grafică, Home, Canva, main ori arhive; 57/50/15 și RO/EN păstrate. Versiunea instalată exactă și retestul candidatului nou rămân neconfirmate.

### Senzori — instrucțiuni și variații individuale aprobate, 03.12.2026
Titularul aprobă îmbunătățirea educativă/practică și confirmă că proximitatea rămâne constantă indiferent de încercările sale. Nu se declară defect hardware. Candidat atomic 297735bd5d6be84795dba6e6f3b970db598f090f, tree 0fef22e8e60df02c9e2c0c54026f4be06505a4ef, părinte cdb061fc0a295d90559c36d23991f9cd341fced5. Exact două fișiere: FoniWisePhoneTests.kt blob 19ce8b0b56c55adb5458f20f556c81735ee8a34d (+96/-13), FoniWisePhoneTestsTest.kt blob eada3452bb01a4efbd41e7dc19c3586ea884d65a (+18); compare verificat și recitite identic pe ramură. SensorCheck păstrează cele patru tipuri, explicațiile, valorile brute afișate, pornirea/oprirea și eliberarea listenerului; adaugă instrucțiuni RO/EN pentru fiecare senzor disponibil, sumar disponibil/citit/neraportat/variație, stări distincte citire primită, variație detectată și reacție neconfirmată, explicații despre senzori virtuali. Variație orientativă calculată față de prima citire validă din încercarea curentă, pe oricare axă unde este cazul: praguri de implementare 0,3 m/s², 0,1 rad/s, 1 lx, 0,1 cm; explicit documentate în UI, nu praguri de diagnostic/calibrare. Variația odată detectată se păstrează până la o nouă citire; reset la pornire. Publicarea dovezii direct la prima citire validă și la prima variație detectată; raportul reține măști de disponibilitate/citire/variație, nu valori brute sau coordonate. Starea generală phoneCheckStatus(4) rămâne neschimbată (citiri primite de la senzorii disponibili), cu explicație explicită și detaliu individual în raport. Test JUnit nou: proximitate constantă vs 5→0, accelerație/giroscop/lumină, zgomot mic, date invalide, rezumat bilingv și păstrarea criteriului. 40 metode @Test în fișier, număr executat încă neconfirmat. Candidatul anterior vibrații ac56af9: #667/run 47098771913 și #709/run 47098782390 completed/success verificate direct; auditul binar detaliat și fizic NE. Candidatul senzori: #678/run 47100432317 și #717/run 47100440933 in_progress la verificare, compilare/teste neconfirmate. Retest fizic NE: A13 doi senzori disponibili conform observației, accelerometru variabil, proximitate constantă, ceilalți neraportați, sumar și raport individual; comparație cu aparate cu senzori fizici, pornire/oprire/reset, rotație, font mărit, RO/EN. Exemplul vizual din conversație nu este captură din APK. Nu modificăm Home, Canva, main, manifest, arhive HTML/SVG, ordinea recomandărilor sau alte teste; 57/50/15 păstrate.

### Observație fizică A13 — Multitouch, 03.12.2026
Titularul transmite capturi la 17:09 și consideră că Multitouch funcționează bine. Pagina arată «Acum: 0 · Maxim observat: 5», confirmând că interfața a detectat cinci atingeri simultane și eliberarea degetelor. Raportul arată 5/15 intrări, REVIEW 3, NOT_DONE 12, OBSERVED 0, celelalte stări 0; față de capturile senzorilor (4/15), numai numărul intrărilor a crescut. Posibilă neconcordanță de transmitere a maximului către raport, similară testului tactil; detaliul cardului Multitouch și identificarea exactă APK instalat lipsesc. Nu atribuim observația candidatului nou și nu certificăm limita tehnică a ecranului. Recitit FoniWisePhoneTests.kt blob 19ce8b0b56c55adb5458f20f556c81735ee8a34d: phoneCheckStatus(5), count>=2 => OBSERVED, count==1 => INCOMPLETE, count==0 => NOT_DONE; corecția d83423c publică direct maximum din eveniment prin rememberUpdatedState, inclusiv la reset. Pentru maximum 5 raportul așteptat este OBSERVED și maxim 5 după înregistrare. Corecția existentă nu necesită o modificare suplimentară înainte de retest; verificăm pe noul APK maxim 5, eliberare, reset, 1 vs >=2 atingeri și raport individual/ghidat. CI candidat senzori 297735bd5d6be84795dba6e6f3b970db598f090f: #678/run 47100432317 și #717/run 47100440933 completed/success confirmate direct; auditul binar detaliat, versiunea instalată și retestul fizic al candidatului nou rămân neconfirmate. Nicio modificare de cod/manifest/UX în această etapă; 57/50/15, RO/EN, Home, Canva, main, HTML/SVG păstrate. Următoarea verificare individuală: Încărcare, cu încărcător compatibil și citire explicită a stării.

### Observație fizică A13 — butoane de volum și amânarea încărcării, 03.12.2026
Titularul amână testul Încărcare deoarece se află la muncă fără încărcător; rămâne neefectuat, nu defect și nu se presupune înregistrarea stării SKIPPED. Capturi 17:13: Butoane de volum, test activ, Volum + și Volum − «Eveniment detectat», indicatorul media Android vizibil. Raport 6/15 intrări, REVIEW 3, NOT_DONE 11, OBSERVED 1, celelalte stări 0; față de Multitouch, +1 intrare și +1 OBSERVED, compatibil cu transmiterea corectă a rezultatului volum. Recitit FoniWisePhoneTests.kt blob 19ce8b0b56c55adb5458f20f556c81735ee8a34d: VolumeButtonsCheck publică direct masca evenimentelor prin callback actualizat; phoneCheckStatus(7) necesită attempted, available>0 și volumeMask and 3 == 3 pentru OBSERVED. Criteriul limitat fizic observat pozitiv pe instalarea existentă; versiunea exactă APK neconfirmată, cardul detaliat neprezentat, retest candidat nou rămâne necesar. Fără remedieri suplimentare la volum acum. Urmează Lanterna: pornire și oprire manuală din Setări rapide, confirmarea ambelor observații în aplicație, raport; nu îndrepta lumina spre ochi. Nicio modificare de cod, manifest sau interfață, 57/50/15 și RO/EN, Home, Canva, main, HTML/SVG păstrate.

### Observație fizică A13 — lanternă și mesaje contextuale, 03.12.2026
Titularul transmite capturi la 17:16: Lanterna afișează «Aprindere confirmată», «Stingere confirmată», «Rezultat observat»; raport 7/15 intrări, REVIEW 3, NOT_DONE 10, OBSERVED 2, celelalte stări 0. Față de butoanele de volum, +1 intrare și +1 OBSERVED, compatibil cu transmiterea corectă. Criteriul limitat manual este confirmat pe instalarea existentă, versiunea exactă neconfirmată; nu certifică intensitatea sau toate funcțiile blițului. Recitit FoniWisePhoneTests.kt blob 19ce8b0b56c55adb5458f20f556c81735ee8a34d: phoneCheckStatus(8) count==2, observation==0, attempted și available>0 => OBSERVED. Neconcordanță UX reprodusă în captură: pagina FlashlightCheck afișează necondiționat recheckAdvice(en,8) după rezultat, inclusiv recomandarea de service când rezultatul este pozitiv. În raport recomandările de reverificare sunt deja condiționate de status != OBSERVED; pe paginile Încărcare, Volum, Lanternă, Wi-Fi există apeluri necondiționate. Propunere pentru aprobare: afișare contextuală a sfaturilor de remediere în funcție de stare, confirmări finalizate mai vizibile (verde, păstrând semnul ✓ și dezactivarea pentru prevenirea repetării accidentale), păstrarea avertismentelor de siguranță și a limitelor verificărilor. Nu modificăm codul sau aspectul fără aprobare în această etapă. Retest pe noul candidat restant, inclusiv confirmări, rezultat negativ/incomplet, repetare și revenire din Setări rapide. Urmează Analizor Wi-Fi: citire stare, putere semnal, viteză legătură, frecvență, apoi stabilitate și acoperire; viteză internet externă opțională, fără trafic obligatoriu. 57/50/15, RO/EN, Home, Canva, main, manifest și HTML/SVG nemodificate.

### Retragerea aprobată a testelor Difuzor și Lanternă; reevaluare suplimentară — 03.12.2026
Titularul confirmă explicit eliminarea Difuzor și Lanternă și exprimă rezerve privind Vibrații, Butoane de volum, Camera frontală și Camera din spate, deoarece se pot verifica prin utilizarea obișnuită. Propunere pentru confirmare distinctă: retragerea și a celor patru verificări, păstrând 9 verificări cu valoare adăugată (Ecran tactil, Afișaj, Senzori, Multitouch, Încărcare, Wi-Fi, Bluetooth, Microfon, GPS). Evaluăm eventuala eliminare a permisiunilor CAMERA/VIBRATE și a codului/dependențelor aferente numai după aprobarea celor patru retrageri și verificarea tuturor celorlalte utilizări. Nu retragem încă cele patru. Implementată exclusiv decizia deja aprobată 15→13: candidat atomic d0ce694c7c7abebd887a2502d67293c23bb5f130, părinte 3735d674be387e50606f72637c69495548cb7377; FoniWisePhoneTests.kt blob 7a1a992509f7193af728015e0c06bdf134612df2 (+26/-137), FoniWisePhoneTestsTest.kt blob b51ecaafdea2bb82125287ecdd6658b9abebb361 (+25/-28). Compare exact 2 fișiere și recitire identică pe ramură. Identificatori stabili 0,1,3,4,5,6,7,9,10,11,12,13,14; pozițiile sesiunii și raportului sunt dense 0–12, mapate explicit la ID pentru clasificare, descrierea dovezii, sfaturi, limite, navigare și selectarea camerei. Scoase implementările independente, textele, ramurile de clasificare și testele specifice celor două funcții; istoricul rămâne în Git. Lista RO/EN, total 13, progresul ghidat și raportul reconciliate. Regresie pentru maparea vibrații/multitouch/volum/Wi-Fi/GPS, adaptate testele de raport și înlocuire. Microfonul și redarea locală păstrate, manifest nemodificat. CI #695/run 47148982414 queued la verificare, PR run încă neidentificat; compilare/teste fizice neconfirmate. Retest: enumerare 13 în ambele limbi, ghidat și individual, trecere peste fostele poziții, raport corect, repetare/skip/reset, cameră frontală/spate distincte și toate corecțiile anterioare ale testelor rămase. Retest difuzor/lanternă retras din scopul versiunii noi, observațiile istorice păstrate. Noua bază aprobată 57 lecții/50 concepte/13 verificări; 9 numai propunere. Home, Canva, main, HTML/SVG intacte. Aprofundarea baterie, senzori, Wi-Fi, GPS rămâne de definit și aprobat; nu introducem funcții doar pentru număr.

### Reducerea aprobată la 9 verificări și propuneri de valoare adăugată — 03.12.2026
Titularul aprobă explicit retragerea Vibrații, Butoane de volum, Camera frontală și Camera din spate, după retragerea Difuzor și Lanternă. Candidat atomic 57fc3b1475b816f888f453cb29981e960ff18a7b, tree f5ec8e68c5899fcb6d6741d659c9ac6a581caced, părinte 8267ddb7644fc84761b27f597c66435efc524008; compare exact 6 fișiere. Recitite identic pe ramură: FoniWisePhoneTests.kt 2e92d2742f6a24024e3a8ede039c14b27b36e964, FoniWisePhoneTestsTest.kt 74ad1eb0cb0d79ad3f93c8f856a3ca911e3d8993, MainActivity.kt c3fe9610313bb60ce5542620efeb609a3445d5e2 (numai import și observator de taste eliminați, Home neschimbat), AndroidManifest.xml 497b82f38c6d98e2f98a25dadd4a86b5be4f7070, app/build.gradle.kts 7dfd6fba19a4cbd2e3fab451e2c3ab545e3d014a; FoniWiseCameraChecks.kt eliminat, absență verificată în tree. Identificatori stabili activi 0,1,4,5,6,9,10,11,14: Ecran tactil, Afișaj, Senzori, Multitouch, Încărcare, Analizor Wi-Fi, Bluetooth, Microfon, GPS. Pozițiile dense 0–8 mapate în raport și navigare; liste RO/EN, total 9, teste unitare de regresie adaptate. Eliminare cod și teste specifice vibrații/volum/camere; materialele educative și istoricul Git rămân. Inventarul surselor Kotlin/Gradle/manifest din tree a fost consultat în loturi, fără alte utilizări identificate ale componentelor native eliminate. CAMERA și VIBRATE scoase din manifest, 8 permisiuni proprii rămase; CameraX (3 dependențe) și 3 features opționale de cameră scoase. Numărul permisiunilor în APK rezultat și semnătura rămân de verificat; fără INTERNET sau permisiuni noi. CI #700/run 47151211806 și #732/run 47151230218 in_progress la verificare, compilare/teste/audit binar încă neconfirmate. Retest fizic NE: 9 verificări RO/EN, navigare ghidată/individuală, raport/filtre/skip/reset și mapare, regresii tactile/senzori/multitouch, permisiuni microfon/Bluetooth/GPS; încărcare amânată. Testele independente retrase nu mai sunt criterii de închidere pentru candidatul nou. 57 lecții/50 concepte/9 verificări, Home, Canva, main și HTML/SVG intacte. Titularul solicită idei utile de testare care să depășească funcțiile Android uzuale. Propuneri NEAPROBATE ca implementare: prioritate analizor rețea mobilă (RSRP/RSRQ/SINR unde sunt disponibile, stabilitate și comparație de puncte; verificare permisiuni și limite), aprofundare Încărcare în Baterie și încărcare (temperatură/tensiune/curent net, putere netă estimată V×I, nu puterea încărcătorului sau sănătate exactă), monitorizare termică în utilizare normală, fără stres intenționat; aprofundare microfon (grafic/nivel relativ/saturație), senzori (grafice/magnetometru dacă disponibil), tactil (continuitate glisare), eventual test scurt de performanță și stocare limitată în fișier temporar propriu după metodologie și aprobare. Fără dublarea informațiilor RAM/stocare existente, fără colectare date sau costuri; orice extindere necesită aprobare și verificare fezabilitate. Surse de fezabilitate Android: https://developer.android.com/reference/android/telephony/CellSignalStrengthLte ; https://developer.android.com/reference/android/telephony/TelephonyManager ; https://developer.android.com/reference/android/os/BatteryManager ; https://developer.android.com/reference/android/os/PowerManager . Exemplele grafice din conversație sunt simulări orientative, nu capturi sau prototipuri aprobate; nu se modifică arhivele vizuale. Prioritate rămâne validarea și stabilizarea celor 9, nu atingerea unui număr de funcții.

### Direcții de aprofundare aprobate și prima etapă Baterie și încărcare — 03.12.2026
Titularul aprobă toate propunerile din etapa precedentă și solicită continuarea. Ordinea de implementare aleasă: 1 Baterie și încărcare; 2 analizor termic; 3 analizor rețea mobilă; 4 senzori (grafice/magnetometru dacă disponibil); 5 microfon (grafic/nivel/saturație); 6 tactil (continuitatea glisării); 7 performanță controlată; 8 stocare, fișier temporar propriu limitat. Aprobarea direcțiilor nu certifică fezabilitatea tuturor măsurătorilor și nu autorizează implicit permisiuni suplimentare, trafic obligatoriu, colectare de date ori modificarea Home/Canva/main. Se păstrează cele 57 lecții și 50 concepte educative. Candidatul anterior cu 9 verificări 57fc3b1475b816f888f453cb29981e960ff18a7b: CI #700/run 47151211806 și #732/run 47151230218 completed/success confirmate direct; APK fizic și auditul binar independent neconfirmate.
Intervenția întreruptă anterior nu fusese salvată (ramura era la 3fa9c1b21e3ca48f179dd27b47fcce72d246fc41). Implementarea reluată: candidat atomic ec41b60b51722be9e101a0a8b95fad0aac0a2928, părinte 3fa9c1b21e3ca48f179dd27b47fcce72d246fc41, compare exact 2 fișiere. Recitite identic pe ramură FoniWisePhoneTests.kt blob 8f3282dcbcf641f66356978b6f152530f00814e2 (+178/-26), FoniWisePhoneTestsTest.kt blob 8c2fa772c653d84e9a15bb68cd795d9a4439f129 (+38). Verificarea ID 6 redenumită Baterie și încărcare/Battery and charging, număr 9 neschimbat. Păstrate clasificarea stării încărcării, sursa, nivelul; adăugate temperatura bateriei (zecimi °C), tensiune (mV→V), curent net instantaneu/mediu (µA→mA), putere netă estimată V×I/1000 în W, cu semn; null explicit pentru date indisponibile, zero curent permis, valori brute evident invalide filtrate. Android BatteryManager https://developer.android.com/reference/android/os/BatteryManager (semne, unități, valori indisponibile, target SDK 35). Nu este putere la ieșirea încărcătorului, sănătate/capacitate reală a bateriei sau diagnostic port. Citire fără încărcător posibilă; criteriul general de raport pentru încărcare rămâne neschimbat. Serie locală pornită manual: până la 30 eșantioane la interval nominal de 2 s (0–58 s, aproximativ un minut), oprire la pauză/ieșire sau manual; fără monitorizare în fundal. Sumarul păstrează numărul eșantioanelor și al citirilor valide de curent, min/max/medie curent, min/max temperatură, serie completă/parțială și avertisment la schimbarea sursei raportate. Grafice native RO/EN pentru curent și temperatură, scară adaptată seriei și goluri neinterpolate, min/max text accesibil; timpul graficului este nominal, nu măsurat precis. Raportul păstrează ultima citire și sumarul, nu seriile brute; sfaturile de remediere se afișează la starea NOT_CHARGING. Două metode JUnit noi pentru conversii, semne, zero, date lipsă, localizare numerică, sumar, schimbarea sursei și serie completă/parțială; 37 metode @Test în fișier, număr executat încă neconfirmat. CI #705/run 47152994701 și #736/run 47153015358 in_progress la verificare. Test fizic NE: A13 fără încărcător și conectat, diferite cabluri în condiții similare, valori indisponibile, polaritate, grafice, stop/pauză/reset, raport și RO/EN. Comparație automată A/B și verificare a condițiilor comparabile rămân de aprofundat; analizor termic de sistem și toate celelalte direcții aprobate rămân neimplementate. Fără modificare manifest/permisiuni, Home, Canva, main, HTML/SVG, fără dublarea lecțiilor. Numai 9 verificări active; catalogul și matricea actualizate înainte de etapa următoare. Nu se declară finalizată categoria înainte de CI, reconciliere și testare fizică.

### Asistent autonomie — primul circuit practic implementat, 03.12.2026
Titularul confirmă implementarea circuitului măsoară–înțelege–acționează–verifică. Candidat atomic 88edcafc2000aa945019121bfe2b4e670d136fc8, tree 4acafea3830802bf77bfbf7530fc0cd89d340fe0, părinte fa9908299c6691ea21b74d2c221feb7fcf4e4c62; compare exact 4 fișiere. FoniWisePhoneTests.kt blob 2cbaf4f642e431e2efb56d371d97195c3af5b364 (+10/-5), MainActivity.kt b0818599f761abb45190b96a2fcfdc1eeaf72229 (+16/-2), nou FoniWiseAutonomy.kt și FoniWiseAutonomyTest.kt. Ajustare atomică 460309c74a8c900ee61fe73038d34db7839facf0, tree 60f2d9c3a1defd42c962f54b7c64b905f082c164, exact două fișiere: FoniWiseAutonomy.kt blob bc1e9151ccc5410863c3e62148035d462205ae23 și FoniWiseAutonomyTest.kt blob 0d3e8adede6f5b2e4b609411fd1ff7f9dad838b5; recitire pe ramură confirmată pentru toate cele patru fișiere. Afișare bare comparative pe scară comună numai pentru serii valide, verde numai la reducere; vechea serie ulterioară se invalidează la pornirea repetării, inclusiv întrerupere. Acces nou din subpagina Baterie și încărcare și card nou în Recomandări și acțiuni; lecție Bateria (categorie 3, topic 0) cu revenire prin pagina 3. Nu se modifică layout/elemente aprobate ale Home, bara de navigare, biblioteca educativă, Canva, main sau arhive HTML/SVG. Intrarea din analizor închide încercarea hardware activă și deschide asistentul separat; citirea neînregistrată nu se transferă, utilizatorul este avertizat, raportul deja înregistrat rămâne. Asistentul are stare proprie temporară în ViewModel, fără disc, rețea ori permisiuni noi, păstrată la navigare, ștergere explicită sau distrugere ViewModel/proces; resetarea raportului hardware nu șterge această comparație separată. Măsurătorile pornesc manual și se întrerup la pauză/ieșire; numai seriile finalizate sunt salvate. 30 eșantioane la 2s nominal, verificare durată reală monotonică 55–75 s, min 24 valori de curent valide, toate valorile valide negative (zero sau pozitiv refuză comparația), medie descărcare >=10 mA, toate stările/sursele deconectate, nivel și temperatură disponibile pentru toate eșantioanele, interval comun <=5 puncte procentuale și <=3°C, distanță între finaluri 55–600 s, confirmarea manuală a condițiilor și unei singure intervenții. Praguri de implementare orientative, nu standarde de diagnostic; utilizatorul trebuie să mențină sarcina, locul, conexiunile și ecranul în condiții comparabile, cu excepția modificării alese; citirile nu pot certifica singure cauzalitatea sau autonomia zilnică. Curentul Android în µA cu semn conform https://developer.android.com/reference/android/os/BatteryManager ; deschidere setări prin intent, fără automatizare https://developer.android.com/reference/android/provider/Settings . Trei acțiuni inițiale: luminozitate, economisire energie, o aplicație neesențială cu consum ridicat (manual din setări, nu citire per aplicație), cu avertismente RO/EN. Detalii opționale de metodă și limite, diferență absolută și procent relativ cu semn, bare; nu promitem recuperare capacitate baterie. Patru teste JUnit noi: rezultat numeric și semn, invalidare durată/date/alimentare/temperatură/nivel/timp/condiții, citiri mixte și reset/invalidează repetarea; execuție neconfirmată încă. CI 88edcaf: #716/run 47159489606 și #744/run 47159506822 in_progress; candidat final 460309c: #717/run 47159706786 și #745/run 47159723921 in_progress. Test fizic NE: A13 fără alimentare, două serii după schimbarea luminozității, revenire lecție/setări, valori lipsă, oprire, rotație, repetare, ștergere, comparabilitate, contrast/font, RO/EN, acces din ambele pagini, raport hardware separat. Analizor termic/rețea mobilă și celelalte direcții aprobate rămân restante; compararea cablurilor/încărcătoarelor (serie de încărcare, nu acest asistent) rămâne distinctă. 57 lecții/50 concepte/9 verificări active păstrate; fără publicare. Nu declarăm CI sau retest fizic trecut înainte de confirmare.

### Analiză termică integrată în Baterie și încărcare — 03.12.2026
Titularul confirmă continuarea. Candidatul anterior autonomie 460309c74a8c900ee61fe73038d34db7839facf0: CI #717/run 47159706786 și #745/run 47159723921 completed/success confirmate direct; validare fizică NE. Implementare termică atomică 6ad38eaea87cb0fbe0058fc7610f132d72b4d65f, tree 48962fc6af7c2e1e590ec9fb937a4c3dfda81532, părinte 6878a41c737b3dc700d1cab5dcd05b41908caab8. Compare exact 3 fișiere, recitire pe ramură confirmată: FoniWisePhoneTests.kt blob 9bd7d393e83e3872469e16267c95ff67e6f962c5 (+76/-6), FoniWiseAutonomy.kt 1998d44b408f6455741f03e59da86252fd643b82 (+10/-4), FoniWisePhoneTestsTest.kt 38849717ec11473ce669338595c140d2e8cacf02 (+34). Alegere de proiectare: analiză termică în cadrul verificării existente ID 6, fără o verificare redundantă sau creșterea numărului. PowerManager.currentThermalStatus API29+, mapare explicită NONE/LIGHT/MODERATE/SEVERE/CRITICAL/EMERGENCY/SHUTDOWN, null la indisponibil sau eroare; Android 8/9 păstrează temperatura bateriei disponibilă. Surse https://developer.android.com/reference/android/os/PowerManager și https://developer.android.com/games/optimize/adpf/thermal : NONE nu dovedește răcire sau lipsa reală a limitării, unele dispozitive nu actualizează status. Temperatura bateriei ≠ temperatura CPU; statusul nu este temperatură sau diagnostic. Citirea manuală și seria existentă de aproximativ un minut includ starea termică; sumarul și raportul au ultima stare, număr citiri valide, cea mai ridicată stare observată și oprire termică. Graficele existente de temperatură/curent păstrate. Oprire automată a seriei la SEVERE sau mai sus (seria marcată parțială, inclusiv ultimul eșantion), oprire și invalidare a măsurării active în asistentul autonomie fără salvarea acelei serii; avertismente specifice RO/EN privind răcirea naturală și oprirea utilizării/încărcării dacă este sigur. Niciun stres intenționat, prag fix de temperatură pretins diagnostic, citire CPU, monitorizare în fundal sau modificare de setări. Thermal headroom API30+ nu a fost introdus în această primă etapă, deoarece suportul și interpretarea necesită validare distinctă. Criteriul hardware de încărcare rămâne neschimbat, informațiile termice sunt separate; asistentul autonomie rămâne separat. Două teste unitare adăugate pentru mapare, indisponibil vs NONE, prag de oprire, vârf/număr citiri, raport și serie oprită necompletă. CI #722/run 47161758539 și #747/run 47161779608 in_progress la verificare. Test fizic NE: A13 în utilizare normală, cu/fără încărcător, citiri indisponibile/NONE, sumar și grafice, stop/pauză/rotație, RO/EN, accesibilitate. Stările severe se testează prin date simulate/unitare, fără încălzirea intenționată a dispozitivului; verificare de integrare a opririi rămâne necesară. Fără permisiuni noi, modificări Home, Canva, main, HTML/SVG, 57/50/9 păstrate. Urmează analizor rețea mobilă după confirmarea CI și reconcilierea etapei; asistenții practici termici și comparația A/B a încărcătoarelor rămân de aprofundat. Nu se declară finalizată validarea fizică sau vizuală.

### Analizor rețea mobilă — prima etapă implementată, 03.12.2026
Titularul solicită continuarea planului aprobat. Candidat termic 6ad38eaea87cb0fbe0058fc7610f132d72b4d65f: CI #722/run 47161758539 și #747/run 47161779608 completed/success confirmate direct; validare fizică NE. Implementare mobilă atomică abba65305a459d83c1709572219d36ab6f3c1762, tree 1093c14f0b5d24bd98c6c928b3b44a55246fb843, părinte d1d57363ab643aedb4d63678126bb6bca1c6f145, compare exact 4 fișiere. Ajustare 68e7405a822ffc96786663a65bc4cfa8c3a63581, tree fc3916e75ac3c9a0cee70442fea0b84a0497f15f, exact 2 fișiere (protecție de vechime la salvarea punctului, revalidarea permisiunii la revenire și după citire, fără solicitare permisiune pe dispozitiv fără telefonie, comentariu manifest). Recitite pe ramură: FoniWisePhoneTests.kt 8854fb1661bd88bbfebcd2d8ee7db3637db4e36c, FoniWisePhoneTestsTest.kt 9100b894a2f6a0eee3ae640ca699eb887e016157, FoniWiseMobileCheck.kt 9053a05d29289966c13d5e3e4f4def5f40ab5f63, FoniWiseMobileCheckTest.kt 6f3a084fdd0c61e4845ddce3628556b80bc74696, AndroidManifest.xml 59077a51b2ae32afa055cd90a9f1a8ec49a21de8. Noua verificare distinctă aprobată conceptual are ID stabil 15, ultima poziție, ceilalți 9 identificatori și poziții păstrați. 57 lecții/50 concepte educative/10 verificări; raport, navigare ghidată, descrieri, clasificare RO/EN reconciliate. TelephonyManager.allCellInfo citit la cerere în foreground, pe Dispatchers.IO; filtrează numai celule isRegistered, LTE (API26+) și NR (API29+), maxim 8 intrări afișate, număr total celule înregistrate; LTE RSRP/RSRQ/RSSNR și NR SS-RSRP/SS-RSRQ/SS-SINR, unități și indisponibil explicit, vechime din marcaj monotonic (API30+ timestampMillis, anterior nanos). Nu se extrag identități celulare, coordonate, identificatori SIM sau numere; datele sunt locale, raport temporar în sesiune, fără trafic de test. getAllCellInfo poate returna cache și include toate radiourile, nu garantează asocierea cu SIM-ul implicit, operatorul ori celula care transportă date; nu se forțează actualizarea modemului, nu se folosește requestCellInfoUpdate în această etapă. Permisiunea precisă existentă (ACCESS_FINE_LOCATION + COARSE, deja declarate pentru GPS) se solicită explicit numai la inițiere dacă lipsește, apoi utilizatorul pornește citirea; localizare oprită, refuz, lipsă radio, date vechi, lipsă celule înregistrate și tehnologie neacoperită distincte. Fără permisiuni noi, doar comentariu manifest schimbat; extinderea scopului localizării trebuie reflectată în documentația Google Play înainte de publicare. Prag de prospețime orientativ 15 s, nu standard. Serie 30 poziții la 2s nominal, numai unică celulă înregistrată cu RSRP valid, aceeași tehnologie și timestamp strict crescător; duplicate/vechi/ambigue/alte tehnologii apar ca goluri, nu ca eșantioane noi. Grafic și interval min/max, număr citiri distincte; oprire la pauză/ieșire sau manual, seria poate rămâne parțială. Comparație manuală A/B a două puncte cu citiri proaspete la salvare, aceeași tehnologie și timestamp distinct crescător; diferență în dB, nu certifică aceeași celulă/SIM/operator, utilizatorul este îndrumat să păstreze configurația. Afișarea exemplului în conversație folosește valori simulate, nu prototip aprobat. OBSERVED = cel puțin o citire RSRP recentă în ultima captură, nu certificare acoperire sau viteză; lipsa citirilor noi nu înseamnă defect. Patru teste unitare noi plus reconcilierea testelor de raport. CI inițial #727/run 47163014273 și #750/run 47163027805, candidat final #728/run 47163228118 și #751/run 47163243647 toate in_progress la verificare. Test fizic NE: A13 LTE, locație/permisiune precisă/refuz/aproximativă, revenire, mod avion, Wi-Fi activ, cache/duplicate, serie/stop/rotație, A/B și valori expirate; alt dispozitiv 5G și dual-SIM, tabletă fără radio, API26–28, RO/EN, accesibilitate, raport și ghidat 10. Surse Android: https://developer.android.com/reference/android/telephony/TelephonyManager#getAllCellInfo() ; https://developer.android.com/reference/android/telephony/CellSignalStrengthLte ; https://developer.android.com/reference/android/telephony/CellSignalStrengthNr ; https://developer.android.com/reference/android/telephony/CellInfo . Home, Canva, main, HTML/SVG intacte. Etapa următoare din plan: aprofundarea senzorilor după CI și reconciliere; asistentul de conectivitate din pagina 3 și actualizarea activă per abonament rămân de proiectat separat. Nu se declară compilare/validare fizică reușită fără confirmare.

### Senzori — grafice temporale și magnetometru, 03.12.2026
Titularul solicită continuarea planului aprobat. Candidat mobil 68e7405a822ffc96786663a65bc4cfa8c3a63581: CI #728/run 47163228118 și #751/run 47163243647 completed/success confirmate direct; validare fizică NE. Implementare senzori 6e209a54f061716254e66ae3ee3d1b26344a4d23, tree d3f38059db4b32894bd206e0d159ff3f694a7bee, părinte 1a93deeefc3257d632f04ad0965bfbdc874bbd60, exact 2 fișiere. Ajustare 2441197cab3f5808cf9100a2f678e62f33fc950d, tree 6608bddb2076698690b28b404177af141c58c60f, exact aceleași 2 fișiere, recitire pe ramură confirmată: FoniWisePhoneTests.kt blob 931ece6cab402db86865800a771a1e4fdf680041 și FoniWisePhoneTestsTest.kt blob 2e85658c91d809ffeee0c214b491e99da8da8ef2. ID verificare 4 păstrat; 5 senzori în loc de 4, bit 4 magnetometru TYPE_MAGNETIC_FIELD, 3 axe X/Y/Z în µT și modulul sqrt(X²+Y²+Z²), prag orientativ de variație 2 µT față de prima citire, nu calibrare sau busolă; instrucțiuni RO/EN de rotire ușoară, departe de metal și magneți puternici. Ceilalți senzori și criteriul OBSERVED bazat pe primirea citirilor pentru toți senzorii disponibili rămân; raportul și sumarul includ magnetometrul, 5 și masca extinsă. Grafice native deschise la cerere (unul extins simultan), axe cu scară verticală comună adaptată valorilor și culori distincte, min/max per axă și unități în text, durată derivată din SensorEvent.timestamp monotonic, max 60 puncte în fereastră de până la 12 s raportată la ultima citire, solicitare interval 200ms la listener, eșantionare limitată la min 200ms pentru senzori continui, lumină/proximitate păstrează și schimbările rapide cu timestamp strict crescător; nu se inventează puncte, pauzele >1s nu sunt unite. Senzorii on-change pot avea puține puncte; nu înseamnă defect. Istoric local doar în pagina activă, reset la pornire nouă, oprire la pauză/ieșire ca înainte, raport fără serii brute. Praguri de reacție orientative, păstrate separat de disponibilitate; niciun diagnostic de precizie, direcție nord sau certificare. Două teste unitare noi și regresie schimbare rapidă (magnitude, 3 axe, prag, mască 5, istoric, valori invalide, ordine temporală și limită memorie). CI inițial #733/run 47164344837 și #755/run 47164357965 in_progress la verificare; candidat final #734/run 47164498151 in_progress, #756/run 47164514285 queued. Test fizic NE: A13 senzor magnetic dacă disponibil, accelerație și proximitate constantă, senzori virtuali/lipsă, grafic la rotire, min/max, reacție, valori lipsă, evenimente rapide, reset/stop/pauză/rotație, accesibilitate font și RO/EN, raport și ghidat; niciun magnet puternic. Surse Android https://developer.android.com/reference/android/hardware/SensorEvent și https://developer.android.com/develop/sensors-and-location/sensors/sensors_position și https://developer.android.com/develop/sensors-and-location/sensors/sensors_overview . 57 lecții/50 concepte educative/10 verificări păstrate; fără permisiuni noi, Home, Canva, main și HTML/SVG intacte. Urmează aprofundarea microfonului după verificarea CI și reconcilierea etapei; busola calibrată și eventualul asistent senzori rămân în afara primei implementări. Validarea fizică și grafică nu este confirmată.

### Confirmare CI — senzori, 03.12.2026
Candidatul 2441197cab3f5808cf9100a2f678e62f33fc950d: GitHub Actions #734/run 47164498151 și #756/run 47164514285 completed/success, confirmate direct. Validarea fizică A13, accesibilitatea și auditul binar independent rămân NE.

### Microfon — analiza semnalului digital, 03.12.2026
Continuarea planului aprobat: ID 11 păstrat, 57 lecții/50 concepte educative/10 verificări. Implementare atomică c700ab0e15d2f6524f724e86e4400fdb43e98bb8, ajustare 123ba0523a979e5ec759de1376a77144b18796c9, compare cu 3e4ede60a6dba2860ab5ece4a1c8bac272b889be exact 3 fișiere: FoniWiseMediaChecks.kt 9ab3fc217f417fc72e9dc695b78739bca701e25a, FoniWisePhoneTests.kt 165ac7b39a40d3dd46cc79e8539c74cab24eac5e, FoniWisePhoneTestsTest.kt 05b33f4b360fc3dcaa20acc442caf642fea77d40; recitire verificată. Captură existentă PCM16 mono 16 kHz, maxim 5 s/80.000 eșantioane, redare locală și confirmarea manuală păstrate. Grafic Canvas de min/max pe ferestre de 1600 eșantioane (100 ms), max 50, actualizat pe ferestre complete în timpul capturii, fereastră finală parțială proporțională temporal, scară fixă +/-100%, interval numeric PCM. RMS = sqrt(media pătratelor eșantioanelor)/32768×100; număr valori exact -32768 sau 32767 și număr total; posibilă saturație, nu diagnostic; absența acestor valori nu exclude distorsiunea; procesare Android și ruta aleasă limitează interpretarea; fără dB SPL calibrat sau test individual al microfoanelor. Raport doar agregate numerice și observație, fără clip sau serie brută; criteriul OBSERVED existent neschimbat. Clipul și graficul temporare, reset, oprire, pauză, permisiuni și erori; nicio permisiune nouă, rețea sau fișier audio. Două teste unitare adăugate pentru RMS, limite semnate, localizare și ferestre parțiale. CI inițial #740/run 47166432209 și #761/run 47166443694 in_progress la verificare; final #741/run 47166544324 și #762/run 47166562216 in_progress. Teste fizice NE: A13 vorbire normală, liniște, grafic și RMS, redare, valori lipsă, oprire, repetare, refuz/revocare permisiune, pauză/rotație, font/TalkBack, RO/EN, raport și ghidat 10. Saturația se validează prin eșantioane sintetice, nu zgomot intenționat puternic. Nu s-a validat vizual sau fizic noua UI; exemplul grafic din conversație este simulare, nu captură sau concept educativ nou aprobat. Fără modificări Home, Canva, main, manifest, lecții, HTML/SVG. Urmează continuitatea glisării la ecran tactil după confirmarea CI și reconcilierea etapei.

### Confirmare CI — microfon, 03.12.2026
Candidatul final 123ba0523a979e5ec759de1376a77144b18796c9: ambele execuții #741/run 47166544324 și #762/run 47166562216 completed/success confirmate direct. Joburile confirmă explicit compilare APK, teste unitare, verificare/încărcare APK și în #762 audit semnătură/permisiuni. Nu s-au descărcat și verificat independent binarele și nu s-a instalat sau testat fizic candidatul; testele A13, accesibilitate și validare grafică rămân NE. Etapa reconciliată documentar și CI, nu validată fizic. Următoarea implementare conform planului aprobat: continuitatea glisării pe ecranul tactil, cu păstrarea verificării existente a zonelor și a identificatorului. 57 lecții/50 concepte/10 verificări păstrate; fără modificări Home, Canva, main, HTML/SVG sau manifest.

### Ecran tactil — analiza glisării, 03.12.2026
Continuarea planului aprobat: ID 0, grila de 48 zone, criteriul existent de clasificare și numărul total de verificări păstrate. Candidat 7aa41f1ee36410118165eb1449f95c39c0b7bdf0, ajustare e2e659c86b88ae7e9275b8b088e6403987f435f9; comparația cu c39958ba5f6de73e6be1ba502f47bf539f8cfc86 confirmă exact două fișiere: FoniWisePhoneTests.kt 74d62f3b1cb9be4b68440d3496ee621ab28bd7dc și FoniWisePhoneTestsTest.kt d0efa28d1c696aae30d865c5ee36af0fa36cbd4b; recitire confirmată. Mod separat Analizează glisarea, suprafață negru-verde pe fond deschis, punct început/sfârșit, segmente între poziții distincte raportate și marcaje portocalii la intervale peste 150 ms sau salt peste 15% din diagonala coordonatelor normalizate. Praguri de proiectare orientative, nu standard de diagnostic. Nu se inventează puncte, nu se analizează evenimente istorice intermediare, nu se certifică punctele dintre poziții, nu se măsoară latența fizică ori sensibilitatea. Ultimul traseu finalizat cu minimum două poziții, timp monotonic de eveniment, maximum 1024 puncte; noua glisare invalidează rezultatul vechi, al doilea deget/ieșirea din suprafață/consum detectat/limita de puncte întrerup traseul fără sumar final; gesturile sistemului pot influența rezultatul. Raportul păstrează exclusiv număr de puncte, durată, număr intervale marcate, interval maxim, salt maxim normalizat; fără coordonate brute în raport sau fișiere. Reset comun grilă/traseu, schimbarea modului păstrează progresul grilei; instrucțiuni și rezultate în mod compact cu suprafață separată, RO/EN. Două teste unitare adăugate: intervale, salturi, limite, duplicate, coordonate invalide și clasificare grilă. CI candidat final la verificare: [{"number":745,"id":47168450715,"status":"in_progress","conclusion":null},{"number":766,"id":47168462544,"status":"in_progress","conclusion":null}]. Test fizic NE: A13 trasee lente orizontale/verticale/diagonale, ridicare normală, pauză, margini, două degete, anulare, rotație, font mărit, TalkBack, gesturi Android, repetare/reset, păstrare grilă, raport/ghidat 10, RO/EN; nu se atribuie defect hardware pe baza marcajelor. Exemplele vizuale din conversație sunt simulări, nu capturi sau concepte educative noi. 57 lecții/50 concepte/10 verificări; fără modificări Home, Canva, main, manifest, HTML/SVG. Urmează performanță controlată numai după reconcilierea CI; testarea fizică și grafică rămâne NE.

### Confirmare CI — ecran tactil, 03.12.2026
Candidatul e2e659c86b88ae7e9275b8b088e6403987f435f9: GitHub Actions #745/run 47168450715 și #766/run 47168462544 completed/success, confirmate direct inclusiv compilare, teste unitare, verificare și încărcare APK; #766 include audit semnătură/permisiuni. Testare fizică A13, accesibilitate, validare grafică și audit binar independent rămân NE. Etapa reconciliată CI/documentar, nu validată fizic. Urmează testul scurt de performanță controlată conform planului aprobat, fără stres intenționat sau permisiuni noi. 57 lecții/50 concepte/10 verificări păstrate în această intervenție documentară.

### Performanță controlată — măsurare scurtă, 03.12.2026
Continuarea planului aprobat: noua verificare distinctă ID 16, ultima poziție, ceilalți 10 identificatori și poziții păstrați; 57 lecții/50 concepte educative/11 verificări active. Candidat atomic 53c01c9ff090de7087498f8403cb2b40cbb2ee04, tree be2e74e2cc310295bef39e0f928acb70d58a22fe, părinte 92118d24bc3dfb31d0fb12338943a0d522c0cff1; compare exact 5 fișiere și recitire confirmată: nou FoniWisePerformanceCheck.kt f8eeac70bb081c2b1d7977ad4ab0ba37b4db3f52, FoniWisePhoneTests.kt 3bde85e17e1221af6e06a60d98f3c33c4e1397c7, nou FoniWisePerformanceCheckTest.kt daa631c1bb6a94101d78b7500f7c005b984a4c84, FoniWisePhoneTestsTest.kt e4cd505f2102f063568b306479c8421241b8b1d7, FoniWiseMobileCheckTest.kt 9b7062b4bfcef4e950a45208fe39ae32f4dbff22. Decizii de implementare: trei runde identice, fiecare 2.000.000 iterații ale unei recurențe întregi xorshift, un singur fir pe Dispatchers.Default, fără fișiere, rezultate de control comparate între runde; timp monoton elapsedRealtimeNanos, include planificarea Android și costul verificărilor periodice ale limitei, nu frecvența sau timpul CPU pur. Limită 400 ms pe rundă (verificată între blocuri de până la 4096 iterații), pauze 400 ms, timeout cooperativ 4 s pentru întreaga serie. Oprire manuală/pauză/ieșire, anulare cooperativă, fără monitorizare în fundal. Înainte/după fiecare rundă: starea termică Android disponibilă și sub MODERATE, nivel baterie cunoscut >=20%, sursă cunoscută deconectată; altfel nu continuă, fără a declara defect. Pe Android <29 sau dispozitive fără stare termică disponibilă, testul este indisponibil; NONE nu dovedește răcire. Utilizatorul trebuie să pornească doar dacă telefonul nu e cald și să oprească dacă se încălzește. Nicio încălzire intenționată. Numai serie completă validă de 3 durate produce mediană și clasificare OBSERVED; nu benchmark comparativ între modele, scor, verdict, măsurare GPU/RAM/stocare sau frecvență CPU; prima rundă poate include efecte JIT. Bare pe scară comună, timpi în ms și mediană, RO/EN, reset și reluare manuală, raport local cu valori agregate, fără date de identificare sau trafic. Trei teste unitare adăugate: recurență deterministă, limite termice/baterie, mediană, stări și localizare; reconcilierea testelor de mapare raport inclusiv ID 15. CI candidat la verificare: [{"number":748,"id":47170151690,"status":"in_progress","conclusion":null},{"number":769,"id":47170164437,"status":"in_progress","conclusion":null}]. Test fizic NE: A13 rece, fără încărcător, >20%, trei runde, repetare după răcire naturală și condiții similare, anulare, ieșire/rotație, stări indisponibile, alimentare conectată, nivel redus, font/TalkBack, RO/EN, ghidat/raport 11; stările termice ridicate și limitele se testează prin simulare/unitar, nu prin stres intenționat. Testul scurt nu certifică performanța generală, precizia sau lipsa defectelor. Home, Canva, main, manifest, lecții și HTML/SVG intacte. Urmează analiza stocării după reconcilierea CI; fișier temporar propriu limitat, fără acces la fișierele utilizatorului, conform planului aprobat. Validarea fizică și grafică rămân NE.

### Reconciliere CI — performanță controlată, 03.12.2026
Candidatul 53c01c9ff090de7087498f8403cb2b40cbb2ee04: #748/run 47170151690 și #769/run 47170164437 completed/failure. Loguri directe job 144480950367 și 144480998937: 97 teste, unul eșuat, FoniWisePhoneTestsTest.recordedTouchProgressClassifiesAndSuggestsNextCheck, linia 559, aserțiune veche 9 stări NOT_DONE după înregistrarea primei verificări, deși lista are 11. Corecție exclusiv test, fără modificare logică de producție: commit 392219c0042a7cec9db9ab07621c336f0a830dbd, blob FoniWisePhoneTestsTest.kt 14825ba075afb553f38f7ccec54fdda3cf5178f1, recitire identică; aserțiune PHONE_CHECK_COUNT - 1. CI candidat corectat la verificare: [{"number":750,"id":47172481273,"status":"in_progress","conclusion":null},{"number":771,"id":47172495698,"status":"in_progress","conclusion":null}]. Nu se trece la stocare înainte de confirmarea CI. Testele fizice și validarea grafică rămân NE; 57 lecții/50 concepte/11 verificări în cod; Home, Canva, main, manifest, HTML/SVG intacte.

### Confirmare CI — performanță controlată, 03.12.2026
Candidatul corectat 392219c0042a7cec9db9ab07621c336f0a830dbd: GitHub Actions #750/run 47172481273 și #771/run 47172495698 completed/success, confirmate direct, inclusiv compilare APK și teste unitare. Validare fizică A13, accesibilitate, validare grafică și audit binar independent rămân NE. Etapa reconciliată CI/documentar, nu validată fizic. Urmează ultima direcție aprobată, analiza stocării prin fișier temporar propriu limitat, fără acces la fișiere personale. 57 lecții/50 concepte/11 verificări păstrate în această intervenție documentară.

### Analiza stocării — fișier temporar propriu limitat, 03.12.2026
Ultima direcție din planul aprobat: verificare distinctă ID 17 adăugată la final, cele 11 poziții/ID anterioare păstrate; 57 lecții/50 concepte educative/12 verificări active. Candidat atomic 383dbbda5703df68083a70650e6b2a9f1eb1712a, tree fd388069d605994d2ecd008099dca97d9c02e92e, părinte 1caef95e105f730f50c7c0399fba585d7e6f1bae; compare exact 4 fișiere, recitire identică: FoniWisePhoneTests.kt a13af2c384a88faa7520135032eeb13a61b1ad96, FoniWisePhoneTestsTest.kt 6df236376b3715e5136ff77c92ddd121dadd9f63, nou FoniWiseStorageCheck.kt 196c647383a8b1165d7fca1f623493e2da8e3e75, nou FoniWiseStorageCheckTest.kt 0fc8d61b38782459401487e3aa087d0f677e16ca. Decizii de implementare: o singură scriere de 4 MiB (4.194.304 octeți) de date pseudorandom sintetice în cacheDir privat, fișier rezervat foniwise-storage-probe-v1.tmp, fără fișiere personale, rețea ori permisiuni noi; 64 KiB blocuri, două buffere de 4 MiB, sincronizare FileDescriptor.sync() inclusă în timpul de scriere, recitire imediată și comparație byte-for-byte plus EOF. Cronometrare monotonă elapsedRealtimeNanos, viteze efective MiB/s (1 MiB=1.048.576 octeți), timpi ms, bare pe scară comună, RO/EN. Cache-ul sistemului poate accelera recitirea, nu se golește cache-ul, nu se pretinde măsurare brută a cipului, uzură, sănătate sau integritate globală; scrierea și recitirea au metodologii diferite. Spațiu liber StatFs înainte de scriere >=260 MiB (rezervă estimată 256 MiB după 4 MiB, nu garanție dacă alte procese folosesc spațiul); aceleași condiții baterie/termic ca performanță: >=20%, deconectat, stare disponibilă sub MODERATE; verificări înainte de scriere, între faze și la final. Android <29 sau lipsa citirilor necesare: indisponibil. Limită cooperativă 6 s, verificată între operații și blocuri; I/O blocant (inclusiv sync) nu poate fi întrerupt instantaneu. Dispatchers.IO, mutex de proces, oprire manuală/pauză/ieșire, anulare cooperativă; curățare în finally, următoarea pornire elimină numai fișierul propriu rezervat dacă a rămas după întrerupere sau proces ucis, refuză link simbolic/director sau imposibilitate de curățare, nu atinge alte fișiere. La anulare nu se promite curățare instantanee; rezultat complet numai după recitire identică, timpi valizi și curățare confirmată. Stări distincte de indisponibil/limită/eroare/conținut diferit/curățare nereușită/ocupat, fără diagnostic. Raport local cu agregate, fără fișier sau identificatori. Patru teste unitare adăugate: rezervă/rată/stări/RO-EN, round-trip real în director temporar JVM și conservarea fișierului vecin, spațiu redus/anulare și curățare, refuz director rezervat; maparea celor 12 verificări reconciliată. CI candidat la verificare: [{"number":753,"id":47177969480,"status":"in_progress","conclusion":null},{"number":774,"id":47177983365,"status":"in_progress","conclusion":null}]. Retest fizic NE: A13 rece, fără încărcător, >20%, spațiu suficient, scriere/recitire și eliminare, repetare voluntară, stop/pauză/rotație, oprire forțată proces și curățare la reluare, stări indisponibile și spațiu redus prin simulare (nu se umple stocarea), fără acces fișiere personale, font/TalkBack, RO/EN, ghidat/raport 12. Home, Canva, main, manifest, lecții și HTML/SVG intacte. Planul de 8 direcții implementat în cod, nu închis până la confirmarea CI și retestul fizic/grafic; după reconcilierea CI se revizuiesc integrarea, matricea de retestare și restanțele, nu se începe categorie nouă fără aprobare.
