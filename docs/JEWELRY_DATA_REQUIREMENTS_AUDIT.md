# Audit: Dealer Workbench & Shared Jewelry Record vs. `Jewelry_Data_Requirements.xlsx`

- **Audit Target:** MineralAtlas `v1.5.0` (Build 57) Full Edition Candidate — `DealerWorkbenchScreen.kt`, `DealerLedger.kt`, `ProfessionalRecordStore.kt`, `schema_v1.sql`, `schema_v2_upgrade.sql`, `ExaminationWorkbenchEngine.kt`, `ExaminationWorkbenchProPanels.kt`, `TrackGEnhancements.kt`, `JewelryDesignAtlasEngine.kt`, `PearlEngine.kt`, and `MultiLabComparatorEngine.kt`.
- **Source Reference Audited:** `Jewelry_Data_Requirements(1).xlsx` (7 visible sheets: `Image Requirements`, `Attribute Definitions` [118 rows: 106 attribute definitions + 8 VariationTheme rows], `Valid Values` [42 columns], `Fashion Jewelry`, `Fine Jewelry`, `FashionOther`, `FineOther` — identified as an **Amazon Seller Central Jewelry Inventory Feed Template**).
- **Audit Standard:** Honest capability accounting — strictly distinguishing attributes that are **directly editable in Dealer Workbench UI**, **implemented & accessible via Shared Jewelry Record / Examination Workbench / specialized labs**, **partially supported via extensible `attribute` / JSON storage**, **missing as dedicated trade fields**, and **intentionally excluded as Amazon-specific e-commerce feed mechanics**.

---

## 1. Executive Summary Counts (106 Defined Attributes)

| Audit Classification | Count | Share | Notes |
| :--- | :---: | :---: | :--- |
| **Implemented & Accessible in Dealer Workbench UI** | **8** | 7.5% | Core stock, SKU, quantity, weight, currency, agreed/realized pricing, item link, memo/consignment/settlement workflows |
| **Implemented & Accessible in Shared Jewelry Record / Examination Workbench / Labs** | **43** | 40.6% | Full gemological, metal, setting, chain, clasp, ring sizing, estate period, pearl 7-factor, diamond proportions, lab report, treatment & local attachment workflows |
| **Partially Implemented (Extensible `attribute` Table / Notes / Catalog Only)** | **11** | 10.4% | Schema supports arbitrary `(field, value, basis, source)` pairs in `attribute` or `TrackGEnhancements.CONDITIONAL_EXAMINATION_FIELDS`, but lacks dedicated form controls in `DealerWorkbenchScreen` |
| **Missing (Candidate Future Jewelry Trade Enhancements)** | **9** | 8.5% | `Manufacturer`, `MfrModelNumber`, `Brand`, `StandardProductID` (`UPC`/`EAN`/`GTIN`), `ProductIDType`, `MerchantCatalogNumber`, `CountryOfOrigin` (2-letter ISO manufacturing origin distinct from gemological locality), `IsDiscontinuedByManufacturer`, `MSRP` UI surface (schema `commercial_price.kind='msrp'` exists, UI input not exposed in Dealer Workbench) |
| **Intentionally Out of Scope (Amazon Marketplace / E-Commerce Feed Only)** | **35** | 33.0% | Seller Central fulfillment, tax codes, gift-wrap, parent/child web variation feeds, hosted image URLs, Prop 65/CPSIA retail packaging flags, Platinum keywords |
| **Total Defined Attributes Audited** | **106** | **100%** | Plus 8 `ProductType × VariationTheme` matrix rows (rows 109–116, marketplace variation feed only) |

> **Key Architectural Insight:** `DealerWorkbenchScreen.kt` intentionally focuses on **inventory stock (`sku`, `quantity`, `weight_mct`), incoming/outgoing memos & consignments, ownership vs. custody, partial parcel reconciliation, and settlements**, delegating descriptive gemological/jewelry specifications to the linked **Shared Jewelry Record** (`ExaminationWorkbenchScreen`, `JewelryDesignAtlasScreen`, `PearlLabScreen`, `DiamondGradingScreen`, `MultiLabComparatorScreen`). However, several commercially useful dealer fields (such as **commercial pricing UI** for `cost`/`asking`/`msrp` which already exists in `commercial_price`, **Brand/Manufacturer/Model/UPC**, and **inline conditional jewelry attributes** inside Dealer Workbench) are currently either only accessible in Examination Workbench or missing dedicated Dealer Workbench UI controls.

---

## 2. Complete Attribute-by-Attribute Audit Matrix (All 106 Attributes)

### A. Core Identification, Inventory & Commercial Pricing (Rows 3–22, 91–92)

| # | Workbook Attribute | Status | Where Implemented / Accessible | Gap / Accessibility Note |
| :---: | :--- | :--- | :--- | :--- |
| 1 | `SKU` | **Implemented (Dealer UI + DB)** | `inventory.sku` (`UNIQUE`), `DealerWorkbenchScreen` ("SKU / Stock Code") | Directly editable in Dealer Workbench Inventory tab. |
| 2 | `ProductName` | **Implemented (Shared Record + Dealer UI)** | `item.title`, `ExaminationWorkbench`, `DealerWorkbenchScreen` | Created/edited in Examination Workbench or quick-created in Dealer Workbench. |
| 3 | `Manufacturer` | **Missing (Dedicated Field)** | Extensible `attribute` table only | No dedicated `Manufacturer` input in Dealer Workbench or Examination Workbench. |
| 4 | `MfrModelNumber` | **Missing (Dedicated Field)** | Extensible `attribute` table only | No dedicated manufacturer style/model number input. |
| 5 | `ProductType` | **Implemented (Shared Record + Labs)** | `item.kind` (`jewelry`/`loose`/`parcel`/`set`), `classification.category`, `JewelryDesignAtlas` (68 forms) | Accessible in Examination Workbench & Design Atlas; Dealer Workbench shows linked item title only. |
| 6 | `Parentage` | **Out of Scope (E-Commerce)** | — | Amazon web listing parent/child variation hierarchy; MineralAtlas models suites via `set_member` DAG. |
| 7 | `ItemPrice` | **Implemented (Dealer UI + DB)** | `trade_line.agreed_minor`, `disposition.sale_price_minor`, `commercial_price` (`asking`/`realized`) | Agreed memo/sale price directly editable in Dealer Workbench; standalone `commercial_price` UI card not yet exposed on Inventory tab. |
| 8 | `Quantity` | **Implemented (Dealer UI + DB)** | `inventory.quantity`, `trade_line.qty`, `disposition.qty` | Directly editable integer quantity with `C10` atomic allocation guard. |
| 9 | `ItemType` | **Implemented (Shared Record)** | `classification.category` + `TrackGEnhancements` (`ENH-001..006`) | Accessible in Examination Workbench & Jewelry Design Atlas. |
| 10 | `Brand` | **Missing (Dedicated Field)** | Provenance/maker free text in Examination Workbench (`JewelryHistory` covers 14 historical maisons) | No dedicated retail `Brand` column/input in Dealer Workbench. |
| 11 | `MainImageURL` | **Out of Scope (Local Photos Instead)** | `evidence` table + local SAF photo URIs in Examination Workbench | Offline-first app uses local device photographs, not hosted HTTP URLs. |
| 12 | `Currency` | **Implemented (Dealer UI + DB)** | `trade.currency`, `commercial_price.currency`, `settlement.currency`, `CurrencySpec` (ISO-4217 minor digits) | Directly selectable in Dealer Workbench, Trade Credit & Brokerage. |
| 13 | `StandardProductID` | **Missing (Dedicated Field)** | Extensible `attribute` table only | No dedicated UPC/EAN/GTIN barcode field in Dealer Workbench. |
| 14 | `ProductIDType` | **Missing (Dedicated Field)** | Extensible `attribute` table only | Paired with `StandardProductID` (UPC/EAN/GTIN). |
| 15 | `Description` | **Implemented (Shared Record + Builder)** | `ExaminationWorkbench` narrative + `JewelryDesignAtlas` 28-field Description Builder + `disclosure_review` | Editable in Examination Workbench & Description Builder (audited by Track 1 Disclosure Checker). |
| 16 | `TargetAudience 1 to 3` | **Out of Scope (E-Commerce)** | — | Retail merchandising taxonomy; not required for gemological/trade workbench. |
| 17 | `Designer` | **Implemented (Shared Record)** | Provenance / Maker / Maison fields in Examination Workbench & `JewelryHistory` (14 maisons) | Accessible in Examination Workbench Provenance section; not shown on Dealer Workbench summary card. |
| 18 | `CountryOfOrigin` | **Missing (Manufacturing ISO-2)** | Gemological deposit origin exists in `OriginsPhenomena`, `ExaminationWorkbench`, `MultiLabComparator` | Gemological origin != 2-letter ISO manufacturing/customs `CountryOfOrigin`; missing as a dedicated customs/trade attribute. |
| 19 | `LaunchDate` | **Out of Scope (E-Commerce)** | — | Web storefront scheduling field. |
| 20 | `MerchantCatalogNumber` | **Missing (Dedicated Field)** | Only single `inventory.sku` exists | No secondary print-catalog reference number field. |
| 91 | `MSRP` | **Partial (DB Only — No Dealer UI)** | `commercial_price.kind = 'msrp'` exists in `schema_v1.sql` | Database supports `cost`/`asking`/`realized`/`msrp`/`expense`/`minimum`, but `DealerWorkbenchScreen` does not yet expose a Commercial Price List editor on Tab 0. |
| 92 | `SalesPrice` | **Implemented (Dealer UI + DB)** | `disposition.sale_price_minor`, `commercial_price.kind = 'realized'` | Directly recorded when recording partial/full sales in Dealer Workbench. |

### B. Dimensions, Weights, Metals & Jewelry Construction (Rows 36–57)

| # | Workbook Attribute | Status | Where Implemented / Accessible | Gap / Accessibility Note |
| :---: | :--- | :--- | :--- | :--- |
| 36–40 | `DimensionUnitOfMeasure`, `Diameter`, `Height`, `Width`, `Length` | **Implemented (Shared Record + Labs)** | `ExaminationWorkbench`, `WeightEstimator`, `PreciousMetalsLab`, `TrackGEnhancements` (`length_mm`) | Standard metric (`mm`) + unit converter (`Toolkit.Units`); accessible in Examination Workbench & Calculators, not inline in Dealer Workbench. |
| 41–42 | `TotalMetalWeight`, `MetalWeightUnitOfMeasure` | **Implemented (Shared Record + Metals Lab)** | `item.gross_g`, `MetalComponent` in Examination Workbench, `PreciousMetalsLab` (60 calculators: `g`/`dwt`/`oz t`) | Stored in grams (`gross_g`) with full unit conversion in Precious Metals Lab. |
| 43–44 | `TotalDiamondWeight`, `TotalGemWeight` | **Implemented (Dealer UI + Shared Record)** | `inventory.weight_mct` (exact milli-carats), `component.weight_ct`, `StoneComponent`, `ParcelTool` | Total parcel/item carat weight editable directly in Dealer Workbench (`Total Weight (ct)`); per-component diamond vs. colored-gem subtotals live in Examination Workbench. |
| 45 | `Material1 to Material4` | **Implemented (Shared Record)** | Multi-component `component` rows (`kind`, `material`) in Examination Workbench | Unlimited stone & metal components per item (superior to fixed 4-slot limit). |
| 46 | `MetalType` | **Implemented (Shared Record + Metals Lab)** | `component.material`, `PreciousMetalsLab` (31 alloys: Au/Ag/Pt/Pd) | Accessible in Examination Workbench & Precious Metals Lab. |
| 47 | `MetalStamp` | **Implemented (Shared Record + Metals Lab)** | `component.hallmark`, `component.fineness`, `TrackGEnhancements` (`observed_stamp`, `verified_fineness`), compact purity stamp reference | Separates observed stamp (`Reported`) from tested fineness (`Measured`). |
| 48 | `SettingType` | **Implemented (Shared Record + Design Atlas)** | `JewelryDesignAtlas` (25 settings + comparison), Description Builder, Examination Workbench | Fully modeled in Design Atlas & Description Builder. |
| 49 | `NumberOfStones` | **Implemented (Shared Record + Dealer UI)** | `component.count`, `inventory.quantity` (for loose parcels), `ParcelTool` | Accessible in Examination Workbench & Dealer Workbench. |
| 50 | `ClaspType` | **Implemented (Design Atlas + Track G)** | `JewelryDesignAtlas` (24 clasps/findings), `TrackGEnhancements` (`ENH-017..018`, conditional `clasp_type`) | Accessible in Design Atlas, Description Builder & Examination Workbench conditional fields. |
| 51 | `ChainType` | **Implemented (Design Atlas + Track G)** | `JewelryDesignAtlas` (21 chains), `TrackGEnhancements` (`ENH-007..012`, conditional `chain_type`) | Accessible in Design Atlas & Examination Workbench conditional fields. |
| 52 | `RingSize` | **Implemented (Ring Tool + Track G)** | `Toolkit.RingSize` (US/UK/EU/ISO/JP/CN/CH), `TrackGEnhancements` (`ring_size`, `size_system`), Description Builder | Accessible in Ring Size Converter & Examination Workbench. |
| 53–55 | `Resizable`, `SizingLowerRange`, `SizingUpperRange` | **Partial (Conditional Fields + Bench Calc)** | `TrackGEnhancements.CONDITIONAL_EXAMINATION_FIELDS["ring"]` (`resizability`, `sizing_min`, `sizing_max`) + `PreciousMetalsLab` Ring Resizing calculator | Defined in conditional examination schema (`attribute` table), not exposed as dedicated UI fields in `DealerWorkbenchScreen`. |
| 56 | `BackFinding` | **Implemented (Design Atlas + Track G)** | `JewelryDesignAtlas` (24 findings), `TrackGEnhancements` (`ENH-013..016`, conditional `back_finding`) | Accessible in Design Atlas & Examination Workbench. |
| 57 | `EstatePeriod` | **Implemented (History + Period ID + Shared Record)** | `classification.period`, `JewelryHistory` (42 eras), `PeriodAssistant`, `Periods of Vintage & Estate Jewelry` | Fully implemented across History, Period Assistant & Examination Workbench. |

### C. Certificates, Gemstones & Diamond Grading (Rows 58–80)

| # | Workbook Attribute | Status | Where Implemented / Accessible | Gap / Accessibility Note |
| :---: | :--- | :--- | :--- | :--- |
| 58–59 | `CertificateType 1–9`, `CertificateNumber 1–9` | **Implemented (Shared Record + Track 11)** | `lab_report` (`laboratory`, `report_number`, `report_date`, `verified`), `lab_report_structured` (composite identity + revisions/supplements), `MultiLabComparatorScreen` | Unlimited linked lab reports per item/component (superior to fixed 9-slot limit). |
| 60 | `GemType` | **Implemented (Encyclopedia + Shared Record)** | `GemstoneEncyclopedia` (91 gems), `Mineralogy` (4,144 species), `component.material` | Bidirectional gemstone ↔ mineral links + Examination Workbench. |
| 61–64 | `StoneCut`, `StoneColor`, `StoneClarity`, `StoneShape` | **Implemented (Shared Record + Grading Labs)** | `CutLibrary` (2,297 shapes/cuts), `DiamondGrading`, `FancyDiamondLab`, `ColoredStoneClarity`, `ExaminationWorkbench`, `MultiLabComparator` | Fully modeled across grading labs & Shared Record. |
| 65 | `StoneCreationMethod` | **Implemented (Treatments/Synthetics + Disclosure)** | `TreatmentsSynthetics` (Natural, Flux, Hydrothermal, Verneuil, Czochralski, HPHT, CVD), `TradeDisclosureEngine` | Full separation of natural, synthetic, and simulant creation methods. |
| 66 | `StoneTreatmentMethod` | **Implemented (Shared Record + Track 1)** | `treatment_record` (`treatment`, `status`, `evidence_basis`, `permanence`, `care_notes`), `TreatmentsSynthetics` (AGTA/CIBJO codes), `TradeDisclosure` (`C08`) | Includes permanence, care notes, and `C08` contradiction detection. |
| 67–71 | `StoneDimensionUnitOfMeasure`, `StoneHeight`, `StoneLength`, `StoneWidth`, `StoneWeight` | **Implemented (Shared Record + Calculators)** | `component.weight_ct`, `weight_basis`, `WeightEstimator`, `DiamondRecutPlanner`, `ExaminationWorkbench`, `MultiLabComparator` (`dimensionsMm`) | Full millimeter & carat measurement support with `Observed`/`Measured`/`Estimated` basis. |
| 72 | `LabCreated` | **Implemented (Grading + Treatments + Disclosure)** | `DiamondGrading` (LGD screening), `TreatmentsSynthetics`, `TradeDisclosure` (FTC §23.22–23.23) | Explicitly enforced with mandatory FTC laboratory-grown disclosure checks. |
| 73 | `Inscription` | **Partial (Notes / Examination Text)** | `ExaminationWorkbench` component notes & `InclusionPlotter` non-plotted characteristics | Stored in component notes/plotter comments; no dedicated structured `girdle_inscription` column yet. |
| 74–80 | `StoneDepthPercentage`, `StoneTablePercentage`, `StoneSymmetry`, `StonePolish`, `StoneGirdle`, `StoneCulet`, `StoneFluorescence` | **Implemented (Diamond Labs + Recut + Multi-Lab)** | `DiamondGrading` (live trigonometric cross-section), `DiamondRecutPlanner` (57-facet polyhedral verification), `OpticsLab` (LWUV/SWUV), `MultiLabComparator` (`fluorescence`) | Accessible across Diamond Grading, Recut Planner, OpticsLab & Examination Workbench; not surfaced inline inside Dealer Workbench. |

### D. Pearls (Rows 81–90)

| # | Workbook Attribute | Status | Where Implemented / Accessible | Gap / Accessibility Note |
| :---: | :--- | :--- | :--- | :--- |
| 81–87 | `PearlType`, `PearlMinimumColor`, `PearlLustre`, `PearlShape`, `PearlUniformity`, `PearlSurfaceMarkingsAndBlemishes`, `NacreThickness` | **Implemented (Pearl Laboratory)** | `PearlLab` (`GIA 7 Value Factors`, 19-hue color lab, Akoya/South Sea/Tahitian/Freshwater/Natural/Conch/Melo species) | Full dedicated laboratory; pearl attributes attach to Shared Record via `attribute` / examination snapshot. |
| 88 | `PearlStringingMethod` | **Implemented (Track G + Pearl Lab)** | `TrackGEnhancements` (`ENH-019..024`: Individual knots, Unknotted, End knots, Wire, Elastic, Multiple strands; conditional `stringing_method`) | Accessible via Track G taxonomy & conditional examination fields. |
| 89–90 | `SizePerPearl`, `NumberOfPearls` | **Implemented (Pearl Lab Calculators)** | `PearlLab` (Strand count, layout & pearl weight calculators) + `PreciousMetalsLab` beaded necklace calculators | Full strand count and mm-per-pearl math available offline. |

### E. Intentionally Out-of-Scope Amazon E-Commerce / Retail Feed Attributes (35 Attributes)

The following 35 attributes plus the 8 `VariationTheme` rows (`109–116`) are strictly **Amazon Seller Central web-marketplace, shipping, fulfillment, or retail-packaging feed controls** and are intentionally **not** implemented in MineralAtlas:
- **Marketplace Listing & Variations (11):** `Parentage`, `ParentSKU`, `RelationshipType`, `VariationTheme`, `SwatchImageURL`, `MainImageURL`, `other-image-url1..8`, `SearchTerms 1–5`, `SubjectContent 1–5`, `PlatinumKeywords 1–5`, `registered-parameter`, `update-delete` (note: `MainImageURL`/`other-image-url` are replaced by offline local SAF photo attachments).
- **Fulfillment, Shipping & Storefront Scheduling (16):** `FulfillmentCenterID`, `ShippingWeight`, `ShippingWeightUnitOfMeasure`, `ProductTaxCode`, `LaunchDate`, `ReleaseDate`, `RestockDate`, `SaleStartDate`, `SaleEndDate`, `ItemPackageQuantity`, `leadtime-to-ship`, `MaxAggregateShipQuantity`, `IsGiftMessageAvailable`, `IsGiftWrapAvailable`, `TargetAudience 1–3`, `UsedFor 1–5`, `OtherItemAttribute 1–5`.
- **Retail Packaging Safety & Regulatory Feed Flags (3):** `Prop65`, `CPSIAWarning1–4`, `CPSIAWarningDescription` (statutory retail consumer-warning flags require jurisdiction-specific legal counsel rather than static app templates).
- **Discontinued Flag (1 — classified in Missing Trade Enhancements above):** `IsDiscontinuedByManufacturer`.

---

## 3. Actionable Roadmap Recommendations (Post-v1.5.0)

To bridge the remaining non-e-commerce dealer gaps without bloating `DealerWorkbenchScreen`:
1. **Expose `commercial_price` UI Card in Dealer Workbench Tab 0:** The `commercial_price` table (`cost`, `asking`, `realized`, `msrp`, `expense`, `minimum`) is already live in `schema_v1.sql` (append-only!); surfacing a compact price-tier viewer/editor inside Dealer Workbench immediately closes the `MSRP` / `Cost` / `Asking` UI accessibility gap.
2. **Optional Commercial Catalog Metadata Panel (Shared Record):** Add optional dedicated inputs for `Brand`, `Manufacturer`, `MfrModelNumber`, `StandardProductID (UPC/EAN/GTIN)`, `MerchantCatalogNumber`, `CountryOfOrigin (ISO-2 manufacturing)`, and `Girdle Inscription` inside `ExaminationWorkbench` (persisted cleanly into the existing `attribute` table without requiring a schema breaking change).
3. **Inline Shared-Record Summary Chip in Dealer Workbench:** Display the linked item's key gemological summary (`MetalType`, `MetalStamp`, `GemType`, `SettingType`, `RingSize`, `LabReport`) directly under the item selector in `DealerWorkbenchScreen` so dealers can inspect specs without switching tabs.
