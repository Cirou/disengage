# Disengage

App Android per tenere sotto controllo i social. Le app scelte si aprono solo in sessioni a tempo, con un budget giornaliero condiviso e un muro da superare ogni volta.

## Come funziona

- **Sessione:** 5, 10 o 15 minuti, validi per tutte le app scelte. Il tempo scorre solo mentre ne usi una: se esci o spegni lo schermo va in pausa. Alla scadenza torna il muro, anche se l'app è aperta.
- **Pausa:** dopo 5 minuti la sessione si chiude e per rientrare si ripassa dal muro.
- **Budget:** la durata della sessione viene scalata subito. Se si chiude prima, i minuti non usati tornano disponibili.
- **Muro:** attesa di 10 s, 30 s, 1, 2, 4 e poi 5 minuti, secondo le sessioni già aperte oggi. Uscire dalla schermata la fa ripartire. Intanto scorrono frasi che invitano a fare altro, una ogni 10 secondi: si modificano in `res/values/phrases.xml` (inglese) e `res/values-it/phrases.xml` (italiano).
- **Regole:** quelle più severe valgono subito, quelle più permissive dal giorno dopo.

## Installazione

Con il telefono collegato via USB e il debug USB attivo:

```powershell
.\gradlew installDebug
```

Poi apri Disengage, scegli le app e attiva il servizio di accessibilità quando richiesto.

## Codice

| Cartella | Contenuto |
|---|---|
| `core/` | Regole di sessioni, budget e modifiche. Kotlin puro, coperto dai test |
| `data/` | Stato salvato sul telefono ed elenco delle app |
| `block/` | Servizio di accessibilità che rileva l'app in primo piano |
| `wall/` | Schermata di blocco. Un nuovo muro implementa `Wall` |
| `ui/` | Schermata principale, regole, consenso e privacy |

Test: `.\gradlew testDebugUnitTest`

L'SDK Android è in `D:\Android\Sdk` (percorso in `local.properties`, da non versionare).

## Pubblicazione

- `.\gradlew bundleRelease` crea l'AAB firmato in `app/build/outputs/bundle/release/`. Prima va aumentato `versionCode` in `app/build.gradle.kts`.
- La firma usa `upload.jks` e `keystore.properties`: non sono versionati e vanno copiati in un posto sicuro.
- `store/`: testi della scheda, risposte ai moduli, invito ai tester, pagine per cirou.app e script delle immagini.
- `artifacts/`: immagini per lo store, versionate. Gli AAB con il mapping (`PlayStore/`) e il video non lo sono.
- Il servizio di accessibilità non fa nulla senza il consenso dato nell'app. Se cambia il modo in cui viene usato, vanno aggiornati consenso, informativa (app e sito) e dichiarazione in Play Console.

## Limiti noti

- Si può sempre disattivare il servizio di accessibilità o disinstallare l'app.
- Spostare avanti la data del telefono sblocca il budget del giorno dopo.
- I siti web dei social non sono bloccati.
- In schermo diviso o picture-in-picture il blocco può non scattare e il tempo può non essere contato. Lo stesso vale per l'audio in background.
