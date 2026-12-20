# Track 8 Tutorial: Trade Credit & Counterparty Risk

- **Feature ID:** `lab.trade_credit`
- **Access Paths:** **Jewelry → Professional Jewelry Examination → Trade Credit & Counterparty Risk**, **Tools → Specialized laboratories → Trade Credit & Counterparty Risk**, or Universal Search (`"trade credit"`, `"counterparty"`, `"aging"`, `"memo conversion"`).
- **Status in v1.5.0 Candidate:** Isolated hardened engine + SQLite v2 additive tables (`counterparty_credit_profile`, `credit_exposure`, `credit_payment`, `memo_conversion_link`) with full `INSERT`/`UPDATE`/`DELETE` database trigger & repository enforcement.

---

## 1. Mathematical & Database Hardening Guarantees

1. **Checked 64-Bit Integer Arithmetic (`CheckedMoneyMath`):** All additions, subtractions, and multiplications throw `ArithmeticException` on overflow rather than silently wrapping.
2. **Explicit Currency Precision & Separate Currency Totals:** Every currency uses its exact ISO-4217 minor-unit exponent (`USD`/`EUR`/`GBP` = `2`, `JPY`/`KRW` = `0`, `KWD`/`BHD`/`OMR` = `3`). Multi-currency ledgers **never** sum USD and EUR into a single blended number; `summarizeByCurrency(...)` returns independent totals per currency.
3. **Unknown Values Preserved as Unknown (`null`):** An unset credit limit or unset due date stays `null` (**Unknown**) rather than being coerced to `0` or falsely flagged as exceeded/overdue.
4. **Historically Accurate `asOf` Exposure Reconstruction:** Evaluating a counterparty on any past or current ISO date (`YYYY-MM-DD`) includes only exposures issued on or before `asOf`, payments received on or before `asOf`, and memo-to-invoice conversions effective on or before `asOf`:
   $$\text{Open}(e, t) = \text{Principal}(e) - \sum_{p \in \text{Payments}(e),\; d(p) \le t} p - \sum_{c \in \text{Conversions}(e),\; d(c) \le t} c$$
5. **Partial & Full Atomic Memo-to-Invoice Conversion (Zero Double-Counting):** Converting `$400.00` of a `$1,000.00` outgoing memo into an invoice on `2026-01-10` records a `memo_conversion_link` row and creates the `$400.00` invoice atomically:
   - Before `2026-01-10`: Memo open = `$1,000.00`, Invoice not yet issued → Total = **`$1,000.00`**.
   - On/after `2026-01-10`: Memo open = `$600.00`, Invoice open = `$400.00` → Total = **`$1,000.00`** (zero double-counting on every date!).
6. **Hardened SQLite & Repository Guards (Gaps 3, 5, 6):**
   - Direct `INSERT` into `paid` or `converted` status is **blocked** (`c2_credit_exp_insert_guard`).
   - Marking an exposure `paid` is **blocked** unless `sum(payments) == principal_minor - sum(conversions)` (`c2_credit_exp_update_guard`).
   - Reducing `principal_minor` below recorded `payments + conversions` is **blocked**.
   - Deleting an exposure with recorded payments or conversions is **blocked** (`c2_credit_exp_delete_guard`).
   - All writes require an authenticated `AuthenticatedSession` with `SessionScope.CREDIT_WRITE` and durable `idempotency_key` deduplication.

---


## Verified Android Runtime Screenshot (v1.5.0 Build 57 · API 36 · Offline)

![Trade Credit & Counterparty Exposure tracker on Android API 36 (Build 57) with synthetic $2,000.00 memo, historical as-of date, and explicit UNKNOWN due-date tracking](../illustrated/screenshots/v150-08-trade-credit.webp)

*Trade Credit & Counterparty Exposure tracker on Android API 36 (Build 57) with synthetic $2,000.00 memo, historical as-of date, and explicit UNKNOWN due-date tracking*

## 2. Step-by-Step Worked Example (Fictional Trade Scenario)

**Scenario (Fictional):** *Synthetic Dealer Alpha* (`party_synth_01`) has a user-set credit limit of `USD 50,000.00` (`5_000_000` cents) and `ACTIVE` status.
- **Jan 01, 2026:** Outgoing memo `m1` issued for `USD 10,000.00`, due `2026-01-31`.
- **Jan 10, 2026:** Dealer purchases `USD 4,000.00` of the memo (partial conversion → invoice `inv_1`, due `2026-02-10`); `USD 6,000.00` remains on open memo `m1`.
- **Jan 15, 2026:** Dealer wires `USD 2,000.00` partial payment toward `inv_1`.
- **Jan 20, 2026:** Dealer requests a new `USD 45,000.00` outgoing memo.

### Walkthrough & Exact Expected Results
1. Open **Trade Credit & Counterparty Risk**, enter `party_synth_01`, `Currency = USD`, `Credit Limit = 50000.00`.
2. Add memo `m1` (`10000.00`, issued `2026-01-01`, due `2026-01-31`).
3. Perform **Partial Convert (`4000.00`)** on `2026-01-10` → Creates `inv_1` (`4000.00`) while `m1` remains `OPEN` with `6000.00` open principal.
4. Record payment `2000.00` against `inv_1` on `2026-01-15`.
5. Test **Historical `asOf` Dates**:
   - `asOf = 2026-01-05` → Open Exposure = **`USD 10,000.00`**
   - `asOf = 2026-01-12` → Open Exposure = **`USD 10,000.00`** (`$6,000` memo + `$4,000` invoice — zero double-counting)
   - `asOf = 2026-01-20` → Open Exposure = **`USD 8,000.00`** (`$6,000` memo + `$2,000` remaining invoice)
6. Enter **Proposed New Addition = `45000.00`** on `2026-01-20`:
   - Projected Exposure = `$8,000.00 + $45,000.00 = USD 53,000.00` > Limit `USD 50,000.00` → Raises **Limit Exceeded (+`USD 3,000.00`)** operational alert.

---

## 3. Limitations

- Offline operational credit ledger only; does not query external credit bureaus (e.g., JBT, Dun & Bradstreet), calculate statutory late interest automatically, or replace formal accounting software.
