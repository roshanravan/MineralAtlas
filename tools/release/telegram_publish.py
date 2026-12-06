#!/usr/bin/env python3
"""
Secure Telegram Community Beta release publisher for MineralAtlas.

SECURITY & REDISTRIBUTION SAFEGUARDS:
1. Never stores, embeds, or prints Telegram bot tokens or chat IDs. Reads ONLY from:
     MINERALATLAS_TELEGRAM_BOT_TOKEN
     MINERALATLAS_TELEGRAM_CHAT_ID
2. Defaults strictly to `--dry-run` mode. Live upload requires BOTH `--confirm-publish`
   AND valid environment credentials.
3. Re-runs `audit_apk()` on the target APK before any upload and HARD-REFUSES to publish
   any Private Scientific Edition APK, any APK containing restricted databases/cuts/photos,
   any `.eps` file, or any network permission.
"""

from __future__ import annotations

import argparse
import json
import mimetypes
import os
import pathlib
import sys
import urllib.request
import uuid

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from prepare_release_package import audit_apk  # noqa: E402


def validate_publishable_apk(apk_path: pathlib.Path, android_home: pathlib.Path | None = None) -> dict:
    audit = audit_apk(apk_path, android_home)
    if not audit["redistribution_cleared"]:
        raise RuntimeError(
            f"BLOCKED: {apk_path.name} is NOT redistribution-cleared for external Telegram distribution! "
            f"(private_assets={audit['private_asset_count']}, unknown_assets={audit['unknown_asset_count']}, "
            f"eps={audit['eps_count']}, net_perms={len(audit['network_permissions'])})"
        )
    return audit


def build_multipart_body(fields: dict[str, str], file_field: str, file_path: pathlib.Path) -> tuple[bytes, str]:
    boundary = f"----MineralAtlasBoundary{uuid.uuid4().hex}"
    parts: list[bytes] = []
    for k, v in fields.items():
        parts.append(f"--{boundary}\r\n".encode("utf-8"))
        parts.append(f'Content-Disposition: form-data; name="{k}"\r\n\r\n'.encode("utf-8"))
        parts.append(v.encode("utf-8"))
        parts.append(b"\r\n")
    mime = mimetypes.guess_type(file_path.name)[0] or "application/vnd.android.package-archive"
    parts.append(f"--{boundary}\r\n".encode("utf-8"))
    parts.append(
        f'Content-Disposition: form-data; name="{file_field}"; filename="{file_path.name}"\r\n'.encode("utf-8")
    )
    parts.append(f"Content-Type: {mime}\r\n\r\n".encode("utf-8"))
    parts.append(file_path.read_bytes())
    parts.append(f"\r\n--{boundary}--\r\n".encode("utf-8"))
    return b"".join(parts), f"multipart/form-data; boundary={boundary}"


def publish_to_telegram(
    apk_path: pathlib.Path,
    announcement_path: pathlib.Path,
    android_home: pathlib.Path | None,
    confirm_publish: bool,
) -> dict:
    audit = validate_publishable_apk(apk_path, android_home)
    caption_text = announcement_path.read_text(encoding="utf-8").strip()

    token = os.environ.get("MINERALATLAS_TELEGRAM_BOT_TOKEN", "").strip()
    chat_id = os.environ.get("MINERALATLAS_TELEGRAM_CHAT_ID", "").strip()

    result = {
        "mode": "LIVE_PUBLISH" if confirm_publish else "DRY_RUN",
        "apk_filename": apk_path.name,
        "apk_size_bytes": audit["size_bytes"],
        "apk_sha256": audit["sha256"],
        "redistribution_cleared": audit["redistribution_cleared"],
        "credentials_present": bool(token and chat_id),
        "caption_length": len(caption_text),
        "sent": False,
    }

    if not confirm_publish:
        result["note"] = "Dry-run passed all redistribution-clearance checks. Pass --confirm-publish with owner authorization to send."
        return result

    if not token or not chat_id:
        raise RuntimeError(
            "Missing Telegram credentials. Set MINERALATLAS_TELEGRAM_BOT_TOKEN and MINERALATLAS_TELEGRAM_CHAT_ID "
            "in environment variables before passing --confirm-publish."
        )

    # 1. Send full announcement message
    msg_payload = json.dumps({"chat_id": chat_id, "text": caption_text}).encode("utf-8")
    msg_req = urllib.request.Request(
        f"https://api.telegram.org/bot{token}/sendMessage",
        data=msg_payload,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(msg_req, timeout=60) as resp:
        msg_resp = json.loads(resp.read().decode("utf-8"))

    # 2. Upload redistribution-cleared APK document with SHA-256 caption
    short_caption = f"{apk_path.name}\nSHA-256: {audit['sha256']}"
    body, content_type = build_multipart_body(
        fields={"chat_id": chat_id, "caption": short_caption},
        file_field="document",
        file_path=apk_path,
    )
    doc_req = urllib.request.Request(
        f"https://api.telegram.org/bot{token}/sendDocument",
        data=body,
        headers={"Content-Type": content_type},
        method="POST",
    )
    with urllib.request.urlopen(doc_req, timeout=180) as resp:
        doc_resp = json.loads(resp.read().decode("utf-8"))

    result["sent"] = bool(msg_resp.get("ok") and doc_resp.get("ok"))
    result["message_id"] = msg_resp.get("result", {}).get("message_id")
    result["document_message_id"] = doc_resp.get("result", {}).get("message_id")
    return result


def main() -> int:
    parser = argparse.ArgumentParser(description="Secure Telegram Community Beta publisher (dry-run by default).")
    parser.add_argument("--apk", type=pathlib.Path, required=True)
    parser.add_argument("--announcement", type=pathlib.Path, required=True)
    parser.add_argument("--android-home", type=pathlib.Path)
    parser.add_argument(
        "--confirm-publish",
        action="store_true",
        help="Actually publish to Telegram (requires explicit owner authorization & env credentials).",
    )
    args = parser.parse_args()

    res = publish_to_telegram(
        apk_path=args.apk,
        announcement_path=args.announcement,
        android_home=args.android_home,
        confirm_publish=args.confirm_publish,
    )
    print(json.dumps(res, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
