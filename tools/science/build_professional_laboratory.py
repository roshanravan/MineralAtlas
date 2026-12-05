"""Build private ring correspondence and geometric weight reference data."""
import argparse
import csv
import json
import math
from pathlib import Path
import re

RING_FIELDS = ("us_canada", "uk_europe_australia", "switzerland", "asia")


def project(source, output):
    counts = {"ring_rows": 0, "calibrated_rows": 0, "excluded": []}
    ring, calibrated = [], []
    with (source / "ring_sizes.csv").open(encoding="utf-8-sig", newline="") as handle:
        for row in csv.DictReader(handle):
            diameter, circumference = float(row["diameter_mm"]), float(row["circumference_mm"])
            if abs(diameter * math.pi - circumference) > .25:
                counts["excluded"].append(["ring",row["source_row"],"diameter and circumference disagreement"])
                continue
            sizes = [row[key] for key in RING_FIELDS]
            if sizes[1] and not re.fullmatch(r"[A-Z](?:[0-9]+|\.[0-9]+)?", sizes[1]):
                counts["excluded"].append(["ring",row["source_row"],"UK column requires review"])
                sizes[1] = ""
            ring.append([diameter,circumference,*sizes,int(row["source_row"])])
    with (source / "appraisal_size_weights.csv").open(encoding="utf-8-sig", newline="") as handle:
        for index,row in enumerate(csv.DictReader(handle),2):
            try:
                length, width, ct = [float(row[key]) for key in ("length_mm","width_mm","weight_ct")]
                if not all(math.isfinite(x) and x > 0 for x in (length,width,ct)):
                    raise ValueError()
            except (ValueError,TypeError):
                counts["excluded"].append(["calibrated",index,"unresolved numeric transcription"])
                continue
            if row["table_name"] not in ("standard cabochon","opal cabochon","caliber-cut"):
                counts["excluded"].append(["calibrated",index,"table scope unresolved"])
                continue
            calibrated.append([row["table_name"],row["material_group"],row["shape"],length,width,ct,
                               row["printed_page"],row["pdf_page"]])
    counts.update(ring_rows=len(ring),calibrated_rows=len(calibrated))
    output.write_text(json.dumps(dict(rings=ring,calibrated=calibrated),ensure_ascii=False)+"\n",encoding="utf8")
    return counts


def main():
    p=argparse.ArgumentParser()
    for n in ("source","output","report"):
        p.add_argument(n,type=Path)
    a=p.parse_args()
    if any(".local" not in path.resolve().parts for path in (a.output,a.report)):
        p.error("private outputs must remain under .local")
    data=project(a.source,a.output)
    a.report.write_text(json.dumps(data,indent=2)+"\n",encoding="utf8")
    print(json.dumps({**data,"excluded":len(data["excluded"])}))


if __name__ == "__main__":
    main()
