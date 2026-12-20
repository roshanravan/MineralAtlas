# Jewelry engineering calculator manual
> MineralAtlas v1.0.0-rc4 (Build 45) is a Release Candidate. Features, content, calculations and interface may change before official release.

Open **Jewelry → Professional Jeweler’s Laboratory**, choose the category, then choose the named mode. Supply values in the form units. The calculator updates its result from the inputs. Review the model before saving or copying.

[Formula reference](SCIENTIFIC_FORMULA_REFERENCE.md)

## Precious Metals

<a id="pm-value"></a>

[Captured result panel](screenshots/precious-metal-value-result.webp)

[Captured result panel](screenshots/precious-metal-value-result.webp)
### Precious Metal Value Calculator
<!-- verified-youtube-inline -->

- [Precious Metal Value Calculator](https://www.youtube.com/watch?v=2nQ_3sgrPP8)

<!-- /verified-youtube-inline -->


`pm_value` · Exact Mathematical

**Inputs and controls:** Gross Metal Weight (g) · Fineness (‰, e.g. 750 for 18K, 925 for Sterling) · Spot Price per Troy Ounce · Currency selection

**Outputs:** Fine Metal Weight · Price per Fine Gram · Price per Alloy Gram · Gross Alloy Weight

**Starting values from the form:** Gross Metal Weight (g) = 10.0 · Fineness (‰, e.g. 750 for 18K, 925 for Sterling) = 750 · Spot Price per Troy Ounce = 2650

**Worked benchmark.** 10 g, 750‰, USD 2,650/ozt → **638.99609 USD intrinsic value**. Application displays **USD 639.00** for the same inputs.

**Default result observation.** 7.500 g (0.2411 ozt) · Price per Fine Gram · USD 85.20 / g · Price per Alloy Gram (750.0‰) · USD 63.90 / g · Gross Alloy Weight · 10.000 g (6.43 dwt)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pm-value).

[Actual Standard screenshot](screenshots/jewelry-pm-value.webp)

<a id="pm-karat-fineness"></a>

[Captured result panel](screenshots/jewelry-pm-karat-fineness-result.webp)

[Captured result panel](screenshots/jewelry-pm-karat-fineness-result.webp)
### Karat & Fineness Converter
<!-- verified-youtube-inline -->

- [Karat & Fineness Converter](https://www.youtube.com/watch?v=ylodu0REijg)

<!-- /verified-youtube-inline -->


`pm_karat_fineness` · Exact Mathematical

**Inputs and controls:** Enter selected unit value · Karat, Millesimal, Percent, Zolotnik, Loth

**Outputs:** Millesimal Fineness (ISO 9202) · Gold Karat (24-part) · Weight Percentage · Historical Russian Zolotnik (96-part) · Historical German/Austrian Loth (16-part)

**Starting values from the form:** Enter selected unit value = 18

**Worked benchmark.** 18K → **750 ‰**. Application displays **USD 639.00** for the same inputs.

**Default result observation.** 18.00 K · Weight Percentage · 75.00 % · Historical Russian Zolotnik (96-part) · 72.00 zolotnik · Historical German/Austrian Loth (16-part) · 12.00 loth

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pm-karat-fineness).

[Actual Standard screenshot](screenshots/jewelry-pm-karat-fineness.webp)

<a id="pm-pure-content"></a>

[Captured result panel](screenshots/jewelry-pm-pure-content-result.webp)

[Captured result panel](screenshots/jewelry-pm-pure-content-result.webp)
### Pure Metal Content Calculator
<!-- verified-youtube-inline -->

- [Pure Metal Content Calculator](https://www.youtube.com/watch?v=Mdi9nTcOCt4)

<!-- /verified-youtube-inline -->


`pm_pure_content` · Exact Mathematical

**Inputs and controls:** Gross Alloy Weight (g) · Fineness (‰, 0.1–1000)

**Outputs:** Fine Precious Metal · Non-Precious / Alloying Base · Gross Weight

**Starting values from the form:** Gross Alloy Weight (g) = 10.0 · Fineness (‰, 0.1–1000) = 750

**Worked benchmark.** 20 g alloy at 750‰ → **15 g fine metal**. Application displays **USD 639.00** for the same inputs.

**Default result observation.** 7.50 g Fine / 2.50 g Base · Fine Precious Metal · 7.500 g (0.2411 ozt · 4.823 dwt) · Non-Precious / Alloying Base · 2.500 g (25.00%) · Gross Weight · 10.000 g

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pm-pure-content).

[Actual Standard screenshot](screenshots/jewelry-pm-pure-content.webp)

<a id="pm-alloy-prep"></a>

[Captured result panel](screenshots/jewelry-pm-alloy-prep-result.webp)

[Captured result panel](screenshots/jewelry-pm-alloy-prep-result.webp)
### Alloy Preparation Calculator
<!-- verified-youtube-inline -->

- [Alloy Preparation Calculator](https://www.youtube.com/watch?v=4dZJ6LqzxE4)

<!-- /verified-youtube-inline -->


`pm_alloy_prep` · Exact Mathematical

**Inputs and controls:** Target Total Alloy Weight (g) · Target Fineness (‰, e.g. 750) · Silver Share of Master Alloy (%)

**Outputs:** Fine Precious Metal (1000‰) · Total Master / Base Alloy · Example Split — Silver · Example Split — Copper/Other · Finished Batch Weight

**Starting values from the form:** Target Total Alloy Weight (g) = 20.0 · Target Fineness (‰, e.g. 750) = 750 · Silver Share of Master Alloy (%) = 50

**Worked benchmark.** 20 g target at 750‰ → **15 g fine metal, with 5 g base alloy**. Application result pending capture.

**Default result observation.** 5.000 g · Example Split — Silver (50% of base) · 2.500 g · Example Split — Copper/Other (50% of base) · 2.500 g · Finished Batch Weight · 20.000 g @ 750.0‰

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pm-alloy-prep).

[Actual Standard screenshot](screenshots/jewelry-pm-alloy-prep.webp)

<a id="pm-alloy-dilution"></a>

[Captured result panel](screenshots/jewelry-pm-alloy-dilution-result.webp)

[Captured result panel](screenshots/jewelry-pm-alloy-dilution-result.webp)
### Alloy Dilution Calculator
<!-- verified-youtube-inline -->

- [Alloy Dilution Calculator](https://www.youtube.com/watch?v=TFhB7KRmXAY)

<!-- /verified-youtube-inline -->


`pm_alloy_dilution` · Exact Mathematical

**Inputs and controls:** Current Metal Weight (g) · Current Fineness (‰, e.g. 750 for 18K) · Lower Target Fineness (‰, e.g. 585 for 14K)

**Outputs:** Base / Master Alloy to Add (0‰) · Final Total Batch Weight · Conserved Fine Metal · Target Karat Equivalent

**Starting values from the form:** Current Metal Weight (g) = 10.0 · Current Fineness (‰, e.g. 750 for 18K) = 750 · Lower Target Fineness (‰, e.g. 585 for 14K) = 585

**Worked benchmark.** 10 g at 750‰, 585‰ target → **2.8205128 g base to add**. Application result pending capture.

**Default result observation.** 2.821 g · Final Total Batch Weight · 12.821 g · Conserved Fine Metal · 7.500 g (585.00‰ verified) · Target Karat Equivalent · 14.04 K

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pm-alloy-dilution).

[Actual Standard screenshot](screenshots/jewelry-pm-alloy-dilution.webp)

<a id="pm-alloy-enrichment"></a>

[Captured result panel](screenshots/jewelry-pm-alloy-enrichment-result.webp)

[Captured result panel](screenshots/jewelry-pm-alloy-enrichment-result.webp)
### Alloy Enrichment Calculator
<!-- verified-youtube-inline -->

- [Alloy Enrichment Calculator](https://www.youtube.com/watch?v=1ZZOi-u-M0Y)

<!-- /verified-youtube-inline -->


`pm_alloy_enrichment` · Exact Mathematical

**Inputs and controls:** Current Metal Weight (g) · Current Fineness (‰, e.g. 585) · Higher Target Fineness (‰, e.g. 750) · Added Fine Metal Purity (‰, default 999.9)

**Outputs:** High-Fineness Metal to Add · Final Batch Weight · Round-Trip Verified Fineness

**Starting values from the form:** Current Metal Weight (g) = 10.0 · Current Fineness (‰, e.g. 585) = 585 · Higher Target Fineness (‰, e.g. 750) = 750 · Added Fine Metal Purity (‰, default 999.9) = 999.9

**Worked benchmark.** 10 g at 585‰, 750‰ target, 999.9‰ fine addition → **6.6026411 g fine stock to add**. Application result pending capture.

**Default result observation.** Enriched to 750‰ · High-Fineness Metal to Add · 6.603 g @ 999.9‰ · Final Batch Weight · 16.603 g · Round-Trip Verified Fineness · 750.00 ‰ (18.00 K)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pm-alloy-enrichment).

[Actual Standard screenshot](screenshots/jewelry-pm-alloy-enrichment.webp)

<a id="pm-mixed-karat"></a>

[Captured result panel](screenshots/jewelry-pm-mixed-karat-result.webp)

[Captured result panel](screenshots/jewelry-pm-mixed-karat-result.webp)
### Mixed Karat Calculator
<!-- verified-youtube-inline -->

- [Mixed Karat Calculator](https://www.youtube.com/watch?v=-1q-sr5NYQI)

<!-- /verified-youtube-inline -->


`pm_mixed_karat` · Exact Mathematical

**Inputs and controls:** Lot 1 (g) · Fineness 1 (‰) · Lot 2 (g) · Fineness 2 (‰) · Lot 3 (g, opt) · Fineness 3 (‰)

**Outputs:** Resulting Fineness · Resulting Karat · Total Combined Weight · Total Fine Precious Metal · Lots Combined

**Starting values from the form:** Lot 1 (g) = 10.0 · Fineness 1 (‰) = 750 · Lot 2 (g) = 5.0 · Fineness 2 (‰) = 585

**Worked benchmark.** 8 g at 750‰ plus 12 g at 585‰ → **651 ‰ mixed fineness**. Application result pending capture.

**Default result observation.** 16.68 K · Total Combined Weight · 15.000 g · Total Fine Precious Metal · 10.425 g · Lots Combined · 2

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pm-mixed-karat).

[Actual Standard screenshot](screenshots/jewelry-pm-mixed-karat.webp)

<a id="pm-weight-conv"></a>

[Captured result panel](screenshots/jewelry-pm-weight-conv-result.webp)

[Captured result panel](screenshots/jewelry-pm-weight-conv-result.webp)
### Metal Weight Converter
<!-- verified-youtube-inline -->

- [Metal Weight Converter](https://www.youtube.com/watch?v=ggG7brd8_Mk)

<!-- /verified-youtube-inline -->


`pm_weight_conv` · Exact Mathematical

**Inputs and controls:** Weight (selected unit) · g, ozt, dwt, gr, kg, ct

**Outputs:** Grams (g) · Kilograms (kg) · Troy Ounces (ozt) · Pennyweights (dwt) · Troy Grains (gr) · Metric Carats (ct)

**Starting values from the form:** Weight (selected unit) = 1.0

**Worked benchmark.** 1 troy ounce → **31.103477 g**. Application result pending capture.

**Default result observation.** 1.00000 · Pennyweights (dwt) · 20.0000 · Troy Grains (gr) · 480.000 · Metric Carats (ct) · 155.517

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pm-weight-conv).

[Actual Standard screenshot](screenshots/jewelry-pm-weight-conv.webp)

<a id="pm-density-est"></a>

[Captured result panel](screenshots/jewelry-pm-density-est-result.webp)

[Captured result panel](screenshots/jewelry-pm-density-est-result.webp)
### Metal Density Estimator
<!-- verified-youtube-inline -->

- [Metal Density Estimator](https://www.youtube.com/watch?v=CQu2meRZ2O0)

<!-- /verified-youtube-inline -->


`pm_density_est` · Theoretical Harmonic Rule

**Inputs and controls:** Au % (ρ 19.32) · Ag % (ρ 10.49) · Cu % (ρ 8.96) · Other % · 4th Element Density (g/cm³, Pd 12.02, Pt 21.45, Ni 8.91)

**Outputs:** Theoretical Alloy Density · Volume per 10 g · Composition Sum

**Starting values from the form:** Au % (ρ 19.32) = 75 · Ag % (ρ 10.49) = 12.5 · Cu % (ρ 8.96) = 12.5 · Other % = 0 · 4th Element Density (g/cm³, Pd 12.02, Pt 21.45, Ni 8.91) = 12.02

**Worked benchmark.** 75% gold and 25% silver by mass → **15.961158 g/cm³, ideal additive volumes**. Application result pending capture.

**Default result observation.** ρ ≈ 15.46 g/cm³ · Theoretical Alloy Density · 15.459 g/cm³ · Volume per 10 g · 0.647 cm³ · Composition Sum · 100.0% (75.0% Au + 12.5% Ag + 12.5% Cu)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pm-density-est).

[Actual Standard screenshot](screenshots/jewelry-pm-density-est.webp)

<a id="pm-replacement"></a>

[Captured result panel](screenshots/jewelry-pm-replacement-result.webp)

[Captured result panel](screenshots/jewelry-pm-replacement-result.webp)
### Metal Replacement Weight Calculator
<!-- verified-youtube-inline -->

- [Metal Replacement Weight Calculator](https://www.youtube.com/watch?v=QX19-owFenA)

<!-- /verified-youtube-inline -->


`pm_replacement` · Exact Volume Ratio

**Inputs and controls:** Original Piece Weight (g) · Original Alloy Density (g/cm³) · Target Alloy Density (g/cm³)

**Outputs:** Target Alloy Weight · Density Ratio (ρ_new / ρ_old) · Weight Difference · Model Volume

**Starting values from the form:** Original Piece Weight (g) = 5.0 · Original Alloy Density (g/cm³) = 15.58 · Target Alloy Density (g/cm³) = 20.70

**Worked benchmark.** Existing mass 10 g, original density 15 g/cm³, target density 12 g/cm³ → **8 g at same volume**. Application result pending capture.

**Default result observation.** 6.643 g (4.27 dwt) · Density Ratio (ρ_new / ρ_old) · 1.3286 · Weight Difference · +1.643 g · Model Volume · 0.3209 cm³ (320.9 mm³)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pm-replacement).

[Actual Standard screenshot](screenshots/jewelry-pm-replacement.webp)

<a id="pm-scrap-parcel"></a>

[Captured result panel](screenshots/jewelry-pm-scrap-parcel-result.webp)

[Captured result panel](screenshots/jewelry-pm-scrap-parcel-result.webp)
### Scrap & Parcel Calculator
<!-- verified-youtube-inline -->

- [Scrap & Parcel Calculator](https://www.youtube.com/watch?v=cGeMQ0Kazg0)

<!-- /verified-youtube-inline -->


`pm_scrap_parcel` · Exact Mathematical

**Inputs and controls:** Lot 1 (g) · Fineness 1 (‰) · Lot 2 (g) · Fineness 2 (‰) · Spot Price per Troy Ounce · Currency selection

**Outputs:** Total Gross Scrap Weight · Total Fine Metal Content · Average Parcel Fineness · Total Intrinsic Melt Value

**Starting values from the form:** Lot 1 (g) = 10.0 · Fineness 1 (‰) = 750 · Lot 2 (g) = 5.0 · Fineness 2 (‰) = 585 · Spot Price per Troy Ounce = 2650

**Worked benchmark.** 8 g at 750‰ plus 12 g at 585‰, fictional USD 2,500/ozt → **1046.5068 USD intrinsic value**. Application result pending capture.

**Default result observation.** 15.000 g · Total Fine Metal Content · 10.425 g (0.3352 ozt) · Average Parcel Fineness · 695.0 ‰ · Total Intrinsic Melt Value · USD 888.20

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pm-scrap-parcel).

[Actual Standard screenshot](screenshots/jewelry-pm-scrap-parcel.webp)

<a id="pm-refining-return"></a>

[Captured result panel](screenshots/jewelry-pm-refining-return-result.webp)

[Captured result panel](screenshots/jewelry-pm-refining-return-result.webp)
### Refining Return Calculator
<!-- verified-youtube-inline -->

- [Refining Return Calculator](https://www.youtube.com/watch?v=-NiscFktSqE)

<!-- /verified-youtube-inline -->


`pm_refining_return` · Commercial Formula

**Inputs and controls:** Gross Scrap Weight (g) · Expected Fineness (‰) · Spot Price per Troy Ounce · Recovery (%) · Assay Fee · Currency selection

**Outputs:** Gross Intrinsic Melt Value · Payable Fine Metal · Melt / Assay / Treatment Fee · Estimated Net Refining Payout

**Starting values from the form:** Gross Scrap Weight (g) = 10.0 · Expected Fineness (‰) = 750 · Spot Price per Troy Ounce = 2650 · Recovery (%) = 98 · Assay Fee = 35

**Worked benchmark.** 20 g scrap at 750‰, 90% recovery, USD 2500/ozt and USD 40 fee → **1045.0877 USD net return**. Application result pending capture.

**Default result observation.** USD 639.00 · Payable Fine Metal (98.0%) · 7.350 g · Melt / Assay / Treatment Fee · USD 35.00 · Estimated Net Refining Payout · USD 591.22

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pm-refining-return).

[Actual Standard screenshot](screenshots/jewelry-pm-refining-return.webp)

<a id="pm-net-weight"></a>

[Captured result panel](screenshots/jewelry-pm-net-weight-result.webp)

[Captured result panel](screenshots/jewelry-pm-net-weight-result.webp)
### Net Metal Weight Calculator
<!-- verified-youtube-inline -->

- [Net Metal Weight Calculator](https://www.youtube.com/watch?v=hlekWyu2aJU)

<!-- /verified-youtube-inline -->


`pm_net_weight` · Exact / Estimated Gem Deduction

**Inputs and controls:** Gross Mounted Weight (g) · Total Gemstone Weight (ct) · Other Non-Metal Weight (g)

**Outputs:** Gross Mounted Weight · Gemstone Deduction · Non-Metal Deduction (springs, enamel, cement) · Estimated Net Metal Weight

**Starting values from the form:** Gross Mounted Weight (g) = 10.0 · Total Gemstone Weight (ct) = 1.50 · Other Non-Metal Weight (g) = 0.15

**Worked benchmark.** Gross weight 8 g, stones 2.5 ct, other nonmetal 0.1 g → **7.4 g net metal**. Application result pending capture.

**Default result observation.** 10.000 g · Gemstone Deduction (1.50 ct) · −0.300 g · Non-Metal Deduction (springs, enamel, cement) · −0.150 g · Estimated Net Metal Weight · 9.550 g (6.14 dwt)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pm-net-weight).

[Actual Standard screenshot](screenshots/jewelry-pm-net-weight.webp)

<a id="pm-purchase-offer"></a>

[Captured result panel](screenshots/jewelry-pm-purchase-offer-result.webp)

[Captured result panel](screenshots/jewelry-pm-purchase-offer-result.webp)
### Purchase Offer Calculator
<!-- verified-youtube-inline -->

- [Purchase Offer Calculator](https://www.youtube.com/watch?v=69Zi-ZlSi-o)

<!-- /verified-youtube-inline -->


`pm_purchase_offer` · Commercial Formula

**Inputs and controls:** Net Metal Weight (g) · Fineness (‰) · Spot Price per Troy Ounce · Buying Margin (%) · Fixed Fee · Currency selection

**Outputs:** Intrinsic Melt Value · Buyer Margin / Spread · Fixed Handling / Testing Deduction · Offer Price per Gross Gram

**Starting values from the form:** Net Metal Weight (g) = 10.0 · Fineness (‰) = 750 · Spot Price per Troy Ounce = 2650 · Buying Margin (%) = 20 · Fixed Fee = 0

**Worked benchmark.** 10 g at 750‰, USD 2500/ozt, 20% margin and USD 10 fee → **472.2612 USD offer**. Application result pending capture.

**Default result observation.** USD 639.00 · Buyer Margin / Spread (20.0%) · −USD 127.80 · Fixed Handling / Testing Deduction · −USD 0.00 · Offer Price per Gross Gram · USD 51.12 / g

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pm-purchase-offer).

[Actual Standard screenshot](screenshots/jewelry-pm-purchase-offer.webp)

<a id="pm-solder-comp"></a>

[Captured result panel](screenshots/jewelry-pm-solder-comp-result.webp)

[Captured result panel](screenshots/jewelry-pm-solder-comp-result.webp)
### Solder Composition Calculator
<!-- verified-youtube-inline -->

- [Solder Composition Calculator](https://www.youtube.com/watch?v=KjN_zdPv24w)

<!-- /verified-youtube-inline -->


`pm_solder_comp` · Metallurgical Estimate

**Inputs and controls:** Target Gold Karat (8–22) · Solder Batch Weight (g) · Hard, Medium, Easy, Extra-Easy

**Outputs:** Fine Gold · Fine Silver · Copper · Zinc / Indium Flow Depressant · Indicative Flow Range

**Starting values from the form:** Target Gold Karat (8–22) = 18 · Solder Batch Weight (g) = 5.0

**Worked benchmark.** 10 g of 18K solder → **7.5 g gold before base constituents**. Application result pending capture.

**Default result observation.** 0.463 g · Copper (8.8%) · 0.438 g · Zinc / Indium Flow Depressant (7.0%) · 0.350 g · Indicative Flow Range · 715–765 °C (approx.)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pm-solder-comp).

## Bracelets & Bangles

[Actual Standard screenshot](screenshots/jewelry-pm-solder-comp.webp)

<a id="br-size-conv"></a>

[Captured result panel](screenshots/jewelry-br-size-conv-result.webp)

[Captured result panel](screenshots/jewelry-br-size-conv-result.webp)
### Bracelet Size Converter
<!-- verified-youtube-inline -->

- [Bracelet Size Converter](https://www.youtube.com/watch?v=LfjczfsedfI)

<!-- /verified-youtube-inline -->


`br_size_conv` · Exact + Fit Allowance

**Inputs and controls:** Tight Wrist Circumference (mm) · Snug, Comfort, Loose

**Outputs:** Wrist Circumference · Fit Allowance ($fitStyle) · Recommended Finished Length

**Starting values from the form:** Tight Wrist Circumference (mm) = 165

**Worked benchmark.** 165 mm wrist, Comfort allowance → **184.05 mm finished length**. Application result pending capture.

**Default result observation.** 18.4 cm (7.25 in) · M (7.0–7.5 in) · Wrist Circumference · 16.5 cm (6.50 in) · Fit Allowance (Comfort) · +19.1 mm (+0.75 in) · Recommended Finished Length · 184.1 mm (7.25 in)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#br-size-conv).

[Actual Standard screenshot](screenshots/jewelry-br-size-conv.webp)

<a id="br-bangle-size"></a>

[Captured result panel](screenshots/jewelry-br-bangle-size-result.webp)

[Captured result panel](screenshots/jewelry-br-bangle-size-result.webp)
### Bangle Size Calculator
<!-- verified-youtube-inline -->

- [Bangle Size Calculator](https://www.youtube.com/watch?v=Pmbg4jcOb5M)

<!-- /verified-youtube-inline -->


`br_bangle_size` · Geometric Formula

**Inputs and controls:** Inner Minor Axis (mm) · Oval Bangle · Circular Bangle · Inner Major Axis (mm) · Inner Diameter (mm)

**Outputs:** Shape · Inner Circumference · Equivalent Round Diameter · Reference Bangle Size Band

**Starting values from the form:** Inner Minor Axis (mm) = 52

**Worked benchmark.** Inner diameter 60 mm, circular bangle → **188.49556 mm inner circumference**. Application result pending capture.

**Default result observation.** Oval (62.0 × 52.0 mm ID) · Inner Circumference · 179.4 mm (17.94 cm) · Equivalent Round Diameter · 57.11 mm (2.25 in) · Reference Bangle Size Band · 2-4 (S)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#br-bangle-size).

[Actual Standard screenshot](screenshots/jewelry-br-bangle-size.webp)

<a id="br-bangle-weight"></a>

[Captured result panel](screenshots/jewelry-br-bangle-weight-result.webp)

[Captured result panel](screenshots/jewelry-br-bangle-weight-result.webp)
### Bangle Metal Weight Estimator
<!-- verified-youtube-inline -->

- [Bangle Metal Weight Estimator](https://www.youtube.com/watch?v=50HBTgTS9Os)

<!-- /verified-youtube-inline -->


`br_bangle_weight` · Geometric Estimate

**Inputs and controls:** Inner Major Ø (mm) · Inner Minor Ø (mm) · Width (mm) · Thickness (mm) · Hollow Wall (0=Solid) · Density (g/cm³) · D-Shape / Half-Round, Flat, Round Tube/Wire, Comfort-Fit

**Outputs:** Estimated Metal Weight · Cross-Section Net Area · Mean Path Circumference · Metal Volume

**Starting values from the form:** Inner Major Ø (mm) = 62 · Inner Minor Ø (mm) = 52 · Width (mm) = 5.0 · Thickness (mm) = 3.0 · Hollow Wall (0=Solid) = 0.6 · Density (g/cm³) = 15.58

**Worked benchmark.** 60 mm × 60 mm inner axes, flat solid section 5 × 2 mm, density 10.49 g/cm³ → **20.43229 g estimated**. Application result pending capture.

**Default result observation.** 18.85 g (12.12 dwt) · Cross-Section Net Area · 6.41 mm² (D-Shape / Half-Round) · Mean Path Circumference · 188.8 mm · Metal Volume · 1.210 cm³

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#br-bangle-weight).

[Actual Standard screenshot](screenshots/jewelry-br-bangle-weight.webp)

<a id="br-tennis"></a>

[Captured result panel](screenshots/jewelry-br-tennis-result.webp)

[Captured result panel](screenshots/jewelry-br-tennis-result.webp)
### Tennis Bracelet Calculator
<!-- verified-youtube-inline -->

- [Tennis Bracelet Calculator](https://www.youtube.com/watch?v=mihTmiv-5aI)

<!-- /verified-youtube-inline -->


`br_tennis` · Geometric Estimate

**Inputs and controls:** Length (mm) · Clasp (mm) · Stone Ø (mm) · Link Gap (mm) · Carat per Stone (ct)

**Outputs:** Estimated Stone Count · Estimated Total Carat Weight · Link Pitch (Stone + Metal Gap) · Actual Fitted Length

**Starting values from the form:** Length (mm) = 177.8 · Clasp (mm) = 10 · Stone Ø (mm) = 3.0 · Link Gap (mm) = 0.8 · Carat per Stone (ct) = 0.10

**Worked benchmark.** 180 mm finished, 10 mm clasp, 3 mm stones and 0.8 mm gaps → **44 stones**. Application result pending capture.

**Default result observation.** 44 stones · Estimated Total Carat Weight · 4.40 ct · Link Pitch (Stone + Metal Gap) · 3.80 mm · Actual Fitted Length · 177.2 mm (6.98 in)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#br-tennis).

[Actual Standard screenshot](screenshots/jewelry-br-tennis.webp)

<a id="br-link"></a>

[Captured result panel](screenshots/jewelry-br-link-result.webp)

[Captured result panel](screenshots/jewelry-br-link-result.webp)
### Link Bracelet Calculator
<!-- verified-youtube-inline -->

- [Link Bracelet Calculator](https://www.youtube.com/watch?v=Oa4vgnuAnC4)

<!-- /verified-youtube-inline -->


`br_link` · Geometric Estimate

**Inputs and controls:** Length (mm) · Clasp (mm) · Link Pitch (mm) · Weight/Link (g) · Clasp Weight (g)

**Outputs:** Link Count · Links Metal Weight · Total Bracelet Weight (incl. clasp) · Finished Length

**Starting values from the form:** Length (mm) = 177.8 · Clasp (mm) = 10 · Link Pitch (mm) = 8.0 · Weight/Link (g) = 0.65 · Clasp Weight (g) = 1.4

**Worked benchmark.** 180 mm finished, 12 mm clasp, 7 mm link pitch → **24 links**. Application result pending capture.

**Default result observation.** 20 links · Links Metal Weight · 13.00 g · Total Bracelet Weight (incl. clasp) · 14.40 g · Finished Length · 170.0 mm (6.69 in)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#br-link).

[Actual Standard screenshot](screenshots/jewelry-br-link.webp)

<a id="br-resize"></a>

[Captured result panel](screenshots/jewelry-br-resize-result.webp)

[Captured result panel](screenshots/jewelry-br-resize-result.webp)
### Bracelet Resizing Calculator
<!-- verified-youtube-inline -->

- [Bracelet Resizing Calculator](https://www.youtube.com/watch?v=cVRCiQZv-dY)

<!-- /verified-youtube-inline -->


`br_resize` · Geometric Formula

**Inputs and controls:** Current Length (mm) · Target Length (mm) · Link Pitch (mm) · Weight/Link (g)

**Outputs:** Requested Length Change · Whole Links to Add / Remove · Achieved New Length · Estimated Metal Weight Delta

**Starting values from the form:** Current Length (mm) = 177.8 · Target Length (mm) = 190.5 · Link Pitch (mm) = 6.5 · Weight/Link (g) = 0.55

**Worked benchmark.** 170 mm current, 185 mm target, 5 mm pitch → **3 links to add**. Application result pending capture.

**Default result observation.** +12.7 mm · Whole Links to Add / Remove · +2 links · Achieved New Length · 190.8 mm (7.51 in) · Estimated Metal Weight Delta · +1.10 g

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#br-resize).

[Actual Standard screenshot](screenshots/jewelry-br-resize.webp)

<a id="br-beaded"></a>

[Captured result panel](screenshots/jewelry-br-beaded-result.webp)

[Captured result panel](screenshots/jewelry-br-beaded-result.webp)
### Beaded Bracelet Calculator
<!-- verified-youtube-inline -->

- [Beaded Bracelet Calculator](https://www.youtube.com/watch?v=G4dnMDT9jwU)

<!-- /verified-youtube-inline -->


`br_beaded` · Reuses PearlEngine Strand Core

**Inputs and controls:** Length (mm) · Bead Ø (mm) · Knot/Spacer (mm) · Clasp (mm) · Bead Material SG

**Outputs:** Bead Count · Finished Length · Knot / Spacer Total · Estimated Bead Weight

**Starting values from the form:** Length (mm) = 177.8 · Bead Ø (mm) = 10 · Knot/Spacer (mm) = 0.3 · Clasp (mm) = 10 · Bead Material SG = 2.65

**Worked benchmark.** 180 mm finished, 10 mm clasp, 7 mm beads, 0.3 mm spacing → **23 beads**. Application result pending capture.

**Default result observation.** 16 beads (10.0 mm) · Finished Length · 174.5 mm (6.87 in) · Knot / Spacer Total · 4.5 mm · Estimated Bead Weight (SG 2.65) · 22.20 g (111.0 ct)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#br-beaded).

## Necklaces & Chains

[Actual Standard screenshot](screenshots/jewelry-br-beaded.webp)

<a id="nk-length-ref"></a>

[Captured result panel](screenshots/jewelry-nk-length-ref-result.webp)

[Captured result panel](screenshots/jewelry-nk-length-ref-result.webp)
### Necklace Length Reference & Converter
<!-- verified-youtube-inline -->

- [Necklace Length Reference & Converter](https://www.youtube.com/watch?v=mexszxuclv4)

<!-- /verified-youtube-inline -->


`nk_length_ref` · Exact Conversion + Standards

**Inputs and controls:** Necklace Length (selected unit) · in, cm, mm

**Outputs:** Standard Classification · Inches · Centimeters · Millimeters · Reference Scale

**Starting values from the form:** Necklace Length (selected unit) = 18

**Worked benchmark.** 18 in → **45.72 cm**. Application result pending capture.

**Default result observation.** 18.00 in · Centimeters · 45.72 cm · Millimeters · 457.2 mm · Reference Scale · Collar 12–13" · Choker 14–16" · Princess 17–19" · Matinee 20–24" · Opera 30–36" · Rope >36"

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#nk-length-ref).

[Actual Standard screenshot](screenshots/jewelry-nk-length-ref.webp)

<a id="nk-chain-weight"></a>

[Captured result panel](screenshots/jewelry-nk-chain-weight-result.webp)

[Captured result panel](screenshots/jewelry-nk-chain-weight-result.webp)
### Chain Weight Estimator
<!-- verified-youtube-inline -->

- [Chain Weight Estimator](https://www.youtube.com/watch?v=4Lx7M-BLeP8)

<!-- /verified-youtube-inline -->


`nk_chain_weight` · Empirical / Solid-Hollow Ratio

**Inputs and controls:** Length (cm) · Ref. g/cm · Ref. Alloy ρ · Target Alloy ρ · Solid/Hollow Ratio (1.0=Solid, 0.45=Hollow)

**Outputs:** Estimated Chain Weight · Adjusted Linear Density · Construction Factor · Chain Length

**Starting values from the form:** Length (cm) = 45 · Ref. g/cm = 0.35 · Ref. Alloy ρ = 13.07 · Target Alloy ρ = 15.58 · Solid/Hollow Ratio (1.0=Solid, 0.45=Hollow) = 1.0

**Worked benchmark.** 45 cm, 0.12 g/cm sample, reference density 10 and target density 15 g/cm³, solid factor 1 → **8.1 g estimated**. Application result pending capture.

**Default result observation.** 18.77 g (12.07 dwt) · Adjusted Linear Density · 0.417 g/cm · Construction Factor · Solid (100%) · Chain Length · 45.0 cm (17.7 in)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#nk-chain-weight).

[Actual Standard screenshot](screenshots/jewelry-nk-chain-weight.webp)

<a id="nk-chain-len-wt"></a>

[Captured result panel](screenshots/jewelry-nk-chain-len-wt-result.webp)

[Captured result panel](screenshots/jewelry-nk-chain-len-wt-result.webp)
### Chain Length & Weight Calculator
<!-- verified-youtube-inline -->

- [Chain Length & Weight Calculator](https://www.youtube.com/watch?v=PddCG6a8OSw)

<!-- /verified-youtube-inline -->


`nk_chain_len_wt` · Exact Proportional (Forward/Reverse)

**Inputs and controls:** Known Length (cm) · Known Weight (g) · Forward: Length → Weight · Reverse: Weight → Length · Target Length (cm) · Target Weight (g)

**Outputs:** Unit Linear Weight

**Starting values from the form:** Known Length (cm) = 45 · Known Weight (g) = 14.5

**Worked benchmark.** 45 cm at 9 g, same chain scaled to 50 cm → **10 g estimated**. Application result pending capture.

**Default result observation.** Reset Defaults · Exact Linear Proportion (Forward / Reverse) · 16.11 g @ 50.0 cm · Unit Linear Weight · 0.3222 g/cm (0.818 g/in) · Target Weight · 16.11 g

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#nk-chain-len-wt).

[Actual Standard screenshot](screenshots/jewelry-nk-chain-len-wt.webp)

<a id="nk-diamond-riviere"></a>

[Captured result panel](screenshots/jewelry-nk-diamond-riviere-result.webp)

[Captured result panel](screenshots/jewelry-nk-diamond-riviere-result.webp)
### Diamond Necklace / Rivière Calculator
<!-- verified-youtube-inline -->

- [Diamond Necklace / Rivière Calculator](https://www.youtube.com/watch?v=2DTzQm4ChRU)

<!-- /verified-youtube-inline -->


`nk_diamond_riviere` · Geometric Estimate

**Inputs and controls:** Length (mm) · Clasp (mm) · Center Ø (mm) · End Ø (mm) · Link Gap per Stone (mm) · Graduated Rivière · Uniform Line

**Outputs:** Layout · Estimated Diamond Count · Estimated Total Carat Weight · Center Stone Est. Carat · Finished Length

**Starting values from the form:** Length (mm) = 406.4 · Clasp (mm) = 12 · Center Ø (mm) = 4.0 · End Ø (mm) = 2.5 · Link Gap per Stone (mm) = 0.8

**Worked benchmark.** 400 mm, 12 mm clasp, uniform 3 mm stones, 0.8 mm gap → **10.24488 ct estimated total**. Application result pending capture.

**Default result observation.** 97 stones · Estimated Total Carat Weight · ~12.97 ct · Center Stone Est. Carat · ~0.24 ct · Finished Length · 404.1 mm (15.91 in)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#nk-diamond-riviere).

[Actual Standard screenshot](screenshots/jewelry-nk-diamond-riviere.webp)

<a id="nk-graduated-layout"></a>

[Captured result panel](screenshots/jewelry-nk-graduated-layout-result.webp)

[Captured result panel](screenshots/jewelry-nk-graduated-layout-result.webp)
### Graduated Gemstone Layout Calculator
<!-- verified-youtube-inline -->

- [Graduated Gemstone Layout Calculator](https://www.youtube.com/watch?v=7Bic7ExO22o)

<!-- /verified-youtube-inline -->


`nk_graduated_layout` · Reuses PearlEngine Graduated Series

**Inputs and controls:** Stone Count · Center Ø (mm) · End Ø (mm) · Gap (mm) · Gemstone SG

**Outputs:** Stone Count · Size Progression · Total Linear Span (incl. gaps) · Estimated Faceted Round TCW

**Starting values from the form:** Stone Count = 35 · Center Ø (mm) = 5.0 · End Ø (mm) = 2.5 · Gap (mm) = 0.6 · Gemstone SG = 3.52

**Worked benchmark.** Three stones, 3 mm center, 2 mm ends, 0.6 mm gaps → **8.2 mm linear span**. Application result pending capture.

**Default result observation.** 35 (symmetric graduation) · Size Progression · 2.50 mm ends → 5.00 mm center · Total Linear Span (incl. gaps) · 150.4 mm (5.92 in) · Estimated Faceted Round TCW (SG 3.52) · ~7.89 ct

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#nk-graduated-layout).

[Actual Standard screenshot](screenshots/jewelry-nk-graduated-layout.webp)

<a id="nk-bead-strand"></a>

[Captured result panel](screenshots/jewelry-nk-bead-strand-result.webp)

[Captured result panel](screenshots/jewelry-nk-bead-strand-result.webp)
### Bead Strand Calculator
<!-- verified-youtube-inline -->

- [Bead Strand Calculator](https://www.youtube.com/watch?v=djiqFzaFNrw)

<!-- /verified-youtube-inline -->


`nk_bead_strand` · Reuses PearlEngine Strand Core

**Inputs and controls:** Length (mm) · Center Ø (mm) · End Ø (mm) · Knot (mm) · Clasp (mm) · Material SG · Graduated Strand · Uniform Strand

**Outputs:** Bead Count · Finished Length · Knot / Spacer Allowance · Estimated Weight

**Starting values from the form:** Length (mm) = 457.2 · Center Ø (mm) = 8.0 · End Ø (mm) = 6.0 · Knot (mm) = 0.4 · Clasp (mm) = 12 · Material SG = 2.72

**Worked benchmark.** 450 mm length, uniform 7 mm beads, 0.4 mm spacing, 12 mm clasp → **59 beads**. Application result pending capture.

**Default result observation.** 53 beads · Finished Length · 45.7 cm (17.98 in) · Knot / Spacer Allowance · 20.8 mm total · Estimated Weight (SG 2.72) · 38.65 g (193.2 ct)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#nk-bead-strand).

[Actual Standard screenshot](screenshots/jewelry-nk-bead-strand.webp)

<a id="nk-multi-strand"></a>

[Captured result panel](screenshots/jewelry-nk-multi-strand-result.webp)

[Captured result panel](screenshots/jewelry-nk-multi-strand-result.webp)
### Multi-Strand Necklace Calculator
<!-- verified-youtube-inline -->

- [Multi-Strand Necklace Calculator](https://www.youtube.com/watch?v=hM6C3IvvOFw)

<!-- /verified-youtube-inline -->


`nk_multi_strand` · Reuses PearlEngine Strand Core

**Inputs and controls:** Inner Strand (mm) · Strands (2–6) · Outer Step (mm) · Bead Ø (mm) · Knot (mm) · Clasp (mm) · Material SG

**Outputs:** Inner Strand Length · Outer Strand Length · Total Beads Across $strandCount Strands · Estimated Total Bead Weight

**Starting values from the form:** Inner Strand (mm) = 457.2 · Strands (2–6) = 2 · Outer Step (mm) = 25.4 · Bead Ø (mm) = 7.5 · Knot (mm) = 0.4 · Clasp (mm) = 14 · Material SG = 2.72

**Worked benchmark.** Two strands, 400 mm inner plus 25.4 mm step → **425.4 mm outer length**. Application result pending capture.

**Default result observation.** 45.6 cm (18.0 in · 56 beads) · Outer Strand Length · 48.1 cm (19.0 in) · Total Beads Across 2 Strands · 115 beads · Estimated Total Bead Weight · 69.10 g (345.5 ct)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#nk-multi-strand).

[Actual Standard screenshot](screenshots/jewelry-nk-multi-strand.webp)

<a id="nk-resize"></a>

[Captured result panel](screenshots/jewelry-nk-resize-result.webp)

[Captured result panel](screenshots/jewelry-nk-resize-result.webp)
### Necklace Resizing Calculator
<!-- verified-youtube-inline -->

- [Necklace Resizing Calculator](https://www.youtube.com/watch?v=RGB7UJh48pU)

<!-- /verified-youtube-inline -->


`nk_resize` · Exact Proportional / Pitch

**Inputs and controls:** Current Length (mm) · Target Length (mm) · Current Weight (g) · Unit Pitch (mm)

**Outputs:** Length Delta · Estimated Link / Bead Delta · Estimated Weight Change · New Style Category

**Starting values from the form:** Current Length (mm) = 457.2 · Target Length (mm) = 508.0 · Current Weight (g) = 18.0 · Unit Pitch (mm) = 6.0

**Worked benchmark.** 400 mm current, 450 mm target, 5 mm pitch → **10 units to add**. Application result pending capture.

**Default result observation.** +50.8 mm (+2.00 in) · Estimated Link / Bead Delta · +8 units @ 6.0 mm pitch · Estimated Weight Change · +2.00 g · New Style Category · Matinee (20–24 in.)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#nk-resize).

## Earrings

[Actual Standard screenshot](screenshots/jewelry-nk-resize.webp)

<a id="er-diamond-stud"></a>

[Captured result panel](screenshots/jewelry-er-diamond-stud-result.webp)

[Captured result panel](screenshots/jewelry-er-diamond-stud-result.webp)
### Diamond Stud Calculator
<!-- verified-youtube-inline -->

- [Diamond Stud Calculator](https://www.youtube.com/watch?v=1HciTr16LKg)

<!-- /verified-youtube-inline -->


`er_diamond_stud` · Exact + Geometric Estimate

**Inputs and controls:** Input = Pair TCW · Input = Single Stud Carat · Pair Total Carat Weight (ct) · Single Stud Weight (ct)

**Outputs:** Pair Total Carat Weight (TCW) · Single Stud Carat Weight · Approx. Round Brilliant Diameter · Approx. 4-Prong Setting Outer Width

**Worked benchmark.** Pair total 1.2 ct, equal stones → **0.6 ct each**. Application result pending capture.

**Default result observation.** 1.00 ct · Single Stud Carat Weight · 0.500 ct · Approx. Round Brilliant Diameter · ~5.12 mm each · Approx. 4-Prong Setting Outer Width · ~5.9 mm

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#er-diamond-stud).

[Actual Standard screenshot](screenshots/jewelry-er-diamond-stud.webp)

<a id="er-hoop-weight"></a>

[Captured result panel](screenshots/jewelry-er-hoop-weight-result.webp)

[Captured result panel](screenshots/jewelry-er-hoop-weight-result.webp)
### Hoop Earring Weight Calculator
<!-- verified-youtube-inline -->

- [Hoop Earring Weight Calculator](https://www.youtube.com/watch?v=CopGvQYfcpM)

<!-- /verified-youtube-inline -->


`er_hoop_weight` · Geometric Estimate

**Inputs and controls:** Outer Ø (mm) · Tube Ø (mm) · Wall (0=Solid) · Arc (°) · Alloy Density (g/cm³)

**Outputs:** Pair Metal Weight · Single Hoop Weight · Inner Hoop Diameter · Construction · Wear Comfort Note

**Starting values from the form:** Outer Ø (mm) = 25 · Tube Ø (mm) = 2.5 · Wall (0=Solid) = 0.4 · Arc (°) = 330 · Alloy Density (g/cm³) = 15.58

**Worked benchmark.** Full hollow hoop, mean radius 10 mm, outer and inner section radii 1 and 0.5 mm, 10.49 g/cm³ → **3.1059645 g per idealized pair**. Application result pending capture.

**Default result observation.** 2.66 g · Inner Hoop Diameter · 20.0 mm · Construction · Hollow (0.40 mm wall) · Wear Comfort Note · Very comfortable everyday ear weight (≤4 g/ear).

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#er-hoop-weight).

[Actual Standard screenshot](screenshots/jewelry-er-hoop-weight.webp)

<a id="er-inside-out-hoop"></a>

[Captured result panel](screenshots/jewelry-er-inside-out-hoop-result.webp)

[Captured result panel](screenshots/jewelry-er-inside-out-hoop-result.webp)
### Inside-Out Hoop Calculator
<!-- verified-youtube-inline -->

- [Inside-Out Hoop Calculator](https://www.youtube.com/watch?v=auYfIu7TYaE)

<!-- /verified-youtube-inline -->


`er_inside_out_hoop` · Geometric Estimate

**Inputs and controls:** Outer Ø (mm) · Hoop Depth (mm) · Stone Ø (mm) · Gap (mm) · Carat per Stone (ct)

**Outputs:** Outer Front Half (per earring) · Inner Back Half (per earring) · Total Stones per Pair · Estimated Pair TCW

**Starting values from the form:** Outer Ø (mm) = 25 · Hoop Depth (mm) = 2.8 · Stone Ø (mm) = 2.0 · Gap (mm) = 0.5 · Carat per Stone (ct) = 0.03

**Worked benchmark.** Outer diameter 30 mm, inner 25 mm, 2 mm stone with 0.5 mm gap → **66 stones per pair**. Application result pending capture.

**Default result observation.** 15 stones (on Ø25.0 mm outer arc) · Inner Back Half (per earring) · 12 stones (on Ø19.4 mm inner arc) · Total Stones per Pair · 54 stones · Estimated Pair TCW · 1.62 ct

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#er-inside-out-hoop).

[Actual Standard screenshot](screenshots/jewelry-er-inside-out-hoop.webp)

<a id="er-pair-calc"></a>

[Captured result panel](screenshots/jewelry-er-pair-calc-result.webp)

[Captured result panel](screenshots/jewelry-er-pair-calc-result.webp)
### Earring Pair Calculator
<!-- verified-youtube-inline -->

- [Earring Pair Calculator](https://www.youtube.com/watch?v=7zpYP5Nuq-o)

<!-- /verified-youtube-inline -->


`er_pair_calc` · Exact Mathematical

**Inputs and controls:** Single Earring Metal Weight (g) · Single Earring Gem Weight (ct)

**Outputs:** Pair Gross Weight · Pair Net Metal Weight · Pair Total Gem Weight · Ear Comfort Guidance

**Starting values from the form:** Single Earring Metal Weight (g) = 2.4 · Single Earring Gem Weight (ct) = 0.50

**Worked benchmark.** Single earring metal mass 2 g and gem mass 0.5 ct → **4.2 g gross pair weight**. Application result pending capture.

**Default result observation.** 5.00 g (2.50 g per earring) · Pair Net Metal Weight · 4.80 g (2.40 g each) · Pair Total Gem Weight · 1.00 ct (0.50 ct each) · Ear Comfort Guidance · Light–Medium (comfortable for extended wear)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#er-pair-calc).

[Actual Standard screenshot](screenshots/jewelry-er-pair-calc.webp)

<a id="er-matching-assist"></a>

[Captured result panel](screenshots/jewelry-er-matching-assist-result.webp)

[Captured result panel](screenshots/jewelry-er-matching-assist-result.webp)
### Earring Matching Assistant
<!-- verified-youtube-inline -->

- [Earring Matching Assistant](https://www.youtube.com/watch?v=7xB5tcOoNgA)

<!-- /verified-youtube-inline -->


`er_matching_assist` · User-Tolerance Comparison (Zero Universal Score)

**Inputs and controls:** L1 · W1 · D1 · ct1 · L2 · W2 · D2 · ct2

**Outputs:** Length Δ · Width Δ · Depth Δ · Weight Δ · Pair Combined Weight

**Starting values from the form:** L1 = 6.50 · W1 = 6.48 · D1 = 3.98 · ct1 = 1.01 · L2 = 6.54 · W2 = 6.50 · D2 = 4.02 · ct2 = 1.03

**Worked benchmark.** Measured lengths 7.0 and 7.1 mm with 0.2 mm tolerance → **0.1 mm length difference**. Application result pending capture.

**Default result observation.** 0.02 mm (Within ±0.20 mm) · Depth Δ · 0.04 mm (Within ±0.30 mm) · Weight Δ · 0.020 ct (2.0% — Within ±5.0%) · Pair Combined Weight · 2.04 ct

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#er-matching-assist).

## Rings & Settings

[Actual Standard screenshot](screenshots/jewelry-er-matching-assist.webp)

<a id="rg-band-weight"></a>

[Captured result panel](screenshots/jewelry-rg-band-weight-result.webp)

[Captured result panel](screenshots/jewelry-rg-band-weight-result.webp)
### Ring Band Weight Calculator
<!-- verified-youtube-inline -->

- [Ring Band Weight Calculator](https://www.youtube.com/watch?v=VG1RtQnZky8)

<!-- /verified-youtube-inline -->


`rg_band_weight` · Geometric Estimate (Pappus)

**Inputs and controls:** Inner Ø (mm) · Width (mm) · Thickness (mm) · Density (g/cm³) · Comfort-Fit / Court, Half-Round / D-Shape, Flat, Knife-Edge

**Outputs:** Estimated Band Weight · Inner Circumference · Cross-Section Area ($profile) · Estimated Metal Volume

**Starting values from the form:** Inner Ø (mm) = 17.35 · Width (mm) = 4.0 · Thickness (mm) = 1.8 · Density (g/cm³) = 15.58

**Worked benchmark.** Flat band, ID 18 mm, width 4 mm, thickness 1.5 mm, 10.49 g/cm³ → **3.8557709 g estimated**. Application result pending capture.

**Default result observation.** 5.74 g (3.69 dwt) · Inner Circumference · 54.51 mm · Cross-Section Area (Comfort-Fit / Court) · 6.12 mm² · Estimated Metal Volume · 0.368 cm³

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#rg-band-weight).

[Actual Standard screenshot](screenshots/jewelry-rg-band-weight.webp)

<a id="rg-resize"></a>

[Captured result panel](screenshots/jewelry-rg-resize-result.webp)

[Captured result panel](screenshots/jewelry-rg-resize-result.webp)
### Ring Resizing Calculator
<!-- verified-youtube-inline -->

- [Ring Resizing Calculator](https://www.youtube.com/watch?v=NgmJeNCamqg)

<!-- /verified-youtube-inline -->


`rg_resize` · Exact Circumference Delta

**Inputs and controls:** Old Inner Ø (mm) · New Inner Ø (mm) · Width (mm) · Thickness (mm) · Alloy Density (g/cm³)

**Outputs:** Old → New Inner Circumference · Sizing Strip Length (Neutral Axis) · Estimated Sizing Metal Weight · Bench Caution

**Starting values from the form:** Old Inner Ø (mm) = 17.35 · New Inner Ø (mm) = 18.19 · Width (mm) = 3.0 · Thickness (mm) = 1.8 · Alloy Density (g/cm³) = 15.58

**Worked benchmark.** Change 17 to 18 mm internal diameter → **3.1415927 mm circumference increase**. Application result pending capture.

**Default result observation.** 54.51 mm → 57.15 mm · Sizing Strip Length (Neutral Axis) · +2.64 mm · Estimated Sizing Metal Weight · +0.19 g · Bench Caution · Standard resize range.

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#rg-resize).

[Actual Standard screenshot](screenshots/jewelry-rg-resize.webp)

<a id="rg-eternity"></a>

[Captured result panel](screenshots/jewelry-rg-eternity-result.webp)

[Captured result panel](screenshots/jewelry-rg-eternity-result.webp)
### Eternity Band Calculator
<!-- verified-youtube-inline -->

- [Eternity Band Calculator](https://www.youtube.com/watch?v=g8r3oYBKVvM)

<!-- /verified-youtube-inline -->


`rg_eternity` · Geometric Estimate

**Inputs and controls:** Ring Inner Ø (mm) · Setting Height (mm) · Stone Ø (mm) · Gap (mm) · Carat per Stone (ct)

**Outputs:** Full-Circle Stone Count · Estimated Total Carat Weight · Stone-Girdle Path Circumference · Residual Circumference Spread

**Starting values from the form:** Ring Inner Ø (mm) = 17.35 · Setting Height (mm) = 1.8 · Stone Ø (mm) = 2.5 · Gap (mm) = 0.35 · Carat per Stone (ct) = 0.06

**Worked benchmark.** 18 mm ID, setting height 1.8 mm, 2 mm stones and 0.35 mm gap → **28 stones**. Application result pending capture.

**Default result observation.** 23 stones · Estimated Total Carat Weight · 1.38 ct · Stone-Girdle Path Circumference · 65.82 mm · Residual Circumference Spread · 0.27 mm (0.012 mm/stone)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#rg-eternity).

[Actual Standard screenshot](screenshots/jewelry-rg-eternity.webp)

<a id="rg-half-eternity"></a>

[Captured result panel](screenshots/jewelry-rg-half-eternity-result.webp)

[Captured result panel](screenshots/jewelry-rg-half-eternity-result.webp)
### Half-Eternity Calculator
<!-- verified-youtube-inline -->

- [Half-Eternity Calculator](https://www.youtube.com/watch?v=I9VQXN4kxuM)

<!-- /verified-youtube-inline -->


`rg_half_eternity` · Geometric Estimate

**Inputs and controls:** Ring Inner Ø (mm) · Coverage (°) · Stone Ø (mm) · Gap (mm) · Height (mm) · Carat/Stone (ct)

**Outputs:** Stone Count · Estimated Total Carat Weight · Set Arc Length · Plain Sizing-Bar Arc Remaining

**Starting values from the form:** Ring Inner Ø (mm) = 17.35 · Coverage (°) = 180 · Stone Ø (mm) = 2.5 · Gap (mm) = 0.35 · Height (mm) = 1.8 · Carat/Stone (ct) = 0.06

**Worked benchmark.** 18 mm ID, 1.8 mm setting height, 180° coverage, 2 mm stones and 0.35 mm gap → **14 stones**. Application result pending capture.

**Default result observation.** 11 stones · Estimated Total Carat Weight · 0.66 ct · Set Arc Length · 32.91 mm (180°) · Plain Sizing-Bar Arc Remaining · 180° (allows conventional resizing)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#rg-half-eternity).

[Actual Standard screenshot](screenshots/jewelry-rg-half-eternity.webp)

<a id="rg-halo"></a>

[Captured result panel](screenshots/jewelry-rg-halo-result.webp)

[Captured result panel](screenshots/jewelry-rg-halo-result.webp)
### Halo Stone Calculator
<!-- verified-youtube-inline -->

- [Halo Stone Calculator](https://www.youtube.com/watch?v=ddOENW_dYT0)

<!-- /verified-youtube-inline -->


`rg_halo` · Geometric Estimate

**Inputs and controls:** Center L (mm) · Center W (mm) · Airline (mm) · Melee Ø (mm) · Melee Gap (mm) · Melee ct · Round, Oval, Emerald / Cushion, Princess

**Outputs:** Estimated Halo Melee Count · Estimated Halo TCW · Melee Centerline Perimeter · Center Stone + Airline

**Starting values from the form:** Center L (mm) = 8.0 · Center W (mm) = 6.0 · Airline (mm) = 0.3 · Melee Ø (mm) = 1.3 · Melee Gap (mm) = 0.25 · Melee ct = 0.01

**Worked benchmark.** Round center 8 mm, airline 0.3 mm, melee 1.5 mm and 0.25 mm gap → **18 stones**. Application result pending capture.

**Default result observation.** 18 stones (1.30 mm each) · Estimated Halo TCW · 0.18 ct · Melee Centerline Perimeter · 28.05 mm · Center Stone + Airline · Oval 8.0×6.0 mm (+0.30 mm gap)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#rg-halo).

[Actual Standard screenshot](screenshots/jewelry-rg-halo.webp)

<a id="rg-pave"></a>

[Captured result panel](screenshots/jewelry-rg-pave-result.webp)

[Captured result panel](screenshots/jewelry-rg-pave-result.webp)
### Pavé Stone Calculator
<!-- verified-youtube-inline -->

- [Pavé Stone Calculator](https://www.youtube.com/watch?v=CNhamszf1LM)

<!-- /verified-youtube-inline -->


`rg_pave` · Geometric Packing Estimate

**Inputs and controls:** Zone L (mm) · Zone W (mm) · Melee Ø (mm) · Bead Gap (mm) · Melee Carat (ct)

**Outputs:** Estimated Stone Count · Estimated Pavé TCW · Pavé Zone Area · Center-to-Center Pitch

**Starting values from the form:** Zone L (mm) = 18.0 · Zone W (mm) = 4.0 · Melee Ø (mm) = 1.3 · Bead Gap (mm) = 0.25 · Melee Carat (ct) = 0.01

**Worked benchmark.** Flat 12 × 6 mm zone, 1.5 mm melee and 0.25 mm gap → **6 stones in each full row**. Application result pending capture.

**Default result observation.** 33 stones (3 staggered row(s)) · Estimated Pavé TCW · 0.33 ct · Pavé Zone Area · 72.0 mm² (18.0 × 4.0 mm) · Center-to-Center Pitch · 1.55 mm (row spacing 1.34 mm)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#rg-pave).

[Actual Standard screenshot](screenshots/jewelry-rg-pave.webp)

<a id="rg-channel"></a>

[Captured result panel](screenshots/jewelry-rg-channel-result.webp)

[Captured result panel](screenshots/jewelry-rg-channel-result.webp)
### Channel Setting Calculator
<!-- verified-youtube-inline -->

- [Channel Setting Calculator](https://www.youtube.com/watch?v=nTb-XRWSnks)

<!-- /verified-youtube-inline -->


`rg_channel` · Geometric Estimate

**Inputs and controls:** Channel L (mm) · Stone L (mm) · Clearance (mm) · Carat/Stone (ct)

**Outputs:** Stone Count · Estimated TCW · Occupied Channel Length · Residual End Gap

**Starting values from the form:** Channel L (mm) = 22.0 · Stone L (mm) = 2.5 · Clearance (mm) = 0.1 · Carat/Stone (ct) = 0.10

**Worked benchmark.** Channel 20 mm, stones 2.0 mm and clearance 0.1 mm → **9 stones**. Application result pending capture.

**Default result observation.** 8 stones · Estimated TCW · 0.80 ct · Occupied Channel Length · 20.80 mm of 22.00 mm · Residual End Gap · 1.20 mm (adjust channel length or stone size!)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#rg-channel).

[Actual Standard screenshot](screenshots/jewelry-rg-channel.webp)

<a id="rg-bezel"></a>

[Captured result panel](screenshots/jewelry-rg-bezel-result.webp)

[Captured result panel](screenshots/jewelry-rg-bezel-result.webp)
### Bezel Metal Calculator
<!-- verified-youtube-inline -->

- [Bezel Metal Calculator](https://www.youtube.com/watch?v=Ie35_zemsJ4)

<!-- /verified-youtube-inline -->


`rg_bezel` · Exact Neutral-Axis Strip Formula

**Inputs and controls:** Stone L/Ø (mm) · Stone W (mm) · Bezel Height (mm) · Strip Thick (mm) · Alloy Density (g/cm³) · Oval / Fancy · Round Stone

**Outputs:** Stone Girdle Perimeter · Required Blank Strip Length · Strip Dimensions · Estimated Bezel Strip Weight

**Starting values from the form:** Stone L/Ø (mm) = 8.0 · Stone W (mm) = 6.0 · Bezel Height (mm) = 2.5 · Strip Thick (mm) = 0.6 · Alloy Density (g/cm³) = 15.58

**Worked benchmark.** Round stone 8 mm, strip thickness 0.4 mm → **26.389378 mm strip length**. Application result pending capture.

**Default result observation.** 22.10 mm · Required Blank Strip Length · 23.99 mm (includes +π·t = +1.88 mm bending allowance) · Strip Dimensions · 23.99 × 2.50 × 0.60 mm · Estimated Bezel Strip Weight · 0.561 g

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#rg-bezel).

## Manufacturing

[Actual Standard screenshot](screenshots/jewelry-rg-bezel.webp)

<a id="mf-wire-weight"></a>

[Captured result panel](screenshots/jewelry-mf-wire-weight-result.webp)

[Captured result panel](screenshots/jewelry-mf-wire-weight-result.webp)
### Wire Weight Calculator
<!-- verified-youtube-inline -->

- [Wire Weight Calculator](https://www.youtube.com/watch?v=-E46_axiohk)

<!-- /verified-youtube-inline -->


`mf_wire_weight` · Exact Geometric Formula

**Inputs and controls:** Dim A / Ø (mm) · Dim B (mm) · Length (mm) · Density (g/cm³) · Round, Square, Rectangular, Half-Round, Oval

**Outputs:** Wire Weight · Cross-Section Area ($profile) · Length · Metal Volume

**Starting values from the form:** Dim A / Ø (mm) = 1.5 · Dim B (mm) = 1.0 · Length (mm) = 100 · Density (g/cm³) = 15.58

**Worked benchmark.** Round wire 1 mm diameter and 100 mm length, density 10.49 g/cm³ → **0.82388267 g**. Application result pending capture.

**Default result observation.** 2.753 g (1.770 dwt) · Cross-Section Area (Round) · 1.767 mm² · Length · 100.0 mm (3.94 in) · Metal Volume · 0.1767 cm³

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#mf-wire-weight).

[Actual Standard screenshot](screenshots/jewelry-mf-wire-weight.webp)

<a id="mf-wire-gauge"></a>

[Captured result panel](screenshots/jewelry-mf-wire-gauge-result.webp)

[Captured result panel](screenshots/jewelry-mf-wire-gauge-result.webp)
### Wire Gauge Converter
<!-- verified-youtube-inline -->

- [Wire Gauge Converter](https://www.youtube.com/watch?v=sfJvJTUMqgM)

<!-- /verified-youtube-inline -->


`mf_wire_gauge` · Exact ASTM B258 / BSI SWG

**Inputs and controls:** Wire Dimension (selected unit) · AWG, SWG, mm, in

**Outputs:** Millimeters · Inches · Nearest American Wire Gauge (AWG / B&S) · Nearest British Standard Wire Gauge (SWG) · Round Cross-Section Area

**Starting values from the form:** Wire Dimension (selected unit) = 18

**Worked benchmark.** AWG 20 → **0.81182097 mm nominal diameter**. Application result pending capture.

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#mf-wire-gauge).

[Actual Standard screenshot](screenshots/jewelry-mf-wire-gauge.webp)

<a id="mf-sheet-weight"></a>

[Captured result panel](screenshots/jewelry-mf-sheet-weight-result.webp)

[Captured result panel](screenshots/jewelry-mf-sheet-weight-result.webp)
### Sheet Metal Weight Calculator
<!-- verified-youtube-inline -->

- [Sheet Metal Weight Calculator](https://www.youtube.com/watch?v=f4lTg3iFYiY)

<!-- /verified-youtube-inline -->


`mf_sheet_weight` · Exact Geometric Formula

**Inputs and controls:** Length (mm) · Width (mm) · Thick (mm) · Density (g/cm³)

**Outputs:** Sheet Weight · Area (one side) · Volume

**Starting values from the form:** Length (mm) = 50 · Width (mm) = 20 · Thick (mm) = 1.0 · Density (g/cm³) = 15.58

**Worked benchmark.** Sheet 20 × 10 × 1 mm, density 10.49 g/cm³ → **2.098 g**. Application result pending capture.

**Default result observation.** 15.580 g (10.02 dwt) · Sheet Weight · 15.580 g (0.5009 ozt) · Area (one side) · 10.00 cm² · Volume · 1.0000 cm³

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#mf-sheet-weight).

[Actual Standard screenshot](screenshots/jewelry-mf-sheet-weight.webp)

<a id="mf-tube-weight"></a>

[Captured result panel](screenshots/jewelry-mf-tube-weight-result.webp)

[Captured result panel](screenshots/jewelry-mf-tube-weight-result.webp)
### Metal Tube Weight Calculator
<!-- verified-youtube-inline -->

- [Metal Tube Weight Calculator](https://www.youtube.com/watch?v=WHetOZy6Hrg)

<!-- /verified-youtube-inline -->


`mf_tube_weight` · Exact Geometric Formula

**Inputs and controls:** Outer Ø (mm) · Wall (mm) · Length (mm) · Density (g/cm³)

**Outputs:** Tube Weight · Inner Diameter (ID) · Annular Wall Area · Metal Volume

**Starting values from the form:** Outer Ø (mm) = 4.0 · Wall (mm) = 0.5 · Length (mm) = 100 · Density (g/cm³) = 15.58

**Worked benchmark.** Outer diameter 8 mm, wall 1 mm, length 20 mm, density 10.49 g/cm³ → **4.613743 g**. Application result pending capture.

**Default result observation.** 8.566 g (5.508 dwt) · Inner Diameter (ID) · 3.00 mm · Annular Wall Area · 5.498 mm² · Metal Volume · 0.5498 cm³

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#mf-tube-weight).

[Actual Standard screenshot](screenshots/jewelry-mf-tube-weight.webp)

<a id="mf-wax-to-metal"></a>

[Captured result panel](screenshots/jewelry-mf-wax-to-metal-result.webp)

[Captured result panel](screenshots/jewelry-mf-wax-to-metal-result.webp)
### Wax-to-Metal Calculator
<!-- verified-youtube-inline -->

- [Wax-to-Metal Calculator](https://www.youtube.com/watch?v=NC5xtav-yxQ)

<!-- /verified-youtube-inline -->


`mf_wax_to_metal` · Exact Density Ratio + Button

**Inputs and controls:** Wax/Resin (g) · Wax ρ · Metal ρ · Button (g)

**Outputs:** Casting + Sprue Metal Needed · Casting Button Reserve (user-defined) · Total Crucible Metal Charge · Wax / Resin Volume

**Starting values from the form:** Wax/Resin (g) = 1.2 · Wax ρ = 0.98 · Metal ρ = 15.58 · Button (g) = 8.0

**Worked benchmark.** 2 g wax, densities 0.95 and 15 g/cm³, plus 8 g reserve → **39.578947 g total metal charge**. Application result pending capture.

**Default result observation.** 19.08 g (ratio ×15.90) · Casting Button Reserve (user-defined) · +8.00 g · Total Crucible Metal Charge · 27.08 g (17.41 dwt) · Wax / Resin Volume · 1.224 cm³

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#mf-wax-to-metal).

[Actual Standard screenshot](screenshots/jewelry-mf-wax-to-metal.webp)

<a id="mf-casting-shrink"></a>

[Captured result panel](screenshots/jewelry-mf-casting-shrink-result.webp)

[Captured result panel](screenshots/jewelry-mf-casting-shrink-result.webp)
### Casting Shrinkage Calculator
<!-- verified-youtube-inline -->

- [Casting Shrinkage Calculator](https://www.youtube.com/watch?v=mEq05KeAXhg)

<!-- /verified-youtube-inline -->


`mf_casting_shrink` · User-Defined Linear Scaling

**Inputs and controls:** Target Finished Dimension (mm) · Shop Measured Linear Shrinkage (%)

**Outputs:** Target Finished Dimension · Required Pre-Shrinkage CAD / Master · Applied Linear Shrinkage (user-defined) · Equivalent Volumetric Shrinkage

**Starting values from the form:** Target Finished Dimension (mm) = 17.35 · Shop Measured Linear Shrinkage (%) = 2.5

**Worked benchmark.** 20 mm finished size, 2% linear shrinkage → **20.408163 mm master**. Application result pending capture.

**Default result observation.** 17.350 mm · Required Pre-Shrinkage CAD / Master · 17.795 mm · Applied Linear Shrinkage (user-defined) · 2.50 % · Equivalent Volumetric Shrinkage · 7.31 %

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#mf-casting-shrink).

[Actual Standard screenshot](screenshots/jewelry-mf-casting-shrink.webp)

<a id="mf-casting-yield"></a>

[Captured result panel](screenshots/jewelry-mf-casting-yield-result.webp)

[Captured result panel](screenshots/jewelry-mf-casting-yield-result.webp)
### Casting Yield Calculator
<!-- verified-youtube-inline -->

- [Casting Yield Calculator](https://www.youtube.com/watch?v=N904I8pv_Fg)

<!-- /verified-youtube-inline -->


`mf_casting_yield` · Exact Mass Balance

**Inputs and controls:** Total Crucible Metal Charge (g) · Finished Castings Weight (g) · Recoverable Sprue + Button (g)

**Outputs:** Finished Castings Yield · Recoverable Sprues & Button · Process / Polishing / Grinding Loss

**Starting values from the form:** Total Crucible Metal Charge (g) = 35.0 · Finished Castings Weight (g) = 18.5 · Recoverable Sprue + Button (g) = 15.8

**Worked benchmark.** 40 g charge, 28 g castings, 10 g recoverable sprue → **70 % yield**. Application result pending capture.

**Default result observation.** 52.9% Net Yield · 0.70 g Unrecovered (2.00%) · Finished Castings Yield · 18.50 g (52.9%) · Recoverable Sprues & Button · 15.80 g (45.1%) · Process / Polishing / Grinding Loss · 0.70 g (2.00%)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#mf-casting-yield).

[Actual Standard screenshot](screenshots/jewelry-mf-casting-yield.webp)

<a id="mf-metal-volume"></a>

[Captured result panel](screenshots/jewelry-mf-metal-volume-result.webp)

[Captured result panel](screenshots/jewelry-mf-metal-volume-result.webp)
### Metal Volume Calculator
<!-- verified-youtube-inline -->

- [Metal Volume Calculator](https://www.youtube.com/watch?v=6T3AFGpNctY)

<!-- /verified-youtube-inline -->


`mf_metal_volume` · Exact Physical Relation

**Inputs and controls:** Alloy Density (g/cm³) · Mass (g) → Volume (cm³) · Volume (cm³) → Mass (g) · Metal Mass (g) · Metal Volume (cm³)

**Outputs:** Metal Mass · Volume (cm³ / mL) · Volume (mm³ — CAD output) · Density Used

**Starting values from the form:** Alloy Density (g/cm³) = 15.58

**Worked benchmark.** Mass 15 g and density 15 g/cm³ → **1 cm³**. Application result pending capture.

**Default result observation.** 8.000 g · Volume (cm³ / mL) · 0.5135 cm³ · Volume (mm³ — CAD output) · 513.5 mm³ · Density Used · 15.58 g/cm³

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#mf-metal-volume).

[Actual Standard screenshot](screenshots/jewelry-mf-metal-volume.webp)

<a id="mf-jump-ring"></a>

[Captured result panel](screenshots/jewelry-mf-jump-ring-result.webp)

[Captured result panel](screenshots/jewelry-mf-jump-ring-result.webp)
### Jump Ring Calculator
<!-- verified-youtube-inline -->

- [Jump Ring Calculator](https://www.youtube.com/watch?v=mqfFKjLP4lc)

<!-- /verified-youtube-inline -->


`mf_jump_ring` · Exact Mandrel & Aspect Ratio

**Inputs and controls:** Mandrel ID (mm) · Wire Ø (mm) · Ring Count · Density (g/cm³)

**Outputs:** Aspect Ratio (AR = ID / Wire Ø) · Outer Ring Diameter (OD) · Wire per Single Ring (Neutral Axis) · Total Wire Needed ($ringCount rings) · Estimated Metal Weight

**Starting values from the form:** Mandrel ID (mm) = 5.0 · Wire Ø (mm) = 1.2 · Ring Count = 50 · Density (g/cm³) = 15.58

**Worked benchmark.** 10 rings, inside diameter 5 mm and wire diameter 1 mm → **188.49556 mm wire before cut losses**. Application result pending capture.

**Default result observation.** 7.40 mm · Wire per Single Ring (Neutral Axis) · 19.48 mm · Total Wire Needed (50 rings) · 973.9 mm (97.4 cm) · Estimated Metal Weight · 17.161 g (0.3432 g/ring)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#mf-jump-ring).

[Actual Standard screenshot](screenshots/jewelry-mf-jump-ring.webp)

<a id="mf-material-cost"></a>

[Captured result panel](screenshots/jewelry-mf-material-cost-result.webp)

[Captured result panel](screenshots/jewelry-mf-material-cost-result.webp)
### Material Cost Calculator
<!-- verified-youtube-inline -->

- [Material Cost Calculator](https://www.youtube.com/watch?v=JbZ36wnAg1k)

<!-- /verified-youtube-inline -->


`mf_material_cost` · Commercial Costing

**Inputs and controls:** Metal (g) · Price/g · Loss % · Gems Cost · Findings · Labor hrs · Rate/hr · Overhead · Currency selection

**Outputs:** Precious Metal · Gemstones & Melee · Findings / Chain / Setting Parts · Bench labor (hours × hourly rate) · Overhead / Assay / Packaging · Total Landed Cost

**Starting values from the form:** Metal (g) = 6.5 · Price/g = 68 · Loss % = 8 · Gems Cost = 320 · Findings = 25 · Labor hrs = 3.5 · Rate/hr = 65 · Overhead = 40

**Worked benchmark.** 5 g at USD 10/g, 10% loss allowance, USD 20 gems, USD 5 findings, 2 h at USD 30 and USD 10 overhead → **150 USD total cost**. Application result pending capture.

**Default result observation.** USD 25.00 · Bench Labor (3.5 h × USD 65.00) · USD 227.50 · Overhead / Assay / Packaging · USD 40.00 · Total Landed Cost · USD 1089.86

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#mf-material-cost).

[Actual Standard screenshot](screenshots/jewelry-mf-material-cost.webp)

<a id="mf-jewelry-pricing"></a>

[Captured result panel](screenshots/jewelry-mf-jewelry-pricing-result.webp)

[Captured result panel](screenshots/jewelry-mf-jewelry-pricing-result.webp)
### Jewelry Pricing Calculator
<!-- verified-youtube-inline -->

- [Jewelry Pricing Calculator](https://www.youtube.com/watch?v=qLezFN6IpRQ)

<!-- /verified-youtube-inline -->


`mf_jewelry_pricing` · Exact Markup vs. Gross Margin

**Inputs and controls:** Total Unit Landed Cost · Wholesale Mult. · Retail Mult. · Currency selection

**Outputs:** Wholesale Price · Retail Price · Direct-to-Consumer vs. Cost · Key Distinction

**Starting values from the form:** Total Unit Landed Cost = 450 · Wholesale Mult. = 1.5 · Retail Mult. = 2.2

**Worked benchmark.** Cost USD 100 and wholesale multiplier 1.5 → **150 USD wholesale**. Application result pending capture.

**Default result observation.** USD 675.00 (Markup 50.0% · Gross Margin 33.3%) · Retail Price (×2.20 over WS) · USD 1485.00 (Retailer Gross Margin 54.5%) · Direct-to-Consumer vs. Cost · Markup 230.0% · Gross Margin 69.7% · Key Distinction · 100% Markup (×2.0) = 50.0% Gross Margin; never confuse Markup% with Margin%.

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#mf-jewelry-pricing).

## Plating & Surface Treatments

[Actual Standard screenshot](screenshots/jewelry-mf-jewelry-pricing.webp)

<a id="pl-thickness-conv"></a>

[Captured result panel](screenshots/jewelry-pl-thickness-conv-result.webp)

[Captured result panel](screenshots/jewelry-pl-thickness-conv-result.webp)
### Coating Thickness Converter
<!-- verified-youtube-inline -->

- [Coating Thickness Converter](https://www.youtube.com/watch?v=2ivW9_bCEQw)

<!-- /verified-youtube-inline -->


`pl_thickness_conv` · Exact Unit Conversion

**Inputs and controls:** Coating Thickness (selected unit) · µm, nm, mm, µin

**Outputs:** Microns (µm) · Nanometers (nm) · Millimeters (mm) · Microinches (µin / millionths of an inch) · Regulatory Context (US FTC)

**Starting values from the form:** Coating Thickness (selected unit) = 2.5

**Worked benchmark.** 0.5 µm → **5e-05 cm**. Application result pending capture.

**Default result observation.** 2500.0 · Millimeters (mm) · 0.002500 · Microinches (µin / millionths of an inch) · 98.43 · Regulatory Context (US FTC) · ≥2.5 µm (≈100 µin): Meets US FTC minimum thickness for Heavy Gold Electroplate / Vermeil (if ≥10K over sterling).

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pl-thickness-conv).

[Actual Standard screenshot](screenshots/jewelry-pl-thickness-conv.webp)

<a id="pl-metal-qty"></a>

[Captured result panel](screenshots/jewelry-pl-metal-qty-result.webp)

[Captured result panel](screenshots/jewelry-pl-metal-qty-result.webp)
### Plating Metal Quantity Estimator
<!-- verified-youtube-inline -->

- [Plating Metal Quantity Estimator](https://www.youtube.com/watch?v=BkLZrIOetJ8)

<!-- /verified-youtube-inline -->


`pl_metal_qty` · Exact Geometric Film Mass

**Inputs and controls:** Surface Area (cm²) · Target Coating Thickness (µm) · Plating Metal Density (g/cm³)

**Outputs:** Theoretical Deposited Metal Mass · Deposited Film Volume · Coverage Rate

**Starting values from the form:** Surface Area (cm²) = 10.0 · Target Coating Thickness (µm) = 0.5 · Plating Metal Density (g/cm³) = 12.41

**Worked benchmark.** Area 10 cm², thickness 0.5 µm, density 12.41 g/cm³ → **0.006205 g deposited**. Application result pending capture.

**Default result observation.** 6.2 mg @ 0.50 µm · Theoretical Deposited Metal Mass · 6.205 mg (0.00621 g) · Deposited Film Volume · 0.5000 mm³ · Coverage Rate · 0.621 mg/cm²

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pl-metal-qty).

[Actual Standard screenshot](screenshots/jewelry-pl-metal-qty.webp)

<a id="pl-surface-area"></a>

[Captured result panel](screenshots/jewelry-pl-surface-area-result.webp)

[Captured result panel](screenshots/jewelry-pl-surface-area-result.webp)
### Surface Area Estimator
<!-- verified-youtube-inline -->

- [Surface Area Estimator](https://www.youtube.com/watch?v=0CiUjMMsMD0)

<!-- /verified-youtube-inline -->


`pl_surface_area` · Geometric Estimate

**Inputs and controls:** Dim 1 (mm) · Dim 2 (mm) · Dim 3 (mm) · Complexity × · Ring Band (ID, W, T

**Outputs:** Estimated Surface Area (cm²) · Electroplating Area (dm²) · Surface Area (mm²) · Applied Complexity Factor

**Starting values from the form:** Dim 1 (mm) = 17.35 · Dim 2 (mm) = 4.0 · Dim 3 (mm) = 1.8 · Complexity × = 1.2

**Worked benchmark.** Sphere diameter 10 mm, complexity 1 → **3.1415927 cm² ideal surface area**. Application result pending capture.

**Default result observation.** 8.37 cm² · Electroplating Area (dm²) · 0.0837 dm² (1 dm² = 100 cm²) · Surface Area (mm²) · 837.4 mm² · Applied Complexity Factor · ×1.20

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pl-surface-area).

[Actual Standard screenshot](screenshots/jewelry-pl-surface-area.webp)

<a id="pl-material-cost"></a>

[Captured result panel](screenshots/jewelry-pl-material-cost-result.webp)

[Captured result panel](screenshots/jewelry-pl-material-cost-result.webp)
### Theoretical Plating Material Cost Calculator
<!-- verified-youtube-inline -->

- [Theoretical Plating Material Cost Calculator](https://www.youtube.com/watch?v=Y7_XJJpHeuI)

<!-- /verified-youtube-inline -->


`pl_material_cost` · Theoretical Material Cost Only

**Inputs and controls:** Area (cm²) · Thickness (µm) · Metal ρ · Metal Cost / g · Drag-Out / Rack Allowance (%) · Currency selection

**Outputs:** Theoretical Deposited Mass · Allowance for Drag-Out / Rack · Theoretical Metal Cost

**Starting values from the form:** Area (cm²) = 10.0 · Thickness (µm) = 0.5 · Metal ρ = 12.41 · Metal Cost / g = 210 · Drag-Out / Rack Allowance (%) = 15

**Worked benchmark.** 10 cm², 0.5 µm, 12.41 g/cm³, 15% allowance and USD 210/g → **1.4985075 USD theoretical material cost**. Application result pending capture.

**Default result observation.** USD 1.499 (7.14 mg metal) · Theoretical Deposited Mass · 6.205 mg · Allowance for Drag-Out / Rack (+15%) · 7.136 mg total · Theoretical Metal Cost · USD 1.499

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pl-material-cost).

[Actual Standard screenshot](screenshots/jewelry-pl-material-cost.webp)

<a id="pl-current-density"></a>

[Captured result panel](screenshots/jewelry-pl-current-density-result.webp)

[Captured result panel](screenshots/jewelry-pl-current-density-result.webp)
### Electroplating Current Density Calculator
<!-- verified-youtube-inline -->

- [Electroplating Current Density Calculator](https://www.youtube.com/watch?v=JDZYdVM0RXQ)

<!-- /verified-youtube-inline -->


`pl_current_density` · Exact Electrical Formula

**Inputs and controls:** Immersed Surface Area (cm²) · Current (A) → Density (A/dm²) · Target Density (A/dm²) → Amps · DC Current (Amps) · Target Current Density (A/dm²)

**Outputs:** Current Density (A/dm²) · Current Density (A/ft² · ASF) · Total DC Current (I) · Immersed Cathode Area

**Starting values from the form:** Immersed Surface Area (cm²) = 10.0

**Worked benchmark.** 1 A over 20 cm² of immersed area → **5 A/dm²**. Application result pending capture.

**Default result observation.** 5.000 A/dm² · Current Density (A/ft² · ASF) · 46.45 ASF · Total DC Current (I) · 0.500 A · Immersed Cathode Area · 10.00 cm² (0.1000 dm²)

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pl-current-density).

[Actual Standard screenshot](screenshots/jewelry-pl-current-density.webp)

<a id="pl-deposition-time"></a>

[Captured result panel](screenshots/jewelry-pl-deposition-time-result.webp)

[Captured result panel](screenshots/jewelry-pl-deposition-time-result.webp)
### Theoretical Electroplating Deposition Time Calculator
<!-- verified-youtube-inline -->

- [Theoretical Electroplating Deposition Time Calculator](https://www.youtube.com/watch?v=q5bvFetZ6cY)

<!-- /verified-youtube-inline -->


`pl_deposition_time` · Faraday's Law of Electrolysis

**Inputs and controls:** Area (cm²) · Thick (µm) · ρ (g/cm³) · Molar Mass · Valence n · DC Current (A) · Efficiency η (%)

**Outputs:** Theoretical Deposition Time · Target Deposited Metal Mass · Electrochemical Equivalent (ECE) · Cathode Current Efficiency (η)

**Starting values from the form:** Area (cm²) = 10.0 · Thick (µm) = 0.5 · ρ (g/cm³) = 12.41 · Molar Mass = 102.9055 · Valence n = 3 · DC Current (A) = 0.5 · Efficiency η (%) = 80

**Worked benchmark.** 10 cm², 0.5 µm, 12.41 g/cm³, 102.9055 g/mol, n = 3, 0.5 A, 80% efficiency → **43.634073 seconds, theoretical**. Application result pending capture.

**Default result observation.** 43.6 seconds (0.73 minutes) · Target Deposited Metal Mass · 6.205 mg · Electrochemical Equivalent (ECE) · 0.3555 mg/C (M=102.91, n=3) · Cathode Current Efficiency (η) · 80.0% at 0.500 A

**Formula and limits:** [See the calculation reference](SCIENTIFIC_FORMULA_REFERENCE.md#pl-deposition-time).
[Actual Standard screenshot](screenshots/jewelry-pl-deposition-time.webp)
[Actual Standard screenshot](screenshots/jewelry-pl-deposition-time.webp)
[Actual Standard screenshot](screenshots/jewelry-pl-deposition-time.webp)
[Actual Standard screenshot](screenshots/jewelry-pl-deposition-time.webp)
[Actual Standard screenshot](screenshots/jewelry-pl-deposition-time.webp)
[Actual Standard screenshot](screenshots/jewelry-pl-deposition-time.webp)
[Actual Standard screenshot](screenshots/jewelry-pl-deposition-time.webp)
[Actual Standard screenshot](screenshots/jewelry-pl-deposition-time.webp)
[Actual Standard screenshot](screenshots/jewelry-pl-deposition-time.webp)
[Actual Standard screenshot](screenshots/jewelry-pl-deposition-time.webp)
[Actual Standard screenshot](screenshots/jewelry-pl-deposition-time.webp)
[Actual Standard screenshot](screenshots/jewelry-pl-deposition-time.webp)
[Actual Standard screenshot](screenshots/jewelry-pl-deposition-time.webp)
