"""Run the mandatory real-world dictionary suite on the current Android list screen.

Open Gemology > Gem & Mineral Dictionary, clear filters, and disconnect networking first.
The suite opens each hit and checks visible independently worded definition text.
"""
import argparse
import json
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

CORE = [
    ("Diamond", "tetrahedral bonding"), ("Ruby", "Red gem corundum"), ("Sapphire", "corundum outside"),
    ("Emerald", "Green gem beryl"), ("Corundum", "Aluminium oxide mineral"), ("Beryl", "beryllium aluminium silicate"),
    ("Spinel", "magnesium aluminium oxide"), ("Garnet", "mineral supergroup"), ("Tourmaline", "complex borosilicate"),
    ("Quartz", "Crystalline silicon dioxide"), ("Amethyst", "Purple quartz"), ("Alexandrite", "changes apparent color"),
    ("Chrysoberyl", "beryllium aluminium oxide"), ("Tanzanite", "gem variety of zoisite"),
    ("Opal", "noncrystalline silica"), ("Jadeite", "sodium aluminium pyroxene"), ("Nephrite", "amphibole fibers"),
    ("Topaz", "perfect basal cleavage"), ("Zircon", "zirconium silicate"), ("Aquamarine", "gem beryl"),
    ("Refractive index", "ratio of light speed"), ("Birefringence", "difference between two refractive indices"),
    ("Specific gravity", "dimensionless ratio"), ("Dispersion", "refractive index with wavelength"),
    ("Pleochroism", "absorption color"), ("Fluorescence", "Luminescence during excitation"),
    ("Phosphorescence", "persists after excitation"), ("Hardness", "Resistance to scratching"),
    ("Cleavage", "Preferential breakage"), ("Fracture", "broken surface"), ("Luster", "surface in reflected light"),
    ("Crystal system", "seven symmetry classifications"), ("Carat", "0.200 grams"), ("Cabochon", "smoothly curved face"),
    ("Facet", "cut or polished plane"), ("Table", "flat facet at the top"), ("Crown", "above its girdle"),
    ("Pavilion", "below its girdle"), ("Girdle", "separating the crown from the pavilion"), ("Culet", "bottom of a faceted"),
    ("Inclusion", "enclosed within a mineral"), ("Synthetic gemstone", "substantially the same composition"),
    ("Simulant", "imitate another gem"), ("Heat treatment", "Intentional heating"),
]
VARIANTS = [
    ("RI", "Refractive index", "ratio of light speed"), ("lustre", "Luster", "surface in reflected light"),
    ("diam", "Diamond", "tetrahedral bonding"), ("aquamarne", "Aquamarine", "gem beryl"),
    ("thermal treatment", "Heat treatment", "Intentional heating"),
]

UI_COVERAGE = [
    ("Hydrothermal", "Hydrothermal", "hot aqueous solutions"),
    ("Hydrothermal synthesis", "Hydrothermal synthesis", "pressurized aqueous solution"),
    ("Flux growth", "Flux growth", "molten solvent"),
    ("HPHT", "High-pressure high-temperature", "pressure and high temperature"),
    ("CVD", "Chemical vapor deposition", "gaseous reactants"),
    ("Bort", "Bort", "low-grade diamond material"),
    ("Carbonado", "Carbonado", "many small diamond grains"),
    ("Ballas", "Ballas", "rounded polycrystalline diamond aggregate"),
    ("Dichroism", "Dichroism", "two distinct"),
    ("Trichroism", "Trichroism", "three distinct"),
    ("Refraction", "Refraction", "propagation direction"),
    ("Asterism", "Asterism", "star-shaped"),
    ("Chatoyancy", "Chatoyancy", "narrow band"),
    ("Adularescence", "Adularescence", "soft internal sheen"),
    ("Labradorescence", "Labradorescence", "fine internal layers"),
    ("Critical angle", "Critical angle", "higher-index medium"),
    ("Total internal reflection", "Total internal reflection", "incidence angle"),
    ("Isotropic", "Isotropic", "direction independent"),
    ("Anisotropic", "Anisotropic", "depends on direction"),
    ("Uniaxial", "Uniaxial", "one optic axis"),
    ("Biaxial", "Biaxial", "two optic axes"),
    ("Optic sign", "Optic sign", "acute bisectrix"),
    ("ADR", "Anomalous double refraction", "nominally isotropic"),
    ("Jardin", "Jardin", "garden-like appearance"),
    ("Trapiche emerald", "Trapiche emerald", "radial pattern"),
    ("Emerald cut", "Emerald cut", "truncated corners"),
    ("Fracture filling", "Fracture filling", "surface-reaching fractures"),
    ("Diffusion treatment", "Diffusion treatment", "elevated temperature"),
    ("Irradiation", "Irradiation", "ionizing radiation"),
    ("Doublet", "Doublet", "joining two pieces"),
    ("Triplet", "Triplet", "joining three pieces"),
    ("Balas ruby", "Balas ruby", "historical label"),
    ("Oriental emerald", "Oriental emerald", "green sapphire"),
]


class Device:
    def __init__(self, adb, serial):
        self.command = [str(adb.resolve()), "-s", serial]

    def run(self, *args):
        return subprocess.run(self.command + list(args), check=True, capture_output=True, text=True,
                              encoding="utf-8", timeout=35).stdout

    def nodes(self):
        self.run("shell", "uiautomator", "dump", "/sdcard/mineralatlas-dictionary-suite.xml")
        return list(ET.fromstring(self.run("shell", "cat", "/sdcard/mineralatlas-dictionary-suite.xml")).iter("node"))

    def node(self, predicate):
        visible = []
        for _ in range(4):
            visible = self.nodes()
            for node in visible:
                if predicate(node):
                    return node
        raise AssertionError([node.get("text") for node in visible if node.get("text")])

    def click(self, node):
        left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
        self.run("shell", "input", "tap", str((left + right) // 2), str((top + bottom) // 2))

    def text(self, text):
        return self.node(lambda n: n.get("text") == text and n.get("class") != "android.widget.EditText")

    def open_shortcut(self, label):
        for _ in range(10):
            nodes = self.nodes()
            visible = next((node for node in nodes if node.get("text") == label), None)
            if visible is not None:
                self.click(visible)
                return
            containers = [tuple(map(int, re.findall(r"\d+", n.get("bounds"))))
                          for n in nodes if n.get("scrollable") == "true"]
            # During the navigation transition the new page may have no scroll
            # semantics yet. Some device sizes also omit the scrollable flag.
            dashboard_ready = any(n.get("text") in {"Pinned Tools", "Gem Property Atlas"} for n in nodes)
            if not containers and dashboard_ready:
                containers = [tuple(map(int, re.findall(r"\d+", n.get("bounds")))) for n in nodes[:1]]
            if not containers or len(containers[0]) != 4:
                time.sleep(.35)
                continue
            left, top, right, bottom = max(containers, key=lambda area: area[3] - area[1])
            x = (left + right) // 2
            height = bottom - top
            self.run("shell", "input", "swipe", str(x), str(top + height * 3 // 4),
                     str(x), str(top + height // 3), "300")
        raise AssertionError(f"Could not open {label}")

    def _ensure_dictionary_field(self):
        for _ in range(4):
            nodes = self.nodes()
            field = next((n for n in nodes if n.get("class") == "android.widget.EditText"), None)
            if field is not None:
                return nodes, field
            # Recover gracefully if an IME-dismiss Back event navigated out of the dictionary screen.
            if any(n.get("text") == "Gem & Mineral Dictionary" for n in nodes):
                self.open_shortcut("Gem & Mineral Dictionary")
                time.sleep(0.4)
            elif any(n.get("text") == "Gemology" for n in nodes):
                self.click(self.text("Gemology"))
                self.open_shortcut("Gem & Mineral Dictionary")
                time.sleep(0.4)
            else:
                time.sleep(0.35)
        raise AssertionError("Dictionary search EditText not found on screen")

    def enter(self, query, expected_title=None):
        nodes, field = self._ensure_dictionary_field()
        clear = next((n for n in nodes if n.get("text") == "Clear"), None)
        if clear is not None:
            self.click(clear)
            time.sleep(0.25)
            nodes, field = self._ensure_dictionary_field()
        self.click(field)
        self.run("shell", "input", "text", query.replace(" ", "%s"))
        time.sleep(0.45)
        # Check whether the target result is already visible before ever touching BACK (keyevent 4),
        # because pressing BACK while the soft keyboard is already closing can pop the screen.
        if expected_title is not None:
            visible = self.nodes()
            if any(n.get("text") == expected_title and n.get("class") != "android.widget.EditText" for n in visible):
                return
        if "mInputShown=true" in self.run("shell", "dumpsys", "input_method"):
            self.run("shell", "input", "keyevent", "4")
            time.sleep(0.3)

    def definition(self, query, title, expected):
        self.enter(query, expected_title=title)
        self.click(self.text(title))
        self.node(lambda n: expected.casefold() in n.get("text", "").casefold())


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--adb", required=True, type=Path)
    parser.add_argument("--serial", default="emulator-5580")
    parser.add_argument("--report", required=True, type=Path)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--supplemental", action="store_true")
    mode.add_argument("--smoke", action="store_true")
    parser.add_argument("--open", action="store_true", help="Open the dictionary from the app dashboard")
    args = parser.parse_args()
    device = Device(args.adb, args.serial)
    if args.open:
        device.run("shell", "am", "force-stop", "com.roshanravan.mineralatlas")
        device.run("shell", "am", "start", "-W", "-n", "com.roshanravan.mineralatlas/.MainActivity")
        for _ in range(10):
            time.sleep(0.8)
            nodes = device.nodes()
            skip = next((n for n in nodes if n.get("text") == "Skip"), None)
            if skip is not None:
                device.click(skip)
                time.sleep(0.6)
                break
            if any(n.get("text") == "Gemology" for n in nodes):
                break
        device.click(device.text("Gemology"))
        device.open_shortcut("Gem & Mineral Dictionary")
    rows = []
    cases = UI_COVERAGE if args.supplemental else [(q, "Synthetic gem" if q == "Synthetic gemstone" else q, defn)
                                                 for q, defn in CORE] + VARIANTS
    if args.smoke:
        cases = [("Diamond", "Diamond", "tetrahedral bonding"), ("Emerald", "Emerald", "Green gem beryl")] + [
            case for case in UI_COVERAGE if case[0] in {"Ballas", "HPHT", "Flux growth", "Oriental emerald"}
        ]
    for query, title, expected in cases:
        try:
            device.definition(query, title, expected)
            rows.append({"query": query, "entry": title, "result": "pass"})
        except (AssertionError, subprocess.SubprocessError) as error:
            rows.append({"query": query, "entry": title, "result": "fail", "screen": str(error)})
        print(rows[-1], flush=True)
        args.report.write_text(json.dumps(rows, indent=2) + "\n", encoding="utf-8")
    if any(row["result"] != "pass" for row in rows):
        raise SystemExit(1)


if __name__ == "__main__":
    main()
