# Disengage — risposte per i moduli della Play Console

Sezione **Monitora e migliora → Norme e programmi → Contenuti dell'app** (le etichette possono cambiare un po').
Le risposte descrivono l'app com'è oggi: niente account, niente internet, niente annunci, dati solo sul telefono.
Se l'app cambia (annunci, statistiche online, acquisti) vanno riviste.

## Norme sulla privacy
- **URL:** https://cirou.app/apps/disengage/privacy/ (deve essere online prima di inviare il modulo).

## Accesso all'app
- **Tutte le funzionalità sono disponibili senza restrizioni di accesso.**

## Annunci
- **Contiene annunci?** → **No**.

## ID pubblicità
- **Usa l'ID pubblicità?** → **No** (il permesso `AD_ID` non c'è).

## Classificazione dei contenuti (IARC)
- Categoria: **Tutti gli altri tipi di app** (utilità, produttività). **No** a tutte le domande.

## Pubblico di destinazione
- **16-17** e **18 e oltre**. Non selezionare fasce sotto i 13 anni (scatterebbero le norme *Famiglie*).
- Non presentarla come controllo parentale: ha regole diverse.

## Notizie / Governo / Funzionalità finanziarie / Salute
- **No** a tutto. I testi non promettono effetti sulla salute: non aggiungerne.

---

## Sicurezza dei dati
| Domanda | Risposta |
|---|---|
| La tua app raccoglie o condivide dati utente dei tipi richiesti? | **No** |

Per Google "raccogliere" significa trasmettere i dati fuori dal dispositivo. Disengage li elabora solo sul
telefono e non ha il permesso `INTERNET`. Il modulo e la privacy policy servono comunque.

---

## Dichiarazione sull'API AccessibilityService

È il modulo più importante: Google lo chiede dopo il caricamento dell'AAB.

- **L'app è uno strumento di accessibilità (`isAccessibilityTool`)?** → **No**. Il flag non è impostato, ed è giusto così.
- **Scopo:** **Funzionalità dell'app** (App functionality), solo questo.
- **Raccoglie o condivide dati personali o sensibili tramite l'accessibilità?** → **No**.
- **Link al video:** carica `artifacts/store/accessibility_demo.mp4` su YouTube come **Non in elenco** e incolla il link.
  Mostra apertura dell'app, informativa completa, rifiuto, nuova richiesta, consenso, attivazione e blocco di un'app.

**Descrizione dell'uso (da incollare, in inglese)**

```
Disengage helps users limit the time they spend in apps they select themselves. It uses the AccessibilityService API for one purpose: detecting which app is in the foreground (TYPE_WINDOW_STATE_CHANGED events, package name only). When the user opens an app they put in the "container", Disengage starts its own full-screen waiting activity; when a timed session is running, the same signal is used to count and pause session minutes.

The service is declared with canRetrieveWindowContent="false": it cannot read screen content. It performs no gestures or actions on behalf of the user, changes no settings, and never prevents users from disabling the service or uninstalling any app. Settings, the phone app and the launcher cannot be blocked. The behavior is deterministic and follows rules set by the user.

No data is collected or shared: the package name is processed in memory on the device, no history is stored, and the app does not request the INTERNET permission. A prominent in-app disclosure is shown before the accessibility settings are opened, and the service does nothing until the user taps "I accept".
```

**Se Google chiede perché non basta un'API più limitata (da incollare)**

```
UsageStatsManager does not notify apps of foreground changes: it must be polled continuously from a foreground service, which delays the waiting screen, so the distracting app would be visible and usable before the pause appears, and increases battery use. It also requires Usage access, which exposes the user's usage history across all apps, plus permission to draw over other apps. The AccessibilityService configuration used by Disengage receives only window state changes, cannot read window content, and gives access to less historical data.
```

---

## Prima di pubblicare

- [ ] Pagine di `store/site/` copiate in `cirou-studio/site/` e online
- [ ] `artifacts/store/accessibility_demo.mp4` su YouTube, non in elenco
- [ ] App creata in Play Console: nome, inglese predefinito, gratuita
- [ ] Moduli qui sopra e scheda dello store (`listing.md`)
- [ ] `artifacts/PlayStore/Disengage-0.2.0-5.aab` nel test chiuso
- [ ] Tester: almeno 12 per 14 giorni di fila (`tester-invite.md`), se la Console lo chiede anche per questa app
- [ ] Copia di `upload.jks` e `keystore.properties` in un posto sicuro fuori da questo PC
- [ ] Rileggere il nome: non ho trovato app omonime sullo store, ma non è una ricerca di marchi
