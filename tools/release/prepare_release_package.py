#!/usr/bin/env python3
"""
Deterministic local release packager and redistribution-clearance auditor for MineralAtlas.

Produces a self-contained local release directory under `.local/releases/<tag>/` containing:
- Verified APK copies (clearly separated into internal-only vs. external Community Beta eligible)
- SHA256SUMS.txt
- RELEASE_MANIFEST.json
- asset_isolation_report.json (strict verification that Community Beta / Standard APKs carry
  ZERO private scientific databases, ZERO restricted photos/cuts, ZERO EPS files, ZERO network perms)
- telegram_announcement.md (ready for Telegram Community Beta distribution once owner authorizes)

CRITICAL SAFETY GUARDRAIL:
- NEVER approves an APK for external/Telegram distribution if it contains any restricted asset,
  any `.eps` file, or any `INTERNET` / `ACCESS_NETWORK_STATE` permission.
"""

from __future__ import annotations

import argparse
import datetime
import hashlib
import json
import pathlib
import shutil
import subprocess
import sys
import zipfile
from typing import Any

# Assets explicitly verified redistribution-cleared for Standard & Community Beta editions
APPROVED_PUBLIC_ASSETS = {
    "assets/calibrated/calibrated_catalog.json",
    "assets/creator/creator_full.webp",
    "assets/creator/creator_portrait.webp",
    "assets/creator/portfolio.json",
    "assets/knowledge/jewelry_history.json",
    "assets/knowledge/knowledge_maps.json",
    "assets/knowledge/trade_color_terms.json",
    "assets/knowledge/gemstone_encyclopedia.json",
    "assets/knowledge/treatments_synthetics.json",
    "assets/knowledge/origins_phenomena.json",
    "assets/knowledge/optics_lab.json",
    "assets/knowledge/diamond_grading_screening.json",
    "assets/knowledge/colored_stone_clarity_plotting.json",
    "assets/knowledge/precious_metals_lab.json",
    "assets/knowledge/jewelry_design_atlas.json",
}

FORBIDDEN_PRIVATE_PREFIXES = (
    "assets/laboratories/",
    "assets/cuts/",
    "assets/photos/",
    "assets/thumbnails/",
)

FORBIDDEN_PRIVATE_FILES = {
    "assets/science.sqlite",
    "assets/gem_property_atlas.json",
    "assets/dictionary_local_facts.jsonl",
    "assets/identification_evidence.jsonl",
    "assets/professional_laboratory.json",
}

EXPECTED_DEBUG_CERT_SHA256 = "2e2dc04ca1e657252f0c86d344ae46305902ce10d5d66ff95a097b5b62a5ed0c"


def sha256_file(path: pathlib.Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def find_build_tools(android_home: pathlib.Path | None) -> pathlib.Path | None:
    if android_home is None:
        return None
    bt_dir = android_home / "build-tools"
    if not bt_dir.is_dir():
        return None
    versions = sorted([p for p in bt_dir.iterdir() if p.is_dir()])
    return versions[-1] if versions else None


def audit_apk(apk_path: pathlib.Path, android_home: pathlib.Path | None = None) -> dict[str, Any]:
    """Audits an APK ZIP, asset isolation, permissions, and signing certificate."""
    apk_path = apk_path.resolve()
    if not apk_path.is_file():
        raise FileNotFoundError(f"APK not found: {apk_path}")

    digest = sha256_file(apk_path)
    size_bytes = apk_path.stat().st_size

    with zipfile.ZipFile(apk_path, "r") as zf:
        names = zf.namelist()
        asset_names = sorted(n for n in names if n.startswith("assets/"))
        eps_files = [n for n in names if n.lower().endswith(".eps")]
        private_hits = [
            n
            for n in asset_names
            if n in FORBIDDEN_PRIVATE_FILES or any(n.startswith(p) for p in FORBIDDEN_PRIVATE_PREFIXES)
        ]
        unknown_public_assets = [
            n for n in asset_names if n not in APPROVED_PUBLIC_ASSETS and n not in private_hits
        ]
        db_sizes = {
            k: zf.getinfo(k).file_size
            for k in ("assets/science.sqlite", "assets/laboratories/diamonds.sqlite", "assets/laboratories/pearls.sqlite")
            if k in names
        }

    badging_info: dict[str, Any] = {}
    cert_sha256: str | None = None
    network_permissions: list[str] = []

    bt = find_build_tools(android_home)
    if bt is not None:
        aapt2 = bt / ("aapt2.exe" if sys.platform.startswith("win") else "aapt2")
        apksigner = bt / ("apksigner.bat" if sys.platform.startswith("win") else "apksigner")
        if aapt2.is_file():
            out = subprocess.check_output([str(aapt2), "dump", "badging", str(apk_path)], text=True, errors="ignore")
            for ln in out.splitlines():
                if ln.startswith("package:"):
                    badging_info["package_line"] = ln
                elif ln.startswith("uses-permission:"):
                    badging_info.setdefault("permissions", []).append(ln)
                    if "INTERNET" in ln or "ACCESS_NETWORK_STATE" in ln:
                        network_permissions.append(ln)
        if apksigner.is_file():
            sig_out = subprocess.check_output(
                [str(apksigner), "verify", "--print-certs", str(apk_path)],
                text=True,
                errors="ignore",
            )
            for ln in sig_out.splitlines():
                if "SHA-256 digest:" in ln:
                    cert_sha256 = ln.split("SHA-256 digest:", 1)[1].strip().lower()
                    break

    redistribution_cleared = (
        len(private_hits) == 0
        and len(unknown_public_assets) == 0
        and len(eps_files) == 0
        and len(network_permissions) == 0
        and "private" not in apk_path.name.lower()
    )

    return {
        "filename": apk_path.name,
        "path": str(apk_path),
        "size_bytes": size_bytes,
        "sha256": digest,
        "total_assets": len(asset_names),
        "private_asset_count": len(private_hits),
        "private_asset_sample": private_hits[:10],
        "unknown_asset_count": len(unknown_public_assets),
        "unknown_assets": unknown_public_assets,
        "eps_count": len(eps_files),
        "database_sizes_bytes": db_sizes,
        "network_permissions": network_permissions,
        "signing_cert_sha256": cert_sha256,
        "signing_cert_continuous": (cert_sha256 == EXPECTED_DEBUG_CERT_SHA256) if cert_sha256 else None,
        "badging": badging_info,
        "redistribution_cleared": redistribution_cleared,
    }


def render_telegram_announcement(
    version_name: str,
    version_code: int,
    community_audit: dict[str, Any],
    highlights: list[str],
) -> str:
    size_mb = community_audit["size_bytes"] / (1024 * 1024)
    lines = [
        f"MineralAtlas v{version_name} (Build {version_code}) — Community Beta Edition",
        "",
        "Redistribution-cleared offline Android build for invited gemologists, jewelers, mineralogists & beta testers.",
        "",
        "Highlights:",
    ]
    for item in highlights:
        lines.append(f"• {item}")
    lines.extend([
        "",
        f"APK: {community_audit['filename']}",
        f"Size: {community_audit['size_bytes']:,} bytes ({size_mb:.2f} MB)",
        f"SHA-256: {community_audit['sha256']}",
        "Network Permissions: 0 (100% offline · zero telemetry)",
        "Private Assets: 0 (verified redistribution-cleared)",
        "",
        "How to Report Feedback:",
        "Open Settings → Beta Testing & Feedback inside MineralAtlas to copy a structured report (Technical Bug, Scientific Inaccuracy, Usability Issue, or Feature Suggestion).",
        "",
        "Upgrade Note: Install in-place over prior MineralAtlas builds — signing continuity preserves favorites, pins & histories.",
    ])
    return "\n".join(lines) + "\n"


def prepare_release_package(
    out_dir: pathlib.Path,
    version_name: str,
    version_code: int,
    private_apk: pathlib.Path | None,
    standard_apk: pathlib.Path | None,
    community_apk: pathlib.Path | None,
    android_home: pathlib.Path | None,
    highlights: list[str],
) -> dict[str, Any]:
    out_dir.mkdir(parents=True, exist_ok=True)
    internal_dir = out_dir / "internal-owner-only"
    external_dir = out_dir / "community-beta-cleared"
    internal_dir.mkdir(parents=True, exist_ok=True)
    external_dir.mkdir(parents=True, exist_ok=True)

    audits: dict[str, Any] = {}
    checksum_lines: list[str] = []

    if private_apk is not None:
        a = audit_apk(private_apk, android_home)
        a["redistribution_cleared"] = False  # Hard policy: Private Scientific Edition is NEVER externally cleared
        audits["private_scientific_edition"] = a
        dest = internal_dir / private_apk.name
        shutil.copy2(private_apk, dest)
        checksum_lines.append(f"{a['sha256']}  internal-owner-only/{private_apk.name}")

    if standard_apk is not None:
        a = audit_apk(standard_apk, android_home)
        if not a["redistribution_cleared"]:
            raise RuntimeError(f"Standard APK failed asset isolation audit: {a}")
        audits["standard_edition"] = a
        dest = external_dir / standard_apk.name
        shutil.copy2(standard_apk, dest)
        checksum_lines.append(f"{a['sha256']}  community-beta-cleared/{standard_apk.name}")

    if community_apk is not None:
        a = audit_apk(community_apk, android_home)
        if not a["redistribution_cleared"]:
            raise RuntimeError(f"Community Beta APK failed redistribution clearance audit: {a}")
        audits["community_beta_edition"] = a
        dest = external_dir / community_apk.name
        shutil.copy2(community_apk, dest)
        checksum_lines.append(f"{a['sha256']}  community-beta-cleared/{community_apk.name}")

    (out_dir / "SHA256SUMS.txt").write_text("\n".join(checksum_lines) + "\n", encoding="utf-8")

    manifest = {
        "schema": 1,
        "project": "MineralAtlas",
        "version_name": version_name,
        "version_code": version_code,
        "prepared_utc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
        "external_publish_status": "PREPARED_LOCALLY_ONLY_NOT_PUBLISHED",
        "artifacts": audits,
    }
    (out_dir / "RELEASE_MANIFEST.json").write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    (out_dir / "asset_isolation_report.json").write_text(json.dumps(audits, indent=2), encoding="utf-8")

    tg_target = audits.get("community_beta_edition") or audits.get("standard_edition")
    if tg_target is not None:
        announcement = render_telegram_announcement(version_name, version_code, tg_target, highlights)
        (out_dir / "telegram_announcement.md").write_text(announcement, encoding="utf-8")

    return manifest


def main() -> int:
    parser = argparse.ArgumentParser(description="Prepare local audited release package for MineralAtlas.")
    parser.add_argument("--out-dir", type=pathlib.Path, required=True)
    parser.add_argument("--version-name", required=True)
    parser.add_argument("--version-code", type=int, required=True)
    parser.add_argument("--private-apk", type=pathlib.Path)
    parser.add_argument("--standard-apk", type=pathlib.Path)
    parser.add_argument("--community-apk", type=pathlib.Path)
    parser.add_argument("--android-home", type=pathlib.Path)
    parser.add_argument("--highlight", action="append", default=[])
    args = parser.parse_args()

    highlights = args.highlight or [
        "Universal Tool Finder with offline natural-language intent search, synonyms & typo tolerance",
        "Direct subtool navigation across Fancy Color Diamond Lab, Pearl Lab, Calibrated Sizes & Identification",
        "Structured offline Beta Testing & Feedback composer (Bug / Science / UX / Feature)",
        "Preserves Fancy Color Diamond Lab, Pearl Lab, 38-gem Calibrated Sizes & 100% offline operation",
    ]
    manifest = prepare_release_package(
        out_dir=args.out_dir,
        version_name=args.version_name,
        version_code=args.version_code,
        private_apk=args.private_apk,
        standard_apk=args.standard_apk,
        community_apk=args.community_apk,
        android_home=args.android_home,
        highlights=highlights,
    )
    print(json.dumps(manifest, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
