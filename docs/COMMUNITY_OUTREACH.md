# MineralAtlas — Official Links, Community Outreach & Distribution Policy

**Version:** `v1.0.0-rc2` (Build 43)

## 1. Official Links Single Source of Truth (`ProjectContactConfig`)

All links across the Android UI, README, documentation, and release notes originate from `ProjectContactConfig` in `CreatorPortfolio.kt`:

| Channel | Canonical Value | Policy & Guardrails |
|---|---|---|
| **Creator** | Farshid Roshanravan · *Gemologist · Appraiser · Author · Independent Developer* | Tagline: *"Jewelry by Profession, Geek by Passion."* · Rayan Gems Inc., New York, USA |
| **Direct Email** | `roshanravan@gmail.com` | Explicit user tap (`mailto:`) with clipboard fallback if no email app is installed |
| **GitHub Profile** | `https://github.com/roshanravan` | Public open-access articles, mind maps, and public repositories |
| **MineralAtlas Repo** | `https://github.com/roshanravan/MineralAtlas` | **Hidden from general app users** while `isRepositoryPublic == false` to avoid 404/private errors |
| **Official Telegram Community** | `https://roshanravan.url.lol/mineralatlas` | Explicit browser/Telegram link only; zero Telegram SDKs, bots, tokens, or network permissions |
| **Voluntary Creator Support (Ko-fi)** | `https://ko-fi.com/roshanravan` (username `roshanravan`, `.github/FUNDING.yml`) | Strictly voluntary; zero pop-ups, reminders, ads, payment SDKs, tracking, or supporter-exclusive features |

## 2. GemologyOnline / Barbra Voltaire Community Note

- **Recorded Owner Context:** Barbra Voltaire (GemologyOnline) has explicitly granted permission for Farshid Roshanravan to promote MineralAtlas on GemologyOnline and has expressed interest in previewing the application once ready.
- **Strict Non-Automation & Governance Guardrail:**
  - Agents and scripts MUST **NEVER** automatically post to GemologyOnline, contact Barbra Voltaire, publish APKs, or announce releases externally without explicit owner authorization.
  - **No Implied Endorsement:** Neither Barbra Voltaire nor GemologyOnline officially endorses, sponsors, or certifies MineralAtlas. Any future announcement shared manually by the project owner will clearly state MineralAtlas is an independent scientific project.
  - **Edition Discipline:** Only the redistribution-cleared **Community Beta Edition** or **Standard Edition** APK may ever be shared externally — NEVER the Private Scientific Edition.

## 3. Ready-to-Post Telegram Announcement (`v1.0.0-rc2` Build 43 — Community Beta)

*(Prepared for manual posting by the project owner in the Telegram Releases topic once physical-device checks are complete; NOT posted automatically.)*

> **MineralAtlas v1.0.0-rc2 (Build 43) — Community Beta Release**
>
> We are excited to share **MineralAtlas v1.0.0-rc2 (Build 43)** for Android (API 26+) — 100% offline, zero network permissions, zero telemetry, and completely free.
>
> **What's New in Build 43:**
> - **Dedicated Jewelry Workspace (6th Top-Level Workspace):** All 60 Precious Metals & Jeweler's Calculators, 208 Jewelry Design/Settings/Finishes/Chains/Clasps/Enameling profiles, 10 zoomable Anatomy diagrams, 42 Jewelry History periods, Period Identification Assistant, 12 Knowledge Maps, and the Examination Workbench now have a dedicated home alongside adaptive landscape NavigationRail support.
> - **100% Tool-Specific Offline Help System:** Tap the `?` Help icon in any toolbar for tool-specific instructions, formulas, assumptions, scientific limitations, and 15 independently verified Practical Examples—without losing your entered values. Plus a searchable 22-category Help Center integrated right into Universal Tool Finder (`"How do I ...?"`) and a 5-step First-Launch Guide.
> - **In-App Testing Assistant:** Run through 105 structured test cases across 14 categories directly on your phone, tap **Open Tool** to test live screens, attach optional local screenshot notes, and export reports offline in **TXT, CSV, JSON, or PDF**.
> - **Official Community & Support Links:** Updated About Hub with direct links to this Telegram community (`https://roshanravan.url.lol/mineralatlas`), creator publications (`https://github.com/roshanravan`), email (`roshanravan@gmail.com`), and completely optional creator support (`https://ko-fi.com/roshanravan`).
>
> **How to Help Test:**
> Open **Settings → In-App Testing Assistant**, try your favorite gemological and bench-jewelry workflows (even in Airplane Mode!), and share any bugs, calculation feedback, or suggestions right here in the community or via email.
>
> Thank you to every gemologist, jeweler, mineralogist, appraiser, collector, and student helping refine MineralAtlas!
> — *Farshid Roshanravan*
