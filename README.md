# MTGCheck 🃏🖨️

**MTGCheck** is a native Android application built for *Magic: The Gathering* players and enthusiasts. The app allows users to search for cards, generate random cards for game modes like Momir or Discord Chaos, create custom proxies/tokens, and **print card proxies directly onto 58mm Bluetooth thermal printers** using specialized dithering algorithms.

---

## 🚀 Key Features

### 🔍 Card Search (Scryfall Integration)
* Advanced card search with real-time auto-completion.
* Customizable result sorting options via Scryfall API:
  * Name (A-Z)
  * Newest First (Release Date)
  * Mana Value (CMC)
  * Rarity
  * Popularity (EDHREC Rank)
* Paginated Scryfall-like search results (10 cards per page) with direct preview, print, and card selection.

### 🎲 Game Modes
* **Discord's Chaotic Card**: Generates a random non-land paper-printed card.
* **Momir Random Vision**: Select a mana value (MV from 0 to 16) to generate a random creature card for the Momir Basic format.
* **Tokens**: Search and print official Magic tokens.

### ✍️ Custom Card / Token Generator
* Create fully custom cards or tokens by entering Card Name, Mana Cost, Type Line, Oracle Rules Text, Power, and Toughness.
* Upload custom artwork directly from your device photo gallery.
* **Help Guide Button `?`**: Interactive guide displaying the exact syntax for embedding mana symbols (`{W}`, `{U}`, `{B}`, `{R}`, `{G}`, `{C}`, `{0}`..`{20}`), TAP (`{T}`), UNTAP (`{Q}`), Paw (`{P}`), Infinity (`{∞}`), and Phyrexian/Hybrid Mana (`{W/P}`, `{W/U}`, `{2/B}`).
* **Dual Printing Modes**:
  * **Print Full Card**: Generates the complete card preview bitmap including text and artwork frame.
  * **Print Artwork Only (Magic Format)**: Resizes and stretches the image to fit official Magic card dimensions (`63mm x 88mm`), filling the entire card area without blank margins.

### 📜 Card History ("Storico")
* Automatic persistent history tracking for searched, created, or generated cards (`SEARCH`, `DISCORD`, `MOMIR`, `CUSTOM`).
* **"Edit" ("Modifica") Button**: Opens the card in the Custom Card tool with all fields pre-filled for fast editing and regeneration.
* **"Delete" & "Clear All" Buttons**: Remove individual items or wipe the entire history.
* **Quick Reprint**: Reprint any saved history card with a single tap.

### 🖨️ Bluetooth Thermal Printing & Dithering
* High-speed connection to 58mm Bluetooth thermal receipt printers (384 dots/pixels printable width).
* **Printer Memory**: The last selected printer is automatically placed at the top of the connection list with a star `★` icon (`[Last Selected]`) and restored on app launch.
* **8 Selectable Dithering / Bitmap Rendering Styles**:
  1. *Atkinson Dithering* (Recommended for high contrast and sharp line clarity)
  2. *Floyd-Steinberg Dithering* (Smooth 2D error diffusion)
  3. *Stucki Dithering* (High-definition 3-row diffusion)
  4. *Jarvis-Judice-Ninke Dithering* (Soft 12-neighbor diffusion)
  5. *Burkes Dithering* (Fast 2-row diffusion)
  6. *Sierra Dithering* (Balanced 2-row error distribution)
  7. *Halftone Bayer* (Retro comic book screen print effect)
  8. *High Contrast Threshold* (Pure 1-bit Black & White)
* In-page dithering selector for real-time live preview updating.
* **Grayscale** rendering option for monochrome previews and prints.

---

## 🛠️ Tech Stack & Dependencies

* **Language**: [Kotlin](https://kotlinlang.org/)
* **Architecture**: Android Jetpack, Coroutines & LifecycleScope
* **Networking & API**: [Retrofit 2](https://square.github.io/retrofit/) & [Gson Converter](https://github.com/google/gson)
* **Image Loading**: [Coil 2.x](https://coil-kt.github.io/coil/)
* **Thermal Printing**: [DantSu ESCPOS Thermal Printer Android](https://github.com/DantSu/ESCPOS-ThermalPrinter-Android)
* **Card Data Source**: [Scryfall API](https://scryfall.com/docs/api)
* **Mana Symbols Font**: [Mana Font](https://andrewg.ibson.name/mana/) by Andrew S. Gibson

---

## 📄 Credits & Disclaimer

* **Scryfall API**: All card data, mana costs, and artwork crops are powered by [Scryfall](https://scryfall.com/).
* **Mana Font**: Mana symbols and action icons utilize the font created by [Andrew S. Gibson / Mana Graphics](https://andrewg.ibson.name/mana/).
* **ESC/POS Printing Library**: Bluetooth printing integration provided by [DantSu ESCPOS-ThermalPrinter-Android](https://github.com/DantSu/ESCPOS-ThermalPrinter-Android).
* **Wizards of the Coast**: *Magic: The Gathering* is TM & © Wizards of the Coast LLC, a subsidiary of Hasbro, Inc. This application is unaffiliated with, endorsed, or sponsored by Wizards of the Coast.
