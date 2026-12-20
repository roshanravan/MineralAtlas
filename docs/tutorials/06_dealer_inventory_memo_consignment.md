# Track 6 Tutorial: Dealer Inventory, Memo & Consignment Workbench

- **Feature ID:** `lab.dealer_workbench`
- **Access Paths:** **Jewelry → Professional Jewelry Examination → Dealer Inventory, Memo & Consignment Workbench**, **Tools → Specialized laboratories → Dealer Inventory, Memo & Consignment**, or Universal Search (`"memo"`, `"consignment"`, `"parcel"`, `"inventory"`).
- **Core Capabilities:** Shared-record inventory management, incoming & outgoing memos and consignments, **C10 atomic stock allocation with unknown-weight gating**, partial parcel sale and return reconciliation, exact integer minor currency units and milli-carats (`1.000 ct = 1,000 mct`), ownership vs. append-only physical custody tracking, and settlement ledgers.

---

## 1. Accounting & Inventory Safeguards

1. **Exact Integer Minor Units & Milli-Carats:**
   - Monetary amounts are stored as exact `Long` minor units (e.g., USD cents: `$12,450.50` = `1_245_050L`) — eliminating IEEE-754 floating-point penny drift.
   - Parcel and stone weights are stored in integer **milli-carats (`mct`)** (`2.345 ct` = `2_345L mct`) so partial sales and returns reconcile to the exact thousandth of a carat.
2. **C10 Atomic Allocation & Unknown-Weight Gating:**
   - You cannot allocate more pieces or milli-carats onto outgoing memo/consignment than remain unallocated in stock.
   - If a parcel's weight is recorded as **Unknown (`null`)**, `C10` blocks weight-based partial allocations until an actual measured weight is recorded — preventing silent zero-weight math errors.
3. **Ownership vs. Physical Custody Separation:**
   - **Legal Ownership** (*Owned*, *Incoming Memo — Vendor Owned*, *Incoming Consignment — Consignor Owned*, *Joint Venture*) is tracked independently from **Physical Custody** (*In Vault*, *Out on Memo*, *At Setter/Bench*, *At Gemological Lab*, *Returned*, *Sold*).
   - Custody transitions are logged append-only with timestamps and counterparty references.

---


## Verified Android Runtime Screenshot (v1.5.0 Build 57 · API 36 · Offline)

![Dealer Inventory, Memo & Consignment Workbench on Android API 36 (Build 57) with exact integer milli-carat stock persistence (SKU-V150-001)](../illustrated/screenshots/v150-06-dealer-workbench.webp)

*Dealer Inventory, Memo & Consignment Workbench on Android API 36 (Build 57) with exact integer milli-carat stock persistence (SKU-V150-001)*

## 2. Step-by-Step Worked Example (Fictional Trade Scenario)

**Scenario (Fictional):** *Harbor Colored Stone Trading* receives a parcel of **20 calibrated oval pink sapphires totaling `14.500 ct` (`14,500 mct`)** on incoming memo from *Synthetic Vendor Lanka* at `USD 600.00/ct` (`60_000` cents/ct, total memo value `USD 8,700.00`). One week later, a retail jeweler selects **6 stones totaling `4.350 ct` (`4,350 mct`)** to purchase and returns the remaining **14 stones totaling `10.150 ct` (`10,150 mct`)**.

### Walkthrough in MineralAtlas
1. Open **Dealer Inventory, Memo & Consignment Workbench**.
2. Create an **Incoming Memo Parcel**:
   - Item Title: `"Pink Sapphire Oval Parcel (Synth-PS-20)"`
   - Ownership: `Incoming Memo (Third-Party Owned)` · Physical Custody: `In Vault`
   - Quantity: `20 pcs` · Total Weight: `14.500 ct` (`14,500 mct`) · Memo Price: `USD 600.00/ct`
3. Record **Partial Sale**:
   - Sold Quantity: `6 pcs` · Sold Weight: `4.350 ct` (`4,350 mct`)
   - Exact Settlement Payable Calculation:
     $$\text{Payable} = \frac{4{,}350 \times 60{,}000}{1{,}000} = 261{,}000\;\text{cents} = \text{USD } 2{,}610.00$$
4. Record **Partial Return**:
   - Returned Quantity: `14 pcs` · Returned Weight: `10.150 ct` (`10,150 mct`)
5. **Reconciliation Check:**
   - `6 + 14 = 20 pcs` · `4,350 + 10,150 = 14,500 mct` → Remaining open memo balance = `0 pcs / 0.000 ct` → Memo status transitions cleanly to **Reconciled / Settled** with full custody audit trail.

---

## 3. Limitations

- Offline inventory and memo ledger only; does not sync with cloud ERP/POS systems or generate legally binding consignment contracts.
- Always pair high-value outgoing memos with signed physical memo agreements reviewed by legal counsel and verified counterparty limits in **Track 8 (Trade Credit)**.
