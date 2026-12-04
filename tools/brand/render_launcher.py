"""Render density-specific legacy launcher PNGs from the editable Android vector."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

from PIL import Image, ImageDraw

resources = Path(__file__).resolve().parents[2] / "app/src/main/res"
android = "{http://schemas.android.com/apk/res/android}"
crystal = ET.parse(resources / "drawable/mineralatlas_crystal.xml").getroot()
graphite = ET.parse(resources / "values/colors.xml").find("color").text

for density, size in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)):
    folder = resources / f"mipmap-{density}"
    folder.mkdir(exist_ok=True)
    for round_icon in (False, True):
        factor = size * 4
        image = Image.new("RGBA", (factor, factor))
        canvas = ImageDraw.Draw(image)
        outline = (1, 1, factor - 2, factor - 2)
        if round_icon:
            canvas.ellipse(outline, fill=graphite)
        else:
            canvas.rounded_rectangle(outline, radius=factor // 5, fill=graphite)
        for path in crystal.findall("path"):
            instruction = path.attrib[android + "pathData"]
            if re.search(r"[^MLZ0-9, .-]", instruction):
                raise ValueError(f"Unsupported launcher path command: {instruction}")
            values = [float(value) for value in re.findall(r"-?\d+(?:\.\d+)?", instruction)]
            points = [((x - 54) * factor / 80 + factor / 2, (y - 54) * factor / 80 + factor / 2)
                      for x, y in zip(values[::2], values[1::2])]
            canvas.polygon(points, fill=path.attrib[android + "fillColor"])
        filename = "ic_launcher_round.png" if round_icon else "ic_launcher.png"
        image.resize((size, size), Image.Resampling.LANCZOS).save(folder / filename)
