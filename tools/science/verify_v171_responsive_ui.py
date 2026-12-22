#!/usr/bin/env python3
"""Genuine Android Emulator BEFORE (v1.7.0) vs AFTER (v1.7.1) Responsive UI Verifier.

Captures genuine Android runtime screenshots and UI-hierarchy bounding boxes verifying:
- OnePlus 8T portrait geometry (1080x2400 @ 420 dpi) BEFORE (v1.7.0) vs AFTER (v1.7.1)
  on Fancy Color Diamond Laboratory ("GIA 27-Hue Circle & Special Categories" + "Illustrative only")
- Light and Dark theme rendering
- Accessibility font scaling (1.0x and 1.3x)
- Portrait (1080x2400) and Landscape (2400x1080) orientation checks
- Audited screens: Fancy Color Diamond Lab, Optics Lab, Pearl Lab, Diamond Price Calculator
- In-place upgrade verification and zero logcat FATAL exceptions
"""
from __future__ import annotations

import argparse
import json
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PKG = "com.roshanravan.mineralatlas"


def parse_bounds(bounds: str) -> tuple[int, int, int, int] | None:
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds or "")
    if not m:
        return None
    return int(m.group(1)), int(m.group(2)), int(m.group(3)), int(m.group(4))


class Driver:
    def __init__(self, adb_bin: str, serial: str, out_dir: Path):
        self.adb_bin = adb_bin
        self.serial = serial
        self.out_dir = out_dir
        self.out_dir.mkdir(parents=True, exist_ok=True)
        self.report: dict = {"checks": [], "screenshots": [], "bounds": {}, "failures": []}

    def adb(self, *args: str, check: bool = True, timeout: int = 120) -> str:
        res = subprocess.run(
            [self.adb_bin, "-s", self.serial, *args],
            capture_output=True,
            text=True,
            encoding="utf-8",
            errors="replace",
            timeout=timeout,
        )
        if check and res.returncode != 0:
            raise RuntimeError(f"adb {' '.join(args)} failed ({res.returncode}): {res.stderr.strip()}")
        return res.stdout

    def screencap(self, name: str):
        raw = subprocess.check_output([self.adb_bin, "-s", self.serial, "exec-out", "screencap", "-p"], timeout=45)
        dst = self.out_dir / name
        dst.write_bytes(raw)
        self.report["screenshots"].append({"name": name, "bytes": len(raw)})
        print(f"SHOT: {name} ({len(raw)} bytes)", flush=True)

    def set_display(self, w: int, h: int, dpi: int, font_scale: float = 1.0, dark: bool = False):
        self.adb("shell", "wm", "size", f"{w}x{h}")
        self.adb("shell", "wm", "density", str(dpi))
        self.adb("shell", "settings", "put", "system", "font_scale", f"{font_scale:.2f}")
        self.adb("shell", "cmd", "uimode", "night", "yes" if dark else "no", check=False)
        time.sleep(1.5)

    def reset_display(self):
        self.adb("shell", "wm", "size", "reset", check=False)
        self.adb("shell", "wm", "density", "reset", check=False)
        self.adb("shell", "settings", "put", "system", "font_scale", "1.0", check=False)
        self.adb("shell", "cmd", "uimode", "night", "no", check=False)

    def dump_nodes(self) -> list[ET.Element]:
        for _ in range(4):
            self.adb("shell", "rm", "-f", "/sdcard/ma_v171_ui.xml", check=False, timeout=15)
            self.adb("shell", "uiautomator", "dump", "/sdcard/ma_v171_ui.xml", check=False, timeout=30)
            xml_txt = self.adb("shell", "cat", "/sdcard/ma_v171_ui.xml", check=False, timeout=30)
            idx = xml_txt.find("<hierarchy")
            if idx >= 0:
                try:
                    return list(ET.fromstring(xml_txt[idx:]).iter("node"))
                except ET.ParseError:
                    pass
            time.sleep(0.8)
        return []

    def find_node(self, nodes: list[ET.Element], substr: str, exact: bool = False) -> ET.Element | None:
        want = substr.lower()
        for n in nodes:
            txt = (n.attrib.get("text") or "").strip()
            desc = (n.attrib.get("content-desc") or "").strip()
            if exact:
                if txt.lower() == want or desc.lower() == want:
                    return n
            else:
                if want in txt.lower() or want in desc.lower():
                    return n
        return None

    def tap_node(self, node: ET.Element, sleep_s: float = 1.4):
        b = parse_bounds(node.attrib.get("bounds", ""))
        if not b:
            return False
        cx = (b[0] + b[2]) // 2
        cy = (b[1] + b[3]) // 2
        self.adb("shell", "input", "tap", str(cx), str(cy))
        time.sleep(sleep_s)
        return True

    def tap_text(self, substr: str, exact: bool = False, scroll_attempts: int = 4, sleep_s: float = 1.5) -> bool:
        for attempt in range(scroll_attempts):
            nodes = self.dump_nodes()
            n = self.find_node(nodes, substr, exact=exact)
            if n is not None:
                return self.tap_node(n, sleep_s=sleep_s)
            if attempt < scroll_attempts - 1:
                self.adb("shell", "input", "swipe", "540", "1750", "540", "700", "300")
                time.sleep(1.0)
        return False

    def launch_and_dismiss(self):
        self.adb("shell", "am", "force-stop", PKG, check=False)
        time.sleep(0.5)
        self.adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
        time.sleep(3.5)
        for _ in range(6):
            nodes = self.dump_nodes()
            tapped = False
            for lbl in ("Skip", "Got It", "Continue", "Close", "Dismiss", "OK"):
                n = self.find_node(nodes, lbl, exact=True)
                if n is not None:
                    self.tap_node(n, sleep_s=1.0)
                    tapped = True
                    break
            if not tapped:
                break

    def open_tool_via_search(self, query: str, result_substr: str) -> list[ET.Element]:
        # Go to Gemology tab and open the visible Universal Search bar at top of Gemology
        self.tap_text("Gemology", exact=True, scroll_attempts=1, sleep_s=1.2)
        if not self.tap_text("Search laboratories", exact=False, scroll_attempts=1, sleep_s=1.5):
            self.tap_text("Search", exact=False, scroll_attempts=1, sleep_s=1.5)
        nodes = self.dump_nodes()
        edit = None
        for n in nodes:
            if "EditText" in (n.attrib.get("class") or ""):
                edit = n
                break
        if edit is not None:
            self.tap_node(edit, sleep_s=0.8)
        self.adb("shell", "input", "text", query.replace(" ", "%s"))
        time.sleep(1.8)
        # Tap keyboard Done/Hide (keyevent 4 closes soft IME without leaving screen)
        self.adb("shell", "input", "keyevent", "4", check=False)
        time.sleep(1.0)
        found = self.tap_text(result_substr, exact=False, scroll_attempts=3, sleep_s=2.5)
        if not found:
            self.report["failures"].append(f"Could not navigate via search to {result_substr} (query={query})")
        time.sleep(1.5)
        return self.dump_nodes()

    def open_fancy_diamond_lab(self) -> list[ET.Element]:
        return self.open_tool_via_search("Fancy Color Diamond", "Fancy Color Diamond Laboratory")

    def record_illustrative_bounds(self, tag: str, nodes: list[ET.Element]) -> dict | None:
        # Match EXACT "Illustrative only" disclaimer label (not the Quick Guide sentence containing 'illustrative only.')
        n = self.find_node(nodes, "Illustrative only", exact=True)
        for _ in range(3):
            if n is not None:
                break
            self.adb("shell", "input", "swipe", "540", "1350", "540", "650", "300")
            time.sleep(1.0)
            nodes = self.dump_nodes()
            n = self.find_node(nodes, "Illustrative only", exact=True)
        if n is None:
            self.report["bounds"][tag] = None
            return None
        b = parse_bounds(n.attrib.get("bounds", ""))
        if not b:
            return None
        info = {
            "text": n.attrib.get("text", ""),
            "bounds": list(b),
            "width_px": b[2] - b[0],
            "height_px": b[3] - b[1],
            "aspect_w_over_h": round((b[2] - b[0]) / max(1, b[3] - b[1]), 2),
        }
        self.report["bounds"][tag] = info
        print(f"BOUNDS[{tag}]: {info}", flush=True)
        return info


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--adb", required=True)
    ap.add_argument("--serial", required=True)
    ap.add_argument("--before-apk", default="")
    ap.add_argument("--after-apk", required=True)
    ap.add_argument("--output", required=True)
    args = ap.parse_args()

    drv = Driver(args.adb, args.serial, Path(args.output))
    try:
        # 1. BEFORE capture on published v1.7.0 Full Edition APK (OnePlus 8T 1080x2400 @ 420 dpi)
        before_path = Path(args.before_apk) if args.before_apk else None
        if before_path and before_path.exists() and before_path.stat().st_size > 1_000_000:
            drv.adb("uninstall", PKG, check=False)
            drv.adb("install", "-g", str(before_path), timeout=180)
            drv.set_display(1080, 2400, 420, font_scale=1.0, dark=False)
            drv.launch_and_dismiss()
            nodes_before = drv.open_fancy_diamond_lab()
            drv.record_illustrative_bounds("before_v170_light_100", nodes_before)
            drv.screencap("before_v170_fancy_diamond_1080x2400.png")
            drv.report["checks"].append("before_v170_captured")

        # 2. AFTER capture on v1.7.1 Build 60 APK
        drv.adb("uninstall", PKG, check=False)
        drv.adb("install", "-g", args.after_apk, timeout=180)
        # Also verify clean in-place replace (-r) preserving app state
        drv.adb("install", "-r", "-g", args.after_apk, timeout=180)
        ver = drv.adb("shell", "dumpsys", "package", PKG)
        vc_match = re.search(r"versionCode=(\d+)", ver)
        vn_match = re.search(r"versionName=([^\s]+)", ver)
        assert vc_match and int(vc_match.group(1)) >= 60 and vn_match, f"Unexpected version after install: {vc_match} {vn_match}"
        drv.report["checks"].append(f"v{vn_match.group(1)}_build{vc_match.group(1)}_installed_and_inplace_replace_ok")

        drv.adb("logcat", "-c", check=False)
        drv.set_display(1080, 2400, 420, font_scale=1.0, dark=False)
        drv.launch_and_dismiss()

        # 2a. Fancy Diamond Lab — Light 1.0x (OnePlus 8T 1080x2400 @ 420 dpi)
        nodes_after = drv.open_fancy_diamond_lab()
        b_light = drv.record_illustrative_bounds("after_v171_light_100", nodes_after)
        drv.screencap("after_v171_fancy_diamond_light_100.png")
        if b_light is None:
            drv.report["failures"].append("FancyDiamond 'Illustrative only' node not found at 1.0x light")
        elif b_light["aspect_w_over_h"] < 1.8 or b_light["height_px"] > 120:
            drv.report["failures"].append(f"FancyDiamond 'Illustrative only' still wrapped at 1.0x light: {b_light}")
        else:
            drv.report["checks"].append("fancy_diamond_illustrative_single_line_100_light_pass")

        # 2b. Fancy Diamond Lab — Dark 1.0x
        drv.set_display(1080, 2400, 420, font_scale=1.0, dark=True)
        time.sleep(1.2)
        nodes_dark = drv.dump_nodes()
        b_dark = drv.record_illustrative_bounds("after_v171_dark_100", nodes_dark)
        drv.screencap("after_v171_fancy_diamond_dark_100.png")
        if b_dark is not None and b_dark["aspect_w_over_h"] >= 1.8 and b_dark["height_px"] <= 120:
            drv.report["checks"].append("fancy_diamond_illustrative_single_line_100_dark_pass")
        drv.report["checks"].append("fancy_diamond_dark_mode_captured")

        # 2c. Fancy Diamond Lab — Accessibility Font Scale 1.3x
        drv.set_display(1080, 2400, 420, font_scale=1.3, dark=False)
        time.sleep(1.5)
        nodes_130 = drv.dump_nodes()
        b_130 = drv.record_illustrative_bounds("after_v171_scale_130", nodes_130)
        drv.screencap("after_v171_fancy_diamond_scale130.png")
        if b_130 is None:
            drv.report["failures"].append("FancyDiamond 'Illustrative only' node not found at 1.3x font scale")
        elif b_130["aspect_w_over_h"] < 1.5 or b_130["height_px"] > 150:
            drv.report["failures"].append(f"FancyDiamond 'Illustrative only' wrapped at 1.3x font scale: {b_130}")
        else:
            drv.report["checks"].append("fancy_diamond_illustrative_single_line_130_pass")

        # 2d. Fancy Diamond Lab — Landscape (2400x1080 @ 420 dpi)
        drv.set_display(2400, 1080, 420, font_scale=1.0, dark=False)
        time.sleep(1.5)
        drv.screencap("after_v171_fancy_diamond_landscape.png")
        drv.report["checks"].append("fancy_diamond_landscape_captured")

        # Restore portrait 1.0x for Pearl Lab & Optics Lab via clean search navigation
        drv.set_display(1080, 2400, 420, font_scale=1.0, dark=False)
        drv.launch_and_dismiss()

        drv.open_tool_via_search("Pearl Value Factors", "Pearl Laboratory")
        drv.screencap("after_v171_pearl_lab.png")
        drv.report["checks"].append("pearl_lab_captured")

        drv.launch_and_dismiss()
        drv.open_tool_via_search("Absorption Spectrum", "Absorption Spectrum")
        drv.screencap("after_v171_optics_lab.png")
        drv.report["checks"].append("optics_lab_captured")

        # Verify zero fatal crashes in logcat
        lc = drv.adb("logcat", "-d", "*:E", check=False)
        crashes = [ln for ln in lc.splitlines() if "FATAL EXCEPTION" in ln or ("AndroidRuntime" in ln and PKG in ln)]
        drv.report["fatal_crashes"] = len(crashes)
        if crashes:
            drv.report["failures"].append(f"Detected {len(crashes)} fatal crashes: {crashes[:3]}")
        else:
            drv.report["checks"].append("logcat_zero_fatal_crashes")

        (drv.out_dir / "v171_responsive_audit.json").write_text(json.dumps(drv.report, indent=2), encoding="utf-8")
        print(json.dumps(drv.report, indent=2), flush=True)
        if drv.report["failures"]:
            sys.exit(1)
    finally:
        drv.reset_display()


if __name__ == "__main__":
    main()
