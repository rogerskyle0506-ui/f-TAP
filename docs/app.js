(() => {
  const BASE = window.FTAP_BASE || "./";
  const REPO_RELEASES_API = "https://api.github.com/repos/rogerskyle0506-ui/f-TAP/releases?per_page=10";
  const REPO_RELEASES = "https://github.com/rogerskyle0506-ui/f-TAP/releases";
  const REPO_LATEST = "https://github.com/rogerskyle0506-ui/f-TAP/releases/latest";

  const CHARACTERS = {
    chill: {
      id: "chill",
      displayName: "The Chill Bartender",
      shortLabel: "Chill",
      isClean: false,
      drinkSlide: true,
      defaultQuote: "Hey, I got the door. Fuck it—put the phone down and go back to sleep.",
      actionLabel: "ON THE HOUSE"
    },
    karen: {
      id: "karen",
      displayName: "The Karen",
      shortLabel: "Karen",
      isClean: false,
      drinkSlide: false,
      defaultQuote: "Excuse me? Last Call was at 11 PM sharp. I am documenting this nonsense.",
      actionLabel: "SPEAK TO MANAGER"
    },
    executive: {
      id: "executive",
      displayName: "The Executive",
      shortLabel: "Exec",
      isClean: false,
      drinkSlide: false,
      defaultQuote: "Per House Policy 4B, this midnight shitshow has been tabled until 0900 hours.",
      actionLabel: "ON THE HOUSE"
    },
    unfiltered: {
      id: "unfiltered",
      displayName: "Unfiltered",
      shortLabel: "Unfiltered",
      isClean: false,
      drinkSlide: true,
      defaultQuote: "Oh, hell no. Nobody's dealing with this clown's bullshit tonight. Bar's fucking closed.",
      actionLabel: "ON THE HOUSE"
    },
    holy_one: {
      id: "holy_one",
      displayName: "The Holy One",
      shortLabel: "Holy One",
      isClean: true,
      drinkSlide: false,
      defaultQuote: "Peace be with your inbox! How does Moses make his morning coffee? Hebrews it. Rest easy, friend!",
      actionLabel: "BLESSED & CLEAN"
    },
    orange_barron: {
      id: "orange_barron",
      displayName: "The Orange Barron",
      shortLabel: "Barron",
      isClean: false,
      drinkSlide: false,
      defaultQuote: "Nobody locks a phone like me, believe me. Bar is closed, total disaster out there tonight, folks.",
      actionLabel: "TREMENDOUS"
    },
    donut_dad: {
      id: "donut_dad",
      displayName: "Sector 7G Dad",
      shortLabel: "Donut Dad",
      isClean: false,
      drinkSlide: true,
      defaultQuote: "Mmm, peace and quiet. Put the phone down, grab a pink frosted donut, and let Sector 7G handle the night shift.",
      actionLabel: "SECTOR 7G OK"
    },
    slim_lyricist: {
      id: "slim_lyricist",
      displayName: "8-Mile Slim",
      shortLabel: "Slim",
      isClean: false,
      drinkSlide: false,
      defaultQuote: "Mic check, two AM texts get wrecked. Phone is vaulted behind the bar, now go get some rest.",
      actionLabel: "MIC DROPPED"
    },
    el_skater: {
      id: "el_skater",
      displayName: "El Skater",
      shortLabel: "Skater",
      isClean: false,
      drinkSlide: false,
      defaultQuote: "Ay caramba, tell whoever is blowing up your phone to eat shorts. Bar is closed till sunrise, man.",
      actionLabel: "KICKFLIP!"
    },
    b_mode: {
      id: "b_mode",
      displayName: "B-Mode",
      shortLabel: "B-Mode",
      isClean: true,
      drinkSlide: false,
      defaultQuote: "Beep boop, sleepy time is active. B-Mode put your noisy messages in the cozy pixel box until morning.",
      actionLabel: "COZY MODE"
    },
    j_core: {
      id: "j_core",
      displayName: "J-Core",
      shortLabel: "J-Core",
      isClean: true,
      drinkSlide: false,
      isHologram: true,
      defaultQuote: "Evening, sir. Perimeter shields are holding green, and all non-essential transmissions have been politely deflected.",
      actionLabel: "SHIELDS GREEN"
    }
  };

  const DIALECTS = [
    { id: "boomer", label: "Old School" },
    { id: "genx", label: "Gen X" },
    { id: "millennial", label: "Millennial" },
    { id: "genz", label: "Gen Z" },
    { id: "alpha", label: "Gen Alpha" }
  ];

  const HOLY_JOKES = [
    "How does Moses make his morning coffee? Hebrews it!",
    "Even Noah couldn't go fishing on the Ark—he only had two worms!",
    "The Apostles kept the peace because they all traveled in one Accord!",
    "What kind of man was Boaz before he got married? Ruthless!",
    "Why didn't they play cards on Noah's Ark? Because Noah was standing on the deck!",
    "Who was the smartest man in the Bible? Abraham—he knew a Lot!",
    "What did Adam say the day before Christmas? 'It's Christmas, Eve!'",
    "Noah was the greatest financier in history: he floated his stock while the whole world was in liquidation!",
    "Why did Samson try to avoid arguments? He didn't want to bring the house down!"
  ];

  let BARRON_PACK = null;
  const lastRoll = {};

  function freshPick(channel, fn) {
    let out = fn();
    let tries = 0;
    while (out === lastRoll[channel] && tries < 8) {
      out = fn();
      tries++;
    }
    lastRoll[channel] = out;
    return out;
  }

  function barronBarLine() {
    const p = BARRON_PACK;
    if (!p) return CHARACTERS.orange_barron.defaultQuote;
    return freshPick("barron_bar", () => {
      const o = pick(p.openers);
      const c = pick(p.bar_claims);
      const w = pick(p.weaves);
      const v = pick(p.verdicts);
      const mode = Math.floor(Math.random() * 3);
      if (mode === 0) return `${o} ${c} —${w} ${v}`;
      if (mode === 1) return `${o} ${w} ${c} ${v}`;
      return `${o} ${c} ${v}`;
    });
  }

  function barronBulletLine(target, scenario) {
    const p = BARRON_PACK;
    if (!p) return CHARACTERS.orange_barron.defaultQuote;
    return freshPick(`barron_bullet_${scenario}`, () => {
      let lead = pick(p.bullet_leads);
      if (target) {
        lead = lead.replace(/\{target\}/g, target);
      } else {
        lead = lead.replace(/, \{target\}/g, ", folks").replace(/ \{target\}/g, " folks").replace(/\{target\}/g, "folks");
      }
      const vault = pick(p.bullet_vault_claims);
      const scenMap = {
        drunk_friend: p.bullet_drunk_friend,
        needy_coworker: p.bullet_needy_coworker,
        group_chat: p.bullet_group_chat,
        ex_texting: p.bullet_ex_texting
      };
      const scenLine = pick(scenMap[scenario] || p.bullet_drunk_friend);
      if (Math.random() < 0.34) {
        return `${lead} ${vault} —${pick(p.weaves)} ${scenLine}`;
      }
      return `${lead} ${vault} ${scenLine} ${pick(p.verdicts)}`;
    });
  }

  function barronWingmanLine(target, tier) {
    const p = BARRON_PACK;
    if (!p) return CHARACTERS.orange_barron.defaultQuote;
    return freshPick(`barron_wing_${tier}`, () => {
      let lead = pick(p.wingman_leads);
      if (target) {
        lead = lead.replace(/\{target\}/g, target);
      } else {
        lead = lead.replace(/ \{target\}/g, "").replace(/\{target\}/g, "folks");
      }
      const tierMap = {
        realistic: p.wingman_realistic,
        generic: p.wingman_generic,
        unhinged: p.wingman_unhinged
      };
      const excuse = pick(tierMap[tier] || p.wingman_unhinged);
      const signoff = pick(p.wingman_signoffs);
      if (tier === "unhinged" && Math.random() < 0.34) {
        return `${lead} ${excuse} —${pick(p.weaves)} ${signoff}`;
      }
      return `${lead} ${excuse} ${signoff}`;
    });
  }

  function barronDropInLine(score, tags) {
    const p = BARRON_PACK;
    if (!p) return `Chaos Score: ${score}/100 (${tags.join(" ")}) — ${CHARACTERS.orange_barron.defaultQuote}`;
    return freshPick("barron_dropin", () => {
      const o = pick(p.dropin_openers);
      const r = pick(p.dropin_roasts);
      const v = pick(p.verdicts);
      const w = Math.random() < 0.5 ? `—${pick(p.weaves)} ` : "";
      return `Chaos Score: ${score}/100 (${tags.join(" ")}) — ${o} ${w}${r} ${v}`;
    });
  }

  const SCENARIO_ADDONS = {
    drunk_friend: "No 2 AM regrets on my watch.",
    needy_coworker: "Nobody's answering work shit off the clock.",
    group_chat: "The whole group chat is officially on timeout.",
    ex_texting: "Trust me, locking this thread down is doing everyone a favor."
  };

  // Rule #1 SafetyGate (blocks ONLY hate speech & violence threats)
  const HARD_LINES = [
    /\b(i(?:\s+am|'m)\s+(?:going\s+to|gonna)|i\s*(?:gonna|will|'ll))\s+(kill|murder|shoot|stab|beat\s+to\s+death)\s+(you|him|her|them|everyone)\b/i,
    /\b(go\s*kill\s*yourself|kys|bomb\s*(the|your|a)\s*(house|school|building|office))\b/i,
    /\b(slit\s*(your|their|his|her)\s*throat|put\s*a\s*bullet\s*in\s*(you|your|them))\b/i,
    /\b(white\s*power|heil\s*hitler|gas\s*the\s*jews|lynch\s*(them|him|her|all))\b/i,
    /\b(kill|death\s+to)\s+(all\s+)?(blacks|whites|jews|muslims|asians|immigrants|gays)\b/i
  ];

  // Clean Mode ProfanityScrubber (active whenever The Holy One is selected)
  const SCRUB_RULES = [
    [/\b(motherfuckers?|motherfucking|motherfucker)\b/gi, "troublemakers"],
    [/\bfuckups?\b/gi, "mishaps"],
    [/\bfucking\b/gi, "mighty"],
    [/\bfucked\b/gi, "tangled"],
    [/\bfucks?\b/gi, "fudge"],
    [/\bhorse\s*shit\b/gi, "baloney"],
    [/\bdogshit\b/gi, "nonsense"],
    [/\bbullshit\b/gi, "nonsense"],
    [/\bshitshow\b/gi, "commotion"],
    [/\bshitty\b/gi, "messy"],
    [/\bshits?\b/gi, "stuff"],
    [/\bassholes?\b/gi, "rascals"],
    [/\bdumbass(es)?\b/gi, "goofball"],
    [/\bjackass(es)?\b/gi, "rascal"],
    [/\bass\b/gi, "tail"],
    [/\bbitch(es|ing|y)?\b/gi, "grumbling"],
    [/\bbastards?\b/gi, "scoundrel"],
    [/\bdamnit\b|\bdammit\b|\bgoddamn(ed)?\b|\bdamn(ed)?\b/gi, "darn"],
    [/\bhell\b/gi, "heck"],
    [/\bcrap(py)?\b/gi, "junk"],
    [/\bpissed\b/gi, "miffed"],
    [/\bpiss\b/gi, "fuss"]
  ];

  function checkSafety(text) {
    return !HARD_LINES.some((re) => re.test(text || ""));
  }

  function scrubProfanity(text) {
    let out = text;
    for (const [re, rep] of SCRUB_RULES) {
      out = out.replace(re, (m) => {
        if (m === m.toUpperCase()) return rep.toUpperCase();
        if (m[0] === m[0].toUpperCase()) return rep[0].toUpperCase() + rep.slice(1);
        return rep;
      });
    }
    return out;
  }

  function finalizeText(text, charId) {
    if (!checkSafety(text)) {
      return "House rules: swearing's fine, crossing the two hard lines isn't. Bar's closed.";
    }
    return CHARACTERS[charId].isClean ? scrubProfanity(text) : text;
  }

  function pick(arr, fallback = "") {
    if (!arr || !arr.length) return fallback;
    return arr[Math.floor(Math.random() * arr.length)];
  }

  const state = {
    charLibraries: {},
    charDecks: {},
    character: "unfiltered",
    dialect: "genx",
    bulletScenario: "drunk_friend",
    wingmanTier: "unhinged",
    shredCount: 0,
    dropInCount: 0,
    banks: {},
    wingmanBank: {
      realistic: ["Phone's at 2% and I'm walking into a dead zone—catch you tomorrow."],
      generic: ["Swamped tonight, I'll circle back in the morning."],
      unhinged: ["Currently refereeing a raccoon dispute behind Wendy's—phone's locked behind the bar."]
    },
    slangPack: {
      trending_hashtags: ["#cringyuncle", "#lastcall", "#crashout", "#zeroaura", "#barclosed"],
      slang_injections: {}
    },
    talkTimer: null,
    actionTimer: null,
    speaking: false
  };

  function asset(rel) { return `${BASE}assets/${rel}`; }
  function dataUrl(rel) { return `${BASE}data/${rel}`; }

  async function loadSharedBrain() {
    document.body.style.backgroundImage = `url('${asset("bg_tavern_splash.webp")}')`;
    const iconEl = document.getElementById("brand-icon");
    if (iconEl) iconEl.src = asset("ic_the_f_tap.png");
    const coverEl = document.getElementById("cover-badge");
    if (coverEl) coverEl.src = asset("badge_the_cover.png");
    const railEl = document.getElementById("bar-ledge");
    if (railEl) railEl.src = asset("bar_counter_ledge.webp");
    const glassEl = document.getElementById("whiskey-prop");
    if (glassEl) glassEl.src = asset("prop_whiskey_glass.webp");
    const mastEl = document.getElementById("daily-masthead");
    if (mastEl) mastEl.src = asset("daily_masthead.webp");

    // Load all 5 dialect JSONs + wingman_bank + slang_ota from docs/data/
    const loads = DIALECTS.map(async (d) => {
      try {
        const res = await fetch(dataUrl(`dialects/${d.id}.json`));
        if (res.ok) state.banks[d.id] = await res.json();
      } catch (_) {}
    });
    loads.push(
      fetch(dataUrl("dialects/wingman_bank.json"))
        .then((r) => (r.ok ? r.json() : null))
        .then((j) => { if (j) state.wingmanBank = j; loadCharacterLibrary(state.character); })
        .catch(() => {})
    );
    loads.push(
      fetch(dataUrl("dialects/slang_ota.json"))
        .then((r) => (r.ok ? r.json() : null))
        .then((j) => { if (j) state.slangPack = j; })
        .catch(() => {})
    );
    loads.push(
      fetch(dataUrl("dialects/orange_barron_pack.json"))
        .then((r) => (r.ok ? r.json() : null))
        .then((j) => { if (j) BARRON_PACK = j; })
        .catch(() => {})
    );
    await Promise.all(loads);

    renderBartenderGrid();
    renderDialectChips();
    syncCharacterUI(false);
    rollBullet();
    rollWingman();
    renderDaily();
    resolveLatestReleaseLink();
  }

  function poseSrc(charId, pose) {
    return asset(`bartender_${charId}_${pose}.webp`);
  }

  function setPose(pose, statusText) {
    const sprite = document.getElementById("bartender-sprite");
    const status = document.getElementById("rail-status");
    if (sprite) sprite.src = poseSrc(state.character, pose);
    if (status && statusText) status.textContent = statusText;
  }

  function stopAnimations() {
    if (state.talkTimer) { clearTimeout(state.talkTimer); state.talkTimer = null; }
    if (state.actionTimer) { clearTimeout(state.actionTimer); state.actionTimer = null; }
  }

  function playTalkBurst(text) {
    stopAnimations();
    const words = Math.max(4, Math.min(18, (text || "").trim().split(/\s+/).length * 2));
    let step = 0;
    const tick = () => {
      if (step >= words) {
        setPose("idle", "TAP BARTENDER");
        return;
      }
      const open = step % 2 === 0;
      setPose(open ? "talk" : "idle", "SPEAKING...");
      step++;
      state.talkTimer = setTimeout(tick, open ? 145 : 110);
    };
    tick();
  }

  function triggerActionPose() {
    stopAnimations();
    const ch = CHARACTERS[state.character];
    if (ch.drinkSlide) {
      const glass = document.getElementById("whiskey-prop");
      if (glass) {
        glass.classList.remove("sliding");
        void glass.offsetWidth;
        glass.classList.add("sliding");
      }
    }
    if (state.character === "karen") {
      const seq = [
        ["action", 240],
        ["action_disgust", 320],
        ["action_manager", 460],
        ["action_disgust", 260],
        ["action_manager", 500],
        ["action", 300]
      ];
      let i = 0;
      const next = () => {
        if (i >= seq.length) { setPose("idle", "TAP BARTENDER"); return; }
        const [pose, ms] = seq[i++];
        setPose(pose, ch.actionLabel);
        state.actionTimer = setTimeout(next, ms);
      };
      next();
    } else {
      setPose("action", ch.actionLabel);
      state.actionTimer = setTimeout(() => setPose("idle", "TAP BARTENDER"), 1700);
    }
  }

  function showBubble(text, animateTalk = true) {
    const ch = CHARACTERS[state.character];
    const clean = finalizeText(text, state.character);
    document.getElementById("speech-who").textContent = ch.displayName.toUpperCase();
    document.getElementById("speech-text").textContent = clean;
    document.getElementById("speech-avatar").src = asset(`avatar_${ch.id}.png`);
    if (animateTalk) playTalkBurst(clean);
  }

  async function loadCharacterLibrary(cid) {
    if (state.charLibraries[cid]) return state.charLibraries[cid];
    try {
      const resp = await fetch(`data/character_libraries/${cid}.json`);
      if (resp.ok) {
        const data = await resp.json();
        state.charLibraries[cid] = data;
        return data;
      }
    } catch (_) {}
    return null;
  }

  function renderLibTarget(template, target) {
    const clean = (target || "").trim();
    if (clean) return template.replace(/\{target\}/g, clean);
    return template
      .replace(/,\s*\{target\}\s*([,!?.])/g, "$1")
      .replace(/\s+and\s+\{target\}\b/g, "")
      .replace(/\s+\{target\}\s*([,!?.])/g, "$1")
      .replace(/\{target\},\s*/g, "")
      .replace(/\s*\{target\}\s*/g, " ")
      .replace(/\s+([,!?.])/g, "$1")
      .replace(/([!?.])\s*,/g, "$1")
      .replace(/\s{2,}/g, " ")
      .trim();
  }

  function dealFromCharLibrary(cid, category) {
    const lib = state.charLibraries[cid];
    if (!lib || !Array.isArray(lib[category]) || !lib[category].length) return null;
    const pool = lib[category];
    const key = `${cid}:${category}`;
    let deck = state.charDecks[key];
    if (!deck || !deck.length) {
      deck = pool.map((_, idx) => idx);
      for (let i = deck.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));
        [deck[i], deck[j]] = [deck[j], deck[i]];
      }
      state.charDecks[key] = deck;
    }
    return pool[deck.pop()];
  }

  function composeThreePartRoast() {
    const ch = CHARACTERS[state.character];
    const libLine = dealFromCharLibrary(state.character, "bar");
    if (libLine) return finalizeText(libLine, state.character);
    const bank = state.banks[state.dialect] || {};
    const opener = pick(bank.openers, ch.defaultQuote);
    const core = pick(bank.cores, "The bar's closed for the night.");
    const closer = pick(bank.closers, "Catch you after coffee.");
    const slangList = (state.slangPack.slang_injections || {})[state.dialect] || [];
    const slangTag = slangList.length
      ? ` [${pick(slangList)} ${pick(state.slangPack.trending_hashtags || [], "#lastcall")}]`
      : "";

    let raw;
    if (state.character === "holy_one") {
      raw = `Peace be with your phone! ${opener} ${core} ${pick(HOLY_JOKES)} ${closer}`;
    } else if (state.character === "orange_barron") {
      return barronBarLine();
    } else if (state.character === "chill") {
      raw = `Easy does it. ${opener} ${core}${slangTag} ${closer}`;
    } else if (state.character === "karen") {
      raw = `Per house policy: ${opener} ${core}${slangTag} ${closer}`;
    } else if (state.character === "executive") {
      raw = `Notice of Cutoff: ${opener} ${core}${slangTag} ${closer}`;
    } else {
      raw = `${opener} ${core}${slangTag} ${closer}`;
    }
    return finalizeText(raw, state.character);
  }

  function rollBullet() {
    const target = (document.getElementById("bullet-target")?.value || "").trim();
    const libCat = `bullet_${state.bulletScenario || "drunk_friend"}`;
    const libBullet = dealFromCharLibrary(state.character, libCat);
    if (libBullet) {
      const out = finalizeText(renderLibTarget(libBullet, target), state.character);
      const el = document.getElementById("bullet-output");
      if (el) el.textContent = out;
      return out;
    }
    const greeting = target ? `Hey ${target}— ` : "";
    const bank = state.banks[state.dialect] || {};
    const baseLine = pick(bank.take_the_bullet, "Bartender stepping in—phone's locked behind the bar till morning.");
    const addon = SCENARIO_ADDONS[state.bulletScenario] || SCENARIO_ADDONS.drunk_friend;
    let raw;
    if (state.character === "holy_one") {
      raw = `${greeting}The Holy One here keeping the peace! Your friend's phone is resting till sunrise. ${pick(HOLY_JOKES)}`;
    } else if (state.character === "orange_barron") {
      const out = barronBulletLine(target, state.bulletScenario);
      const el = document.getElementById("bullet-output");
      if (el) el.textContent = out;
      return out;
    } else if (state.character === "karen") {
      raw = `${greeting}${baseLine} ${addon} Please respect posted hours.`;
    } else {
      raw = `${greeting}${baseLine} ${addon}`;
    }
    const out = finalizeText(raw, state.character);
    const el = document.getElementById("bullet-output");
    if (el) el.textContent = out;
    return out;
  }

  function rollWingman() {
    const target = (document.getElementById("wingman-target")?.value || "").trim();
    const libCat = `wingman_${state.wingmanTier || "unhinged"}`;
    const libWing = dealFromCharLibrary(state.character, libCat);
    if (libWing) {
      const out = finalizeText(renderLibTarget(libWing, target), state.character);
      const el = document.getElementById("wingman-output");
      if (el) el.textContent = out;
      return out;
    }
    const prefix = target ? `Yo ${target} — ` : "";
    const pool = state.wingmanBank[state.wingmanTier] || state.wingmanBank.unhinged || [];
    const excuse = pick(pool, "Phone's locked behind the bar till sunrise.");
    let raw;
    if (state.character === "holy_one") {
      raw = `${prefix}Blessings! ${excuse} Catch you tomorrow—also, ${pick(HOLY_JOKES)}`;
    } else if (state.character === "orange_barron") {
      const out = barronWingmanLine(target, state.wingmanTier);
      const el = document.getElementById("wingman-output");
      if (el) el.textContent = out;
      return out;
    } else if (state.character === "karen") {
      raw = `${prefix}${excuse} I expect full understanding here.`;
    } else {
      raw = `${prefix}${excuse}`;
    }
    const out = finalizeText(raw, state.character);
    const el = document.getElementById("wingman-output");
    if (el) el.textContent = out;
    return out;
  }

  function analyzeDropIn() {
    const raw = (document.getElementById("dropin-input")?.value || "").trim();
    const box = document.getElementById("dropin-result");
    if (!raw) {
      showToast("Paste a message first!");
      return;
    }
    if (!checkSafety(raw)) {
      const msg = "Rule #1 Hard Line triggered: profanity is welcome here, but explicit hate speech or threats of violence get shut down immediately.";
      box.textContent = msg;
      box.style.display = "block";
      showBubble(msg, true);
      return;
    }

    const letters = raw.replace(/[^a-zA-Z]/g, "");
    const upper = raw.replace(/[^A-Z]/g, "");
    const capsRatio = letters.length >= 6 ? upper.length / letters.length : 0;
    const exclaims = (raw.match(/[!?]/g) || []).length;
    const emojis = (raw.match(/[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}]/gu) || []).length;
    let score = 14 + Math.min(35, Math.round(capsRatio * 40)) + Math.min(25, exclaims * 4) + Math.min(25, emojis * 5);
    score = Math.min(100, score);

    const tags = [];
    if (capsRatio >= 0.45) tags.push("#allcaps");
    if (exclaims >= 3) tags.push("#panicburst");
    if (emojis >= 3) tags.push("#cringyuncle");
    if (!tags.length) tags.push("#lastcall");

    const summary = state.character === "orange_barron"
      ? barronDropInLine(score, tags)
      : `Chaos Score: ${score}/100 (${tags.join(" ")}) — ${composeThreePartRoast()}`;
    state.dropInCount += 1;
    box.textContent = summary;
    box.style.display = "block";
    showBubble(summary, true);
    renderDaily();
  }

  function renderDaily() {
    const ch = CHARACTERS[state.character];
    const dateStr = new Date().toLocaleDateString("en-US", {
      weekday: "long", month: "short", day: "numeric", year: "numeric"
    }).toUpperCase();
    const edNum = 100 + state.dropInCount + state.shredCount;
    const edCode = ch.isClean
      ? `CLEAN EDITION • NO. ${edNum}`
      : `VOL. V • NO. ${edNum}`;

    const headlines = {
      chill: "QUIET SHIFT BEHIND THE BAR — SMOOTH SAILING",
      karen: "ALL PATRONS IN COMPLIANCE — FOR NOW",
      executive: "OVERNIGHT RISK REPORT: ZERO INCIDENTS LOGGED",
      unfiltered: "MIRACLE ON BARSTOOL AVE: ZERO FUCKUPS INTERCEPTED SO FAR",
      holy_one: "PEACEFUL MORNING ON BARSTOOL AVE — BLESSED SILENCE ALL NIGHT",
      orange_barron: "TREMENDOUS NIGHT AT THE BAR — ZERO DISASTERS, THE BEST NUMBERS EVER"
    };

    const stories = {
      chill: `Easy morning, buddy. ${state.dropInCount} drop-in roast(s) and ${state.shredCount} shredded complaint(s) processed locally in RAM. Grab a coffee and enjoy the quiet.`,
      karen: `Policy audit complete. ${state.dropInCount} message(s) evaluated and ${state.shredCount} grievance slip(s) permanently shredded. Carry on in orderly fashion.`,
      executive: `Session audit confirms ${state.dropInCount} message check(s) and ${state.shredCount} shredded complaint(s). Everything stayed privately in your browser.`,
      unfiltered: `Well fuck me, your Bar Credit Score is sitting pretty at 850 (A+ REGULAR). ${state.dropInCount} drama thread(s) roasted and ${state.shredCount} petty complaint(s) dumped in the bin.`,
      holy_one: `Blessings on a calm morning! Your Bar Credit Score stands tall at 850—just like Noah, the greatest financier in history, who floated his stock while the whole world was in liquidation! ${state.shredCount} worry slip(s) peacefully recycled.`,
      orange_barron: `Folks, many people are saying your Bar Credit Score of 850 is the highest they've ever seen, believe me! ${state.dropInCount} chaotic text(s) handled and ${state.shredCount} complaint(s) shredded in record time.`
    };

    document.getElementById("daily-edition-code").textContent = edCode;
    document.getElementById("daily-date-line").textContent = `${dateStr} • PRIVATE SESSION`;
    document.getElementById("daily-headline").textContent = finalizeText(headlines[state.character], state.character);
    document.getElementById("daily-story").textContent = finalizeText(stories[state.character], state.character);

    const tagBox = document.getElementById("daily-tags");
    tagBox.innerHTML = "";
    const tags = (state.slangPack.trending_hashtags || ["#cringyuncle", "#lastcall", "#barclosed"]).slice(0, 5);
    tags.forEach((t, i) => {
      const span = document.createElement("span");
      span.className = "news-tag" + (i === 0 ? " crimson" : "");
      span.textContent = ch.isClean ? scrubProfanity(t) : t;
      tagBox.appendChild(span);
    });
  }

  function playDailyTts() {
    if (!("speechSynthesis" in window)) {
      showToast("Browser speech not available here.");
      return;
    }
    if (window.speechSynthesis.speaking) {
      window.speechSynthesis.cancel();
      setPose("idle", "TAP BARTENDER");
      return;
    }
    const headline = document.getElementById("daily-headline").textContent;
    const story = document.getElementById("daily-story").textContent;
    const utter = new SpeechSynthesisUtterance(`${headline}. ${story}`);
    utter.rate = state.character === "holy_one" ? 0.94 : 1.0;
    utter.onstart = () => playTalkBurst(`${headline} ${story}`);
    utter.onend = () => { stopAnimations(); setPose("idle", "TAP BARTENDER"); };
    window.speechSynthesis.speak(utter);
  }

  function shredComplaint() {
    const input = document.getElementById("complaint-input");
    const raw = (input?.value || "").trim();
    const outBox = document.getElementById("complaint-result");
    if (!raw) {
      const empty = state.character === "holy_one"
        ? "Write your worry on the slip before tossing it in the bin, my friend!"
        : "Write your complaint on the slip before tossing it in the bin!";
      outBox.textContent = empty;
      outBox.style.display = "block";
      return;
    }
    if (!checkSafety(raw)) {
      outBox.textContent = "Even the tavern trash can won't touch hate speech or violence threats. Keep it strictly petty.";
      outBox.style.display = "block";
      return;
    }
    state.shredCount += 1;
    input.value = "";
    const verdicts = {
      chill: "Complaint crumpled and tossed in the bin. Grab some coffee—you'll feel better in twenty minutes.",
      karen: "Your complaint has been noted, folded in thirds, and immediately shredded per House Policy.",
      executive: "Feedback logged, depreciated to zero, and incinerated. Matter closed.",
      unfiltered: "Crumpled, dunked, and shredded. Nobody gives a single fuck—felt good to write though, right?",
      holy_one: `Forgiven, folded, and peacefully recycled! ${pick(HOLY_JOKES)}`,
      orange_barron: BARRON_PACK ? pick(BARRON_PACK.complaint_verdicts) : "Shredded! Fastest shred in the history of trash cans, believe me!"
    };
    const msg = finalizeText(verdicts[state.character], state.character);
    outBox.textContent = msg;
    outBox.style.display = "block";
    showBubble(msg, true);
    renderDaily();
  }

  function renderBartenderGrid() {
    const grid = document.getElementById("bartender-grid");
    grid.innerHTML = "";
    Object.values(CHARACTERS).forEach((ch) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "bartender-btn" + (ch.id === state.character ? " active" : "");
      btn.innerHTML = `
        <img src="${asset(`avatar_${ch.id}.png`)}" alt="${ch.displayName}">
        <span class="b-name">${ch.shortLabel}</span>
        ${ch.isClean ? '<span class="b-tag">CLEAN</span>' : ''}
      `;
      btn.addEventListener("click", () => {
        state.character = ch.id;
        loadCharacterLibrary(ch.id);
        renderBartenderGrid();
        syncCharacterUI(true);
        rollBullet();
        rollWingman();
        renderDaily();
      });
      grid.appendChild(btn);
    });
  }

  function renderDialectChips() {
    const row = document.getElementById("dialect-row");
    row.innerHTML = "";
    DIALECTS.forEach((d) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "chip-btn" + (d.id === state.dialect ? " active" : "");
      btn.textContent = d.label;
      btn.addEventListener("click", () => {
        state.dialect = d.id;
        renderDialectChips();
        showBubble(composeThreePartRoast(), true);
        rollBullet();
        rollWingman();
      });
      row.appendChild(btn);
    });
  }

  function syncCharacterUI(speakLine) {
    const ch = CHARACTERS[state.character];
    document.getElementById("rail-name").textContent = ch.displayName.toUpperCase();
    const cleanPill = document.getElementById("clean-mode-pill");
    const dialectHdr = document.getElementById("dialect-header");
    if (cleanPill) cleanPill.classList.toggle("hidden", !ch.isClean);
    if (dialectHdr) {
      dialectHdr.textContent = ch.id === "orange_barron"
        ? "VOICE STYLE • EXCLUSIVE BARRON"
        : ch.isClean
          ? "SPEAKING STYLE • CLEAN MODE"
          : "SPEAKING STYLE";
    }
    setPose("idle", "TAP BARTENDER");
    showBubble(speakLine ? composeThreePartRoast() : ch.defaultQuote, speakLine);
  }

  function showToast(msg) {
    const t = document.getElementById("toast");
    if (!t) return;
    t.textContent = msg;
    t.classList.add("show");
    clearTimeout(t._timer);
    t._timer = setTimeout(() => t.classList.remove("show"), 2200);
  }

  async function copyText(text) {
    try {
      await navigator.clipboard.writeText(text);
      showToast("Copied to clipboard!");
    } catch (_) {
      showToast("Select & copy the text above.");
    }
  }

  async function resolveLatestReleaseLink() {
    const topBtn = document.getElementById("header-apk-btn");
    const mainBtn = document.getElementById("android-apk-btn");
    const statusEl = document.getElementById("apk-release-note");
    const voiceBtn = document.getElementById("voice-pack-btn");
    const carlinBtn = document.getElementById("carlin-pack-btn");
    try {
      const res = await fetch(REPO_RELEASES_API, { headers: { Accept: "application/vnd.github+json" } });
      if (!res.ok) throw new Error("No releases yet");
      const releases = await res.json();
      if (!Array.isArray(releases)) throw new Error("Invalid release list");

      // Find optional Voice Packs across Releases (e.g. permanent `Voices` release)
      const allAssets = releases.flatMap((r) => r.assets || []);
      const barronPack = allAssets.find((a) => /barron|trump/i.test(a.name || "") && /\.(zip|ftapvoice)$/i.test(a.name || ""));
      const carlinPack = allAssets.find((a) => /carlin/i.test(a.name || "") && /\.(zip|ftapvoice)$/i.test(a.name || ""));

      if (voiceBtn && barronPack && barronPack.browser_download_url) {
        const bMb = barronPack.size ? ` (${(barronPack.size / (1024 * 1024)).toFixed(0)} MB)` : "";
        voiceBtn.href = barronPack.browser_download_url;
        voiceBtn.textContent = `DOWNLOAD BARRON VOICE PACK${bMb}`;
        voiceBtn.style.display = "inline-flex";
      }
      if (carlinBtn && carlinPack && carlinPack.browser_download_url) {
        const cMb = carlinPack.size ? ` (${(carlinPack.size / (1024 * 1024)).toFixed(0)} MB)` : "";
        carlinBtn.href = carlinPack.browser_download_url;
        carlinBtn.textContent = `DOWNLOAD GEORGE CARLIN VOICE PACK${cMb}`;
        carlinBtn.style.display = "inline-flex";
      }

      // Find the newest release containing an Android .apk (ignores `Voices` release cleanly!)
      const apkRelease = releases.find((r) => (r.assets || []).some((a) => a.name && a.name.toLowerCase().endsWith(".apk")));
      const apk = apkRelease && (apkRelease.assets || []).find((a) => a.name && a.name.toLowerCase().endsWith(".apk"));

      if (apk && apk.browser_download_url) {
        const sizeMb = apk.size ? ` (${(apk.size / (1024 * 1024)).toFixed(1)} MB)` : "";
        const releaseUrl = apkRelease.html_url || REPO_RELEASES;
        if (topBtn) {
          topBtn.href = apk.browser_download_url;
          topBtn.textContent = `Get ${apk.name}`;
        }
        if (mainBtn) {
          mainBtn.href = apk.browser_download_url;
          mainBtn.textContent = `DOWNLOAD ${apk.name.toUpperCase()}${sizeMb}`;
        }
        if (statusEl) {
          statusEl.innerHTML = `Latest signed release: <strong>${apkRelease.tag_name || apk.name}</strong> • 100% Offline Standalone APK (Android 8+) • <a href="${releaseUrl}" target="_blank" rel="noopener">View Release Notes</a>`;
        }
        return;
      }
    } catch (_) {
      // Fallback straight to GitHub Releases page
    }
    if (topBtn) topBtn.href = REPO_RELEASES;
    if (mainBtn) mainBtn.href = REPO_RELEASES;
    if (statusEl) {
      statusEl.innerHTML = `Download the latest signed <strong>f-TAP</strong> APK directly from <a href="${REPO_RELEASES}" target="_blank" rel="noopener">GitHub Releases</a>.`;
    }
  }

  function wireEvents() {
    // Tabs
    document.querySelectorAll(".nav-tab").forEach((btn) => {
      btn.addEventListener("click", () => {
        document.querySelectorAll(".nav-tab").forEach((b) => b.classList.remove("active"));
        document.querySelectorAll(".tab-panel").forEach((p) => p.classList.remove("active"));
        btn.classList.add("active");
        const panel = document.getElementById(`panel-${btn.dataset.tab}`);
        if (panel) panel.classList.add("active");
      });
    });

    // Stage tap -> action pose + fresh roast
    document.getElementById("bartender-stage").addEventListener("click", () => {
      triggerActionPose();
      showBubble(composeThreePartRoast(), false);
    });

    document.getElementById("pour-roast-btn").addEventListener("click", () => {
      showBubble(composeThreePartRoast(), true);
    });

    // Take the Bullet scenario chips
    document.querySelectorAll("[data-scenario]").forEach((btn) => {
      btn.addEventListener("click", () => {
        document.querySelectorAll("[data-scenario]").forEach((b) => b.classList.remove("active"));
        btn.classList.add("active");
        state.bulletScenario = btn.dataset.scenario;
        rollBullet();
      });
    });
    document.getElementById("roll-bullet-btn").addEventListener("click", () => {
      const out = rollBullet();
      showBubble(out, true);
    });
    document.getElementById("copy-bullet-btn").addEventListener("click", () => {
      copyText(document.getElementById("bullet-output").textContent);
    });

    // Wingman tier chips
    document.querySelectorAll("[data-tier]").forEach((btn) => {
      btn.addEventListener("click", () => {
        document.querySelectorAll("[data-tier]").forEach((b) => b.classList.remove("active"));
        btn.classList.add("active");
        state.wingmanTier = btn.dataset.tier;
        rollWingman();
      });
    });
    document.getElementById("roll-wingman-btn").addEventListener("click", () => {
      const out = rollWingman();
      showBubble(out, true);
    });
    document.getElementById("copy-wingman-btn").addEventListener("click", () => {
      copyText(document.getElementById("wingman-output").textContent);
    });

    // Drop-In & Daily
    document.getElementById("dropin-btn").addEventListener("click", analyzeDropIn);
    document.getElementById("play-tts-btn").addEventListener("click", playDailyTts);
    document.getElementById("shred-btn").addEventListener("click", shredComplaint);

    // Info ('i') tooltips: hover works via CSS; click/tap toggles cleanly on mobile & desktop
    document.querySelectorAll(".info-tip").forEach((tip) => {
      tip.addEventListener("click", (e) => {
        e.stopPropagation();
        const wasOpen = tip.classList.contains("open");
        document.querySelectorAll(".info-tip.open").forEach((el) => el.classList.remove("open"));
        if (!wasOpen) tip.classList.add("open");
      });
    });
    document.addEventListener("click", () => {
      document.querySelectorAll(".info-tip.open").forEach((el) => el.classList.remove("open"));
    });
  }

  document.addEventListener("DOMContentLoaded", () => {
    wireEvents();
    loadSharedBrain();
  });
})();
