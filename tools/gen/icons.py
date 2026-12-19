"""Render original icon packs for each theme.

Glyphs come from Ionicons (MIT licence, bundled with @expo/vector-icons).
No third-party app logos or trademarks are used: icons are generic functions
(Phone, Mail, Camera...) that the user can assign to any app.

Every theme gets four variants of every slot:
  signature  the theme's own look (themes.json "icon")
  light      soft tinted-white tile, deep accent glyph
  dark       near-black tile, glowing accent glyph
  tinted     single-hue tile like iOS tinted icons

Outputs assets/icons/<theme>/<variant>/<slot>.jpg (256x256: Home Screen icons
display at 180px) and src/data/icons.generated.ts
"""
import colorsys
import json
import os
import shutil

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
VI = os.path.join(ROOT, "node_modules/@expo/vector-icons/build/vendor/react-native-vector-icons")
FONT = os.path.join(VI, "Fonts/Ionicons.ttf")
GLYPHS = json.load(open(os.path.join(VI, "glyphmaps/Ionicons.json")))
THEMES = json.load(open(os.path.join(ROOT, "src/data/themes.json")))
S = 256

GROUPS = [
    ("apps", "Apps"), ("essentials", "Essentials"), ("social", "Social"), ("media", "Media"), ("productivity", "Productivity"),
    ("lifestyle", "Lifestyle"), ("travel", "Travel & money"), ("utilities", "Utilities"),
]

# (slot id, label, Ionicons glyph, group)
SLOTS = [
    ("phone", "Phone", "call", "essentials"), ("messages", "Messages", "chatbubble", "essentials"),
    ("camera", "Camera", "camera", "essentials"), ("photos", "Photos", "images", "essentials"),
    ("music", "Music", "musical-notes", "essentials"), ("settings", "Settings", "settings", "essentials"),
    ("calendar", "Calendar", "calendar", "essentials"), ("mail", "Mail", "mail", "essentials"),
    ("maps", "Maps", "map", "essentials"), ("browser", "Browser", "compass", "essentials"),
    ("clock", "Clock", "time", "essentials"), ("notes", "Notes", "document-text", "essentials"),
    ("weather", "Weather", "cloud", "essentials"), ("video", "Video", "videocam", "essentials"),
    ("wallet", "Wallet", "wallet", "essentials"), ("games", "Games", "game-controller", "essentials"),

    ("contacts", "Contacts", "people", "social"), ("chat", "Chat", "chatbubbles", "social"),
    ("social", "Social", "globe", "social"), ("messenger", "Messenger", "paper-plane", "social"),
    ("profile", "Profile", "person-circle", "social"), ("mentions", "Mentions", "at", "social"),

    ("podcasts", "Podcasts", "mic", "media"), ("radio", "Radio", "radio", "media"),
    ("audio", "Audio", "headset", "media"), ("streaming", "Streaming", "play-circle", "media"),
    ("movies", "Movies", "film", "media"), ("tv", "TV", "tv", "media"),
    ("books", "Books", "book", "media"), ("news", "News", "newspaper", "media"),
    ("albums", "Albums", "albums", "media"), ("voice-memos", "Voice Memos", "recording", "media"),

    ("reminders", "Reminders", "checkbox", "productivity"), ("files", "Files", "folder", "productivity"),
    ("docs", "Docs", "reader", "productivity"), ("sheets", "Sheets", "grid", "productivity"),
    ("slides", "Slides", "easel", "productivity"), ("todo", "To-Do", "list", "productivity"),
    ("journal", "Journal", "journal", "productivity"), ("write", "Write", "create", "productivity"),
    ("work", "Work", "briefcase", "productivity"), ("learn", "Learn", "school", "productivity"),
    ("library", "Library", "library", "productivity"), ("code", "Code", "code-slash", "productivity"),
    ("scanner", "Scanner", "scan", "productivity"),

    ("health", "Health", "heart", "lifestyle"), ("fitness", "Fitness", "fitness", "lifestyle"),
    ("workout", "Workout", "barbell", "lifestyle"), ("hydrate", "Hydrate", "water", "lifestyle"),
    ("sleep", "Sleep", "moon", "lifestyle"), ("mindful", "Mindful", "leaf", "lifestyle"),
    ("food", "Food", "restaurant", "lifestyle"), ("coffee", "Coffee", "cafe", "lifestyle"),
    ("shopping", "Shopping", "cart", "lifestyle"), ("store", "Store", "bag-handle", "lifestyle"),
    ("deliveries", "Deliveries", "cube", "lifestyle"), ("pets", "Pets", "paw", "lifestyle"),
    ("gifts", "Gifts", "gift", "lifestyle"), ("sports", "Sports", "basketball", "lifestyle"),

    ("travel", "Travel", "airplane", "travel"), ("rides", "Rides", "car", "travel"),
    ("transit", "Transit", "bus", "travel"), ("trains", "Trains", "train", "travel"),
    ("hotels", "Hotels", "bed", "travel"), ("bank", "Bank", "card", "travel"),
    ("finance", "Finance", "cash", "travel"), ("stocks", "Stocks", "trending-up", "travel"),

    ("calculator", "Calculator", "calculator", "utilities"), ("translate", "Translate", "language", "utilities"),
    ("find", "Find", "locate", "utilities"), ("home", "Home", "home", "utilities"),
    ("lights", "Lights", "bulb", "utilities"), ("alarm", "Alarm", "alarm", "utilities"),
    ("timer", "Timer", "stopwatch", "utilities"), ("flashlight", "Flashlight", "flashlight", "utilities"),
    ("passwords", "Passwords", "key", "utilities"), ("security", "Security", "shield-checkmark", "utilities"),
    ("qr", "QR Code", "qr-code", "utilities"), ("cloud", "Cloud", "cloud-download", "utilities"),
]

# Real app glyphs from Simple Icons (CC0 artwork; the logos remain their owners' trademarks).
# For personal use on your own device.
BRANDS = json.load(open(os.path.join(os.path.dirname(__file__), "brands.json")))
SLOTS = [(f"app-{b['id']}", b["label"], "brand:" + b["id"], "apps") for b in BRANDS] + SLOTS
BRAND_MASKS = os.path.join(os.path.dirname(__file__), "brand-masks")

VARIANTS = [
    ("signature", "Signature"), ("light", "Light"), ("dark", "Dark"), ("tinted", "Tinted"),
]


def hx(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def mix(a, b, t):
    return tuple(int(round(x * (1 - t) + y * t)) for x, y in zip(a, b))


def with_lightness(rgb, l, s_max=None):
    h, _, s = colorsys.rgb_to_hls(*(c / 255 for c in rgb))
    if s_max is not None:
        s = min(s, s_max)
    return tuple(int(round(c * 255)) for c in colorsys.hls_to_rgb(h, l, s))


def gradient(c0, c1):
    """Diagonal tile gradient with a soft top highlight."""
    a, b = np.array(c0, np.float32), np.array(c1, np.float32)
    yy, xx = np.mgrid[0:S, 0:S].astype(np.float32)
    t = np.clip((xx * 0.35 + yy) / (S * 1.35), 0, 1)[..., None]
    hl = np.exp(-((yy / S) / 0.45) ** 2)[..., None] * 18
    return np.clip(a * (1 - t) + b * t + hl, 0, 255)


def glyph_mask(glyph_name, outline):
    if glyph_name.startswith("brand:"):
        return Image.open(os.path.join(BRAND_MASKS, glyph_name[6:] + ".png")).convert("L")
    name = glyph_name + ("-outline" if outline and (glyph_name + "-outline") in GLYPHS else "")
    ch = chr(GLYPHS[name])
    font = ImageFont.truetype(FONT, int(S * 0.5))
    mask = Image.new("L", (S, S), 0)
    d = ImageDraw.Draw(mask)
    box = d.textbbox((0, 0), ch, font=font)
    w, h = box[2] - box[0], box[3] - box[1]
    d.text(((S - w) / 2 - box[0], (S - h) / 2 - box[1]), ch, font=font, fill=255)
    return mask


def vertical_fill(top, bottom):
    t = np.linspace(0, 1, S, dtype=np.float32)[:, None, None]
    return np.array(top, np.float32) * (1 - t) + np.array(bottom, np.float32) * t


def composite(bg, fill, mask, glow=None):
    """bg/fill: float arrays SxSx3. glow: (rgb, strength) halo behind the glyph."""
    out = bg
    if glow:
        rgb, strength = glow
        halo = np.asarray(mask.filter(ImageFilter.GaussianBlur(S * 0.05)), np.float32)[..., None] / 255 * strength
        out = out * (1 - halo) + np.array(rgb, np.float32) * halo
    m = np.asarray(mask, np.float32)[..., None] / 255
    out = out * (1 - m) + fill * m
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGB")


def luxe(theme, glyph_name):
    """Galaxy-theme style tile: ink-wash ground, champagne ring, lit glyph with drop shadow, glass sheen."""
    st = theme["icon"]
    rng = np.random.default_rng(int.from_bytes(glyph_name.encode(), "little") % (2 ** 32))
    yy, xx = np.mgrid[0:S, 0:S].astype(np.float32) / S
    d = np.sqrt((xx - 0.5) ** 2 + (yy - 0.42) ** 2)
    c0, c1 = np.array(hx(st["bg"][0]), np.float32), np.array(hx(st["bg"][1]), np.float32)
    bg = c0 * (1 - np.clip(d / 0.7, 0, 1))[..., None] + c1 * np.clip(d / 0.7, 0, 1)[..., None]
    # soft ink-wash mottling
    small = rng.random((9, 9)).astype(np.float32)
    wash = np.asarray(Image.fromarray((small * 255).astype(np.uint8)).resize((S, S), Image.BICUBIC), np.float32) / 255
    bg = bg + (wash[..., None] - 0.5) * 10
    # champagne ring with a top-left light
    rd = np.sqrt((xx - 0.5) ** 2 + (yy - 0.5) ** 2)
    ring = np.exp(-((rd - 0.405) / 0.0075) ** 2)
    halo = np.exp(-((rd - 0.405) / 0.03) ** 2) * 0.18
    light = np.clip(1.15 - (xx + yy) * 0.75, 0.35, 1.0)
    if theme["id"] in ("ink-coast", "midnight-luxury"):
        gold_hi, gold_lo = np.array([243, 227, 181], np.float32), np.array([143, 118, 71], np.float32)
    else:
        acc = hx(theme["accent"])
        gold_hi = np.array(with_lightness(acc, 0.82), np.float32)
        gold_lo = np.array(with_lightness(acc, 0.4), np.float32)
    lightbg = sum(hx(st["bg"][0])) / 765 > 0.6
    gold = gold_hi * light[..., None] + gold_lo * (1 - light[..., None])
    a = np.clip(ring + halo, 0, 1)[..., None]
    out = bg * (1 - a) + gold * a
    # glyph: shadow, then a cream-to-parchment fill
    mask = glyph_mask(glyph_name, st.get("outline"))
    mask = mask.resize((int(S * 0.86), int(S * 0.86)), Image.LANCZOS)
    m = Image.new("L", (S, S), 0)
    off = (S - mask.size[0]) // 2
    m.paste(mask, (off, off))
    shadow = np.asarray(m.filter(ImageFilter.GaussianBlur(5)), np.float32) / 255
    shadow = np.roll(shadow, 5, axis=0)[..., None] * (0.28 if lightbg else 0.75)
    out = out * (1 - shadow)
    g = np.asarray(m, np.float32)[..., None] / 255
    top, bot = np.array(hx(st["glyph"]), np.float32), np.array(hx(st["glyph"]), np.float32) * 0.82
    t = yy[..., None]
    fill = top * (1 - t) + bot * t
    out = out * (1 - g) + fill * g
    # glass sheen across the upper half
    sheen = np.exp(-(((yy - 0.08) / 0.22) ** 2)) * np.clip(1 - np.abs(xx - 0.5) * 1.6, 0, 1) * (8 if lightbg else 16)
    out = out + sheen[..., None]
    out = out + rng.normal(0, 2.2, (S, S, 1)).astype(np.float32)
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGB")


def matte(theme, glyph_name):
    """Matte tile: flat colour with paper grain, a faint top-left lift, flat glyph, soft shadow. No gloss."""
    st = theme["icon"]
    rng = np.random.default_rng(int.from_bytes(glyph_name.encode(), "little") % (2 ** 32))
    yy, xx = np.mgrid[0:S, 0:S].astype(np.float32) / S
    c0, c1 = np.array(hx(st["bg"][0]), np.float32), np.array(hx(st["bg"][1]), np.float32)
    t = np.clip((xx + yy) / 2, 0, 1)[..., None]
    out = c0 * (1 - t) + c1 * t
    out = out + rng.normal(0, 3.2, (S, S, 1)).astype(np.float32)
    mask = glyph_mask(glyph_name, st.get("outline"))
    m = Image.new("L", (S, S), 0)
    g = mask.resize((int(S * 0.8), int(S * 0.8)), Image.LANCZOS)
    off = (S - g.size[0]) // 2
    m.paste(g, (off, off))
    sh = np.roll(np.asarray(m.filter(ImageFilter.GaussianBlur(7)), np.float32) / 255, 4, axis=0)[..., None] * 0.45
    out = out * (1 - sh)
    a = np.asarray(m, np.float32)[..., None] / 255
    out = out * (1 - a) + np.array(hx(st["glyph"]), np.float32) * a
    acc = np.array(hx(theme["accent"]), np.float32)
    bar = ((yy > 0.86) & (yy < 0.875) & (np.abs(xx - 0.5) < 0.06)).astype(np.float32)[..., None]
    out = out * (1 - bar) + acc * bar
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGB")


def render_icon(theme, glyph_name, variant):
    st = theme["icon"]
    accent = hx(theme["accent"])
    if variant == "signature" and st.get("style") == "matte":
        return matte(theme, glyph_name)
    if variant == "signature" and st.get("style") == "luxe":
        return luxe(theme, glyph_name)
    if variant == "signature":
        bg = gradient(hx(st["bg"][0]), hx(st["bg"][1]))
        g = hx(st["glyph"])
        return composite(bg, vertical_fill(g, g), glyph_mask(glyph_name, st.get("outline")))
    if variant == "light":
        bg = gradient(mix((255, 255, 255), accent, 0.05), mix((246, 244, 241), accent, 0.16))
        deep = with_lightness(accent, 0.34)
        return composite(bg, vertical_fill(with_lightness(accent, 0.46), deep), glyph_mask(glyph_name, True))
    if variant == "dark":
        base = hx(theme["palette"][0])
        bg = gradient(mix((26, 26, 30), base, 0.25), mix((6, 6, 8), base, 0.12))
        glow = with_lightness(accent, 0.62)
        return composite(bg, vertical_fill(with_lightness(accent, 0.78), glow), glyph_mask(glyph_name, False), (accent, 0.55))
    if variant == "tinted":
        bg = gradient(with_lightness(accent, 0.16, 0.55), with_lightness(accent, 0.06, 0.55))
        return composite(bg, vertical_fill(with_lightness(accent, 0.9, 0.7), with_lightness(accent, 0.66, 0.7)),
                         glyph_mask(glyph_name, False))
    raise ValueError(variant)


def main():
    count = 0
    for th in THEMES:
        out = os.path.join(ROOT, "assets", "icons", th["id"])
        if os.path.isdir(out):
            shutil.rmtree(out)
        for variant, _ in VARIANTS:
            os.makedirs(os.path.join(out, variant))
            for slot, _, glyph, _ in SLOTS:
                render_icon(th, glyph, variant).save(os.path.join(out, variant, slot + ".jpg"), quality=92, subsampling=0, optimize=True)
                count += 1
    slots = [{"id": s, "label": l, "group": g} for s, l, _, g in SLOTS]
    lines = ["// AUTO-GENERATED by tools/gen/icons.py — do not edit by hand.",
             "// Glyphs: Ionicons (MIT). Artwork composed for Aura Themes.",
             "export const ICON_GROUPS = " + json.dumps([{"id": i, "label": l} for i, l in GROUPS], indent=2) + " as const;",
             "",
             "export const ICON_VARIANTS = " + json.dumps([{"id": i, "label": l} for i, l in VARIANTS], indent=2) + " as const;",
             "",
             "export type IconVariant = (typeof ICON_VARIANTS)[number]['id'];",
             "",
             "export const ICON_SLOTS: { id: string; label: string; group: string }[] = " + json.dumps(slots, indent=2) + ";",
             "",
             "export const ICON_IMAGES: Record<string, Record<IconVariant, Record<string, number>>> = {"]
    for th in THEMES:
        lines.append(f"  '{th['id']}': {{")
        for variant, _ in VARIANTS:
            lines.append(f"    {variant}: {{")
            for slot, _, _, _ in SLOTS:
                lines.append(f"      '{slot}': require('../../assets/icons/{th['id']}/{variant}/{slot}.jpg'),")
            lines.append("    },")
        lines.append("  },")
    lines += ["};", ""]
    with open(os.path.join(ROOT, "src/data/icons.generated.ts"), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines))
    print("slots:", len(SLOTS), "icons:", count)


if __name__ == "__main__":
    main()
