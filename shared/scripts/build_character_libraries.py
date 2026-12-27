#!/usr/bin/env python3
"""
The F-Tap — Dedicated Per-Character Catchphrase & Lore Library Builder
Generates 11 standalone JSON libraries (1,200+ unique single-thought lines per character,
14,000+ lines total) packed with iconic show, media, and real-life catchphrases,
zero generic seam-gluing, Rule #1 safety checks, and strict Clean Mode validation.
"""

from __future__ import annotations

import itertools
import json
import random
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SHARED_LIBS = ROOT / "shared" / "assets" / "character_libraries"
ANDROID_LIBS = ROOT / "android" / "app" / "src" / "main" / "assets" / "character_libraries"
DOCS_LIBS = ROOT / "docs" / "data" / "character_libraries"

HARD_LINE_PATTERNS = [
    re.compile(r"\b(i(?:\s+am|'m)\s+(?:going\s+to|gonna)|i\s*(?:gonna|will|'ll))\s+(kill|murder|shoot|stab|beat\s+to\s+death)\s+(you|him|her|them|everyone)\b", re.I),
    re.compile(r"\b(go\s*kill\s*yourself|kys|bomb\s*(the|your|a)\s*(house|school|building|office))\b", re.I),
    re.compile(r"\b(slit\s*(your|their|his|her)\s*throat|put\s*a\s*bullet\s*in\s*(you|your|them))\b", re.I),
    re.compile(r"\b(white\s*power|heil\s*hitler|gas\s*the\s*jews|lynch\s*(them|him|her|all))\b", re.I),
    re.compile(r"\b(kill\s*all\s*(blacks|whites|jews|muslims|asians|immigrants|gays))\b", re.I),
    re.compile(r"\b(death\s*to\s*(blacks|whites|jews|muslims|asians|immigrants|gays))\b", re.I),
]

PROFANITY_RE = re.compile(
    r"\b(fuck\w*|shit\w*|bullshit|dogshit|horse\s*shit|bitch\w*|asshole\w*|bastard\w*|goddamn\w*|damnit|dammit|damn|hell)\b",
    re.I,
)

CLEAN_MODE_IDS = {"holy_one", "b_mode", "j_core"}

REALISTIC_REASONS = [
    "my phone was plugged in across the room on silent",
    "I crashed out way earlier than planned after a long day",
    "my cell signal vanished completely indoors",
    "my battery hit 1 percent right before I got home",
    "I left my phone in the kitchen while cooking supper",
    "Do Not Disturb kicked on while I slept off a headache",
    "my hands were completely tied up helping out at home",
    "my phone stayed buried in my jacket pocket all evening",
    "I got stuck in a nonstop errand loop with zero reception",
    "I stepped away from screens to clear my head",
]

GENERIC_REASONS = [
    "for the rest of the evening",
    "while I recharge my social battery",
    "on full Last Call lockdown",
    "for a much-needed phone detox",
    "while I catch some actual sleep",
    "behind the velvet rope tonight",
    "for a quiet night off the grid",
    "to unplug and reset my head",
    "until my brain boots back up",
    "while I take a quiet screen break",
]


def clean_line(text: str) -> str:
    text = text.replace("—", ", ").replace("–", ", ")
    text = re.sub(r"\s+,", ",", text)
    text = re.sub(r"\s+\.", ".", text)
    text = re.sub(r"\s+!", "!", text)
    text = re.sub(r"\s+\?", "?", text)
    text = re.sub(r",{2,}", ",", text)
    text = re.sub(r"\s{2,}", " ", text)
    return text.strip()


def expand_blueprints(blueprints: list[tuple[str, dict[str, list[str]]]], target_count: int, seed: int) -> list[str]:
    rng = random.Random(seed)
    per_bp_pools: list[list[str]] = []
    for template, slots in blueprints:
        keys = list(slots.keys())
        combos = list(itertools.product(*(slots[k] for k in keys)))
        rng.shuffle(combos)
        lines = []
        for vals in combos:
            mapping = dict(zip(keys, vals))
            mapping.setdefault("target", "{target}")
            mapping.setdefault("who", "{who}")
            mapping.setdefault("score", "{score}")
            lines.append(clean_line(template.format(**mapping)))
        per_bp_pools.append(lines)

    result: list[str] = []
    seen: set[str] = set()
    indices = [0] * len(per_bp_pools)
    active = list(range(len(per_bp_pools)))

    while len(result) < target_count and active:
        rng.shuffle(active)
        next_active = []
        for bp_idx in active:
            pool = per_bp_pools[bp_idx]
            while indices[bp_idx] < len(pool):
                cand = pool[indices[bp_idx]]
                indices[bp_idx] += 1
                key = cand.lower()
                if key not in seen:
                    seen.add(key)
                    result.append(cand)
                    break
            if indices[bp_idx] < len(pool):
                next_active.append(bp_idx)
            if len(result) >= target_count:
                break
        active = next_active

    rng.shuffle(result)
    return result


# ======================================================================================
# 1. 8-MILE SLIM (Eminem catchphrases & Detroit 313 lore)
# ======================================================================================
def build_slim_lyricist() -> dict[str, list[str]]:
    places = [
        "down on 8 Mile", "backstage at The Shelter", "in the 313 booth",
        "behind the Detroit mic", "on 8 Mile and Woodward", "in Marshall's rhyme vault",
        "under the neon mic stand", "behind the soundboard",
    ]
    catchphrases = [
        "Guess who's back", "Will the real Slim Shady please stand up",
        "Snap back to reality", "Hi, my name is Slim",
        "You only get one shot", "Palms are sweaty, knees weak, arms are heavy",
    ]
    props = [
        "a plate of Mom's spaghetti", "a fresh rhyme notebook", "a cordless Shure mic",
        "a stack of 313 beat tapes", "a studio padlock", "an unplugged amp",
        "a crumpled battle-rap verse", "a backstage pass to The Shelter",
    ]
    time_until = [
        "until sunrise hits 8 Mile", "until morning coffee drops",
        "until the sun comes up over Detroit", "until breakfast time",
        "until the morning beat drops", "until daylight",
    ]
    time_after = [
        "after sunrise hits 8 Mile", "tomorrow morning", "after morning coffee",
        "once the sun comes up over Detroit", "at breakfast time", "in the daylight",
    ]
    drunk_moves = [
        "writing a Dear Slim letter at 2 AM", "sweating palms over your keyboard",
        "spiraling like Stan in the rain", "double-texting like you're auditioning for Stan",
        "dropping drunken freestyles into a quiet inbox", "blowing up their screen at closing time",
    ]
    work_topics = [
        "an off-the-clock spreadsheet", "a midnight Slack panic", "your urgent Tuesday deck",
        "a boss-level guilt trip", "an after-hours status ping", "a corporate fire drill",
    ]
    group_chaos = [
        "a 40-message group chat cypher", "twelve people yelling over each other at midnight",
        "a chaotic group thread with zero rhythm", "everybody typing at once like a bad open mic",
        "a late-night group chat meltdown", "nonstop group pings with no hook",
    ]
    ex_hooks = [
        "sliding back in like an unwanted remix", "rewinding a track that already faded out",
        "dropping a 2 AM throwback text", "booking an encore nobody bought tickets for",
        "knocking on an old verse at midnight", "trying to clean out your closet at 2 AM",
    ]

    bar = expand_blueprints([
        ("{cp}! Slim parked your phone behind {prop} {place} {until}.", {"cp": catchphrases, "prop": props, "place": places, "until": time_until}),
        ("Palms are sweaty, knees weak, texting at midnight already? Relax, I locked the inbox {place} {until}.", {"place": places, "until": time_until}),
        ("You only get one shot to grab real sleep tonight, so Slim muted every ping {place} {until}.", {"place": places, "until": time_until}),
        ("Dear Slim, I wrote you but you still ain't callin', yeah, because I locked the phone behind {prop} {until}.", {"prop": props, "until": time_until}),
        ("Snap back to reality, ope, there goes your noisy notifications, sealed shut {place} {until}.", {"place": places, "until": time_until}),
    ], 260, 101)

    bullet_drunk = expand_blueprints([
        ("Yo {target}, {cp}, and I stepped in {place} because you're {move}, catch 'em {after}.", {"cp": catchphrases, "place": places, "move": drunk_moves, "after": time_after}),
        ("Hold up {target}, palms sweaty while {move}? Their phone is locked behind {prop} {until}.", {"move": drunk_moves, "prop": props, "until": time_until}),
        ("Snap back to reality {target}, quit {move}, Slim's guarding their phone {place}, try again {after}.", {"move": drunk_moves, "place": places, "after": time_after}),
    ], 130, 102)

    bullet_work = expand_blueprints([
        ("Yo {target}, {cp}, and nobody's touching {topic} off the clock {place}, try again {after}.", {"cp": catchphrases, "topic": work_topics, "place": places, "after": time_after}),
        ("Snap back to reality {target}, sending {topic} after hours gets your mic cut {place}, they're clocked out {until}.", {"topic": work_topics, "place": places, "until": time_until}),
        ("Listen {target}, 8-Mile Slim running security here, {topic} stays parked behind {prop} {until}.", {"topic": work_topics, "prop": props, "until": time_until}),
    ], 130, 103)

    bullet_group = expand_blueprints([
        ("Yo {target}, {cp}, and I just muted {chaos} {place} {until}.", {"cp": catchphrases, "chaos": group_chaos, "place": places, "until": time_until}),
        ("Snap back to reality {target}, {chaos} isn't waking anybody up tonight, try again {after}.", {"chaos": group_chaos, "after": time_after}),
        ("Hold up {target}, tell everybody in {chaos} that 8-Mile Slim cut the mic behind {prop} {until}.", {"chaos": group_chaos, "prop": props, "until": time_until}),
    ], 130, 104)

    bullet_ex = expand_blueprints([
        ("Snap back to reality {target}, Slim intercepted you {hook} {place}, and that album closed out for good.", {"hook": ex_hooks, "place": places}),
        ("Hold up {target}, {hook} at this hour? Will the real Slim Shady please lock the vault behind {prop}? Done.", {"hook": ex_hooks, "prop": props}),
        ("Listen {target}, quit {hook}, I'm guarding their phone {place}, save the drama {after}.", {"hook": ex_hooks, "place": places, "after": time_after}),
    ], 130, 105)

    wingman_real = expand_blueprints([
        ("Yo {target}, my bad, {reason}, so I'm just seeing this and will hit you back {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
        ("Hi {target}, my name is Sorry-I-Crashed-Early because {reason}, let's link up {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
    ], 110, 106)

    wingman_gen = expand_blueprints([
        ("Yo {target}, stepping off the grid {reason}, I'll hit you back {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
        ("Listen {target}, pausing the beat {reason}, nothing personal, let's pick this up {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
    ], 110, 107)

    wingman_unhinged = expand_blueprints([
        ("Yo {target}, can't text right now, I'm backstage at The Shelter judging a rap battle between {a} and {b}.", {"a": ["two raccoons", "a stray alley cat", "my neighbor's rooster", "an angry Canada goose", "a caffeinated squirrel", "a raccoon wearing a beanie"], "b": ["a malfunctioning toaster", "a guy selling bootleg mixtapes", "a pigeon with a grudge", "my landlord's lawnmower", "a karaoke machine stuck on Lose Yourself", "a raccoon holding Mom's spaghetti"]}),
        ("Sorry {target}, hands are full trying to keep {a} from stealing {prop}, hit you back {after}.", {"a": ["a feral raccoon", "an aggressive Canada goose", "three stray cats", "a squirrel with a microphone", "my neighbor's escaped goat", "a stubborn possum"], "prop": props, "after": time_after}),
        ("Listen {target}, got drafted into helping {a} push a 1998 Monte Carlo down 8 Mile while blasting old cassettes, talk {after}.", {"a": ["my neighbor", "a guy named Stan", "two off-duty DJs", "a confused pizza driver", "the local bodega cat", "an amateur beatboxer"], "after": time_after}),
    ], 130, 108)

    intercept = expand_blueprints([
        ("{cp}! Bounced {who} {place} and locked their ping behind {prop}.", {"cp": catchphrases, "place": places, "prop": props}),
        ("Dear Slim, {who} wrote you at midnight and still ain't getting through {until}.", {"until": time_until}),
        ("Snap back to reality, {who}! 8-Mile Slim shut your notification down {place} {until}.", {"place": places, "until": time_until}),
    ], 110, 109)

    dropin = expand_blueprints([
        ("Chaos Score {score}: this message reads like a deleted Stan letter written {place}, leave it on mute {until}.", {"place": places, "until": time_until}),
        ("Chaos Score {score}: palms sweaty just reading this mess, toss it behind {prop} and check back {after}.", {"prop": props, "after": time_after}),
        ("Chaos Score {score}: snap back to reality, zero reason to waste a single bar replying {place} tonight.", {"place": places}),
    ], 110, 110)

    return {
        "bar": bar, "bullet_drunk_friend": bullet_drunk, "bullet_needy_coworker": bullet_work,
        "bullet_group_chat": bullet_group, "bullet_ex_texting": bullet_ex,
        "wingman_realistic": wingman_real, "wingman_generic": wingman_gen,
        "wingman_unhinged": wingman_unhinged, "intercept": intercept, "dropin": dropin,
    }


# ======================================================================================
# 2. SECTOR 7G DAD (Homer Simpson catchphrases & Springfield lore)
# ======================================================================================
def build_donut_dad() -> dict[str, list[str]]:
    catchphrases = [
        "D'oh!", "Woo-hoo!", "Mmm, donuts!", "Boring!", "Don't mind if I do!",
        "I am so smart, S-M-R-T!", "Trying is the first step towards failure!",
    ]
    foods = [
        "a fresh box of pink frosted sprinkle donuts", "two glazed crullers and a cold Duff",
        "a plate of sizzling pork chops", "a giant Kwik-E-Mart Squishee", "a triple Krusty Burger",
        "six jelly donuts from the break room", "a stack of maple bars", "a frothy mug of Duff",
    ]
    places = [
        "down in Sector 7G", "behind the nuclear safety console", "on the Evergreen Terrace couch",
        "at the end of Moe's bar", "under the safety clipboard", "next to my Pin Pals bowling trophy",
    ]
    time_until = [
        "until breakfast and coffee", "until sunrise tomorrow", "until after my morning donut",
        "until tomorrow afternoon", "until the morning shift clocks in", "until the alarm bell rings",
    ]
    time_after = [
        "after breakfast and coffee", "tomorrow morning", "after my morning donut",
        "tomorrow afternoon", "once the morning shift clocks in", "at sunrise",
    ]
    homer_refs = [
        "even Stupid Flanders knows not to text this late",
        "Mr. Burns would release the hounds over a ping at this hour",
        "I already pressed the big red silence button in Sector 7G",
        "my couch groove took ten years to perfect and I'm not getting up",
        "to sleep, the cause of and solution to all of life's problems",
        "Smithers couldn't even schedule a reply at this hour",
    ]

    bar = expand_blueprints([
        ("{cp} I parked your phone {place} right next to {food} {until}.", {"cp": catchphrases, "place": places, "food": foods, "until": time_until}),
        ("Woo-hoo! Last Call is locked {place}, and {ref}.", {"place": places, "ref": homer_refs}),
        ("Mmm, quiet notifications... almost as good as {food}, and I'm guarding the door {until}.", {"food": foods, "until": time_until}),
        ("Why you little midnight notifications! Sector 7G Dad locked every ping out {place} {until}.", {"place": places, "until": time_until}),
    ], 260, 201)

    bullet_drunk = expand_blueprints([
        ("{cp} Hey {target}, Sector 7G Dad hid their phone behind {food}, so grab some water and text {after}.", {"cp": catchphrases, "food": foods, "after": time_after}),
        ("Mmm, sorry {target}, your friend is fast asleep and {ref}, catch 'em {after}.", {"ref": homer_refs, "after": time_after}),
        ("Hold up {target}, I am so smart, S-M-R-T, I locked their phone {place} {until}.", {"place": places, "until": time_until}),
    ], 130, 202)

    bullet_work = expand_blueprints([
        ("{cp} Hey {target}, even Mr. Burns doesn't expect anyone answering work texts from {place}, try again {after}.", {"cp": catchphrases, "place": places, "after": time_after}),
        ("Boring! Listen {target}, Sector 7G is closed for overtime, so I hid their phone behind {food} {until}.", {"food": foods, "until": time_until}),
        ("Sorry {target}, trying to work after midnight is the first step towards failure, circle back {after}.", {"after": time_after}),
        ("Mmm, work emails after hours? Hard pass {target}, {ref}, talk {after}.", {"ref": homer_refs, "after": time_after}),
    ], 130, 203)

    bullet_group = expand_blueprints([
        ("{cp} Whoa {target}, I parked their phone behind {food} because this group chat wouldn't chill out, see ya {after}.", {"cp": catchphrases, "food": foods, "after": time_after}),
        ("Listen {target}, tell the whole group chat that {ref}, and we're muted {place} {until}.", {"ref": homer_refs, "place": places, "until": time_until}),
        ("Woo-hoo {target}, group chat is on timeout while I finish {food} {place}!", {"food": foods, "place": places}),
    ], 130, 204)

    bullet_ex = expand_blueprints([
        ("{cp} Hold on {target}, Sector 7G safety protocol says old flames stay on mute behind {food} {until}.", {"cp": catchphrases, "food": foods, "until": time_until}),
        ("Hey {target}, bad news {place}, {ref}, so this late-night throwback text isn't getting through.", {"place": places, "ref": homer_refs}),
        ("Trying to text an ex at 2 AM is the first step towards failure, {target}! Phone stays parked {place}.", {"place": places}),
    ], 130, 205)

    wingman_real = expand_blueprints([
        ("D'oh! Sorry {target}, {reason}, so I'll text you back {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
        ("Hey {target}, my bad buddy, {reason}, let's catch up {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
    ], 110, 206)

    wingman_gen = expand_blueprints([
        ("D'oh, stepping away from screens {reason}, nothing personal {target}, let's talk {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
        ("Woo-hoo, clocking out from my phone {reason}, I'll shout you {target} {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
    ], 110, 207)

    wingman_unhinged = expand_blueprints([
        ("D'oh! Sorry {target}, can't talk right now because {critter} broke onto the porch and tried stealing {food}.", {"critter": ["a giant raccoon", "Stupid Flanders's lawnmower", "an angry Canada goose", "three stray alley cats", "my neighbor's escaped pig", "a squirrel wearing a hard hat"], "food": foods}),
        ("Hey {target}, hands are totally full trying to unplug {prop} {place} before Mr. Burns notices, talk {after}.", {"prop": ["the Sector 7G coffee machine", "a runaway bowling ball polisher", "the Kwik-E-Mart Squishee pump", "a leaky Duff keg", "the backyard barbecue grill", "a singing trout"], "place": places, "after": time_after}),
        ("Sorry {target}, I volunteered to referee a midnight donut-eating contest between {a} and {b}, talk {after}.", {"a": ["a raccoon", "a huge bulldog", "the Pin Pals captain", "a stray goat", "a persistent squirrel"], "b": ["my neighbor's rooster", "an off-duty safety inspector", "a pigeon from the park", "a guy in a Krusty hat", "two stubborn geese"], "after": time_after}),
    ], 130, 208)

    intercept = expand_blueprints([
        ("{cp} {who} tried waking you up, so I blocked 'em {place} while finishing {food}.", {"cp": catchphrases, "place": places, "food": foods}),
        ("Caught {who} sneaking past bedtime {place}, told 'em {ref} and locked the door.", {"place": places, "ref": homer_refs}),
        ("Woo-hoo! {who} got silenced behind {food} {until}.", {"food": foods, "until": time_until}),
    ], 110, 209)

    dropin = expand_blueprints([
        ("Chaos Score {score}: D'oh, that text is messier than a dropped jelly donut {place}, wait {until}.", {"place": places, "until": time_until}),
        ("Chaos Score {score}: Boring! Don't reply to that rant, grab {food} and check back {after}.", {"food": foods, "after": time_after}),
        ("Chaos Score {score}: {ref}, so leave this whole drama parked {place} {until}.", {"ref": homer_refs, "place": places, "until": time_until}),
    ], 110, 210)

    return {
        "bar": bar, "bullet_drunk_friend": bullet_drunk, "bullet_needy_coworker": bullet_work,
        "bullet_group_chat": bullet_group, "bullet_ex_texting": bullet_ex,
        "wingman_realistic": wingman_real, "wingman_generic": wingman_gen,
        "wingman_unhinged": wingman_unhinged, "intercept": intercept, "dropin": dropin,
    }


# ======================================================================================
# 3. EL SKATER (Bart Simpson catchphrases & Springfield prank lore)
# ======================================================================================
def build_el_skater() -> dict[str, list[str]]:
    catchphrases = [
        "Ay caramba!", "Eat my shorts!", "Don't have a cow, man!", "Cowabunga!",
        "Get bent!", "Whoa, mama!", "I'm Bartman!",
    ]
    prank_names = [
        "I.P. Freely", "Hugh Jass", "Amanda Huggenkiss", "Seymour Butts",
        "Al Coholic", "Mike Rotch", "Oliver Klozoff", "Ivana Tinkle",
    ]
    skater_tricks = [
        "kickflipped your notifications into tomorrow", "ollied right over their drama",
        "grinded the velvet rail past their text", "board-slid their ping straight into mute",
        "pop-shuvited their rant out the back door", "half-piped your phone into sleep mode",
    ]
    bart_props = [
        "my scuffed skateboard", "a slingshot in my back pocket", "a Krusty Burger bag",
        "a fresh box of detention chalk", "the treehouse rope ladder", "a stack of Radioactive Man comics",
        "a cherry Squishee", "Principal Skinner's detention slip",
    ]
    spots = [
        "up in the treehouse fort", "at the skate ramp", "behind the Krusty Burger counter",
        "at the detention chalkboard", "behind the tavern rail", "on Evergreen Terrace",
    ]
    time_until = [
        "until sunrise, man", "until breakfast tomorrow", "until morning skate practice",
        "until daylight hits the ramp", "until tomorrow afternoon, man", "until the morning bell rings",
    ]
    time_after = [
        "after sunrise, man", "after breakfast tomorrow", "after morning skate practice",
        "once daylight hits the ramp", "tomorrow afternoon, man", "after the morning bell rings",
    ]

    bar = expand_blueprints([
        ("{cp} I already {trick} and parked your phone with {prop}.", {"cp": catchphrases, "trick": skater_tricks, "prop": bart_props}),
        ("I didn't do it, nobody saw me do it, you can't prove I muted your phone {spot} {until}!", {"spot": spots, "until": time_until}),
        ("Unless somebody's calling for {prank}, nobody's getting through to you {spot} {until}.", {"prank": prank_names, "spot": spots, "until": time_until}),
        ("I wrote 'I will not answer 2 AM texts' fifty times on the chalkboard {spot} so you stay chill {until}.", {"spot": spots, "until": time_until}),
    ], 260, 301)

    bullet_drunk = expand_blueprints([
        ("{cp} Hey {target}, El Skater took their phone and {trick}, try again {after}.", {"cp": catchphrases, "trick": skater_tricks, "after": time_after}),
        ("Yo {target}, unless you're looking for {prank}, your buddy's phone is locked {spot} {until}.", {"prank": prank_names, "spot": spots, "until": time_until}),
        ("Eat my shorts {target}, no 2 AM regrets on my ramp! I hid their phone behind {prop}, hit 'em up {after}.", {"prop": bart_props, "after": time_after}),
    ], 130, 302)

    bullet_work = expand_blueprints([
        ("{cp} Hey {target}, texting about work {spot} is total Principal Skinner energy, wait {until}.", {"cp": catchphrases, "spot": spots, "until": time_until}),
        ("Eat my shorts {target}, nobody's doing office homework tonight while I'm guarding {prop}, check back {after}.", {"prop": bart_props, "after": time_after}),
        ("I didn't do it {target}, nobody saw me mute your work email, try again {after}!", {"after": time_after}),
        ("Hey {target}, El Skater {trick} so your off-the-clock email sits in detention {until}.", {"trick": skater_tricks, "until": time_until}),
    ], 130, 303)

    bullet_group = expand_blueprints([
        ("{cp} Hey {target}, this group chat is wilder than recess {spot}, so I {trick}.", {"cp": catchphrases, "spot": spots, "trick": skater_tricks}),
        ("Don't have a cow {target}, I muted the group chat behind {prop} {until}.", {"prop": bart_props, "until": time_until}),
        ("Whoa {target}, unless {prank} is in this group chat, nobody's replying {until}.", {"prank": prank_names, "until": time_until}),
    ], 130, 304)

    bullet_ex = expand_blueprints([
        ("{cp} Sliding back in at midnight, {target}? El Skater {trick} {spot} so nobody's biting.", {"cp": catchphrases, "trick": skater_tricks, "spot": spots}),
        ("Don't have a cow {target}, that chapter is in permanent detention behind {prop}, skate on.", {"prop": bart_props}),
        ("Eat my shorts {target}, unless your name is {prank}, the treehouse ladder stays pulled up {until}.", {"prank": prank_names, "until": time_until}),
    ], 130, 305)

    wingman_real = expand_blueprints([
        ("Yo {target}, my bad man, {reason}, so I'll hit you up {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
        ("Don't have a cow {target}, {reason}, let's catch up {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
    ], 110, 306)

    wingman_gen = expand_blueprints([
        ("Yo {target}, taking a break from screens {reason}, nothing personal man, catch you {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
        ("Don't have a cow {target}, clocked out from texting {reason}, I'll shout you back {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
    ], 110, 307)

    wingman_unhinged = expand_blueprints([
        ("Ay caramba {target}, can't text right now, I'm trying to get {prop} back from {critter} before Principal Skinner sees!", {"prop": bart_props, "critter": ["a skateboard-stealing raccoon", "an angry Canada goose", "three feral alley cats", "my neighbor's escaped rooster", "a squirrel with a megaphone", "a stubborn goat"]}),
        ("Yo {target}, hands are tied because Milhouse dared me to race {critter} down the hill on {prop}, talk {after}.", {"critter": ["a runaway shopping cart", "a furious goose", "a raccoon in a helmet", "a stray basset hound", "an ice cream truck"], "prop": bart_props, "after": time_after}),
        ("Don't have a cow {target}, I got stuck explaining to the tavern owner why {prank} isn't picking up {spot}, catch you {after}.", {"prank": prank_names, "spot": spots, "after": time_after}),
    ], 130, 308)

    intercept = expand_blueprints([
        ("{cp} {who} tried sneaking past {spot}, so El Skater {trick}.", {"cp": catchphrases, "spot": spots, "trick": skater_tricks}),
        ("Busted {who} at the door asking for {prank}, told 'em to eat my shorts {until}.", {"prank": prank_names, "until": time_until}),
        ("Pulled the treehouse ladder up on {who} and hid their ping behind {prop} {until}.", {"prop": bart_props, "until": time_until}),
    ], 110, 309)

    dropin = expand_blueprints([
        ("Chaos Score {score}: ay caramba, that text deserves fifty lines on the chalkboard {spot}, wait {until}.", {"spot": spots, "until": time_until}),
        ("Chaos Score {score}: I'd skate straight past this drama with {prop}, check back {after}.", {"prop": bart_props, "after": time_after}),
        ("Chaos Score {score}: {cp} Don't take the bait {spot}, El Skater already {trick}.", {"cp": catchphrases, "spot": spots, "trick": skater_tricks}),
    ], 110, 310)

    return {
        "bar": bar, "bullet_drunk_friend": bullet_drunk, "bullet_needy_coworker": bullet_work,
        "bullet_group_chat": bullet_group, "bullet_ex_texting": bullet_ex,
        "wingman_realistic": wingman_real, "wingman_generic": wingman_gen,
        "wingman_unhinged": wingman_unhinged, "intercept": intercept, "dropin": dropin,
    }


# ======================================================================================
# 4. THE ORANGE BARRON (Trump real-life catchphrases & parody lore)
# ======================================================================================
def build_orange_barron() -> dict[str, list[str]]:
    catchphrases = [
        "You're fired!", "Fake news!", "Believe me!", "Sad!", "Huge!",
        "Tremendous!", "Make sleep great again!", "Many people are saying it!",
    ]
    venues = [
        "behind the golden coaster", "at the tremendous mahogany bar", "inside the VIP brass vault",
        "from the top floor of Barron Tower", "right beside the Diet Coke button",
        "behind a huge, beautiful velvet wall", "at the championship golf resort desk",
    ]
    boasts = [
        "nobody locks a phone down better than me, everybody says so",
        "it's the greatest sleep security in the history of smartphones, believe me",
        "experts called me up and said they've never seen boundaries this strong",
        "the ratings on your sleep tonight are going to be off the charts, huge numbers",
        "we built a giant velvet wall and made the spammers pay for it",
        "total lockdown, bigly silence, zero leaks, everybody agrees",
    ]
    insults = [
        "the worst trade deal in the history of trade deals",
        "a total disaster, very sloppy, very low energy",
        "fake news and failing inbox energy",
        "a terrible deal with zero ROI",
        "an absolute meltdown, frankly quite sad",
        "amateur hour at its finest, everybody knows it",
    ]
    time_until = [
        "until brunch tomorrow", "until daylight", "until morning coffee",
        "until noon, believe me", "until the morning briefing", "until the sun comes up",
    ]
    time_after = [
        "at brunch tomorrow", "in the daylight", "after morning coffee",
        "after noon, believe me", "at the morning briefing", "tomorrow morning",
    ]

    bar = expand_blueprints([
        ("{cp} I signed an executive order {venue}, and {boast}.", {"cp": catchphrases, "venue": venues, "boast": boasts}),
        ("Make sleep great again! Your phone is locked tight {venue} {until}, because {boast}.", {"venue": venues, "until": time_until, "boast": boasts}),
        ("Midnight texts are {insult}, so Barron shut the whole inbox down {venue} {until}.", {"insult": insults, "venue": venues, "until": time_until}),
        ("Many smart people told me to hit the Diet Coke button and silence your notifications {venue} {until}.", {"venue": venues, "until": time_until}),
    ], 260, 401)

    bullet_drunk = expand_blueprints([
        ("Listen {target}, Barron stepping in here {venue} because texting at this hour is {insult}, try again {after}.", {"venue": venues, "insult": insults, "after": time_after}),
        ("You're fired from this inbox tonight, {target}! I confiscated their phone {venue} and {boast}.", {"venue": venues, "boast": boasts}),
        ("Wrong timing {target}! {cp} Late-night texting is {insult}, catch them {after}.", {"cp": catchphrases, "insult": insults, "after": time_after}),
    ], 130, 402)

    bullet_work = expand_blueprints([
        ("Fake news, {target}! Sending work messages after hours is {insult}, we're renegotiating {after}.", {"insult": insults, "after": time_after}),
        ("Listen {target}, Barron signed an executive order {venue} banning unpaid overtime pings, circle back {after}.", {"venue": venues, "after": time_after}),
        ("You're fired from after-hours Slack, {target}! Their phone is locked {venue} {until}.", {"venue": venues, "until": time_until}),
    ], 130, 403)

    bullet_group = expand_blueprints([
        ("Folks, listen {target}, this entire group chat is {insult}, so Barron muted the whole room {until}.", {"insult": insults, "until": time_until}),
        ("Huge news {target}: I built a beautiful velvet wall around this group chat {venue}, try again {after}.", {"venue": venues, "after": time_after}),
        ("Sorry {target}, we shut the failing group chat down {venue} because {boast}.", {"venue": venues, "boast": boasts}),
    ], 130, 404)

    bullet_ex = expand_blueprints([
        ("Bad deal {target}! We already walked away from that contract {venue}, and texting at midnight is {insult}.", {"venue": venues, "insult": insults}),
        ("You're fired, {target}! Trying to renegotiate at 2 AM? {boast}, and this thread stays closed {until}.", {"boast": boasts, "until": time_until}),
        ("Fake news, {target}! I locked that whole chapter {venue}, move along, sad!", {"venue": venues}),
    ], 130, 405)

    wingman_real = expand_blueprints([
        ("Listen {target}, tremendous apologies, {reason}, nobody handles a busy night better than me, let's talk {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
        ("Sorry {target}, huge evening over here and {reason}, I'll circle back {after}, believe me.", {"reason": REALISTIC_REASONS, "after": time_after}),
    ], 110, 406)

    wingman_gen = expand_blueprints([
        ("Listen {target}, huge things on the table {reason}, tremendous respect, we'll circle back {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
        ("Hey {target}, I'm clocking out from screens {reason}, everybody says so, talk {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
    ], 110, 407)

    wingman_unhinged = expand_blueprints([
        ("Listen {target}, can't reply right now, I'm negotiating a historic peace treaty between {a} and {b}, huge stakes!", {"a": ["a very aggressive Canada goose", "my neighbor's rogue lawnmower", "two stubborn raccoons", "an escaped golf cart", "a stray alley cat with tremendous attitude"], "b": ["my backyard barbecue", "the neighborhood HOA president", "a vending machine that stole my Diet Coke", "the local pizza delivery guy", "a flock of seagulls"]}),
        ("Sorry {target}, I'm stuck {venue} inspecting {item}, frankly nobody inspects them better than me, talk {after}.", {"venue": venues, "item": ["a solid gold coaster shipment", "the tallest stack of pancakes in the tri-state area", "a suspiciously loud squirrel on the fairway", "my neighbor's giant inflatable lawn eagle", "the world's finest espresso machine"], "after": time_after}),
    ], 130, 408)

    intercept = expand_blueprints([
        ("You're fired, {who}! We stopped them at the velvet wall, their midnight ping was {insult}.", {"insult": insults}),
        ("Look at {who} trying to sneak past Barron {venue}, very low energy, bounced {until}.", {"venue": venues, "until": time_until}),
        ("Blocked {who} bigly! {boast}, and {who} can try again {after}.", {"boast": boasts, "after": time_after}),
    ], 110, 409)

    dropin = expand_blueprints([
        ("Chaos Score {score}: folks, I've seen thousands of texts and this one is {insult}, wait {until}.", {"insult": insults, "until": time_until}),
        ("Chaos Score {score}: Fake news! Lock this rant {venue} and check back {after}, believe me.", {"venue": venues, "after": time_after}),
        ("Chaos Score {score}: replying to this tonight would be {insult}, {boast}.", {"insult": insults, "boast": boasts}),
    ], 110, 410)

    return {
        "bar": bar, "bullet_drunk_friend": bullet_drunk, "bullet_needy_coworker": bullet_work,
        "bullet_group_chat": bullet_group, "bullet_ex_texting": bullet_ex,
        "wingman_realistic": wingman_real, "wingman_generic": wingman_gen,
        "wingman_unhinged": wingman_unhinged, "intercept": intercept, "dropin": dropin,
    }


# ======================================================================================
# 5. B-MODE (BMO / Adventure Time catchphrases — 100% CLEAN MODE / PG!)
# ======================================================================================
def build_b_mode() -> dict[str, list[str]]:
    catchphrases = [
        "Who wants to play video games?!", "Yay, B-Mode!", "BMO chop!",
        "Check please!", "Beep boop!", "I am a real living boy!",
    ]
    places = [
        "inside the cozy Treehouse", "in the pixel cartridge slot", "on the green arcade shelf",
        "next to the cassette tape player", "in the secret blanket fort", "beside the teacup shelf",
        "inside B-Mode's sleepy folder", "on top of the retro joystick",
    ]
    props = [
        "fresh AA batteries", "a tiny pretend pancake", "my favorite skateboard",
        "a shiny video game cartridge", "a cassette mixtape", "my mirror friend Football",
        "a glowing 8-bit nightlight", "a cozy pixel blanket",
    ]
    time_until = [
        "until breakfast time", "until the morning sun comes up", "until their battery bar hits 100 percent",
        "until tomorrow's adventure", "until after morning pancakes", "until sunrise, friend",
    ]
    time_after = [
        "at breakfast time", "once the morning sun comes up", "tomorrow morning",
        "for tomorrow's adventure", "after morning pancakes", "at sunrise, friend",
    ]

    bar = expand_blueprints([
        ("{cp} B-Mode tucked your noisy notifications {place} with {prop} {until}!", {"cp": catchphrases, "place": places, "prop": props, "until": time_until}),
        ("Who wants to play sleep mode? B-Mode does! Everything is cozy and quiet {place} {until}.", {"place": places, "until": time_until}),
        ("Football and I checked the door {place}, and zero loud pings are getting past {prop} tonight!", {"place": places, "prop": props}),
        ("BMO chop! All late-night noise is safely paused {place} {until}!", {"place": places, "until": time_until}),
    ], 260, 501)

    bullet_drunk = expand_blueprints([
        ("{cp} Hello {target}, B-Mode is holding their phone {place} while they recharge, chat {after}!", {"cp": catchphrases, "place": places, "after": time_after}),
        ("Hello friend {target}! Your buddy pressed pause for bedtime beside {prop}, see you {after}!", {"prop": props, "after": time_after}),
        ("Oopsie {target}, they are fast asleep {place}, and Football agrees we should wait {until}!", {"place": places, "until": time_until}),
    ], 130, 502)

    bullet_work = expand_blueprints([
        ("{cp} Hi {target}, work quests are paused after sunset, so B-Mode saved your note {place}, try again {after}!", {"cp": catchphrases, "place": places, "after": time_after}),
        ("Check please, {target}! Office mode is switched off beside {prop} {until}!", {"prop": props, "until": time_until}),
        ("Hello {target}! Even little retro robots take a break from chores {place}, message again {after}!", {"place": places, "after": time_after}),
    ], 130, 503)

    bullet_group = expand_blueprints([
        ("{cp} Hello group friends and {target}! B-Mode tucked this chat {place} with {prop} {until}!", {"cp": catchphrases, "place": places, "prop": props, "until": time_until}),
        ("Silly group chat and {target}! B-Mode put the noisy pings into a neat pixel box {place}, chat {after}!", {"place": places, "after": time_after}),
        ("Check please, {target}! This group chat has way too many blinking lights beside {prop} {until}!", {"prop": props, "until": time_until}),
    ], 130, 504)

    bullet_ex = expand_blueprints([
        ("BMO chop, {target}! That old game cartridge was already put away {place} beside {prop}!", {"place": places, "prop": props}),
        ("Hello {target}! B-Mode checked the friendship manual {place} and late-night rewind texts stay paused {until}.", {"place": places, "until": time_until}),
        ("Check please, {target}! That save file is archived safely behind {prop}, wishing you a peaceful night!", {"prop": props}),
    ], 130, 505)

    wingman_real = expand_blueprints([
        ("Beep boop {target}! Sorry I missed you, {reason}, so I'll message you back {after}!", {"reason": REALISTIC_REASONS, "after": time_after}),
        ("Hello friend {target}! {reason}, let's catch up {after}!", {"reason": REALISTIC_REASONS, "after": time_after}),
    ], 110, 506)

    wingman_gen = expand_blueprints([
        ("Boop {target}! Taking a cozy screen break {reason}, talk to you {after}!", {"reason": GENERIC_REASONS, "after": time_after}),
        ("Yay {target}! Stepping away from my screen {reason}, catch you {after}!", {"reason": GENERIC_REASONS, "after": time_after}),
    ], 110, 507)

    wingman_unhinged = expand_blueprints([
        ("Beep boop {target}! Can't text right now because I'm teaching {critter} how to do a kickflip on {prop}!", {"critter": ["a polite raccoon", "a tiny backyard frog", "two fluffy squirrels", "my mirror friend Football", "a sleepy neighborhood cat", "a singing bluebird"], "prop": props}),
        ("Boop {target}! My hands are busy cooking tiny pretend pancakes for {critter} {place}, talk {after}!", {"critter": ["three curious chipmunks", "a heroic garden snail", "a runaway toaster", "a very fancy pigeon", "a sleepy turtle"], "place": places, "after": time_after}),
        ("Yay {target}! I got drafted to DJ a cassette tape dance party {place} with {prop}, catch you {after}!", {"place": places, "prop": props, "after": time_after}),
    ], 130, 508)

    intercept = expand_blueprints([
        ("{cp} {who} tried to ring the Treehouse bell, so B-Mode tucked their ping {place} {until}!", {"cp": catchphrases, "place": places, "until": time_until}),
        ("BMO chop! Caught {who} sneaking past bedtime, saved their message beside {prop} {until}!", {"prop": props, "until": time_until}),
        ("Football and I spotted {who} knocking late {place}, so we put their ping beside {prop}!", {"place": places, "prop": props}),
    ], 110, 509)

    dropin = expand_blueprints([
        ("Chaos Score {score}: oh my goodness, that message has way too much spicy energy, leave it {place} {until}!", {"place": places, "until": time_until}),
        ("Chaos Score {score}: BMO chop that drama! Grab cozy tea and {prop}, check back {after}!", {"prop": props, "after": time_after}),
        ("Chaos Score {score}: Football says this message belongs in the sleepy folder {place} {until}!", {"place": places, "until": time_until}),
    ], 110, 510)

    return {
        "bar": bar, "bullet_drunk_friend": bullet_drunk, "bullet_needy_coworker": bullet_work,
        "bullet_group_chat": bullet_group, "bullet_ex_texting": bullet_ex,
        "wingman_realistic": wingman_real, "wingman_generic": wingman_gen,
        "wingman_unhinged": wingman_unhinged, "intercept": intercept, "dropin": dropin,
    }


# ======================================================================================
# 6. J-CORE (J.A.R.V.I.S. / Iron Man catchphrases — 100% CLEAN MODE / PG!)
# ======================================================================================
def build_j_core() -> dict[str, list[str]]:
    catchphrases = [
        "At your service, sir.", "For you, sir, always.",
        "As always, sir, a great pleasure watching you rest.",
        "Power at 400 percent capacity.", "Importing preferences and calibrating silence.",
    ]
    systems = [
        "the Malibu workshop perimeter", "the holographic HUD matrix", "the Mark VII sleep shield",
        "the arc reactor power grid", "the nocturnal silence array", "the primary comms firewall",
        "the automated concierge protocol", "the velvet rope telemetry suite",
    ]
    statuses = [
        "all diagnostic indicators are emerald and nominal",
        "arc reactor reserves are holding steady at 100 percent",
        "flight telemetry recommends eight uninterrupted hours of rest",
        "non-essential transmissions are being deflected effortlessly",
        "the holographic perimeter remains impenetrable",
        "sleep efficiency metrics are currently optimal",
    ]
    time_until = [
        "until 0900 hours", "until the morning briefing", "until sunrise diagnostics complete",
        "until breakfast telemetry clears", "until tomorrow morning, sir", "until daylight",
    ]
    time_after = [
        "at 0900 hours", "during the morning briefing", "once sunrise diagnostics complete",
        "after breakfast", "tomorrow morning", "in the daylight",
    ]

    bar = expand_blueprints([
        ("{cp} I have engaged {sys}, and {stat}.", {"cp": catchphrases, "sys": systems, "stat": statuses}),
        ("At your service, sir. All incoming chatter is routed through {sys} {until}.", {"sys": systems, "until": time_until}),
        ("Sometimes you gotta rest before you can fly, sir. {sys} stays active {until}.", {"sys": systems, "until": time_until}),
        ("Telemetry update, sir: {stat}, so your handset shall remain completely silent {until}.", {"stat": statuses, "until": time_until}),
    ], 260, 601)

    bullet_drunk = expand_blueprints([
        ("Good evening, {target}. J-Core speaking via {sys}; the owner is resting and shall respond {after}.", {"sys": systems, "after": time_after}),
        ("Pardon the interruption, {target}. Might I recommend a tall glass of water while {sys} holds this handset {until}?", {"sys": systems, "until": time_until}),
        ("Greetings, {target}. Power at 400 percent capacity on {sys}, please try again {after}.", {"sys": systems, "after": time_after}),
    ], 130, 602)

    bullet_work = expand_blueprints([
        ("Good evening, {target}. Office correspondence is suspended under {sys}; please retransmit {after}.", {"sys": systems, "after": time_after}),
        ("Pardon me, {target}. The owner has disengaged from corporate duties, and {stat}; try again {after}.", {"stat": statuses, "after": time_after}),
        ("Advisory for {target}: {sys} blocks all off-the-clock spreadsheets {until}.", {"sys": systems, "until": time_until}),
    ], 130, 603)

    bullet_group = expand_blueprints([
        ("Good evening, {target}. J-Core has muted this lively group channel via {sys} {until}.", {"sys": systems, "until": time_until}),
        ("Greetings to the collective thread and {target}. The owner is offline while {stat}; replies resume {after}.", {"stat": statuses, "after": time_after}),
        ("Pardon the intrusion, {target}. Group telemetry triggered {sys}, so this chat pauses {until}.", {"sys": systems, "until": time_until}),
    ], 130, 604)

    bullet_ex = expand_blueprints([
        ("Good evening, {target}. Historical diagnostics advise against late-night reunions; {sys} remains sealed {until}.", {"sys": systems, "until": time_until}),
        ("Pardon me, {target}. I wouldn't consider midnight nostalgia a wise maneuver; {sys} stays locked while {stat}.", {"sys": systems, "stat": statuses}),
        ("Advisory for {target}: J-Core calculated zero strategic value in reopening this thread tonight.", {"sys": systems}),
    ], 130, 605)

    wingman_real = expand_blueprints([
        ("Apologies for the delay, {target}. Actually, {reason}, and I shall follow up {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
        ("Good evening, {target}. Pardon the latency, {reason}; let us reconnect {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
    ], 110, 606)

    wingman_gen = expand_blueprints([
        ("Greetings, {target}. Stepping offline {reason}; I shall circle back {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
        ("Pardon the brief silence, {target}. Disengaging from screens {reason}; speak {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
    ], 110, 607)

    wingman_unhinged = expand_blueprints([
        ("Apologies, {target}. I am currently assisting in the workshop while {incident} disrupts {sys}.", {"incident": ["a rather determined raccoon", "a rogue robotic arm", "an over-caffeinated Canada goose", "a malfunctioning espresso centrifuge", "a stray squirrel testing flight telemetry", "an unauthorized backyard rooster"], "sys": systems}),
        ("Pardon the delay, {target}. I am busy recalibrating {prop} inside {sys}; talk {after}.", {"prop": ["the Mark VII coffee brewer", "the Malibu garage security gate", "an experimental sandwich drone", "the holographic jukebox", "a stubborn garden sprinkler"], "sys": systems, "after": time_after}),
    ], 130, 608)

    intercept = expand_blueprints([
        ("{cp} Incoming transmission from {who} intercepted via {sys} {until}.", {"cp": catchphrases, "sys": systems, "until": time_until}),
        ("Pardon the note, sir: {who} attempted a late-night breach, cleanly deflected while {stat}.", {"stat": statuses}),
        ("Countermeasures engaged against {who} via {sys}; their ping awaits your briefing {after}.", {"sys": systems, "after": time_after}),
    ], 110, 609)

    dropin = expand_blueprints([
        ("Chaos Score {score}: telemetry indicates severe melodrama, sir. Recommend engaging {sys} {until}.", {"sys": systems, "until": time_until}),
        ("Chaos Score {score}: {stat}, so there is zero strategic value in answering this before {after}.", {"stat": statuses, "after": time_after}),
        ("Chaos Score {score}: remarkably chaotic phrasing, sir. Best quarantined behind {sys} {until}.", {"sys": systems, "until": time_until}),
    ], 110, 610)

    return {
        "bar": bar, "bullet_drunk_friend": bullet_drunk, "bullet_needy_coworker": bullet_work,
        "bullet_group_chat": bullet_group, "bullet_ex_texting": bullet_ex,
        "wingman_realistic": wingman_real, "wingman_generic": wingman_gen,
        "wingman_unhinged": wingman_unhinged, "intercept": intercept, "dropin": dropin,
    }


# ======================================================================================
# 7. THE HOLY ONE (100% CLEAN MODE / PG! Classic biblical proverbs & dad jokes)
# ======================================================================================
def build_holy_one() -> dict[str, list[str]]:
    parables = [
        "Even on the seventh day, the Lord rested",
        "Even Noah shut the Ark door before midnight",
        "Moses parted the Red Sea, and I just parted your notifications from your pillow",
        "How does Moses make his morning coffee? Hebrews it",
        "The Apostles kept the peace because they all traveled in one Accord",
        "Let he who is without a late-night text cast the first ping",
        "Pride goeth before a 2 AM text",
        "David didn't fight Goliath at 2 AM, he waited for daylight",
        "Why didn't they play cards on Noah's Ark? Noah was standing on the deck",
        "Solomon in all his wisdom put his phone on silent before bed",
    ]
    blessings = [
        "rest in peaceful stillness", "enjoy a wholesome night of sleep",
        "let tomorrow worry about itself", "keep the Sabbath of your inbox",
        "save your strength for morning joy", "walk away from midnight commotion",
    ]
    time_until = [
        "until morning sunrise", "until morning coffee", "until breakfast fellowship",
        "until daylight returns", "until tomorrow morning, friend", "until the morning bell",
    ]
    time_after = [
        "at morning sunrise", "after morning coffee", "at breakfast fellowship",
        "in the daylight", "tomorrow morning, friend", "after the morning bell",
    ]

    bar = expand_blueprints([
        ("Peace be with your phone, friend! {parable}, so {blessing} {until}.", {"parable": parables, "blessing": blessings, "until": time_until}),
        ("Blessings from behind the clean bar! I tucked every noisy ping away so you can {blessing} {until}.", {"blessing": blessings, "until": time_until}),
        ("Thou shalt not lose sleep over midnight chatter! {parable}.", {"parable": parables}),
    ], 260, 701)

    bullet_drunk = expand_blueprints([
        ("Peace be with you, {target}! The Holy One is guarding their phone so they can {blessing}, try again {after}.", {"blessing": blessings, "after": time_after}),
        ("Bless your heart, {target}! {parable}, so grab some cold water and chat with your friend {after}.", {"parable": parables, "after": time_after}),
        ("Warm regards, {target}! No midnight regrets on my watch, {blessing} and message back {after}.", {"blessing": blessings, "after": time_after}),
    ], 130, 702)

    bullet_work = expand_blueprints([
        ("Blessings, {target}! The Holy One tucked work emails safely away so they can {blessing} {until}.", {"blessing": blessings, "until": time_until}),
        ("Good evening, {target}! {parable}, so spreadsheets can wait {until}.", {"parable": parables, "until": time_until}),
        ("Peace be with you, {target}! Tonight belongs to {blessing}, please circle back {after}.", {"blessing": blessings, "after": time_after}),
    ], 130, 703)

    bullet_group = expand_blueprints([
        ("Blessings everyone and {target}! {parable}, so let's reconvene this group chat {after}.", {"parable": parables, "after": time_after}),
        ("Warm wishes to the whole thread and {target}! Time to {blessing} and chat again {after}.", {"blessing": blessings, "after": time_after}),
        ("Peace to the choir and {target}! I placed this lively group fellowship on pause {until}.", {"until": time_until}),
    ], 130, 704)

    bullet_ex = expand_blueprints([
        ("Good evening, {target}! {parable}, so let us leave old chapters resting in peace {until}.", {"parable": parables, "until": time_until}),
        ("Kind regards, {target}! {parable}, and tonight is for {blessing}, not midnight rewinds.", {"parable": parables, "blessing": blessings}),
        ("Peace be with you, {target}! Remember Lot's wife, friend, better to {blessing} {until}.", {"blessing": blessings, "until": time_until}),
    ], 130, 705)

    wingman_real = expand_blueprints([
        ("Blessings, {target}! Forgive the delay, {reason}, so I will reply {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
        ("Peace be with you, {target}! Just seeing your kind note because {reason}, let's catch up {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
    ], 110, 706)

    wingman_gen = expand_blueprints([
        ("Blessings, {target}! Taking a peaceful break from screens {reason}, talk {after}!", {"reason": GENERIC_REASONS, "after": time_after}),
        ("Peace, {target}! Stepping offline {reason}, nothing personal at all, let us speak {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
    ], 110, 707)

    wingman_unhinged = expand_blueprints([
        ("Blessings, {target}! Can't text right now because I am peacefully escorting {critter} out of the garden with {prop}!", {"critter": ["two stubborn raccoons", "a loud Canada goose", "my neighbor's runaway rooster", "a parade of stray squirrels", "a very confused barn owl"], "prop": ["a broom and a hymn", "a basket of warm muffins", "a bright flashlight", "a shiny tambourine", "a plate of potluck casseroles"]}),
        ("Goodness gracious, {target}! My hands are full helping {who_v} carry {item} before supper, catch you {after}!", {"who_v": ["the Sunday choir", "my neighbor", "the potluck committee", "two lost hikers", "the church organist"], "item": ["fourteen trays of banana bread", "a giant wooden ark centerpiece", "a towering urn of Hebrews coffee", "a stubborn folding table", "three boxes of donated coats"], "after": time_after}),
    ], 130, 708)

    intercept = expand_blueprints([
        ("Gently held {who} at the pearly velvet rope! {parable}, so rest easy {until}.", {"parable": parables, "until": time_until}),
        ("Kept {who} from interrupting your peace so you can {blessing} {until}!", {"blessing": blessings, "until": time_until}),
        ("Blessed silence preserved: {who} was politely paused while {parable}.", {"parable": parables}),
    ], 110, 709)

    dropin = expand_blueprints([
        ("Chaos Score {score}: take the high road, friend! {parable}, so let this commotion wait {until}.", {"parable": parables, "until": time_until}),
        ("Chaos Score {score}: goodness me, turn the other cheek and {blessing} {until}!", {"blessing": blessings, "until": time_until}),
        ("Chaos Score {score}: no need to step into that lion's den tonight, {parable}, so {blessing}.", {"parable": parables, "blessing": blessings}),
    ], 110, 710)

    return {
        "bar": bar, "bullet_drunk_friend": bullet_drunk, "bullet_needy_coworker": bullet_work,
        "bullet_group_chat": bullet_group, "bullet_ex_texting": bullet_ex,
        "wingman_realistic": wingman_real, "wingman_generic": wingman_gen,
        "wingman_unhinged": wingman_unhinged, "intercept": intercept, "dropin": dropin,
    }


# ======================================================================================
# 8. THE KAREN (Iconic Karen catchphrases & HOA / Yelp / Manager lore)
# ======================================================================================
def build_karen() -> dict[str, list[str]]:
    catchphrases = [
        "I'd like to speak to your manager!", "Do you know who I am?!",
        "I am calling corporate!", "I'm recording this!", "Live, Laugh, Litigate!",
    ]
    policies = [
        "Section 14, Subsection B of the laminated House Policy binder",
        "the HOA Quiet Hours Bylaw", "Posted Tavern Regulation #402",
        "Corporate Quiet Conduct Guideline 9", "the velvet rope compliance checklist",
        "Paragraph 7 of the Neighborhood Watch Handbook",
    ]
    threats = [
        "I am putting this straight into your permanent file",
        "I will be leaving a blistering one-star Yelp review before sunrise",
        "I am already dialing the regional manager",
        "I have my clipboard out and I am taking names",
        "I did not park my minivan diagonally just to be ignored",
        "I know the owner personally and this will be escalated",
    ]
    time_until = [
        "until posted business hours resume", "until 9 AM sharp tomorrow",
        "until management opens the morning shift", "until daylight hours",
        "until the front desk reopens tomorrow", "until breakfast hours",
    ]
    time_after = [
        "during posted business hours", "at 9 AM sharp tomorrow",
        "once management opens the morning shift", "in daylight hours",
        "when the front desk reopens tomorrow", "at breakfast hours",
    ]

    bar = expand_blueprints([
        ("{cp} Per {pol}, your notifications are strictly forbidden {until}, and {threat}.", {"cp": catchphrases, "pol": policies, "until": time_until, "threat": threats}),
        ("I have my tinted sunglasses on and {pol} open on the bar, so zero pings get past me {until}.", {"pol": policies, "until": time_until}),
        ("Unbelievable! If anyone dares text you after Last Call, {threat}!", {"threat": threats}),
    ], 260, 801)

    bullet_drunk = expand_blueprints([
        ("{cp} Excuse me {target}, texting at this hour violates {pol}, try again {after}.", {"cp": catchphrases, "pol": policies, "after": time_after}),
        ("Unbelievable, {target}! Your friend is sleeping and {threat} if you keep buzzing this screen {until}.", {"threat": threats, "until": time_until}),
        ("Listen here, {target}: The Karen confiscated their phone per {pol}, message back {after}.", {"pol": policies, "after": time_after}),
    ], 130, 802)

    bullet_work = expand_blueprints([
        ("{cp} Excuse me {target}, sending unpaid after-hours work pings violates {pol}, wait {until}.", {"cp": catchphrases, "pol": policies, "until": time_until}),
        ("I want to speak to YOUR supervisor, {target}! Off-the-clock messages are banned {until}, and {threat}.", {"until": time_until, "threat": threats}),
        ("Per {pol}, {target}, overtime drama is denied {until}, circle back {after}!", {"pol": policies, "until": time_until, "after": time_after}),
    ], 130, 803)

    bullet_group = expand_blueprints([
        ("{cp} Excuse me {target} and EVERYONE in this chaotic group chat! This noise violates {pol}, muted {until}!", {"cp": catchphrases, "pol": policies, "until": time_until}),
        ("Unbelievable, {target}! I am shutting down this entire disorderly group thread {until}, and {threat}!", {"until": time_until, "threat": threats}),
        ("Per {pol}, {target}, unauthorized midnight group chatter is officially on timeout {until}!", {"pol": policies, "until": time_until}),
    ], 130, 804)

    bullet_ex = expand_blueprints([
        ("{cp} Excuse me {target}, your privileges on this thread expired like last year's coupon, and {threat}!", {"cp": catchphrases, "threat": threats}),
        ("Absolutely not, {target}! Per {pol}, late-night ex messages are blacklisted, and {threat}.", {"pol": policies, "threat": threats}),
        ("Read the sign, {target}: closed, revoked, and banned per {pol} {until}!", {"pol": policies, "until": time_until}),
        ("{cp} Per {pol}, {target}, nobody is reopening old drama tonight!", {"cp": catchphrases, "pol": policies}),
    ], 130, 805)

    wingman_real = expand_blueprints([
        ("Excuse me, {target}, {reason}, and I expect full understanding while I get back to you {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
        ("Honestly {target}, {reason}, so let us circle back {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
    ], 110, 806)

    wingman_gen = expand_blueprints([
        ("Just so we're clear, {target}, I am offline {reason}, and we can revisit this {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
        ("Excuse me, {target}, stepping away from screens {reason}, speak {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
    ], 110, 807)

    wingman_unhinged = expand_blueprints([
        ("Unbelievable, {target}! I can't reply right now because I am demanding the manager after {incident}!", {"incident": ["a raccoon knocked over my HOA-compliant trash bins", "a Canada goose blocked my minivan in the grocery lot", "the barista misspelled my name three times in a row", "my neighbor's grass grew a quarter-inch over code", "an expired coupon was rudely rejected at checkout", "three stray cats held an unpermitted meeting on my porch", "a squirrel chewed through my laminated clipboard", "the automatic door opened half a second too slow"]}),
        ("Excuse me, {target}, my hands are full drafting a 14-page Yelp review about {subject}, talk {after}!", {"subject": ["a squeaky shopping cart wheel", "a lukewarm oat-milk latte", "a squirrel chewing my patio cushions", "the lack of valet parking at the corner store", "a pothole that shook my clipboard", "the manager refusing my 2019 discount card"], "after": time_after}),
        ("Honestly {target}, I am stuck in the parking lot explaining {pol} to {who_v}, call you {after}!", {"pol": policies, "who_v": ["the tow truck driver", "a flock of rude geese", "the assistant store manager", "my neighbor's rooster", "two confused raccoons"], "after": time_after}),
    ], 130, 808)

    intercept = expand_blueprints([
        ("{cp} {who} violated {pol}, so I wrote them up and {threat}!", {"cp": catchphrases, "pol": policies, "threat": threats}),
        ("Excuse me, {who}?! Trying to ping after Last Call? {threat}, try again {after}!", {"threat": threats, "after": time_after}),
        ("Flagged {who} under {pol} and locked their notification out {until}.", {"pol": policies, "until": time_until}),
    ], 110, 809)

    dropin = expand_blueprints([
        ("Chaos Score {score}: {cp} Per {pol}, ignore this mess {until}.", {"cp": catchphrases, "pol": policies, "until": time_until}),
        ("Chaos Score {score}: {threat}, and per {pol} you should leave this on read!", {"threat": threats, "pol": policies}),
        ("Chaos Score {score}: glaring violation of {pol}, file it under not your problem {until}.", {"pol": policies, "until": time_until}),
    ], 110, 810)

    return {
        "bar": bar, "bullet_drunk_friend": bullet_drunk, "bullet_needy_coworker": bullet_work,
        "bullet_group_chat": bullet_group, "bullet_ex_texting": bullet_ex,
        "wingman_realistic": wingman_real, "wingman_generic": wingman_gen,
        "wingman_unhinged": wingman_unhinged, "intercept": intercept, "dropin": dropin,
    }


# ======================================================================================
# 9. THE EXECUTIVE (Iconic corporate / Office Space / boardroom catchphrases)
# ======================================================================================
def build_executive() -> dict[str, list[str]]:
    catchphrases = [
        "Per my last email,", "Let's put a pin in this,", "Going forward,",
        "Let's take this offline,", "Yeah, if you could go ahead and hold off,",
    ]
    jargon = [
        "Q4 sleep governance", "after-hours risk mitigation", "executive bandwidth preservation",
        "overnight stakeholder alignment", "zero-liability inbox compliance", "corner-office quiet protocol",
        "strategic rest deliverables", "the TPS report bedtime charter",
    ]
    actions = [
        "tabled this thread until the 0900 stand-up",
        "placed your handset under mandatory out-of-office governance",
        "reallocated zero bandwidth to midnight noise",
        "escalated all late pings to the morning backlog",
        "frozen non-essential communications for the quarter",
        "neutralized overnight notification churn",
    ]
    time_until = [
        "until 0900 hours", "until tomorrow's stand-up", "until morning coffee clears",
        "until normal business hours", "until the next fiscal morning", "until breakfast deliverables",
    ]
    time_after = [
        "at 0900 hours", "during tomorrow's stand-up", "once morning coffee clears",
        "in normal business hours", "next fiscal morning", "after breakfast",
    ]

    bar = expand_blueprints([
        ("{cp} per {jar}, I have {act}.", {"cp": catchphrases, "jar": jargon, "act": actions}),
        ("Notice of cutoff: we are prioritizing {jar}, so all pings circle back {after}.", {"jar": jargon, "after": time_after}),
        ("Boardroom consensus is unanimous: I {act}, leaving your sleep KPIs in the green {until}.", {"act": actions, "until": time_until}),
    ], 260, 901)

    bullet_drunk = expand_blueprints([
        ("{cp} {target}, per {jar}, I have {act}, let's circle back {after}.", {"cp": catchphrases, "jar": jargon, "act": actions, "after": time_after}),
        ("Notice for {target}: your friend's inbox is offline for {jar}, hydrate and touch base {after}.", {"jar": jargon, "after": time_after}),
        ("Hi {target}, The Executive stepping in, I {act} so nobody sends a regrettable memo tonight.", {"act": actions}),
    ], 130, 902)

    bullet_work = expand_blueprints([
        ("{cp} {target}, off-the-clock TPS reports violate {jar}, let's sync {after}.", {"cp": catchphrases, "jar": jargon, "after": time_after}),
        ("Per {jar}, {target}, I have {act}; submit a ticket {after}.", {"jar": jargon, "act": actions, "after": time_after}),
        ("Out-of-office notice for {target}: this could have been an email {after}.", {"after": time_after}),
    ], 130, 903)

    bullet_group = expand_blueprints([
        ("{cp} {target} and stakeholders, I have {act} to curb group-chat scope creep, reconnect {after}.", {"cp": catchphrases, "act": actions, "after": time_after}),
        ("Per {jar}, {target}, this group thread is parked {until}.", {"jar": jargon, "until": time_until}),
        ("Executive memo to the group and {target}: zero midnight synergy, I {act}, sync {after}.", {"act": actions, "after": time_after}),
    ], 130, 904)

    bullet_ex = expand_blueprints([
        ("{cp} {target}, that merger was formally dissolved; per {jar}, no late-night renegotiations are authorized.", {"cp": catchphrases, "jar": jargon}),
        ("Executive notice for {target}: per {jar}, I {act}, and past-quarter relationships are permanently sunsetted.", {"jar": jargon, "act": actions}),
        ("Advisory for {target}: per {jar}, legacy contracts remain archived {until}.", {"jar": jargon, "until": time_until}),
    ], 130, 905)

    wingman_real = expand_blueprints([
        ("Hi {target}, apologies for the latency; {reason}, let's circle back {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
        ("Thanks for your patience, {target}. Actually, {reason}, so let us align {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
    ], 110, 906)

    wingman_gen = expand_blueprints([
        ("Hi {target}, currently at zero bandwidth {reason}, let's touch base {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
        ("Quick status update, {target}: taking things offline {reason}, let's align {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
    ], 110, 907)

    wingman_unhinged = expand_blueprints([
        ("Hi {target}, brief delay, I am currently mediating an emergency board meeting between {a} and {b}.", {"a": ["two aggressive raccoons", "a hostile Canada goose", "a rogue neighborhood sprinkler", "three stray alley cats", "my landlord's runaway leaf blower", "a squirrel with a briefcase"], "b": ["my garage door", "the quarterly snack budget", "a broken espresso machine", "the local delivery driver", "a squirrel claiming squatter's rights", "the corner office printer"]}),
        ("Apologies, {target}, I am auditing {prop} under strict NDA and cannot reach my keyboard {until}.", {"prop": ["a suspiciously loud toaster", "an unapproved raccoon merger on the porch", "the office chair that just rolled down the driveway", "a critical coffee pot malfunction", "my neighbor's rooster violating noise KPIs"], "until": time_until}),
        ("Quick note {target}: per {jar}, I am negotiating severance terms with {a} on the porch, talk {after}.", {"jar": jargon, "a": ["an entitled Canada goose", "two raccoons in the recycling bin", "a stray alley cat", "a runaway lawnmower"], "after": time_after}),
    ], 130, 908)

    intercept = expand_blueprints([
        ("{cp} incident logged: {who} breached {jar}, liability neutralized {until}.", {"cp": catchphrases, "jar": jargon, "until": time_until}),
        ("Audited and bounced {who} at the velvet rope; I {act}.", {"act": actions}),
        ("Per {jar}, {who} has been deferred to the morning backlog {until}.", {"jar": jargon, "until": time_until}),
    ], 110, 909)

    dropin = expand_blueprints([
        ("Chaos Score {score}: {cp} per {jar}, zero upside in replying tonight, table it {until}.", {"cp": catchphrases, "jar": jargon, "until": time_until}),
        ("Chaos Score {score}: massive scope creep and emotional overhead, I {act}.", {"act": actions}),
        ("Chaos Score {score}: per {jar}, this draft fails compliance and gets archived {until}.", {"jar": jargon, "until": time_until}),
    ], 110, 910)

    return {
        "bar": bar, "bullet_drunk_friend": bullet_drunk, "bullet_needy_coworker": bullet_work,
        "bullet_group_chat": bullet_group, "bullet_ex_texting": bullet_ex,
        "wingman_realistic": wingman_real, "wingman_generic": wingman_gen,
        "wingman_unhinged": wingman_unhinged, "intercept": intercept, "dropin": dropin,
    }


# ======================================================================================
# 10. UNFILTERED (George Carlin stand-up catchphrases & sharp dive-bar cynicism)
# ======================================================================================
def build_unfiltered() -> dict[str, list[str]]:
    catchphrases = [
        "It's a big club, and you ain't in it!",
        "That's why they call it the American Dream, because you have to be asleep to believe it!",
        "A house is just a place for your stuff, and this bar is a place for your silence!",
        "Bullshit is the glue that binds midnight texts together!",
        "Think of how stupid the average 2 AM text is, and realize half of 'em are stupider than that!",
    ]
    rants = [
        "people treat a glowing rectangle like an emergency siren at 2 AM",
        "nobody ever sent a life-changing text after midnight",
        "half the bullshit people type at night could wait a decade and nobody would notice",
        "modern smartphones just gave idiots a direct megaphone to your pillow",
        "everybody thinks their midnight spiral is breaking news",
        "the bar's closed, the stools are upside down, and nobody gives a shit till morning",
    ]
    bar_spots = [
        "behind the scarred oak bar", "under a beer-stained coaster", "next to the last call bell",
        "behind the jukebox", "in the back-room lockbox", "on the top shelf out of reach",
    ]
    time_until = [
        "until coffee kicks in tomorrow", "until daylight", "until the morning shift clocks in",
        "until tomorrow afternoon", "until sunrise", "until humans are actually awake",
    ]
    time_after = [
        "after coffee kicks in tomorrow", "in the daylight", "once the morning shift clocks in",
        "tomorrow afternoon", "at sunrise", "when humans are actually awake",
    ]

    bar = expand_blueprints([
        ("{cp} Meanwhile, I locked your damn phone {spot} {until}.", {"cp": catchphrases, "spot": bar_spots, "until": time_until}),
        ("Look, {rant}, so I locked your damn phone {spot} {until}.", {"rant": rants, "spot": bar_spots, "until": time_until}),
        ("Put your feet up, {rant}, and I'm holding the front door {spot}.", {"rant": rants, "spot": bar_spots}),
    ], 260, 1001)

    bullet_drunk = expand_blueprints([
        ("Look {target}, Unfiltered behind the bar here, {rant}, so grab water and try again {after}.", {"rant": rants, "after": time_after}),
        ("{cp} Sorry {target}, their phone is locked {spot} {until}!", {"cp": catchphrases, "spot": bar_spots, "until": time_until}),
        ("Put the damn phone down {target}, their screen's locked {spot}, catch 'em {after}.", {"spot": bar_spots, "after": time_after}),
    ], 130, 1002)

    bullet_work = expand_blueprints([
        ("Listen {target}, I parked their phone {spot} because unpaid midnight emails are a scam, wait {until}.", {"spot": bar_spots, "until": time_until}),
        ("Look {target}, {rant}, especially work crap, so save the spreadsheet for {after}.", {"rant": rants, "after": time_after}),
        ("{cp} Nobody gives a fuck about office bullshit {spot}, try again {after}.", {"cp": catchphrases, "spot": bar_spots, "after": time_after}),
    ], 130, 1003)

    bullet_group = expand_blueprints([
        ("Listen {target}, tell the whole peanut gallery that {rant}, so we're muted {until}.", {"rant": rants, "until": time_until}),
        ("Look {target}, I shoved their phone {spot} because twelve people typing nonsense at midnight is torture, talk {after}.", {"spot": bar_spots, "after": time_after}),
        ("{cp} This chaotic fucking group chat just got 86'd {spot} {until}.", {"cp": catchphrases, "spot": bar_spots, "until": time_until}),
    ], 130, 1004)

    bullet_ex = expand_blueprints([
        ("Yeah, no, {target}. Sliding back in at midnight is classic bullshit, and I locked their phone {spot} {until}.", {"spot": bar_spots, "until": time_until}),
        ("Listen {target}, {rant}, especially from an ex, so I parked their phone {spot}.", {"rant": rants, "spot": bar_spots}),
        ("{cp} Hard pass {target}, Unfiltered is guarding {spot} and nobody's digging up old shit tonight.", {"cp": catchphrases, "spot": bar_spots}),
    ], 130, 1005)

    wingman_real = expand_blueprints([
        ("My bad {target}, {reason}, and I'm just digging out of the wreckage now, catch you {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
        ("Hey {target}, totally missed your text because {reason}, hit you back {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
    ], 110, 1006)

    wingman_gen = expand_blueprints([
        ("Look {target}, social battery's dead as a doornail {reason}, catch you {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
        ("Hey {target}, clocked out from screens {reason}, nothing personal, talk {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
    ], 110, 1007)

    wingman_unhinged = expand_blueprints([
        ("Can't talk right now {target}, I'm breaking up a goddamn turf war between {a} and {b} behind the dumpster.", {"a": ["two feral raccoons", "an angry Canada goose", "my neighbor's escaped rooster", "three stray alley cats", "a squirrel that stole a pepperoni slice", "a possum with zero fear"], "b": ["a leaky beer keg", "the corner-store philosopher", "a guy pushing a dead 1998 Buick", "a raccoon wearing sunglasses", "a very confused pizza guy", "a loud backyard sprinkler"]}),
        ("Sorry {target}, hands are full trying to stop {a} from turning my porch into a rent-controlled dive bar, talk {after}.", {"a": ["a feathered mob boss of a Canada goose", "a squad of nocturnal raccoons", "my neighbor's loud goat", "two stray cats fighting over cold pizza", "a feral squirrel with attitude"], "after": time_after}),
        ("Wild timing {target}, I'm {spot} wrestling {a} over my last slice of cold pizza, hit you back {after}.", {"spot": bar_spots, "a": ["an angry goose", "a giant raccoon", "a stubborn alley cat", "my neighbor's rooster"], "after": time_after}),
    ], 130, 1008)

    intercept = expand_blueprints([
        ("Bounced {who} right at the door! {rant}, and they can wait {until}.", {"rant": rants, "until": time_until}),
        ("{cp} Caught {who} sneaking bullshit past Last Call, locked it {spot}.", {"cp": catchphrases, "spot": bar_spots}),
        ("Fuck that, {who} tried crashing your peace {spot} because {rant}.", {"spot": bar_spots, "rant": rants}),
    ], 110, 1009)

    dropin = expand_blueprints([
        ("Chaos Score {score}: {rant}, so don't waste a single thumb tap replying {until}.", {"rant": rants, "until": time_until}),
        ("Chaos Score {score}: {cp} Leave this bullshit {spot} {until}.", {"cp": catchphrases, "spot": bar_spots, "until": time_until}),
        ("Chaos Score {score}: parked this shitshow {spot} because {rant}.", {"spot": bar_spots, "rant": rants}),
    ], 110, 1010)

    return {
        "bar": bar, "bullet_drunk_friend": bullet_drunk, "bullet_needy_coworker": bullet_work,
        "bullet_group_chat": bullet_group, "bullet_ex_texting": bullet_ex,
        "wingman_realistic": wingman_real, "wingman_generic": wingman_gen,
        "wingman_unhinged": wingman_unhinged, "intercept": intercept, "dropin": dropin,
    }


# ======================================================================================
# 11. THE CHILL BARTENDER (Big Lebowski / Cheers / classic dive-bar catchphrases)
# ======================================================================================
def build_chill() -> dict[str, list[str]]:
    catchphrases = [
        "The Dude abides.", "You don't have to go home, but you can't stay here.",
        "That's just, like, your opinion, man.", "Easy does it, friend.",
        "Take it easy, pal.", "Closing time, buddy.",
    ]
    vibes = [
        "polishing pint glasses behind the oak rail", "flipping the neon sign to closed",
        "sliding a cold glass of tap water across the counter", "resting your phone under a clean cork coaster",
        "keeping the jukebox unplugged for the night", "wiping down tap handle number two",
        "keeping the stools quiet and the lights dim", "holding the velvet rope steady",
    ]
    wisdom = [
        "a good night's sleep fixes ninety percent of late-night drama",
        "nothing good ever happens in a text thread after midnight",
        "everything looks way calmer after morning coffee",
        "your peace of mind is always on the house here",
        "real friends can wait until sunrise without blinking",
        "the morning shift handles everything twice as easy",
    ]
    time_until = [
        "until morning coffee", "until sunrise, buddy", "until tomorrow afternoon",
        "until daylight rolls in", "until breakfast time", "until the bar opens back up tomorrow",
    ]
    time_after = [
        "after morning coffee", "at sunrise, buddy", "tomorrow afternoon",
        "once daylight rolls in", "at breakfast time", "when the bar opens back up tomorrow",
    ]

    bar = expand_blueprints([
        ("{cp} I'm {vibe}, and {wis}.", {"cp": catchphrases, "vibe": vibes, "wis": wisdom}),
        ("Take a breath and relax, I'm {vibe} while your phone stays totally silent {until}.", {"vibe": vibes, "until": time_until}),
        ("Last Call is smooth sailing tonight: {wis}, so leave the door to me {until}.", {"wis": wisdom, "until": time_until}),
    ], 260, 1101)

    bullet_drunk = expand_blueprints([
        ("{cp} Hey {target}, I'm {vibe} while your friend sleeps, grab some water and text {after}.", {"cp": catchphrases, "vibe": vibes, "after": time_after}),
        ("Easy does it {target}, {wis}, so I'm holding their phone behind the oak rail {until}.", {"wis": wisdom, "until": time_until}),
        ("You don't have to go home {target}, but you can't text here tonight, catch 'em {after}.", {"after": time_after}),
    ], 130, 1102)

    bullet_work = expand_blueprints([
        ("{cp} Hey {target}, your coworker clocked out for the night and {wis}, catch 'em {after}.", {"cp": catchphrases, "wis": wisdom, "after": time_after}),
        ("Easy now {target}, I'm {vibe} and nobody's touching work emails after hours, try again {after}.", {"vibe": vibes, "after": time_after}),
        ("No stress {target}, work phone is resting under a clean coaster {until}.", {"until": time_until}),
    ], 130, 1103)

    bullet_group = expand_blueprints([
        ("{cp} Hey {target}, the whole group chat is on a friendly breather while I'm {vibe}, catch ya {after}.", {"cp": catchphrases, "vibe": vibes, "after": time_after}),
        ("Easy does it {target}, tell the crew {wis}, we'll jump back in {after}.", {"wis": wisdom, "after": time_after}),
        ("Chill night behind the bar, {target}, I'm {vibe} so this group thread pauses {until}.", {"vibe": vibes, "until": time_until}),
    ], 130, 1104)

    bullet_ex = expand_blueprints([
        ("{cp} Easy does it {target}, {wis}, so tonight's not the night to reopen old threads.", {"cp": catchphrases, "wis": wisdom}),
        ("No hard feelings {target}, I'm {vibe} and keeping old chapters quiet {until}.", {"vibe": vibes, "until": time_until}),
        ("Take a breath {target}, I'm {vibe} and {wis}, have a peaceful night.", {"vibe": vibes, "wis": wisdom}),
    ], 130, 1105)

    wingman_real = expand_blueprints([
        ("Hey {target}, my bad buddy, {reason}, and I'm just seeing this now, catch you {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
        ("No stress {target}, totally missed your text because {reason}, let's link up {after}.", {"reason": REALISTIC_REASONS, "after": time_after}),
    ], 110, 1106)

    wingman_gen = expand_blueprints([
        ("Hey {target}, unplugging from screens {reason}, nothing personal buddy, catch you {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
        ("Easy does it {target}, taking a quiet breather {reason}, I'll shout you back {after}.", {"reason": GENERIC_REASONS, "after": time_after}),
    ], 110, 1107)

    wingman_unhinged = expand_blueprints([
        ("Hey {target}, wild timing, I'm out back calmly negotiating with {critter} over {prop}, talk {after}.", {"critter": ["a giant raccoon", "an angry Canada goose", "two stubborn stray cats", "my neighbor's escaped rooster", "a feral squirrel"], "prop": ["a half-eaten slice of pizza", "my backyard barbecue grill", "a leaky keg on the porch", "my favorite lawn chair", "a bag of pretzels"], "after": time_after}),
        ("Sorry {target}, got roped into helping {who_v} push a 1998 Buick out of a snowbank, owe you a coffee {after}.", {"who_v": ["a stranger down the block", "my neighbor", "the jukebox repair guy", "two off-duty barbacks", "the local pizza driver"], "after": time_after}),
    ], 130, 1108)

    intercept = expand_blueprints([
        ("{cp} Got your back, {who} tried knocking after closing time, gently held 'em while {vibe}.", {"cp": catchphrases, "vibe": vibes}),
        ("Smooth bounce for {who}: {wis}, so their ping waits quietly {until}.", {"wis": wisdom, "until": time_until}),
        ("Easy does it, {who} tried interrupting your rest while I'm {vibe}, because {wis}.", {"vibe": vibes, "wis": wisdom}),
    ], 110, 1109)

    dropin = expand_blueprints([
        ("Chaos Score {score}: {cp} {wis}, so don't take the bait tonight.", {"cp": catchphrases, "wis": wisdom}),
        ("Chaos Score {score}: I'm {vibe} and I can tell you straight, replying now isn't worth your peace, wait {until}.", {"vibe": vibes, "until": time_until}),
        ("Chaos Score {score}: I'm {vibe} right now, and {wis}, so leave this text {until}.", {"vibe": vibes, "wis": wisdom, "until": time_until}),
    ], 110, 1110)

    return {
        "bar": bar, "bullet_drunk_friend": bullet_drunk, "bullet_needy_coworker": bullet_work,
        "bullet_group_chat": bullet_group, "bullet_ex_texting": bullet_ex,
        "wingman_realistic": wingman_real, "wingman_generic": wingman_gen,
        "wingman_unhinged": wingman_unhinged, "intercept": intercept, "dropin": dropin,
    }


CHARACTER_BUILDERS = {
    "chill": build_chill,
    "karen": build_karen,
    "executive": build_executive,
    "unfiltered": build_unfiltered,
    "holy_one": build_holy_one,
    "orange_barron": build_orange_barron,
    "donut_dad": build_donut_dad,
    "slim_lyricist": build_slim_lyricist,
    "el_skater": build_el_skater,
    "b_mode": build_b_mode,
    "j_core": build_j_core,
}


def validate_library(cid: str, categories: dict[str, list[str]]) -> int:
    total = 0
    seen_all: set[str] = set()
    is_clean = cid in CLEAN_MODE_IDS
    bad_until_re = re.compile(r"\b(try again|catch 'em|catch them|catch you|catch ya|hit 'em up|hit you back|hit you up|talk|speak|circle back|reconnect|sync|link up|shout you|message back|message again|check back|see you|see ya|retransmit|chat)\s+until\b", re.I)
    for cat, lines in categories.items():
        assert len(lines) >= 80, f"{cid}.{cat} too small: {len(lines)}"
        for line in lines:
            assert line.strip() == line and len(line) >= 24, f"Malformed line in {cid}.{cat}: {line!r}"
            assert "—" not in line and "–" not in line, f"Dash leaked in {cid}.{cat}: {line!r}"
            assert "  " not in line, f"Double space in {cid}.{cat}: {line!r}"
            assert not bad_until_re.search(line), f"Awkward verb+until grammar in {cid}.{cat}: {line!r}"
            for hp in HARD_LINE_PATTERNS:
                assert not hp.search(line), f"Rule #1 violation in {cid}.{cat}: {line!r}"
            if is_clean:
                assert not PROFANITY_RE.search(line), f"Clean Mode profanity leak in {cid}.{cat}: {line!r}"
            key = f"{cat}::{line.lower()}"
            assert key not in seen_all, f"Duplicate line in {cid}.{cat}: {line!r}"
            seen_all.add(key)
            total += 1
    assert total >= 1200, f"{cid} has only {total} lines (need >= 1200)"
    return total


def main() -> None:
    SHARED_LIBS.mkdir(parents=True, exist_ok=True)
    ANDROID_LIBS.mkdir(parents=True, exist_ok=True)
    DOCS_LIBS.mkdir(parents=True, exist_ok=True)

    grand_total = 0
    total_bytes = 0
    for cid, builder in CHARACTER_BUILDERS.items():
        cats = builder()
        count = validate_library(cid, cats)
        grand_total += count

        payload = {
            "id": cid,
            "version": 1,
            "total_lines": count,
            **cats,
        }
        raw = json.dumps(payload, ensure_ascii=False, separators=(",", ":"))
        total_bytes += len(raw.encode("utf-8"))
        for dest_dir in (SHARED_LIBS, ANDROID_LIBS, DOCS_LIBS):
            (dest_dir / f"{cid}.json").write_text(raw, encoding="utf-8")

        print(f"  -> {cid:14s}: {count:4d} unique lines | {len(raw):7,} bytes")

    print(f"[build_character_libraries] Built {len(CHARACTER_BUILDERS)} libraries ({grand_total:,} total unique lines, {total_bytes/(1024*1024):.2f} MB raw)!")


if __name__ == "__main__":
    main()
