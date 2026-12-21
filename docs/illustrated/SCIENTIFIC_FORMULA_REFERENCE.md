# Scientific formula reference
> MineralAtlas v1.0.0-rc4 (Build 45) is a Release Candidate. Features, content, calculations and interface may change before official release.

Mathematical relationships describe idealized inputs. Dimensions, densities, fabrication allowances and spot prices are supplied by the operator. Retain input precision and round only when reporting.

<a id="pm-value"></a>
### Precious Metal Value Calculator

`pm_value` · Exact Mathematical

**Relationship:** Value = Weight_g × (Fineness / 1000) × (SpotPricePerOzt / 31.1034768)

**Inputs and units:** Gross Metal Weight (g) · Fineness (‰, e.g. 750 for 18K, 925 for Sterling) · Spot Price per Troy Ounce · Currency selection

**Outputs:** Fine Metal Weight · Price per Fine Gram · Price per Alloy Gram · Gross Alloy Weight

**Assumptions and limits:** Uses user-entered spot price ($currency ${fmt(spotPricePerTroyOz, 2)}/ozt) and fineness ${fmt(finenessPermille, 1)}‰. Intrinsic melt value only — excludes refining fees, design/labor value, gemstones, or dealer spread. A purity stamp does not guarantee assayed fineness.

**Source cited by app:** ISO 9202 Fineness Standard · Troy Ounce = 31.1034768 g

**Validation conditions**

- `if (weightGrams <= 0 || finenessPermille !in 0.1..1000.0 || spotPricePerTroyOz < 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pm-karat-fineness"></a>
### Karat & Fineness Converter

`pm_karat_fineness` · Exact Mathematical

**Relationship:** ‰ = (K/24)×1000 = %×10 = (Zolotnik/96)×1000 = (Loth/16)×1000

**Inputs and units:** Enter selected unit value · Karat, Millesimal, Percent, Zolotnik, Loth

**Outputs:** Millesimal Fineness (ISO 9202) · Gold Karat (24-part) · Weight Percentage · Historical Russian Zolotnik (96-part) · Historical German/Austrian Loth (16-part)

**Assumptions and limits:** Converted from $inputSystem = ${fmt(value, 2)}. Karat applies to gold only; Loth applies historically to silver. Nominal stamp values can differ slightly from exact fractions (e.g., 14K = 583.3‰ vs. 585‰ European mark).

**Source cited by app:** ISO 9202 · CIBJO Precious Metals Blue Book · Corti (2003)

**Validation conditions**

- `if (value <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pm-pure-content"></a>
### Pure Metal Content Calculator

`pm_pure_content` · Exact Mathematical

**Relationship:** Fine = Gross × (Fineness / 1000); Alloy = Gross − Fine

**Inputs and units:** Gross Alloy Weight (g) · Fineness (‰, 0.1–1000)

**Outputs:** Fine Precious Metal · Non-Precious / Alloying Base · Gross Weight

**Assumptions and limits:** Assumes solid homogeneous alloy at ${fmt(finenessPermille, 1)}‰. Does not apply to plated, gold-filled, vermeil, or bimetallic pieces.

**Source cited by app:** Grimwade — Basic Metallurgy of the Precious Metals

**Validation conditions**

- `if (grossGrams <= 0 || finenessPermille !in 0.1..1000.0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pm-alloy-prep"></a>
### Alloy Preparation Calculator

`pm_alloy_prep` · Exact Mathematical

**Relationship:** Pure = TargetWeight × (TargetFineness / 1000); MasterAlloy = TargetWeight − Pure

**Inputs and units:** Target Total Alloy Weight (g) · Target Fineness (‰, e.g. 750) · Silver Share of Master Alloy (%)

**Outputs:** Fine Precious Metal (1000‰) · Total Master / Base Alloy · Example Split — Silver · Example Split — Copper/Other · Finished Batch Weight

**Assumptions and limits:** Assumes 999.9+ pure starting bullion and zero volatilization loss. Allow slight over-fineness tolerance (+1–2‰) when casting to satisfy statutory assay minimums; zinc volatilizes at high melt temperatures.

**Source cited by app:** Corti (WGC) · Handy & Harman (1914)

**Validation conditions**

- `if (targetTotalGrams <= 0 || targetFineness !in 1.0..999.9 || silverShareOfBasePct !in 0.0..100.0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pm-alloy-dilution"></a>
### Alloy Dilution Calculator

`pm_alloy_dilution` · Exact Mathematical

**Relationship:** AddedBase = W × (F_current − F_target) / F_target

**Inputs and units:** Current Metal Weight (g) · Current Fineness (‰, e.g. 750 for 18K) · Lower Target Fineness (‰, e.g. 585 for 14K)

**Outputs:** Base / Master Alloy to Add (0‰) · Final Total Batch Weight · Conserved Fine Metal · Target Karat Equivalent

**Assumptions and limits:** Added alloy contains 0‰ of the target precious metal. Verify base alloy color compatibility (yellow vs. rose vs. white) before melting.

**Source cited by app:** Grimwade — Basic Metallurgy · Gee (1881)

**Validation conditions**

- `if (currentGrams <= 0 || currentFineness !in 1.0..1000.0 || targetFineness !in 1.0..<currentFineness) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pm-alloy-enrichment"></a>
### Alloy Enrichment Calculator

`pm_alloy_enrichment` · Exact Mathematical

**Relationship:** AddedMetal = W × (F_target − F_current) / (F_added − F_target)

**Inputs and units:** Current Metal Weight (g) · Current Fineness (‰, e.g. 585) · Higher Target Fineness (‰, e.g. 750) · Added Fine Metal Purity (‰, default 999.9)

**Outputs:** High-Fineness Metal to Add · Final Batch Weight · Round-Trip Verified Fineness

**Assumptions and limits:** Assumes accurate assayed starting fineness (${fmt(currentFineness, 1)}‰) and clean uncontaminated scrap. Do not mix solder-heavy or unknown white-gold nickel scrap with yellow gold without refining.

**Source cited by app:** Grimwade — Basic Metallurgy · Handy & Harman (1914)

**Validation conditions**

- `if (currentGrams <= 0 || currentFineness !in 1.0..<targetFineness || targetFineness !in 1.0..<addedFineness || addedFineness > 1000.0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pm-mixed-karat"></a>
### Mixed Karat Calculator

`pm_mixed_karat` · Exact Mathematical

**Relationship:** F_mix = Σ(W_i × F_i) / Σ(W_i)

**Inputs and units:** Lot 1 (g) · Fineness 1 (‰) · Lot 2 (g) · Fineness 2 (‰) · Lot 3 (g, opt) · Fineness 3 (‰)

**Outputs:** Resulting Fineness · Resulting Karat · Total Combined Weight · Total Fine Precious Metal · Lots Combined

**Assumptions and limits:** Assumes all lots belong to the same precious metal family and melt homogeneously. Mixed melt may fall between legal hallmark grades (e.g., 16K) and require enrichment or dilution before hallmarking.

**Source cited by app:** ISO 9202 Mass Balance

**Validation conditions**

- `if (valid.isEmpty()) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pm-weight-conv"></a>
### Metal Weight Converter

`pm_weight_conv` · Exact Mathematical

**Relationship:** 1 ozt = 31.1034768 g = 20 dwt = 480 grains; 1 ct = 0.2 g

**Inputs and units:** Weight (selected unit) · g, ozt, dwt, gr, kg, ct

**Outputs:** Grams (g) · Kilograms (kg) · Troy Ounces (ozt) · Pennyweights (dwt) · Troy Grains (gr) · Metric Carats (ct)

**Assumptions and limits:** Input: ${fmt(value, 4)} $fromUnit. Uses troy ounces (31.1034768 g), NOT avoirdupois ounces (28.3495 g).

**Source cited by app:** NIST Special Publication 811 · CIBJO

**Validation conditions**

- `if (value <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pm-density-est"></a>
### Metal Density Estimator

`pm_density_est` · Theoretical Harmonic Rule

**Relationship:** ρ_alloy = 1 / Σ(w_i / ρ_i)

**Inputs and units:** Au % (ρ 19.32) · Ag % (ρ 10.49) · Cu % (ρ 8.96) · Other % · 4th Element Density (g/cm³, Pd 12.02, Pt 21.45, Ni 8.91)

**Outputs:** Theoretical Alloy Density · Volume per 10 g · Composition Sum

**Assumptions and limits:** Ideal volume additivity of constituent pure elements at 20 °C. Real solid-solution alloys and castings typically vary ±1–3% due to lattice contraction/expansion and cast porosity.

**Source cited by app:** Grimwade — Basic Metallurgy · Corti (WGC)

**Validation conditions**

- `if (valid.isEmpty() || abs(sumPct - 100.0) > 0.5) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pm-replacement"></a>
### Metal Replacement Weight Calculator

`pm_replacement` · Exact Volume Ratio

**Relationship:** W_new = W_old × (ρ_new / ρ_old)

**Inputs and units:** Original Piece Weight (g) · Original Alloy Density (g/cm³) · Target Alloy Density (g/cm³)

**Outputs:** Target Alloy Weight · Density Ratio (ρ_new / ρ_old) · Weight Difference · Model Volume

**Assumptions and limits:** Identical finished metal volume (excluding gemstones and hollow wall changes). Different casting shrinkage or wall thickness adjustments (e.g., thinner platinum prongs vs. gold) will alter final weight.

**Source cited by app:** PGI / World Gold Council Casting Conversion

**Validation conditions**

- `if (originalGrams <= 0 || originalDensity <= 0 || targetDensity <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pm-scrap-parcel"></a>
### Scrap & Parcel Calculator

`pm_scrap_parcel` · Exact Mathematical

**Relationship:** TotalFine = Σ(W_i × F_i/1000); MeltValue = TotalFine × (Spot / 31.1034768)

**Inputs and units:** Lot 1 (g) · Fineness 1 (‰) · Lot 2 (g) · Fineness 2 (‰) · Spot Price per Troy Ounce · Currency selection

**Outputs:** Total Gross Scrap Weight · Total Fine Metal Content · Average Parcel Fineness · Total Intrinsic Melt Value

**Assumptions and limits:** ${valid.size} verified-metal lots at $currency ${fmt(spotPricePerOz, 2)}/ozt. Deduct all gemstones, watch movements, steel springs inside clasps, and solder joints before weighing.

**Source cited by app:** CIBJO / Refining Trade Settlement Practice

**Validation conditions**

- `if (valid.isEmpty() || spotPricePerOz < 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pm-refining-return"></a>
### Refining Return Calculator

`pm_refining_return` · Commercial Formula

**Relationship:** NetReturn = (Fine_g × Recovery% × SpotPerGram) − Fees

**Inputs and units:** Gross Scrap Weight (g) · Expected Fineness (‰) · Spot Price per Troy Ounce · Recovery (%) · Assay Fee · Currency selection

**Outputs:** Gross Intrinsic Melt Value · Payable Fine Metal · Melt / Assay / Treatment Fee · Estimated Net Refining Payout

**Assumptions and limits:** User-entered recovery (${fmt(recoveryPct, 1)}%) and fixed assay/melt fee ($currency ${fmt(assayFee, 2)}). Actual refiner settlement depends on fire-assay melt loss, stone burnout, and refiner fee schedule.

**Source cited by app:** Commercial Precious Metal Refining Settlement

**Validation conditions**

- `if (grossGrams <= 0 || finenessPermille !in 0.1..1000.0 || spotPricePerOz < 0 || recoveryPct !in 1.0..100.0 || assayFee < 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pm-net-weight"></a>
### Net Metal Weight Calculator

`pm_net_weight` · Exact / Estimated Gem Deduction

**Relationship:** NetMetal_g = Gross_g − (TotalGemCarats × 0.2) − NonMetal_g

**Inputs and units:** Gross Mounted Weight (g) · Total Gemstone Weight (ct) · Other Non-Metal Weight (g)

**Outputs:** Gross Mounted Weight · Gemstone Deduction · Non-Metal Deduction (springs, enamel, cement) · Estimated Net Metal Weight

**Assumptions and limits:** 1 metric carat = 0.200 g exact. If gemstone weights are estimated via dimensions, resulting net metal weight is an estimate only. Watch for hidden steel clasp springs or loaded bangles.

**Source cited by app:** Metric Carat Standard (1 ct = 200 mg)

**Validation conditions**

- `if (grossGrams <= 0 || totalGemCarats < 0 || otherNonMetalGrams < 0) return null`
- `if (netMetal < 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pm-purchase-offer"></a>
### Purchase Offer Calculator

`pm_purchase_offer` · Commercial Formula

**Relationship:** Offer = MeltValue × (1 − Margin%) − FixedDeduction

**Inputs and units:** Net Metal Weight (g) · Fineness (‰) · Spot Price per Troy Ounce · Buying Margin (%) · Fixed Fee · Currency selection

**Outputs:** Intrinsic Melt Value · Buyer Margin / Spread · Fixed Handling / Testing Deduction · Offer Price per Gross Gram

**Assumptions and limits:** User-entered buying margin (${fmt(marginPct, 1)}%) and spot price. Applies to bullion/scrap buying; antique, signed, or estate jewelry may carry value far above metal melt.

**Source cited by app:** Retail / Estate Precious Metal Purchasing Practice

**Validation conditions**

- `if (netGrams <= 0 || finenessPermille !in 0.1..1000.0 || spotPricePerOz < 0 || marginPct !in 0.0..95.0 || fixedDeduction < 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pm-solder-comp"></a>
### Solder Composition Calculator

`pm_solder_comp` · Metallurgical Estimate

**Relationship:** Plumb Karat Au% preserved; remaining (100−Au%) partitioned into Ag, Cu, and Zn/In flow depressant

**Inputs and units:** Target Gold Karat (8–22) · Solder Batch Weight (g) · Hard, Medium, Easy, Extra-Easy

**Outputs:** Fine Gold · Fine Silver · Copper · Zinc / Indium Flow Depressant · Indicative Flow Range

**Assumptions and limits:** Cadmium-free plumb karat gold solder formulation for yellow gold. Actual solidus/liquidus depends heavily on exact ternary/quaternary phase diagram and manufacturer deoxidizers. Never use cadmium-bearing solders due to toxic fumes.

**Source cited by app:** Grimwade — Basic Metallurgy · World Gold Council Soldering Handbook

**Validation conditions**

- `if (karat !in 8.0..22.0 || batchGrams <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="br-size-conv"></a>
### Bracelet Size Converter

`br_size_conv` · Exact + Fit Allowance

**Relationship:** FinishedLength = WristCircumference + FitAllowance

**Inputs and units:** Tight Wrist Circumference (mm) · Snug, Comfort, Loose

**Outputs:** Wrist Circumference · Fit Allowance ($fitStyle) · Recommended Finished Length

**Assumptions and limits:** Standard allowances: Snug +0.5 in (12.7 mm), Comfort +0.75 in (19.1 mm), Loose +1.0 in (25.4 mm). Thick-walled cuffs, wide link bracelets, or large-diameter bead strands require extra inner-circumference clearance.

**Source cited by app:** Standard Jewelry Sizing Conventions

**Validation conditions**

- `if (wristMm !in 90.0..300.0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="br-bangle-size"></a>
### Bangle Size Calculator

`br_bangle_size` · Geometric Formula

**Relationship:** P ≈ π[3(a+b) − √((3a+b)(a+3b))] / C = π × InnerDiameter

**Inputs and units:** Inner Minor Axis (mm) · Oval Bangle · Circular Bangle · Inner Major Axis (mm) · Inner Diameter (mm)

**Outputs:** Shape · Inner Circumference · Equivalent Round Diameter · Reference Bangle Size Band

**Assumptions and limits:** Slip-on solid bangles must clear the widest folded-hand knuckle circumference; hinged oval bangles fit wrist directly. Regional bangle size codes vary slightly by workshop.

**Source cited by app:** Standard Bangle Sizing · Ramanujan Ellipse Geometry

**Validation conditions**

- `if (innerMajorMm !in 35.0..110.0) return null`
- `if (minor !in 30.0..innerMajorMm) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="br-bangle-weight"></a>
### Bangle Metal Weight Estimator

`br_bangle_weight` · Geometric Estimate

**Relationship:** W = (A_outer − A_inner) × MeanPerimeter × ρ / 1000

**Inputs and units:** Inner Major Ø (mm) · Inner Minor Ø (mm) · Width (mm) · Thickness (mm) · Hollow Wall (0=Solid) · Density (g/cm³) · D-Shape / Half-Round, Flat, Round Tube/Wire, Comfort-Fit

**Outputs:** Estimated Metal Weight · Cross-Section Net Area · Mean Path Circumference · Metal Volume

**Assumptions and limits:** Uniform $profile cross-section (${fmt(widthMm, 1)} × ${fmt(thicknessMm, 1)} mm) at ρ = ${fmt(density, 2)} g/cm³. Excludes hinges, safety clasps, stone cutouts, and decorative engraving; hollow weights vary significantly with wall thickness tolerance.

**Source cited by app:** Pappus Centroid Volume Theorem

**Validation conditions**

- `if (innerMajorMm !in 35.0..110.0 || innerMinorMm !in 30.0..innerMajorMm || widthMm <= 0 || thicknessMm <= 0 || density <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="br-tennis"></a>
### Tennis Bracelet Calculator

`br_tennis` · Geometric Estimate

**Relationship:** Count = floor((Length − Clasp) / (StoneDiam + Gap)); TCW = Count × CaratPerStone

**Inputs and units:** Length (mm) · Clasp (mm) · Stone Ø (mm) · Link Gap (mm) · Carat per Stone (ct)

**Outputs:** Estimated Stone Count · Estimated Total Carat Weight · Link Pitch (Stone + Metal Gap) · Actual Fitted Length

**Assumptions and limits:** Uniform stones (${fmt(stoneDiamMm, 2)} mm, ${fmt(caratPerStone, 3)} ct each) with ${fmt(settingGapMm, 2)} mm metal articulation gap. 4-prong basket, bezel, and S-link hinges have different link pitches; always confirm against CAD/bench sample.

**Source cited by app:** Geometric Pitch Layout · Melee & Parcel Standard

**Validation conditions**

- `if (lengthMm <= claspMm || stoneDiamMm <= 0.5 || settingGapMm < 0 || caratPerStone <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="br-link"></a>
### Link Bracelet Calculator

`br_link` · Geometric Estimate

**Relationship:** Count = floor((L − Clasp) / Pitch); Weight = Count × W_link + W_clasp

**Inputs and units:** Length (mm) · Clasp (mm) · Link Pitch (mm) · Weight/Link (g) · Clasp Weight (g)

**Outputs:** Link Count · Links Metal Weight · Total Bracelet Weight (incl. clasp) · Finished Length

**Assumptions and limits:** Requires measured/CAD single-link pitch (${fmt(linkPitchMm, 2)} mm) and weight (${fmt(weightPerLinkG, 3)} g). Articulation overlap reduces effective pitch below outer link length — measure effective center-to-center pitch.

**Source cited by app:** Mechanical Link Pitch Geometry

**Validation conditions**

- `if (lengthMm <= claspMm || linkPitchMm <= 0.5 || weightPerLinkG <= 0 || claspWeightG < 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="br-resize"></a>
### Bracelet Resizing Calculator

`br_resize` · Geometric Formula

**Relationship:** ΔLinks = round((L_target − L_current) / Pitch); ΔWeight = ΔLinks × W_link

**Inputs and units:** Current Length (mm) · Target Length (mm) · Link Pitch (mm) · Weight/Link (g)

**Outputs:** Requested Length Change · Whole Links to Add / Remove · Achieved New Length · Estimated Metal Weight Delta

**Assumptions and limits:** Discrete link pitch = ${fmt(linkPitchMm, 2)} mm. Non-modular or tapered designs cannot be adjusted symmetrically by arbitrary link counts.

**Source cited by app:** Bench Jewelry Repair & Resizing

**Validation conditions**

- `if (currentLenMm <= 0 || targetLenMm <= 0 || linkPitchMm <= 0.5 || weightPerLinkG < 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="br-beaded"></a>
### Beaded Bracelet Calculator

`br_beaded` · Reuses PearlEngine Strand Core

**Relationship:** Delegated to PearlEngine.calculateStrand (exact spherical volume & spacing)

**Inputs and units:** Length (mm) · Bead Ø (mm) · Knot/Spacer (mm) · Clasp (mm) · Bead Material SG

**Outputs:** Bead Count · Finished Length · Knot / Spacer Total · Estimated Bead Weight

**Assumptions and limits:** Spherical beads at SG ${fmt(sg, 2)}; drill-hole weight reduction (~1–4%) neglected. Large-diameter beads (≥10 mm) require extra outer-path length compared to wrist circumference.

**Source cited by app:** MineralAtlas PearlEngine · Shared Strand Engine

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="nk-length-ref"></a>
### Necklace Length Reference & Converter

`nk_length_ref` · Exact Conversion + Standards

**Relationship:** 1 in = 25.4 mm = 2.54 cm (classifications synced with PearlEngine)

**Inputs and units:** Necklace Length (selected unit) · in, cm, mm

**Outputs:** Standard Classification · Inches · Centimeters · Millimeters · Reference Scale

**Assumptions and limits:** Standard adult necklace drape categories. Visual drop on the neck varies with individual neck circumference and pendant weight.

**Source cited by app:** GIA / CIBJO Necklace Length Standards

**Validation conditions**

- `if (value <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="nk-chain-weight"></a>
### Chain Weight Estimator

`nk_chain_weight` · Empirical / Solid-Hollow Ratio

**Relationship:** W = Length_cm × RefGramsPerCm × (ρ_target / ρ_ref) × HollowFactor

**Inputs and units:** Length (cm) · Ref. g/cm · Ref. Alloy ρ · Target Alloy ρ · Solid/Hollow Ratio (1.0=Solid, 0.45=Hollow)

**Outputs:** Estimated Chain Weight · Adjusted Linear Density · Construction Factor · Chain Length

**Assumptions and limits:** Requires known/measured reference weight-per-cm for the specific chain weave (Cable, Curb, Cuban, Rope, Byzantine, etc.). Because chain weave packing varies wildly across manufacturers, MineralAtlas never fabricates universal weight-per-mm tables; always weigh a known sample length when quoting.

**Source cited by app:** Empirical Chain Scaling · Zero Fabricated Weave Factors

**Validation conditions**

- `if (lengthCm <= 0 || refWeightPerCmG <= 0 || refDensity <= 0 || targetDensity <= 0 || hollowFillRatio !in 0.1..1.0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="nk-chain-len-wt"></a>
### Chain Length & Weight Calculator

`nk_chain_len_wt` · Exact Proportional (Forward/Reverse)

**Relationship:** W_target = (W_known / L_known) × L_target / L_target = W_target / (W_known / L_known)

**Inputs and units:** Known Length (cm) · Known Weight (g) · Forward: Length → Weight · Reverse: Weight → Length · Target Length (cm) · Target Weight (g)

**Outputs:** Unit Linear Weight

**Assumptions and limits:** Uniform chain gauge and clasp weight negligible or excluded from known sample. For heavy clasps on short chains, subtract clasp weight before scaling.

**Source cited by app:** Exact Proportional Scaling

**Validation conditions**

- `if (knownLengthCm <= 0 || knownWeightG <= 0 || targetInput <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="nk-diamond-riviere"></a>
### Diamond Necklace / Rivière Calculator

`nk_diamond_riviere` · Geometric Estimate

**Relationship:** Graduated series via PearlEngine; Round diamond ct ≈ 0.0061 × d² × (0.61·d)

**Inputs and units:** Length (mm) · Clasp (mm) · Center Ø (mm) · End Ø (mm) · Link Gap per Stone (mm) · Graduated Rivière · Uniform Line

**Outputs:** Layout · Estimated Diamond Count · Estimated Total Carat Weight · Center Stone Est. Carat · Finished Length

**Assumptions and limits:** Round brilliant ideal-depth (~61%) diamonds; ${fmt(linkGapMm, 2)} mm link pitch clearance. Carat totals are geometric estimates; actual parcel weights vary by cut depth and girdle thickness.

**Source cited by app:** GIA Round Brilliant Weight Formula · PearlEngine Graduated Series

**Validation conditions**

- `if (lengthMm <= claspMm || centerDiamMm <= 1.0 || endDiamMm <= 0.8 || endDiamMm > centerDiamMm || linkGapMm < 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="nk-graduated-layout"></a>
### Graduated Gemstone Layout Calculator

`nk_graduated_layout` · Reuses PearlEngine Graduated Series

**Relationship:** d_i = d_end + (d_center − d_end)×(1 − |i − mid|/mid); Weight via WeightEstimator round geometry

**Inputs and units:** Stone Count · Center Ø (mm) · End Ø (mm) · Gap (mm) · Gemstone SG

**Outputs:** Stone Count · Size Progression · Total Linear Span (incl. gaps) · Estimated Faceted Round TCW

**Assumptions and limits:** Symmetric linear graduation across $count round gemstones at SG ${fmt(sg, 2)}. Fancy shapes (ovals, pears, cushions) require individual calibrated weights.

**Source cited by app:** MineralAtlas PearlEngine + WeightEstimator

**Validation conditions**

- `if (count !in 3..300 || centerMm <= 0.5 || endMm <= 0.5 || endMm > centerMm || gapMm < 0 || sg <= 0.5) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="nk-bead-strand"></a>
### Bead Strand Calculator

`nk_bead_strand` · Reuses PearlEngine Strand Core

**Relationship:** Delegated directly to PearlEngine.calculateStrand

**Inputs and units:** Length (mm) · Center Ø (mm) · End Ø (mm) · Knot (mm) · Clasp (mm) · Material SG · Graduated Strand · Uniform Strand

**Outputs:** Bead Count · Finished Length · Knot / Spacer Allowance · Estimated Weight

**Assumptions and limits:** Assumes spherical beads; oval/rondelle beads require axial drill-length entry.

**Source cited by app:** MineralAtlas PearlEngine · CIBJO

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="nk-multi-strand"></a>
### Multi-Strand Necklace Calculator

`nk_multi_strand` · Reuses PearlEngine Strand Core

**Relationship:** Delegated directly to PearlEngine.calculateStrand (nested outer drape plus the selected spacing increment per strand)

**Inputs and units:** Inner Strand (mm) · Strands (2–6) · Outer Step (mm) · Bead Ø (mm) · Knot (mm) · Clasp (mm) · Material SG

**Outputs:** Inner Strand Length · Outer Strand Length · Total Beads Across $strandCount Strands · Estimated Total Bead Weight

**Assumptions and limits:** Torsade/twisted multi-strand necklaces require additional ~10–15% length for twist take-up.

**Source cited by app:** MineralAtlas PearlEngine

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="nk-resize"></a>
### Necklace Resizing Calculator

`nk_resize` · Exact Proportional / Pitch

**Relationship:** ΔUnits = round((L_target − L_current) / Pitch); ΔWeight ≈ W_current × (ΔL / L_current)

**Inputs and units:** Current Length (mm) · Target Length (mm) · Current Weight (g) · Unit Pitch (mm)

**Outputs:** Length Delta · Estimated Link / Bead Delta · Estimated Weight Change · New Style Category

**Assumptions and limits:** Uniform chain/strand construction along adjusted section. Graduated necklaces must be lengthened/shortened symmetrically near the clasp ends.

**Source cited by app:** Bench Jewelry Resizing Practice

**Validation conditions**

- `if (currentLenMm <= 0 || targetLenMm <= 0 || currentWeightG < 0 || unitPitchMm <= 0.2) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="er-diamond-stud"></a>
### Diamond Stud Calculator

`er_diamond_stud` · Exact + Geometric Estimate

**Relationship:** PairTCW = 2 × SingleCt; d ≈ (SingleCt / 0.00372)^(1/3) mm

**Inputs and units:** Input = Pair TCW · Input = Single Stud Carat · Pair Total Carat Weight (ct) · Single Stud Weight (ct)

**Outputs:** Pair Total Carat Weight (TCW) · Single Stud Carat Weight · Approx. Round Brilliant Diameter · Approx. 4-Prong Setting Outer Width

**Assumptions and limits:** Round brilliant cut at ~61% total depth. Deep-cut diamonds face up smaller and shallow cuts face up larger than the nominal diameter.

**Source cited by app:** GIA Round Brilliant Geometry

**Validation conditions**

- `if (inputCarats <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="er-hoop-weight"></a>
### Hoop Earring Weight Calculator

`er_hoop_weight` · Geometric Estimate

**Relationship:** V_one = (Arc°/360) × 2π²R(r_out² − r_in²); Pair = 2 × V_one × ρ / 1000

**Inputs and units:** Outer Ø (mm) · Tube Ø (mm) · Wall (0=Solid) · Arc (°) · Alloy Density (g/cm³)

**Outputs:** Pair Metal Weight · Single Hoop Weight · Inner Hoop Diameter · Construction · Wear Comfort Note

**Assumptions and limits:** Circular cross-section hoop over ${fmt(arcDegrees, 0)}° arc at ρ = ${fmt(density, 2)} g/cm³. Excludes post, click-top hinge, and internal solder.

**Source cited by app:** Torus / Pappus Geometric Volume

**Validation conditions**

- `if (outerDiamMm !in 6.0..120.0 || tubeDiamMm <= 0.5 || tubeDiamMm * 2.0 >= outerDiamMm || arcDegrees !in 90.0..360.0 || density <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="er-inside-out-hoop"></a>
### Inside-Out Hoop Calculator

`er_inside_out_hoop` · Geometric Estimate

**Relationship:** OuterCount = floor(0.5·π·OD / Pitch); InnerCount = floor(0.5·π·ID / Pitch); Pair = 2×(Outer+Inner)

**Inputs and units:** Outer Ø (mm) · Hoop Depth (mm) · Stone Ø (mm) · Gap (mm) · Carat per Stone (ct)

**Outputs:** Outer Front Half (per earring) · Inner Back Half (per earring) · Total Stones per Pair · Estimated Pair TCW

**Assumptions and limits:** 180° outer-front and 180° inner-back stone setting at ${fmt(pitch, 2)} mm stone pitch. Hinge and latch zones typically consume 1–2 stone positions near top/bottom.

**Source cited by app:** Circular Arc Packing Geometry

**Validation conditions**

- `if (outerDiamMm !in 10.0..100.0 || hoopThickMm <= 1.0 || stoneDiamMm <= 0.5 || gapMm < 0 || caratPerStone <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="er-pair-calc"></a>
### Earring Pair Calculator

`er_pair_calc` · Exact Mathematical

**Relationship:** PairGross = 2 × (SingleMetal_g + SingleGem_ct × 0.2)

**Inputs and units:** Single Earring Metal Weight (g) · Single Earring Gem Weight (ct)

**Outputs:** Pair Gross Weight · Pair Net Metal Weight · Pair Total Gem Weight · Ear Comfort Guidance

**Assumptions and limits:** Matched left and right earrings. Include earring backs/butterfly nuts if weighing complete retail assembly.

**Source cited by app:** Exact Mass Balance

**Validation conditions**

- `if (singleMetalG < 0 || singleGemCt < 0 || (singleMetalG == 0.0 && singleGemCt == 0.0)) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="er-matching-assist"></a>
### Earring Matching Assistant

`er_matching_assist` · User-Tolerance Comparison (Zero Universal Score)

**Relationship:** Compares |L1−L2|, |W1−W2|, |D1−D2| vs. ±Tol_mm and |ct1−ct2|/avg vs. ±Tol_%

**Inputs and units:** L1 · W1 · D1 · ct1 · L2 · W2 · D2 · ct2

**Outputs:** Length Δ · Width Δ · Depth Δ · Weight Δ · Pair Combined Weight

**Assumptions and limits:** Evaluated strictly against user-defined tolerances (±${fmt(dimTolMm, 2)} mm face-up, ±${fmt(ctTolPct, 1)}% weight). Color, clarity, brilliance, fluorescence, and cut appearance must always be matched visually side-by-side under controlled lighting. No artificial numeric matching score is invented.

**Source cited by app:** Gemological Pair-Matching Tolerance Practice

**Validation conditions**

- `if (l1 <= 0 || w1 <= 0 || l2 <= 0 || w2 <= 0 || dimTolMm <= 0 || ctTolPct <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="rg-band-weight"></a>
### Ring Band Weight Calculator

`rg_band_weight` · Geometric Estimate (Pappus)

**Relationship:** V = k_profile × W × T × π × (ID + T); Weight = (V / 1000) × ρ

**Inputs and units:** Inner Ø (mm) · Width (mm) · Thickness (mm) · Density (g/cm³) · Comfort-Fit / Court, Half-Round / D-Shape, Flat, Knife-Edge

**Outputs:** Estimated Band Weight · Inner Circumference · Cross-Section Area ($profile) · Estimated Metal Volume

**Assumptions and limits:** Uniform un-tapered shank (${fmt(widthMm, 1)} mm wide × ${fmt(thicknessMm, 1)} mm thick) at ρ = ${fmt(density, 2)} g/cm³. Excludes head/gallery, hollowed under-galleries, stone cutouts, and heavy shank taper.

**Source cited by app:** Pappus Theorem · ISO 8653 Ring Sizing

**Validation conditions**

- `if (innerDiamMm !in 11.0..26.0 || widthMm <= 0.5 || thicknessMm <= 0.4 || density <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="rg-resize"></a>
### Ring Resizing Calculator

`rg_resize` · Exact Circumference Delta

**Relationship:** ΔC = π × (D_new − D_old); ΔWeight ≈ ΔC × (0.85·W·T) × ρ / 1000

**Inputs and units:** Old Inner Ø (mm) · New Inner Ø (mm) · Width (mm) · Thickness (mm) · Alloy Density (g/cm³)

**Outputs:** Old → New Inner Circumference · Sizing Strip Length (Neutral Axis) · Estimated Sizing Metal Weight · Bench Caution

**Assumptions and limits:** Assumes comfort-fit/court shank cross-section (${fmt(widthMm, 1)} × ${fmt(thicknessMm, 1)} mm) at ρ = ${fmt(density, 2)} g/cm³. Full eternity bands, tension settings, and heavy enamel rings generally cannot be conventionally cut-and-solder resized.

**Source cited by app:** ISO 8653 · Bench Goldsmithing Resizing

**Validation conditions**

- `if (oldDiamMm !in 11.0..26.0 || newDiamMm !in 11.0..26.0 || widthMm <= 0 || thicknessMm <= 0 || density <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="rg-eternity"></a>
### Eternity Band Calculator

`rg_eternity` · Geometric Estimate

**Relationship:** Circ = π × (ID + 2×SettingHeight); Count = floor(Circ / (StoneDiam + Gap))

**Inputs and units:** Ring Inner Ø (mm) · Setting Height (mm) · Stone Ø (mm) · Gap (mm) · Carat per Stone (ct)

**Outputs:** Full-Circle Stone Count · Estimated Total Carat Weight · Stone-Girdle Path Circumference · Residual Circumference Spread

**Assumptions and limits:** Stones seated at radial height +${fmt(settingHeightMm, 1)} mm above inner finger diameter. Actual CAD stone count may adjust by ±1 stone to close the circle evenly without an awkward metal gap.

**Source cited by app:** Circular Setting Geometry

**Validation conditions**

- `if (innerDiamMm !in 11.0..26.0 || settingHeightMm < 0 || stoneDiamMm <= 0.5 || gapMm < 0 || caratPerStone <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="rg-half-eternity"></a>
### Half-Eternity Calculator

`rg_half_eternity` · Geometric Estimate

**Relationship:** Arc = (Coverage°/360) × π × (ID + 2×H); Count = floor(Arc / (d + Gap))

**Inputs and units:** Ring Inner Ø (mm) · Coverage (°) · Stone Ø (mm) · Gap (mm) · Height (mm) · Carat/Stone (ct)

**Outputs:** Stone Count · Estimated Total Carat Weight · Set Arc Length · Plain Sizing-Bar Arc Remaining

**Assumptions and limits:** Coverage = ${fmt(coverageDeg, 0)}° (180° = Half-Eternity, 270° = Three-Quarter Eternity). Keep at least 90°–120° plain metal at bottom shank to preserve resizing ability.

**Source cited by app:** Circular Arc Setting Geometry

**Validation conditions**

- `if (innerDiamMm !in 11.0..26.0 || coverageDeg !in 60.0..300.0 || stoneDiamMm <= 0.5 || gapMm < 0 || caratPerStone <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="rg-halo"></a>
### Halo Stone Calculator

`rg_halo` · Geometric Estimate

**Relationship:** Count = floor(HaloCenterlinePerimeter / (MeleeDiam + Gap))

**Inputs and units:** Center L (mm) · Center W (mm) · Airline (mm) · Melee Ø (mm) · Melee Gap (mm) · Melee ct · Round, Oval, Emerald / Cushion, Princess

**Outputs:** Estimated Halo Melee Count · Estimated Halo TCW · Melee Centerline Perimeter · Center Stone + Airline

**Assumptions and limits:** Single-row uniform halo around $centerShape center. Sharp corners on princess/marquise/pear halos require custom corner stone sizing.

**Source cited by app:** CAD Halo Perimeter Geometry

**Validation conditions**

- `if (centerLengthMm <= 2.0 || centerWidthMm <= 2.0 || airlineGapMm < 0 || meleeDiamMm <= 0.5 || meleeGapMm < 0 || meleeCarat <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="rg-pave"></a>
### Pavé Stone Calculator

`rg_pave` · Geometric Packing Estimate

**Relationship:** Honeycomb packing: RowSpacing = (d + Gap) × √3/2

**Inputs and units:** Zone L (mm) · Zone W (mm) · Melee Ø (mm) · Bead Gap (mm) · Melee Carat (ct)

**Outputs:** Estimated Stone Count · Estimated Pavé TCW · Pavé Zone Area · Center-to-Center Pitch

**Assumptions and limits:** Flat or gently curved pavé field with ${fmt(beadGapMm, 2)} mm shared-bead wall clearance. Double-curved bombé surfaces, borders, and tapered galleries reduce effective packable count by 10–25%.

**Source cited by app:** Hexagonal Circle Packing Geometry

**Validation conditions**

- `if (lengthMm <= 1.0 || widthMm <= 1.0 || meleeDiamMm <= 0.5 || beadGapMm < 0 || meleeCarat <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="rg-channel"></a>
### Channel Setting Calculator

`rg_channel` · Geometric Estimate

**Relationship:** Count = floor(ChannelLength / (StoneLength + Clearance))

**Inputs and units:** Channel L (mm) · Stone L (mm) · Clearance (mm) · Carat/Stone (ct)

**Outputs:** Stone Count · Estimated TCW · Occupied Channel Length · Residual End Gap

**Assumptions and limits:** Uniform princess/baguette/round stones (${fmt(stoneLengthMm, 2)} mm) with ${fmt(clearanceMm, 2)} mm inter-stone clearance. Curved ring channels have slightly different inner-girdle vs. table spacing; never let diamond girdles touch hard under pressure.

**Source cited by app:** Bench Stone-Setting Channel Geometry

**Validation conditions**

- `if (channelLengthMm <= 1.0 || stoneLengthMm <= 0.5 || clearanceMm < 0 || caratPerStone <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="rg-bezel"></a>
### Bezel Metal Calculator

`rg_bezel` · Exact Neutral-Axis Strip Formula

**Relationship:** StripLength = StonePerimeter + π × Thickness; Weight = L × H × T × ρ / 1000

**Inputs and units:** Stone L/Ø (mm) · Stone W (mm) · Bezel Height (mm) · Strip Thick (mm) · Alloy Density (g/cm³) · Oval / Fancy · Round Stone

**Outputs:** Stone Girdle Perimeter · Required Blank Strip Length · Strip Dimensions · Estimated Bezel Strip Weight

**Assumptions and limits:** Neutral bending axis at mid-thickness; density = ${fmt(density, 2)} g/cm³. Add ~0.5–1.0 mm extra for filing/fitting seam and stone-girdle tolerance if hand-fitting cabochons.

**Source cited by app:** McCreight — The Complete Metalsmith · Neutral Axis Bending

**Validation conditions**

- `if (stoneLengthMm <= 1.0 || stoneWidthMm <= 1.0 || bezelHeightMm <= 0.5 || stripThickMm <= 0.1 || density <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="mf-wire-weight"></a>
### Wire Weight Calculator

`mf_wire_weight` · Exact Geometric Formula

**Relationship:** W = Area × Length × ρ / 1000

**Inputs and units:** Dim A / Ø (mm) · Dim B (mm) · Length (mm) · Density (g/cm³) · Round, Square, Rectangular, Half-Round, Oval

**Outputs:** Wire Weight · Cross-Section Area ($profile) · Length · Metal Volume

**Assumptions and limits:** Uniform solid $profile wire at ρ = ${fmt(density, 2)} g/cm³. Drawn wire tolerances typically ±0.02 mm.

**Source cited by app:** Exact Solid Geometry · Handy & Harman (1914)

**Validation conditions**

- `if (dimAMm <= 0 || lengthMm <= 0 || density <= 0) return null`
- `if (b <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="mf-wire-gauge"></a>
### Wire Gauge Converter

`mf_wire_gauge` · Exact ASTM B258 / BSI SWG

**Relationship:** AWG: d = 0.127 × 92^((36 − n) / 39) mm; SWG: BSI table

**Inputs and units:** Wire Dimension (selected unit) · AWG, SWG, mm, in

**Outputs:** Millimeters · Inches · Nearest American Wire Gauge (AWG / B&S) · Nearest British Standard Wire Gauge (SWG) · Round Cross-Section Area

**Assumptions and limits:** Input mode: $inputMode. Jewelry sheet/wire suppliers in North America use B&S/AWG; UK workshops historically use SWG.

**Source cited by app:** ASTM B258 · British Standard Wire Gauge

**Validation conditions**

- `if (inputValue < 0) return null`
- `if (inputValue <= 0) return null`
- `if (inputValue <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="mf-sheet-weight"></a>
### Sheet Metal Weight Calculator

`mf_sheet_weight` · Exact Geometric Formula

**Relationship:** W = L × W × T × ρ / 1000

**Inputs and units:** Length (mm) · Width (mm) · Thick (mm) · Density (g/cm³)

**Outputs:** Sheet Weight · Area (one side) · Volume

**Assumptions and limits:** Uniform flat rolled sheet at ρ = ${fmt(density, 2)} g/cm³. Rolled sheet thickness tolerances are typically ±0.01–0.03 mm.

**Source cited by app:** Exact Rectangular Volume

**Validation conditions**

- `if (lengthMm <= 0 || widthMm <= 0 || thickMm <= 0 || density <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="mf-tube-weight"></a>
### Metal Tube Weight Calculator

`mf_tube_weight` · Exact Geometric Formula

**Relationship:** W = (π/4) × (OD² − (OD − 2·t)²) × L × ρ / 1000

**Inputs and units:** Outer Ø (mm) · Wall (mm) · Length (mm) · Density (g/cm³)

**Outputs:** Tube Weight · Inner Diameter (ID) · Annular Wall Area · Metal Volume

**Assumptions and limits:** Seamless uniform cylindrical tubing at ρ = ${fmt(density, 2)} g/cm³. Seamless vs. seamed hinge tubing tolerances vary slightly.

**Source cited by app:** Hollow Cylinder Geometry

**Validation conditions**

- `if (outerDiamMm <= 0 || wallThickMm <= 0 || wallThickMm * 2.0 >= outerDiamMm || lengthMm <= 0 || density <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="mf-wax-to-metal"></a>
### Wax-to-Metal Calculator

`mf_wax_to_metal` · Exact Density Ratio + Button

**Relationship:** TotalCharge = Wax_g × (ρ_metal / ρ_wax) + Button_g

**Inputs and units:** Wax/Resin (g) · Wax ρ · Metal ρ · Button (g)

**Outputs:** Casting + Sprue Metal Needed · Casting Button Reserve (user-defined) · Total Crucible Metal Charge · Wax / Resin Volume

**Assumptions and limits:** Editable wax/castable-resin density = ${fmt(waxDensity, 2)} g/cm³ (carving wax ~0.95–0.98; 3D castable resin ~1.05–1.18). Weigh sprued wax tree together or add sprue weight separately; button size depends on flask/centrifugal vs. vacuum casting setup.

**Source cited by app:** Handbook of Investment Casting · PGI Casting Tech

**Validation conditions**

- `if (waxGrams <= 0 || waxDensity !in 0.7..1.4 || metalDensity <= 0 || buttonGrams < 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="mf-casting-shrink"></a>
### Casting Shrinkage Calculator

`mf_casting_shrink` · User-Defined Linear Scaling

**Relationship:** D_master = D_finished / (1 − s); Volumetric = 1 − (1 − s)³

**Inputs and units:** Target Finished Dimension (mm) · Shop Measured Linear Shrinkage (%)

**Outputs:** Target Finished Dimension · Required Pre-Shrinkage CAD / Master · Applied Linear Shrinkage (user-defined) · Equivalent Volumetric Shrinkage

**Assumptions and limits:** Isotropic linear shrinkage using user's measured shop factor (${fmt(userLinearShrinkPct, 2)}%). No universal casting shrinkage exists — wax injection, rubber mold, 3D resin curing, investment expansion, and alloy solidification vary by workshop. Calibrate with test bars.

**Source cited by app:** Investment Casting Process Engineering

**Validation conditions**

- `if (finishedDimMm <= 0 || userLinearShrinkPct !in 0.0..15.0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="mf-casting-yield"></a>
### Casting Yield Calculator

`mf_casting_yield` · Exact Mass Balance

**Relationship:** Yield% = Castings / TotalCharge × 100; Loss = TotalCharge − Castings − RecoverableSprue

**Inputs and units:** Total Crucible Metal Charge (g) · Finished Castings Weight (g) · Recoverable Sprue + Button (g)

**Outputs:** Finished Castings Yield · Recoverable Sprues & Button · Process / Polishing / Grinding Loss

**Assumptions and limits:** Based on actual measured crucible charge, finished pieces, and weighed sprues/button. Bench filings and polishing sweeps are partially recoverable via periodic refining.

**Source cited by app:** Jewelry Manufacturing Mass Balance

**Validation conditions**

- `if (totalChargeG <= 0 || finishedCastingsG < 0 || sprueButtonG < 0 || finishedCastingsG + sprueButtonG > totalChargeG + 1e-6) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="mf-metal-volume"></a>
### Metal Volume Calculator

`mf_metal_volume` · Exact Physical Relation

**Relationship:** V_cm3 = Mass_g / ρ; Mass_g = V_cm3 × ρ

**Inputs and units:** Alloy Density (g/cm³) · Mass (g) → Volume (cm³) · Volume (cm³) → Mass (g) · Metal Mass (g) · Metal Volume (cm³)

**Outputs:** Metal Mass · Volume (cm³ / mL) · Volume (mm³ — CAD output) · Density Used

**Assumptions and limits:** Solid non-porous metal at ρ = ${fmt(density, 2)} g/cm³. CAD mm³ volumes assume finished geometry prior to hand-polishing loss (~2–5%).

**Source cited by app:** Exact Density Relation

**Validation conditions**

- `if (inputValue <= 0 || density <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="mf-jump-ring"></a>
### Jump Ring Calculator

`mf_jump_ring` · Exact Mandrel & Aspect Ratio

**Relationship:** AR = ID / d; WirePerRing = π × (ID + d); Weight = N × WirePerRing × (πd²/4) × ρ / 1000

**Inputs and units:** Mandrel ID (mm) · Wire Ø (mm) · Ring Count · Density (g/cm³)

**Outputs:** Aspect Ratio (AR = ID / Wire Ø) · Outer Ring Diameter (OD) · Wire per Single Ring (Neutral Axis) · Total Wire Needed ($ringCount rings) · Estimated Metal Weight

**Assumptions and limits:** Zero saw-kerf loss and zero springback; real wire coils spring open slightly (~3–8% depending on temper). Add ~5–10% extra wire length for coil end waste and saw-blade kerf.

**Source cited by app:** McCreight — The Complete Metalsmith · Chainmaille AR Standard

**Validation conditions**

- `if (mandrelIdMm <= 0.5 || wireDiamMm <= 0.2 || ringCount !in 1..100_000 || density <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="mf-material-cost"></a>
### Material Cost Calculator

`mf_material_cost` · Commercial Costing

**Relationship:** Cost = Metal×(1+Loss%) + Gems + Findings + (Hours×Rate) + Overhead

**Inputs and units:** Metal (g) · Price/g · Loss % · Gems Cost · Findings · Labor hrs · Rate/hr · Overhead · Currency selection

**Outputs:** Precious Metal · Gemstones & Melee · Findings / Chain / Setting Parts · Bench labor (hours × hourly rate) · Overhead / Assay / Packaging · Total Landed Cost

**Assumptions and limits:** User-entered shop loss factor (${fmt(lossPct, 1)}%) and rates. Tracks direct production cost; use Jewelry Pricing Calculator for wholesale/retail margin vs. markup.

**Source cited by app:** Standard Jewelry Workshop Costing

**Validation conditions**

- `if (metalGrams < 0 || metalPricePerG < 0 || lossPct !in 0.0..50.0 || gemCost < 0 || findingsCost < 0 || laborHours < 0 || laborRate < 0 || overhead < 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="mf-jewelry-pricing"></a>
### Jewelry Pricing Calculator

`mf_jewelry_pricing` · Exact Markup vs. Gross Margin

**Relationship:** Markup% = (Price − Cost)/Cost × 100; GrossMargin% = (Price − Cost)/Price × 100

**Inputs and units:** Total Unit Landed Cost · Wholesale Mult. · Retail Mult. · Currency selection

**Outputs:** Wholesale Price · Retail Price · Direct-to-Consumer vs. Cost · Key Distinction

**Assumptions and limits:** Cost = $currency ${fmt(unitCost, 2)}; Wholesale ×${fmt(wholesaleMultiplier, 2)}; Retail ×${fmt(retailMultiplier, 2)}. Excludes VAT/sales taxes, payment processing fees, and discounting.

**Source cited by app:** Standard Retail & Wholesale Accounting Definitions

**Validation conditions**

- `if (unitCost <= 0 || wholesaleMultiplier < 1.0 || retailMultiplier < 1.0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pl-thickness-conv"></a>
### Coating Thickness Converter

`pl_thickness_conv` · Exact Unit Conversion

**Relationship:** 1 µm = 1,000 nm = 0.001 mm = 39.3700787 µin

**Inputs and units:** Coating Thickness (selected unit) · µm, nm, mm, µin

**Outputs:** Microns (µm) · Nanometers (nm) · Millimeters (mm) · Microinches (µin / millionths of an inch) · Regulatory Context (US FTC)

**Assumptions and limits:** Exact SI / international inch definition (1 in = 25.4 mm). Minimum legal plating thicknesses vary by country (e.g., France Plaqué Or ≥3 µm for jewelry / ≥5 µm for watches).

**Source cited by app:** US FTC 16 CFR Part 23 · ISO 27874

**Validation conditions**

- `if (value <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pl-metal-qty"></a>
### Plating Metal Quantity Estimator

`pl_metal_qty` · Exact Geometric Film Mass

**Relationship:** Mass_g = Area_cm² × (Thickness_µm × 10⁻⁴ cm/µm) × ρ

**Inputs and units:** Surface Area (cm²) · Target Coating Thickness (µm) · Plating Metal Density (g/cm³)

**Outputs:** Theoretical Deposited Metal Mass · Deposited Film Volume · Coverage Rate

**Assumptions and limits:** Uniform pore-free deposit of ${fmt(thicknessUm, 2)} µm over ${fmt(areaCm2, 2)} cm² at ρ = ${fmt(density, 2)} g/cm³. Actual industrial consumption is higher due to edge-buildup (high current density corners), rack plating, and bath drag-out.

**Source cited by app:** Uniform Film Geometry · Electroplating Fundamentals

**Validation conditions**

- `if (areaCm2 <= 0 || thicknessUm <= 0 || density <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pl-surface-area"></a>
### Surface Area Estimator

`pl_surface_area` · Geometric Estimate

**Relationship:** Geometric surface area × user complexity factor (1 dm² = 100 cm² = 10,000 mm²)

**Inputs and units:** Dim 1 (mm) · Dim 2 (mm) · Dim 3 (mm) · Complexity × · Ring Band (ID, W, T

**Outputs:** Estimated Surface Area (cm²) · Electroplating Area (dm²) · Surface Area (mm²) · Applied Complexity Factor

**Assumptions and limits:** Shape: $shape with user-defined filigree/setting complexity factor ×${fmt(complexityFactor, 2)}. Intricate pavé galleries, chains, and openwork filigree have significantly larger true surface areas than smooth geometric solids.

**Source cited by app:** Surface Geometry for Electroplating

**Validation conditions**

- `if (dimA <= 0 || complexityFactor !in 0.5..3.0) return null`
- `if (dimB <= 0 || dimC <= 0) return null`
- `if (dimB <= 0 || dimC < 0) return null`
- `if (dimB <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pl-material-cost"></a>
### Theoretical Plating Material Cost Calculator

`pl_material_cost` · Theoretical Material Cost Only

**Relationship:** Cost = Area_cm² × Thickness_µm × 10⁻⁴ × ρ × (1 + DragOut%) × PricePerGram

**Inputs and units:** Area (cm²) · Thickness (µm) · Metal ρ · Metal Cost / g · Drag-Out / Rack Allowance (%) · Currency selection

**Outputs:** Theoretical Deposited Mass · Allowance for Drag-Out / Rack · Theoretical Metal Cost

**Assumptions and limits:** Uses user metal salt/bullion cost ($currency ${fmt(metalPricePerG, 2)}/g) and drag-out loss (${fmt(dragoutPct, 0)}%). Excludes bath replenishment chemistry, electricity, surface prep, ultrasonic cleaning, waste treatment, and bench labor. Commercial rhodium salts cost substantially more per gram of Rh than spot metal.

**Source cited by app:** Electroplating Material Accounting

**Validation conditions**

- `if (areaCm2 <= 0 || thicknessUm <= 0 || density <= 0 || metalPricePerG < 0 || dragoutPct !in 0.0..100.0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pl-current-density"></a>
### Electroplating Current Density Calculator

`pl_current_density` · Exact Electrical Formula

**Relationship:** J (A/dm²) = I (A) / Area (dm²); 1 dm² = 100 cm²; 1 A/dm² = 9.2903 ASF

**Inputs and units:** Immersed Surface Area (cm²) · Current (A) → Density (A/dm²) · Target Density (A/dm²) → Amps · DC Current (Amps) · Target Current Density (A/dm²)

**Outputs:** Current Density (A/dm²) · Current Density (A/ft² · ASF) · Total DC Current (I) · Immersed Cathode Area

**Assumptions and limits:** Uniform current distribution across immersed piece. Always follow the specific commercial plating solution manufacturer's datasheet for safe voltage/current density range. MineralAtlas does not supply chemical bath recipes.

**Source cited by app:** Electrochemical Engineering Standard

**Validation conditions**

- `if (areaCm2 <= 0 || currentOrJ <= 0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)

<a id="pl-deposition-time"></a>
### Theoretical Electroplating Deposition Time Calculator

`pl_deposition_time` · Faraday's Law of Electrolysis

**Relationship:** t = (m × n × F) / (M × I × η); F = 96,485.33212 C/mol

**Inputs and units:** Area (cm²) · Thick (µm) · ρ (g/cm³) · Molar Mass · Valence n · DC Current (A) · Efficiency η (%)

**Outputs:** Theoretical Deposition Time · Target Deposited Metal Mass · Electrochemical Equivalent (ECE) · Cathode Current Efficiency (η)

**Assumptions and limits:** Uniform current density, constant cathode efficiency (${fmt(efficiencyPct, 1)}%), valence n=$valence. THEORETICAL CALCULATION ONLY — actual industrial plating time depends on bath temperature, agitation, metal concentration, throwing power, and piece geometry. Follow manufacturer datasheets; zero hazardous bath recipes are provided.

**Source cited by app:** Faraday's Law · NIST CODATA F = 96,485.33212 C/mol · IUPAC

**Validation conditions**

- `if (areaCm2 <= 0 || thicknessUm <= 0 || density <= 0 || molarMass <= 0 || valence !in 1..6 || currentA <= 0 || efficiencyPct !in 1.0..100.0) return null`

[Calculator implementation](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/app/src/main/java/com/roshanravan/mineralatlas/PreciousMetalsEngine.kt)


## Gemological, optical and workbench relationships

These independent examples use fictional inputs. See the individual feature and runtime records for displayed values.

| Tool | Relationship and inputs | Independent example | Interpretation and limits |
| --- | --- | --- | --- |
| Mounted gemstone weight | Estimate ct as L × W × D × SG × k using dimensions in mm and a shape coefficient. Carmona oval k = 0.00210. | Oval sapphire 8 × 6 × 3.8 mm, SG 4.00 gives 1.53216 ct. | Empirical. Mounted depth and profile corrections are uncertain. Carmona, *Gems & Gemology*. |
| Reverse depth | D = target ct ÷ (L × W × SG × k) for the multiplicative model. | For the preceding oval, 1.53216 ct and fixed 8 × 6 mm give 3.8 mm. | Overall dimensions require additional proportions. Use model-specific diamond equations. |
| Diamond average diameter weight | Average diameter squared × depth × coefficient, with dimensions in mm. The round formula uses 0.0061, oval appraisal uses 0.0062. | At 6.5 mm average diameter and 4.0 mm depth, the round model yields 1.0309 ct. | Empirical. Models incorporate diamond density and their corrections separately. |
| Cabochon estimate | L × W × D × SG × k. Published oval cabochon k = 0.00270 for that model. | Quartz 10 × 8 × 4 mm at SG 2.65 gives 2.2896 ct. | Inspect profile assumptions and verified alternative methods before choosing a coefficient. |
| Hydrostatic SG | Air reading ÷ (air − immersed), with water density correction when selected. | 5.00 g air and 3.75 g immersed gives 4.00 uncorrected. At 20 °C and water density 0.9982, the numerical corrected result is 3.9928. | Proper suspension and bubble removal are critical. |
| Birefringence | Difference between measured high and low propagation indices. | 1.770 − 1.762 = 0.008. | Dimensionless. Orientation affects measured values. |
| Critical angle | arcsin(n₂/n₁) for n₁ > n₂, measured from the normal. | Diamond RI 2.417 to air RI 1 yields about 24.44°. | Idealized boundary. |
| Normal-incidence reflectance | ((n₁ − n₂)/(n₁ + n₂))². | Air to n = 1.50 gives 4%. | Single ideal interface. |
| Brewster angle | arctan(n₂/n₁) from the normal for an ideal dielectric interface. | Air to n = 1.50 gives about 56.31°. | Relevant to polarization. |

**Video 17 and Build 59 direction clarification.** Critical angle and Brewster angle depend on propagation direction. For diamond (RI 2.417) and air (RI 1.000), the critical angle for diamond-to-air is 24.44°, and normal-incidence reflectance is 17.20% in either direction. Brewster incidence is 67.52° from air into diamond and 22.48° from diamond into air. The Build 59 optical surface implementation calculates the air-to-stone Brewster value while the critical-angle input labels describe stone-to-air incidence. The historical English captions explicitly explain both directions correctly. When using the calculator, apply the Brewster result only to the stated air-to-stone direction (or the lower-index-to-higher-index direction for another medium). This is a documentation clarification from source review; current device rendering was not independently checked.

The remaining Video 17 examples recompute to birefringence 0.008, quartz-to-air critical angle 40.37°, 532 nm excitation / 550 nm scattering Raman shift +615.17 cm⁻¹, and 550 nm absolute wavenumber 18,181.82 cm⁻¹, photon energy 2.2543 eV, frequency 545.077 THz. These assume vacuum wavelengths for the conversions, and ideal transparent isotropic media for the interface example. See [OpenStax polarization](https://openstax.org/books/university-physics-volume-3/pages/1-7-polarization), [OpenStax critical-angle equations](https://openstax.org/books/physics/pages/16-key-equations), [HORIBA Raman effect](https://www.horiba.com/deu/scientific/technologies/raman-imaging-and-spectroscopy/raman-explained-faq/what-is-the-raman-effect/) and [NIST CODATA constants](https://physics.nist.gov/cuu/pdf/wallet_2022.pdf).
| Raman | Stokes wavelength nm = 10⁷ ÷ (10⁷/laser nm − shift cm⁻¹). | 532 nm, 1332 cm⁻¹ gives about 572.58 nm. | Confirm Stokes convention and valid reciprocal wavelength. |
| Spectroscopy | E (eV) = 1239.841984 ÷ λ (nm). | 500 nm gives 2.47968 eV. | Vacuum wavelength convention. |
| Pearl uniform strand | Floor of (finished length − clasp allowance) ÷ (bead diameter + spacing), in a common length unit. | 457.2 mm length, 12 mm clasp, 7.5 mm bead and 0.4 mm spacing gives 56 pearls. | Check drill holes, knot allowance and the mounting plan. |
| Unit conversion | One carat equals 0.2 grams. | 2.5 ct = 0.5 g. | Keep carat mass distinct from metal karat. |
| Ring reference | Circular circumference = π × internal diameter. | 17 mm diameter gives 53.407 mm circumference. | Use the local size reference for market labels and rounding. |
| Parcel | Pieces × individual carat estimate, summed across groups. | Ten stones averaging 0.12 ct give 1.20 ct. | A sieve size alone does not establish an actual weight. |
| Pricing | Markup = (price − cost)/cost. Gross margin = (price − cost)/price. | Cost 200 and price 300 produce 50% markup and 33⅓% gross margin. | Record what cost includes and use one currency consistently. |

[Scientific validation and citations](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/docs/SCIENTIFIC_VALIDATION_REPORT.md) · [Weight models](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/docs/WEIGHT_ESTIMATOR.md) · [Workbench methodology](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/docs/PROFESSIONAL_WORKBENCH_ARCHITECTURE.md)
