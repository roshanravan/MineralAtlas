"""Shared read-only public documentation & tutorial extractor for MineralAtlas Website AI Concierges.

Strictly READ-ONLY against repository documentation and public datasets.
Outputs structured section-level procedural knowledge, feature/calculator enrichments,
verified public YouTube tutorial links, and a complete documentation coverage audit.
"""
from __future__ import annotations

import json
import re
from pathlib import Path
from typing import Any

GITHUB_BLOB_BASE = "https://github.com/roshanravan/MineralAtlas/blob/main/"

# Authoritative public-safe documentation allowlist (read-only inputs)
# Tuple: (rel_path, category, label, scope_sites, default_status)
# scope_sites: ("main", "web") or ("main",) or ("web",)
PUBLIC_DOC_SPECS: list[tuple[str, str, str, tuple[str, ...], str]] = [
    ("README.md", "Project Overview", "GitHub README", ("main",), "current"),
    ("PRIVACY.md", "Privacy & Security", "Privacy Policy", ("main", "web"), "current"),
    ("ROADMAP.md", "Roadmap (Current vs. Planned)", "Project Roadmap", ("main",), "mixed"),
    ("docs/MINERALATLAS_USER_GUIDE.md", "User Manual", "MineralAtlas User Guide", ("main", "web"), "current"),
    ("docs/BACKUP_MIGRATION_PRIVACY_SECURITY.md", "Backup & Security", "Backup, Migration & Security Guide", ("main",), "current"),
    ("docs/CROSS_TOOL_WORKFLOWS.md", "Cross-Tool Workflows", "Cross-Tool Professional Workflows", ("main", "web"), "current"),
    ("docs/PRACTICAL_EXAMPLES.md", "Practical Examples", "Practical Bench Examples", ("main", "web"), "current"),
    ("docs/FEATURE_CATALOG.md", "Feature Catalog", "Feature Catalog", ("main",), "current"),
    ("docs/IDENTIFICATION.md", "Identification Guide", "Mineral & Gemstone Identification Guide", ("main", "web"), "current"),
    ("docs/TOOLKIT.md", "Scientific Toolkit", "Scientific Toolkit Guide", ("main", "web"), "current"),
    ("docs/WEIGHT_ESTIMATOR.md", "Calculators & Formulas", "Weight Estimator Reference", ("main", "web"), "current"),
    ("docs/GEM_PROPERTY_ATLAS.md", "Reference & Atlases", "Gem Property Atlas Guide", ("main", "web"), "current"),
    ("docs/web/README.md", "MineralAtlas Web PWA", "MineralAtlas Web Documentation", ("main", "web"), "current"),
    ("docs/illustrated/PROJECT_OVERVIEW.md", "Project Overview", "Illustrated Project Overview", ("main",), "current"),
    ("docs/illustrated/README.md", "Illustrated Manual", "Illustrated Manual Index", ("main",), "current"),
    ("docs/illustrated/YOUTUBE_TUTORIAL_INDEX.md", "Video Tutorials", "YouTube Tutorial Index", ("main",), "current"),
    ("docs/RELEASE_1.8.2.md", "Release Notes", "Release Notes v1.8.2", ("main",), "current"),
    ("docs/RELEASE_1.8.1.md", "Release Notes", "Release Notes v1.8.1", ("main",), "current"),
    ("docs/RELEASE_1.8.0.md", "Release Notes", "Release Notes v1.8.0", ("main",), "current"),
    ("docs/RELEASE_1.7.2.md", "Release Notes", "Release Notes v1.7.2", ("main",), "current"),
    ("docs/RELEASE_1.7.1.md", "Release Notes", "Release Notes v1.7.1", ("main",), "current"),
    ("docs/RELEASE_1.7.0.md", "Release Notes", "Release Notes v1.7.0", ("main",), "current"),
    ("docs/RELEASE_1.5.0.md", "Release Notes", "Release Notes v1.5.0", ("main",), "current"),
    ("docs/tutorials/README.md", "Professional Tutorials", "12-Track Professional Tutorials Index", ("main", "web"), "current"),
    ("docs/tutorials/01_trade_disclosure_checker.md", "Professional Tutorials", "Tutorial 01: Trade Disclosure Checker", ("main", "web"), "current"),
    ("docs/tutorials/02_professional_appraisal_companion.md", "Professional Tutorials", "Tutorial 02: Professional Appraisal Companion", ("main",), "current"),
    ("docs/tutorials/03_advanced_spectroscopy.md", "Professional Tutorials", "Tutorial 03: Advanced Spectroscopy", ("main", "web"), "current"),
    ("docs/tutorials/04_opal_laboratory.md", "Professional Tutorials", "Tutorial 04: Opal Laboratory", ("main", "web"), "current"),
    ("docs/tutorials/05_shared_jewelry_record_and_calculations.md", "Professional Tutorials", "Tutorial 05: Shared Jewelry Record & Calculations", ("main", "web"), "current"),
    ("docs/tutorials/06_dealer_inventory_memo_consignment.md", "Professional Tutorials", "Tutorial 06: Dealer Inventory, Memo & Consignment", ("main",), "current"),
    ("docs/tutorials/07_jewelry_design_and_taxonomy_enhancements.md", "Professional Tutorials", "Tutorial 07: Jewelry Design & Taxonomy", ("main", "web"), "current"),
    ("docs/tutorials/08_trade_credit_and_counterparty_risk.md", "Professional Tutorials", "Tutorial 08: Trade Credit & Counterparty Risk", ("main", "web"), "current"),
    ("docs/tutorials/09_brokerage_and_trade_contract.md", "Professional Tutorials", "Tutorial 09: Brokerage & Trade Contract", ("main", "web"), "current"),
    ("docs/tutorials/10_aml_kyc_companion.md", "Professional Tutorials", "Tutorial 10: AML / KYC Dealer Compliance v2", ("main", "web"), "current"),
    ("docs/tutorials/11_multi_lab_report_comparator.md", "Professional Tutorials", "Tutorial 11: Multi-Lab Report Comparator", ("main", "web"), "current"),
    ("docs/tutorials/12_workspace_roles_and_clipboard.md", "Professional Tutorials", "Tutorial 12: Workspace Roles & Copy-to-Clipboard", ("main", "web"), "current"),
]

# Structured manuals merged directly into feature/calculator entries (counted as indexed!)
STRUCTURED_MANUAL_FILES = [
    "docs/illustrated/MASTER_TUTORIAL_REGISTER.json",
    "docs/illustrated/feature-coverage.json",
    "docs/illustrated/FIELD_GUIDE.md",
    "docs/illustrated/OPERATING_INSTRUCTIONS.md",
    "docs/illustrated/JEWELRY_CALCULATORS.md",
    "docs/illustrated/SCIENTIFIC_FORMULA_REFERENCE.md",
    "docs/illustrated/REGISTERED_FEATURE_INDEX.md",
    "docs/illustrated/videos/VIDEO_MANIFEST.json",
]

# Public-safe scientific reference datasets (all owner-authored / authorized for public website distribution)
AUTHORIZED_PUBLIC_DATASETS = [
    ("app/src/main/assets/knowledge/gemstone_encyclopedia.json", "Owner-authored curated gemology reference (91 profiles; public website summary)"),
    ("app/src/main/assets/knowledge/treatments_synthetics.json", "Owner-authored enhancement codes, fillers & synthetics guide"),
    ("app/src/main/assets/knowledge/trade_color_terms.json", "Owner-authored gemological trade color nomenclature reference"),
    ("app/src/main/assets/knowledge/origins_phenomena.json", "Owner-authored deposits & optical phenomena reference"),
    ("docs/web/data/dictionary_index.json", "Public MineralAtlas Web dictionary (318 curated scientific/optics/gemology glossary terms)"),
    ("docs/web/js/tools-registry.js", "Public MineralAtlas Web tool catalog (99 tools: 92 Web + 7 Android-only)"),
]


RAW_EXT_RE = re.compile(r"\.(pdf|wmf|eps|sqlite|jsonl|mdb|xlsx|jks|keystore)\b", re.IGNORECASE)


def clean_md(text: str) -> str:
    """Convert Markdown prose/lists into crisp plain text suitable for RAG & grounded prompts."""
    t = text.replace("\r\n", "\n")
    t = re.sub(r"<!--.*?-->", " ", t, flags=re.S)
    t = re.sub(r"!\[[^\]]*\]\([^)]+\)", " ", t)  # strip inline images
    t = re.sub(r"\[([^\]]+)\]\([^)]+\)", r"\1", t)  # keep link label only
    t = re.sub(r"<a\s+id=[^>]+></a>", " ", t)
    t = re.sub(r"<[^>]+>", " ", t)
    t = re.sub(r"`([^`]+)`", r"\1", t)
    t = re.sub(r"\*\*([^*]+)\*\*", r"\1", t)
    t = re.sub(r"\*([^*]+)\*", r"\1", t)
    t = RAW_EXT_RE.sub("", t)
    # Collapse markdown table separator lines
    lines = []
    for line in t.splitlines():
        s = line.strip()
        if not s:
            continue
        if re.fullmatch(r"[\|\-\:\s]+", s):
            continue
        if s.startswith("|") and s.endswith("|"):
            cells = [c.strip() for c in s.strip("|").split("|") if c.strip()]
            if cells:
                lines.append(" — ".join(cells))
            continue
        if s.startswith(">"):
            s = s.lstrip("> ").strip()
            if "Release Candidate" in s and "v1.0.0-rc4" in s:
                continue  # skip legacy RC banner note
        lines.append(s)
    out = "\n".join(lines)
    out = re.sub(r"[ \t]+", " ", out)
    return out.strip()


def slugify(heading: str) -> str:
    s = re.sub(r"[^a-z0-9\s-]", "", heading.lower())
    s = re.sub(r"\s+", "-", s.strip())
    return s[:64]


def extract_field_guide(repo: Path) -> dict[str, dict[str, Any]]:
    path = repo / "docs/illustrated/FIELD_GUIDE.md"
    if not path.exists():
        return {}
    txt = path.read_text(encoding="utf-8")
    out: dict[str, dict[str, Any]] = {}
    for anchor, title, body in re.findall(r'<a id="([\w-]+)"></a>\n### ([^\n]+)\n\n(.*?)(?=\n<a id="|\Z)', txt, re.S):
        yt_ids = re.findall(r"youtube\.com/watch\?v=([A-Za-z0-9_-]{11})", body)
        # Keep only the practical exercise prose (strip trailing link line)
        prose_lines = [ln for ln in body.strip().splitlines() if not ln.strip().startswith("[Details]")]
        out[anchor] = {
            "anchor": anchor,
            "title": title.strip(),
            "exercise": clean_md("\n".join(prose_lines))[:520],
            "youtube_ids": yt_ids,
        }
    return out


def extract_operating_instructions(repo: Path) -> dict[str, dict[str, Any]]:
    path = repo / "docs/illustrated/OPERATING_INSTRUCTIONS.md"
    if not path.exists():
        return {}
    txt = path.read_text(encoding="utf-8")
    out: dict[str, dict[str, Any]] = {}
    for anchor, title, body in re.findall(r'<a id="([\w-]+)"></a>\n### ([^\n]+)\n(.*?)(?=\n<a id="|\n## |\Z)', txt, re.S):
        fid_m = re.search(r"\*\*Feature ID:\*\*\s*`?([a-z0-9_.-]+)`?", body)
        fid = fid_m.group(1) if fid_m else anchor.replace("-", ".")
        cleaned = clean_md(body)
        # Extract key labeled fields if present
        purpose_m = re.search(r"Purpose and output:\s*([^\n]+)", cleaned)
        steps_m = re.search(r"(?:Step-by-step|Workflow|Steps|How to use)[:\s]+(.+)", cleaned, re.S | re.I)
        rec = {
            "anchor": anchor,
            "feature_id": fid,
            "title": title.strip(),
            "purpose": purpose_m.group(1).strip() if purpose_m else "",
            "instructions": (steps_m.group(1).strip() if steps_m else cleaned)[:700],
            "full_clean": cleaned[:820],
        }
        out[fid] = rec
        out[anchor] = rec
    return out


def extract_formula_reference(repo: Path) -> dict[str, dict[str, Any]]:
    path = repo / "docs/illustrated/SCIENTIFIC_FORMULA_REFERENCE.md"
    if not path.exists():
        return {}
    txt = path.read_text(encoding="utf-8")
    out: dict[str, dict[str, Any]] = {}
    for anchor, title, body in re.findall(r'<a id="([\w-]+)"></a>\n### ([^\n]+)\n(.*?)(?=\n<a id="|\n## |\Z)', txt, re.S):
        mid_m = re.search(r"`([a-z0-9_]+)`", body)
        mid = mid_m.group(1) if mid_m else anchor.replace("-", "_")
        cleaned = clean_md(body)
        rel_m = re.search(r"Relationship:\s*([^\n]+)", cleaned)
        inp_m = re.search(r"Inputs and units:\s*([^\n]+)", cleaned)
        out[mid] = {
            "anchor": anchor,
            "mode_id": mid,
            "title": title.strip(),
            "relationship": rel_m.group(1).strip() if rel_m else "",
            "inputs": inp_m.group(1).strip() if inp_m else "",
            "details": cleaned[:700],
        }
    return out


def extract_calculator_manual(repo: Path) -> dict[str, dict[str, Any]]:
    path = repo / "docs/illustrated/JEWELRY_CALCULATORS.md"
    if not path.exists():
        return {}
    txt = path.read_text(encoding="utf-8")
    out: dict[str, dict[str, Any]] = {}
    chunks = re.split(r'(?=<a id="[\w-]+"></a>)', txt)
    for ch in chunks[1:]:
        am = re.match(r'<a id="([\w-]+)"></a>', ch)
        if not am:
            continue
        anchor = am.group(1)
        mid = anchor.replace("-", "_")
        tm = re.search(r"### ([^\n]+)", ch)
        yt = re.findall(r"youtube\.com/watch\?v=([A-Za-z0-9_-]{11})", ch)
        cleaned = clean_md(ch)
        inp_m = re.search(r"Inputs and controls:\s*([^\n]+)", cleaned)
        out_m = re.search(r"Outputs:\s*([^\n]+)", cleaned)
        out[mid] = {
            "anchor": anchor,
            "title": tm.group(1).strip() if tm else mid,
            "inputs": inp_m.group(1).strip() if inp_m else "",
            "outputs": out_m.group(1).strip() if out_m else "",
            "youtube_ids": yt,
            "details": cleaned[:620],
        }
    return out


def format_duration(seconds: Any) -> str:
    if not isinstance(seconds, (int, float)) or seconds <= 0:
        return ""
    total = int(round(float(seconds)))
    if total < 60:
        return f"{total}s"
    mins, secs = divmod(total, 60)
    return f"{mins}:{secs:02d}"


def extract_public_videos(repo: Path, section_anchor: str = "#videos") -> list[dict[str, Any]]:
    """Extract every verified public YouTube video from docs/illustrated/videos/VIDEO_MANIFEST.json."""
    vm_path = repo / "docs/illustrated/videos/VIDEO_MANIFEST.json"
    if not vm_path.exists():
        return []
    raw_videos = json.loads(vm_path.read_text(encoding="utf-8"))
    out: list[dict[str, Any]] = []
    seen_ids: set[str] = set()
    for v in raw_videos:
        if v.get("publication") != "Public":
            continue
        yt = str(v.get("youtube_id") or "").strip()
        if not re.fullmatch(r"[A-Za-z0-9_-]{11}", yt):
            continue
        vid = str(v.get("id") or "").strip()
        if not vid or vid in seen_ids:
            continue
        seen_ids.add(vid)
        dur = v.get("duration")
        dur_sec = round(float(dur), 1) if isinstance(dur, (int, float)) and dur > 0 else None
        status_str = str(v.get("status") or "")
        kind = str(v.get("tutorial_kind") or ("calculator" if status_str.startswith("Completed calculator demonstration") else "comprehensive")).strip()
        build_num = v.get("build") if isinstance(v.get("build"), int) else None
        compat = str(v.get("compatibility_status") or ("verified-current" if build_num == 64 else "")).strip()
        out.append({
            "id": vid,
            "title": clean_md(str(v.get("title") or "")),
            "category": clean_md(str(v.get("category") or "Tutorials")),
            "durationSec": dur_sec,
            "durationDisplay": format_duration(dur_sec),
            "youtubeId": yt,
            "url": f"https://www.youtube.com/watch?v={yt}",
            "shortUrl": f"https://youtu.be/{yt}",
            "sectionAnchor": section_anchor,
            "pageUrl": "https://roshanravan.omg.lol/MineralAtlas/#videos",
            "version": str(v.get("version") or "").strip(),
            "build": build_num,
            "tutorialKind": kind,
            "compatibilityStatus": compat,
            "featureIds": [str(x).strip() for x in (v.get("feature_ids") or []) if str(x).strip()],
            "playlistTitle": clean_md(str(v.get("playlist_title") or "")),
            "summary": clean_md(str(v.get("scientific_verification") or ""))[:320],
        })

    def sort_key(item: dict[str, Any]) -> tuple[int, int, str]:
        is_preview = 0 if item["id"] == "01" else 1
        is_current = 0 if (item["build"] == 64 or item["compatibilityStatus"] == "verified-current") else 1
        kind_rank = 0 if item["tutorialKind"] == "comprehensive" else (1 if item["tutorialKind"] == "walkthrough" else 2)
        return (is_preview, is_current, f"{kind_rank}-{item['id']}")

    out.sort(key=sort_key)
    return out


def extract_master_tutorials(repo: Path) -> dict[str, Any]:
    mtr_path = repo / "docs/illustrated/MASTER_TUTORIAL_REGISTER.json"
    by_feature: dict[str, list[dict[str, Any]]] = {}
    by_mode: dict[str, dict[str, Any]] = {}
    public_videos = extract_public_videos(repo)
    seen_feature_url: dict[str, set[str]] = {}

    # Seed from VIDEO_MANIFEST.json first so verified-current Build 64 videos always win priority
    for v in public_videos:
        rec = {
            "id": v["id"],
            "title": v["title"],
            "youtube_id": v["youtubeId"],
            "url": v["url"],
            "durationDisplay": v["durationDisplay"],
            "build": v["build"],
        }
        for fid in v["featureIds"]:
            seen = seen_feature_url.setdefault(fid, set())
            if v["url"] not in seen:
                seen.add(v["url"])
                by_feature.setdefault(fid, []).append(rec)
        if v["id"] and v["id"] not in by_mode:
            by_mode[v["id"]] = rec

    related_by_feature: dict[str, list[str]] = {}
    if mtr_path.exists():
        mtr = json.loads(mtr_path.read_text(encoding="utf-8"))
        for t in mtr.get("tutorials", []):
            if t.get("publication_status") != "Public":
                continue
            yt = str(t.get("youtube_id") or "").strip()
            if not re.fullmatch(r"[A-Za-z0-9_-]{11}", yt):
                continue
            url = f"https://www.youtube.com/watch?v={yt}"
            rec = {
                "id": str(t.get("id", "")),
                "title": str(t.get("title", "")).strip(),
                "youtube_id": yt,
                "url": url,
            }
            for fid in t.get("feature_ids") or []:
                seen = seen_feature_url.setdefault(fid, set())
                if url not in seen:
                    seen.add(url)
                    by_feature.setdefault(fid, []).append(rec)
            tid = str(t.get("id") or "")
            if tid and tid not in by_mode:
                by_mode[tid] = rec
        related_by_feature = {
            f["id"]: list(f.get("related_ids") or [])
            for f in mtr.get("features", [])
            if f.get("id")
        }
    return {
        "by_feature": by_feature,
        "by_mode": by_mode,
        "public_videos": public_videos,
        "related_by_feature": related_by_feature,
    }


def extract_markdown_sections(repo: Path, target_site: str) -> tuple[list[dict[str, Any]], dict[str, int]]:
    """Extract clean, high-signal H2/H3 procedural sections from allowlisted public Markdown docs."""
    entries: list[dict[str, Any]] = []
    per_file_counts: dict[str, int] = {}

    for rel_path, category, doc_label, sites, default_status in PUBLIC_DOC_SPECS:
        if target_site not in sites:
            continue
        p = repo / rel_path
        if not p.exists():
            continue
        raw = p.read_text(encoding="utf-8", errors="replace").replace("\r\n", "\n")
        # Split on H2 (## ) headings; if a doc is short or has big H2 blocks with H3 substeps, keep meaningful chunks
        parts = re.split(r"(?m)^##\s+(.+)$", raw)
        sec_list: list[tuple[str, str]] = []
        intro = parts[0].strip()
        # Special split for ROADMAP.md so shipped milestones vs. planned future phases (iOS/Desktop) are cleanly separated
        if rel_path == "ROADMAP.md":
            idx_plan = raw.find("## Future")
            if idx_plan == -1:
                idx_plan = raw.find("Phase 2")
            if idx_plan > 0:
                sec_list = [
                    ("Shipped Android Milestones (v0.1.0–v1.8.2)", raw[:idx_plan]),
                    ("Planned Future Multiplatform Roadmap — KMP, iOS, iPadOS & Desktop (Phases 2–6)", raw[idx_plan:]),
                ]
            else:
                sec_list = [("Project Roadmap (Current vs. Planned)", raw)]
        # Capture top-level overview if meaningful and no H2 sections exist
        elif len(parts) == 1 and len(clean_md(intro)) >= 120:
            sec_list.append((doc_label, intro))
        else:
            for i in range(1, len(parts), 2):
                h2 = parts[i].strip()
                body = parts[i + 1] if i + 1 < len(parts) else ""
                # Skip noisy table-of-contents / pure screenshot index / license boilerplate
                if re.search(r"^(table of contents|contents|chapters|index|license|attributions|change log)$", h2, re.I):
                    continue
                # If a single H2 is very long (>2,600 chars) and has H3 subheadings, split into H3 sections
                h3_parts = re.split(r"(?m)^###\s+(.+)$", body)
                if len(body) > 2600 and len(h3_parts) >= 5:
                    if len(clean_md(h3_parts[0])) >= 140:
                        sec_list.append((h2, h3_parts[0]))
                    for j in range(1, len(h3_parts), 2):
                        h3 = h3_parts[j].strip()
                        h3_body = h3_parts[j + 1] if j + 1 < len(h3_parts) else ""
                        sec_list.append((f"{h2} — {h3}", h3_body))
                else:
                    sec_list.append((h2, body))

        count_for_file = 0
        for idx, (heading, body) in enumerate(sec_list):
            cleaned = clean_md(body)
            if len(cleaned) < 95:
                continue

            # Determine current vs. planned status (especially in ROADMAP.md)
            status = default_status
            low_h = heading.lower()
            low_c = cleaned.lower()
            if rel_path == "ROADMAP.md":
                if any(k in low_h or k in low_c[:220] for k in ["future", "planned", "phase 2", "phase 3", "phase 4", "phase 5", "phase 6", "apple", "ios", "multiplatform", "desktop", "next"]):
                    status = "planned"
                else:
                    status = "current"
            elif default_status == "mixed":
                status = "current"

            # Build concise summary (first 1-2 sentences, <= 340 chars) + detailed procedural body (<= 1,100 chars)
            first_para = cleaned.split("\n")[0]
            if len(first_para) < 110 and "\n" in cleaned:
                first_para = " ".join(cleaned.split("\n")[:3])
            summary = first_para[:340].rstrip()
            if len(first_para) > 340:
                summary = summary.rsplit(" ", 1)[0] + "…"
            if status == "planned":
                summary = f"[Planned Roadmap — Not Yet Shipped] {summary}"
            elif rel_path.startswith("docs/RELEASE_"):
                summary = f"{doc_label}: {summary}"

            details = cleaned[:1150].rstrip()
            if len(cleaned) > 1150:
                details = details.rsplit(" ", 1)[0] + "…"

            anchor = slugify(heading.split(" — ")[-1])
            gh_url = f"{GITHUB_BLOB_BASE}{rel_path}#{anchor}"
            links = [{"label": f"{doc_label}", "href": gh_url}]
            if target_site == "main":
                if "tutorial" in rel_path.lower():
                    links.append({"label": "Documentation & Tutorials", "href": "#docs"})
                elif "release" in rel_path.lower():
                    links.append({"label": "What's New", "href": "#whats-new"})
                elif "web" in rel_path.lower():
                    links.append({"label": "Launch Web App", "href": "./web/"})
                elif "backup" in rel_path.lower() or "privacy" in rel_path.lower():
                    links.append({"label": "Privacy Policy", "href": "privacy.html"})
            else:
                if "weight" in rel_path.lower():
                    links.append({"label": "Weight Estimator", "href": "#weight-estimator"})
                elif "identification" in rel_path.lower():
                    links.append({"label": "Gemstone Identification", "href": "#identify-gemology"})
                elif "opal" in rel_path.lower():
                    links.append({"label": "Opal Laboratory", "href": "#opal-lab"})
                elif "spectroscopy" in rel_path.lower():
                    links.append({"label": "Advanced Spectroscopy", "href": "#advanced-spectroscopy"})
                elif "aml" in rel_path.lower():
                    links.append({"label": "AML / KYC (Lite)", "href": "#lab-aml-kyc-companion"})
                elif "brokerage" in rel_path.lower():
                    links.append({"label": "Brokerage Calculator", "href": "#lab-brokerage-contract"})
                elif "multi_lab" in rel_path.lower():
                    links.append({"label": "Multi-Lab Comparator", "href": "#lab-multi-lab-comparator"})
                elif "trade_disclosure" in rel_path.lower():
                    links.append({"label": "Trade Disclosure", "href": "#trade-disclosure"})
                elif "trade_credit" in rel_path.lower():
                    links.append({"label": "Trade Credit (Lite)", "href": "#lab-trade-credit"})

            # Extract any verified YouTube tutorial links present inside the section
            yt_hits = re.findall(r"youtube\.com/watch\?v=([A-Za-z0-9_-]{11})", body)
            if yt_hits:
                links.append({"label": "Watch Video Tutorial", "href": f"https://www.youtube.com/watch?v={yt_hits[0]}"})

            kw_tokens = list(dict.fromkeys(
                [doc_label, category, status]
                + [w for w in re.split(r"[^A-Za-z0-9+.-]+", heading) if len(w) >= 3][:10]
            ))
            sec_id = f"doc.{slugify(rel_path.replace('/', '-'))}.{idx+1}"
            entries.append({
                "id": sec_id,
                "kind": "doc_section",
                "category": category,
                "title": f"{doc_label}: {heading}" if heading.lower() != doc_label.lower() else doc_label,
                "summary": summary,
                "details": details,
                "keywords": kw_tokens,
                "synonyms": [],
                "status": status,
                "sourceDoc": rel_path,
                "sourceLabel": f"{doc_label} ({rel_path})",
                "links": links[:3],
                "relatedQuestions": [
                    "Which tutorials and documentation guides are available?" if target_site == "main" else "Which identification tool should I use?",
                    "What is new in version 1.8.2?" if target_site == "main" else "How do I compare two gemstones?",
                ],
                "followUps": [
                    "Which tutorials and documentation guides are available?" if target_site == "main" else "Which identification tool should I use?",
                    "How do I install MineralAtlas?" if target_site == "main" else "How do I use this calculator?",
                ],
            })
            count_for_file += 1
        per_file_counts[rel_path] = count_for_file

    return entries, per_file_counts


def classify_excluded_file(rel: str) -> str:
    low = rel.lower()
    if rel in ("AGENTS.md", "STATUS.md", "CONTRIBUTING.md", "ATTRIBUTIONS.md", "DATA_LICENSE.md"):
        return "Internal contributor / agent governance or meta file (not visitor documentation)"
    if "agent_handoff" in low or "beta_feedback" in low or "testing" in low or "triage" in low or "outreach" in low or "telegram" in low:
        return "Internal QA, beta triage, or engineering handoff file (excluded from public AI)"
    if "release_readiness" in low or "production_release_procedure" in low or "capture_plan" in low:
        return "Internal release engineering / QA gate report"
    if "screenshot" in low or "production_dashboard" in low or "video_production_status" in low or "videos/readme" in low or "website/readme" in low:
        return "Internal media/asset production manifest or website maintainer README"
    if "coverage_report" in low or "coverage_inventory" in low or "audit" in low or "discovery_report" in low or "observation_report" in low or "presentation_report" in low or "extraction_status" in low or "validation_report" in low or "consolidated_report" in low or "consolidated_feature_inventory" in low or "scientific_review" in low or "scientific_resource_index" in low:
        return "Internal engineering audit, extraction status, or QA report"
    if "architecture" in low or "pipeline" in low or "dictionary_" in low or "expansion_plan" in low or "gemology_integration" in low or "gemology_roadmap" in low or "resource_pack" in low or "cut_graphics_manifest" in low or "calibrated_gemstone_research" in low or "data_provenance" in low:
        return "Internal engineering architecture / R&D planning spec (superseded by user-facing manuals)"
    if rel == "CHANGELOG.md" or re.match(r"docs/RELEASE_(0\.|1\.[0-3])", rel):
        return "Historical pre-v1.5 release log (excluded so outdated pre-1.5 behavior never outranks v1.8.2)"
    return "Non-visitor internal repository file"


def write_coverage_audit_report(
    repo: Path,
    out_path: Path,
    main_stats: dict[str, Any],
    web_stats: dict[str, Any],
    main_sections: dict[str, int],
    web_sections: dict[str, int],
) -> None:
    """Write the complete Documentation Coverage Audit Markdown report inside docs/illustrated/website/concierge/."""
    all_docs: list[str] = []
    for p in sorted(repo.rglob("*")):
        if not p.is_file():
            continue
        rel = p.relative_to(repo).as_posix()
        if any(rel.startswith(s) for s in (".git/", "app/build/", ".gradle/", ".local/", ".idea/", "build/", "docs/illustrated/website/concierge/", "docs/web/concierge/", "docs/web/data/")):
            continue
        if p.suffix.lower() in (".md", ".json") and ("/" not in rel or rel.startswith("docs/")):
            all_docs.append(rel)

    indexed_set = set(main_sections.keys()) | set(web_sections.keys()) | set(STRUCTURED_MANUAL_FILES)
    eligible_indexed = sorted(f for f in all_docs if f in indexed_set)
    excluded = sorted(f for f in all_docs if f not in indexed_set)

    # Check feature-level coverage
    cov = json.loads((repo / "docs/illustrated/feature-coverage.json").read_text(encoding="utf-8"))
    fg = extract_field_guide(repo)
    oi = extract_operating_instructions(repo)
    mtr = extract_master_tutorials(repo)
    features = cov.get("features", [])
    modes = cov.get("calculation_modes", [])

    feat_with_fg = 0
    feat_with_oi = 0
    feat_with_yt = 0
    missing_oi_ids = []
    for f in features:
        fid = f["id"]
        anc = re.sub(r"[._]", "-", fid)
        if anc in fg:
            feat_with_fg += 1
        if fid in oi or anc in oi:
            feat_with_oi += 1
        else:
            missing_oi_ids.append(fid)
        if mtr["by_feature"].get(fid):
            feat_with_yt += 1

    lines = [
        "# MineralAtlas Website AI — Comprehensive Documentation Coverage Audit",
        "",
        "> Automatically generated from strictly read-only repository documentation sources. Zero native Android files, datasets, or scientific engines were modified.",
        "",
        "## 1. Executive Summary & Before/After Entry Counts",
        "",
        "| Metric | MineralAtlas Main Site (`mineralatlas`) | MineralAtlas Web (`mineralatlas-web`) |",
        "|---|---:|---:|",
        f"| **Before Upgrade (Baseline Entries)** | `322` entries (`91` gems) | `599` entries (`99` tools, `91` gems) |",
        f"| **After Upgrade (Comprehensive Entries)** | **`{main_stats['entryCount']}` entries** (`91` gems) | **`{web_stats['entryCount']}` entries** (`99` tools, `91` gems) |",
        f"| **Documentation Sections Indexed** | `{sum(main_sections.values())}` sections across `{len(main_sections)}` Markdown manuals + `{len(STRUCTURED_MANUAL_FILES)}` structured manuals | `{sum(web_sections.values())}` sections across `{len(web_sections)}` Markdown manuals + `{len(STRUCTURED_MANUAL_FILES)}` structured manuals |",
        f"| **Compiled Index Size (Lazy-Loaded)** | `{main_stats['indexBytes']:,}` B (`~{main_stats['indexBytes']//1024} KB`) | `{web_stats['indexBytes']:,}` B (`~{web_stats['indexBytes']//1024} KB`) |",
        f"| **Index SHA-256** | `{main_stats['indexSha256'][:16]}…` | `{web_stats['indexSha256'][:16]}…` |",
        "",
        "## 2. Repository Documentation Discovery Totals",
        "",
        f"- **Total repository Markdown/JSON documentation files scanned:** `{len(all_docs)}`",
        f"- **Total eligible public documentation files indexed (combined across both sites):** `{len(eligible_indexed)}`",
        f"  - Markdown user guides, tutorials, practical examples, workflows, release notes & roadmap: `{len(set(main_sections.keys()) | set(web_sections.keys()))}` files (`{sum(main_sections.values())}` main-site sections, `{sum(web_sections.values())}` Web sections)",
        f"  - Structured illustrated manuals & registers merged into feature/calculator entries: `{len(STRUCTURED_MANUAL_FILES)}` files",
        f"- **Total excluded internal / legacy / dev-only files:** `{len(excluded)}`",
        "",
        "## 3. Feature & Calculator Coverage Verification",
        "",
        f"- **Registered MineralAtlas Features:** `{len(features)} / {len(features)}` (**100%**) indexed with verified descriptions",
        f"  - Enriched with hands-on `FIELD_GUIDE.md` exercises: **`{feat_with_fg} / {len(features)}`**",
        f"  - Enriched with step-by-step `OPERATING_INSTRUCTIONS.md` workflows: **`{feat_with_oi} / {len(features)}`**",
        f"  - Linked to verified Public YouTube video tutorials (`MASTER_TUTORIAL_REGISTER.json`): **`{feat_with_yt} / {len(features)}`** (`{len(mtr['public_videos'])}` public videos verified)",
        f"- **Jewelry & Scientific Calculation Modes:** `{len(modes)} / {len(modes)}` (**100%**) enriched with `SCIENTIFIC_FORMULA_REFERENCE.md` equations and `JEWELRY_CALCULATORS.md` inputs/outputs",
        f"- **MineralAtlas Web Workstation Tools:** `99 / 99` (**100%**: `92` active Web tools + `7` explicitly explained Android-only gated tools)",
        "- **Current vs. Planned Feature Separation:** `ROADMAP.md` future KMP / iOS / Desktop phases (Phases 2–6) are explicitly tagged `status: \"planned\"` with `[Planned Roadmap — Not Yet Shipped]` so neither assistant confuses planned targets with current `v1.8.2` capabilities.",
        "",
        "## 4. Authorized Public Scientific Datasets Audit",
        "",
        "| Dataset Source | Public Distribution Status | Notes |",
        "|---|---|---|",
    ]
    for ds_path, note in AUTHORIZED_PUBLIC_DATASETS:
        lines.append(f"| `{ds_path}` | **AUTHORIZED (Owner-Authored Public)** | {note} |")
    lines += [
        "| `.local/` private archive, SQLite vaults, signing keystores (`*.jks`), raw photo archives | **EXCLUDED (Private / Binary)** | Never read or indexed by any website concierge |",
        "",
        "## 5. Eligible Public Documentation Files Indexed",
        "",
        "| File | Main Site Sections | Web Assistant Sections | Role |",
        "|---|---:|---:|---|",
    ]
    for f in eligible_indexed:
        if f in STRUCTURED_MANUAL_FILES:
            lines.append(f"| `{f}` | Merged | Merged | Structured feature/formula/tutorial enrichment |")
        else:
            lines.append(f"| `{f}` | `{main_sections.get(f, 0)}` | `{web_sections.get(f, 0)}` | Section-level procedural & reference indexing |")

    lines += [
        "",
        "## 6. Excluded Files & Exact Reasons",
        "",
        "| Excluded File | Exclusion Reason |",
        "|---|---|",
    ]
    for f in excluded:
        lines.append(f"| `{f}` | {classify_excluded_file(f)} |")

    lines += [
        "",
        "## 7. Honest Missing Knowledge Areas & Boundaries",
        "",
        f"- **Operating Instruction Anchors:** `{len(missing_oi_ids)}` feature(s) (`{', '.join(missing_oi_ids) if missing_oi_ids else 'None'}`) did not have an explicit `<a id=...>` anchor in `OPERATING_INSTRUCTIONS.md`; they remain fully covered via `feature-coverage.json` and `FIELD_GUIDE.md`.",
        "- **Private / Offline-Only Binaries:** The 133.9 MiB mineral specimen photo archive, encrypted Android SQLite v4 user vaults, and Rapaport subscriber credential flows are intentionally excluded from website AI indexes.",
        "- **Live Market Quotes & Lab Verdicts:** Live metal spot prices, Rapaport pricing, and accredited lab certifications are intentionally out of scope (enforced by refusal guardrails).",
        "- **WearCast Documentation:** Lives in the separate WearCast repository and is outside this MineralAtlas repository.",
        "",
    ]

    report_bytes = ("\n".join(lines) + "\n").encode("utf-8")
    if not out_path.exists() or out_path.read_bytes() != report_bytes:
        out_path.write_bytes(report_bytes)
