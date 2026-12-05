"""Project scoped factual evidence from the authorized local identification resources."""
import argparse
from collections import Counter, defaultdict
import json
from pathlib import Path
import re
import sqlite3

NUMBER = r"\d+(?:\.\d+)?"
OPTICS = {"U": "uniaxial", "B": "biaxial"}
SIGNS = {"+": "positive", "-": "negative"}
LIMITS = {"RefractiveIndex": (1, 5), "SpecificGravity": (.1, 30), "Birefringence": (0, 4),
          "Hardness": (1, 10), "Dispersion": (0, 1)}
# First data columns checked against the source PDF. A page guard prevents an
# extraction revision from silently assigning an identity to a different row.
REVIEWED_HEADINGS = {
    31: (106, "Zoisite", "Tanzanite"), 46: (113, "Quartz", "Ametrine"),
    60: (127, "Jadeite", "Lavender jadeite"), 68: (130, "Gilson imitation coral", ""),
    69: (131, "Chalcedony", ""), 77: (135, "Opal", ""),
    200: (230, "Azurmalachite", ""), 270: (290, "Nephrite", ""),
    298: (318, "Grossular", ""), 302: (319, "Spodumene", ""),
    307: (321, "Beryl", "Goshenite"), 317: (326, "Fluorite", ""),
    320: (330, "Synthetic cubic zirconia", ""), 323: (331, "Nephrite", ""),
    350: (353, "Sillimanite", "Cat’s-eye sillimanite"), 374: (371, "Jadeite", ""),
    379: (373, "Horn", ""), 431: (419, "Andradite", "Iridescent andradite garnet"),
}
REACTIONS = {"SR": "single refraction", "DR": "double refraction", "AGG": "aggregate"}
FEATURES = {
    "Absorption": ("absorption band", "absorption line"),
    "Fluorescence": ("blue", "green", "yellow", "orange", "red", "white"),
    "Magnification": ("growth zoning", "curved striae", "gas bubbles", "needle inclusions", "color zoning",
                      "fingerprint", "bearding", "grain boundaries", "growth lines"),
}
FIELDS = {"Spectrum": "Absorption", "Fluorescence": "Fluorescence", "Magnification": "Magnification",
          "Pleochroism": "Pleochroism", "Birefringence/doubling": "Birefringence", "Dispersion": "Dispersion"}


def numeric(value, prop):
    if value is None:
        return None
    text = str(value).strip()
    domain = LIMITS[prop]
    asymmetric = re.fullmatch(rf"({NUMBER})(?:\s+to\s+({NUMBER}))?\s*\(\+({NUMBER})\s*/\s*-({NUMBER})\)", text)
    if asymmetric:
        first, last, upper, lower = asymmetric.groups()
        low, high = float(first) - float(lower), float(last or first) + float(upper)
        return [round(low, 6), round(high, 6)] if domain[0] <= low <= high <= domain[1] else None
    match = re.fullmatch(rf"({NUMBER})(?:\s*(to|[-–]|\s*\(\+/-)\s*({NUMBER})\)?)?(?:\s*\([^()]*\))?", text)
    if not match:
        return None
    low = float(match[1])
    high = float(match[3] or match[1])
    if match[2] and "+/-" in match[2]:
        low, high = low - high, low + high
    domain = LIMITS[prop]
    return [round(low, 6), round(high, 6)] if domain[0] <= low <= high <= domain[1] else None


def read(path):
    return sqlite3.connect(path.resolve().as_uri() + "?mode=ro", uri=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("research", "minerals", "output", "checkpoint", "report"):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    for item in (args.output, args.checkpoint, args.report):
        if ".local" not in item.resolve().parts:
            parser.error("Identification projections and audits must remain under .local")
    source = read(args.research)
    source.row_factory = sqlite3.Row
    minerals = read(args.minerals)
    names = defaultdict(list)
    for identity, name in minerals.execute("select id,name from mineral"):
        names[name.casefold()].append(identity)
    counts = Counter()
    audit = []
    records = []

    def evidence(fields, prop, *, bounds=None, terms=(), support_only=False):
        if bounds or terms:
            fields.append(dict(property=prop, bounds=bounds, terms=list(terms), supportOnly=support_only))

    def output(source_name, identity, name, variety, fields, citation, provenance):
        name = " ".join((name or "").split())
        variety = " ".join(variety.split()) if variety else ""
        questionable = bool(variety and (re.search(r"[,()/;]|\b(?:if|only|designate|otherwise)\b", variety, re.I)
                                         or variety.lower() in {"color change", "none", "not applicable"}))
        if questionable:
            audit.append((source_name, identity, provenance, "variety label requires individual reconciliation"))
            counts[f"{source_name}: unresolved variety labels"] += 1
            # Conditional or combined names stay separate from a named-variety record.
            fields = [dict(item, supportOnly=True) for item in fields]
            variety = ""
            citation += " · variety scope unresolved"
        exact = names[name.casefold()]
        link = exact[0] if len(exact) == 1 else None
        eligible = bool(fields and name and len(name) <= 120 and len(variety) <= 100)
        decision = "projected" if eligible else "missing or ambiguous name or diagnostic fields"
        audit.append((source_name, identity, provenance, decision))
        counts[f"{source_name}: {decision}"] += 1
        if eligible:
            records.append(dict(id=identity, species=name, variety=variety, profile=link, fields=fields, citation=citation))
            counts[f"{source_name}: projected fields"] += len(fields)

    by_profile = defaultdict(list)
    for row in source.execute("select rowid,* from gia_profile_fields order by rowid"):
        by_profile[(row["pdf_page"], row["column_x"])].append(row)
    accounted = set()
    for row in source.execute("select rowid,* from gia_profile_index order by rowid"):
        scope = (row["pdf_page"], row["column_x"])
        citation = f"GIA Gem Identification Lab Manual · PDF p. {scope[0]} · printed p. {row['printed_page']}"
        sections = {field["section"].lower().removeprefix("separating ") for field in by_profile[scope] if field["section"]}
        if len(sections) == 1:
            citation += f" · {sections.pop()}"
        fields = []
        for col, prop in (("ri_raw", "RefractiveIndex"), ("sg_raw", "SpecificGravity")):
            bounds = numeric(row[col], prop)
            evidence(fields, prop, bounds=bounds, support_only=True)
            if row[col] and not bounds:
                audit.append(("GIA reading", row["rowid"], col, "unparsed, contextual or outside domain"))
        reaction = re.match(r"^(SR|DR|AGG)\b", row["reaction_raw"] or "")
        if reaction:
            reaction_text = row["reaction_raw"]
            terms = {REACTIONS[reaction[1]]}
            if re.search(r"\bAGG reaction possible\b", reaction_text):
                terms.add(REACTIONS["AGG"])
            evidence(fields, "Refraction", terms=sorted(terms), support_only=True)
        for field in by_profile[scope]:
            accounted.add(field["rowid"])
            prop = FIELDS.get(field["field"])
            text = (field["value_raw"] or "").lower().strip()
            accepted = False
            if field["field"] == "Optic character":
                reading = re.fullmatch(r"(uniaxial|biaxial) (positive|negative)(?:, if detectable)?", text)
                if reading:
                    evidence(fields, "OpticalCharacter", terms=[reading[1]], support_only=True)
                    evidence(fields, "OpticSign", terms=[reading[2]], support_only=True)
                    accepted = True
            elif prop in ("Birefringence", "Dispersion"):
                bounds = numeric(text, prop)
                evidence(fields, prop, bounds=bounds, support_only=True)
                accepted = bool(bounds)
                if prop == "Birefringence" and not re.search(r"\b(?:not|no|without|may not|rarely)\b", text) and re.search(
                        r"\b(?:visible|evident|strong|weak|obvious|distinct) doubling\b|\bdoubling (?:is )?(?:visible|evident|strong|weak|obvious|distinct)\b", text):
                    evidence(fields, "Doubling", terms=["doubling visible"], support_only=True)
                    accepted = True
            elif prop == "Pleochroism":
                term = re.match(r"^(none|weak|moderate|strong|distinct)\b", text)
                if term:
                    evidence(fields, prop, terms=[term[1]], support_only=True)
                    accepted = True
            elif prop in FEATURES:
                # Recognized positive observations are possible supporting evidence only.
                # A mismatch cannot exclude a material described by a sample profile.
                sentences = [line for line in re.split(r"\.(?=\s|$)|[;\n]", text)
                             if not re.search(r"\b(?:not|no|without|rarely|absent|lack|inert)\b", line)]
                terms = {term for term in FEATURES[prop] for line in sentences
                         if re.search(rf"\b{term}s?\b", line)}
                if prop == "Absorption":
                    terms.update(f"{nm} nm" for line in sentences
                                 for nm in re.findall(r"\b((?:[4-6][0-9]{2}|7[0-8][0-9])(?:\.[0-9]+)?)\s*nm\b", line))
                if prop == "Fluorescence":
                    terms = {f"{wave} {term}" for line in sentences for term in FEATURES[prop]
                             for wave, marker in (("longwave", r"\b(?:lw|long.wave)\b"), ("shortwave", r"\b(?:sw|short.wave)\b"))
                             if re.search(marker, line) and re.search(rf"\b{term}\b", line)
                             and not ("longwave" in line and "shortwave" in line)
                             and not (re.search(r"\blw\b", line) and re.search(r"\bsw\b", line))}
                evidence(fields, prop, terms=sorted(terms), support_only=True)
                accepted = bool(terms)
            audit.append(("GIA field", field["rowid"], field["field"], "normalized" if accepted else "retained for source review"))
        species, variety = row["species_raw"], row["variety_raw"]
        heading = REVIEWED_HEADINGS.get(row["rowid"])
        if heading:
            assert heading[0] == scope[0] and not species
            _, species, variety = heading
            audit.append(("GIA heading review", row["rowid"], str(scope), "species or material confirmed against PDF"))
        if (variety or "").strip().lower() in {"not required", "none", "not applicable"}:
            variety = ""
            audit.append(("GIA variety review", row["rowid"], str(scope), "source field has no variety designation"))
        output("GIA manual", row["rowid"], species, variety, fields, citation, str(scope))
        designation = {9: (92, "Ruby", "red"), 89: (149, "Sapphire", "blue")}.get(row["rowid"])
        if designation:
            page, name, hue = designation
            assert scope[0] == page and species == "Corundum"
            qualified = [dict(item, supportOnly=True) for item in fields]
            evidence(qualified, "Color", terms=[hue], support_only=True)
            output("GIA conditional variety", 30000 + row["rowid"], species, name, qualified,
                   citation + f" · qualified {hue} corundum designation", str(scope))
    for row in source.execute("select rowid,field from gia_profile_fields order by rowid"):
        if row["rowid"] not in accounted:
            audit.append(("GIA field", row["rowid"], row["field"], "profile association unresolved"))
    for row in source.execute("select * from gemmo_source_rows order by sheet_row"):
        fields = []
        for prefix, prop in (("ri", "RefractiveIndex"), ("br", "Birefringence"), ("sg", "SpecificGravity"), ("hardness", "Hardness")):
            low, high = row[prefix+"_min"], row[prefix+"_max"]
            if low is not None and high is not None:
                evidence(fields, prop, bounds=numeric(f"{low} to {high}", prop), support_only=True)
        optics = (row["opt_raw"] or "").split("/")
        if optics == ["ISO"]:
            evidence(fields, "OpticalCharacter", terms=["isotropic"], support_only=True)
            evidence(fields, "Refraction", terms=["single refraction"], support_only=True)
        elif optics == ["AGR"]:
            evidence(fields, "Refraction", terms=["aggregate"], support_only=True)
        elif all(re.fullmatch(r"[UB][+-]", code) for code in optics):
            evidence(fields, "OpticalCharacter", terms=sorted({OPTICS[c[0]] for c in optics}), support_only=True)
            evidence(fields, "OpticSign", terms=sorted({SIGNS[c[1]] for c in optics}), support_only=True)
        identity = row["sheet_row"]
        output("Gemmo.eu", 10000 + identity, row["gemstone"].title(), "", fields,
               f"Gemmo.eu scientific data · worksheet row {identity}", str(identity))
    for row in source.execute("select rowid,decision from property_enrichment_candidates"):
        audit.append(("Enrichment queue", row[0], "local pack", row[1]))
    with sqlite3.connect(args.checkpoint) as checkpoint:
        checkpoint.execute("CREATE TABLE IF NOT EXISTS assessment (source TEXT, id INTEGER, locator TEXT, decision TEXT)")
        checkpoint.execute("DELETE FROM assessment")
        checkpoint.executemany("INSERT INTO assessment VALUES (?,?,?,?)", audit)
    args.output.write_text("".join(json.dumps(row, ensure_ascii=False) + "\n" for row in records), encoding="utf8")
    report = dict(counts=counts, projected_records=len(records), audited_rows=len(audit),
                  manual_field_rows=sum(r[0]=="GIA field" for r in audit),
                  legacy_profiles=sum(map(len, names.values())))
    args.report.write_text(json.dumps(report, indent=2) + "\n", encoding="utf8")
    print(json.dumps(report))


if __name__ == "__main__":
    main()
