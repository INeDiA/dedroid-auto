# DeDroid Auto

App Android personale ("Leggi messaggi") che legge ad alta voce i messaggi in Android Auto senza Google Assistant.

- Raccoglie le conversazioni dalle notifiche e le tiene solo in memoria.
- Legge solo quando si sceglie una conversazione.
- Nessuna libreria esterna, nessun permesso INTERNET.

## Compilazione

`sh build.sh` crea `out/leggimessaggi.apk`. Servono un JDK (17 o successivo) e l'SDK Android in `~/Android/Sdk`, con build-tools 36.1.0 e platform android-36.

La chiave di firma non è nel repository: senza la stessa chiave non si può aggiornare un'app già installata.

In Android Auto va attivato "Unknown sources" nelle impostazioni sviluppatore.
