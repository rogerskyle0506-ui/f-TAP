#!/usr/bin/env python3
"""
The F-Tap Asset Pipeline — Generates Android drawables & GitHub Pages web assets
Procedurally generates:
- Charred oak, worn leather panels, 3D brass buttons (normal/pressed),
  brass toggles, crumpled complaint paper, The 'F' Tap fallback icon, The Cover badge,
  and auto-cropped circular mini-avatars for all 6 bartender mascots.
- Monochrome Quick Settings Tile icon (ic_qs_last_call.png),
  monochrome status-bar notification icon (ic_stat_ftap.png),
  VIP Velvet Rope badge (badge_vip_rope.png), and Safe Word shield (badge_safe_word.png).
- Brass Last Call Alarm Bell (badge_alarm_bell.png),
  Sobriety Padlock medallion (badge_sobriety_lock.png),
  Vintage Barstool Microphone (badge_barstool_mic.png),
  Crimson Shame Mode Wax Seal (badge_shame_stamp.png),
  and 3D Record Hardware Buttons (btn_record_idle.png & btn_record_live.png).

Custom Master PNGs in shared/assets/art/ automatically override fallbacks.
"""

import math
import random
import shutil
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw, ImageStat, ImageFilter, ImageOps

REPO_ROOT = Path(__file__).resolve().parents[2]
SHARED_ART = REPO_ROOT / "shared" / "assets" / "art"
SHARED_PLACEHOLDERS = REPO_ROOT / "shared" / "assets" / "art_placeholders"
SHARED_DIALECTS = REPO_ROOT / "shared" / "assets" / "dialects"
SHARED_PROMPTS = REPO_ROOT / "shared" / "assets" / "character_prompts"

ANDROID_RES = REPO_ROOT / "android" / "app" / "src" / "main" / "res"
ANDROID_DRAWABLE = ANDROID_RES / "drawable-nodpi"
ANDROID_ASSETS = REPO_ROOT / "android" / "app" / "src" / "main" / "assets"

MIPMAP_SIZES = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}

# Palette: Charred Oak, Worn Leather, Tarnished Brass, Whiskey Amber, Velvet Crimson
C_OAK_DARK = (18, 12, 8)
C_OAK_MID = (36, 22, 14)
C_LEATHER_DARK = (28, 17, 13)
C_BRASS_LIGHT = (232, 198, 122)
C_BRASS_MID = (186, 142, 68)
C_BRASS_DARK = (98, 70, 28)
C_AMBER_GLOW = (218, 124, 34)
C_AMBER_DEEP = (146, 62, 14)
C_CRIMSON = (164, 32, 40)
C_CRIMSON_BRIGHT = (224, 58, 66)
C_PARCHMENT = (224, 206, 174)


def ensure_dirs():
    SHARED_PLACEHOLDERS.mkdir(parents=True, exist_ok=True)
    ANDROID_DRAWABLE.mkdir(parents=True, exist_ok=True)
    for folder in MIPMAP_SIZES:
        (ANDROID_RES / folder).mkdir(parents=True, exist_ok=True)
    (ANDROID_ASSETS / "dialects").mkdir(parents=True, exist_ok=True)
    (ANDROID_ASSETS / "character_prompts").mkdir(parents=True, exist_ok=True)


def make_charred_oak(width: int, height: int, seed: int = 42) -> Image.Image:
    rng = random.Random(seed)
    img = Image.new("RGB", (width, height), C_OAK_DARK)
    draw = ImageDraw.Draw(img)

    for y in range(height):
        wave = math.sin(y * 0.045) * 6 + math.sin(y * 0.17) * 2.5
        grain = int(wave + rng.randint(-4, 4))
        r = max(8, min(60, C_OAK_MID[0] - 12 + grain))
        g = max(5, min(40, C_OAK_MID[1] - 8 + int(grain * 0.65)))
        b = max(3, min(28, C_OAK_MID[2] - 5 + int(grain * 0.45)))
        draw.line([(0, y), (width, y)], fill=(r, g, b))

    for _ in range(max(12, height // 18)):
        y0 = rng.randint(0, height - 1)
        x0 = rng.randint(0, width // 2)
        x1 = min(width, x0 + rng.randint(width // 4, width))
        col = (rng.randint(10, 22), rng.randint(6, 14), rng.randint(4, 9))
        draw.line([(x0, y0), (x1, y0 + rng.randint(-2, 2))], fill=col, width=rng.randint(1, 3))

    plank_h = max(80, height // 5)
    for py in range(plank_h, height, plank_h):
        draw.line([(0, py), (width, py)], fill=(8, 5, 3), width=3)
        draw.line([(0, py + 2), (width, py + 2)], fill=(52, 34, 22), width=1)

    return img.filter(ImageFilter.GaussianBlur(radius=0.6))


def make_worn_leather(width: int = 640, height: int = 340, seed: int = 99) -> Image.Image:
    rng = random.Random(seed)
    img = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    base = Image.new("RGB", (width, height), C_LEATHER_DARK)
    draw = ImageDraw.Draw(base)

    cx, cy = width / 2, height / 2
    max_d = math.hypot(cx, cy)
    for y in range(0, height, 2):
        for x in range(0, width, 4):
            d = math.hypot(x - cx, y - cy) / max_d
            lift = int((1.0 - d) * 20) + rng.randint(-3, 3)
            r = max(14, min(72, C_LEATHER_DARK[0] + lift))
            g = max(8, min(48, C_LEATHER_DARK[1] + int(lift * 0.65)))
            b = max(6, min(36, C_LEATHER_DARK[2] + int(lift * 0.5)))
            draw.rectangle([x, y, x + 3, y + 1], fill=(r, g, b))

    base = base.filter(ImageFilter.GaussianBlur(radius=1.0)).convert("RGBA")

    mask = Image.new("L", (width, height), 0)
    ImageDraw.Draw(mask).rounded_rectangle([4, 4, width - 5, height - 5], radius=28, fill=255)
    img.paste(base, (0, 0), mask)

    d = ImageDraw.Draw(img, "RGBA")
    d.rounded_rectangle([4, 4, width - 5, height - 5], radius=28, outline=C_BRASS_DARK + (235,), width=3)
    d.rounded_rectangle([7, 7, width - 8, height - 8], radius=25, outline=C_BRASS_MID + (140,), width=1)

    inset, dash, gap = 16, 10, 7
    stitch_col = (165, 122, 64, 190)
    for x in range(inset + 18, width - inset - 18, dash + gap):
        d.line([(x, inset), (min(x + dash, width - inset - 18), inset)], fill=stitch_col, width=2)
        d.line([(x, height - inset), (min(x + dash, width - inset - 18), height - inset)], fill=stitch_col, width=2)
    for y in range(inset + 18, height - inset - 18, dash + gap):
        d.line([(inset, y), (inset, min(y + dash, height - inset - 18))], fill=stitch_col, width=2)
        d.line([(width - inset, y), (width - inset, min(y + dash, height - inset - 18))], fill=stitch_col, width=2)

    for rx, ry in [(24, 24), (width - 24, 24), (24, height - 24), (width - 24, height - 24)]:
        d.ellipse([rx - 6, ry - 6, rx + 6, ry + 6], fill=C_BRASS_DARK + (255,), outline=(20, 12, 8, 255))
        d.ellipse([rx - 4, ry - 4, rx + 3, ry + 3], fill=C_BRASS_LIGHT + (245,))

    return img


def make_brass_button(width: int = 560, height: int = 128, pressed: bool = False) -> Image.Image:
    img = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    grad = Image.new("RGB", (width, height), C_BRASS_MID)
    gd = ImageDraw.Draw(grad, "RGBA")

    top_col = (118, 84, 34) if pressed else C_BRASS_LIGHT
    mid_col = (146, 106, 44) if pressed else C_BRASS_MID
    bot_col = (172, 132, 62) if pressed else C_BRASS_DARK

    for y in range(height):
        t = y / max(1, height - 1)
        if t < 0.45:
            u = t / 0.45
            col = tuple(int(top_col[i] * (1 - u) + mid_col[i] * u) for i in range(3))
        else:
            u = (t - 0.45) / 0.55
            col = tuple(int(mid_col[i] * (1 - u) + bot_col[i] * u) for i in range(3))
        gd.line([(0, y), (width, y)], fill=col + (255,))

    rng = random.Random(7 if not pressed else 13)
    for _ in range(160):
        y = rng.randint(6, height - 7)
        alpha = rng.randint(10, 26)
        tint = (255, 240, 200, alpha) if rng.random() > 0.5 else (30, 18, 6, alpha)
        gd.line([(12, y), (width - 12, y)], fill=tint, width=1)

    if not pressed:
        gd.rectangle([16, 10, width - 16, 22], fill=(255, 244, 210, 55))

    mask = Image.new("L", (width, height), 0)
    pad = 6 if pressed else 4
    ImageDraw.Draw(mask).rounded_rectangle([pad, pad, width - pad, height - pad], radius=24, fill=255)
    img.paste(grad.convert("RGBA"), (0, 0), mask)

    d = ImageDraw.Draw(img, "RGBA")
    d.rounded_rectangle([pad, pad, width - pad, height - pad], radius=24, outline=(36, 22, 10, 255), width=3)
    inner_top = (68, 44, 16, 210) if pressed else (255, 238, 190, 210)
    d.rounded_rectangle([pad + 3, pad + 3, width - pad - 3, height - pad - 3], radius=21, outline=inner_top, width=2)
    return img


def make_toggle_assets():
    for is_on, fname in [(True, "toggle_track_on.png"), (False, "toggle_track_off.png")]:
        w, h = 180, 92
        img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        d = ImageDraw.Draw(img, "RGBA")
        fill = (166, 86, 20, 255) if is_on else (34, 22, 16, 255)
        rim = C_BRASS_LIGHT + (255,) if is_on else C_BRASS_DARK + (255,)
        d.rounded_rectangle([4, 4, w - 5, h - 5], radius=h // 2, fill=fill, outline=rim, width=4)
        if is_on:
            d.rounded_rectangle([12, 12, w - 13, h - 13], radius=(h - 16) // 2, outline=(255, 198, 102, 160), width=2)
        img.save(ANDROID_DRAWABLE / fname)

    k = 80
    knob = Image.new("RGBA", (k, k), (0, 0, 0, 0))
    kd = ImageDraw.Draw(knob, "RGBA")
    kd.ellipse([4, 4, k - 5, k - 5], fill=C_BRASS_MID + (255,), outline=C_BRASS_DARK + (255,), width=4)
    kd.ellipse([12, 10, k - 14, k - 16], fill=C_BRASS_LIGHT + (210,))
    kd.ellipse([22, 22, k - 22, k - 22], fill=C_BRASS_MID + (255,), outline=C_BRASS_DARK + (190,), width=2)
    knob.save(ANDROID_DRAWABLE / "toggle_knob_brass.png")


def make_crumpled_paper(width: int = 560, height: int = 360) -> Image.Image:
    rng = random.Random(303)
    img = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    paper = Image.new("RGB", (width, height), C_PARCHMENT)
    pd = ImageDraw.Draw(paper, "RGBA")

    for _ in range(16):
        x0, y0 = rng.randint(0, width), rng.randint(0, height)
        x1, y1 = rng.randint(0, width), rng.randint(0, height)
        pd.line([(x0, y0), (x1, y1)], fill=(158, 134, 102, 55), width=rng.randint(2, 4))
        pd.line([(x0 + 2, y0 + 2), (x1 + 2, y1 + 2)], fill=(248, 238, 218, 45), width=2)

    for y in range(64, height - 30, 34):
        pd.line([(28, y), (width - 28, y)], fill=(138, 118, 92, 75), width=1)

    paper = paper.filter(ImageFilter.GaussianBlur(radius=0.5)).convert("RGBA")
    mask = Image.new("L", (width, height), 0)
    ImageDraw.Draw(mask).rounded_rectangle([6, 6, width - 7, height - 7], radius=12, fill=255)
    img.paste(paper, (0, 0), mask)
    ImageDraw.Draw(img, "RGBA").rounded_rectangle([6, 6, width - 7, height - 7], radius=12, outline=(128, 102, 72, 235), width=3)
    return img


def make_the_cover_badge(size: int = 512) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx, cy = size // 2, size // 2

    pad = int(size * 0.06)
    d.ellipse([pad, pad, size - pad, size - pad], fill=(24, 15, 10, 245), outline=C_BRASS_MID + (255,), width=int(size * 0.032))
    d.ellipse([pad + 14, pad + 14, size - pad - 14, size - pad - 14], outline=C_BRASS_LIGHT + (160,), width=3)

    top_w, bot_w = int(size * 0.36), int(size * 0.28)
    g_top, g_bot = int(size * 0.44), int(size * 0.79)
    glass_pts = [
        (cx - top_w // 2, g_top),
        (cx + top_w // 2, g_top),
        (cx + bot_w // 2, g_bot),
        (cx - bot_w // 2, g_bot),
    ]
    liq_top = int(g_top + (g_bot - g_top) * 0.42)
    liq_w_top = int(top_w - (top_w - bot_w) * 0.42) - 18
    liq_w_bot = bot_w - 22
    liq_pts = [
        (cx - liq_w_top // 2, liq_top),
        (cx + liq_w_top // 2, liq_top),
        (cx + liq_w_bot // 2, g_bot - 14),
        (cx - liq_w_bot // 2, g_bot - 14),
    ]
    d.polygon(liq_pts, fill=C_AMBER_GLOW + (235,))
    d.line([(cx - liq_w_top // 2, liq_top), (cx + liq_w_top // 2, liq_top)], fill=(252, 206, 120, 255), width=5)
    d.polygon(glass_pts, outline=C_BRASS_LIGHT + (255,), width=int(size * 0.028))

    palm_y = g_top - int(size * 0.075)
    palm_h = int(size * 0.085)
    d.rounded_rectangle(
        [cx - int(size * 0.27), palm_y, cx + int(size * 0.25), palm_y + palm_h],
        radius=int(palm_h * 0.48),
        fill=C_BRASS_LIGHT + (255,),
        outline=C_BRASS_DARK + (255,),
        width=5,
    )
    d.rounded_rectangle(
        [cx - int(size * 0.34), palm_y + 4, cx - int(size * 0.16), palm_y + palm_h - 4],
        radius=12,
        fill=C_BRASS_MID + (255,),
        outline=C_BRASS_DARK + (255,),
        width=4,
    )
    d.rounded_rectangle(
        [cx + int(size * 0.18), palm_y + 6, cx + int(size * 0.29), g_top + int(size * 0.09)],
        radius=16,
        fill=C_BRASS_LIGHT + (255,),
        outline=C_BRASS_DARK + (255,),
        width=4,
    )
    return img


def make_qs_monochrome_cover(size: int = 96) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    W = (255, 255, 255, 255)
    d.rounded_rectangle([16, 22, 74, 34], radius=6, fill=W)
    d.rounded_rectangle([64, 24, 78, 42], radius=6, fill=W)
    pts = [(26, 40), (70, 40), (63, 82), (33, 82)]
    d.polygon(pts, outline=W, width=6)
    d.polygon([(34, 60), (62, 60), (59, 76), (37, 76)], fill=W)
    return img


def make_stat_monochrome_ftap(size: int = 96) -> Image.Image:
    """Crisp 4x-supersampled monochrome silhouette for Android status bar & brass-tinted small icon."""
    s = size * 4
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    W = (255, 255, 255, 255)
    # Clean bold lowercase 'f' tap silhouette with generous safe margin
    d.rounded_rectangle([112, 104, 164, 326], radius=22, fill=W)
    d.arc([112, 56, 260, 196], start=180, end=338, fill=W, width=50)
    d.rounded_rectangle([72, 162, 276, 208], radius=22, fill=W)
    # Angled tap handle + knob
    d.line([(238, 174), (274, 78)], fill=W, width=30)
    d.ellipse([246, 46, 304, 104], fill=W)
    # Pour stream + clean pint glass silhouette
    d.rounded_rectangle([248, 208, 272, 248], radius=8, fill=W)
    d.polygon([(214, 246), (308, 246), (294, 326), (228, 326)], fill=W)
    return img.resize((size, size), Image.Resampling.LANCZOS)


def make_color_notification_logo(icon_img: Image.Image, size: int = 192) -> Image.Image:
    """Forges a crisp circular full-color f-TAP logo medallion with brass bezel for Android notification largeIcon."""
    base = ImageOps.fit(icon_img.convert("RGBA"), (size, size), Image.Resampling.LANCZOS)
    mask = Image.new("L", (size, size), 0)
    md = ImageDraw.Draw(mask)
    md.ellipse([4, 4, size - 5, size - 5], fill=255)

    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(base, (0, 0), mask)

    d = ImageDraw.Draw(out, "RGBA")
    d.ellipse([3, 3, size - 4, size - 4], outline=C_BRASS_LIGHT + (255,), width=6)
    d.ellipse([8, 8, size - 9, size - 9], outline=C_BRASS_DARK + (220,), width=2)
    return out


def make_vip_rope_badge(size: int = 192) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    d.ellipse([8, 8, size - 9, size - 9], fill=(38, 12, 16, 245), outline=C_BRASS_LIGHT + (255,), width=7)
    for px in (46, size - 46):
        d.rectangle([px - 6, 62, px + 6, 138], fill=C_BRASS_MID + (255,), outline=C_BRASS_DARK + (255,), width=2)
        d.ellipse([px - 11, 48, px + 11, 70], fill=C_BRASS_LIGHT + (255,), outline=C_BRASS_DARK + (255,), width=2)
        d.rounded_rectangle([px - 16, 134, px + 16, 146], radius=4, fill=C_BRASS_LIGHT + (255,))
    d.arc([44, 52, size - 44, 128], start=15, end=165, fill=C_CRIMSON + (255,), width=14)
    d.arc([44, 52, size - 44, 128], start=20, end=160, fill=(220, 72, 82, 180), width=4)
    return img


def make_safe_word_badge(size: int = 192) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx = size // 2
    shield = [(cx, 18), (size - 28, 42), (size - 34, 108), (cx, size - 18), (34, 108), (28, 42)]
    d.polygon(shield, fill=(44, 22, 10, 245), outline=C_BRASS_LIGHT + (255,), width=7)
    bolt = [(cx + 8, 46), (cx - 24, 102), (cx - 2, 102), (cx - 12, 148), (cx + 26, 88), (cx + 2, 88)]
    d.polygon(bolt, fill=C_AMBER_GLOW + (255,), outline=C_BRASS_LIGHT + (255,), width=3)
    return img


# --- Tavern UI icons ---

def make_alarm_bell_badge(size: int = 192) -> Image.Image:
    """Brass tavern Last Call bell medallion."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx = size // 2
    d.ellipse([8, 8, size - 9, size - 9], fill=(32, 18, 10, 245), outline=C_BRASS_MID + (255,), width=7)
    d.ellipse([15, 15, size - 16, size - 16], outline=C_BRASS_LIGHT + (120,), width=2)
    # Top ring
    d.ellipse([cx - 12, 30, cx + 12, 54], outline=C_BRASS_LIGHT + (255,), width=5)
    # Bell dome & flared skirt
    d.pieslice([cx - 42, 46, cx + 42, 130], start=180, end=360, fill=C_BRASS_LIGHT + (255,), outline=C_BRASS_DARK + (255,), width=3)
    bell_body = [(cx - 42, 88), (cx + 42, 88), (cx + 56, 134), (cx - 56, 134)]
    d.polygon(bell_body, fill=C_BRASS_MID + (255,), outline=C_BRASS_DARK + (255,), width=3)
    d.rounded_rectangle([cx - 60, 126, cx + 60, 140], radius=6, fill=C_BRASS_LIGHT + (255,), outline=C_BRASS_DARK + (255,), width=3)
    # Clapper in whiskey amber
    d.ellipse([cx - 14, 138, cx + 14, 162], fill=C_AMBER_GLOW + (255,), outline=C_BRASS_LIGHT + (255,), width=3)
    # Sound ring arcs
    d.arc([24, 54, 54, 114], start=130, end=230, fill=C_AMBER_GLOW + (220,), width=4)
    d.arc([size - 54, 54, size - 24, 114], start=310, end=50, fill=C_AMBER_GLOW + (220,), width=4)
    return img


def make_sobriety_lock_badge(size: int = 192) -> Image.Image:
    """Brass padlock with glowing amber keyhole for the Sobriety Lock."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx = size // 2
    d.ellipse([8, 8, size - 9, size - 9], fill=(24, 18, 12, 245), outline=C_BRASS_LIGHT + (255,), width=7)
    # Padlock shackle
    d.arc([cx - 32, 34, cx + 32, 102], start=180, end=360, fill=C_BRASS_LIGHT + (255,), width=12)
    # Padlock body
    d.rounded_rectangle([cx - 48, 80, cx + 48, 152], radius=14, fill=C_BRASS_MID + (255,), outline=C_BRASS_DARK + (255,), width=4)
    d.rounded_rectangle([cx - 42, 86, cx + 42, 100], radius=6, fill=C_BRASS_LIGHT + (160,))
    # Keyhole
    d.ellipse([cx - 12, 100, cx + 12, 124], fill=(24, 14, 8, 255), outline=C_AMBER_GLOW + (255,), width=3)
    d.polygon([(cx - 7, 118), (cx + 7, 118), (cx + 11, 140), (cx - 11, 140)], fill=C_AMBER_GLOW + (255,))
    return img


def make_barstool_mic_badge(size: int = 192) -> Image.Image:
    """Vintage ribbed brass tavern microphone for Barstool Confessions."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx = size // 2
    d.ellipse([8, 8, size - 9, size - 9], fill=(28, 14, 16, 245), outline=C_BRASS_MID + (255,), width=7)
    # Mic capsule
    d.rounded_rectangle([cx - 26, 36, cx + 26, 106], radius=24, fill=C_BRASS_LIGHT + (255,), outline=C_BRASS_DARK + (255,), width=4)
    for gy in range(52, 96, 10):
        d.line([(cx - 18, gy), (cx + 18, gy)], fill=C_BRASS_DARK + (220,), width=3)
    # Cradle arc & stand
    d.arc([cx - 40, 62, cx + 40, 126], start=0, end=180, fill=C_AMBER_GLOW + (255,), width=7)
    d.rectangle([cx - 5, 124, cx + 5, 148], fill=C_BRASS_MID + (255,))
    d.rounded_rectangle([cx - 32, 144, cx + 32, 156], radius=6, fill=C_BRASS_LIGHT + (255,), outline=C_BRASS_DARK + (255,), width=3)
    return img


def make_shame_stamp_badge(size: int = 192) -> Image.Image:
    """Crimson wax-seal badge for Shame Mode penalties."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx, cy = size // 2, size // 2
    # Scalloped wax seal edge
    for angle in range(0, 360, 24):
        rad = math.radians(angle)
        px = cx + int(math.cos(rad) * 70)
        py = cy + int(math.sin(rad) * 70)
        d.ellipse([px - 18, py - 18, px + 18, py + 18], fill=C_CRIMSON + (255,))
    d.ellipse([22, 22, size - 23, size - 23], fill=C_CRIMSON + (255,), outline=(102, 16, 20, 255), width=5)
    d.ellipse([36, 36, size - 37, size - 37], fill=(134, 22, 28, 255), outline=C_BRASS_LIGHT + (215,), width=4)
    # Bold exclamation mark in brass
    d.rounded_rectangle([cx - 10, 56, cx + 10, 110], radius=8, fill=C_BRASS_LIGHT + (255,))
    d.ellipse([cx - 11, 120, cx + 11, 142], fill=C_BRASS_LIGHT + (255,))
    return img


def make_record_buttons(size: int = 160):
    """3D circular hardware buttons for Barstool Confessions (idle + live recording)."""
    # Idle: Brass bezel + deep crimson record circle
    idle = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(idle, "RGBA")
    d.ellipse([6, 6, size - 7, size - 7], fill=C_BRASS_MID + (255,), outline=C_BRASS_DARK + (255,), width=5)
    d.ellipse([14, 14, size - 15, size - 15], fill=(30, 18, 12, 255), outline=C_BRASS_LIGHT + (240,), width=4)
    d.ellipse([34, 34, size - 35, size - 35], fill=C_CRIMSON + (255,), outline=C_CRIMSON_BRIGHT + (220,), width=4)
    gleam = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(gleam, "RGBA").ellipse([48, 44, 88, 72], fill=(255, 220, 220, 75))
    idle = Image.alpha_composite(idle, gleam)
    idle.save(ANDROID_DRAWABLE / "btn_record_idle.png")

    # Live: Glowing crimson ring + solid brass stop square
    live = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    dl = ImageDraw.Draw(live, "RGBA")
    dl.ellipse([4, 4, size - 5, size - 5], fill=(224, 48, 56, 90))
    dl.ellipse([12, 12, size - 13, size - 13], fill=C_CRIMSON + (255,), outline=C_BRASS_LIGHT + (255,), width=5)
    dl.rounded_rectangle([52, 52, size - 53, size - 53], radius=10, fill=C_BRASS_LIGHT + (255,), outline=C_BRASS_DARK + (255,), width=4)
    live.save(ANDROID_DRAWABLE / "btn_record_live.png")


def make_f_tap_fallback_icon(size: int = 512) -> Image.Image:
    bg = make_charred_oak(size, size, seed=77).convert("RGBA")
    d = ImageDraw.Draw(bg, "RGBA")
    stem_x, stem_w = int(size * 0.31), int(size * 0.12)
    d.rounded_rectangle([stem_x, int(size * 0.22), stem_x + stem_w, int(size * 0.84)], radius=14, fill=C_BRASS_LIGHT + (255,), outline=C_BRASS_DARK + (255,), width=4)
    d.arc([stem_x, int(size * 0.14), int(size * 0.62), int(size * 0.46)], start=180, end=330, fill=C_BRASS_LIGHT + (255,), width=stem_w)
    bar_y = int(size * 0.39)
    d.rounded_rectangle([int(size * 0.22), bar_y, int(size * 0.68), bar_y + int(size * 0.09)], radius=12, fill=C_BRASS_MID + (255,), outline=C_BRASS_DARK + (255,), width=4)
    d.line([(int(size * 0.60), bar_y + 10), (int(size * 0.66), int(size * 0.17))], fill=C_BRASS_LIGHT + (255,), width=int(size * 0.065))
    d.ellipse([int(size * 0.61), int(size * 0.13), int(size * 0.71), int(size * 0.23)], fill=C_BRASS_LIGHT + (255,), outline=C_BRASS_DARK + (255,), width=4)
    d.polygon([
        (int(size * 0.61), bar_y + int(size * 0.09)),
        (int(size * 0.66), bar_y + int(size * 0.09)),
        (int(size * 0.69), int(size * 0.72)),
        (int(size * 0.63), int(size * 0.72)),
    ], fill=C_AMBER_GLOW + (245,))
    gx, gy = int(size * 0.56), int(size * 0.57)
    gw, gh = int(size * 0.22), int(size * 0.26)
    d.polygon([(gx, gy), (gx + gw, gy), (gx + gw - 12, gy + gh), (gx + 12, gy + gh)], fill=C_AMBER_DEEP + (210,), outline=C_BRASS_LIGHT + (255,), width=6)
    return bg


def make_splash_fallback(width: int = 720, height: int = 1280) -> Image.Image:
    bg = make_charred_oak(width, height, seed=108).convert("RGBA")
    overlay = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    od = ImageDraw.Draw(overlay, "RGBA")
    cx, cy = width // 2, int(height * 0.34)
    for r in range(360, 0, -12):
        alpha = int(34 * (1 - r / 360) ** 2)
        od.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(218, 128, 42, alpha))
    for edge in range(0, 140, 8):
        a = int(150 * (1 - edge / 140))
        od.rectangle([edge, edge, width - edge, height - edge], outline=(8, 4, 2, a), width=8)
    return Image.alpha_composite(bg, overlay).convert("RGB")


def make_tavern_backdrop(width: int, height: int, accent_rgb: tuple) -> Image.Image:
    """Warm whiskey-amber backlit dark charred-oak studio backdrop for transparent cutouts."""
    bg = make_charred_oak(width, height, seed=sum(accent_rgb)).convert("RGBA")
    tint = Image.new("RGBA", (width, height), (accent_rgb[0] // 2, accent_rgb[1] // 2, accent_rgb[2] // 2, 70))
    bg = Image.alpha_composite(bg, tint)
    glow = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow, "RGBA")
    cx, cy = width // 2, int(height * 0.42)
    max_r = int(min(width, height) * 0.52)
    for r in range(max_r, 8, -max(6, max_r // 16)):
        a = int(58 * (1.0 - r / max_r) ** 1.8)
        gd.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(224, 138, 48, a))
    return Image.alpha_composite(bg, glow)


def make_circular_avatar(source_path: Path, accent_rgb: tuple, size: int = 192, full_frame: bool = False) -> Image.Image:
    if source_path.exists():
        raw = Image.open(source_path).convert("RGBA")
        # Tight head-and-shoulders crop centered on face for crisp circular mini-avatar readability
        bbox = raw.getbbox()
        if bbox:
            x0, y0, x1, y1 = bbox
            bw, bh = x1 - x0, y1 - y0
            if full_frame:
                pad = int(max(bw, bh) * 0.08)
                side = max(bw, bh) + pad * 2
                sq = Image.new("RGBA", (side, side), (0, 0, 0, 0))
                piece = raw.crop((x0, y0, x1, y1))
                sq.paste(piece, ((side - bw) // 2, (side - bh) // 2), piece)
                fg = sq.resize((size, size), Image.Resampling.LANCZOS)
            else:
                crop_h = max(int(bh * 0.58), 1)
                crop_w = crop_h
                cx = (x0 + x1) // 2
                cy0 = max(0, y0 - int(bh * 0.04))
                cx0 = max(0, min(raw.width - crop_w, cx - crop_w // 2))
                cropped = raw.crop((cx0, cy0, min(raw.width, cx0 + crop_w), min(raw.height, cy0 + crop_h)))
                fg = ImageOps.fit(cropped, (size, size), method=Image.Resampling.LANCZOS, centering=(0.5, 0.35))
        else:
            fg = ImageOps.fit(raw, (size, size), method=Image.Resampling.LANCZOS, centering=(0.5, 0.25))
        backdrop = make_tavern_backdrop(size, size, accent_rgb)
        src = Image.alpha_composite(backdrop, fg)
    else:
        base = Image.new("RGB", (size, size), accent_rgb)
        sd = ImageDraw.Draw(base, "RGBA")
        cx, cy = size // 2, size // 2
        for r in range(size // 2, 12, -10):
            a = int(28 * (1 - r / (size / 2)))
            sd.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(245, 200, 120, a))
        sd.ellipse([cx - 28, cy - 44, cx + 28, cy + 12], fill=C_BRASS_LIGHT + (245,), outline=C_BRASS_DARK + (255,), width=3)
        sd.pieslice([cx - 58, cy + 14, cx + 58, cy + 114], start=180, end=360, fill=C_BRASS_MID + (245,), outline=C_BRASS_DARK + (255,), width=3)
        src = base.convert("RGBA")

    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse([6, 6, size - 7, size - 7], fill=255)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(src, (0, 0), mask)

    od = ImageDraw.Draw(out, "RGBA")
    od.ellipse([4, 4, size - 5, size - 5], outline=C_BRASS_LIGHT + (255,), width=6)
    od.ellipse([9, 9, size - 10, size - 10], outline=C_BRASS_DARK + (225,), width=2)
    return out


def install_app_icons(master_icon: Image.Image):
    for folder, px in MIPMAP_SIZES.items():
        resized = master_icon.resize((px, px), Image.Resampling.LANCZOS)
        resized.save(ANDROID_RES / folder / "ic_launcher.png")

        mask = Image.new("L", (px, px), 0)
        ImageDraw.Draw(mask).ellipse([0, 0, px - 1, px - 1], fill=255)
        rounded = Image.new("RGBA", (px, px), (0, 0, 0, 0))
        rounded.paste(resized, (0, 0), mask)
        rounded.save(ANDROID_RES / folder / "ic_launcher_round.png")

    master_icon.resize((256, 256), Image.Resampling.LANCZOS).save(ANDROID_DRAWABLE / "ic_the_f_tap.png")


def sync_shared_json_to_android():
    for src_dir, dst_name in [(SHARED_DIALECTS, "dialects"), (SHARED_PROMPTS, "character_prompts")]:
        dst_dir = ANDROID_ASSETS / dst_name
        dst_dir.mkdir(parents=True, exist_ok=True)
        for jf in src_dir.glob("*.json"):
            shutil.copy2(jf, dst_dir / jf.name)




# --- Reply & Bouncer icons ---

def find_hero_portrait(cid: str, pose: str = "idle"):
    candidates = [f"portrait_{cid}_{pose}"]
    if pose == "idle":
        candidates.append(f"portrait_{cid}")
    for stem in candidates:
        for ext in ("png", "webp", "jpg", "jpeg"):
            p = SHARED_ART / f"{stem}.{ext}"
            if p.exists():
                return p
    return None


def make_portrait_card(source_path, accent_rgb: tuple, width: int = 360, height: int = 420) -> Image.Image:
    if source_path is not None and source_path.exists():
        fg = ImageOps.fit(
            Image.open(source_path).convert("RGBA"),
            (width, height),
            method=Image.Resampling.LANCZOS,
            centering=(0.5, 0.22),
        )
        backdrop = make_tavern_backdrop(width, height, accent_rgb)
        src = Image.alpha_composite(backdrop, fg)
    else:
        base = Image.new("RGB", (width, height), accent_rgb)
        sd = ImageDraw.Draw(base, "RGBA")
        cx, cy = width // 2, int(height * 0.42)
        for r in range(210, 12, -12):
            a = int(34 * (1 - r / 210))
            sd.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(232, 168, 86, a))
        sd.ellipse([cx - 56, cy - 82, cx + 56, cy + 30], fill=C_BRASS_LIGHT + (235,), outline=C_BRASS_DARK + (255,), width=4)
        sd.pieslice([cx - 118, cy + 34, cx + 118, cy + 230], start=180, end=360, fill=C_BRASS_MID + (235,), outline=C_BRASS_DARK + (255,), width=4)
        sd.rectangle([0, height - 64, width, height], fill=(24, 14, 9, 255))
        sd.line([(0, height - 64), (width, height - 64)], fill=C_BRASS_MID + (220,), width=3)
        src = base.convert("RGBA")

    vignette = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    vd = ImageDraw.Draw(vignette, "RGBA")
    for y in range(int(height * 0.62), height):
        t = (y - height * 0.62) / (height * 0.38)
        vd.line([(0, y), (width, y)], fill=(12, 7, 4, int(195 * t)))
    composed = Image.alpha_composite(src, vignette)

    mask = Image.new("L", (width, height), 0)
    ImageDraw.Draw(mask).rounded_rectangle([4, 4, width - 5, height - 5], radius=26, fill=255)
    out = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    out.paste(composed, (0, 0), mask)

    od = ImageDraw.Draw(out, "RGBA")
    od.rounded_rectangle([4, 4, width - 5, height - 5], radius=26, outline=C_BRASS_MID + (245,), width=4)
    od.rounded_rectangle([9, 9, width - 10, height - 10], radius=22, outline=C_BRASS_LIGHT + (130,), width=1)
    for rx, ry in [(22, 22), (width - 22, 22), (22, height - 22), (width - 22, height - 22)]:
        od.ellipse([rx - 5, ry - 5, rx + 5, ry + 5], fill=C_BRASS_DARK + (255,), outline=(18, 10, 6, 255))
        od.ellipse([rx - 3, ry - 3, rx + 2, ry + 2], fill=C_BRASS_LIGHT + (240,))
    return out


def make_take_bullet_badge(size: int = 192) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx, cy = size // 2, size // 2
    d.ellipse([8, 8, size - 9, size - 9], fill=(28, 16, 12, 255), outline=C_BRASS_LIGHT + (255,), width=5)
    d.ellipse([16, 16, size - 17, size - 17], outline=C_BRASS_DARK + (220,), width=2)
    shield = [(cx, 38), (cx + 46, 54), (cx + 40, 114), (cx, 152), (cx - 40, 114), (cx - 46, 54)]
    d.polygon(shield, fill=C_BRASS_MID + (255,), outline=C_BRASS_LIGHT + (255,))
    inner_shield = [(cx, 50), (cx + 34, 62), (cx + 29, 108), (cx, 136), (cx - 29, 108), (cx - 34, 62)]
    d.polygon(inner_shield, fill=(44, 24, 16, 255), outline=C_BRASS_DARK + (255,))
    d.line([(cx - 44, cy - 18), (cx - 4, cy + 4)], fill=C_AMBER_GLOW + (255,), width=6)
    d.line([(cx - 4, cy + 4), (cx + 42, cy - 30)], fill=(255, 224, 140, 255), width=5)
    d.ellipse([cx - 12, cy - 4, cx + 8, cy + 16], fill=(255, 215, 110, 255))
    return img


def make_wingman_badge(size: int = 192) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx, cy = size // 2, size // 2
    d.ellipse([8, 8, size - 9, size - 9], fill=(24, 18, 12, 255), outline=C_BRASS_LIGHT + (255,), width=5)
    d.ellipse([16, 16, size - 17, size - 17], outline=C_BRASS_DARK + (215,), width=2)
    for sign in (-1, 1):
        for i, (span, drop) in enumerate([(62, -10), (52, 4), (40, 18)]):
            y_top = cy - 16 + i * 14
            pts = [
                (cx + sign * 18, y_top),
                (cx + sign * (18 + span), y_top - 10 + drop // 2),
                (cx + sign * (14 + span - 8), y_top + 10 + drop // 3),
                (cx + sign * 18, y_top + 12),
            ]
            d.polygon(pts, fill=C_BRASS_LIGHT if i == 0 else C_BRASS_MID, outline=C_BRASS_DARK)
    d.ellipse([cx - 24, cy - 24, cx + 24, cy + 24], fill=(32, 18, 10, 255), outline=C_BRASS_LIGHT + (255,), width=4)
    d.polygon([(cx - 12, cy - 10), (cx + 12, cy - 10), (cx + 9, cy + 13), (cx - 9, cy + 13)], fill=C_AMBER_GLOW + (255,), outline=C_BRASS_LIGHT + (255,))
    return img


def make_slang_radar_badge(size: int = 192) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx, cy = size // 2, size // 2
    d.ellipse([8, 8, size - 9, size - 9], fill=(18, 22, 18, 255), outline=C_BRASS_LIGHT + (255,), width=5)
    for r in (62, 42, 22):
        d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=C_BRASS_MID + (185,), width=2)
    d.line([(cx - 64, cy), (cx + 64, cy)], fill=C_BRASS_DARK + (170,), width=2)
    d.line([(cx, cy - 64), (cx, cy + 64)], fill=C_BRASS_DARK + (170,), width=2)
    d.pieslice([cx - 62, cy - 62, cx + 62, cy + 62], start=300, end=355, fill=(218, 124, 34, 130))
    d.line([(cx, cy), (cx + 50, cy - 34)], fill=C_BRASS_LIGHT + (255,), width=4)
    d.ellipse([cx + 22, cy - 28, cx + 36, cy - 14], fill=(255, 210, 96, 255))
    d.ellipse([cx - 7, cy - 7, cx + 7, cy + 7], fill=C_BRASS_LIGHT + (255,))
    return img


def make_remote_reply_badge(size: int = 192) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx, cy = size // 2, size // 2
    d.ellipse([8, 8, size - 9, size - 9], fill=(28, 17, 13, 255), outline=C_BRASS_LIGHT + (255,), width=5)
    d.ellipse([16, 16, size - 17, size - 17], outline=C_BRASS_DARK + (215,), width=2)
    d.rounded_rectangle([40, 48, 152, 126], radius=20, fill=C_BRASS_MID + (245,), outline=C_BRASS_LIGHT + (255,), width=3)
    d.polygon([(62, 124), (88, 124), (52, 150)], fill=C_BRASS_MID + (245,))
    d.polygon([(70, 86), (102, 64), (102, 78), (128, 78), (128, 96), (102, 96), (102, 110)], fill=(22, 12, 8, 255))
    return img




# --- Daily & Trophy assets ---

def find_hero_asset(stem: str):
    for ext in ("png", "jpg", "jpeg", "webp"):
        p = SHARED_ART / f"{stem}.{ext}"
        if p.exists():
            return p
    return None


def make_daily_masthead_fallback(width: int = 960, height: int = 412) -> Image.Image:
    """Aged broadsheet cream masthead banner fallback for The F-Tap Daily."""
    rng = random.Random(505)
    img = Image.new("RGBA", (width, height), (236, 224, 200, 255))
    d = ImageDraw.Draw(img, "RGBA")

    # Subtle newsprint paper grain & aging vignette
    for _ in range(900):
        px = rng.randint(0, width - 1)
        py = rng.randint(0, height - 1)
        shade = rng.randint(196, 224)
        d.point((px, py), fill=(shade, shade - 12, shade - 28, 120))

    # Double antique broadsheet border
    ink = (28, 21, 16, 255)
    brass_ink = (138, 102, 46, 255)
    d.rectangle([16, 16, width - 17, height - 17], outline=ink, width=5)
    d.rectangle([28, 28, width - 29, height - 29], outline=brass_ink, width=2)

    # Corner woodcut flourishes
    for cx, cy in [(44, 44), (width - 44, 44), (44, height - 44), (width - 44, height - 44)]:
        d.ellipse([cx - 10, cy - 10, cx + 10, cy + 10], fill=brass_ink, outline=ink, width=2)

    # Left & right engraved mini tap silhouettes
    for tx in (94, width - 94):
        d.rounded_rectangle([tx - 14, 150, tx + 14, 268], radius=6, fill=brass_ink, outline=ink, width=3)
        d.ellipse([tx - 20, 128, tx + 20, 168], fill=C_BRASS_LIGHT + (255,), outline=ink, width=3)
        d.rectangle([tx - 26, 200, tx + 26, 216], fill=ink)

    # Classic broadsheet center banner plate (crisp geometric woodcut rules)
    d.line([(160, 108), (width - 160, 108)], fill=ink, width=4)
    d.line([(160, 118), (width - 160, 118)], fill=brass_ink, width=2)
    d.line([(160, height - 108), (width - 160, height - 108)], fill=ink, width=4)
    d.line([(160, height - 118), (width - 160, height - 118)], fill=brass_ink, width=2)

    # Center emblem: bold stylized F-Tap crest stamp
    cx, cy = width // 2, height // 2
    d.rounded_rectangle([cx - 210, cy - 64, cx + 210, cy + 64], radius=10, fill=(224, 208, 178, 255), outline=ink, width=4)
    d.rounded_rectangle([cx - 200, cy - 54, cx + 200, cy + 54], radius=6, outline=brass_ink, width=2)
    # Minimal engraved bold block letters "THE F-TAP DAILY" using clean geometric strokes
    # Left & right decorative stars
    for sx in (cx - 170, cx + 170):
        d.polygon([(sx, cy - 16), (sx + 5, cy - 5), (sx + 16, cy), (sx + 5, cy + 5), (sx, cy + 16), (sx - 5, cy + 5), (sx - 16, cy), (sx - 5, cy - 5)], fill=ink)
    # Center bold F-tap monogram emblem
    d.rounded_rectangle([cx - 38, cy - 40, cx - 18, cy + 40], radius=4, fill=ink)
    d.rounded_rectangle([cx - 38, cy - 40, cx + 16, cy - 22], radius=4, fill=ink)
    d.rounded_rectangle([cx - 46, cy - 6, cx + 24, cy + 10], radius=4, fill=ink)
    d.polygon([(cx + 16, cy + 10), (cx + 42, cy + 10), (cx + 37, cy + 40), (cx + 21, cy + 40)], fill=C_AMBER_GLOW + (255,), outline=ink, width=3)

    return img


def make_daily_newsprint_bg(width: int = 640, height: int = 420) -> Image.Image:
    """Aged cream newsprint parchment panel with faint column rules."""
    rng = random.Random(515)
    img = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    paper = Image.new("RGB", (width, height), (236, 224, 200))
    pd = ImageDraw.Draw(paper, "RGBA")

    for _ in range(1200):
        x = rng.randint(0, width - 1)
        y = rng.randint(0, height - 1)
        c = rng.randint(204, 232)
        pd.point((x, y), fill=(c, c - 10, c - 24))

    for y in range(28, height - 24, 28):
        pd.line([(20, y), (width - 20, y)], fill=(156, 138, 112, 42), width=1)

    paper = paper.filter(ImageFilter.GaussianBlur(radius=0.35)).convert("RGBA")
    mask = Image.new("L", (width, height), 0)
    ImageDraw.Draw(mask).rounded_rectangle([4, 4, width - 5, height - 5], radius=16, fill=255)
    img.paste(paper, (0, 0), mask)
    d = ImageDraw.Draw(img, "RGBA")
    d.rounded_rectangle([4, 4, width - 5, height - 5], radius=16, outline=(42, 30, 22, 230), width=4)
    d.rounded_rectangle([10, 10, width - 11, height - 11], radius=12, outline=(146, 112, 54, 190), width=2)
    return img


def make_trophy_crest(kind: str, hero_path, size: int = 256) -> Image.Image:
    """Frames Master Trophy art inside a tarnished brass circular medallion, or builds a procedural crest."""
    if hero_path is not None and hero_path.exists():
        src = ImageOps.fit(
            Image.open(hero_path).convert("RGBA"),
            (size, size),
            method=Image.Resampling.LANCZOS,
            centering=(0.5, 0.5),
        )
    else:
        src = make_charred_oak(size, size, seed=700 + len(kind)).convert("RGBA")
        d = ImageDraw.Draw(src, "RGBA")
        cx, cy = size // 2, size // 2
        # Heraldic shield backdrop
        shield = [(cx, 38), (size - 48, 62), (size - 56, 152), (cx, size - 34), (56, 152), (48, 62)]
        d.polygon(shield, fill=(42, 26, 16, 245), outline=C_BRASS_LIGHT + (255,), width=6)

        if kind == "unbroken_glass":
            glass = [(cx - 38, 86), (cx + 38, 86), (cx + 30, 178), (cx - 30, 178)]
            liq = [(cx - 32, 126), (cx + 32, 126), (cx + 26, 172), (cx - 26, 172)]
            d.polygon(liq, fill=C_AMBER_GLOW + (245,))
            d.polygon(glass, outline=C_BRASS_LIGHT + (255,), width=6)
        elif kind == "velvet_vault":
            d.arc([cx - 36, 56, cx + 36, 128], start=180, end=360, fill=C_BRASS_LIGHT + (255,), width=12)
            d.rounded_rectangle([cx - 46, 102, cx + 46, 184], radius=12, fill=C_BRASS_MID + (255,), outline=C_BRASS_DARK + (255,), width=4)
            d.line([(cx - 56, 134), (cx + 56, 152)], fill=C_CRIMSON + (255,), width=14)
            d.ellipse([cx - 12, 128, cx + 12, 152], fill=(24, 14, 10, 255), outline=C_BRASS_LIGHT + (255,), width=3)
        elif kind == "iron_bell":
            d.pieslice([cx - 42, 72, cx + 42, 156], start=180, end=360, fill=C_BRASS_LIGHT + (255,), outline=C_BRASS_DARK + (255,), width=4)
            d.polygon([(cx - 42, 114), (cx + 42, 114), (cx + 56, 164), (cx - 56, 164)], fill=C_BRASS_MID + (255,), outline=C_BRASS_DARK + (255,), width=4)
            d.ellipse([cx - 14, 162, cx + 14, 188], fill=C_AMBER_GLOW + (255,), outline=C_BRASS_LIGHT + (255,), width=3)
            d.line([(cx - 56, 98), (cx - 18, 124), (cx - 32, 134), (cx + 54, 102)], fill=(255, 222, 112, 255), width=6)
        else:
            # anti_karen: crimson camera slash emblem
            d.rounded_rectangle([cx - 46, 102, cx + 46, 164], radius=12, fill=C_BRASS_MID + (255,), outline=C_BRASS_LIGHT + (255,), width=4)
            d.rectangle([cx - 18, 86, cx + 18, 104], fill=C_BRASS_LIGHT + (255,))
            d.ellipse([cx - 20, 114, cx + 20, 154], fill=(20, 12, 10, 255), outline=C_BRASS_LIGHT + (255,), width=4)
            d.line([(cx - 52, 82), (cx + 52, 178)], fill=C_CRIMSON_BRIGHT + (255,), width=12)

    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse([8, 8, size - 9, size - 9], fill=255)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(src, (0, 0), mask)
    od = ImageDraw.Draw(out, "RGBA")
    od.ellipse([6, 6, size - 7, size - 7], outline=C_BRASS_LIGHT + (255,), width=8)
    od.ellipse([13, 13, size - 14, size - 14], outline=C_BRASS_DARK + (235,), width=3)
    return out


def make_tts_briefing_badge(size: int = 192) -> Image.Image:
    """Brass speaker/gramophone badge for TTS Morning Briefing."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx, cy = size // 2, size // 2
    d.ellipse([8, 8, size - 9, size - 9], fill=(28, 17, 12, 245), outline=C_BRASS_LIGHT + (255,), width=6)
    d.polygon([(46, cy - 18), (74, cy - 18), (108, cy - 42), (108, cy + 42), (74, cy + 18), (46, cy + 18)], fill=C_BRASS_LIGHT + (255,), outline=C_BRASS_DARK + (255,), width=3)
    d.arc([94, cy - 30, 136, cy + 30], start=300, end=60, fill=C_AMBER_GLOW + (255,), width=6)
    d.arc([106, cy - 46, 156, cy + 46], start=300, end=60, fill=C_BRASS_LIGHT + (235,), width=6)
    return img


def make_trophy_case_badge(size: int = 192) -> Image.Image:
    """Brass chalice badge for the Trophy Case header."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx = size // 2
    d.ellipse([8, 8, size - 9, size - 9], fill=(30, 18, 10, 245), outline=C_BRASS_LIGHT + (255,), width=6)
    d.polygon([(cx - 38, 48), (cx + 38, 48), (cx + 26, 108), (cx - 26, 108)], fill=C_BRASS_LIGHT + (255,), outline=C_BRASS_DARK + (255,), width=4)
    d.arc([cx - 56, 56, cx - 22, 98], start=90, end=270, fill=C_BRASS_MID + (255,), width=6)
    d.arc([cx + 22, 56, cx + 56, 98], start=270, end=90, fill=C_BRASS_MID + (255,), width=6)
    d.rectangle([cx - 9, 108, cx + 9, 134], fill=C_BRASS_MID + (255,))
    d.rounded_rectangle([cx - 34, 132, cx + 34, 148], radius=5, fill=C_BRASS_LIGHT + (255,), outline=C_BRASS_DARK + (255,), width=3)
    return img


def make_anti_karen_eye_badge(size: int = 192) -> Image.Image:
    """Crossed-out crimson camera lens medallion for CaughtRedHandedActivity."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx, cy = size // 2, size // 2
    d.ellipse([8, 8, size - 9, size - 9], fill=(22, 6, 8, 255), outline=C_CRIMSON_BRIGHT + (255,), width=8)
    d.rounded_rectangle([46, 68, size - 46, 134], radius=14, fill=(44, 34, 30, 255), outline=C_BRASS_LIGHT + (255,), width=4)
    d.rectangle([cx - 20, 52, cx + 20, 70], fill=C_BRASS_MID + (255,))
    d.ellipse([cx - 22, 79, cx + 22, 123], fill=(12, 8, 8, 255), outline=C_BRASS_LIGHT + (255,), width=4)
    d.ellipse([cx - 8, 93, cx + 8, 109], fill=C_CRIMSON_BRIGHT + (255,))
    d.line([(36, 36), (size - 36, size - 36)], fill=C_CRIMSON_BRIGHT + (255,), width=12)
    return img


def make_paper_crumple_sequence(size: int = 256):
    """3-frame 3D paper-crumple sequence for the interactive Complaint Bin."""
    cx, cy = size // 2, size // 2

    # Frame 1: Folded parchment slip with sharp crease shadows
    f1 = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d1 = ImageDraw.Draw(f1, "RGBA")
    poly1 = [(44, 36), (206, 48), (222, 204), (36, 214)]
    d1.polygon(poly1, fill=C_PARCHMENT + (255,), outline=(112, 92, 64, 255), width=4)
    for ly in (78, 106, 134, 162):
        d1.line([(62, ly), (192, ly + 4)], fill=(120, 100, 76, 150), width=3)
    d1.line([(44, 36), (168, 208)], fill=(142, 118, 88, 160), width=5)
    d1.line([(206, 48), (74, 212)], fill=(250, 240, 220, 180), width=4)
    f1.save(ANDROID_DRAWABLE / "paper_crumple_1.png")

    # Frame 2: Half-crushed polygonal paper wad
    f2 = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d2 = ImageDraw.Draw(f2, "RGBA")
    poly2 = [(72, 54), (156, 42), (206, 86), (192, 174), (124, 208), (58, 166), (48, 98)]
    d2.polygon(poly2, fill=(214, 194, 160, 255), outline=(104, 82, 56, 255), width=5)
    # Facet shading triangles
    d2.polygon([(72, 54), (156, 42), (126, 122)], fill=(242, 228, 202, 220))
    d2.polygon([(206, 86), (192, 174), (126, 122)], fill=(176, 154, 120, 220))
    d2.polygon([(124, 208), (58, 166), (126, 122)], fill=(156, 134, 102, 215))
    d2.line([(72, 54), (192, 174)], fill=(116, 94, 66, 200), width=4)
    d2.line([(206, 86), (58, 166)], fill=(116, 94, 66, 200), width=4)
    f2.save(ANDROID_DRAWABLE / "paper_crumple_2.png")

    # Frame 3: Tightly crushed 3D paper ball ready for the trash can
    f3 = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d3 = ImageDraw.Draw(f3, "RGBA")
    poly3 = [
        (cx - 46, cy - 30), (cx - 12, cy - 54), (cx + 38, cy - 42),
        (cx + 54, cy + 4), (cx + 32, cy + 48), (cx - 22, cy + 52),
        (cx - 54, cy + 14)
    ]
    d3.polygon(poly3, fill=(208, 188, 154, 255), outline=(92, 72, 48, 255), width=5)
    d3.polygon([(cx - 46, cy - 30), (cx - 12, cy - 54), (cx + 4, cy - 4)], fill=(244, 232, 208, 230))
    d3.polygon([(cx + 54, cy + 4), (cx + 32, cy + 48), (cx + 4, cy - 4)], fill=(154, 132, 98, 230))
    d3.polygon([(cx - 22, cy + 52), (cx - 54, cy + 14), (cx + 4, cy - 4)], fill=(174, 150, 116, 230))
    d3.line([(cx - 32, cy - 22), (cx + 28, cy + 24)], fill=(96, 76, 52, 210), width=4)
    d3.line([(cx + 34, cy - 18), (cx - 26, cy + 28)], fill=(96, 76, 52, 210), width=4)
    f3.save(ANDROID_DRAWABLE / "paper_crumple_3.png")


def make_trash_can_frames(size: int = 256):
    """3D brass-rimmed bar complaint trash bin / shredder (open + chomp-shut states)."""
    cx = size // 2

    def draw_can_body(d: ImageDraw.ImageDraw):
        body = [(62, 94), (size - 62, 94), (size - 78, 226), (78, 226)]
        d.polygon(body, fill=(44, 34, 28, 255), outline=C_BRASS_MID + (255,), width=5)
        for rx in (88, 114, 142, 168):
            d.line([(rx, 108), (rx + (cx - rx) * 0.14, 214)], fill=(24, 18, 14, 230), width=6)
            d.line([(rx + 4, 108), (rx + 4 + (cx - rx) * 0.14, 214)], fill=(96, 74, 48, 160), width=2)
        d.rounded_rectangle([54, 86, size - 54, 102], radius=6, fill=C_BRASS_LIGHT + (255,), outline=C_BRASS_DARK + (255,), width=3)

    # Open state (tilted lid inviting crumpled complaint)
    open_img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    do = ImageDraw.Draw(open_img, "RGBA")
    draw_can_body(do)
    # Tilted brass lid
    lid_pts = [(48, 74), (176, 26), (186, 44), (58, 90)]
    do.polygon(lid_pts, fill=C_BRASS_MID + (255,), outline=C_BRASS_DARK + (255,), width=4)
    do.arc([94, 18, 134, 58], start=180, end=340, fill=C_BRASS_LIGHT + (255,), width=6)
    open_img.save(ANDROID_DRAWABLE / "trash_can_open.png")

    # Chomp/shred state (slammed lid + glowing whiskey-amber shred sparks)
    chomp_img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    dc = ImageDraw.Draw(chomp_img, "RGBA")
    draw_can_body(dc)
    # Closed heavy lid
    dc.rounded_rectangle([48, 66, size - 48, 88], radius=10, fill=C_BRASS_LIGHT + (255,), outline=C_BRASS_DARK + (255,), width=4)
    dc.arc([cx - 24, 44, cx + 24, 78], start=180, end=360, fill=C_BRASS_LIGHT + (255,), width=7)
    # Amber sparks & paper confetti bursting from the lid
    sparks = [
        (36, 52, 52, 62), (220, 52, 204, 62),
        (58, 28, 70, 48), (198, 28, 186, 48),
        (128, 16, 128, 36),
    ]
    for x0, y0, x1, y1 in sparks:
        dc.line([(x0, y0), (x1, y1)], fill=C_AMBER_GLOW + (255,), width=6)
    for sx, sy in [(44, 38), (212, 38), (84, 24), (172, 24)]:
        dc.rectangle([sx - 5, sy - 4, sx + 5, sy + 4], fill=C_PARCHMENT + (255,), outline=C_CRIMSON + (220,), width=2)
    chomp_img.save(ANDROID_DRAWABLE / "trash_can_chomp.png")




# --- AI Engine icons ---

def make_ai_switchboard_badge(size: int = 192) -> Image.Image:
    """Brass vacuum-tube & switchboard medallion with glowing whiskey-amber filament."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx, cy = size // 2, size // 2
    d.ellipse([8, 8, size - 9, size - 9], fill=(22, 16, 12, 248), outline=C_BRASS_LIGHT + (255,), width=6)
    d.ellipse([16, 16, size - 17, size - 17], outline=C_BRASS_DARK + (220,), width=2)
    # Glass vacuum tube bulb
    d.rounded_rectangle([cx - 34, 34, cx + 34, 128], radius=32, fill=(40, 26, 18, 235), outline=C_BRASS_LIGHT + (255,), width=4)
    # Glowing amber filament & arc
    d.ellipse([cx - 22, 56, cx + 22, 102], fill=(218, 124, 34, 95))
    d.line([(cx - 14, 118), (cx - 14, 72), (cx, 58), (cx + 14, 72), (cx + 14, 118)], fill=(255, 212, 102, 255), width=5)
    # Brass socket base & 3 pins
    d.rounded_rectangle([cx - 38, 122, cx + 38, 144], radius=6, fill=C_BRASS_MID + (255,), outline=C_BRASS_DARK + (255,), width=3)
    for px in (cx - 20, cx, cx + 20):
        d.rectangle([px - 4, 144, px + 4, 162], fill=C_BRASS_LIGHT + (255,))
    return img


def make_chip_ai_badge(size: int = 192) -> Image.Image:
    """Tier 1: Brass silicon NPU microchip crest."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx, cy = size // 2, size // 2
    d.ellipse([8, 8, size - 9, size - 9], fill=(20, 22, 26, 248), outline=C_BRASS_LIGHT + (255,), width=6)
    # Pins around chip
    for offset in (-26, -8, 10, 28):
        d.rectangle([cx + offset - 3, 36, cx + offset + 3, 56], fill=C_BRASS_MID + (255,))
        d.rectangle([cx + offset - 3, 136, cx + offset + 3, 156], fill=C_BRASS_MID + (255,))
        d.rectangle([36, cy + offset - 3, 56, cy + offset + 3], fill=C_BRASS_MID + (255,))
        d.rectangle([136, cy + offset - 3, 156, cy + offset + 3], fill=C_BRASS_MID + (255,))
    d.rounded_rectangle([54, 54, 138, 138], radius=14, fill=(34, 24, 18, 255), outline=C_BRASS_LIGHT + (255,), width=5)
    d.rounded_rectangle([72, 72, 120, 120], radius=8, fill=C_AMBER_GLOW + (235,), outline=C_BRASS_LIGHT + (255,), width=3)
    d.ellipse([cx - 10, cy - 10, cx + 10, cy + 10], fill=(255, 232, 160, 255))
    return img


def make_pc_bridge_badge(size: int = 192) -> Image.Image:
    """Tier 2: Brass local Wi-Fi Home PC Bridge medallion."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx, cy = size // 2, size // 2
    d.ellipse([8, 8, size - 9, size - 9], fill=(24, 18, 14, 248), outline=C_BRASS_LIGHT + (255,), width=6)
    # Wi-Fi signal arcs on top
    d.arc([cx - 42, 34, cx + 42, 106], start=215, end=325, fill=C_AMBER_GLOW + (255,), width=6)
    d.arc([cx - 26, 50, cx + 26, 98], start=215, end=325, fill=C_BRASS_LIGHT + (255,), width=5)
    # Brass desktop/server chassis
    d.rounded_rectangle([46, 86, 146, 140], radius=10, fill=C_BRASS_MID + (255,), outline=C_BRASS_LIGHT + (255,), width=4)
    d.rounded_rectangle([58, 98, 134, 128], radius=5, fill=(24, 16, 12, 255))
    d.ellipse([66, 108, 78, 120], fill=C_AMBER_GLOW + (255,))
    d.line([(88, 114), (124, 114)], fill=C_BRASS_LIGHT + (230,), width=4)
    d.rectangle([cx - 22, 140, cx + 22, 152], fill=C_BRASS_DARK + (255,))
    return img


def make_core_engine_badge(size: int = 192) -> Image.Image:
    """Tier 3: Brass interlocking tavern gear medallion."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    cx, cy = size // 2, size // 2
    d.ellipse([8, 8, size - 9, size - 9], fill=(30, 18, 10, 248), outline=C_BRASS_LIGHT + (255,), width=6)
    # Gear teeth
    for angle in range(0, 360, 45):
        rad = math.radians(angle)
        px = cx + int(math.cos(rad) * 46)
        py = cy + int(math.sin(rad) * 46)
        d.ellipse([px - 12, py - 12, px + 12, py + 12], fill=C_BRASS_MID + (255,), outline=C_BRASS_DARK + (255,), width=2)
    d.ellipse([cx - 42, cy - 42, cx + 42, cy + 42], fill=C_BRASS_LIGHT + (255,), outline=C_BRASS_DARK + (255,), width=4)
    d.ellipse([cx - 18, cy - 18, cx + 18, cy + 18], fill=(24, 14, 8, 255), outline=C_AMBER_GLOW + (255,), width=4)
    return img




# --- Cutout animation frames ---

def clean_alpha_fringe(img: Image.Image) -> Image.Image:
    """Removes bright white anti-aliasing fringe on transparent cutouts so characters blend seamlessly onto dark tavern wood."""
    rgba = img.convert("RGBA")
    px = rgba.load()
    w, h = rgba.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a < 12:
                px[x, y] = (0, 0, 0, 0)
            elif a < 215:
                # Suppress bright white matte halo on edge pixels by darkening RGB toward warm oak shadow
                luma = (r + g + b) / 3.0
                if luma > 165:
                    factor = max(0.28, a / 255.0)
                    px[x, y] = (int(r * factor), int(g * factor * 0.92), int(b * factor * 0.84), int(a * 0.78))
    return rgba


def feather_bottom_edge(img: Image.Image, feather_ratio: float = 0.055) -> Image.Image:
    """Applies a smooth alpha feather to the lowest torso pixels so the bartender merges naturally behind the oak bar rail."""
    rgba = img.convert("RGBA")
    w, h = rgba.size
    bbox = rgba.getbbox()
    if not bbox:
        return rgba
    y_bot = bbox[3]
    fade_h = max(8, int(h * feather_ratio))
    y_start = max(0, y_bot - fade_h)
    alpha = rgba.getchannel("A")
    apx = alpha.load()
    for y in range(y_start, h):
        t = max(0.0, min(1.0, (y_bot - y) / float(fade_h)))
        scale = t * t  # smooth ease-out curve
        for x in range(w):
            if apx[x, y] > 0:
                apx[x, y] = int(apx[x, y] * scale)
    rgba.putalpha(alpha)
    return rgba


def _pixel_lock_shift(ref_rgba: Image.Image, cur_rgba: Image.Image, max_shift: int = 24) -> tuple:
    """Pure-Pillow coarse-to-fine RGB+Alpha pixel registration against idle so talking never shakes side-to-side."""
    # Coarse search at 120x160 (4x downsample) over head + shoulders band (y: 8..96)
    ref_s = ref_rgba.resize((120, 160), Image.Resampling.BILINEAR)
    cur_s = cur_rgba.resize((120, 160), Image.Resampling.BILINEAR)
    step_lim = max(1, max_shift // 4)
    best_err = 1e18
    best_dx, best_dy = 0, 0
    for dy in range(-step_lim, step_lim + 1):
        for dx in range(-step_lim, step_lim + 1):
            shifted = ImageChops.offset(cur_s, dx, dy)
            roi_r = ref_s.crop((16, 10, 104, 96))
            roi_c = shifted.crop((16, 10, 104, 96))
            diff = ImageChops.difference(roi_r, roi_c)
            err = sum(ImageStat.Stat(diff).mean)
            if err < best_err:
                best_err = err
                best_dx, best_dy = dx * 4, dy * 4

    # Fine 1-pixel refinement at full 480x640 resolution
    best_f_err = 1e18
    final_dx, final_dy = best_dx, best_dy
    for dy in range(max(-max_shift, best_dy - 4), min(max_shift, best_dy + 4) + 1):
        for dx in range(max(-max_shift, best_dx - 4), min(max_shift, best_dx + 4) + 1):
            shifted = ImageChops.offset(cur_rgba, dx, dy)
            roi_r = ref_rgba.crop((64, 40, 416, 384))
            roi_c = shifted.crop((64, 40, 416, 384))
            diff = ImageChops.difference(roi_r, roi_c)
            err = sum(ImageStat.Stat(diff).mean)
            if err < best_f_err:
                best_f_err = err
                final_dx, final_dy = dx, dy
    return final_dx, final_dy


def forge_aligned_animation_frame(
    src_path: Path,
    ref_img: Image.Image = None,
    target_w: int = 480,
    target_h: int = 640,
    is_anchor: bool = False,
    feather_bottom: bool = True,
) -> tuple:
    """Normalizes, pixel-locks directly to the idle image (0px talk shake), defringes, and feathers bottom."""
    im = Image.open(src_path).convert("RGBA")
    im = im.resize((target_w, target_h), Image.Resampling.LANCZOS)
    im = clean_alpha_fringe(im)
    raw_ref = im.copy()

    if not is_anchor and ref_img is not None:
        dx, dy = _pixel_lock_shift(ref_img, im, max_shift=24)
        if dx != 0 or dy != 0:
            shifted = Image.new("RGBA", (target_w, target_h), (0, 0, 0, 0))
            shifted.paste(im, (dx, dy), im)
            im = shifted

    if feather_bottom:
        im = feather_bottom_edge(im, feather_ratio=0.045)
    return im, raw_ref


def make_bar_counter_ledge(width: int = 720, height: int = 128) -> Image.Image:
    """Foreground 3D charred-oak tavern bar top with tarnished brass rail & soft upward ambient shadow."""
    img = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    d = ImageDraw.Draw(img, "RGBA")

    # Soft top ambient shadow feathering upward into the scene (y: 0..24)
    for y in range(0, 26):
        alpha = int(135 * (y / 26.0) ** 1.7)
        d.line([(0, y), (width, y)], fill=(8, 4, 2, alpha))

    # Oak wood plank body (y: 24..height)
    wood_h = height - 24
    oak = make_charred_oak(width, wood_h, seed=808).convert("RGBA")
    # Warm specular sheen across the bar top surface
    sheen = Image.new("RGBA", (width, wood_h), (0, 0, 0, 0))
    sd = ImageDraw.Draw(sheen, "RGBA")
    for y in range(0, 32):
        a = int(52 * (1.0 - y / 32.0))
        sd.line([(0, y), (width, y)], fill=(218, 134, 48, a))
    # Front bevel edge
    for y in range(wood_h - 34, wood_h):
        t = (y - (wood_h - 34)) / 34.0
        sd.line([(0, y), (width, y)], fill=(6, 3, 2, int(185 * t)))
    oak = Image.alpha_composite(oak, sheen)
    img.paste(oak, (0, 24))

    # Tarnished brass front trim rail + corner rivets
    d = ImageDraw.Draw(img, "RGBA")
    d.line([(0, 24), (width, 24)], fill=C_BRASS_LIGHT + (225,), width=3)
    d.line([(0, 27), (width, 27)], fill=C_BRASS_DARK + (245,), width=2)
    d.rectangle([0, height - 22, width, height - 10], fill=C_BRASS_MID + (245,))
    d.line([(0, height - 22), (width, height - 22)], fill=C_BRASS_LIGHT + (245,), width=2)
    d.line([(0, height - 10), (width, height - 10)], fill=C_BRASS_DARK + (255,), width=3)
    for rx in range(44, width, 112):
        d.ellipse([rx - 5, height - 20, rx + 5, height - 11], fill=C_BRASS_LIGHT + (255,), outline=C_BRASS_DARK + (255,))
    return img


def forge_whiskey_glass_prop(size: int = 240) -> Image.Image:
    """Forges transparent photorealistic whiskey rocks glass on coaster (or procedural fallback)."""
    hero = find_hero_asset("prop_whiskey_glass")
    if hero is not None:
        im = Image.open(hero).convert("RGBA")
        im = clean_alpha_fringe(im)
        bbox = im.getbbox()
        if bbox:
            im = im.crop(bbox)
        im.thumbnail((size, size), Image.Resampling.LANCZOS)
        canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        canvas.paste(im, ((size - im.width) // 2, size - im.height), im)
        return canvas

    # Procedural fallback rocks glass on coaster
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(canvas, "RGBA")
    cx = size // 2
    d.ellipse([cx - 66, size - 36, cx + 66, size - 8], fill=C_BRASS_DARK + (255,), outline=C_BRASS_LIGHT + (255,), width=4)
    d.polygon([(cx - 46, 56), (cx + 46, 56), (cx + 38, size - 24), (cx - 38, size - 24)], fill=(218, 124, 34, 210), outline=C_BRASS_LIGHT + (255,), width=4)
    return canvas


def forge_bartender_animations():
    """Forges aligned, defringed WebP animation frames for all 4 bartenders + bar ledge + whiskey prop + JSON manifest."""
    import json

    specs = {
        "chill": ["idle", "talk", "action"],
        "executive": ["idle", "talk", "action"],
        "karen": ["idle", "talk", "action", "action_disgust", "action_manager"],
        "unfiltered": ["idle", "talk", "action"],
        "holy_one": ["idle", "talk", "action"],
        "orange_barron": ["idle", "talk", "action"],
        "donut_dad": ["idle", "talk", "action"],
        "slim_lyricist": ["idle", "talk", "action"],
        "el_skater": ["idle", "talk", "action"],
        "b_mode": ["idle", "talk", "action"],
        "j_core": ["idle", "talk", "action"],
    }

    manifest = {
        "version": 8,
        "format": "webp",
        "frame_size": [480, 640],
        "talk_cadence_ms": 145,
        "action_hold_ms": 2100,
        "karen_manager_sequence": [
            {"pose": "action", "ms": 240},
            {"pose": "action_disgust", "ms": 340},
            {"pose": "action_manager", "ms": 460},
            {"pose": "action_disgust", "ms": 280},
            {"pose": "action_manager", "ms": 520},
            {"pose": "action", "ms": 300},
        ],
        "characters": {},
    }

    for cid, poses in specs.items():
        idle_src = find_hero_portrait(cid, "idle")
        if idle_src is None:
            continue
        should_feather = (cid != "j_core")
        lock_center_only = (cid == "j_core")
        idle_img, ref_anchor = forge_aligned_animation_frame(idle_src, None, is_anchor=True, feather_bottom=should_feather)
        idle_out = ANDROID_DRAWABLE / f"bartender_{cid}_idle.webp"
        idle_img.save(idle_out, format="WEBP", quality=84, method=6)
        saved_poses = ["idle"]

        for pose in poses:
            if pose == "idle":
                continue
            p_src = find_hero_portrait(cid, pose)
            if p_src is not None:
                frame_img, _ = forge_aligned_animation_frame(p_src, ref_anchor, is_anchor=lock_center_only, feather_bottom=should_feather)
            else:
                frame_img = idle_img
            out_path = ANDROID_DRAWABLE / f"bartender_{cid}_{pose}.webp"
            frame_img.save(out_path, format="WEBP", quality=84, method=6)
            saved_poses.append(pose)

        manifest["characters"][cid] = {
            "poses": saved_poses,
            "supports_drink_slide": cid in ("chill", "unfiltered", "donut_dad"),
            "supports_manager_rant": cid == "karen",
            "is_hologram_core": cid == "j_core",
        }
        print(f"  -> Built {len(saved_poses)} aligned WebP animation frames for {cid}: {saved_poses}")

    # Foreground oak bar counter ledge & sliding whiskey glass prop
    make_bar_counter_ledge(720, 128).save(ANDROID_DRAWABLE / "bar_counter_ledge.webp", format="WEBP", quality=86, method=6)
    forge_whiskey_glass_prop(240).save(ANDROID_DRAWABLE / "prop_whiskey_glass.webp", format="WEBP", quality=88, method=6)

    # Save animation manifest to shared/assets/ and sync to android assets
    shared_manifest = REPO_ROOT / "shared" / "assets" / "bartender_animations.json"
    encoded = json.dumps(manifest, indent=2)
    shared_manifest.write_text(encoded, encoding="utf-8")
    (ANDROID_ASSETS / "bartender_animations.json").write_text(encoded, encoding="utf-8")
    print(f"  -> Synced animation manifest ({len(encoded)} bytes) + bar_counter_ledge.webp + prop_whiskey_glass.webp")



def sync_docs_web_assets():
    """Mirrors lightweight WebP animation frames, avatars, icons & shared content JSONs into docs/ for GitHub Pages."""
    docs_assets = REPO_ROOT / "docs" / "assets"
    docs_data = REPO_ROOT / "docs" / "data"
    docs_dialects = docs_data / "dialects"
    docs_prompts = docs_data / "character_prompts"
    for d in (docs_assets, docs_dialects, docs_prompts):
        d.mkdir(parents=True, exist_ok=True)

    # Copy lightweight WebP sprites, bar rail, whiskey prop, avatars, and key UI badges
    web_files = [
        "bar_counter_ledge.webp",
        "prop_whiskey_glass.webp",
        "ic_the_f_tap.png",
        "badge_the_cover.png",
    ]
    for p in sorted(ANDROID_DRAWABLE.iterdir()):
        if p.name.startswith(("bartender_", "avatar_")) or p.name in web_files:
            shutil.copy2(p, docs_assets / p.name)
        elif p.name.startswith("portrait_card_") and p.suffix == ".png":
            cid_stem = p.stem.replace("portrait_card_", "")
            shutil.copy2(p, docs_assets / f"card_{cid_stem}.png")

    # Save web-optimized WebP versions of heavy hero textures so GitHub Pages loads fast
    splash_src = ANDROID_DRAWABLE / "bg_tavern_splash.webp"
    if splash_src.exists():
        Image.open(splash_src).convert("RGB").save(docs_assets / "bg_tavern_splash.webp", format="WEBP", quality=76, method=6)
    masthead_src = ANDROID_DRAWABLE / "daily_masthead.webp"
    if masthead_src.exists():
        Image.open(masthead_src).convert("RGBA").save(docs_assets / "daily_masthead.webp", format="WEBP", quality=82, method=6)

    # Mirror shared content JSON packs
    for jf in SHARED_DIALECTS.glob("*.json"):
        shutil.copy2(jf, docs_dialects / jf.name)
    for pf in SHARED_PROMPTS.glob("*.json"):
        shutil.copy2(pf, docs_prompts / pf.name)
    anim_manifest = REPO_ROOT / "shared" / "assets" / "bartender_animations.json"
    if anim_manifest.exists():
        shutil.copy2(anim_manifest, docs_data / "bartender_animations.json")
    print("  -> Synced lightweight WebP sprites, avatars & shared content JSONs to docs/ for GitHub Pages")


def main():
    print("[build_assets] Building The F-Tap tavern UI & animation assets...")
    ensure_dirs()

    hero_icon = SHARED_ART / "app_icon_hero.png"
    if hero_icon.exists():
        print(f"  -> Loading master icon: {hero_icon.name}")
        icon_img = ImageOps.fit(Image.open(hero_icon).convert("RGBA"), (512, 512), Image.Resampling.LANCZOS)
    else:
        print("  -> Generating procedural fallback icon: The 'F' Tap")
        icon_img = make_f_tap_fallback_icon(512)
        icon_img.save(SHARED_PLACEHOLDERS / "app_icon_fallback.png")
    install_app_icons(icon_img)

    hero_splash = SHARED_ART / "tavern_splash_hero.png"
    if hero_splash.exists():
        print(f"  -> Loading backdrop: {hero_splash.name}")
        splash_img = ImageOps.fit(Image.open(hero_splash).convert("RGB"), (720, 1280), Image.Resampling.LANCZOS)
    else:
        print("  -> Generating procedural fallback splash: Dark Tavern")
        splash_img = make_splash_fallback(720, 1280)
        splash_img.save(SHARED_PLACEHOLDERS / "tavern_splash_fallback.png")
    splash_img.convert("RGB").save(ANDROID_DRAWABLE / "bg_tavern_splash.webp", format="WEBP", quality=86, method=6)
    (ANDROID_DRAWABLE / "bg_tavern_splash.png").unlink(missing_ok=True)

    # hardware
    make_the_cover_badge(512).save(ANDROID_DRAWABLE / "badge_the_cover.png")
    make_charred_oak(512, 512).save(ANDROID_DRAWABLE / "bg_charred_oak.png")
    make_worn_leather(640, 340).save(ANDROID_DRAWABLE / "panel_worn_leather.png")
    make_brass_button(560, 128, pressed=False).save(ANDROID_DRAWABLE / "btn_brass_normal.png")
    make_brass_button(560, 128, pressed=True).save(ANDROID_DRAWABLE / "btn_brass_pressed.png")
    make_toggle_assets()
    make_crumpled_paper(560, 360).save(ANDROID_DRAWABLE / "frame_crumpled_paper.png")

    # bouncer & OS hardware
    make_qs_monochrome_cover(96).save(ANDROID_DRAWABLE / "ic_qs_last_call.png")
    make_stat_monochrome_ftap(96).save(ANDROID_DRAWABLE / "ic_stat_ftap.png")
    make_color_notification_logo(icon_img, 192).save(ANDROID_DRAWABLE / "notif_logo_color.png")
    make_vip_rope_badge(192).save(ANDROID_DRAWABLE / "badge_vip_rope.png")
    make_safe_word_badge(192).save(ANDROID_DRAWABLE / "badge_safe_word.png")

    # alarm, sobriety lock, shame seal & barstool confessions hardware
    make_alarm_bell_badge(192).save(ANDROID_DRAWABLE / "badge_alarm_bell.png")
    make_sobriety_lock_badge(192).save(ANDROID_DRAWABLE / "badge_sobriety_lock.png")
    make_barstool_mic_badge(192).save(ANDROID_DRAWABLE / "badge_barstool_mic.png")
    make_shame_stamp_badge(192).save(ANDROID_DRAWABLE / "badge_shame_stamp.png")
    make_record_buttons(160)

    # reply combiner, wingman, slang scout & shade remote-reply hardware
    make_take_bullet_badge(192).save(ANDROID_DRAWABLE / "badge_take_bullet.png")
    make_wingman_badge(192).save(ANDROID_DRAWABLE / "badge_wingman.png")
    make_slang_radar_badge(192).save(ANDROID_DRAWABLE / "badge_slang_radar.png")
    make_remote_reply_badge(192).save(ANDROID_DRAWABLE / "badge_remote_reply.png")

    avatar_specs = [
        ("chill", (30, 56, 48)),
        ("karen", (98, 28, 42)),
        ("executive", (28, 40, 64)),
        ("unfiltered", (112, 44, 16)),
        ("holy_one", (156, 128, 56)),
        ("orange_barron", (154, 62, 24)),
        ("donut_dad", (166, 98, 34)),
        ("slim_lyricist", (38, 34, 44)),
        ("el_skater", (142, 34, 34)),
        ("b_mode", (24, 98, 92)),
        ("j_core", (16, 84, 112)),
    ]
    for cid, accent in avatar_specs:
        hero_src = find_hero_portrait(cid)
        if hero_src is not None:
            print(f"  -> Loading portrait for {cid}: {hero_src.name}")
        avatar_src = hero_src if hero_src is not None else (SHARED_ART / f"portrait_{cid}.png")
        make_circular_avatar(avatar_src, accent, size=192, full_frame=(cid in ("j_core", "b_mode"))).save(ANDROID_DRAWABLE / f"avatar_{cid}.png")
        make_portrait_card(hero_src, accent, width=360, height=420).save(ANDROID_DRAWABLE / f"portrait_card_{cid}.png")

    # The F-Tap Daily masthead, newsprint, trophy crests, TTS/Anti-Karen badges & 3D Complaint Bin
    hero_masthead = find_hero_asset("daily_masthead_hero")
    if hero_masthead is not None:
        print(f"  -> Loading masthead: {hero_masthead.name}")
        masthead_img = ImageOps.fit(
            Image.open(hero_masthead).convert("RGBA"), (960, 412), Image.Resampling.LANCZOS
        )
    else:
        print("  -> Generating procedural fallback masthead: The F-Tap Daily")
        masthead_img = make_daily_masthead_fallback(960, 412)
        masthead_img.save(SHARED_PLACEHOLDERS / "daily_masthead_fallback.png")
    masthead_img.convert("RGBA").save(ANDROID_DRAWABLE / "daily_masthead.webp", format="WEBP", quality=88, method=6)
    (ANDROID_DRAWABLE / "daily_masthead.png").unlink(missing_ok=True)

    make_daily_newsprint_bg(640, 420).save(ANDROID_DRAWABLE / "daily_newsprint_bg.png")

    trophy_specs = [
        ("unbroken_glass", "trophy_unbroken_glass"),
        ("velvet_vault", "trophy_velvet_vault"),
        ("iron_bell", "trophy_iron_bell"),
        ("anti_karen", "trophy_anti_karen"),
    ]
    for kind, stem in trophy_specs:
        hero_t = find_hero_asset(stem)
        if hero_t is not None:
            print(f"  -> Loading trophy crest: {hero_t.name}")
        make_trophy_crest(kind, hero_t, size=256).save(ANDROID_DRAWABLE / f"{stem}.png")

    make_tts_briefing_badge(192).save(ANDROID_DRAWABLE / "badge_tts_briefing.png")
    make_trophy_case_badge(192).save(ANDROID_DRAWABLE / "badge_trophy_case.png")
    make_anti_karen_eye_badge(192).save(ANDROID_DRAWABLE / "badge_anti_karen_eye.png")
    make_paper_crumple_sequence(256)
    make_trash_can_frames(256)

    # 3-Tier On-Device AI Switchboard hardware badges
    make_ai_switchboard_badge(192).save(ANDROID_DRAWABLE / "badge_ai_switchboard.png")
    make_chip_ai_badge(192).save(ANDROID_DRAWABLE / "badge_chip_ai.png")
    make_pc_bridge_badge(192).save(ANDROID_DRAWABLE / "badge_pc_bridge.png")
    make_core_engine_badge(192).save(ANDROID_DRAWABLE / "badge_core_engine.png")

    # Aligned Photorealistic Cutout Animation Frames + Bar Counter Ledge + Whiskey Slide Prop
    forge_bartender_animations()

    # Sync / regenerate all 11 dedicated 1,200+ line character catchphrase libraries
    char_lib_script = REPO_ROOT / "shared" / "scripts" / "build_character_libraries.py"
    if char_lib_script.exists():
        import importlib.util
        spec = importlib.util.spec_from_file_location("build_character_libraries", str(char_lib_script))
        if spec and spec.loader:
            mod = importlib.util.module_from_spec(spec)
            spec.loader.exec_module(mod)
            mod.main()

    sync_shared_json_to_android()
    sync_docs_web_assets()
    print("[build_assets] Asset build complete! Realistic transparent cutouts, Karen Manager rant sequence, WebP animations & all drawables synced.")


if __name__ == "__main__":
    main()
