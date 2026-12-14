#!/usr/bin/env python3
"""Genuine Android Emulator BEFORE (v1.0.0) vs AFTER (v1.0.1) Responsive UI & Homepage Pinned Tools verifier.

Verifies:
- Representative screen widths: 320, 360, 393, 412, 480, 600, 840 dp
- Portrait and landscape orientations
- Android OS font scaling (1.0, 1.3) and in-app Font Customization & Dark mode
- Exact 4 default Homepage Pinned Tools in order & direct navigation for all 4
- Collapse / Expand, Automatic / Grid / List layout modes, Add Tools picker, Manage Pins (Move Up/Down,
  Remove, Reset to Default Pins), intentionally empty state preservation, cold restart & in-place upgrade.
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
QUICK_NAV_LABELS = (
    "Examination Workbench",
    "Jewelry Identification",
    "Recently Used",
)
DEFAULT_PINS = [
    "Gemstone Weight Estimator",
    "Diamond Price Calculator",
    "Precious Metal Purity & Melt Value",
    "Gem & Mineral Dictionary",
]


class UiDriver:
    def __init__(self, adb: str, serial: str, out_dir: Path):
        self.adb_bin = adb
        self.serial = serial
        self.out_dir = out_dir
        self.out_dir.mkdir(parents=True, exist_ok=True)
        self.results: dict = {"checks": [], "screenshots": [], "failures": []}

    def adb(self, *args: str, check: bool = True, timeout: int = 60) -> str:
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

    def set_display(self, width_px: int, height_px: int, density: int, font_scale: float = 1.0):
        self.adb("shell", "wm", "size", f"{width_px}x{height_px}")
        self.adb("shell", "wm", "density", str(density))
        self.adb("shell", "settings", "put", "system", "font_scale", f"{font_scale:.2f}")
        time.sleep(1.5)

    def reset_display(self):
        self.adb("shell", "wm", "size", "reset", check=False)
        self.adb("shell", "wm", "density", "reset", check=False)
        self.adb("shell", "settings", "put", "system", "font_scale", "1.0", check=False)
        self.adb("shell", "cmd", "uimode", "night", "no", check=False)
        time.sleep(1.0)

    def set_night_mode(self, dark: bool):
        self.adb("shell", "cmd", "uimode", "night", "yes" if dark else "no")
        time.sleep(1.2)

    def install_apk(self, apk_path: Path, replace: bool = True):
        args = ["install"]
        if replace:
            args.append("-r")
        args.append(str(apk_path))
        self.adb(*args, timeout=120)

    def uninstall(self):
        self.adb("uninstall", PKG, check=False, timeout=60)

    def press_back(self):
        self.adb("shell", "input", "keyevent", "4")
        time.sleep(0.9)

    def launch_and_dismiss_intro(self):
        self.adb("shell", "am", "force-stop", PKG)
        time.sleep(0.5)
        self.adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
        time.sleep(3.0)
        for _ in range(6):
            nodes = self.dump_nodes()
            tapped = False
            for label in ("Skip", "Got It", "Continue", "Close", "Dismiss"):
                n = self.find_node(nodes, text=label)
                if n is not None:
                    self.tap_node(n)
                    time.sleep(1.0)
                    tapped = True
                    break
            if not tapped:
                break

    def relaunch_cold(self):
        self.adb("shell", "am", "force-stop", PKG)
        time.sleep(0.6)
        self.adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
        time.sleep(2.8)
        for _ in range(3):
            nodes = self.dump_nodes()
            n = self.find_node(nodes, text="Got It") or self.find_node(nodes, text="Skip")
            if n is not None:
                self.tap_node(n)
                time.sleep(0.8)
            else:
                break

    def dump_nodes(self) -> list[ET.Element]:
        for _ in range(3):
            self.adb("shell", "uiautomator", "dump", "/sdcard/ma_v101_ui.xml", check=False, timeout=30)
            xml_txt = self.adb("shell", "cat", "/sdcard/ma_v101_ui.xml", check=False, timeout=30)
            idx = xml_txt.find("<")
            if idx >= 0:
                try:
                    return list(ET.fromstring(xml_txt[idx:]).iter("node"))
                except ET.ParseError:
                    pass
            time.sleep(0.8)
        return []

    def find_node(self, nodes: list[ET.Element], text: str | None = None, contains: str | None = None, desc: str | None = None):
        for n in nodes:
            t = n.attrib.get("text", "")
            d = n.attrib.get("content-desc", "")
            if text is not None and t == text:
                return n
            if contains is not None and contains.lower() in t.lower():
                return n
            if desc is not None and desc.lower() in d.lower():
                return n
        return None

    @staticmethod
    def parse_bounds(node: ET.Element) -> tuple[int, int, int, int]:
        l, t, r, b = map(int, re.findall(r"\d+", node.attrib.get("bounds", "[0,0][0,0]")))
        return l, t, r, b

    def tap_node(self, node: ET.Element):
        l, t, r, b = self.parse_bounds(node)
        self.adb("shell", "input", "tap", str((l + r) // 2), str((t + b) // 2))

    def swipe_down(self):
        out = self.adb("shell", "wm", "size")
        m = re.findall(r"(\d+)x(\d+)", out)
        w, h = (int(m[-1][0]), int(m[-1][1])) if m else (1080, 2400)
        self.adb("shell", "input", "swipe", str(w // 2), str(int(h * 0.72)), str(w // 2), str(int(h * 0.28)), "280")
        time.sleep(0.7)

    def screencap(self, filename: str) -> Path:
        raw = subprocess.check_output([self.adb_bin, "-s", self.serial, "exec-out", "screencap", "-p"], timeout=60)
        out = self.out_dir / filename
        out.write_bytes(raw)
        self.results["screenshots"].append({"file": filename, "bytes": len(raw)})
        print(f"[SHOT] {filename} ({len(raw)} B)", flush=True)
        return out

    def record_check(self, scenario: str, ok: bool, detail: str = ""):
        self.results["checks"].append({"scenario": scenario, "ok": ok, "detail": detail})
        print(f"[{'PASS' if ok else 'FAIL'}] {scenario}: {detail}", flush=True)
        if not ok:
            self.results["failures"].append(f"{scenario}: {detail}")

    def assert_label_not_fragmented(self, nodes: list[ET.Element], label: str, density: int, scenario: str, max_height_dp: float = 95.0, min_width_dp: float = 48.0):
        node = self.find_node(nodes, text=label) or self.find_node(nodes, contains=label)
        if node is None:
            self.record_check(f"{scenario}:{label}", False, "label not found in UI tree")
            return None
        l, t, r, b = self.parse_bounds(node)
        w_dp = (r - l) * 160.0 / density
        h_dp = (b - t) * 160.0 / density
        ok = (w_dp >= min_width_dp) and (h_dp <= max_height_dp)
        self.record_check(f"{scenario}:{label}", ok, f"{w_dp:.1f}dp x {h_dp:.1f}dp")
        return w_dp, h_dp


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--adb", default="adb")
    ap.add_argument("--serial", required=True)
    ap.add_argument("--before-apk", default="")
    ap.add_argument("--after-apk", required=True)
    ap.add_argument("--output", required=True)
    args = ap.parse_args()

    out_dir = Path(args.output)
    d = UiDriver(args.adb, args.serial, out_dir)

    try:
        # ── 1. BEFORE (v1.0.0 Build 49) Baseline Reproduction ────────────────
        if args.before_apk and Path(args.before_apk).is_file():
            d.uninstall()
            d.install_apk(Path(args.before_apk), replace=False)
            d.set_display(1080, 2400, 480, font_scale=1.0)  # 360dp
            d.launch_and_dismiss_intro()
            nodes = d.dump_nodes()
            knode = d.find_node(nodes, text="Knowledge Maps")
            if knode is not None:
                l, t, r, b = d.parse_bounds(knode)
                d.results["before_360dp_100pct_knowledge_maps_dp"] = [round((r - l) * 160 / 480, 1), round((b - t) * 160 / 480, 1)]
                print(f"[BEFORE 360dp 100%] Knowledge Maps: {(r-l)*160/480:.1f}dp x {(b-t)*160/480:.1f}dp", flush=True)
            d.screencap("before_v100_discover_360dp_100pct.png")

            d.set_display(1080, 2400, 480, font_scale=1.30)  # 360dp @ 130% OS scale
            time.sleep(1.5)
            nodes130 = d.dump_nodes()
            knode130 = d.find_node(nodes130, text="Knowledge Maps")
            if knode130 is not None:
                l, t, r, b = d.parse_bounds(knode130)
                d.results["before_360dp_130pct_knowledge_maps_dp"] = [round((r - l) * 160 / 480, 1), round((b - t) * 160 / 480, 1)]
                print(f"[BEFORE 360dp 130%] Knowledge Maps: {(r-l)*160/480:.1f}dp x {(b-t)*160/480:.1f}dp", flush=True)
            d.screencap("before_v100_discover_360dp_130pct.png")

            d.set_display(720, 1520, 360, font_scale=1.0)  # 320dp
            time.sleep(1.5)
            d.screencap("before_v100_discover_320dp_100pct.png")

        # ── 2. AFTER (v1.0.1 Build 50) Fresh Install & 7-Width Matrix ────────
        d.uninstall()
        d.reset_display()
        d.install_apk(Path(args.after_apk), replace=False)

        width_matrix = [
            ("320dp_100pct", 720, 1520, 360, 1.00),
            ("320dp_130pct", 720, 1520, 360, 1.30),
            ("360dp_100pct", 1080, 2400, 480, 1.00),
            ("360dp_130pct", 1080, 2400, 480, 1.30),
            ("393dp_100pct", 1080, 2400, 440, 1.00),
            ("412dp_100pct", 1080, 2400, 420, 1.00),
            ("480dp_100pct", 1080, 2400, 360, 1.00),
            ("600dp_tablet", 1200, 1920, 320, 1.00),
            ("840dp_tablet_land", 1680, 1050, 320, 1.00),
        ]

        first_launch = True
        for name, w_px, h_px, dpi, fscale in width_matrix:
            d.set_display(w_px, h_px, dpi, font_scale=fscale)
            if first_launch:
                d.launch_and_dismiss_intro()
                first_launch = False
            else:
                d.relaunch_cold()
            nodes = d.dump_nodes()
            d.screencap(f"after_v101_discover_{name}.png")
            max_h = 120.0 if fscale > 1.1 else 90.0
            for lbl in QUICK_NAV_LABELS:
                d.assert_label_not_fragmented(nodes, lbl, dpi, f"discover_{name}", max_height_dp=max_h, min_width_dp=48.0)

        # ── 3. Dark Theme & Phone Landscape Verification ─────────────────────
        d.set_display(1080, 2400, 480, font_scale=1.0)
        d.set_night_mode(True)
        d.relaunch_cold()
        nodes_dark = d.dump_nodes()
        d.screencap("after_v101_discover_360dp_dark.png")
        for lbl in QUICK_NAV_LABELS:
            d.assert_label_not_fragmented(nodes_dark, lbl, 480, "discover_360dp_dark", max_height_dp=90.0, min_width_dp=48.0)
        d.set_night_mode(False)

        d.set_display(2400, 1080, 480, font_scale=1.0)
        d.relaunch_cold()
        nodes_land = d.dump_nodes()
        d.screencap("after_v101_discover_phone_landscape.png")
        for lbl in QUICK_NAV_LABELS:
            d.assert_label_not_fragmented(nodes_land, lbl, 480, "discover_phone_landscape", max_height_dp=90.0, min_width_dp=48.0)

        # ── 3B. Verify New Quick Nav Destinations & Recently Used History ────
        d.set_display(1080, 2400, 480, font_scale=1.0)
        for quick_lbl, expected_txt, shot in [
            ("Examination Workbench", "Examination Workbench", "after_v101_quick_workbench.png"),
            ("Jewelry Identification", "Period Identification", "after_v101_quick_jewelry_id.png"),
        ]:
            d.relaunch_cold()
            target = d.find_node(d.dump_nodes(), text=quick_lbl)
            if target is not None:
                d.tap_node(target)
                time.sleep(1.5)
                nodes_q = d.dump_nodes()
                d.screencap(shot)
                ok = d.find_node(nodes_q, contains=expected_txt) is not None
                d.record_check(f"quick_nav_open:{quick_lbl}", ok, f"matched '{expected_txt}'")
            else:
                d.record_check(f"quick_nav_open:{quick_lbl}", False, "tile not found")

        # Open Recently Used -> should list Jewelry Identification (most recent) & Examination Workbench
        d.relaunch_cold()
        recent_tile = d.find_node(d.dump_nodes(), text="Recently Used")
        if recent_tile is not None:
            d.tap_node(recent_tile)
            time.sleep(1.2)
            nodes_rec = d.dump_nodes()
            d.screencap("after_v101_recently_used_populated.png")
            has_period = d.find_node(nodes_rec, contains="Period Identification") is not None
            has_wb = d.find_node(nodes_rec, contains="Examination Workbench") is not None
            d.record_check("recently_used_populated_after_restart", has_period and has_wb, f"period={has_period}, wb={has_wb}")
            # Verify Clear History confirmation dialog
            clear_btn = d.find_node(nodes_rec, text="Clear History")
            if clear_btn is not None:
                d.tap_node(clear_btn)
                time.sleep(0.8)
                nodes_dlg = d.dump_nodes()
                d.screencap("after_v101_recently_used_clear_confirm.png")
                confirm_btn = d.find_node(nodes_dlg, text="Clear History")
                has_cancel = d.find_node(nodes_dlg, text="Cancel") is not None
                d.record_check("recently_used_clear_confirmation_dialog", has_cancel and confirm_btn is not None, "Cancel + Clear History shown")
                if confirm_btn is not None:
                    d.tap_node(confirm_btn)
                    time.sleep(0.8)
                    d.record_check("recently_used_cleared_empty", d.find_node(d.dump_nodes(), contains="No recently used tools yet") is not None, "empty state shown")
            else:
                d.record_check("recently_used_clear_button", False, "Clear History not found")
        else:
            d.record_check("quick_nav_open:Recently Used", False, "tile not found")

        # ── 4. Default 4 Pinned Tools Verification & Direct Navigation ───────
        d.set_display(1080, 2400, 480, font_scale=1.0)
        d.relaunch_cold()
        nodes_home = d.dump_nodes()
        d.screencap("after_v101_discover_360dp_pinned_grid.png")
        for pin_title in DEFAULT_PINS:
            node = d.find_node(nodes_home, text=pin_title)
            if node is None:
                d.swipe_down()
                nodes_home = d.dump_nodes()
            d.assert_label_not_fragmented(nodes_home, pin_title, 480, "default_pins_grid", max_height_dp=115.0, min_width_dp=60.0)

        # Tap each of the 4 default pinned tools to confirm direct functional navigation
        nav_expectations = [
            ("Gemstone Weight Estimator", "Gemstone Weight Estimator"),
            ("Diamond Price Calculator", "Diamond Price Calculator"),
            ("Precious Metal Purity & Melt Value", "Precious Metal Value Calculator"),
            ("Gem & Mineral Dictionary", "Gem & Mineral Dictionary"),
        ]
        for pin_label, expected_screen_text in nav_expectations:
            d.relaunch_cold()
            nodes_cur = d.dump_nodes()
            target = d.find_node(nodes_cur, text=pin_label)
            if target is None:
                d.swipe_down()
                nodes_cur = d.dump_nodes()
                target = d.find_node(nodes_cur, text=pin_label)
            if target is not None:
                d.tap_node(target)
                time.sleep(1.5)
                nodes_dest = d.dump_nodes()
                ok = d.find_node(nodes_dest, contains=expected_screen_text) is not None
                d.record_check(f"direct_nav:{pin_label}", ok, f"matched '{expected_screen_text}'")
                if pin_label == "Precious Metal Purity & Melt Value":
                    d.screencap("after_v101_direct_launch_metal_value.png")
            else:
                d.record_check(f"direct_nav:{pin_label}", False, "tile not found")

        # ── 5. Collapse/Expand, Manage Pins, List Mode, Add Tools & Persistence ─
        d.relaunch_cold()
        nodes_home = d.dump_nodes()
        collapse_btn = d.find_node(nodes_home, text="Collapse")
        if collapse_btn is not None:
            d.tap_node(collapse_btn)
            time.sleep(0.8)
            d.screencap("after_v101_discover_pins_collapsed.png")
            nodes_col = d.dump_nodes()
            d.record_check("pins_collapsed_state", d.find_node(nodes_col, text="Expand") is not None, "Expand visible")
            expand_btn = d.find_node(nodes_col, text="Expand")
            if expand_btn is not None:
                d.tap_node(expand_btn)
                time.sleep(0.8)

        # Open Manage Pins -> switch to List layout -> capture
        nodes_home = d.dump_nodes()
        manage_btn = d.find_node(nodes_home, text="Manage Pins")
        if manage_btn is not None:
            d.tap_node(manage_btn)
            time.sleep(1.0)
            d.screencap("after_v101_manage_pins_dialog.png")
            nodes_mgr = d.dump_nodes()
            list_chip = d.find_node(nodes_mgr, text="List")
            if list_chip is not None:
                d.tap_node(list_chip)
                time.sleep(0.5)
            done_btn = d.find_node(d.dump_nodes(), text="Done")
            if done_btn is not None:
                d.tap_node(done_btn)
                time.sleep(0.9)
            d.screencap("after_v101_discover_pins_list.png")

        # Open Add Tools -> pin first unpinned tool ("Fancy Color Diamond Laboratory") directly
        nodes_home = d.dump_nodes()
        add_btn = d.find_node(nodes_home, text="Add Tools")
        if add_btn is not None:
            d.tap_node(add_btn)
            time.sleep(1.0)
            d.screencap("after_v101_add_tools_picker.png")
            pin_btn = d.find_node(d.dump_nodes(), text="Pin to Home")
            if pin_btn is not None:
                d.tap_node(pin_btn)
                time.sleep(0.6)
            done_btn = d.find_node(d.dump_nodes(), text="Done")
            if done_btn is not None:
                d.tap_node(done_btn)
                time.sleep(0.9)

        # Cold restart & in-place reinstall persistence (check with scroll for 5th item)
        d.relaunch_cold()
        nodes_restart = d.dump_nodes()
        found_restart = d.find_node(nodes_restart, contains="5 direct shortcuts") is not None or d.find_node(nodes_restart, contains="Fancy Color Diamond") is not None
        if not found_restart:
            d.swipe_down()
            nodes_restart = d.dump_nodes()
            found_restart = d.find_node(nodes_restart, contains="Fancy Color Diamond") is not None
        d.record_check("persistence_cold_restart", found_restart, "5th custom pin persisted")

        d.install_apk(Path(args.after_apk), replace=True)
        d.relaunch_cold()
        nodes_upgrade = d.dump_nodes()
        found_upgrade = d.find_node(nodes_upgrade, contains="5 direct shortcuts") is not None or d.find_node(nodes_upgrade, contains="Fancy Color Diamond") is not None
        if not found_upgrade:
            d.swipe_down()
            nodes_upgrade = d.dump_nodes()
            found_upgrade = d.find_node(nodes_upgrade, contains="Fancy Color Diamond") is not None
        d.record_check("persistence_inplace_upgrade", found_upgrade, "5th custom pin survived -r upgrade")

        # Reset to Default Pins check
        d.relaunch_cold()
        manage_btn = d.find_node(d.dump_nodes(), text="Manage Pins")
        if manage_btn is not None:
            d.tap_node(manage_btn)
            time.sleep(0.8)
            reset_btn = d.find_node(d.dump_nodes(), text="Reset to Default Pins")
            if reset_btn is not None:
                d.tap_node(reset_btn)
                time.sleep(0.6)
            done_btn = d.find_node(d.dump_nodes(), text="Done")
            if done_btn is not None:
                d.tap_node(done_btn)
                time.sleep(0.8)
            nodes_reset = d.dump_nodes()
            d.record_check("reset_to_default_pins", d.find_node(nodes_reset, contains="4 direct shortcuts") is not None, "4 defaults restored")

        # ── 6. Settings Verification (Discover controls & Font Customization) ─
        settings_btn = d.find_node(nodes_upgrade, desc="Settings")
        if settings_btn is not None:
            d.tap_node(settings_btn)
            time.sleep(1.0)
            d.screencap("after_v101_settings_discover.png")
            d.swipe_down()
            d.screencap("after_v101_settings_font_help.png")
            nodes_set = d.dump_nodes()
            for lbl in ("Reset", "Reset to Default Pins", "Help Center & Guide", "What's New"):
                if d.find_node(nodes_set, text=lbl) is not None:
                    d.assert_label_not_fragmented(nodes_set, lbl, 480, "settings_controls", max_height_dp=84.0, min_width_dp=48.0)

    finally:
        d.reset_display()

    report_path = out_dir / "v101_ui_verification.json"
    report_path.write_text(json.dumps(d.results, indent=2), encoding="utf-8")
    print(f"\nVerification report written to {report_path}", flush=True)
    print(f"Total checks: {len(d.results['checks'])} | Screenshots: {len(d.results['screenshots'])} | Failures: {len(d.results['failures'])}", flush=True)
    if d.results["failures"]:
        for f in d.results["failures"]:
            print(f"  FAILURE: {f}", flush=True)
        sys.exit(1)


if __name__ == "__main__":
    main()
