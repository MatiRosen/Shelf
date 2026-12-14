"""Draws Shelf's launcher icons for API 24 and 25 from the adaptive icon's vectors.

From API 26 the launcher draws the adaptive icon (mipmap-anydpi-v26/ic_launcher*.xml) from
drawable/ic_launcher_background.xml and drawable/ic_launcher_foreground.xml. API 24 and 25 have no adaptive icons:
they show mipmap-<density>/ic_launcher*.webp. This script draws those WebP files from the same two vectors, so the
vectors stay the only source of the icon. Run it after changing either vector:

    python tools/launcher_icon.py           # writes the 10 WebP files
    python tools/launcher_icon.py --check   # exits with 1 if they no longer match the vectors

It needs Python 3.9 or newer and Pillow. It reads the part of the vector drawable format the icon uses: <path>
elements filled with a color, whose pathData uses the commands M, L, H, V, A and Z, absolute or relative, and whose
fillType is nonZero or evenOdd. A nonZero path is drawn as the union of its subpaths. Anything else stops it with an
error, rather than drawing a different icon.
"""
import argparse
import math
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw

ANDROID = "{http://schemas.android.com/apk/res/android}"
RES = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "res"
LAYERS = ("drawable/ic_launcher_background.xml", "drawable/ic_launcher_foreground.xml")
DENSITIES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}

VIEWPORT = 108  # an adaptive icon layer is 108 x 108 dp
VISIBLE = 72  # a launcher's mask shows the middle 72 dp of it
SUPERSAMPLE = 16  # pixels per viewport unit while drawing, before scaling down
CONTENT = 44 / 48  # a legacy icon fills 44 of its 48 dp
CORNER = 0.18  # ic_launcher's corner radius, as a share of its side
ARC_STEPS = 24  # straight segments per arc
TOLERANCE = 8  # --check: the most a channel may differ, out of 255, so that another Pillow's rounding passes

NUMBER_OR_COMMAND = re.compile(r"[MmLlHhVvAaZz]|[-+]?(?:\d+\.?\d*|\.\d+)(?:[eE][-+]?\d+)?")


def arc(x1, y1, rx, ry, rotation, large, sweep, x2, y2):
    """The points of an SVG elliptical arc from (x1, y1) to (x2, y2), without its start (SVG 1.1, appendix F.6.5)."""
    if rx == 0 or ry == 0:
        return [(x2, y2)]
    phi = math.radians(rotation)
    cos, sin = math.cos(phi), math.sin(phi)
    dx, dy = (x1 - x2) / 2, (y1 - y2) / 2
    x1p, y1p = cos * dx + sin * dy, -sin * dx + cos * dy
    rx, ry = abs(rx), abs(ry)
    scale = x1p ** 2 / rx ** 2 + y1p ** 2 / ry ** 2
    if scale > 1:
        rx, ry = rx * math.sqrt(scale), ry * math.sqrt(scale)
    numerator = rx ** 2 * ry ** 2 - rx ** 2 * y1p ** 2 - ry ** 2 * x1p ** 2
    denominator = rx ** 2 * y1p ** 2 + ry ** 2 * x1p ** 2
    factor = math.sqrt(max(0.0, numerator / denominator)) * (-1 if large == sweep else 1)
    cxp, cyp = factor * rx * y1p / ry, -factor * ry * x1p / rx
    cx, cy = cos * cxp - sin * cyp + (x1 + x2) / 2, sin * cxp + cos * cyp + (y1 + y2) / 2

    def angle(ux, uy, vx, vy):
        return math.atan2(ux * vy - uy * vx, ux * vx + uy * vy)

    start = angle(1, 0, (x1p - cxp) / rx, (y1p - cyp) / ry)
    delta = angle((x1p - cxp) / rx, (y1p - cyp) / ry, (-x1p - cxp) / rx, (-y1p - cyp) / ry)
    if not sweep and delta > 0:
        delta -= 2 * math.pi
    elif sweep and delta < 0:
        delta += 2 * math.pi
    points = []
    for step in range(1, ARC_STEPS + 1):
        t = start + delta * step / ARC_STEPS
        px, py = rx * math.cos(t), ry * math.sin(t)
        points.append((cos * px - sin * py + cx, sin * px + cos * py + cy))
    return points


def subpaths(data):
    """The closed polygons a pathData draws, in viewport units."""
    tokens = NUMBER_OR_COMMAND.findall(data)
    polygons, current = [], []
    x = y = 0.0
    start = (0.0, 0.0)
    command = None
    i = 0

    def number():
        nonlocal i
        if i >= len(tokens) or tokens[i].isalpha():
            raise ValueError(f"pathData ends a {command} command early: {data}")
        i += 1
        return float(tokens[i - 1])

    while i < len(tokens):
        if tokens[i].isalpha():
            command = tokens[i]
            i += 1
        elif command is None:
            raise ValueError(f"pathData does not start with a command: {data}")
        relative, kind = command.islower(), command.upper()
        if kind == "Z":
            if current:
                polygons.append(current)
                current = []
            x, y = start
            command = None
        elif kind == "M":
            nx, ny = number(), number()
            x, y = (x + nx, y + ny) if relative else (nx, ny)
            if current:
                polygons.append(current)
            current, start = [(x, y)], (x, y)
            command = "l" if relative else "L"  # more pairs after a move are lines
        elif kind == "L":
            nx, ny = number(), number()
            x, y = (x + nx, y + ny) if relative else (nx, ny)
            current.append((x, y))
        elif kind == "H":
            nx = number()
            x = x + nx if relative else nx
            current.append((x, y))
        elif kind == "V":
            ny = number()
            y = y + ny if relative else ny
            current.append((x, y))
        elif kind == "A":
            rx, ry, rotation, large, sweep, nx, ny = (number() for _ in range(7))
            nx, ny = (x + nx, y + ny) if relative else (nx, ny)
            current.extend(arc(x, y, rx, ry, rotation, bool(large), bool(sweep), nx, ny))
            x, y = nx, ny
        else:
            raise ValueError(f"pathData command {command} is not supported: {data}")
    if current:
        polygons.append(current)
    return polygons


def rgba(value):
    digits = value.lstrip("#")
    if len(digits) == 6:
        digits = "FF" + digits
    if len(digits) != 8:
        raise ValueError(f"color {value} is not #RRGGBB or #AARRGGBB")
    alpha, red, green, blue = (int(digits[k:k + 2], 16) for k in range(0, 8, 2))
    return red, green, blue, alpha


def draw_layer(canvas, path):
    root = ET.parse(path).getroot()
    if root.tag != "vector":
        raise ValueError(f"{path.name}: the root is <{root.tag}>, not <vector>")
    viewport = (float(root.get(ANDROID + "viewportWidth")), float(root.get(ANDROID + "viewportHeight")))
    if viewport != (VIEWPORT, VIEWPORT):
        raise ValueError(f"{path.name}: the viewport is {viewport}, not {VIEWPORT} x {VIEWPORT}")
    for element in root:
        if element.tag != "path":
            raise ValueError(f"{path.name}: <{element.tag}> is not supported")
        if element.get(ANDROID + "strokeColor"):
            raise ValueError(f"{path.name}: strokes are not supported")
        fill_type = element.get(ANDROID + "fillType", "nonZero")
        if fill_type not in ("nonZero", "evenOdd"):
            raise ValueError(f"{path.name}: fillType {fill_type} is not supported")
        color = rgba(element.get(ANDROID + "fillColor"))
        shape = Image.new("L", canvas.size, 0)
        for polygon in subpaths(element.get(ANDROID + "pathData")):
            piece = Image.new("L", canvas.size, 0)
            ImageDraw.Draw(piece).polygon([(px * SUPERSAMPLE, py * SUPERSAMPLE) for px, py in polygon], fill=255)
            # Even-odd: a subpath inside another cuts a hole. Non-zero: drawn as the union.
            shape = ImageChops.difference(shape, piece) if fill_type == "evenOdd" else ImageChops.lighter(shape, piece)
        paint = Image.new("RGBA", canvas.size, color)
        paint.putalpha(ImageChops.multiply(shape, Image.new("L", canvas.size, color[3])))
        canvas.alpha_composite(paint)


def artwork():
    """The adaptive icon as a launcher's mask shows it: the middle 72 dp of both layers."""
    side = VIEWPORT * SUPERSAMPLE
    canvas = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    for layer in LAYERS:
        draw_layer(canvas, RES / layer)
    margin = (VIEWPORT - VISIBLE) // 2 * SUPERSAMPLE
    return canvas.crop((margin, margin, side - margin, side - margin))


def legacy_icon(art, size, round_):
    box = round(size * CONTENT)
    large = box * 8
    content = art.resize((large, large), Image.LANCZOS)
    mask = Image.new("L", (large, large), 0)
    if round_:
        ImageDraw.Draw(mask).ellipse((0, 0, large - 1, large - 1), fill=255)
    else:
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, large - 1, large - 1), radius=round(large * CORNER), fill=255)
    content.putalpha(ImageChops.multiply(content.getchannel("A"), mask))
    icon = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    offset = (size - box) // 2
    icon.alpha_composite(content.resize((box, box), Image.LANCZOS), (offset, offset))
    return icon


def differs(expected, actual):
    """Whether two icons look different: compares the alpha and the colors over gray, not the colors under alpha 0."""
    if expected.size != actual.size:
        return True
    gray = Image.new("RGBA", expected.size, (128, 128, 128, 255))
    colors = ImageChops.difference(
        Image.alpha_composite(gray, expected).convert("RGB"), Image.alpha_composite(gray, actual).convert("RGB")
    )
    alpha = ImageChops.difference(expected.getchannel("A"), actual.getchannel("A"))
    return max(high for _, high in colors.getextrema()) > TOLERANCE or alpha.getextrema()[1] > TOLERANCE


def main(argv=None):
    parser = argparse.ArgumentParser(description="Draws the launcher icons for API 24 and 25 from the vectors.")
    parser.add_argument("--check", action="store_true", help="only check that the WebP files match the vectors")
    args = parser.parse_args(argv)
    art = artwork()
    stale = []
    for density, size in DENSITIES.items():
        for name, round_ in (("ic_launcher", False), ("ic_launcher_round", True)):
            icon = legacy_icon(art, size, round_)
            target = RES / f"mipmap-{density}" / f"{name}.webp"
            if not args.check:
                icon.save(target, "WEBP", lossless=True)
            elif not target.exists() or differs(icon, Image.open(target).convert("RGBA")):
                stale.append(target.relative_to(RES.parent.parent.parent.parent))
    if stale:
        print("These launcher icons no longer match the vectors:", *stale, sep="\n  ")
        print("Draw them again with: python tools/launcher_icon.py")
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
