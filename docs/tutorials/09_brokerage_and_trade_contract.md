# Track 9 Tutorial: Brokerage & Trade Contract

- **Feature ID:** `lab.brokerage_contract`
- **Access Paths:** **Jewelry → Professional Jewelry Examination → Brokerage & Trade Contract**, **Tools → Specialized laboratories → Brokerage & Trade Contract**, or Universal Search (`"brokerage"`, `"commission"`, `"broker split"`, `"settlement"`).
- **Status in v1.5.0 Candidate:** Isolated hardened engine + SQLite v2 additive tables (`brokerage_deal`, `brokerage_split`, `brokerage_agreement_version`, `brokerage_settlement_evidence`) with full `INSERT`/`UPDATE`/`DELETE` trigger & repository enforcement.

> **Non-Legal Operational Summary Notice:** Generated deal summaries are operational math & record-keeping worksheets only. They are **NOT** legally binding brokerage agreements or escrow contracts.

---

## 1. Mathematical & Settlement Guarantees

### Flat, Progressive, and Whole-Amount Commission Tiers
MineralAtlas distinguishes **Progressive** (marginal bracket) and **Whole-Amount** (cliff/applicable-tier) commission schedules explicitly so brokers never confuse them:
- **Flat Rate:** \(\text{Commission} = \text{round\_half\_up}(\text{Gross} \times r_{\text{bp}} / 10{,}000)\).
- **Progressive Tiers:** Each slice of the gross sale price is multiplied by its own bracket's basis-point rate and summed (e.g., `10%` on the first `$10,000` + `5%` on the amount above `$10,000`).
- **Whole-Amount Tiers:** The bracket matching the total gross sale price applies to the **entire** gross amount (e.g., a `$15,000` deal falling in the `>$10,000` bracket at `5%` produces `$750.00`, compared to `$1,250.00` under Progressive tiers!).

### Exact Multi-Broker Split Allocation (Largest-Remainder / Hamilton Method)
When splitting a commission \(C\) (in exact minor units) among \(n\) brokers with basis-point shares \(s_i\) where \(\sum s_i = 10{,}000\):
1. Compute each broker's exact quota \(q_i = \lfloor C \cdot s_i / 10{,}000 \rfloor\) and integer numerator remainder \(r_i = (C \cdot s_i) \bmod 10{,}000\).
2. Distribute the leftover \(R = C - \sum q_i\) single minor units one each to the \(R\) brokers with the largest remainders \(r_i\) (breaking exact ties deterministically by lexicographic `brokerId` order).
3. **Guarantee:** \(\sum \text{payout}_i = C\) **always holds exactly** with zero lost cents.

#### Classic Edge Case Verified by Automated Tests
- **Commission:** `2 cents` (`USD 0.02`) · **Splits:** `30%`, `30%`, `30%`, `10%` (`3000, 3000, 3000, 1000` bp).
- Exact quotas: `0.6, 0.6, 0.6, 0.2` → Base floor `[0, 0, 0, 0]`, remainders `[6000, 6000, 6000, 2000]`, leftover `2` cents.
- Deterministic allocation: **`[1 cent, 1 cent, 0 cents, 0 cents]`** → Sum = **`2 cents`** (`100%` reconciled!).

### Hardened Settlement & Privacy Guards (Gaps 1, 5, 6)
- Direct `INSERT` of a deal in `settled` status is **blocked** (`c2_brokerage_insert_settled_guard`).
- Settling a deal requires: (a) broker splits summing to **exactly `10,000` bp**, (b) settlement payment evidence rows summing to **exactly `buyerTotalDueMinor`** (supports multi-tranche wires/checks), and (c) non-negative seller net proceeds (never silently clamped to zero!).
- Once `settled`, splits and deals are **locked against tampering or deletion** (`c2_split_delete_guard`, `c2_brokerage_deal_delete_guard`).
- External deal summaries **hide internal co-broker splits by default** unless the user explicitly enables disclosure.

---


## Verified Android Runtime Screenshot (v1.5.0 Build 57 · API 36 · Offline)

![Brokerage & Trade Contract Worksheet on Android API 36 (Build 57) demonstrating the 2-cent 30/30/30/10% Largest-Remainder split preset and non-legal disclaimer](../illustrated/screenshots/v150-09-brokerage-contract.webp)

*Brokerage & Trade Contract Worksheet on Android API 36 (Build 57) demonstrating the 2-cent 30/30/30/10% Largest-Remainder split preset and non-legal disclaimer*

## 2. Step-by-Step Worked Example (Fictional Trade Scenario)

**Scenario (Fictional):** Two co-brokers (`bk_1` at `60%` and `bk_2` at `40%`) broker a `3.20 ct` cushion sapphire for **`USD 20,000.00`** (`2_000_000` cents), paid by the **Seller**, with `USD 250.00` in seller lab/shipping expenses, under a **Progressive** commission schedule (`10%` up to `$10,000`; `5%` above `$10,000`).

### Walkthrough & Exact Expected Results
1. Open **Brokerage & Trade Contract**.
2. Enter Gross Sale = `20000.00` (`USD`), Mode = `Progressive`, Payer = `SELLER`, Seller Expenses = `250.00`, Splits = `60,40`.
3. Inspect Exact Calculations:
   - Bracket 1 (`$0–$10,000 @ 10%`): `USD 1,000.00`
   - Bracket 2 (`$10,000–$20,000 @ 5%`): `USD 500.00`
   - **Total Commission:** **`USD 1,500.00`**
   - **Broker Splits:** `Broker #1 (60%) = USD 900.00` · `Broker #2 (40%) = USD 600.00` (Sum = `USD 1,500.00`)
   - **Buyer Total Due:** **`USD 20,000.00`**
   - **Seller Net Proceeds:** `$20,000.00 − $1,500.00 − $250.00` = **`USD 18,250.00`**
4. Toggle `Schedule Mode = WholeAmount` to compare immediately:
   - Total Commission drops to `5% × $20,000 = USD 1,000.00` (`Broker #1 = $600`, `Broker #2 = $400`, Seller Net = `$18,750.00`).
5. Keep **"Include internal broker splits in external summary"** **OFF** when sharing the operational summary with buyer or seller.

---

## 3. Limitations

- Does not hold escrow funds, verify bank wires, calculate sales/VAT taxes, or draft enforceable jurisdiction-specific legal contracts.
