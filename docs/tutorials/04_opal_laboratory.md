# Track 4 Tutorial: Opal Laboratory

- **Feature ID:** `lab.opal_lab`
- **Access Paths:** **Gemology → Opal Laboratory**, **Tools → Specialized laboratories → Opal Laboratory**, or search `"opal"`, `"hydrophane"`, `"N1 N9"`, `"play of color"`, or `"triplet"` in Universal Search.
- **Core Capabilities:** Dual-layer scientific (`Opal-A`, `Opal-CT`, `Opal-C`) vs. commercial classification, uncalibrated `N1–N9` neutral body-tone guide, explicit brightness polarity, **C12 Play-of-Color vs. Matrix Pattern contradiction guard**, **CONF-OP-005 Hydrophane Non-Immersion Safety Protocol**, original vector schematic diagrams (`Solid`, `Boulder`, `Doublet`, `Triplet`), and persistence into the Shared Jewelry Record.

---

## 1. Scientific & Bench Safeguards

1. **Dual-Layer Classification:** Strictly separates **structural mineralogy** (amorphous hydrated silica `Opal-A`, disordered cristobalite-tridymite `Opal-CT`, ordered `Opal-C`) from **commercial trade types** (*Black Opal*, *Dark/Semi-Black Opal*, *Light/White Opal*, *Crystal Opal*, *Boulder Opal*, *Matrix Opal*, *Fire Opal*, *Hydrophane Opal*).
2. **N1–N9 Body-Tone Guide (Uncalibrated Display Warning):** Displays the standard `N1` (jet black) through `N9` (white) neutral reference ramp (`N1–N4` Black, `N5–N6` Dark, `N7–N9` Light) with an explicit banner reminding the user that Android OLED/LCD screens are uncalibrated and physical Munsell / GIA / Australian master tone scales must be used under standardized daylight illumination (`D55–D65`).
3. **C12 Pattern Separation Guard:** Strictly separates **Play-of-Color Patterns** (*Harlequin*, *Pinfire*, *Flash*, *Rolling Flash*, *Ribbon*, *Chinese Writing*, *Flagstone*, *Floral*, *Straw*, *Broadflash*) from **Matrix / Host-Rock Patterns** (*Honeycomb* / *Digit* / *Cellular* / *Snakeskin* / *Ironstone Matrix*) and raises a `C12` contradiction alert if an incompatible host-rock pattern is assigned to a solid crystal opal or misclassified as play-of-color.
4. **CONF-OP-005 Hydrophane Safety Protocol:** Whenever **Hydrophane** (e.g., many Ethiopian Wollo opals) is selected or suspected, MineralAtlas displays a prominent **DO NOT IMMERSE** protocol warning:
   - Never run hydrostatic Specific Gravity in water or heavy liquids on suspected hydrophane opal.
   - Water absorption temporarily turns hydrophane translucent/colorless, alters weight and RI, and uneven drying can induce **crazing / cracking**.
   - Avoid ultrasonic cleaners, steam, oils, lotions, and rapid thermal shock.

---


## Verified Android Runtime Screenshot (v1.5.0 Build 57 · API 36 · Offline)

![Opal Laboratory on Android API 36 (Build 57) showing Opal-A/CT/C classification, N1–N9 tone scale, C12 pattern guard, and CONF-OP-005 hydrophane safety](../illustrated/screenshots/v150-04-opal-lab.webp)

*Opal Laboratory on Android API 36 (Build 57) showing Opal-A/CT/C classification, N1–N9 tone scale, C12 pattern guard, and CONF-OP-005 hydrophane safety*

## 2. Step-by-Step Worked Example (Fictional Trade Scenario)

**Scenario (Fictional):** A dealer examines two oval cabochons at a trade show:
- **Stone A:** `4.15 ct` oval cabochon (`13.2 × 9.8 × 4.6 mm`), dark body tone (`N3`), vivid green-blue-red *Rolling Flash* play-of-color, opaque dark potch backing with a natural undulating potch-to-color seam visible along the girdle.
- **Stone B:** `3.60 ct` translucent light (`N8`) cabochon from a lot labeled *"Ethiopian Crystal Opal"*, exhibiting a distinct *Honeycomb* structural pattern and slight tackiness to a dry fingertip.

### Walkthrough in MineralAtlas
1. **Examine Stone A:**
   - Open **Opal Laboratory**.
   - Select **Construction:** `Solid Opal` (verify against the **Assembled vs. Solid Schematic Diagram**: undulating natural potch seam vs. flat cement line of a Doublet or clear quartz dome cap of a Triplet).
   - Select **Body Tone:** `N3` (classifies as **Black Opal** range `N1–N4`), **Brightness:** `4 / 5` (explicit polarity: `1 = Faint` to `5 = Brilliant`), **Play-of-Color Pattern:** `Rolling Flash`.
   - Save directly to the Shared Jewelry Record (`REC-OPAL-A`).
2. **Examine Stone B:**
   - Select **Origin / Structural Behavior:** `Hydrophane Suspected` → **CONF-OP-005 Non-Immersion Banner** activates immediately (blocks suggesting water-immersion SG testing).
   - Select **Structural / Matrix Pattern:** `Honeycomb / Cellular` (kept separate from Play-of-Color patterns under `C12`).
   - Run **Trade Disclosure Checker** if any sugar/smoke/dye enhancement is suspected (many porous hydrophane opals are smoke- or dye-treated to mimic black opal).

---

## 3. Limitations

- Display colors for `N1–N9` tone and play-of-color illustrations are educational references only; mobile screens vary in gamma, color temperature, and ambient reflection.
- Separating natural smoke-treated vs. untreated dark hydrophane opal requires microscopic and/or advanced laboratory testing (magnification, UV fluorescence, Raman/FTIR).
