# DeDroid Auto

App Android personale che legge ad alta voce i messaggi in Android Auto senza Google Assistant.

DeDroid Auto è pensata per telefoni Android degoogled, cioè senza i servizi Google: /e/OS, sistemi con microG e simili. Android Auto deve essere già installato e funzionante. Finora è stata provata solo su /e/OS con Android 16; richiede Android 13 o successivo.

*DeDroid Auto is made for degoogled Android phones, meaning phones without Google services: /e/OS, systems with microG and similar. Android Auto must already be installed and working. So far it has only been tested on /e/OS with Android 16; it requires Android 13 or later.*

- Raccoglie le conversazioni dalle notifiche e le tiene solo in memoria.
- Legge solo quando si sceglie una conversazione.
- Nessuna libreria esterna, nessun permesso INTERNET.

## Compilazione

`sh build.sh` crea `out/leggimessaggi.apk`. Servono un JDK (17 o successivo) e l'SDK Android in `~/Android/Sdk`, con build-tools 36.1.0 e platform android-36.

La chiave di firma non è nel repository: senza la stessa chiave non si può aggiornare un'app già installata.

### Su GitHub

- A ogni pull request, GitHub controlla che l'app compili. L'APK di prova usa una chiave usa e getta e viene scartato.
- Quando si pubblica una release con tag `build-N`, GitHub compila, firma e allega l'APK alla release.

La chiave sta nel segreto `SIGNING_KEY` del repository (il file keystore in base64). Se manca, la build della release si ferma con un errore.

In Android Auto va attivato "Unknown sources" nelle impostazioni sviluppatore.
