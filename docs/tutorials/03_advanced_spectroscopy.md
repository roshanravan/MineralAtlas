# Track 3 Tutorial: Advanced 7-Modality Spectroscopy Companion

- **Feature ID:** `lab.advanced_spectroscopy` (parent: `lab.absorption_spectra` inside **OpticsLab**)
- **Access Paths:** **Gemology → Spectroscopy, UV & Refractometer Lab → Advanced 7-Modality tab**, or search `"FTIR"`, `"Raman"`, `"PL"`, `"LIBS"`, `"EDXRF"`, `"XRD"`, or `"import spectrum"` in Universal Search.
- **Supported Modalities (7):**
  1. **Raman Spectroscopy** (`cm⁻¹` Raman shift — including negative anti-Stokes shifts!)
  2. **FTIR** (`cm⁻¹` wavenumber, Mid-IR / Near-IR)
  3. **Photoluminescence (PL)** (`nm` wavelength or `eV` photon energy)
  4. **UV-Vis-NIR Absorption / Transmission** (`nm`)
  5. **LIBS** (`nm` atomic emission lines)
  6. **EDXRF** (`keV` characteristic X-ray lines)
  7. **Powder / Single-Crystal XRD** (`°2θ` Bragg angle or `d`-spacing in `Å`)

---

## 1. Scientific Safeguards & Calculations

### C11 Modality-Specific Axis Validation
Many generic plotting tools reject negative X-axis values or misapply physical bounds. MineralAtlas enforces **C11 modality-specific physical domain validation** on every imported XY table (`.csv`, `.tsv`, `.txt`):
- **Raman:** Allows **negative anti-Stokes Raman shift** values (e.g., `-520 cm⁻¹` to `+4500 cm⁻¹`) while rejecting `NaN`, `Infinity`, or empty/non-monotonic malformed headers.
- **FTIR:** Positive wavenumbers (`cm⁻¹`, typically `400–8000 cm⁻¹`).
- **UV-Vis-NIR / PL / LIBS:** Positive wavelengths (`nm`) or energies (`eV`).
- **EDXRF:** Positive photon energy (`keV`, e.g., `0.1–60 keV`).
- **XRD:** Positive `°2θ` (`0° < 2θ < 180°`).

### Unfiltered Local Maxima Detection (Honest Peak Picking)
When you import a local experimental spectrum, MineralAtlas detects **unfiltered local maxima** (`y[i] > y[i-1] && y[i] >= y[i+1]`, above user-adjustable relative prominence threshold) and overlays documented reference band regions for visual inspection — **without** claiming automated mineral/treatment identification or bundling restricted third-party RRUFF experimental spectrum curves.

### Raman Shift ↔ Wavelength Conversion Formula
Given laser excitation wavelength \(\lambda_0\) (nm) and observed scattered wavelength \(\lambda_s\) (nm):

$$\Delta\tilde{\nu}\;(\text{cm}^{-1}) = \left(\frac{1}{\lambda_0} - \frac{1}{\lambda_s}\right) \times 10^{7}$$

For example, with a `532.0 nm` Nd:YAG laser and diamond's first-order Raman line at `572.53 nm`:
$$\Delta\tilde{\nu} = \left(\frac{1}{532.0} - \frac{1}{572.53}\right) \times 10^7 \approx 1332.0\;\text{cm}^{-1}$$

---


## Verified Android Runtime Screenshot (v1.5.0 Build 57 · API 36 · Offline)

![Advanced 7-Modality Spectroscopy Companion (Raman, FTIR, PL, UV-Vis-NIR, LIBS, EDXRF, XRD) running offline on Android API 36 (Build 57)](../illustrated/screenshots/v150-03-advanced-spectroscopy.webp)

*Advanced 7-Modality Spectroscopy Companion (Raman, FTIR, PL, UV-Vis-NIR, LIBS, EDXRF, XRD) running offline on Android API 36 (Build 57)*

## 2. Step-by-Step Worked Example (Fictional Trade Scenario)

**Scenario (Fictional):** A gemological lab screens a `1.45 ct` colorless Round Brilliant diamond suspected of being CVD synthetic or HPHT-treated Type IIa using locally recorded FTIR and `514 nm` PL XY files.

### Walkthrough in MineralAtlas
1. Open **Gemology → Spectroscopy, UV & Refractometer Lab → Advanced 7-Modality**.
2. Consult the **Instrument Selection Advisor** for *"Diamond Type & CVD Screening"*:
   - Recommends **FTIR** (confirming absence of nitrogen absorption `1130–1344 cm⁻¹` for Type IIa) followed by **Liquid-Nitrogen PL (`514 nm` / `633 nm`)** (checking for the `736.6 / 736.9 nm` SiV⁻ doublet).
3. Tap **Import Local Spectrum (XY)**, select `Modality = PL (nm)`, and load a local `.csv` file with columns `wavelength_nm,intensity`.
4. Verify `C11` validation succeeds and inspect detected local maxima:
   - Peak detected at **`736.7 nm`** → aligns with the documented **SiV⁻ (`737 nm` doublet)** reference marker in the PL reference table.
5. Switch to `Modality = Raman (cm⁻¹)` to test an anti-Stokes/Stokes scan spanning `-1332 cm⁻¹` to `+1332 cm⁻¹`: verify negative Raman shift values are accepted without error (`C11`).
6. Tap **Attach Summary to Shared Jewelry Record** to save the modality, file SHA-256 hash, detected peak list, and operator notes directly into the stone's Examination Workbench dossier.

---

## 3. Limitations

- Reference band tables summarize published scientific literature values and COD crystallographic unit-cell parameters; they do **not** include bundled third-party experimental spectral libraries.
- Peak alignment is a visual & analytical aid — final treatment, synthetic, or species determinations require calibrated laboratory instrumentation and trained spectroscopic interpretation (accounting for baseline drift, fluorescence background, laser excitation, and sample orientation).
