# 🐕 Il Segugio

**Controlla chi ti spia sul telefono. Nessun server, nessun dato raccolto, codice open source.**

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-blue.svg)](https://kotlinlang.org)

> 🔒 **Zero connessioni a internet.** Tutto resta sul tuo telefono, cifrato.  
> 👁️ **Open source MIT:** leggi il codice tu stesso. Non devi fidarti di noi.  
> 🚀 **In arrivo su Google Play.** [Lascia la tua email per la beta →](METTI-LINK-GOOGLE-FORM)

![Dashboard](screenshot_01.png)
![Livello di protezione](screenshot_02.png)
![Scansione](screenshot_03.png)
![Diario](screenshot_04.png)# Il Segugio

App Android gratuita e **open source** per chi ha paura di essere spiato o controllato sul proprio telefono ("civili paranoici", nel senso buono).

## Perché il codice è pubblico

Lo pubblichiamo per dimostrare quello che diciamo: **Il Segugio non ha un server, non manda i tuoi dati a nessuno**, e tutto quello che controlla resta sul tuo telefono. Non devi crederci sulla parola: puoi leggere il codice tu stesso, o far controllare a chiunque se ne intenda.

## Cosa fa l'app

- Controlla quali app sono installate e segnala quelle nuove o sospette
- Calcola un "livello di protezione" con consigli pratici su cosa sistemare
- Tiene un diario privato degli eventi, cifrato sul telefono
- Ricorda di fare controlli regolari

## Come è fatta (per chi capisce di codice)

- Kotlin, Android nativo (nessun framework esterno per la logica principale)
- **Zero connessioni a internet** per i dati dell'utente: nessun server, nessun account, nessun tracciamento
- Dati salvati solo sul dispositivo, cifrati con Android Keystore (`EncryptedSharedPreferences`)
- "Segugio Plus" (versione a pagamento, tramite Google Play Billing) sblocca solo funzioni di comodità (esportazione PDF, widget, storico nel tempo) — **mai** le funzioni di sicurezza di base, che restano gratuite per tutti

## Licenza

[LICENSE](LICENSE). Puoi leggerlo, copiarlo, modificarlo, purché tu lasci la nota di copyright originale.

## Chi lo fa

SafrAl Digital.
