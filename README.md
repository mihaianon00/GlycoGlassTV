# GlycoGlass TV

Glicemia ta din Nightscout, pe televizor. GlycoGlass TV e varianta pentru televizor a [GlycoGlass](https://github.com/mihaianon00/GlycoGlass).

> Arată ce scrie în Nightscout. Nu dă doze, nu face recomandări de tratament și nu înlocuiește medicul sau aplicația senzorului. Alarmele telefonului rămân cele principale.

## Cum arată

Pozele sunt făcute pe un Chromecast cu Google TV, cu valori de probă (104 mg/dL).

| | |
|---|---|
| ![Screensaverul de Crăciun](poze/screensaver-christmas.jpg) | ![Screensaverul la plajă](poze/screensaver-beach.jpg) |
| **Screensaver de Crăciun**: discul HUD cu glicemia, graficul pe 3 ore și ora | **Plajă**: fundalurile se mișcă lin și se schimbă la 5 minute |
| ![Screensaverul în deșert](poze/screensaver-desert.jpg) | ![Screensaverul la munte](poze/screensaver-mountain.jpg) |
| **Deșert**, cu caravana la apus | **Munte**, cu lacul care sclipește |
| ![Screensaverul în junglă](poze/screensaver-jungle.jpg) | ![Meniul aplicației](poze/meniu.jpg) |
| **Junglă**, cu cascada și licuricii | **Meniul**, în stilul Apple TV, cu bara de sus |
| ![Screensaverul de noapte](poze/noapte.jpg) | ![Screensaverul de noapte la hipo](poze/noapte-hipo.jpg) |
| **Noaptea**: cifre mari, culori după glicemie | **La hipo**: roșu, iar bara de sus sună |

## Ce face

- **Bara de sus**: o bară subțire, lipită de marginea de sus, peste orice program (YouTube, filme, canale TV).
  - Arată glicemia, săgeata și schimbarea.
  - Aspectul poate fi insulă neagră sau sticlă, iar mărimea mică, medie sau mare.
  - Varianta lungă adaugă vechimea, un grafic pe o oră și ora.
- **Hipo**: sub 70 mg/dL, bara se face roșie, de două ori mai înaltă, și sună. Orice buton de pe telecomandă oprește sunetul 15 minute.
  - Pe un televizor pus pe mut, sunetul nu se aude.
- **Date vechi**: după 15 minute fără valori noi, bara se face gri și scrie de când nu mai are date.
- **Screensaver** în stilul HUD de pe GlycoGlass pentru Windows:
  - discul cu glicemia, graficul pe 3 ore și ora;
  - peste cinci fundaluri desenate pentru televizor: Crăciun, deșert, junglă, munte și plajă, care se mișcă lin și se schimbă la 5 minute.
- **Screensaver de noapte**, între 22:00 și 7:00: fond negru și două casete cu cifre mari și groase, care se citesc din pat. Culorile sunt roșu sub țintă, verde în țintă, galben peste țintă și portocaliu închis la glicemie foarte mare. Pragurile le alegi tu.
- **Screensaverul pornește când vrei tu**, din meniu, sau singur, după timpul obișnuit al televizorului. Alegi dacă televizorul rămâne în screensaver până îl stingi din telecomandă sau se stinge după timpul lui normal.
- **Meniul** e în stilul Apple TV: setări grupate, iconițe colorate, rândul ales iese în față.
- **Configurare de pe telefon**: scanezi codul QR de pe televizor și scrii adresa Nightscout pe telefon.
- **Actualizări din aplicație**: își caută singură versiunile noi și le instalează după ce confirmi, cu setările păstrate.
- **Cheia API și tokenul** stau pe televizor criptate (Android Keystore). Nu se arată pe ecran și pleacă doar spre Nightscout-ul tău.

Merge pe Chromecast cu Google TV, Google TV Streamer și televizoarele cu Android TV 9 sau mai nou. E testată pe 720p, 1080p și 4K.

## Instalarea

### 1. Aplicația, pe televizor

1. Pe televizor, din magazinul Google Play, instalează aplicația **Downloader** (de la AFTVnews).
2. Activează instalarea din surse necunoscute pentru Downloader: **Setări → Sistem → Despre**, apasă de 7 ori pe **Versiunea sistemului de operare Android TV**, apoi **Setări → Aplicații → Securitate și restricții → Surse necunoscute → Downloader**.
3. În Downloader scrie codul **2553408** și apasă **Go**. Se descarcă singur ultima versiune, iar tu apeși **Instalează**.
   (Codul duce la `https://github.com/mihaianon00/GlycoGlassTV/releases/latest/download/GlycoGlass-TV.apk`.)
4. Deschide **GlycoGlass TV**, apasă **Configurare**, scanează codul cu telefonul și scrie adresa Nightscout.

Google poate arăta la instalare un avertisment pentru aplicațiile din afara magazinului.

### 2. Bara peste filme și screensaverul (o singură dată, de pe un calculator cu Windows)

Pe Chromecast și Google TV, aceste două permisiuni nu apar în meniul televizorului, deci se dau o singură dată de pe calculator, prin Wi-Fi. Pe unele televizoare (Sony, Philips și altele), permisiunea barei există direct în **Setări → Aplicații → Acces special → Afișare peste alte aplicații**.

1. Pe televizor: **Setări → Sistem → Opțiuni pentru dezvoltatori**.
   - Pe Chromecast cu Google TV pornește **Depanare USB**.
   - Pe Google TV Streamer pornește **Depanare wireless**.
2. Pe calculator descarcă:
   - `permisiuni.ps1` de la [ultima versiune](https://github.com/mihaianon00/GlycoGlassTV/releases/latest);
   - [SDK Platform-Tools for Windows](https://developer.android.com/tools/releases/platform-tools), de la Google. Dezarhivează-l lângă `permisiuni.ps1`, ca dosarul `platform-tools`.
3. Adresa televizorului o găsești în **Setări → Rețea și internet**, la rețeaua ta. Rulează în PowerShell, în dosarul cu scriptul:

```powershell
.\permisiuni.ps1 -Tv 192.168.1.50
```

Pe Google TV Streamer, cu codul de asociere și cele două porturi afișate pe televizor la **Depanare wireless**:

```powershell
.\permisiuni.ps1 -Tv 192.168.1.50 -Cod 123456 -Port 37000 -PortConectare 41000
```

4. Pe televizor apare **„Permiți depanarea?”**. Apasă tu **Permite**.

Cu `-Arata`, scriptul doar scrie comenzile, fără să le ruleze. Cu `-Inapoi`, pune înapoi screensaverul de dinainte.

## Pentru cine compilează

- JDK 17+ și Android SDK 36.
- `.\t.ps1` rulează testele pe calculator, fără televizor. `.\t.ps1 apk` face fișierul pentru televizor.
- Fără biblioteci în afară de platforma Android și Kotlin.

## Licență

GPL-3.0-only. Fundalurile, logoul și sunetul sunt desenate și făcute pentru acest proiect.

---

# GlycoGlass TV (English)

Your Nightscout glucose on the TV:
- a thin bar at the top edge, over any app;
- a red bar and a sound at a hypo;
- a HUD screensaver over five drawn, animated backgrounds;
- a dim night screensaver from 22:00 to 07:00.

The API key and token are stored encrypted with Android Keystore. It gives no doses or treatment advice and does not replace your doctor or your sensor app.

Install the APK on the TV with the Downloader app: enter the code **2553408**. Then, once, from a Windows PC with Google's platform-tools, run `.\permisiuni.ps1 -Tv <TV address>`. This allows the overlay bar and the screensaver, which Google TV hides from its menus. Licence: GPL-3.0-only.
