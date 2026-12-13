# ITALIA TV

App Android (smartphone, tablet, Fire TV Stick con Fire OS, Android 8.0 o superiore) per la TV in diretta.

## Scaricare l'APK
Link diretto all'ultima versione: https://github.com/Felice393/italia-tv/releases/latest/download/italia-tv.apk

- **Telefono:** apri il link, scarica e consenti l'installazione da questa origine.
- **Fire TV Stick:** attiva l'installazione di app sconosciute per l'app "Downloader", poi inserisci il link.

Gli aggiornamenti si installano sopra la versione precedente senza perdere i dati.

## Cosa fa
- Canali in ordine LCN italiano, con priorità alla Campania e categorie
- Player integrato con riconnessione e passaggio automatico ai link di riserva
- Guida TV: programma in onda, successivo e palinsesto
- Impostazioni: avvio sull'ultimo canale, frequenza di aggiornamento, aggiornamento manuale

## Telecomando Fire TV
| Tasto | Azione |
|---|---|
| Su / Giù (schermo intero) | canale successivo / precedente |
| Sinistra (schermo intero) | torna all'elenco |
| Centro o Destra (schermo intero) | mostra i comandi |
| Avanti / Indietro veloce | canale successivo / precedente |
| Play/Pausa | pausa e ripresa |
| Menu | numero canale, guida, impostazioni |
| Indietro | torna all'elenco; due volte per uscire |

## Liste dei canali
Sono in `app/src/main/assets/liste.txt`: si modificano da GitHub e l'app le rilegge al successivo aggiornamento.
Servono link diretti a file `.m3u` o `.m3u8`.

La numerazione è in `app/src/main/assets/lcn.json` (nazionale al 10/12/2026, Campania da elenco MIMIT del 29/04/2024).
La guida TV è il file XMLTV di epgshare01.

## Limiti
I flussi sono pubblicati da terzi: possono smettere di funzionare in qualsiasi momento.
I preferiti, previsti all'inizio, sono stati esclusi su richiesta.
