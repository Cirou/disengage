# Disengage — testi per la scheda del Play Store

Da copiare in Play Console → *Crescita* → *Presenza nello Store* → *Scheda dello Store principale*.
Lingua predefinita inglese; l'italiano si aggiunge con *Gestisci traduzioni*.
La sezione sull'accessibilità va lasciata: Google chiede che l'uso dell'API sia spiegato nella scheda.
Niente nomi di altre app o social nei testi: sono marchi altrui.

---

## English (default)

**App name** (max 30)

```
Disengage: Social App Limiter
```

**Short description** (max 80)

```
Keep distracting apps under control: open them only in timed sessions.
```

**Full description** (max 4000)

```
Disengage puts a short pause between you and the apps that eat your time. Choose your social and video apps, keep them under control, and open them only when you really mean to.

HOW IT WORKS
• Choose the apps you want to keep under control
• Set how many minutes a day they can have in total
• When you open one, a waiting screen appears first
• After the wait, choose a 5, 10 or 15 minute session
• When time is up, the waiting screen comes back

A PAUSE THAT GROWS
The first wait of the day lasts 10 seconds. Every new session makes it longer, up to 5 minutes. Meanwhile, short prompts invite you to do something else or ask why you are there. If you leave, the countdown restarts.

FAIR WITH YOUR TIME
• Minutes count only while you are using one of those apps
• Leave the app or turn the screen off and the session pauses
• Close a session early and the unused minutes go back to your daily budget
• One daily budget is shared by all the apps you chose

RULES THAT HOLD WHEN YOU DON'T
Adding apps or cutting minutes applies right away. Removing apps or adding minutes applies from the next day, so a moment of weakness does not undo your plan.

PRIVATE BY DESIGN
• No account, no ads, no analytics
• No internet access: your data cannot leave your phone
• No usage history is saved

USE OF THE ACCESSIBILITY SERVICE
Disengage uses Android's AccessibilityService API to know which app is in the foreground. It needs this to show the waiting screen over the apps you chose and to count session minutes, even when Disengage is closed. It does not read text, messages, passwords or any other screen content, and it does not send or share any data. The service works only after you give your consent in the app, and you can turn it off at any time in Android settings.

GOOD TO KNOW
Disengage helps you keep a choice you made. It does not stop you from turning it off or uninstalling it. Websites opened in a browser are not blocked.
```

---

## Italiano

**Nome dell'app** (max 30)

```
Disengage: limita i social
```

**Descrizione breve** (max 80)

```
Tieni sotto controllo le app che ti distraggono: aprile solo a tempo.
```

**Descrizione completa** (max 4000)

```
Disengage mette una breve pausa tra te e le app che ti rubano tempo. Scegli le app social e video, tienile sotto controllo e aprile solo quando lo vuoi davvero.

COME FUNZIONA
• Scegli le app di cui vuoi mantenere il controllo
• Decidi quanti minuti al giorno possono avere in totale
• Quando ne apri una, compare prima una schermata di attesa
• Finita l'attesa, scegli una sessione da 5, 10 o 15 minuti
• Allo scadere del tempo, la schermata di attesa ritorna

UNA PAUSA CHE CRESCE
La prima attesa della giornata dura 10 secondi. Ogni nuova sessione la allunga, fino a 5 minuti. Intanto brevi frasi ti invitano a fare altro o ti chiedono perché sei lì. Se esci, il conto riparte.

GIUSTA CON IL TUO TEMPO
• I minuti scorrono solo mentre usi una di queste app
• Se esci dall'app o spegni lo schermo, la sessione va in pausa
• Se chiudi prima una sessione, i minuti non usati tornano nel budget
• Un solo budget giornaliero, condiviso tra tutte le app scelte

REGOLE CHE TENGONO ANCHE QUANDO TU NON CE LA FAI
Aggiungere app o ridurre i minuti vale subito. Togliere app o aumentare i minuti vale dal giorno dopo: così un momento di debolezza non annulla il tuo piano.

RISERVATA PER COSTRUZIONE
• Niente account, pubblicità o strumenti di analisi
• Nessun accesso a internet: i tuoi dati non possono lasciare il telefono
• Nessuna cronologia di utilizzo salvata

USO DEL SERVIZIO DI ACCESSIBILITÀ
Disengage usa l'API AccessibilityService di Android per sapere quale app è in primo piano. Le serve per mostrare la schermata di attesa sulle app che hai scelto e per contare i minuti di sessione, anche quando Disengage è chiusa. Non legge testi, messaggi, password o altri contenuti dello schermo, e non invia né condivide dati. Il servizio funziona solo dopo il tuo consenso nell'app e puoi disattivarlo quando vuoi dalle impostazioni di Android.

BUONO A SAPERSI
Disengage ti aiuta a mantenere una scelta fatta da te. Non ti impedisce di disattivarla o disinstallarla. I siti aperti nel browser non vengono bloccati.
```

---

## Altri campi della scheda

| Campo | Valore |
|---|---|
| Tipo e categoria | App → **Produttività** |
| Email di contatto | disengage@cirou.app |
| Sito web | https://cirou.app |
| Privacy policy | https://cirou.app/apps/disengage/privacy/ |
| Icona | `artifacts/store/icon_512.png` |
| Feature graphic | `artifacts/store/feature_graphic_en.png` e `feature_graphic_it.png` (1024×500) |
| Screenshot telefono | `artifacts/store/screenshots/en` e `screenshots/it` (1080×1920) |

Le immagini si rigenerano con `node store/make-store-graphics.mjs`.

---

## Note di rilascio — 0.2.1 (versionCode 6)

Da incollare in Play Console nel campo *Note di rilascio* della release, così come sono: i tag indicano la lingua. Max 500 caratteri per lingua.

```
<en-US>
First release.
• Choose the apps to keep under control and set one daily time budget for all of them
• A waiting screen with a countdown appears before they open
• Sessions of 5, 10 or 15 minutes that pause when you leave the app
• Short prompts during the wait to help you do something else
• No account, no ads, no internet access
</en-US>
<it-IT>
Prima versione.
• Scegli le app da tenere sotto controllo e un tempo giornaliero condiviso tra tutte
• Prima di aprirle compare una schermata di attesa con il conto alla rovescia
• Sessioni da 5, 10 o 15 minuti che si fermano quando esci dall'app
• Brevi frasi durante l'attesa per aiutarti a fare altro
• Nessun account, nessuna pubblicità, nessun accesso a internet
</it-IT>
```
