# DeDroid Auto

App Android personale che legge ad alta voce i messaggi in Android Auto senza Google Assistant.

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
