#!/usr/bin/env python3
"""Ralysnd brand assets: a geometric "R" monogram with an indigo-violet → cyan gradient on a
deep navy rounded square. Draws every launcher, adaptive, monochrome, splash, status-bar,
Windows and Linux icon from one master geometry. Run from the repository root:

    python3 scripts/make_brand_assets.py

Needs Pillow (``pip install pillow``). The SVG sources in images/icon/ mirror the geometry.
"""
from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent

# Brand colours (keep in sync with lib/models/theme_color.dart → ThemeColor.aurora).
VIOLET = (108, 92, 231)  # #6C5CE7
CYAN = (0, 209, 255)  # #00D1FF
NAVY_TOP = (19, 24, 48)  # #131830
NAVY_BOTTOM = (7, 9, 18)  # #070912
SPLASH_BG = "#0A0D1A"

MASTER = 1024
SS = 4  # supersampling factor for crisp edges

# Mark scales per surface (fraction of the canvas the 1024 master mark occupies).
LEGACY_MARK_SCALE = 0.84
ROUND_MARK_SCALE = 0.74
ADAPTIVE_MARK_SCALE = 0.60  # stays inside the 66dp safe circle of a 108dp layer
MONOCHROME_MARK_SCALE = 0.60
SPLASH_MARK_SCALE = 0.56


# --- Geometry (1024 design units) ---------------------------------------------------------
# A stem, a bowl made of a rectangle + a half circle with a matching counter cut out, and a
# diagonal leg. Everything is straight lines and circles so it reads as a clean monogram.
STEM = (292, 236, 412, 788)
BOWL_RECT = (292, 236, 548, 556)
BOWL_CENTER = (548, 396)
BOWL_R = 160
COUNTER_RECT = (412, 340, 548, 452)
COUNTER_R = 56
LEG = [(468, 520), (604, 520), (772, 788), (636, 788)]
SPARK_CENTER = (744, 268)
SPARK_R = 34


def r_mask(size: int, with_spark: bool = True) -> Image.Image:
    """Alpha mask of the R monogram at ``size`` px (antialiased)."""
    big = size * SS
    k = big / MASTER
    m = Image.new("L", (big, big), 0)
    d = ImageDraw.Draw(m)

    def box(b):
        return [b[0] * k, b[1] * k, b[2] * k, b[3] * k]

    d.rounded_rectangle(box(STEM), radius=18 * k, fill=255)
    d.rounded_rectangle(box(BOWL_RECT), radius=18 * k, fill=255)
    cx, cy = BOWL_CENTER
    d.ellipse([(cx - BOWL_R) * k, (cy - BOWL_R) * k, (cx + BOWL_R) * k, (cy + BOWL_R) * k], fill=255)
    # Counter
    d.rectangle(box(COUNTER_RECT), fill=0)
    d.ellipse(
        [(cx - COUNTER_R) * k, (cy - COUNTER_R) * k, (cx + COUNTER_R) * k, (cy + COUNTER_R) * k],
        fill=0,
    )
    d.polygon([(x * k, y * k) for x, y in LEG], fill=255)
    if with_spark:
        sx, sy = SPARK_CENTER
        d.ellipse([(sx - SPARK_R) * k, (sy - SPARK_R) * k, (sx + SPARK_R) * k, (sy + SPARK_R) * k], fill=255)
    return m.resize((size, size), Image.LANCZOS)


def diagonal_gradient(size: int, a, b, box=None) -> Image.Image:
    """Top-left (``a``) → bottom-right (``b``) linear gradient, spanning ``box`` (fractions of
    the canvas; the whole canvas by default) and clamped outside it."""
    x0, y0, x1, y1 = box or (0.0, 0.0, 1.0, 1.0)
    w = max(1, int((x1 - x0) * size))
    h = max(1, int((y1 - y0) * size))
    down = Image.linear_gradient("L").resize((w, h))  # dark top → light bottom
    right = Image.linear_gradient("L").transpose(Image.ROTATE_90).resize((w, h))  # left → right
    t_box = ImageChops.add(down.point(lambda v: v // 2), right.point(lambda v: v // 2))
    t = Image.new("L", (size, size), 128)
    t.paste(t_box.resize((w, h)), (int(x0 * size), int(y0 * size)))
    ca = Image.new("RGBA", (size, size), a + (255,))
    cb = Image.new("RGBA", (size, size), b + (255,))
    return Image.composite(cb, ca, t)


# The monogram's bounding box as canvas fractions, so the gradient runs corner to corner.
MARK_BOX = (STEM[0] / MASTER, STEM[1] / MASTER, LEG[2][0] / MASTER, LEG[2][1] / MASTER)


def vertical_gradient(size: int, top, bottom) -> Image.Image:
    g = Image.linear_gradient("L").resize((size, size))
    return Image.composite(
        Image.new("RGBA", (size, size), bottom + (255,)),
        Image.new("RGBA", (size, size), top + (255,)),
        g,
    )


def mark_image(size: int) -> Image.Image:
    """The gradient R with a soft glow, on transparent."""
    mask = r_mask(size)
    fill = diagonal_gradient(size, VIOLET, CYAN, MARK_BOX)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    glow_fill = diagonal_gradient(size, VIOLET, CYAN, MARK_BOX)
    glow.paste(glow_fill, (0, 0), mask.point(lambda v: v * 0.55))
    glow = glow.filter(ImageFilter.GaussianBlur(max(1, size * 0.03)))
    out.alpha_composite(glow)
    mark = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    mark.paste(fill, (0, 0), mask)
    out.alpha_composite(mark)
    return out


def background(size: int, shape: str = "square") -> Image.Image:
    """Deep navy field with a faint violet aurora in the upper left."""
    bg = vertical_gradient(size, NAVY_TOP, NAVY_BOTTOM)
    halo = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    hd = ImageDraw.Draw(halo)
    hd.ellipse([-size * 0.25, -size * 0.35, size * 0.85, size * 0.6], fill=VIOLET + (70,))
    hd.ellipse([size * 0.45, size * 0.55, size * 1.3, size * 1.3], fill=CYAN + (34,))
    halo = halo.filter(ImageFilter.GaussianBlur(size * 0.18))
    bg.alpha_composite(halo)
    if shape == "square":
        return bg
    big = size * SS
    m = Image.new("L", (big, big), 0)
    d = ImageDraw.Draw(m)
    if shape == "round":
        d.ellipse([0, 0, big - 1, big - 1], fill=255)
    else:  # rounded square
        d.rounded_rectangle([0, 0, big - 1, big - 1], radius=big * 0.225, fill=255)
    m = m.resize((size, size), Image.LANCZOS)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(bg, (0, 0), m)
    # Hairline inner highlight on the top edge for depth.
    return out


def centered(canvas: Image.Image, mark: Image.Image) -> Image.Image:
    x = (canvas.width - mark.width) // 2
    y = (canvas.height - mark.height) // 2
    canvas.alpha_composite(mark, (x, y))
    return canvas


def legacy_icon(size: int, round_icon: bool = False) -> Image.Image:
    canvas = background(size, "round" if round_icon else "rounded")
    scale = ROUND_MARK_SCALE if round_icon else LEGACY_MARK_SCALE
    return centered(canvas, mark_image(max(1, int(size * scale))))


def adaptive_foreground(size: int) -> Image.Image:
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    return centered(canvas, mark_image(max(1, int(size * ADAPTIVE_MARK_SCALE))))


def monochrome_icon(size: int) -> Image.Image:
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ms = max(1, int(size * MONOCHROME_MARK_SCALE))
    mark = Image.new("RGBA", (ms, ms), (255, 255, 255, 0))
    mark.putalpha(r_mask(ms))
    return centered(canvas, mark)


def splash_icon(size: int) -> Image.Image:
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    return centered(canvas, mark_image(max(1, int(size * SPLASH_MARK_SCALE))))


def notification_icon(size: int) -> Image.Image:
    """Status-bar icons are alpha-only: a white R on transparent, edge to edge."""
    inner = max(1, int(size * 0.92))
    canvas = Image.new("RGBA", (size, size), (255, 255, 255, 0))
    mark = Image.new("RGBA", (inner, inner), (255, 255, 255, 0))
    mark.putalpha(r_mask(inner, with_spark=False))
    return centered(canvas, mark)


def save(image: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path, optimize=True)
    print(f"  {path.relative_to(ROOT)}  {image.size[0]}x{image.size[1]}")


def write_svgs() -> None:
    """Vector sources mirroring the raster geometry."""
    cx, cy = BOWL_CENTER
    r_path = (
        f"M{STEM[0]} {STEM[1]}H{cx}A{BOWL_R} {BOWL_R} 0 0 1 {cx} {cy + BOWL_R}"
        f"H{STEM[2]}V{STEM[3]}H{STEM[0]}Z"
        f"M{COUNTER_RECT[0]} {COUNTER_RECT[1]}V{COUNTER_RECT[3]}H{cx}"
        f"A{COUNTER_R} {COUNTER_R} 0 0 0 {cx} {COUNTER_RECT[1]}Z"
    )
    leg = "M" + "L".join(f"{x} {y}" for x, y in LEG) + "Z"
    spark = f'<circle cx="{SPARK_CENTER[0]}" cy="{SPARK_CENTER[1]}" r="{SPARK_R}"/>'
    grad = (
        '<linearGradient id="g" x1="0" y1="0" x2="1" y2="1">'
        '<stop offset="0" stop-color="#6C5CE7"/><stop offset="1" stop-color="#00D1FF"/>'
        "</linearGradient>"
    )
    fg = (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024">'
        f"<defs>{grad}</defs><g fill=\"url(#g)\" fill-rule=\"evenodd\">"
        f'<path d="{r_path}"/><path d="{leg}"/>{spark}</g></svg>\n'
    )
    mono = fg.replace('fill="url(#g)"', 'fill="#FFFFFF"').replace(f"<defs>{grad}</defs>", "")
    bg = (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024">'
        '<defs><linearGradient id="b" x1="0" y1="0" x2="0" y2="1">'
        '<stop offset="0" stop-color="#131830"/><stop offset="1" stop-color="#070912"/>'
        '</linearGradient></defs><rect width="1024" height="1024" fill="url(#b)"/></svg>\n'
    )
    icon_dir = ROOT / "images" / "icon"
    icon_dir.mkdir(parents=True, exist_ok=True)
    (icon_dir / "adaptive_fg.svg").write_text(fg)
    (icon_dir / "monochrome.svg").write_text(mono)
    (icon_dir / "adaptive_bg.svg").write_text(bg)
    print("  images/icon/*.svg")


def main() -> None:
    res = ROOT / "android" / "app" / "src" / "main" / "res"
    densities = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}

    print("Launcher icons (adaptive layers included)")
    for density, scale in densities.items():
        folder = res / f"mipmap-{density}"
        save(legacy_icon(int(48 * scale)), folder / "ic_launcher.png")
        save(legacy_icon(int(48 * scale), round_icon=True), folder / "ic_launcher_round.png")
        save(adaptive_foreground(int(108 * scale)), folder / "ic_launcher_foreground.png")
        save(background(int(108 * scale)), folder / "ic_launcher_background.png")
        save(monochrome_icon(int(108 * scale)), folder / "ic_launcher_monochrome.png")
        save(splash_icon(int(288 * scale)), res / f"drawable-{density}" / "splash_icon.png")
        save(notification_icon(int(24 * scale)), res / f"drawable-{density}" / "ic_stat_vpn.png")

    print("In-app title icon")
    for folder, size in (("", 24), ("1.5x", 36), ("2.0x", 48), ("3.0x", 72), ("4.0x", 96)):
        save(notification_icon(size), ROOT / "assets" / "icons" / folder / "ic_stat_vpn.png")

    print("Desktop icons")
    ico_master = legacy_icon(256)
    ico_path = ROOT / "windows" / "runner" / "resources" / "app_icon.ico"
    ico_master.save(ico_path, sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)])
    print(f"  {ico_path.relative_to(ROOT)}")
    save(legacy_icon(256), ROOT / "linux" / "ralysnd.png")

    print("Brand sources")
    save(legacy_icon(1024), ROOT / "images" / "icon" / "preview.png")
    write_svgs()


if __name__ == "__main__":
    main()
