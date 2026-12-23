#!/usr/bin/env python3
"""
THE F-TAP — Weekly Slang & Hashtag Scout (Phase 4)
Builds a lightweight (< 20KB) slang_ota.json for weekly OTA updates via GitHub Actions / Pages.
- Attempts lightweight public trending feed fetch when online (graceful offline fallback).
- Enforces Rule #1: Profanity stays wide open; blocks ONLY explicit hate speech & threats of violence.
"""

import json
import re
import urllib.request
from datetime import datetime, timezone
from pathlib import Path

OUT_PATH = Path(__file__).resolve().parents[1] / "assets" / "dialects" / "slang_ota.json"
MAX_BYTES = 20_480  # Keep OTA pack strictly under 20 KB

# Rule #1 narrow hard-line regexes ONLY (never censors everyday profanity)
HARD_LINE_PATTERNS = [
    re.compile(r"\b(white\s*power|heil\s*hitler|gas\s*the\s*jews|lynch\s*(them|him|her|all))\b", re.I),
    re.compile(r"\b(kill\s*all\s*(blacks|whites|jews|muslims|asians|immigrants|gays))\b", re.I),
    re.compile(r"\b(death\s*to\s*(blacks|whites|jews|muslims|asians|immigrants|gays))\b", re.I),
    re.compile(r"\b(go\s*kill\s*yourself|kys|slit\s*(your|their)\s*throat)\b", re.I),
]


def passes_rule_one(text: str) -> bool:
    if not text or not text.strip():
        return False
    return not any(p.search(text) for p in HARD_LINE_PATTERNS)


def fetch_public_trend_tags() -> list[str]:
    """Optional lightweight trend check with strict 4s timeout; falls back cleanly offline."""
    discovered = []
    urls = [
        "https://api.datamuse.com/words?ml=slang&max=8",
    ]
    for url in urls:
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "TheFTap-SlangScout/4.0"})
            with urllib.request.urlopen(req, timeout=4) as resp:
                payload = json.loads(resp.read().decode("utf-8", errors="ignore"))
                for item in payload:
                    word = re.sub(r"[^a-zA-Z0-9]", "", str(item.get("word", "")))
                    if 3 <= len(word) <= 18:
                        tag = f"#{word.lower()}"
                        if passes_rule_one(tag):
                            discovered.append(tag)
        except Exception:
            pass
    return discovered[:4]


def build_weekly_pack(allow_network: bool = True) -> dict:
    curated_tags = [
        "#cringyuncle",
        "#lastcall",
        "#crashout",
        "#zeroaura",
        "#barclosed",
        "#holdmydrink",
        "#cooked",
        "#delulu",
        "#notmycircus",
        "#takethebullet",
    ]
    live_tags = fetch_public_trend_tags() if allow_network else []
    merged_tags = []
    for t in curated_tags + live_tags:
        clean = t.strip()
        if clean and clean not in merged_tags and passes_rule_one(clean):
            merged_tags.append(clean)

    slang_injections = {
        "boomer": ["quit bellyaching", "horse shit", "grow a spine", "knock it off"],
        "genx": ["whatever", "not my circus", "cool story", "hard pass"],
        "millennial": ["zero bandwidth", "unhinged spiral", "dumpster fire", "main character syndrome"],
        "genz": ["crashing out", "cooked", "delulu", "doing too much", "diabolical", "caught in 4K"],
        "alpha": ["negative aura", "brainrot", "absolute L", "aura debt", "NPC behavior", "zero motion"],
    }

    bonus_unhinged = [
        "Sorry, had to bail my bartender out of an argument with a raccoon behind Wendy's.",
        "Can't text—currently mediating a parking-lot standoff between a Canada goose and a delivery guy.",
        "Phone's locked down while I wrestle a rogue folding chair in 60 km/h wind.",
    ]

    # Filter every entry strictly through Rule #1 (profanity passes, hard lines stripped)
    filtered_injections = {
        dialect: [s for s in phrases if passes_rule_one(s)]
        for dialect, phrases in slang_injections.items()
    }
    filtered_bonus = [b for b in bonus_unhinged if passes_rule_one(b)]

    week_num = int(datetime.now(timezone.utc).strftime("%Y%W"))
    pack = {
        "updated_utc": datetime.now(timezone.utc).isoformat(),
        "version": week_num,
        "profanity_allowed": True,
        "trending_hashtags": merged_tags[:16],
        "slang_injections": filtered_injections,
        "bonus_unhinged_excuses": filtered_bonus,
    }
    encoded = json.dumps(pack, indent=2).encode("utf-8")
    if len(encoded) > MAX_BYTES:
        raise ValueError(f"slang_ota.json exceeded {MAX_BYTES} bytes ({len(encoded)} bytes)")

    OUT_PATH.parent.mkdir(parents=True, exist_ok=True)
    OUT_PATH.write_bytes(encoded)
    print(f"[slang_scout] Wrote {OUT_PATH} ({len(encoded)} bytes, week v{week_num})")
    return pack


if __name__ == "__main__":
    build_weekly_pack(allow_network=False)
