"""Deterministic knowledge index generator for MineralAtlas Web Scientific Assistant.

Reads ONLY verified public-safe sources inside this repository (read-only):
  - docs/web/concierge/assistant-config.json
  - docs/web/concierge/curated-faq.json
  - docs/web/js/tools-registry.js (all 99 cataloged workstation tools + #routes)
  - docs/illustrated/feature-coverage.json (all 60 scientific calculation modes & formulas)
  - docs/web/data/dictionary_index.json (318 curated scientific/optics/gemology/mineralogy terms)
  - app/src/main/assets/knowledge/gemstone_encyclopedia.json (read-only public reference)
  - app/src/main/assets/knowledge/treatments_synthetics.json (read-only public reference)
  - app/src/main/assets/knowledge/trade_color_terms.json (read-only public reference)
  - app/src/main/assets/knowledge/origins_phenomena.json (read-only public reference)

Outputs strictly inside docs/web/concierge/:
  - knowledge-index.json
  - knowledge-manifest.json
"""
from __future__ import annotations

import hashlib
import json
import re
import sys
from pathlib import Path

CONCIERGE_DIR = Path(__file__).resolve().parent
WEB_DIR = CONCIERGE_DIR.parent
REPO_ROOT = WEB_DIR.parents[1]
MAIN_CONCIERGE_DIR = REPO_ROOT / "docs/illustrated/website/concierge"
if str(MAIN_CONCIERGE_DIR) not in sys.path:
    sys.path.insert(0, str(MAIN_CONCIERGE_DIR))

import doc_extractor as dx

SOURCES = {
    "config": CONCIERGE_DIR / "assistant-config.json",
    "faq": CONCIERGE_DIR / "curated-faq.json",
    "registry": WEB_DIR / "js/tools-registry.js",
    "coverage": REPO_ROOT / "docs/illustrated/feature-coverage.json",
    "dictionary": WEB_DIR / "data/dictionary_index.json",
    "gemstones": REPO_ROOT / "app/src/main/assets/knowledge/gemstone_encyclopedia.json",
    "treatments": REPO_ROOT / "app/src/main/assets/knowledge/treatments_synthetics.json",
    "trade_colors": REPO_ROOT / "app/src/main/assets/knowledge/trade_color_terms.json",
    "phenomena": REPO_ROOT / "app/src/main/assets/knowledge/origins_phenomena.json",
}

FORBIDDEN_PATTERNS = [
    r"AIza[0-9A-Za-z_-]{35}",
    r"sk-[0-9A-Za-z]{20,}",
    r"ghp_[0-9A-Za-z]{20,}",
    r"MineralAtlas-release\.jks",
    r"keystore\.properties",
    r"C:\\Users\\",
    r"D:\\Development\\",
]


def sha256_bytes(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def clean_str(val) -> str:
    if val is None:
        return ""
    if isinstance(val, list):
        return ", ".join(clean_str(x) for x in val if x is not None)
    if isinstance(val, dict):
        return "; ".join(f"{k}: {clean_str(v)}" for k, v in val.items() if v not in (None, "", []))
    return re.sub(r"\s+", " ", str(val)).strip()


def parse_tools_registry(js_text: str) -> list[dict]:
    """Extract all 99 tool descriptors from docs/web/js/tools-registry.js deterministically."""
    tools = []
    # Match each object literal block inside TOOLS_REGISTRY = [...]
    obj_re = re.compile(r"\{\s*id:\s*\"([^\"]+)\"(.*?)\},", re.S)
    for m in obj_re.finditer(js_text):
        tid = m.group(1)
        body = m.group(2)

        def grab(field: str) -> str:
            fm = re.search(rf'\b{field}:\s*"((?:[^"\\]|\\.)*)"', body)
            if not fm:
                return ""
            return bytes(fm.group(1), "utf-8").decode("unicode_escape")

        android_only = bool(re.search(r"\bandroidOnly:\s*true\b", body))
        name = grab("name") or tid
        short_name = grab("shortName") or name
        category = grab("category") or "Tools"
        badge = grab("badge")
        summary = grab("summary")
        reason = grab("androidReason")
        tools.append(
            {
                "id": tid,
                "androidId": grab("androidId"),
                "name": name,
                "shortName": short_name,
                "category": category,
                "badge": badge,
                "summary": summary,
                "androidOnly": android_only,
                "androidReason": reason,
            }
        )
    return tools


def parse_range(raw) -> list[float] | None:
    if not raw:
        return None
    nums = [float(x) for x in re.findall(r"\d+(?:\.\d+)?", str(raw))]
    if not nums:
        return None
    return [min(nums), max(nums)]


def build() -> dict:
    config = json.loads(SOURCES["config"].read_text(encoding="utf-8"))
    faqs = json.loads(SOURCES["faq"].read_text(encoding="utf-8"))
    registry_tools = parse_tools_registry(SOURCES["registry"].read_text(encoding="utf-8"))
    coverage = json.loads(SOURCES["coverage"].read_text(encoding="utf-8"))
    dictionary = json.loads(SOURCES["dictionary"].read_text(encoding="utf-8"))
    gemstones_raw = json.loads(SOURCES["gemstones"].read_text(encoding="utf-8"))
    treatments_raw = json.loads(SOURCES["treatments"].read_text(encoding="utf-8"))
    trade_colors_raw = json.loads(SOURCES["trade_colors"].read_text(encoding="utf-8"))
    phenomena_raw = json.loads(SOURCES["phenomena"].read_text(encoding="utf-8"))

    entries: list[dict] = []
    tools_map: dict[str, dict] = {}

    # 1. Curated Scientific & Workstation FAQs
    for f in faqs:
        entries.append(
            {
                "id": f["id"],
                "kind": "faq",
                "category": f.get("category", "Science"),
                "title": f["title"],
                "keywords": f.get("keywords", []),
                "summary": f["summary"],
                "details": f.get("details", ""),
                "links": f.get("links", []),
                "followUps": f.get("followUps", []),
            }
        )

    # 2. All 99 MineralAtlas Web Workstation Tools enriched with Field Guide, Operating Instructions & Public YouTube Tutorials
    fg_map = dx.extract_field_guide(REPO_ROOT)
    oi_map = dx.extract_operating_instructions(REPO_ROOT)
    sfr_map = dx.extract_formula_reference(REPO_ROOT)
    jc_map = dx.extract_calculator_manual(REPO_ROOT)
    mtr = dx.extract_master_tutorials(REPO_ROOT)

    for t in registry_tools:
        tid = t["id"]
        aid = t["androidId"]
        anc = re.sub(r"[._]", "-", aid) if aid else tid
        fg = fg_map.get(anc) or {}
        oi = oi_map.get(aid) or oi_map.get(anc) or {}
        vids = mtr["by_feature"].get(aid) or []

        status_note = (
            f"Android-Only tool ({t['androidReason'] or 'requires native Android Full Edition'})."
            if t["androidOnly"]
            else f"Available directly in MineralAtlas Web ({t['badge'] or 'Full Web Parity'})."
        )
        summary = f"{t['name']} — {t['summary']} {status_note}".strip()
        href = f"#{tid}"
        links = [{"label": t["shortName"], "href": href}]
        if vids:
            links.append({"label": "Watch Video Tutorial", "href": vids[0]["url"]})
        if t["androidOnly"]:
            links.append({"label": "Android Full Edition", "href": "../#install"})

        detail_parts = []
        if t["androidOnly"]:
            detail_parts.append(f"Android-Only Gate: {t['androidReason']}")
        else:
            detail_parts.append(f"Open #{tid} in MineralAtlas Web to run {t['name']} offline in your browser.")
        if oi.get("instructions"):
            detail_parts.append(f"Operating instructions: {dx.clean_md(oi['instructions'])[:480]}")
        if fg.get("exercise"):
            detail_parts.append(f"Bench exercise: {dx.clean_md(fg['exercise'])[:360]}")

        tools_map[tid] = {
            "id": tid,
            "name": t["name"],
            "shortName": t["shortName"],
            "category": t["category"],
            "badge": t["badge"],
            "androidOnly": t["androidOnly"],
            "summary": t["summary"],
            "androidReason": t["androidReason"],
            "exercise": fg.get("exercise", "")[:360],
            "instructions": oi.get("instructions", "")[:480],
            "videoUrl": vids[0]["url"] if vids else "",
            "videoTitle": vids[0]["title"] if vids else "",
            "videoDuration": vids[0].get("durationDisplay", "") if vids else "",
        }
        entries.append(
            {
                "id": f"tool-{tid}",
                "kind": "tool",
                "toolId": tid,
                "category": t["category"],
                "title": t["name"],
                "keywords": [tid, t["shortName"], t["category"], aid, "tool", "how to use", "tutorial", "calculator" if "calc" in tid or "weight" in tid else "lab"],
                "summary": summary,
                "details": "\n".join(detail_parts),
                "links": links[:3],
                "followUps": [
                    f"How do I use {t['shortName']}?" if not t["androidOnly"] else "What is the difference between Web and Android Full Edition?",
                    "Which identification tool should I use?",
                ],
            }
        )

    # 3. All 60 Scientific Calculation Modes & Formulas enriched with SCIENTIFIC_FORMULA_REFERENCE.md & JEWELRY_CALCULATORS.md
    mode_route_hints = {
        "weight": "#weight-estimator",
        "carat": "#weight-estimator",
        "cabochon": "#cabochon-weight",
        "sg": "#specific-gravity",
        "gravity": "#specific-gravity",
        "ri": "#refractometer",
        "critical": "#critical-angle",
        "snell": "#critical-angle",
        "metal": "#precious-metals",
        "gold": "#precious-metals",
        "karat": "#precious-metals",
        "alloy": "#precious-metals",
        "melt": "#precious-metals",
        "ring": "#ring-size-converter",
        "pearl": "#pearl-weight",
        "melee": "#parcel-calculator",
        "parcel": "#parcel-calculator",
        "molar": "#molar-mass",
        "mohs": "#mohs-scale",
        "color": "#colorlab",
        "calibrated": "#calibrated-size",
    }
    for m in coverage.get("calculation_modes", []):
        mid = clean_str(m.get("id"))
        mname = clean_str(m.get("name"))
        mcat = clean_str(m.get("category") or "Formula")
        sfr = sfr_map.get(mid) or {}
        jc = jc_map.get(mid) or {}
        vid = mtr["by_mode"].get(mid)
        formula = clean_str(sfr.get("relationship") or m.get("formula"))
        inputs = clean_str(sfr.get("inputs") or jc.get("inputs"))
        outputs = clean_str(jc.get("outputs"))
        ex = m.get("independent_example") or {}
        ex_str = clean_str(ex) if isinstance(ex, dict) and ex else ""
        low = f"{mid} {mname} {mcat}".lower()
        route = "#home"
        for k, r in mode_route_hints.items():
            if k in low:
                route = r
                break
        summary = f"{mname} ({mcat})" + (f" — Formula: {formula}" if formula else "")
        dparts = []
        if inputs:
            dparts.append(f"Inputs & units: {inputs}")
        if outputs:
            dparts.append(f"Outputs: {outputs}")
        if ex_str:
            dparts.append(f"Verified benchmark example: {ex_str}")
        anc = sfr.get("anchor") or jc.get("anchor") or mid.replace("_", "-")
        flinks = [
            {"label": "Open Calculator", "href": route},
            {"label": "Formula Reference", "href": f"{dx.GITHUB_BLOB_BASE}docs/illustrated/SCIENTIFIC_FORMULA_REFERENCE.md#{anc}"},
        ]
        if vid:
            flinks.append({"label": "Watch Video", "href": vid["url"]})
        entries.append(
            {
                "id": f"formula-{mid}",
                "kind": "formula",
                "category": "Formulas",
                "title": mname,
                "keywords": [mid, mcat, "formula", "equation", "calculate", "inputs"],
                "summary": summary,
                "details": "\n".join(dparts),
                "links": flinks[:3],
                "followUps": ["How do I use the Gemstone Weight Estimator?", "What does specific gravity indicate?"],
            }
        )

    # 4. Curated Scientific Glossary Terms from docs/web/data/dictionary_index.json (318 non-mineral-profile entries)
    for d_ent in dictionary.get("entries", []):
        eid = clean_str(d_ent.get("id"))
        if eid.startswith("mineral-profile-"):
            continue
        term = clean_str(d_ent.get("t"))
        cat = clean_str(d_ent.get("c") or "Glossary")
        defn = clean_str(d_ent.get("d"))
        fx = clean_str(d_ent.get("fx"))
        rel = d_ent.get("r") or []
        abbr = d_ent.get("ab") or []
        if not term or (not defn and not fx):
            continue
        summary = defn if defn else fx
        details_parts = []
        if fx and fx != summary:
            details_parts.append(fx)
        if rel:
            details_parts.append("Related terms: " + ", ".join(clean_str(x) for x in rel[:8]))
        href = "#ref-optics" if cat.lower() == "optics" else "#ref-dictionary"
        entries.append(
            {
                "id": f"term-{eid}",
                "kind": "glossary",
                "category": cat,
                "title": term,
                "keywords": [cat, *abbr, *(d_ent.get("p") or [])[:3]],
                "summary": f"{term} ({cat}): {summary}",
                "details": "\n".join(details_parts),
                "links": [{"label": "Gemology Dictionary", "href": href}],
                "followUps": ["Explain birefringence", "Which identification tool should I use?"],
            }
        )

    # 5. Verified Gemstone Profiles (compact structured array for comparisons & numeric RI/SG/Mohs lookups)
    def fmt_range(lo, hi, dec=3):
        if lo is None and hi is None:
            return ""
        if lo is None:
            return f"{hi:.{dec}f}"
        if hi is None or abs(float(lo) - float(hi)) < 1e-9:
            return f"{float(lo):.{dec}f}"
        return f"{float(lo):.{dec}f}–{float(hi):.{dec}f}"

    gem_list = gemstones_raw if isinstance(gemstones_raw, list) else gemstones_raw.get("gemstones", gemstones_raw.get("items", []))
    gemstones: list[dict] = []
    for g in gem_list:
        name = clean_str(g.get("name") or g.get("commonName"))
        if not name:
            continue
        species = clean_str(g.get("species") or g.get("mineralSpecies") or g.get("mineral"))
        formula = clean_str(g.get("chemicalFormula") or g.get("formula"))
        crystal = clean_str(g.get("crystalSystem"))
        ri_min, ri_max = g.get("riMin"), g.get("riMax")
        sg_min, sg_max = g.get("sgMin"), g.get("sgMax")
        mohs_min, mohs_max = g.get("mohsMin"), g.get("mohsMax")
        ri_raw = clean_str(g.get("refractiveIndex") or g.get("ri")) or fmt_range(ri_min, ri_max, 3)
        dr_raw = clean_str(g.get("birefringence") or g.get("dr"))
        sg_raw = clean_str(g.get("specificGravity") or g.get("sg")) or fmt_range(sg_min, sg_max, 2)
        mohs_raw = clean_str(g.get("mohsHardness") or g.get("hardness")) or fmt_range(mohs_min, mohs_max, 1).replace(".0", "")
        optic = clean_str(g.get("opticCharacter") or g.get("opticalCharacter"))
        disp = clean_str(g.get("dispersion"))
        pleo = clean_str(g.get("pleochroism"))
        fluor = clean_str(g.get("uvSummary") or g.get("fluorescence") or g.get("uvFluorescence"))
        treatments = clean_str(g.get("treatments") or g.get("commonTreatments"))
        inclusions = clean_str(g.get("inclusions") or g.get("diagnosticInclusions"))
        key_sep = clean_str(g.get("separationKeys") or g.get("keySeparations") or g.get("lookalikes"))
        colors = clean_str(g.get("colors") or g.get("colorRange"))
        spectrum = clean_str(g.get("spectrumSummary"))

        g_obj = {
            "name": name,
            "species": species,
            "formula": formula,
            "crystalSystem": crystal,
            "ri": ri_raw,
            "riRange": [float(ri_min), float(ri_max)] if (ri_min is not None and ri_max is not None) else parse_range(ri_raw),
            "dr": dr_raw,
            "sg": sg_raw,
            "sgRange": [float(sg_min), float(sg_max)] if (sg_min is not None and sg_max is not None) else parse_range(sg_raw),
            "mohs": mohs_raw,
            "mohsRange": [float(mohs_min), float(mohs_max)] if (mohs_min is not None and mohs_max is not None) else parse_range(mohs_raw),
            "opticCharacter": optic,
            "dispersion": disp,
            "pleochroism": pleo,
            "fluorescence": fluor,
            "spectrum": spectrum,
            "treatments": treatments,
            "inclusions": inclusions,
            "separations": key_sep,
            "colors": colors,
        }
        gemstones.append(g_obj)

    # 6. Treatments, Enhancement Codes, Emerald Fillers & Synthetics/Simulants
    for i, item in enumerate(treatments_raw.get("enhancementCodes", [])):
        name = clean_str(item.get("name"))
        code = clean_str(item.get("code"))
        meaning = clean_str(item.get("meaning"))
        gems = clean_str(item.get("commonGems"))
        stab = clean_str(item.get("stability"))
        disc = clean_str(item.get("disclosurePhrase"))
        entries.append(
            {
                "id": f"enh-{i+1}",
                "kind": "treatment",
                "category": "Treatments & Synthetics",
                "title": f"{name} (Code {code})" if code else name,
                "keywords": ["treatment", "enhancement", code, name, gems],
                "summary": f"{name} ({code}): {meaning}" if code else f"{name}: {meaning}",
                "details": f"Common gems: {gems}\nStability: {stab}\nDisclosure: {disc}",
                "links": [
                    {"label": "Treatments & Synthetics", "href": "#treatments-synthetics"},
                    {"label": "Trade Disclosure", "href": "#trade-disclosure"},
                ],
                "followUps": ["What is the difference between natural and synthetic ruby?", "Explain fracture filling in emerald"],
            }
        )
    for i, item in enumerate(treatments_raw.get("emeraldFillers", [])):
        name = clean_str(item.get("name"))
        ri = clean_str(item.get("refractiveIndex"))
        flash = clean_str(item.get("flashEffect"))
        uv = clean_str(item.get("uvReaction"))
        stab = clean_str(item.get("stability"))
        entries.append(
            {
                "id": f"filler-{i+1}",
                "kind": "treatment",
                "category": "Treatments & Synthetics",
                "title": f"Emerald Fracture Filler — {name}",
                "keywords": ["emerald", "fracture filling", "clarity enhancement", "filler", name],
                "summary": f"{name} ({clean_str(item.get('category'))}): RI {ri}; flash effect: {flash}; UV: {uv}.",
                "details": f"Stability: {stab}\nCare: {clean_str(item.get('careGuidance'))}",
                "links": [{"label": "Treatments & Synthetics", "href": "#treatments-synthetics"}],
                "followUps": ["Compare emerald and green tourmaline", "Explain heat treatment in gemstones"],
            }
        )
    for i, item in enumerate(treatments_raw.get("syntheticsAndSimulants", [])):
        name = clean_str(item.get("name"))
        cat = clean_str(item.get("category"))
        imit = clean_str(item.get("imitatedGem"))
        diag = clean_str(item.get("keyDiagnostics"))
        tests = clean_str(item.get("benchTests"))
        entries.append(
            {
                "id": f"synth-{i+1}",
                "kind": "treatment",
                "category": "Treatments & Synthetics",
                "title": name,
                "keywords": ["synthetic", "simulant", "lab-grown", "cvd", "hpht", cat, imit, name],
                "summary": f"{name} ({cat}, imitates {imit}): {diag}",
                "details": f"Bench tests: {tests}\nLab referral required: {clean_str(item.get('labReferralRequired'))}",
                "links": [
                    {"label": "Treatments & Synthetics", "href": "#treatments-synthetics"},
                    {"label": "LGD Screening", "href": "#lgd-screening"},
                ],
                "followUps": ["Compare moissanite and diamond", "What is the difference between natural and synthetic ruby?"],
            }
        )

    # 7. Trade Color Terms (16 verified trade terms)
    for i, item in enumerate(trade_colors_raw.get("terms", [])):
        title = clean_str(item.get("term"))
        if not title:
            continue
        gem = clean_str(item.get("gemstoneSpecies"))
        desc = clean_str(item.get("scientificDescription") or item.get("commercialUsage"))
        crit = clean_str(item.get("labCriteria"))
        treat = clean_str(item.get("treatmentConsiderations"))
        entries.append(
            {
                "id": f"tradecolor-{i+1}",
                "kind": "trade_color",
                "category": "Trade Color Terms",
                "title": title,
                "keywords": [title.replace("'", ""), gem, "trade color", "color grade", "hue"],
                "summary": f"{title} ({gem}): {desc}",
                "details": (f"Lab criteria: {crit}\n" if crit else "") + (f"Treatments: {treat}" if treat else ""),
                "links": [
                    {"label": "Trade Color Terms", "href": "#trade-color-terms"},
                    {"label": "Perceptual ColorLab", "href": "#colorlab"},
                ],
                "followUps": ["How does Perceptual ColorLab work?", "How do I distinguish ruby from red spinel?"],
            }
        )

    # 8. Origins & Optical Phenomena (14 optical phenomena + 36 gem deposits)
    for i, item in enumerate(phenomena_raw.get("opticalPhenomena", [])):
        title = clean_str(item.get("name"))
        if not title:
            continue
        mech = clean_str(item.get("mechanism"))
        cause = clean_str(item.get("structuralCause"))
        gems = clean_str(item.get("classicGems"))
        entries.append(
            {
                "id": f"phenom-{i+1}",
                "kind": "phenomenon",
                "category": "Optical Phenomena",
                "title": title,
                "keywords": ["phenomenon", "optical", title, gems],
                "summary": f"{title}: {mech} Structural cause: {cause}",
                "details": f"Classic gemstones: {gems}\nViewing protocol: {clean_str(item.get('viewingProtocol'))}",
                "links": [{"label": "Optical Phenomena", "href": "#optical-phenomena"}],
                "followUps": ["Explain birefringence", "Explain pleochroism"],
            }
        )
    for i, item in enumerate(phenomena_raw.get("deposits", [])):
        title = clean_str(item.get("name"))
        country = clean_str(item.get("country"))
        gems = clean_str(item.get("primaryGems"))
        geol = clean_str(item.get("geology"))
        incl = clean_str(item.get("inclusions"))
        entries.append(
            {
                "id": f"deposit-{i+1}",
                "kind": "origin",
                "category": "Origins Atlas",
                "title": f"{title} ({country})" if country else title,
                "keywords": ["origin", "deposit", "locality", country, gems],
                "summary": f"{title}, {country} — Primary gems: {gems}. Geology: {geol}",
                "details": f"Characteristic inclusions: {incl}\nLimitations: {clean_str(item.get('limitations'))}",
                "links": [{"label": "Origins Atlas", "href": "#origins-atlas"}],
                "followUps": ["What are diagnostic gemstone inclusions?", "What is Pigeon Blood ruby?"],
            }
        )

    # 8b. Mirror all verified public YouTube tutorial & demo videos from VIDEO_MANIFEST.json
    public_videos = dx.extract_public_videos(REPO_ROOT, section_anchor="../#videos")
    android_to_web_id = {t["androidId"]: t["id"] for t in registry_tools if t.get("androidId")}
    for v in public_videos:
        matched_web_id = next((android_to_web_id[fid] for fid in v["featureIds"] if fid in android_to_web_id), "")
        v["webToolId"] = matched_web_id
        if v["tutorialKind"] == "calculator":
            continue
        dur_tag = f" ({v['durationDisplay']})" if v["durationDisplay"] else ""
        ver_tag = f"v{v['version']} Build {v['build']}" if v["version"] and v["build"] else (f"v{v['version']}" if v["version"] else "")
        vlinks = [{"label": f"Watch Video{dur_tag}", "href": v["url"]}]
        if matched_web_id:
            vlinks.append({"label": f"Open {tools_map[matched_web_id]['shortName']}", "href": f"#{matched_web_id}"})
        vlinks.append({"label": "Video Tutorial Library", "href": "../#videos"})
        entries.append(
            {
                "id": f"video-{v['id']}",
                "kind": "video",
                "category": "Video Tutorials",
                "title": f"Video Tutorial: {v['title']}{dur_tag}",
                "keywords": ["video", "tutorial", "walkthrough", "demo", "youtube", "watch", v["category"], v["title"], *v["featureIds"][:4]],
                "summary": f"Video tutorial — {v['title']}{dur_tag} [{v['category']}]: {v['summary'] or 'Verified public MineralAtlas video walkthrough on YouTube.'}",
                "details": " ".join(filter(None, [
                    f"Recorded on {ver_tag}." if ver_tag else "",
                    f"Playlist: {v['playlistTitle']}." if v["playlistTitle"] else "",
                    f"Watch directly on YouTube ({v['url']}) or browse all public tutorials at ../#videos.",
                ])),
                "links": vlinks[:3],
                "followUps": [
                    "Do you have a video tutorial?",
                    "Show me a demo of how this works",
                    "Which identification tool should I use?",
                ],
            }
        )

    # 9. Section-Level Public Scientific Documentation, Tutorials, Practical Examples & Workflows
    doc_entries, doc_section_counts = dx.extract_markdown_sections(REPO_ROOT, "web")
    entries.extend(doc_entries)
    entries.sort(key=lambda x: str(x.get("id", "")))
    gemstones.sort(key=lambda x: str(x.get("name", "")).lower())

    # 10. Structured Tool Catalog JSON for Intent-First Routing & Cloudflare Workers AI Grounding
    TOOL_INTENT_SPECS = {
        "weight-estimator": {
            "requiredInputs": ["gemstone/diamond cut shape (e.g., round brilliant, oval, princess, emerald cut)", "length & width in mm", "total depth in mm", "gemstone species or Specific Gravity (SG)"],
            "exampleGoals": ["calculate weight of a diamond", "how many carats is my diamond", "convert mm dimensions to carat weight", "estimate mounted gemstone weight"],
            "taskPhrases": ["weight of a diamond", "diamond weight", "how many carats", "what carat", "mm to carat", "mm wide", "calculate weight", "estimate carat", "carat weight", "mounted stone weight", "stone weight"],
        },
        "cabochon-weight": {
            "requiredInputs": ["cabochon cut profile", "length & width in mm", "dome height/depth in mm", "gemstone species / SG"],
            "exampleGoals": ["estimate cabochon carat weight", "calculate weight of an oval cabochon"],
            "taskPhrases": ["cabochon weight", "domed stone weight", "cab weight"],
        },
        "reverse-weight": {
            "requiredInputs": ["known carat weight", "cut shape", "gemstone species / SG"],
            "exampleGoals": ["find mm dimensions from carat weight", "how wide is a 1 carat round diamond", "carat to mm"],
            "taskPhrases": ["carat to mm", "how wide is a", "dimensions from carat", "reverse weight", "mm size of a"],
        },
        "parcel-calculator": {
            "requiredInputs": ["stone diameter or average weight per stone", "stone count or total parcel carat weight"],
            "exampleGoals": ["calculate total carat weight of melee parcel", "how many 2mm melee diamonds in 1 carat", "melee parcel count"],
            "taskPhrases": ["melee", "parcel weight", "stone count", "matched pair", "how many stones"],
        },
        "specific-gravity": {
            "requiredInputs": ["dry weight in air (g or ct)", "submerged weight in distilled water (g or ct)"],
            "exampleGoals": ["calculate specific gravity hydrostatically", "measure gemstone density with water", "identify stone by specific gravity"],
            "taskPhrases": ["calculate specific gravity", "measure specific gravity", "hydrostatic", "weight in water", "density test"],
        },
        "precious-metals": {
            "requiredInputs": ["gross metal weight (g, dwt, or ozt)", "karat or millesimal fineness (e.g., 14K / 585, 18K / 750, 950 Pt)", "your current spot price per troy oz"],
            "exampleGoals": ["calculate gold melt value", "convert 14k or 18k karat to fineness", "mix gold alloy to change karat", "calculate scrap gold payout"],
            "taskPhrases": ["melt value", "scrap gold", "gold weight", "karat to fineness", "alloy mixing", "pure gold content", "how much gold", "precious metal value", "platinum value", "silver melt"],
        },
        "ring-size-converter": {
            "requiredInputs": ["known ring size (US, UK, EU, ISO, JP) or inside diameter/circumference in mm"],
            "exampleGoals": ["convert US ring size to UK or EU", "find ring size from mm diameter"],
            "taskPhrases": ["ring size", "convert ring", "us to uk ring", "finger diameter", "ring circumference"],
        },
        "calibrated-size": {
            "requiredInputs": ["cut shape", "standard calibrated mm dimensions"],
            "exampleGoals": ["check standard calibrated gemstone sizes", "look up calibrated mm weight chart"],
            "taskPhrases": ["calibrated size", "calibrated stone", "standard mm size"],
        },
        "pearl-weight": {
            "requiredInputs": ["pearl diameter in mm or weight in momme / grains / carats"],
            "exampleGoals": ["convert momme to grams or carats", "estimate pearl weight from mm diameter"],
            "taskPhrases": ["pearl weight", "momme", "pearl grain"],
        },
        "pearl-strand": {
            "requiredInputs": ["pearl diameter in mm", "strand length in inches or cm"],
            "exampleGoals": ["how many pearls in an 18 inch necklace", "calculate pearl strand weight and count"],
            "taskPhrases": ["pearl strand", "pearls in a necklace", "necklace length", "pearl count"],
        },
        "molar-mass": {
            "requiredInputs": ["chemical formula (e.g., Be3Al2Si6O18, Al2O3, SiO2)"],
            "exampleGoals": ["calculate molar mass of a mineral formula", "compute elemental percentage by weight"],
            "taskPhrases": ["molar mass", "molecular weight", "formula weight", "elemental percentage"],
        },
        "unit-converter": {
            "requiredInputs": ["value", "source unit and target unit (ct, g, mg, dwt, ozt, gr, momme)"],
            "exampleGoals": ["convert grams to carats", "convert pennyweights to grams", "convert troy ounces to grams"],
            "taskPhrases": ["grams to carats", "carats to grams", "dwt to grams", "pennyweight", "troy ounce", "convert units"],
        },
        "identify-gemology": {
            "requiredInputs": ["color", "optical character (SR/DR)", "measured RI / SG / Mohs if available"],
            "exampleGoals": ["identify an unknown faceted gemstone", "narrow down gem candidates by properties"],
            "taskPhrases": ["identify gemstone", "identify this gem", "what gemstone is", "unknown stone", "gem identification"],
        },
        "identify-mineralogy": {
            "requiredInputs": ["Mohs hardness", "streak", "luster", "cleavage", "crystal system or habit"],
            "exampleGoals": ["identify an unknown mineral specimen", "screen 4,141 mineral species by physical tests"],
            "taskPhrases": ["identify mineral", "unknown mineral", "streak and luster", "mineral identification"],
        },
        "ri-lookup": {
            "requiredInputs": ["measured refractive index (e.g., 1.762) and optional birefringence"],
            "exampleGoals": ["find gemstones matching a refractometer RI reading", "look up RI 1.544"],
            "taskPhrases": ["ri lookup", "refractometer reading", "which stone has ri", "refractive index of"],
        },
        "gemstone-comparison": {
            "requiredInputs": ["two or more gemstone names to compare"],
            "exampleGoals": ["compare ruby vs red spinel", "separate diamond and moissanite", "compare emerald and tourmaline"],
            "taskPhrases": ["compare gemstone", "difference between", "distinguish", "separate"],
        },
        "treatments-synthetics": {
            "requiredInputs": ["gemstone species or observed inclusions / enhancement clues"],
            "exampleGoals": ["tell if a ruby is synthetic or natural", "check emerald fracture filling", "look up AGTA enhancement codes"],
            "taskPhrases": ["is synthetic", "synthetic ruby", "natural vs synthetic", "lab grown", "enhancement code", "fracture fill", "heated ruby", "tell if a ruby", "check if synthetic"],
        },
        "separation-assistant": {
            "requiredInputs": ["candidate gemstone pair or natural vs. synthetic question"],
            "exampleGoals": ["step-by-step bench separation between natural, synthetic, and simulant gems"],
            "taskPhrases": ["separate natural", "natural or synthetic", "simulant separation", "tell if real", "synthetic separation"],
        },
        "lgd-screening": {
            "requiredInputs": ["diamond UV fluorescence, phosphorescence, strain/birefringence, or growth observations"],
            "exampleGoals": ["screen CVD and HPHT lab-grown diamonds", "check lab-grown diamond screening workflow"],
            "taskPhrases": ["lgd", "lab-grown diamond", "cvd", "hpht", "screen diamond", "synthetic diamond"],
        },
        "advanced-spectroscopy": {
            "requiredInputs": ["absorption line wavelengths in nm or gemstone species"],
            "exampleGoals": ["check ruby vs red spinel absorption spectrum", "identify chromium or iron absorption bands"],
            "taskPhrases": ["spectroscopy", "absorption spectrum", "spectroscope", "absorption lines", "nm band"],
        },
        "refractometer": {
            "requiredInputs": ["shadow edge readings (n_min, n_max)"],
            "exampleGoals": ["compute birefringence and optic sign from refractometer readings"],
            "taskPhrases": ["refractometer", "shadow edge", "optic sign"],
        },
        "birefringence": {
            "requiredInputs": ["highest RI (n_max) and lowest RI (n_min)"],
            "exampleGoals": ["calculate birefringence (DR = n_max - n_min)"],
            "taskPhrases": ["calculate birefringence", "compute dr", "double refraction value"],
        },
        "critical-angle": {
            "requiredInputs": ["refractive index (n)"],
            "exampleGoals": ["calculate critical angle for total internal reflection"],
            "taskPhrases": ["critical angle", "snell", "total internal reflection", "tir"],
        },
        "colorlab": {
            "requiredInputs": ["target gemstone hue, tone, saturation or CIE Lab/OKLCH values"],
            "exampleGoals": ["grade gemstone color hue/tone/saturation", "compare D65 vs incandescent color change", "compute CIEDE2000 delta E"],
            "taskPhrases": ["grade color", "color wheel", "delta e", "ciede2000", "oklch", "color change"],
        },
        "fancy-diamond": {
            "requiredInputs": ["fancy color hue, tone, saturation grade"],
            "exampleGoals": ["evaluate fancy colored diamond hue and intensity grade"],
            "taskPhrases": ["fancy diamond", "fancy color", "gia 27 hue"],
        },
        "diamond-grading": {
            "requiredInputs": ["4Cs parameters, cut proportions, or clarity observations"],
            "exampleGoals": ["evaluate diamond 4Cs grading and proportions"],
            "taskPhrases": ["diamond grading", "4cs", "clarity grade", "cut proportions"],
        },
        "diamond-recut-planner": {
            "requiredInputs": ["current diamond dimensions, carat weight, and target recut shape"],
            "exampleGoals": ["estimate recut weight retention and yield for a chipped or old-cut diamond"],
            "taskPhrases": ["recut", "yield planner", "weight loss recut", "repolish"],
        },
        "opal-lab": {
            "requiredInputs": ["opal body tone (N1-N9), play-of-color pattern, hydrophane water test observations"],
            "exampleGoals": ["classify opal body tone and play-of-color", "evaluate hydrophane Ethiopian opal"],
            "taskPhrases": ["opal", "hydrophane", "play of color", "body tone"],
        },
        "pearl-lab": {
            "requiredInputs": ["pearl type, luster, surface, overtone, shape, and nacre observations"],
            "exampleGoals": ["evaluate pearl quality across the 7 value factors"],
            "taskPhrases": ["pearl quality", "pearl grading", "akoya", "south sea pearl", "tahitian pearl"],
        },
        "trade-disclosure": {
            "requiredInputs": ["gemstone/jewelry trade listing description or term"],
            "exampleGoals": ["check jewelry descriptions for FTC misnomers and required treatment disclosures"],
            "taskPhrases": ["misnomer", "ftc disclosure", "check description", "trade disclosure", "cibjo"],
        },
        "lab-brokerage-contract": {
            "requiredInputs": ["deal amount, commission rate/tier, and broker split percentages"],
            "exampleGoals": ["calculate multi-broker commission splits with exact penny reconciliation"],
            "taskPhrases": ["brokerage", "commission split", "broker payout"],
        },
        "lab-multi-lab-comparator": {
            "requiredInputs": ["two or more lab report grades (GIA, AGL, GRS, SSEF, Gübelin, IGI)"],
            "exampleGoals": ["compare conflicting gemstone or diamond lab reports side by side"],
            "taskPhrases": ["compare lab reports", "multi-lab", "gia vs igi", "conflicting report"],
        },
        "lab-trade-credit": {
            "requiredInputs": ["credit limit, open invoices/memos, payment terms"],
            "exampleGoals": ["check counterparty credit utilization and aging buckets"],
            "taskPhrases": ["trade credit", "credit limit", "aging bucket", "memo exposure"],
        },
        "lab-aml-kyc-companion": {
            "requiredInputs": ["user-defined threshold, rolling window days, non-PII transaction amounts"],
            "exampleGoals": ["check split-tender rolling thresholds without storing PII"],
            "taskPhrases": ["aml", "kyc", "split tender", "compliance checklist"],
        },
        "mohs-scale": {
            "requiredInputs": ["mineral/gemstone name or Mohs/Knoop hardness number"],
            "exampleGoals": ["compare Mohs scratch hardness and Knoop indentation hardness"],
            "taskPhrases": ["mohs hardness", "knoop hardness", "scratch hardness"],
        },
    }

    tool_catalog = []
    for t in registry_tools:
        tid = t["id"]
        spec = TOOL_INTENT_SPECS.get(tid, {})
        tool_catalog.append({
            "id": tid,
            "title": t["name"],
            "shortName": t["shortName"],
            "route": f"#{tid}",
            "category": t["category"],
            "androidOnly": t["androidOnly"],
            "purpose": t["summary"],
            "requiredInputs": spec.get("requiredInputs", []),
            "exampleGoals": spec.get("exampleGoals", []),
            "taskPhrases": spec.get("taskPhrases", []),
        })

    bundle = {
        "schemaVersion": "2.1",
        "projectId": "mineralatlas-web",
        "siteVersion": "1.8.2",
        "config": config,
        "toolsMap": tools_map,
        "toolCatalog": tool_catalog,
        "videos": public_videos,
        "entries": entries,
        "gemstones": gemstones,
    }

    encoded = json.dumps(bundle, ensure_ascii=False, separators=(",", ":"), sort_keys=True).encode("utf-8")
    text_check = encoded.decode("utf-8")
    for pat in FORBIDDEN_PATTERNS:
        if re.search(pat, text_check, re.IGNORECASE):
            raise RuntimeError(f"Security validation failed: forbidden pattern {pat} found in generated index")

    index_path = CONCIERGE_DIR / "knowledge-index.json"
    if not index_path.exists() or index_path.read_bytes() != encoded:
        index_path.write_bytes(encoded)

    src_inv = []
    seen_src = set()
    for key, p in SOURCES.items():
        rel = p.relative_to(REPO_ROOT).as_posix()
        seen_src.add(rel)
        b = p.read_bytes()
        src_inv.append({"source": rel, "bytes": len(b), "sha256": sha256_bytes(b)})
    for rel in dx.STRUCTURED_MANUAL_FILES + sorted(doc_section_counts.keys()):
        if rel in seen_src:
            continue
        p = REPO_ROOT / rel
        if not p.exists():
            continue
        seen_src.add(rel)
        b = p.read_bytes()
        src_inv.append({"source": rel, "bytes": len(b), "sha256": sha256_bytes(b)})

    manifest = {
        "schemaVersion": "2.0",
        "projectId": "mineralatlas-web",
        "siteVersion": "1.8.2",
        "entryCount": len(entries),
        "toolCount": len(tools_map),
        "gemstoneCount": len(gemstones),
        "videoCount": len(public_videos),
        "currentBuildVideoCount": sum(1 for v in public_videos if v.get("build") == 64),
        "docSectionCount": sum(doc_section_counts.values()),
        "docFilesIndexed": len(doc_section_counts) + len(dx.STRUCTURED_MANUAL_FILES),
        "indexBytes": len(encoded),
        "indexSha256": sha256_bytes(encoded),
        "sourceInventory": src_inv,
        "validation": {
            "passed": True,
            "errorCount": 0,
            "privateSourcesIncluded": False,
        },
    }
    manifest_bytes = (json.dumps(manifest, indent=2, ensure_ascii=False, sort_keys=True) + "\n").encode("utf-8")
    manifest_path = CONCIERGE_DIR / "knowledge-manifest.json"
    if not manifest_path.exists() or manifest_path.read_bytes() != manifest_bytes:
        manifest_path.write_bytes(manifest_bytes)

    return {
        "projectId": "mineralatlas-web",
        "entryCount": len(entries),
        "toolCount": len(tools_map),
        "gemstoneCount": len(gemstones),
        "indexBytes": len(encoded),
        "indexSha256": manifest["indexSha256"],
    }


if __name__ == "__main__":
    print(json.dumps(build(), indent=2))
