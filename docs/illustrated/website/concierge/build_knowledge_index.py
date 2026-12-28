#!/usr/bin/env python3
"""
MineralAtlas Website-Only AI Concierge Knowledge Index Generator.

Strictly confined to the public-facing website (docs/illustrated/website/concierge/).
Reads ONLY approved public-safe documentation & public scientific summaries (read-only)
and outputs deterministic, schema-validated website JSON artifacts:
  - docs/illustrated/website/concierge/knowledge-index.json
  - docs/illustrated/website/concierge/knowledge-manifest.json

Never touches Android code, Gradle configs, application assets, or private archives.
"""
from __future__ import annotations

import hashlib
import json
import re
import sys
from pathlib import Path
from typing import Any

CONCIERGE_DIR = Path(__file__).resolve().parent
WEBSITE_DIR = CONCIERGE_DIR.parent
REPO_ROOT = WEBSITE_DIR.parents[2]
if str(CONCIERGE_DIR) not in sys.path:
    sys.path.insert(0, str(CONCIERGE_DIR))

import doc_extractor as dx

SCHEMA_VERSION = "2.0"
SITE_VERSION = "1.8.2"

ALLOWLISTED_PUBLIC_SOURCES = [
    "docs/illustrated/website/concierge/assistant-config.json",
    "docs/illustrated/website/concierge/curated-faq.json",
    "docs/illustrated/feature-coverage.json",
    "app/src/main/assets/knowledge/gemstone_encyclopedia.json",
    "app/src/main/assets/knowledge/treatments_synthetics.json",
    "app/src/main/assets/knowledge/trade_color_terms.json",
    "app/src/main/assets/knowledge/origins_phenomena.json",
]

RAW_FILE_RE = re.compile(r"\.(pdf|wmf|eps|sqlite|jsonl|mdb|xlsx|jks|keystore)\b", re.IGNORECASE)
SECRET_RE = re.compile(r"(BEGIN\s+PRIVATE\s+KEY|storePassword\s*=|AIza[0-9A-Za-z_-]{20,})", re.IGNORECASE)


def sha256_bytes(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def clean(val: Any, max_len: int = 0) -> str:
    if val is None:
        return ""
    s = re.sub(r"\s+", " ", str(val)).strip()
    s = RAW_FILE_RE.sub("", s)
    s = re.sub(r"\s+", " ", s).strip()
    if max_len > 0 and len(s) > max_len:
        s = s[: max_len - 1].rstrip(" ,;:-") + "…"
    return s


def uniq(items: list[str], limit: int = 16) -> list[str]:
    seen: set[str] = set()
    out: list[str] = []
    for raw in items:
        v = clean(raw)
        if not v:
            continue
        k = v.lower()
        if k not in seen:
            seen.add(k)
            out.append(v)
            if len(out) >= limit:
                break
    return out


def load_json(rel: str) -> dict[str, Any]:
    return json.loads((REPO_ROOT / rel).read_text(encoding="utf-8"))


def make_entry(
    *,
    entry_id: str,
    category: str,
    title: str,
    summary: str,
    details: str,
    keywords: list[str],
    synonyms: list[str] | None = None,
    related_questions: list[str] | None = None,
    source_label: str = "MineralAtlas Public Documentation",
    links: list[dict[str, Any]] | None = None,
) -> dict[str, Any]:
    return {
        "id": clean(entry_id),
        "projectId": "mineralatlas",
        "category": clean(category),
        "title": clean(title),
        "summary": clean(summary, 420),
        "details": clean(details, 1400),
        "keywords": uniq(keywords, 18),
        "synonyms": uniq(synonyms or [], 10),
        "relatedQuestions": uniq(related_questions or [], 4),
        "sourceLabel": clean(source_label),
        "links": links or [],
    }


def extract_gemstones() -> tuple[list[dict[str, Any]], list[dict[str, Any]]]:
    data = load_json("app/src/main/assets/knowledge/gemstone_encyclopedia.json")
    entries: list[dict[str, Any]] = []
    compact: list[dict[str, Any]] = []

    for g in data.get("gemstones", []):
        gid = clean(g["id"])
        name = clean(g["name"])
        species = clean(g.get("species", ""))
        group = clean(g.get("group", ""))
        crys = clean(g.get("crystalSystem", ""))
        optic = clean(g.get("opticCharacter", ""))
        sign = clean(g.get("opticSign", ""))
        ri_min, ri_max = g.get("riMin"), g.get("riMax")
        sg_min, sg_max = g.get("sgMin"), g.get("sgMax")
        mohs_min, mohs_max = g.get("mohsMin"), g.get("mohsMax")
        dr = clean(g.get("dr", ""))
        pleo = clean(g.get("pleochroism", ""))
        raw_t = g.get("treatments") or g.get("commonTreatments") or []
        treatments = [clean(t) for t in (raw_t if isinstance(raw_t, list) else [raw_t]) if clean(t)]
        raw_l = g.get("lookalikes") or g.get("lookAlikes") or []
        lookalikes = [clean(x) for x in (raw_l if isinstance(raw_l, list) else [raw_l]) if clean(x)]
        otl = bool((isinstance(ri_min, (int, float)) and ri_min > 1.81) or (isinstance(ri_max, (int, float)) and ri_max > 1.81))

        if isinstance(ri_min, (int, float)) and isinstance(ri_max, (int, float)):
            ri_str = f"{ri_min:.3f}" if ri_min == ri_max else f"{ri_min:.3f}-{ri_max:.3f}"
        elif isinstance(ri_min, (int, float)):
            ri_str = f"{ri_min:.3f}"
        else:
            ri_str = "Variable"

        if isinstance(sg_min, (int, float)) and isinstance(sg_max, (int, float)):
            sg_str = f"{sg_min:.2f}" if sg_min == sg_max else f"{sg_min:.2f}-{sg_max:.2f}"
        elif isinstance(sg_min, (int, float)):
            sg_str = f"{sg_min:.2f}"
        else:
            sg_str = "Variable"

        if isinstance(mohs_min, (int, float)) and isinstance(mohs_max, (int, float)) and mohs_min != mohs_max:
            mohs_str = f"{mohs_min:g}-{mohs_max:g}"
        elif isinstance(mohs_min, (int, float)):
            mohs_str = f"{mohs_min:g}"
        else:
            mohs_str = "Variable"

        optic_full = f"{optic} {sign}".strip()
        compact.append({
            "id": gid,
            "name": name,
            "species": species,
            "group": group,
            "crystalSystem": crys,
            "optic": optic_full,
            "riMin": ri_min,
            "riMax": ri_max,
            "riDisplay": ri_str + (" (OTL)" if otl else ""),
            "dr": dr or ("None (SR)" if "isotropic" in optic.lower() or "sr" in optic.lower() else ""),
            "sgMin": sg_min,
            "sgMax": sg_max,
            "sgDisplay": sg_str,
            "mohs": mohs_str,
            "pleochroism": pleo,
            "treatments": treatments[:5],
            "lookAlikes": lookalikes[:5],
            "otl": otl,
        })

        summary = f"{name} ({species or group}): RI {ri_str}{' (OTL)' if otl else ''} · {('DR ' + dr + ' · ') if dr else ''}SG {sg_str} · Mohs {mohs_str} · Optics: {optic_full or 'See profile'} · System: {crys or 'See profile'}."
        details = " ".join(filter(None, [
            f"Pleochroism: {pleo}." if pleo else "",
            f"Common treatments: {', '.join(treatments[:5])}." if treatments else "",
            f"Common look-alikes: {', '.join(lookalikes[:5])}." if lookalikes else "",
            "Educational reference only — never a laboratory identification verdict.",
        ]))
        entries.append(make_entry(
            entry_id=f"gem.{gid}",
            category="Gemstone Profile",
            title=name,
            summary=summary,
            details=details,
            keywords=[name, species, group, crys, optic, ri_str, sg_str] + lookalikes[:4] + treatments[:3],
            related_questions=[
                f"Compare {name} and {lookalikes[0]}" if lookalikes else "Compare ruby and red spinel",
                f"What treatments affect {name}?",
                "How do I install MineralAtlas?",
            ],
            source_label="MineralAtlas Gemstone Encyclopedia (Public Summary)",
            links=[
                {"label": "Gemstone Encyclopedia (Web)", "href": "./web/#gemstone-encyclopedia"},
                {"label": "Explore Features", "href": "#features"},
            ],
        ))
    return entries, compact


def extract_features_and_calcs() -> list[dict[str, Any]]:
    cov = load_json("docs/illustrated/feature-coverage.json")
    fg_map = dx.extract_field_guide(REPO_ROOT)
    oi_map = dx.extract_operating_instructions(REPO_ROOT)
    sfr_map = dx.extract_formula_reference(REPO_ROOT)
    jc_map = dx.extract_calculator_manual(REPO_ROOT)
    mtr = dx.extract_master_tutorials(REPO_ROOT)

    entries: list[dict[str, Any]] = []
    for f in cov.get("features", []):
        fid = clean(f.get("id", ""))
        name = clean(f.get("displayName", "") or f.get("name", ""))
        cat = clean(f.get("category", "Features")).replace("_", " ").title()
        desc = clean(f.get("description", ""))
        if not (fid and name and desc):
            continue
        anc = re.sub(r"[._]", "-", fid)
        fg = fg_map.get(anc) or {}
        oi = oi_map.get(fid) or oi_map.get(anc) or {}
        vids = mtr["by_feature"].get(fid) or []
        rel_ids = mtr["related_by_feature"].get(fid) or []

        detail_parts = []
        if oi.get("instructions"):
            detail_parts.append(f"Operating instructions: {clean(oi['instructions'], 520)}")
        if fg.get("exercise"):
            detail_parts.append(f"Field guide exercise: {clean(fg['exercise'], 400)}")
        if rel_ids:
            detail_parts.append(f"Related features: {', '.join(rel_ids[:5])}")
        if not detail_parts:
            detail_parts.append(f"Registered MineralAtlas feature ({cat}). Open the interactive Feature Explorer on this website or launch MineralAtlas Android v1.8.2 Full Edition.")

        links = [
            {"label": "Open Feature Explorer", "href": "#features"},
            {"label": "Operating Guide", "href": f"{dx.GITHUB_BLOB_BASE}docs/illustrated/OPERATING_INSTRUCTIONS.md#{oi.get('anchor', anc)}"},
        ]
        if vids:
            links.append({"label": f"Video: {vids[0]['title'][:38]}", "href": vids[0]["url"]})
        else:
            links.append({"label": "Launch Web App", "href": "./web/"})

        entries.append(make_entry(
            entry_id=f"feature.{fid}",
            category=f"Feature · {cat}",
            title=name,
            summary=desc,
            details="\n".join(detail_parts),
            keywords=[name, cat, fid, "how to use", "steps", "tutorial"] + [w for w in re.split(r"[^A-Za-z0-9]+", name) if len(w) > 2][:8],
            related_questions=[
                "How do I install MineralAtlas?",
                "What is the difference between the Web App and Android Full Edition?",
            ],
            source_label="MineralAtlas Illustrated Manuals & Feature Registry",
            links=links[:3],
        ))

    for m in cov.get("calculation_modes", []):
        mid = clean(m.get("id", ""))
        name = clean(m.get("name", ""))
        cat = clean(m.get("category", "Calculators"))
        sfr = sfr_map.get(mid) or {}
        jc = jc_map.get(mid) or {}
        vid = mtr["by_mode"].get(mid)
        formula = clean(sfr.get("relationship") or m.get("formula", ""))
        inputs = clean(sfr.get("inputs") or jc.get("inputs") or "")
        outputs = clean(jc.get("outputs") or "")
        example = clean(m.get("example", ""))
        if not (mid and name):
            continue
        summary = f"{name} ({cat} calculator): {formula or 'Validated bench calculation mode in MineralAtlas.'}"
        detail_parts = []
        if inputs:
            detail_parts.append(f"Inputs & units: {inputs}")
        if outputs:
            detail_parts.append(f"Outputs: {outputs}")
        if example:
            detail_parts.append(f"Bench example: {example}")
        detail_parts.append("Explore all 60 jewelry engineering calculators in the Calculators section or run them live in MineralAtlas Web.")

        anc = sfr.get("anchor") or jc.get("anchor") or mid.replace("_", "-")
        links = [
            {"label": "Browse 60 Calculators", "href": "#calculators"},
            {"label": "Formula Reference", "href": f"{dx.GITHUB_BLOB_BASE}docs/illustrated/SCIENTIFIC_FORMULA_REFERENCE.md#{anc}"},
        ]
        if vid:
            links.append({"label": "Watch Calculator Video", "href": vid["url"]})
        else:
            links.append({"label": "Launch Web App", "href": "./web/"})

        entries.append(make_entry(
            entry_id=f"calc.{mid}",
            category=f"Calculator · {cat}",
            title=name,
            summary=summary,
            details="\n".join(detail_parts),
            keywords=[name, cat, "calculator", "formula", "equation", "how to"] + [w for w in re.split(r"[^A-Za-z0-9]+", name) if len(w) > 2][:8],
            related_questions=[
                "Which scientific calculators and laboratories are included?",
                "How do I install MineralAtlas?",
            ],
            source_label="MineralAtlas Formula Reference & Calculator Manual",
            links=links[:3],
        ))
    return entries


def extract_treatments_trade_phenomena() -> list[dict[str, Any]]:
    entries: list[dict[str, Any]] = []
    ts = load_json("app/src/main/assets/knowledge/treatments_synthetics.json")
    for c in ts.get("enhancementCodes", []):
        code = clean(c.get("code", ""))
        name = clean(c.get("name", ""))
        entries.append(make_entry(
            entry_id=f"treat.code.{code.lower()}",
            category="Treatments & Enhancement Codes",
            title=f"Enhancement Code {code} — {name}",
            summary=f"{clean(c.get('system', ''))} code {code} ({name}): {clean(c.get('meaning', ''))}",
            details=f"Common gemstones: {', '.join(clean(x) for x in c.get('commonGems', []))}. Care warning: {clean(c.get('careWarning', ''))}",
            keywords=[code, f"code {code}", name, "treatment", "enhancement", "disclosure"] + [clean(x) for x in c.get("commonGems", [])[:5]],
            source_label="AGTA / CIBJO / LMHC Reference",
            links=[{"label": "Treatments & Codes (Web)", "href": "./web/#treatments-synthetics"}],
        ))

    tc = load_json("app/src/main/assets/knowledge/trade_color_terms.json")
    for t in tc.get("terms", []):
        tid = clean(t.get("id", ""))
        term = clean(t.get("term", ""))
        species = clean(t.get("gemstoneSpecies", ""))
        entries.append(make_entry(
            entry_id=f"tradecolor.{tid}",
            category="Trade Color Terms",
            title=f"{term} ({species})",
            summary=f"{term} ({species}): {clean(t.get('scientificDescription', ''))}",
            details=f"Lab criteria: {clean(t.get('labCriteria', ''))} Origin limitations: {clean(t.get('originLimitations', ''))}",
            keywords=[term, species, "trade color", "origin", "laboratory criteria"],
            source_label="MineralAtlas Trade Color Atlas",
            links=[{"label": "Trade Color Terms (Web)", "href": "./web/#trade-color-terms"}],
        ))

    op = load_json("app/src/main/assets/knowledge/origins_phenomena.json")
    for ph in op.get("opticalPhenomena", []):
        pid = clean(ph.get("id", ""))
        name = clean(ph.get("name", ""))
        gems = [clean(x) for x in ph.get("classicGems", [])]
        entries.append(make_entry(
            entry_id=f"phenom.{pid}",
            category="Optical Phenomena",
            title=name,
            summary=f"{name}: {clean(ph.get('mechanism', ''))} Classic gemstones: {', '.join(gems[:5])}.",
            details=f"Structural cause: {clean(ph.get('structuralCause', ''))} Cutting note: {clean(ph.get('cuttingRequirement', ''))}",
            keywords=[name, "optical phenomenon", "phenomena"] + gems[:5],
            source_label="MineralAtlas Optical Phenomena Atlas",
            links=[{"label": "Optical Phenomena (Web)", "href": "./web/#optical-phenomena"}],
        ))
    return entries


def validate(entries: list[dict[str, Any]]) -> list[str]:
    errs: list[str] = []
    seen: set[str] = set()
    for e in entries:
        eid = e["id"]
        if eid in seen:
            errs.append(f"Duplicate id: {eid}")
        seen.add(eid)
        if not e["title"] or not e["summary"]:
            errs.append(f"Empty title/summary: {eid}")
        blob = json.dumps(e, ensure_ascii=False)
        if SECRET_RE.search(blob):
            errs.append(f"Secret match: {eid}")
        if RAW_FILE_RE.search(e["summary"]):
            errs.append(f"Raw filename in summary: {eid}")
    return errs


def build() -> dict[str, Any]:
    config = load_json("docs/illustrated/website/concierge/assistant-config.json")
    curated = load_json("docs/illustrated/website/concierge/curated-faq.json")

    entries: list[dict[str, Any]] = []
    for c in curated.get("entries", []):
        entries.append(make_entry(
            entry_id=c["id"],
            category=c["category"],
            title=c["title"],
            summary=c["summary"],
            details=c.get("details", ""),
            keywords=c.get("keywords", []),
            synonyms=c.get("synonyms", []),
            related_questions=c.get("relatedQuestions", []),
            source_label=c.get("sourceLabel", "MineralAtlas Public Website"),
            links=c.get("links", []),
        ))

    gem_entries, compact_gems = extract_gemstones()
    entries.extend(gem_entries)
    entries.extend(extract_features_and_calcs())
    entries.extend(extract_treatments_trade_phenomena())

    # Sync all verified public YouTube tutorial & demo videos from VIDEO_MANIFEST.json
    public_videos = dx.extract_public_videos(REPO_ROOT, section_anchor="#videos")
    for v in public_videos:
        if v["tutorialKind"] == "calculator":
            continue
        dur_tag = f" ({v['durationDisplay']})" if v["durationDisplay"] else ""
        ver_tag = f"v{v['version']} Build {v['build']}" if v["version"] and v["build"] else (f"v{v['version']}" if v["version"] else "")
        summary = f"Video tutorial — {v['title']}{dur_tag} [{v['category']}]: {v['summary'] or 'Verified public MineralAtlas video walkthrough on YouTube.'}"
        details = " ".join(filter(None, [
            f"Recorded on {ver_tag}." if ver_tag else "",
            f"Playlist: {v['playlistTitle']}." if v["playlistTitle"] else "",
            f"Watch directly on YouTube ({v['url']}) or browse the full Video Tutorial Library (#videos).",
        ]))
        entries.append(make_entry(
            entry_id=f"video.{v['id']}",
            category="Video Tutorials",
            title=f"Video Tutorial: {v['title']}{dur_tag}",
            summary=summary,
            details=details,
            keywords=[v["title"], v["category"], "video", "tutorial", "walkthrough", "demo", "youtube", "watch"] + v["featureIds"][:4] + [w for w in re.split(r"[^A-Za-z0-9]+", v["title"]) if len(w) > 2][:8],
            synonyms=["demo video", "video walkthrough", "how it works"],
            related_questions=[
                "Do you have a video tutorial?",
                "Show me a demo of how MineralAtlas works",
                "How do I install MineralAtlas?",
            ],
            source_label="MineralAtlas Video Tutorial Library",
            links=[
                {"label": f"Watch Video{dur_tag}", "href": v["url"]},
                {"label": "Video Tutorial Library", "href": "#videos"},
            ],
        ))

    # Comprehensive section-level public documentation, tutorials, practical examples, workflows, releases & roadmap
    doc_entries, doc_section_counts = dx.extract_markdown_sections(REPO_ROOT, "main")
    for de in doc_entries:
        entries.append(make_entry(
            entry_id=de["id"],
            category=de["category"],
            title=de["title"],
            summary=clean(de["summary"]),
            details=clean(de["details"]),
            keywords=de.get("keywords", []),
            synonyms=de.get("synonyms", []),
            related_questions=de.get("relatedQuestions", []),
            source_label=de.get("sourceLabel", "MineralAtlas Public Documentation"),
            links=de.get("links", []),
        ))

    entries.sort(key=lambda x: x["id"])
    compact_gems.sort(key=lambda x: x["name"].lower())

    errors = validate(entries)
    if errors:
        raise RuntimeError("Validation failed:\n" + "\n".join(errors[:20]))

    all_source_rels = list(dict.fromkeys(
        ALLOWLISTED_PUBLIC_SOURCES
        + dx.STRUCTURED_MANUAL_FILES
        + sorted(doc_section_counts.keys())
    ))
    sources = []
    for rel in all_source_rels:
        p = REPO_ROOT / rel
        if not p.exists():
            continue
        raw = p.read_bytes()
        sources.append({"source": rel, "bytes": len(raw), "sha256": sha256_bytes(raw)})

    # Structured Tool & Site Catalog JSON for Intent-First Routing & Cloudflare Workers AI Grounding
    main_tool_catalog = [
        {"id": "weight-estimator", "title": "Gemstone & Diamond Weight Estimator", "shortName": "Weight Estimator (Web)", "route": "./web/#weight-estimator", "purpose": "Estimate diamond or gemstone carat weight from cut shape, mm dimensions, depth & SG", "requiredInputs": ["cut shape (round, oval, princess, emerald cut)", "length & width in mm", "total depth in mm", "gemstone species / SG"], "exampleGoals": ["calculate weight of a diamond", "how many carats is my diamond", "mm to carat"]},
        {"id": "cabochon-weight", "title": "Cabochon Weight Estimator", "shortName": "Cabochon Weight (Web)", "route": "./web/#cabochon-weight", "purpose": "Estimate domed cabochon carat weight from mm dimensions & SG", "requiredInputs": ["cabochon shape", "length, width & dome height in mm", "gemstone species / SG"], "exampleGoals": ["estimate cabochon weight"]},
        {"id": "reverse-weight", "title": "Reverse Weight Estimator", "shortName": "Reverse Weight (Web)", "route": "./web/#reverse-weight", "purpose": "Solve mm dimensions from a known carat weight, cut shape & SG", "requiredInputs": ["carat weight", "cut shape", "gemstone species / SG"], "exampleGoals": ["carat to mm", "how wide is a 1.5 carat round diamond"]},
        {"id": "parcel-calculator", "title": "Melee & Parcel Calculator", "shortName": "Melee & Parcel (Web)", "route": "./web/#parcel-calculator", "purpose": "Calculate total parcel carat weight and melee stone counts", "requiredInputs": ["melee mm diameter", "stone count or parcel weight"], "exampleGoals": ["count melee diamonds in parcel"]},
        {"id": "specific-gravity", "title": "Specific Gravity Calculator", "shortName": "SG Calculator (Web)", "route": "./web/#specific-gravity", "purpose": "Compute hydrostatic SG = W_air / (W_air - W_water) and match gemstone candidates", "requiredInputs": ["weight in air", "submerged weight in water"], "exampleGoals": ["calculate specific gravity", "what is specific gravity"]},
        {"id": "precious-metals", "title": "Precious Metals & Alloy Suite", "shortName": "Precious Metals (Web)", "route": "./web/#precious-metals", "purpose": "Calculate gold/silver/platinum melt value, karat/fineness conversions & alloy mixing", "requiredInputs": ["gross metal weight", "karat or fineness", "your spot price per troy oz"], "exampleGoals": ["calculate scrap gold melt value", "mix 14k gold to 18k"]},
        {"id": "ring-size-converter", "title": "Ring Size Converter", "shortName": "Ring Size Converter (Web)", "route": "./web/#ring-size-converter", "purpose": "Convert US, UK, EU, ISO, JP ring sizes and mm inside diameter", "requiredInputs": ["ring size or inside mm diameter"], "exampleGoals": ["convert US ring size to UK and EU"]},
        {"id": "pearl-strand", "title": "Pearl Strand Calculator", "shortName": "Pearl Strand (Web)", "route": "./web/#pearl-strand", "purpose": "Estimate pearl count, momme and carat weight for necklace strands", "requiredInputs": ["pearl diameter in mm", "strand length"], "exampleGoals": ["how many pearls in an 18 inch necklace"]},
        {"id": "pearl-weight", "title": "Pearl Weight & Momme Calculator", "shortName": "Pearl Weight (Web)", "route": "./web/#pearl-weight", "purpose": "Convert momme, pearl grains, grams and carats", "requiredInputs": ["pearl mass or mm diameter"], "exampleGoals": ["convert momme to grams and carats"]},
        {"id": "molar-mass", "title": "Molar Mass Calculator", "shortName": "Molar Mass (Web)", "route": "./web/#molar-mass", "purpose": "Calculate exact IUPAC molecular weight and elemental percentages for mineral formulas", "requiredInputs": ["chemical formula (e.g., Be3Al2Si6O18)"], "exampleGoals": ["calculate molar mass of beryl"]},
        {"id": "separation-assistant", "title": "Natural vs. Synthetic Separation Assistant", "shortName": "Separation Assistant (Web)", "route": "./web/#separation-assistant", "purpose": "Step-by-step bench separation between natural, synthetic, and simulant gemstones", "requiredInputs": ["gemstone species", "microscopy or optical observations"], "exampleGoals": ["tell if a ruby is synthetic", "natural vs synthetic separation"]},
        {"id": "treatments-synthetics", "title": "Treatments & Synthetics Guide", "shortName": "Treatments & Synthetics (Web)", "route": "./web/#treatments-synthetics", "purpose": "Review Verneuil, flux, hydrothermal, CVD/HPHT diagnostics and AGTA enhancement codes", "requiredInputs": ["gemstone species or enhancement code"], "exampleGoals": ["synthetic ruby clues", "emerald fracture filling"]},
        {"id": "advanced-spectroscopy", "title": "Advanced Spectroscopy Atlas", "shortName": "Spectroscopy (Web)", "route": "./web/#advanced-spectroscopy", "purpose": "Check diagnostic chromium, iron & rare-earth absorption spectra", "requiredInputs": ["gemstone species or nm absorption lines"], "exampleGoals": ["ruby vs spinel spectrum", "absorption bands"]},
        {"id": "lgd-screening", "title": "Lab-Grown Diamond (LGD) Screening", "shortName": "LGD Screening (Web)", "route": "./web/#lgd-screening", "purpose": "Review CVD & HPHT diamond screening workflows and lab referral triggers", "requiredInputs": ["UV fluorescence / strain observations"], "exampleGoals": ["screen CVD and HPHT lab-grown diamonds"]},
        {"id": "gemstone-comparison", "title": "Side-by-Side Gemstone Comparison", "shortName": "Gemstone Compare (Web)", "route": "./web/#gemstone-comparison", "purpose": "Compare 2-4 gemstones across RI, DR, SG, Mohs, crystal system & separations", "requiredInputs": ["two or more gemstone names"], "exampleGoals": ["compare ruby and red spinel", "compare diamond and moissanite"]},
        {"id": "identify-gemology", "title": "Gemstone Identification Engine", "shortName": "Gemstone ID (Web)", "route": "./web/#identify-gemology", "purpose": "Filter gemstone candidates by color, RI, DR, SG, Mohs & phenomena", "requiredInputs": ["color", "RI / SG / optic character"], "exampleGoals": ["identify unknown gemstone"]},
        {"id": "ri-lookup", "title": "Refractive Index (RI) Lookup", "shortName": "RI Lookup (Web)", "route": "./web/#ri-lookup", "purpose": "Look up matching minerals & gems by refractometer RI reading", "requiredInputs": ["measured RI reading (e.g., 1.762)"], "exampleGoals": ["which stone has RI 1.762"]},
        {"id": "colorlab", "title": "Perceptual ColorLab", "shortName": "ColorLab (Web)", "route": "./web/#colorlab", "purpose": "Evaluate 31-hue colorimetry, CIE Lab/OKLCH, CIEDE2000 and procedural facet optics", "requiredInputs": ["hue, tone & saturation"], "exampleGoals": ["grade gemstone color"]},
        {"id": "opal-lab", "title": "Opal Laboratory", "shortName": "Opal Lab (Web)", "route": "./web/#opal-lab", "purpose": "Classify opal body tone, play-of-color & hydrophane water testing", "requiredInputs": ["body tone", "hydrophane observations"], "exampleGoals": ["check if Ethiopian opal is hydrophane"]},
        {"id": "trade-disclosure", "title": "Trade Disclosure & Misnomer Checker", "shortName": "Trade Disclosure (Web)", "route": "./web/#trade-disclosure", "purpose": "Screen gemstone descriptions for FTC 16 CFR Part 23 misnomers & disclosures", "requiredInputs": ["trade term or description"], "exampleGoals": ["check FTC misnomer"]},
        {"id": "install-section", "title": "Downloads & Google Play Closed Testing", "shortName": "Downloads & Install", "route": "#install", "purpose": "Download MineralAtlas v1.8.2 Full Edition APK, verify SHA-256, or join Google Play Closed Testing", "requiredInputs": [], "exampleGoals": ["download MineralAtlas", "install Android APK", "join Google Play Closed Testing"]},
        {"id": "web-app-section", "title": "MineralAtlas Web PWA (92 Tools)", "shortName": "Launch Web App", "route": "./web/", "purpose": "Open the standalone offline MineralAtlas Web workstation in any browser", "requiredInputs": [], "exampleGoals": ["use MineralAtlas on iPhone or desktop", "web vs android"]},
        {"id": "features-section", "title": "Interactive Feature Explorer (100 Features)", "shortName": "Feature Explorer", "route": "#features", "purpose": "Explore all 100 documented MineralAtlas features and bench exercises", "requiredInputs": [], "exampleGoals": ["browse features"]},
        {"id": "calculators-section", "title": "60 Jewelry Engineering Calculators", "shortName": "60 Calculators", "route": "#calculators", "purpose": "Inspect all 60 calculation modes, formulas and worked examples", "requiredInputs": [], "exampleGoals": ["browse calculators"]},
        {"id": "videos-section", "title": "Video Tutorial Library", "shortName": "Video Library", "route": "#videos", "purpose": f"Watch {len(public_videos)} verified YouTube tutorials, the 48s v1.8.2 App Preview, and Build 64 walkthroughs (Weight Estimator, Diamond Price, Recut Yield, Dealer Workbench, Spectroscopy)", "requiredInputs": [], "exampleGoals": ["do you have a video tutorial", "show me a demo of how this works", "watch a walkthrough"]},
    ]

    payload = {
        "schemaVersion": "2.1",
        "projectId": "mineralatlas",
        "siteVersion": SITE_VERSION,
        "config": config,
        "toolCatalog": main_tool_catalog,
        "videos": public_videos,
        "gemstones": compact_gems,
        "entries": entries,
    }
    out_bytes = (json.dumps(payload, ensure_ascii=True, separators=(",", ":"), sort_keys=True) + "\n").encode("utf-8")
    idx_path = CONCIERGE_DIR / "knowledge-index.json"
    if not idx_path.exists() or idx_path.read_bytes() != out_bytes:
        idx_path.write_bytes(out_bytes)

    manifest = {
        "schemaVersion": SCHEMA_VERSION,
        "projectId": "mineralatlas",
        "siteVersion": SITE_VERSION,
        "entryCount": len(entries),
        "gemstoneCount": len(compact_gems),
        "videoCount": len(public_videos),
        "currentBuildVideoCount": sum(1 for v in public_videos if v.get("build") == 64),
        "docSectionCount": sum(doc_section_counts.values()),
        "docFilesIndexed": len(doc_section_counts) + len(dx.STRUCTURED_MANUAL_FILES),
        "indexBytes": len(out_bytes),
        "indexSha256": sha256_bytes(out_bytes),
        "sourceInventory": sources,
        "validation": {"passed": True, "errorCount": 0, "privateSourcesIncluded": False},
    }
    manifest_bytes = (json.dumps(manifest, indent=2, sort_keys=True) + "\n").encode("utf-8")
    m_path = CONCIERGE_DIR / "knowledge-manifest.json"
    if not m_path.exists() or m_path.read_bytes() != manifest_bytes:
        m_path.write_bytes(manifest_bytes)
    return manifest


if __name__ == "__main__":
    m = build()
    print(json.dumps({k: m[k] for k in ("projectId", "entryCount", "gemstoneCount", "indexBytes", "indexSha256")}, indent=2))
