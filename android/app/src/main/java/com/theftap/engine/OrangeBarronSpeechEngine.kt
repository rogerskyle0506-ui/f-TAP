package com.theftap.engine

import com.theftap.model.BulletScenario
import com.theftap.model.WingmanHeatTier
import kotlin.random.Random

/**
 * EXCLUSIVE ORANGE BARRON SPEECH ENGINE ("THE WEAVE" CADENCE ALGORITHM)
 * - 100% isolated from all other bartenders, generation dialects, and generic Wingman excuses.
 * - Uses 4 authentic rhetorical patterns:
 *   (1) The Weave (mid-sentence parenthetical tangent)
 *   (2) Circular Escalation (claim -> intensify -> "nobody has ever seen anything like it")
 *   (3) Playful Nickname Callout ("Low-Energy Dave", "Sleepy Sarah")
 *   (4) Punchy Rally Verdict ("Sad!", "Total disaster!", "Believe me!", "Big league!")
 * - Generates 500,000+ unique combinations across Bar Roasts, Take the Bullet (4 scenarios),
 *   Wingman Excuses (3 tiers), Bouncer Intercepts, Drop-In Roasts, Shame Mode & Complaint Bin.
 * - Anti-repeat memory ensures every button tap always produces a fresh, different line.
 */
data class BarronLanguagePack(
    val nicknames: List<String>,
    val openers: List<String>,
    val weaves: List<String>,
    val barClaims: List<String>,
    val verdicts: List<String>,
    val bulletLeads: List<String>,
    val bulletVaultClaims: List<String>,
    val bulletDrunkFriend: List<String>,
    val bulletNeedyCoworker: List<String>,
    val bulletGroupChat: List<String>,
    val bulletExTexting: List<String>,
    val wingmanLeads: List<String>,
    val wingmanRealistic: List<String>,
    val wingmanGeneric: List<String>,
    val wingmanUnhinged: List<String>,
    val wingmanSignoffs: List<String>,
    val interceptOpeners: List<String>,
    val interceptCaps: List<String>,
    val interceptPanic: List<String>,
    val interceptEmoji: List<String>,
    val interceptStandard: List<String>,
    val interceptClosers: List<String>,
    val dropInOpeners: List<String>,
    val dropInRoasts: List<String>,
    val shameRoasts: List<String>,
    val complaintVerdicts: List<String>,
    val noSnitchMetaRoasts: List<String>
)

object OrangeBarronSpeechEngine {

    val DEFAULT_PACK = BarronLanguagePack(
        nicknames = listOf(
            "Low-Energy",
            "Sleepy",
            "Lyin'",
            "Crooked",
            "Lightweight",
            "Little",
            "Crazy",
            "Failing",
            "Shifty",
            "Sloppy",
            "Deranged",
            "Third-Rate",
            "Overrated",
            "Cryin'",
            "Diminished",
            "Total-Disaster"
        ),
        openers = listOf(
            "Listen, folks,",
            "Look, I'll tell you what,",
            "Many people are saying,",
            "Everybody knows it,",
            "Let me tell you something, folks.",
            "Frankly, it's unbelievable,",
            "You know what? I was just saying this.",
            "Believe me, folks,",
            "I have the best words, everybody agrees.",
            "Wait till you hear this one,",
            "Nobody talks about this, only me.",
            "Excuse me, excuse me,",
            "Here's the deal, folks,",
            "We're doing numbers nobody's ever seen.",
            "I'm looking at this phone right now.",
            "People come up to me all the time.",
            "Big announcement from behind the bar.",
            "Wrong! Totally wrong,",
            "Honestly, it's a total disgrace.",
            "You're not gonna believe what just happened."
        ),
        weaves = listOf(
            "By the way, tremendous phone, the best screen, everybody says so.",
            "A big, strong guy, tough guy, never cried a day in his life, came up to me with tears in his eyes and said, 'Sir, please lock this inbox'.",
            "True story, folks, ask anybody, the smartest people in the room.",
            "And the experts, total lightweights, they said, 'Sir, nobody can block texts like that'.",
            "I know more about sleep than anybody, probably more than the doctors, frankly.",
            "And by the way, look at the ratings on this bar, through the roof, bigger crowds than anybody.",
            "The haters won't report it, they hate seeing you get eight hours of sleep.",
            "I called my guy, great guy, top guy, I said 'Check the vault,' he came back and said, 'Sir, you're right, total lockdown'.",
            "Not a lot of people know this, I just figured it out, maybe the greatest discovery in phone history.",
            "We built a wall around your notifications, a big beautiful velvet rope, and the spammers are paying for it.",
            "And listen, I don't even need a teleprompter to tell you this, we do the weave, it's brilliant, professors study it.",
            "You look at what's happening in these group chats, total carnage, total mess, frankly.",
            "Everybody's talking about it, from Palm Beach to right here behind the bar.",
            "People call me up, very important people, they say, 'Sir, how is your Last Call so strong?'.",
            "We won Last Call once, we actually won it twice, some people say three times.",
            "And remember, we don't take bad deals after midnight, never have, never will.",
            "Somebody walked in tonight, looked at your screen, and said, 'Sir, I've never seen peace and quiet at these levels'.",
            "The losers out there are furious, totally furious, can't stand seeing a quiet phone.",
            "We're bringing sleep back, folks, bigger and better than ever before.",
            "My uncle, great genes, very smart guy, MIT, he told me years ago: never answer a 2 AM text."
        ),
        barClaims = listOf(
            "We locked the phone down, total lockdown, the likes of which the world has never seen.",
            "Your inbox is closed, completely closed, and frankly it's the smartest deal you've made all week.",
            "Nobody protects a good night's sleep better than me, not even close.",
            "These late-night texters are sending their worst messages, terrible punctuation, total catastrophe.",
            "We're putting a 100 percent tariff on every 2 AM text message starting right now.",
            "Last Call is active, it's huge, it's beautiful, and not a single clown is getting through the rope.",
            "We fired the notifications, folks, every last one of them, straight out the door.",
            "People are begging to get past this velvet rope, begging like dogs, and I told them: no chance.",
            "Your Bar Credit Score is soaring, record highs, numbers nobody thought were even possible.",
            "We're shutting down the midnight drama, day one, minute one, total peace and quiet.",
            "Look at these people texting after midnight, low energy, no stamina, total lightweights.",
            "I looked at your notifications and I said, 'What a mess, what a disaster, let's shut it all down.'",
            "We made a tremendous deal with your pillow: zero pings, zero rings, pure gold.",
            "Other apps? Total failures, leaky screens, terrible ratings. This bar? Pure perfection.",
            "You're going to wake up so rested you'll say, 'Sir, please, it's too much sleep, we can't take all this winning.'",
            "We put the phone in the vault, solid brass, top security, nobody's breaking in.",
            "Midnight regrets? Gone. Wiped out. Never happened. Total victory for you.",
            "Every single text after 11 PM is fake drama, folks, totally rigged against your morning.",
            "I told the bouncers: lock the doors, turn off the chimes, let the VIPs in and toss the rest.",
            "You have the best Do Not Disturb in the history of smartphones, everybody agrees.",
            "They tried to blow up your phone, failed miserably, total embarrassment for them.",
            "We're draining the group chat swamp tonight, folks, and it feels tremendous.",
            "Nobody knows more about shutting down a bar than me, I've closed the best bars, the biggest bars.",
            "Put the phone face down, get your beauty sleep, and we'll negotiate with these losers at 9 AM."
        ),
        verdicts = listOf(
            "Sad!",
            "Total disaster!",
            "Believe me!",
            "Tremendous!",
            "Many people are saying it!",
            "Big league!",
            "Everybody knows it!",
            "Nobody does it better, folks!",
            "Make Sleep Great Again!",
            "Total disgrace, bar's closed!",
            "You're fired, from this inbox!",
            "A total beauty, believe me!",
            "Winning! So much winning!",
            "Not happening, folks. Wrong!",
            "Historic silence, the best silence!",
            "Case closed, frankly, it's not even close!",
            "Huge win for your morning!",
            "Fake drama! Next!",
            "Nobody's ever seen anything like it!",
            "We'll talk tomorrow, maybe!"
        ),
        bulletLeads = listOf(
            "Listen {target}, The Orange Barron stepping in here.",
            "Excuse me, {target}, huge announcement from behind the bar.",
            "Look, {target}, I took over the phone, had to do it, folks.",
            "Big news, {target}: The Orange Barron is running this inbox tonight.",
            "Wrong time to text, {target}! The Orange Barron has the phone.",
            "Hold everything, {target}, I'm stepping in, somebody had to be the adult.",
            "Hello {target}, tremendous timing, just kidding, terrible timing. Barron here.",
            "Frankly, {target}, I had to confiscate this phone myself.",
            "Listen very carefully, {target}, The Orange Barron is on bouncer duty.",
            "People are telling me you're blowing up this phone, {target}. Not on my watch.",
            "Stop right there, {target}, Barron here, executive order on this text thread.",
            "Look what we have here, {target}, The Orange Barron took the wheel tonight.",
            "Breaking news for you, {target}: I locked the phone in the golden vault.",
            "Attention {target}, Barron speaking. Your message has been vetoed.",
            "Wait a second, {target}, The Orange Barron is screening all calls and texts.",
            "Sorry to tell you, {target}, I shut this whole chat down for the night."
        ),
        bulletVaultClaims = listOf(
            "Your friend's phone is locked in a tremendous brass vault until sunrise, total security.",
            "We put a massive velvet rope around this phone, nobody gets in, nobody gets out till 9 AM.",
            "I personally took their phone and put it behind the bar, best decision ever made, frankly.",
            "This device is in total Last Call lockdown, the strongest lockdown anybody's ever seen.",
            "We suspended all midnight replies effective immediately, 100 percent tariff on late texts.",
            "Their phone is officially off the grid, sleeping like a baby, doing tremendous numbers.",
            "I signed an executive order tonight: zero texting, zero drama, maximum sleep.",
            "This inbox is closed, completely shut down, until the morning shift opens up.",
            "We built a ten-foot wall around their notifications and it's holding beautifully.",
            "I told them to put the phone down, they came up to me, tears in their eyes, said 'Sir, thank you.'",
            "No replies are leaving this bar tonight, total silence, historic silence.",
            "Their phone is sitting right next to my golden coaster until morning coffee.",
            "We're putting this whole conversation on a tremendous pause until daylight.",
            "Zero bandwidth for midnight nonsense, I locked the screen myself, believe me.",
            "All outgoing texts have been fired for the evening. Every single one of them.",
            "This phone is under maximum bouncer protection, best security in the business."
        ),
        bulletDrunkFriend = listOf(
            "Go drink a huge glass of water, the best water, and we'll talk tomorrow!",
            "No 2 AM adventures on my watch, total disaster waiting to happen, believe me!",
            "You're texting at 2 AM, very low energy, very sloppy. Go to bed!",
            "Whatever wild idea you just had? Wrong! Terrible deal! Sleep it off!",
            "Nobody makes good decisions at this hour, everybody knows it. Call tomorrow!",
            "You're out there causing total chaos, not dragging your friend into it tonight!",
            "Order a cab, grab some fries, and stop hammering this phone. Sad!",
            "Big mistake texting this late, huge mistake. Try again after noon!",
            "Your friend is sleeping like a champion while you're spiraling. Goodnight!",
            "I've seen a lot of 2 AM texts, folks, and yours is one of the worst. Go home!",
            "We don't do midnight rescues, bad deal, terrible ROI. See you at brunch!",
            "Put your own phone down before you embarrass yourself further. Believe me!",
            "Tomorrow you'll thank me, you'll say 'Sir, locking that chat saved my dignity.'",
            "Total midnight meltdown right here. Bar's closed, go hit the pillow!"
        ),
        bulletNeedyCoworker = listOf(
            "Nobody answers work emails after hours, terrible deal, total disgrace!",
            "Clocked out means clocked out, folks. Take it up with the 9 AM shift!",
            "This off-the-clock ping? Worst work policy in history, frankly. Rejected!",
            "You want overtime answers for zero overtime pay? Bad deal! Not signing it!",
            "Put it in a memo for tomorrow morning, right now the office is totally closed!",
            "Very unfair to text about work tonight, everybody agrees, total witch hunt!",
            "I know business, nobody knows business better than me, and this can wait till 9 AM!",
            "Low-energy corporate panic at this hour? Sad! Circle back tomorrow!",
            "The board of directors, that's me, unanimously vetoed your after-hours request!",
            "Your friend is off the clock and winning at relaxation. Try Slack tomorrow!",
            "We're putting a massive tariff on after-hours work texts. Payable at 9 AM!",
            "Not an emergency, not even close, frankly it's fake urgency. Goodnight!",
            "Send a calendar invite like a winner instead of texting at night. Believe me!",
            "Zero corporate synergy happening behind this bar tonight. Dismissed!"
        ),
        bulletGroupChat = listOf(
            "This entire group chat is a total disaster, everybody talking, nobody making sense!",
            "We're shutting down the whole group chat, total swamp, had to drain it!",
            "Forty notifications in two minutes? Unbelievable! Total carnage, muted!",
            "Nobody has ever seen a group chat spiral this badly. Everybody go to bed!",
            "I muted the whole thread, tremendous mute, the loudest silence you've ever heard!",
            "Too many lightweights typing at once, this chat is officially on timeout!",
            "Fake drama in the group chat again! Your friend is sitting this circus out!",
            "I looked at these 30 unread messages and said, 'No way, folks, total mess!'",
            "All of you, put the phones down, stop the chaos, resume like civilized people tomorrow!",
            "The ratings on this group chat are tanking, worst thread in history, frankly!",
            "We built a huge wall between your friend and this chat. Working like magic!",
            "Not a single smart text in this whole thread tonight. Sad! Goodnight!",
            "Your friend opted out of the clown show, smartest move in the room, believe me!",
            "Group chat privileges revoked until sunrise. Take it up with management!"
        ),
        bulletExTexting = listOf(
            "Bad deal! We already renegotiated that contract and walked away, stay walked away!",
            "Texting an ex after midnight? Total catastrophe, historically terrible idea!",
            "That chapter is closed, folks, big beautiful wall between you two, believe me!",
            "I've seen bad deals, and replying to you at 2 AM is the worst deal in history!",
            "Not happening! Zero chance! Move along, plenty of winning ahead without this!",
            "Classic late-night trap, total fake nostalgia, folks! Nobody's falling for it!",
            "You had your shot, blew the ratings, and now you're back at 2 AM? Sad!",
            "I told your ex, excuse me, your friend, never go backwards, only forwards!",
            "Locked this thread tighter than Fort Knox, no midnight relapses on my watch!",
            "Wrong number, wrong hour, wrong decade! Go find somebody else to text!",
            "People are saying replying tonight would be a huge mistake, the biggest mistake!",
            "Total lightweight move sliding back in after dark. Denied at the velvet rope!",
            "That ship sailed, folks, huge ship, tremendous ship, and you missed boarding!",
            "No reunion tour tonight, zero tickets sold. Bar's closed, goodnight!"
        ),
        wingmanLeads = listOf(
            "Listen {target}, huge situation over here.",
            "Look {target}, I hate to tell you this, really hate it.",
            "Hey {target}, big things happening right now.",
            "Sorry {target}, total scheduling nightmare.",
            "Believe me {target}, I wanted to make it, nobody wanted to go more than me.",
            "Quick update {target}, very important people involved.",
            "Frankly {target}, you wouldn't believe the night I'm having.",
            "Hey {target}, the phone's been ringing off the hook all evening.",
            "Bad news {target}, total logjam over here.",
            "Listen closely {target}, top-level priority just came up.",
            "Excuse me {target}, massive development on my end.",
            "Gotta be honest with you {target}, tremendous complication.",
            "Big raincheck needed {target}, huge raincheck.",
            "Look {target}, everybody's pulling me in ten directions tonight."
        ),
        wingmanRealistic = listOf(
            "I'm locked in back-to-back calls with some very important people, huge deals on the table, and my battery is sitting at two percent.",
            "I had a massive, exhausting day, worked harder than anybody, and I'm already half-asleep before the 9 o'clock news.",
            "Traffic out here is a total disaster, worst gridlock anyone's ever seen, I'm turning the car around and calling it a night.",
            "My schedule just blew up completely, three urgent meetings moved to tomorrow morning, gotta prepare like a champion.",
            "I caught a nasty little head cold, not feeling tremendous, so I'm resting up instead of spreading a disaster.",
            "My phone signal in this building is a total disgrace, zero bars, dropping calls left and right.",
            "Family dinner ran way late, great family, tremendous food, everybody talking, and I'm completely wiped out now.",
            "Got stuck finishing a huge project deadline tonight, total crunch, can't break away without losing the deal.",
            "My car's check-engine light just lit up like a Christmas tree, total lemon, gotta deal with it before going anywhere.",
            "I double-booked myself, happens when you're in huge demand, folks, and I'm trapped at this other obligation.",
            "Power just flickered out in my neighborhood, third-world grid, frankly, so I'm saving my phone battery for the morning.",
            "I'm up at 5:30 AM sharp tomorrow for a massive morning, so I'm shutting the whole operation down early tonight.",
            "Stuck waiting on a contractor who showed up three hours late, total amateur hour, so my whole evening is cooked.",
            "Just got home from a brutal gym session, great stamina, unbelievable workout, and my legs are totally done.",
            "My Wi-Fi and cell service both crashed at the exact same time, worst carrier in history, barely got this text out.",
            "I promised I'd help a close friend move heavy furniture tonight, huge favor, everybody loves me for it, totally beat.",
            "Got hit with a surprise early flight tomorrow morning, gotta pack the bags and get some real sleep.",
            "Honestly I'm running on fumes today, even the strongest people need a night off to recharge, believe me."
        ),
        wingmanGeneric = listOf(
            "I'm in the middle of very big things right now, can't get into details, we'll circle back tomorrow.",
            "Total madhouse over here tonight, everybody wants a piece of my time, I'll call you when the dust settles.",
            "My night just went completely sideways, total mess, gonna have to take a big raincheck.",
            "Huge stuff happening behind the scenes right now, zero free minutes on the calendar tonight.",
            "I'm tied up on something massive, can't break away, let's reschedule and make it tremendous.",
            "Phone's going straight into airplane mode for the evening, gotta clear my head and reset.",
            "Everything got pushed back two hours on my end, total logjam, so I'm out for tonight.",
            "Can't swing it this evening, folks, way too many moving parts to juggle at once.",
            "I'm swamped, record-level busy, nobody's ever been busier, catch you on the flip side.",
            "Plans got completely derailed by a last-minute crisis, not my fault, total disaster, talk tomorrow.",
            "Taking a mandatory quiet night off the grid so I'm sharp for tomorrow's deals.",
            "I've got ten people waiting on me right now, zero chance I can step out tonight.",
            "Schedule is a complete traffic jam today, let's lock in a better time next week, a much better time.",
            "Shutting down early tonight, completely maxed out, we'll make a great plan soon.",
            "Too much chaos on my plate this evening, gotta clean house first before hanging out.",
            "I'm stuck handling a huge headache right now, boring details, trust me, I'll text you tomorrow.",
            "Not in the cards tonight, unfortunately, big priorities popped up out of nowhere.",
            "Going dark on notifications for the rest of the night, I'll hit you up after coffee."
        ),
        wingmanUnhinged = listOf(
            "I'm stuck negotiating a historic peace treaty between my neighbor's lawnmower and a rogue flock of Canada geese, total standoff, huge tension.",
            "A giant golden chandelier just fell in my hallway, tremendous chandelier, very expensive, and I'm supervising the entire cleanup operation myself.",
            "I'm currently debating a guy at the marina about whether you'd rather face a ten-foot shark or a sinking electric boat battery, fascinating stuff, can't leave.",
            "My smart fridge just locked me out and accused me of eating too many midnight steaks, total witch hunt by Big Appliance, I'm fighting it in the kitchen.",
            "Three five-star generals just knocked on my door with tears in their eyes saying 'Sir, only you can assemble this IKEA bookshelf', total emergency.",
            "I accidentally started a bidding war on a life-size brass eagle statue at an online auction and I refuse to lose to some lightweight in Ohio.",
            "The neighborhood HOA tried to fine me for having the brightest porch lights in history, huge lights, visible from space, so I'm holding a midnight press conference on my driveway.",
            "My Roomba went totally rogue, trapped the cat in the pantry, and now I'm negotiating a hostage exchange, worst robot deal ever made.",
            "I'm busy building a twelve-foot privacy hedge around my Wi-Fi router because the guy next door has been freeloading my bandwidth, sad!",
            "I just discovered my toaster has been under-toasting my bagels for six months, rigged dial, total scam, and I'm conducting a full forensic audit.",
            "A very famous chef called me personally, great guy, begging me to judge an emergency midnight meatloaf competition, couldn't say no.",
            "My smoke alarm started chirping every thirty seconds, low battery, terrible craftsmanship, so I'm up on a ladder declaring war on the ceiling.",
            "I got trapped in an elevator with a guy who tried to pitch me a crypto coin named after his iguana, total disaster, still waiting on maintenance.",
            "I'm busy redesigning my entire living room in pure marble and gold leaf, looks like a palace, frankly, can't step away from the contractors.",
            "A raccoon tried to break into my garage wearing what looked like a tiny tuxedo, high-class thief, honestly, and I'm building a border wall around the trash cans.",
            "I'm on hold with the cable company for hour four, total monopoly, worst hold music in history, and I'm too stubborn to hang up now.",
            "My Alexa started siding with my ex during an argument, totally biased algorithm, so I'm holding a formal impeachment hearing in the living room.",
            "I accidentally ordered forty pounds of gourmet steak sauce instead of four bottles and now I'm running a massive logistics warehouse in my kitchen.",
            "I'm busy giving a three-hour unscripted speech to my houseplant about winning, it's growing twice as fast already, unbelievable results.",
            "My neighbor challenged me to a midnight putting contest on my carpet, I've got a tremendous short game, everybody knows it, can't walk away now."
        ),
        wingmanSignoffs = listOf(
            "Everybody says so, talk tomorrow!",
            "Total raincheck, the best raincheck. Believe me!",
            "We'll make a huge plan next week, tremendous!",
            "Big things coming soon. Goodnight!",
            "You'll understand, smart people always understand!",
            "Catch you tomorrow, folks, stay winning!",
            "Frankly, it's for the best. Talk soon!",
            "Nobody reschedules better than me, promise!",
            "Huge apologies, the biggest apologies. See you soon!",
            "Let's touch base at 9 AM sharp, tremendous!",
            "Take care, stay strong, we'll link up soon!",
            "Not ideal, total mess, we'll fix it tomorrow!",
            "Consider it tabled until morning. Believe me!",
            "We're gonna make next weekend huge, the biggest!"
        ),
        interceptOpeners = listOf(
            "We stopped {nick_who} right at the door!",
            "Total catastrophe avoided, {nick_who} tried breaking through!",
            "Look who's hammering the phone, {nick_who}!",
            "Bounced {nick_who} straight out of the inbox!",
            "Huge block on {nick_who}, folks, historic block!",
            "Denied! {nick_who} just hit the velvet rope at full speed!",
            "Frankly, {nick_who} should be embarrassed texting this late!",
            "Executive veto on {nick_who}, shut down instantly!",
            "Nobody's letting {nick_who} ruin your sleep tonight!",
            "Caught {nick_who} trying to sneak past Last Call!",
            "Another failed midnight raid by {nick_who}!",
            "We slammed the vault door right on {nick_who}!"
        ),
        interceptCaps = listOf(
            "Screaming in ALL CAPS like a total lightweight!",
            "Hitting Caps Lock over and over, very unhinged, very sloppy!",
            "Yelling in big capital letters, low energy, zero composure!",
            "ALL-CAPS meltdown at this hour? Total disgrace!",
            "Typing in giant letters like anybody's intimidated, wrong!",
            "Shouting in ALL CAPS into a locked vault, sad!"
        ),
        interceptPanic = listOf(
            "Full-blown panic burst, question marks everywhere, total meltdown!",
            "Rapid-fire panicking in your notifications, zero stamina!",
            "Crashing out like a failing cable network, unbelievable!",
            "Sending frantic bursts nonstop, total amateur hour!",
            "Complete panic mode, folks, nobody's ever seen anything so messy!",
            "Hammering the send button in pure desperation, sad!"
        ),
        interceptEmoji = listOf(
            "Dropping a massive wall of emojis, worst punctuation in history!",
            "Flooding the screen with cartoons instead of real words, total lightweight!",
            "An embarrassing avalanche of crying-laughing emojis, frankly, it's tragic!",
            "Spamming emojis like a third-rate amateur, nobody respects it!",
            "More emojis than actual thoughts, total disaster!",
            "Emoji flood bounced straight back to sender, weak!"
        ),
        interceptStandard = listOf(
            "Trying to slide into your peace and quiet after Last Call!",
            "Thinking they can interrupt your tremendous sleep, wrong!",
            "Sending midnight nonsense when the bar is clearly closed!",
            "Trying to sneak a bad deal into your inbox after hours!",
            "Pinging your phone with zero VIP clearance, not happening!",
            "Showing up at the velvet rope without an invite, embarrassing!"
        ),
        interceptClosers = listOf(
            "Put 'em straight in the vault, very bad deal for {who}, believe me!",
            "Total silence maintained. Make Sleep Great Again!",
            "86'd to the curb, nobody blocks better than us, folks!",
            "Zero chimes, zero wake-up, pure winning!",
            "Locked out until morning, everybody agrees it's the right call!",
            "Fired from your lock screen! Next!",
            "They're furious outside the rope, folks, tremendous job!",
            "Stored silently in RAM, you'll laugh about it over morning coffee!",
            "Historic defense of your pillow tonight, believe me!",
            "Case closed, not even a single vibration got through!",
            "Total victory for Last Call. Sleep like a champion!",
            "Big beautiful wall held strong against {who}!"
        ),
        dropInOpeners = listOf(
            "Folks, look at this message, I've seen thousands of texts, and this one is a total disaster!",
            "Honestly, whoever wrote this? Very low energy, very confused, frankly embarrassing!",
            "Let me read this, wait, is this real? Total catastrophe, nobody writes worse texts than this!",
            "People are looking at this screenshot and saying, 'Sir, this might be the messiest text in history!'",
            "Unbelievable! You actually had to read this nonsense? Total disgrace!",
            "I've negotiated with tough people all over the world, and this text is pure lightweight drama!",
            "Look at the tone here, total witch hunt, zero logic, completely off the rails!",
            "Wrong! Everything in this message is wrong, from the first word to the last!",
            "What a failing, low-rating rant this is, honestly, it's sad to even look at!",
            "Big mistake by whoever hit Send on this, huge mistake, everybody knows it!",
            "This message has zero stamina, zero class, and maximum midnight desperation!",
            "I showed this text to a panel of top experts, they couldn't believe how bad it was!",
            "Classic fake outrage right here, folks, pure nonsense wrapped in terrible grammar!",
            "We're looking at a Grade-A meltdown right on your screen, believe me!"
        ),
        dropInRoasts = listOf(
            "Don't even think about replying, that's a terrible deal, the worst deal in the history of texting.",
            "Leave them on Read, it drives the haters crazy, totally crazy, best move in the book.",
            "Put this straight into the mental trash can where failing drama belongs.",
            "They want a reaction so badly, give them zero, absolute zero, total silence.",
            "You're playing 4D chess while they're losing at checkers in your DMs.",
            "If you reply to this tonight, you're giving away all your leverage, never give up leverage!",
            "Mute the thread, pour yourself something cold, and let them talk to a brick wall.",
            "By tomorrow morning they'll realize what a total fool they made of themselves.",
            "Not worth two seconds of your battery life, and you've got a tremendous battery.",
            "Walk away like a winner, let this circus burn itself out without an audience.",
            "You don't argue with people who have zero ratings, you just close the bar.",
            "Every word you don't send back is a huge victory, believe me.",
            "Lock the phone, hit the pillow, and let them stew in their own bad decisions.",
            "Honestly, ignoring this message is going to be the smartest thing you do all week."
        ),
        shameRoasts = listOf(
            "Wrong! Total disaster on that answer, folks. Sit in Shame Mode for {cd} seconds, many people say it's the toughest alarm ever built!",
            "Strike two! Honestly, not great, believe me. Nobody misses like that. Wait {cd} seconds and start winning!",
            "Unbelievable! A complete catastrophe on the math. The bell stays loud for {cd} more seconds, wake up!",
            "Very low-energy answer right there, sleepy, very sleepy! Take {cd} seconds and bring back the stamina!",
            "Rigged math? No, you're just still half-asleep, folks! Enjoy {cd} seconds of tremendous alarm music!",
            "The experts are watching you fumble this alarm, total embarrassment! {cd}-second timeout, believe me!",
            "Wrong! Totally wrong! Even my guy in the back got that one right, sit with the bell for {cd} seconds!",
            "Failing numbers on the Sobriety Lock! Worst morning score in history! Wait {cd} seconds and try again!",
            "You're getting crushed by simple arithmetic, folks, sad! {cd} seconds in the penalty box!",
            "Big mistake rushing that answer, huge mistake! Listen to this beautiful bell for {cd} more seconds!",
            "Nobody has ever missed that badly before coffee, historic miss! {cd}-second Shame Mode!",
            "Wake up like a champion! That answer was a total lightweight effort, wait {cd} seconds and make it tremendous!"
        ),
        complaintVerdicts = listOf(
            "Shredded! Fastest shred in the history of trash cans, believe me. Nobody files complaints better, right into the bin!",
            "We took your complaint, we crumpled it, tremendous crumple, and we threw it right out. Total non-issue, folks!",
            "Many people are saying that was the worst complaint they've ever seen, so I shredded it immediately. You're welcome!",
            "Huge shred, folks! Zero drama allowed behind my bar, frankly, your complaint was a total disaster so we binned it.",
            "Massive win! Shredded in 4K, everybody is talking about how cleanly that trash can handled it, believe me!",
            "You're fired, straight into the brass bin! Complaint eliminated, zero trace, total victory!",
            "A big strong janitor came up to me with tears in his eyes and said, 'Sir, I've never seen a complaint shredded so beautifully.'",
            "Fake grievances! Crumpled, dunked, and gone forever, now get back to winning!",
            "I signed an executive order shredding that rant permanently. Best paperwork I've done all day!",
            "Total swamp of a complaint, we drained it straight into the trash can. Tremendous!",
            "Put a 100 percent tariff on whining tonight, complaint rejected and incinerated, believe me!",
            "Case closed! Gone! Vanished like a lightweight's poll numbers, felt great to toss it, right?"
        ),
        noSnitchMetaRoasts = listOf(
            "Oh, you liked that, didn't you? Screenshotting me roasting you, frankly, I don't blame you, tremendous face, best ratings in history! Believe me!",
            "Wait a minute, you just took a screenshot of the No-Snitch screen?! Huge fan behavior, folks! Frame it in gold, everybody's gonna love it!",
            "Caught you screenshotting the roast! A big strong guy came up to me with tears in his eyes and said, 'Sir, this is the funniest screenshot I've ever seen!' Tremendous!",
            "Look at you saving a receipt of yourself getting yelled at! You liked that, didn't you? Big league entertainment, folks, nobody roasts better than me!",
            "Two screenshots in five seconds?! Total paparazzi energy! Go ahead, share that one, the ratings are gonna go through the roof, believe me!",
            "Oh, you want a souvenir of The Orange Barron putting you in your place? Smart move, collector's item, very valuable, many people are saying it!",
            "Screenshotting the No-Snitch screen! Classic! We'll allow THAT one, still zero leaks from behind the bar, total wall, pure perfection!",
            "I knew you'd snap a picture of that! Look at this lighting, look at this suit, best No-Snitch screen ever built, not even close! Huge win for you!",
            "You actually took a screenshot of getting busted?! Frankly, I respect the hustle, share it with the group chat, tell 'em The Barron sent you!",
            "Double-snitching on yourself! Unbelievable! You liked getting yelled at, didn't you? Everybody loves the show, total blockbuster!",
            "Go ahead, keep that screenshot, it's a beauty, maybe the greatest screenshot in the history of screenshots! Just don't try it on the real bar, folks!",
            "Caught red-handed AGAIN, taking a trophy pic of the No-Snitch screen! Huge ratings, huge laughs, zero actual secrets leaked! Winning!"
        )
    )

    @Volatile
    private var loadedPack: BarronLanguagePack = DEFAULT_PACK

    private val historyLock = Any()
    private val RE_MULTI_SPACE = Regex("""\s{2,}""")
    private val lastOutputByChannel = HashMap<String, String>()

    fun loadFromJson(rawJson: String): BarronLanguagePack {
        val vibesBody = SlangPackParser.extractObjectBody(rawJson, "intercept_vibes") ?: rawJson
        val parsed = BarronLanguagePack(
            nicknames = SlangPackParser.extractStringArray(rawJson, "nicknames").ifEmpty { DEFAULT_PACK.nicknames },
            openers = SlangPackParser.extractStringArray(rawJson, "openers").ifEmpty { DEFAULT_PACK.openers },
            weaves = SlangPackParser.extractStringArray(rawJson, "weaves").ifEmpty { DEFAULT_PACK.weaves },
            barClaims = SlangPackParser.extractStringArray(rawJson, "bar_claims").ifEmpty { DEFAULT_PACK.barClaims },
            verdicts = SlangPackParser.extractStringArray(rawJson, "verdicts").ifEmpty { DEFAULT_PACK.verdicts },
            bulletLeads = SlangPackParser.extractStringArray(rawJson, "bullet_leads").ifEmpty { DEFAULT_PACK.bulletLeads },
            bulletVaultClaims = SlangPackParser.extractStringArray(rawJson, "bullet_vault_claims").ifEmpty { DEFAULT_PACK.bulletVaultClaims },
            bulletDrunkFriend = SlangPackParser.extractStringArray(rawJson, "bullet_drunk_friend").ifEmpty { DEFAULT_PACK.bulletDrunkFriend },
            bulletNeedyCoworker = SlangPackParser.extractStringArray(rawJson, "bullet_needy_coworker").ifEmpty { DEFAULT_PACK.bulletNeedyCoworker },
            bulletGroupChat = SlangPackParser.extractStringArray(rawJson, "bullet_group_chat").ifEmpty { DEFAULT_PACK.bulletGroupChat },
            bulletExTexting = SlangPackParser.extractStringArray(rawJson, "bullet_ex_texting").ifEmpty { DEFAULT_PACK.bulletExTexting },
            wingmanLeads = SlangPackParser.extractStringArray(rawJson, "wingman_leads").ifEmpty { DEFAULT_PACK.wingmanLeads },
            wingmanRealistic = SlangPackParser.extractStringArray(rawJson, "wingman_realistic").ifEmpty { DEFAULT_PACK.wingmanRealistic },
            wingmanGeneric = SlangPackParser.extractStringArray(rawJson, "wingman_generic").ifEmpty { DEFAULT_PACK.wingmanGeneric },
            wingmanUnhinged = SlangPackParser.extractStringArray(rawJson, "wingman_unhinged").ifEmpty { DEFAULT_PACK.wingmanUnhinged },
            wingmanSignoffs = SlangPackParser.extractStringArray(rawJson, "wingman_signoffs").ifEmpty { DEFAULT_PACK.wingmanSignoffs },
            interceptOpeners = SlangPackParser.extractStringArray(rawJson, "intercept_openers").ifEmpty { DEFAULT_PACK.interceptOpeners },
            interceptCaps = SlangPackParser.extractStringArray(vibesBody, "caps").ifEmpty { DEFAULT_PACK.interceptCaps },
            interceptPanic = SlangPackParser.extractStringArray(vibesBody, "panic").ifEmpty { DEFAULT_PACK.interceptPanic },
            interceptEmoji = SlangPackParser.extractStringArray(vibesBody, "emoji").ifEmpty { DEFAULT_PACK.interceptEmoji },
            interceptStandard = SlangPackParser.extractStringArray(vibesBody, "standard").ifEmpty { DEFAULT_PACK.interceptStandard },
            interceptClosers = SlangPackParser.extractStringArray(rawJson, "intercept_closers").ifEmpty { DEFAULT_PACK.interceptClosers },
            dropInOpeners = SlangPackParser.extractStringArray(rawJson, "dropin_openers").ifEmpty { DEFAULT_PACK.dropInOpeners },
            dropInRoasts = SlangPackParser.extractStringArray(rawJson, "dropin_roasts").ifEmpty { DEFAULT_PACK.dropInRoasts },
            shameRoasts = SlangPackParser.extractStringArray(rawJson, "shame_roasts").ifEmpty { DEFAULT_PACK.shameRoasts },
            complaintVerdicts = SlangPackParser.extractStringArray(rawJson, "complaint_verdicts").ifEmpty { DEFAULT_PACK.complaintVerdicts },
            noSnitchMetaRoasts = SlangPackParser.extractStringArray(rawJson, "no_snitch_meta_roasts").ifEmpty { DEFAULT_PACK.noSnitchMetaRoasts }
        )
        loadedPack = parsed
        return parsed
    }

    fun estimatedTotalCombinations(pack: BarronLanguagePack = loadedPack): Long {
        // Bar has 2 weave placements (opener+claim+weave+verdict, opener+weave+claim+verdict) + direct cadence
        val bar = (pack.openers.size.toLong() * pack.barClaims.size * pack.weaves.size * pack.verdicts.size * 2L) +
            (pack.openers.size.toLong() * pack.barClaims.size * pack.verdicts.size)
        val bulletScenarios = (pack.bulletDrunkFriend.size + pack.bulletNeedyCoworker.size +
            pack.bulletGroupChat.size + pack.bulletExTexting.size).toLong()
        val bullet = pack.bulletLeads.size.toLong() * pack.bulletVaultClaims.size * bulletScenarios *
            (pack.weaves.size + pack.verdicts.size).toLong()
        val wingBase = pack.wingmanLeads.size.toLong() *
            (pack.wingmanRealistic.size + pack.wingmanGeneric.size + pack.wingmanUnhinged.size) *
            pack.wingmanSignoffs.size
        val wingWeave = pack.wingmanLeads.size.toLong() * pack.wingmanUnhinged.size *
            pack.weaves.size * pack.wingmanSignoffs.size
        val intercept = pack.interceptOpeners.size.toLong() * pack.nicknames.size *
            (pack.interceptCaps.size + pack.interceptPanic.size + pack.interceptEmoji.size + pack.interceptStandard.size) *
            pack.interceptClosers.size
        val dropIn = pack.dropInOpeners.size.toLong() * pack.dropInRoasts.size *
            pack.verdicts.size * (1L + pack.weaves.size)
        return bar + bullet + wingBase + wingWeave + intercept + dropIn
    }

    fun composeBarLine(
        rng: Random = Random.Default,
        pack: BarronLanguagePack = loadedPack
    ): String = generateFresh("bar") {
        val opener = pick(pack.openers, rng)
        val claim = pick(pack.barClaims, rng)
        val weave = pick(pack.weaves, rng)
        val verdict = pick(pack.verdicts, rng)
        when (rng.nextInt(3)) {
            0 -> joinSmoothly(opener, claim, weave, verdict)
            1 -> joinSmoothly(opener, weave, claim, verdict)
            else -> joinSmoothly(opener, claim, verdict)
        }
    }

    fun composeTakeTheBullet(
        senderName: String = "",
        scenario: BulletScenario = BulletScenario.DRUNK_FRIEND,
        rng: Random = Random.Default,
        pack: BarronLanguagePack = loadedPack
    ): String = generateFresh("bullet_${scenario.id}") {
        val cleanTarget = senderName.trim()
        val rawLead = pick(pack.bulletLeads, rng)
        val lead = if (cleanTarget.isNotEmpty()) {
            rawLead.replace("{target}", cleanTarget)
        } else {
            rawLead
                .replace(", {target}", ", folks")
                .replace(" {target}", " folks")
                .replace("{target}", "folks")
        }
        val vault = pick(pack.bulletVaultClaims, rng)
        val scenarioLine = when (scenario) {
            BulletScenario.DRUNK_FRIEND -> pick(pack.bulletDrunkFriend, rng)
            BulletScenario.NEEDY_COWORKER -> pick(pack.bulletNeedyCoworker, rng)
            BulletScenario.CHAOTIC_GROUP_CHAT -> pick(pack.bulletGroupChat, rng)
            BulletScenario.EX_TEXTING -> pick(pack.bulletExTexting, rng)
        }
        val useWeave = rng.nextInt(3) == 0
        if (useWeave) {
            val weave = pick(pack.weaves, rng)
            joinSmoothly(lead, vault, weave, scenarioLine)
        } else {
            val verdict = pick(pack.verdicts, rng)
            joinSmoothly(lead, vault, scenarioLine, verdict)
        }
    }

    fun composeWingmanExcuse(
        tier: WingmanHeatTier = WingmanHeatTier.UNHINGED,
        targetName: String = "",
        rng: Random = Random.Default,
        pack: BarronLanguagePack = loadedPack
    ): String = generateFresh("wingman_${tier.id}") {
        val cleanTarget = targetName.trim()
        val rawLead = pick(pack.wingmanLeads, rng)
        val lead = if (cleanTarget.isNotEmpty()) {
            rawLead.replace("{target}", cleanTarget)
        } else {
            rawLead
                .replace(" {target}", "")
                .replace("{target}", "folks")
        }
        val excuse = when (tier) {
            WingmanHeatTier.REALISTIC -> pick(pack.wingmanRealistic, rng)
            WingmanHeatTier.GENERIC -> pick(pack.wingmanGeneric, rng)
            WingmanHeatTier.UNHINGED -> pick(pack.wingmanUnhinged, rng)
        }
        val signoff = pick(pack.wingmanSignoffs, rng)
        if (tier == WingmanHeatTier.UNHINGED && rng.nextInt(3) == 0) {
            val weave = pick(pack.weaves, rng)
            joinSmoothly(lead, excuse, weave, signoff)
        } else {
            joinSmoothly(lead, excuse, signoff)
        }
    }

    fun composeInterceptQuip(
        sender: String,
        analysis: ChaosScorer.MessageAnalysis,
        rng: Random = Random.Default,
        pack: BarronLanguagePack = loadedPack
    ): String = generateFresh("intercept") {
        val who = sender.trim().ifEmpty { "this lightweight" }
        val nick = pick(pack.nicknames, rng)
        val nickWho = "$nick $who"
        val opener = pick(pack.interceptOpeners, rng).replace("{nick_who}", nickWho).replace("{who}", who)
        val vibe = when {
            analysis.isAllCapsShout -> pick(pack.interceptCaps, rng)
            analysis.isPanicBurst -> pick(pack.interceptPanic, rng)
            analysis.isEmojiFlood -> pick(pack.interceptEmoji, rng)
            else -> pick(pack.interceptStandard, rng)
        }
        val closer = pick(pack.interceptClosers, rng).replace("{who}", who)
        "$opener $vibe $closer"
    }

    fun composeDropInRoast(
        analysis: ChaosScorer.MessageAnalysis,
        rng: Random = Random.Default,
        pack: BarronLanguagePack = loadedPack
    ): String = generateFresh("dropin") {
        val scoreSummary = "Chaos Score ${analysis.chaosPoints}."
        val opener = pick(pack.dropInOpeners, rng)
        val roast = pick(pack.dropInRoasts, rng)
        val verdict = pick(pack.verdicts, rng)
        if (rng.nextInt(2) == 0) {
            val weave = pick(pack.weaves, rng)
            joinSmoothly(scoreSummary, opener, weave, roast, verdict)
        } else {
            joinSmoothly(scoreSummary, opener, roast, verdict)
        }
    }

    fun composeShameRoast(
        cooldownSeconds: Int,
        rng: Random = Random.Default,
        pack: BarronLanguagePack = loadedPack
    ): String = generateFresh("shame") {
        pick(pack.shameRoasts, rng).replace("{cd}", cooldownSeconds.toString())
    }

    fun composeComplaintVerdict(
        rng: Random = Random.Default,
        pack: BarronLanguagePack = loadedPack
    ): String = generateFresh("complaint") {
        pick(pack.complaintVerdicts, rng)
    }


    fun composeNoSnitchMetaRoast(
        rng: Random = Random.Default,
        pack: BarronLanguagePack = loadedPack
    ): String = generateFresh("no_snitch_meta") {
        pick(pack.noSnitchMetaRoasts, rng)
    }

    private fun generateFresh(channel: String, generator: () -> String): String {
        val prev = synchronized(historyLock) { lastOutputByChannel[channel] }
        var candidate = generator()
        var tries = 0
        while (candidate == prev && tries < 8) {
            candidate = generator()
            tries++
        }
        synchronized(historyLock) {
            lastOutputByChannel[channel] = candidate
        }
        return candidate
    }

    private fun joinSmoothly(vararg parts: String): String {
        val out = StringBuilder()
        for (raw in parts) {
            val p = raw.trim()
            if (p.isEmpty()) continue
            if (out.isNotEmpty()) {
                val lastChar = out[out.length - 1]
                if (lastChar == ',') {
                    out.append(' ')
                    // Lowercase next word if flowing right after a comma (unless "I" or "I'm"/"I'll")
                    if (p.length >= 2 && p[0].isUpperCase() && !p.startsWith("I ") && !p.startsWith("I'")) {
                        out.append(p[0].lowercaseChar()).append(p.substring(1))
                    } else {
                        out.append(p)
                    }
                } else {
                    if (lastChar != '.' && lastChar != '!' && lastChar != '?') {
                        out.append('.')
                    }
                    out.append(' ').append(p)
                }
            } else {
                out.append(p)
            }
        }
        return out.toString()
            .replace("\u2014", ", ")
            .replace("\u2013", ", ")
            .replace(" - ", ", ")
            .replace(RE_MULTI_SPACE, " ")
            .trim()
    }

    private fun pick(list: List<String>, rng: Random): String = list[rng.nextInt(list.size)]
}
