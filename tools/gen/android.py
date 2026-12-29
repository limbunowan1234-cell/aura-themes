"""Generate the Android theme app's assets (android-theme/).

  * Eclipse: an original dark theme made for Android (2 wallpapers).
  * Launcher icon pack: transparent white line icons (Ionicons outline glyphs, MIT),
    appfilter.xml / drawable.xml in the ADW/Nova format, iconback for unthemed apps.
  * UI icons, app launcher icon, catalog.json (wallpapers + themes for the app).

No brand logos: every app maps to a generic glyph (tools/gen/android_apps.json).
Run: python3 tools/gen/android.py   (needs node_modules for the Ionicons font)
"""
import json
import os
import re
import shutil
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

sys.path.insert(0, os.path.dirname(__file__))
import core  # noqa: E402
from core import H, W, U, V, XX, YY, smoothstep  # noqa: E402
from icons import FONT, GLYPHS, GROUPS, SLOTS  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
APP = os.path.join(ROOT, "android-theme", "app", "src", "main")
RES = os.path.join(APP, "res")
ASSETS = os.path.join(APP, "assets")
INK = (242, 239, 233)

ECLIPSE = {
    "id": "eclipse",
    "name": "Eclipse",
    "tagline": "A ring of light on pure black",
    "homeWallpaper": "eclipse",
    "lockWallpaper": "eclipse-rise",
    "palette": ["#050506", "#141416", "#d9d4ca", "#f2efe9"],
    "accent": "#f2efe9",
    "mood": ["dark", "space", "minimal"],
    "androidOnly": True,
}


def res_name(slot):
    return slot.replace("-", "_")


# ---------------------------------------------------------------- wallpapers
def eclipse_image(cx, cy, r, seed, horizon=None):
    rng = np.random.default_rng(seed)
    img = np.zeros((H, W, 3), np.float32) + core.hexc("#050506")
    dx, dy = XX - cx, YY - cy
    d = np.sqrt(dx * dx + dy * dy)
    ang = np.arctan2(dy, dx)

    # Corona: tight bright rim + long soft streamers modulated by angular noise.
    n = core.noise1d(rng, (ang + np.pi) / (2 * np.pi) * 64.0, 1.0, octaves=5)
    n2 = core.noise1d(rng, (ang + np.pi) / (2 * np.pi) * 18.0, 1.0, octaves=3)
    out = np.clip(d - r, 0, None)
    rim = np.exp(-(out / (r * 0.018)) ** 1.2)
    halo = np.exp(-out / (r * (0.10 + 0.10 * n2)))
    streak = np.exp(-out / (r * (0.25 + 0.55 * n ** 3))) * (0.35 + 0.65 * n)
    outside = d > r
    corona = (rim * 1.25 + halo * 0.55 + streak * 0.45) * outside
    warm, cool = core.hexc("#fff4e2"), core.hexc("#c9ccd6")
    tint = np.clip(out / (r * 0.6), 0, 1)[..., None]
    col = warm * (1 - tint) + cool * tint
    img = img + col * corona[..., None] * 0.85

    # Diamond-ring flare on the upper right of the rim.
    fa = -0.75
    fx, fy = cx + np.cos(fa) * r * 1.01, cy + np.sin(fa) * r * 1.01
    fd = np.sqrt((XX - fx) ** 2 + (YY - fy) ** 2)
    flare = np.exp(-(fd / (r * 0.035)) ** 2) * 1.6 + np.exp(-fd / (r * 0.22)) * 0.35
    img = img + core.hexc("#fffaf0") * flare[..., None]

    # Stars, kept off the disc.
    stars = np.zeros((H, W), np.float32)
    k = 900
    sx, sy = rng.integers(0, W, k), rng.integers(0, H, k)
    sb = rng.random(k) ** 3
    stars[sy, sx] = sb
    stars = core.blur(stars, 0.8) * 6 + stars * 0.6
    img = img + stars[..., None] * 0.9 * (d > r * 1.05)[..., None]

    # The moon itself: true black with a hint of earthshine.
    moon = core.disc(cx, cy, r, soft=1.2)
    shade = 0.012 * (1 - np.clip(d / r, 0, 1))
    img = img * (1 - moon[..., None]) + (shade * moon)[..., None]

    if horizon is not None:
        # A planet's limb crossing the lower frame.
        hc_y, hr = horizon
        hd = np.sqrt((XX - W * 0.5) ** 2 + (YY - hc_y) ** 2)
        planet = np.clip((hr - hd) / 2.0 + 0.5, 0, 1)
        limb = np.exp(-np.abs(hd - hr) / 3.0) * 0.9 + np.exp(-np.clip(hr - hd, 0, None) / 60.0) * 0.08 * planet
        img = img * (1 - planet[..., None]) + core.hexc("#07070a") * planet[..., None]
        img = img + core.hexc("#e9e4da") * (limb * np.clip(1 - np.abs(U - 0.5) * 1.6, 0, 1))[..., None]

    # Darken the lower half a touch so icons and widgets stay readable.
    img = img * (1 - 0.35 * smoothstep(0.45, 1.0, V))[..., None]
    return core.finish(img, rng, grain=0.008)


def render_wallpapers():
    out = os.path.join(ASSETS, "wallpapers")
    for sub in ("full", "thumb"):
        os.makedirs(os.path.join(out, sub), exist_ok=True)
    pics = {
        "eclipse": eclipse_image(W * 0.5, H * 0.30, W * 0.26, 11),
        "eclipse-rise": eclipse_image(W * 0.5, H * 0.74, W * 0.19, 23, horizon=(H * 1.62, H * 0.80)),
    }
    for wid, im in pics.items():
        im.save(os.path.join(out, "full", wid + ".jpg"), quality=92, optimize=True, progressive=True)
        im.resize((390, 845), Image.LANCZOS).save(os.path.join(out, "thumb", wid + ".jpg"), quality=86, optimize=True)
    return [
        {"id": "eclipse", "title": "Eclipse", "category": "dark", "tags": ["space", "black", "ring"], "tone": "dark"},
        {"id": "eclipse-rise", "title": "Eclipse Rise", "category": "dark", "tags": ["space", "horizon", "black"], "tone": "dark"},
    ]


# ---------------------------------------------------------------- icons
def glyph(name, size, scale, outline=True):
    if outline and name + "-outline" in GLYPHS:
        name += "-outline"
    ch = chr(GLYPHS[name])
    ss = 4
    S = size * ss
    font = ImageFont.truetype(FONT, int(S * scale))
    m = Image.new("L", (S, S), 0)
    d = ImageDraw.Draw(m)
    box = d.textbbox((0, 0), ch, font=font)
    w, h = box[2] - box[0], box[3] - box[1]
    d.text(((S - w) / 2 - box[0], (S - h) / 2 - box[1]), ch, font=font, fill=255)
    return m.resize((size, size), Image.LANCZOS)


def line_icon(name, size=256):
    m = glyph(name, size, 0.62)
    halo = m.filter(ImageFilter.GaussianBlur(size * 0.03)).point(lambda v: int(v * 0.35))
    a = np.maximum(np.asarray(m, np.float32), np.asarray(halo, np.float32))
    rgba = np.zeros((size, size, 4), np.uint8)
    rgba[..., :3] = INK
    rgba[..., 3] = np.clip(a, 0, 255).astype(np.uint8)
    return Image.fromarray(rgba, "RGBA")


def iconback(size=256):
    ss = 4
    S = size * ss
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    pad = int(S * 0.08)
    d.ellipse([pad, pad, S - pad, S - pad], fill=(18, 18, 20, 255), outline=INK + (200,), width=int(S * 0.012))
    return im.resize((size, size), Image.LANCZOS)


def render_icon_pack():
    nodpi = os.path.join(RES, "drawable-nodpi")
    if os.path.isdir(nodpi):
        shutil.rmtree(nodpi)
    os.makedirs(nodpi)
    for slot, _, g, _ in SLOTS:
        line_icon(g).save(os.path.join(nodpi, res_name(slot) + ".png"), optimize=True)
    iconback().save(os.path.join(nodpi, "iconback.png"), optimize=True)

    # UI glyphs for the app itself (tinted at runtime).
    for name, g in [("nav_themes", "color-palette"), ("nav_wallpapers", "images"), ("nav_icons", "apps"),
                    ("nav_setup", "phone-portrait"), ("ui_back", "arrow-back"), ("ui_check", "checkmark-circle"),
                    ("ui_share", "share-social"), ("ui_warning", "alert-circle"), ("ui_launch", "open")]:
        m = glyph(g, 96, 0.8)
        rgba = Image.new("RGBA", (96, 96), (255, 255, 255, 0))
        rgba.putalpha(m)
        rgba.save(os.path.join(nodpi, name + ".png"), optimize=True)

    slots = {s for s, _, _, _ in SLOTS}
    apps = json.load(open(os.path.join(os.path.dirname(__file__), "android_apps.json")))["apps"]
    for comp, slot in apps:
        assert slot.replace("_", "-") in slots or slot in slots, (comp, slot)

    def esc(s):
        return s.replace("&", "&amp;").replace('"', "&quot;")

    af = ['<?xml version="1.0" encoding="utf-8"?>',
          "<!-- AUTO-GENERATED by tools/gen/android.py from tools/gen/android_apps.json -->",
          "<resources>",
          '    <iconback img1="iconback" />',
          '    <scale factor="0.58" />']
    for comp, slot in apps:
        af.append(f'    <item component="ComponentInfo{{{esc(comp)}}}" drawable="{res_name(slot)}" />')
    af += ["</resources>", ""]

    dr = ['<?xml version="1.0" encoding="utf-8"?>',
          "<!-- AUTO-GENERATED by tools/gen/android.py -->",
          "<resources>",
          "    <version>1</version>"]
    for gid, label in GROUPS:
        dr.append(f'    <category title="{esc(label)}" />')
        for slot, _, _, g in SLOTS:
            if g == gid:
                dr.append(f'    <item drawable="{res_name(slot)}" />')
    dr += ["</resources>", ""]

    xml_dir = os.path.join(RES, "xml")
    os.makedirs(xml_dir, exist_ok=True)
    for name, lines in (("appfilter", af), ("drawable", dr)):
        text = "\n".join(lines)
        for path in (os.path.join(xml_dir, name + ".xml"), os.path.join(ASSETS, name + ".xml")):
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                f.write(text)
    return [{"id": res_name(s), "label": l, "group": g} for s, l, _, g in SLOTS], len(apps)


# ---------------------------------------------------------------- launcher icon
def render_app_icon():
    src = Image.open(os.path.join(ROOT, "assets/brand/icon.png")).convert("RGB")
    dens = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
    for name, k in dens.items():
        d = os.path.join(RES, f"mipmap-{name}")
        os.makedirs(d, exist_ok=True)
        legacy = int(48 * k)
        sq = src.resize((legacy, legacy), Image.LANCZOS)
        sq.save(os.path.join(d, "ic_launcher.png"), optimize=True)
        mask = Image.new("L", (legacy * 4, legacy * 4), 0)
        ImageDraw.Draw(mask).ellipse([0, 0, legacy * 4 - 1, legacy * 4 - 1], fill=255)
        rnd = sq.convert("RGBA")
        rnd.putalpha(mask.resize((legacy, legacy), Image.LANCZOS))
        rnd.save(os.path.join(d, "ic_launcher_round.png"), optimize=True)
        # Adaptive foreground: 108dp canvas, artwork in the 72dp safe zone.
        full = int(108 * k)
        fg = Image.new("RGB", (full, full), (8, 8, 10))
        inner = int(72 * k)
        fg.paste(src.resize((inner, inner), Image.LANCZOS), ((full - inner) // 2, (full - inner) // 2))
        fg.save(os.path.join(d, "ic_launcher_foreground.png"), optimize=True)


# ---------------------------------------------------------------- catalog
def wallpaper_meta():
    ts = open(os.path.join(ROOT, "src/data/wallpapers.generated.ts"), encoding="utf-8").read()
    m = re.search(r"WALLPAPER_META: WallpaperMeta\[\] = (\[.*?\n\]);", ts, re.S)
    items = json.loads(m.group(1))
    keep = ("id", "title", "category", "tags", "tone")
    return [{k: it[k] for k in keep} for it in items]


def main():
    os.makedirs(ASSETS, exist_ok=True)
    eclipse_walls = render_wallpapers()
    slots, mapped = render_icon_pack()
    render_app_icon()
    themes = json.load(open(os.path.join(ROOT, "src/data/themes.json")))
    keep = ("id", "name", "tagline", "homeWallpaper", "lockWallpaper", "palette", "accent", "mood")
    catalog = {
        "themes": [ECLIPSE] + [{k: t[k] for k in keep} for t in themes],
        "wallpapers": eclipse_walls + wallpaper_meta(),
        "iconSlots": slots,
        "iconGroups": [{"id": i, "label": l} for i, l in GROUPS],
    }
    with open(os.path.join(ASSETS, "catalog.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(catalog, f, indent=1)
    print(f"themes {len(catalog['themes'])}, wallpapers {len(catalog['wallpapers'])}, icons {len(slots)}, mapped apps {mapped}")


if __name__ == "__main__":
    main()
