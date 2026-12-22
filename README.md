# MTGCheck 🃏🖨️

**MTGCheck** è un'applicazione Android nativa sviluppata per gli appassionati di *Magic: The Gathering*. L'app permette di cercare carte, generare carte casuali per modalità di gioco come Momir o Discord Chaos, creare carte/token custom personalizzati e **stampare proxy su stampanti termiche Bluetooth da 58mm** con algoritmi di dithering dedicati.

---

## 🚀 Funzionalità Principali

### 🔍 Cerca Carta (Integrazione Scryfall)
* Ricerca avanzata di carte con autocomplete in tempo reale.
* Ordinamento personalizzabile dei risultati secondo le API di Scryfall:
  * Nome (A-Z)
  * Più recenti (Data di rilascio)
  * Costo di Mana (CMC)
  * Rarità
  * Popolarità (EDHREC Rank)
* Se la ricerca restituisce più risultati, viene mostrata una lista di selezione per scegliere la versione o l'edizione esatta desiderata.

### 🎲 Modalità di Gioco
* **Discord's Chaotic Card**: Genera una carta casuale non-terra da carta stampata.
* **Momir Random Vision**: Seleziona un valore di mana (MV da 0 a 16) e genera una creatura casuale per il formato Momir Basic.
* **Token go brr**: Cerca e stampa token ufficiali di Magic.

### ✍️ Genera Carta Custom / Token
* Crea carte o token totalmente personalizzati inserendo Nome, Costo di Mana, Tipo, Testo Regole, Forza e Costituzione.
* Caricamento di artwork personalizzate dalla galleria del telefono.
* **Pulsante Guida `?`**: Guida interattiva che mostra la sintassi per inserire simboli mana (`{W}`, `{U}`, `{B}`, `{R}`, `{G}`, `{C}`, `{0}`..`{20}`), TAP (`{T}`), UNTAP (`{Q}`), Zampa (`{P}`), Infinito (`{∞}`) e Mana Firexiano/Ibrido (`{W/P}`, `{W/U}`, `{2/B}`).
* **Doppia Modalità di Stampa**:
  * **Stampa Carta Completa**: Genera l'anteprima bitmap della carta intera con testo e riquadro artwork.
  * **Stampa Solo Artwork (Formato Magic)**: Ridimensiona l'immagine nelle proporzioni ufficiali di una carta di Magic (`63mm x 88mm`) riempiendo l'intero riquadro senza spazi bianchi.

### 📜 Storico Carte ("Storico")
* Salvataggio automatico di tutte le carte cercate, create o generate (`RICERCA`, `DISCORD`, `MOMIR`, `CUSTOM`).
* **Pulsante "Modifica"**: Apre la carta nello strumento Custom Card con tutti i campi precompilati per modificarla e rigenerarla rapidamente.
* **Pulsante "Elimina" & "Elimina Tutto"**: Rimuove singoli elementi o svuota l'intero storico.
* **Ristampa Rapida**: Consente di ristampare qualsiasi carta dello storico con un singolo tocco.

### 🖨️ Stampa Termica Bluetooth & Dithering
* Connessione rapida a stampanti termiche Bluetooth da 58mm (384 pixel/dots di larghezza).
* **Memorizzazione Stampante**: L'ultima stampante selezionata viene evidenziata in cima alla lista con la stella `★` e ripristinata automaticamente all'avvio dell'app.
* **8 Stili di Dithering / Rendering Bitmap**:
  1. *Atkinson Dithering* (Consigliato per nitidezza e contrasto elevato)
  2. *Floyd-Steinberg Dithering* (Sfumature morbide 2D)
  3. *Stucki Dithering* (Alta definizione a 3 righe)
  4. *Jarvis-Judice-Ninke Dithering* (Sfumature ad alta risoluzione)
  5. *Burkes Dithering* (Rendering rapido a 2 righe)
  6. *Sierra Dithering* (Bilanciato)
  7. *Halftone Bayer* (Effetto retino stile fumetto)
  8. *Soglia Bianco/Nero* (High Contrast 1-bit)
* Opzione **Scala di Grigi** per anteprime e stampe monocromatiche.

---

## 🛠️ Tecnologie Utilizzate

* **Linguaggio**: [Kotlin](https://kotlinlang.org/)
* **Architettura**: Android Jetpack, Coroutines & LifecycleScope
* **Rete & API**: [Retrofit 2](https://square.github.io/retrofit/) & [Gson Converter](https://github.com/google/gson)
* **Caricamento Immagini**: [Coil 2.x](https://coil-kt.github.io/coil/)
* **Stampa Termica**: [DantSu ESCPOS Thermal Printer Android](https://github.com/DantSu/ESCPOS-ThermalPrinter-Android)
* **Fonte Dati Carte**: [Scryfall API](https://scryfall.com/docs/api)
* **Font Simboli Mana**: [Mana Font](https://andrewg.ibson.name/mana/) da Andrew S. Gibson

---

## 📄 Crediti & Dichiarazione di Non Affiliazione

* **Scryfall API**: Tutti i dati delle carte, i costi di mana e le immagini di anteprima sono forniti da [Scryfall](https://scryfall.com/).
* **Mana Font**: I simboli mana e le icone di azionamento utilizzano il font creato da [Andrew S. Gibson / Mana Graphics](https://andrewg.ibson.name/mana/).
* **Libreria ESC/POS**: Integrazione per la stampa Bluetooth fornita da [DantSu ESCPOS-ThermalPrinter-Android](https://github.com/DantSu/ESCPOS-ThermalPrinter-Android).
* **Wizards of the Coast**: *Magic: The Gathering* è un marchio registrato © di Wizards of the Coast LLC, una controllata di Hasbro, Inc. Questa applicazione non è affiliata, approvata né sponsorizzata da Wizards of the Coast.
