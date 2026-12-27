package com.theftap

import com.theftap.engine.AiSwitchboardCore
import com.theftap.engine.BlackoutRules
import com.theftap.engine.ChaosScorer
import com.theftap.engine.CharacterLibraryEngine
import com.theftap.data.SecureKeyVault
import com.theftap.service.BartenderNotifier
import com.theftap.service.SobrietyAlarmController
import com.theftap.engine.DailyBroadsheetEngine
import com.theftap.engine.NeuralVoiceClient
import com.theftap.engine.OfflineVoicePackManager
import com.theftap.engine.SherpaOfflineVoiceEngine
import com.theftap.engine.OrangeBarronSpeechEngine
import com.theftap.engine.ProfanityScrubber
import com.theftap.engine.ReOffenderEscalationEngine
import com.theftap.engine.ReOffenderIntent
import com.theftap.engine.ReplyCombinerCore
import com.theftap.engine.SobrietyEngine
import com.theftap.model.BartenderCharacter
import com.theftap.model.ChaosSnapshot
import com.theftap.model.BulletScenario
import com.theftap.model.GenerationDialect
import com.theftap.model.OfflineVoiceSlot
import com.theftap.model.WingmanHeatTier
import com.theftap.model.SlangOtaPack
import org.junit.Assert.*
import org.junit.Test

class BarronAndPrivacyIntegrationTest {

    @Test
    fun combinatorialEngine_exceeds5000UniqueCombinations() {
        val combos = ReplyCombinerCore.estimatedUniqueCombinations(SlangOtaPack())
        assertTrue("Expected >= 5,000 combinations, got $combos", combos >= 5_000L)
    }

    @Test
    fun dailyTtsScript_omitsInternalDialectAndDiskDebugJargon() {
        val edition = DailyBroadsheetEngine.buildEdition(
            chaos = ChaosSnapshot(),
            character = BartenderCharacter.UNFILTERED,
            dialect = GenerationDialect.GEN_X,
            slangPack = SlangOtaPack(),
            vipCount = 0,
            safeWordCount = 2,
            alarmEnabled = false
        )
        assertFalse("TTS should not announce internal dialect setting", edition.ttsBriefingScript.contains("Dialect set to"))
        assertFalse("TTS should not announce disk debug phrase", edition.ttsBriefingScript.contains("Zero evidence saved to disk"))
        assertTrue(edition.ttsBriefingScript.length > 40)
    }

    @Test
    fun byoAiSandbox_stripsScriptsCodeFencesAndHtmlTags() {
        val dirty = "Bar's closed. <script>alert(1)</script> ```sh\nrm -rf /\n``` <b>Go home.</b>"
        val clean = AiSwitchboardCore.sanitizeAiReplySandbox(dirty)
        assertFalse(clean.contains("<script>"))
        assertFalse(clean.contains("```"))
        assertFalse(clean.contains("<b>"))
        assertTrue(clean.contains("Bar's closed."))
        assertTrue(clean.contains("Go home."))
    }

    @Test
    fun systemUiBlockedScreenshotNotification_detectedAccuratelyWithoutFalsePositives() {
        assertTrue(
            BlackoutRules.isSystemScreenshotBlockedNotification(
                packageName = "com.android.systemui",
                title = "Couldn't save screenshot",
                body = "Taking screenshots isn't allowed by the app or your organization."
            )
        )
        assertTrue(
            BlackoutRules.isSystemScreenshotBlockedNotification(
                packageName = "com.android.systemui",
                title = "Can't take screenshot due to security policy",
                body = ""
            )
        )
        assertTrue(
            BlackoutRules.isSystemScreenshotBlockedNotification(
                packageName = "com.android.systemui",
                title = "Unable to take screenshot",
                body = "This screen can't be captured due to privacy policy"
            )
        )
        assertFalse(
            BlackoutRules.isSystemScreenshotBlockedNotification(
                packageName = "com.whatsapp",
                title = "Dave",
                body = "Couldn't save screenshot lol"
            )
        )
        assertFalse(
            BlackoutRules.isSystemScreenshotBlockedNotification(
                packageName = "com.android.systemui",
                title = "Screenshot saved",
                body = "Tap to view your screenshot"
            )
        )
    }

    @Test
    fun screenshotTrapFlash_debouncesDuplicateSignalsInside5Seconds() {
        ChaosScorer.wipeTab()
        val before = ChaosScorer.trapFlashNonce.value
        assertTrue(ChaosScorer.triggerScreenshotTrapFlash(nowMs = 10_000L))
        assertFalse(ChaosScorer.triggerScreenshotTrapFlash(nowMs = 11_000L))
        assertEquals(before + 1, ChaosScorer.trapFlashNonce.value)
        assertTrue(ChaosScorer.triggerScreenshotTrapFlash(nowMs = 16_000L))
        assertEquals(before + 2, ChaosScorer.trapFlashNonce.value)
        ChaosScorer.wipeTab()
    }

    @Test
    fun sobrietyAlarmController_tracksActiveRingingStateForReentry() {
        SobrietyAlarmController.setRingingStateForTest(false)
        assertFalse(SobrietyAlarmController.isRinging.value)
        SobrietyAlarmController.setRingingStateForTest(true)
        assertTrue(SobrietyAlarmController.isRinging.value)
        SobrietyAlarmController.setRingingStateForTest(false)
        assertFalse(SobrietyAlarmController.isRinging.value)
    }

    @Test
    fun vipCallerMatching_matchesContactNameAndNormalizedPhoneDigits() {
        val vips = listOf("Mom", "(705) 555-0199")
        assertTrue(BlackoutRules.isVipCaller("Mom (Cell)", "+17051112222", vips))
        assertTrue(BlackoutRules.isVipCaller("", "+1-705-555-0199", vips))
        assertTrue(BlackoutRules.isVipCaller("", "7055550199", vips))
        assertFalse(BlackoutRules.isVipCaller("Drunk Dave", "+17059998888", vips))
    }

    @Test
    fun secureKeyVault_identifiesEncryptedPayloadMarkerAndHandlesBlankValues() {
        assertTrue(SecureKeyVault.isEncryptedPayload("enc_v1:abc123"))
        assertFalse(SecureKeyVault.isEncryptedPayload("sk-plain-legacy"))
        assertEquals("", SecureKeyVault.decrypt(""))
        assertEquals("", SecureKeyVault.decrypt(null))
        assertEquals("legacy-key", SecureKeyVault.decrypt("legacy-key"))
    }

    @Test
    fun holyOneCleanMode_scrubsAllProfanityAcrossEngines() {
        assertTrue(BartenderCharacter.HOLY_ONE.isCleanMode)
        assertFalse(BartenderCharacter.ORANGE_BARRON.isCleanMode)

        val scrubbed = ProfanityScrubber.scrub("What a fucking bullshit shitshow, damn it!")
        assertFalse(ProfanityScrubber.containsProfanity(scrubbed))

        val bank = ReplyCombinerCore.defaultDialectBank(GenerationDialect.GEN_X)
        val line = ReplyCombinerCore.composeThreePartLine(BartenderCharacter.HOLY_ONE, GenerationDialect.GEN_X, bank)
        assertFalse(ProfanityScrubber.containsProfanity(line))

        val edition = DailyBroadsheetEngine.buildEdition(
            chaos = ChaosSnapshot(blockedCount = 3, shameFailsCount = 1, barCreditScore = 540, topOffender = "Dave"),
            character = BartenderCharacter.HOLY_ONE,
            dialect = GenerationDialect.BOOMER,
            slangPack = SlangOtaPack(),
            vipCount = 1,
            safeWordCount = 2,
            alarmEnabled = true
        )
        assertFalse(ProfanityScrubber.containsProfanity(edition.bannerHeadline))
        assertFalse(ProfanityScrubber.containsProfanity(edition.creditVerdict))
        assertFalse(ProfanityScrubber.containsProfanity(edition.leadStory))
        assertFalse(ProfanityScrubber.containsProfanity(edition.ttsBriefingScript))

        val penalty = SobrietyEngine.computeShamePenalty(1, BartenderCharacter.HOLY_ONE, true)
        assertFalse(ProfanityScrubber.containsProfanity(penalty.roast))

        val (aiOut, tripped) = AiSwitchboardCore.guardOutputWithRuleOne(
            candidate = "Fuck that bullshit, bar is closed!",
            fallback = "Peace be with you.",
            cleanMode = true
        )
        assertFalse(tripped)
        assertFalse(ProfanityScrubber.containsProfanity(aiOut))
    }

    @Test
    fun orangeBarron_generatesSignatureLinesAcrossEngines() {
        val bank = ReplyCombinerCore.defaultDialectBank(GenerationDialect.GEN_X)
        val line = ReplyCombinerCore.composeThreePartLine(BartenderCharacter.ORANGE_BARRON, GenerationDialect.GEN_X, bank)
        assertTrue(line.isNotBlank())

        val penalty = SobrietyEngine.computeShamePenalty(1, BartenderCharacter.ORANGE_BARRON, true)
        assertTrue(penalty.roast.isNotBlank())

        val callout = DailyBroadsheetEngine.antiKarenCallout(BartenderCharacter.ORANGE_BARRON, 1)
        assertTrue(callout.contains("Fake screenshots", ignoreCase = true))
    }

    @Test
    fun orangeBarronExclusiveEngine_exceeds500UniqueResponsesAndNeverMixesGenericExcuses() {
        assertTrue(OrangeBarronSpeechEngine.estimatedTotalCombinations() >= 500_000L)

        // Verify >500 unique responses generated cleanly across modes
        val uniqueLines = LinkedHashSet<String>()
        val rng = kotlin.random.Random(2026)
        repeat(250) {
            uniqueLines.add(OrangeBarronSpeechEngine.composeBarLine(rng = rng))
        }
        for (sc in BulletScenario.entries) {
            repeat(60) {
                uniqueLines.add(OrangeBarronSpeechEngine.composeTakeTheBullet("Dave", sc, rng = rng))
            }
        }
        for (tier in WingmanHeatTier.entries) {
            repeat(60) {
                val exc = OrangeBarronSpeechEngine.composeWingmanExcuse(tier, "Sarah", rng = rng)
                assertFalse("Barron must never mix generic Wendy's excuse: $exc", exc.contains("Wendy's", ignoreCase = true))
                uniqueLines.add(exc)
            }
        }
        assertTrue("Expected >500 unique Barron responses, got ${uniqueLines.size}", uniqueLines.size > 500)

        // Verify consecutive Take-the-Bullet rolls always change!
        val first = OrangeBarronSpeechEngine.composeTakeTheBullet("Dave", BulletScenario.DRUNK_FRIEND)
        val second = OrangeBarronSpeechEngine.composeTakeTheBullet("Dave", BulletScenario.DRUNK_FRIEND)
        assertNotEquals("Roll Take the Bullet must change on consecutive taps", first, second)
    }

    @Test
    fun autoReplyCooldown_allowsFirstReplyBlocksDuplicatesWithin10MinAndResetsOnWipe() {
        ChaosScorer.wipeTab()
        assertTrue(ChaosScorer.shouldSendAutoReply("com.whatsapp:Dave", nowMs = 1_000L))
        assertFalse(ChaosScorer.shouldSendAutoReply("com.whatsapp:Dave", nowMs = 60_000L))
        assertTrue(ChaosScorer.shouldSendAutoReply("com.whatsapp:Sarah", nowMs = 60_000L))
        assertTrue(ChaosScorer.shouldSendAutoReply("com.whatsapp:Dave", nowMs = 602_000L))
        ChaosScorer.wipeTab()
        assertTrue(ChaosScorer.shouldSendAutoReply("com.whatsapp:Dave", nowMs = 603_000L))
        ChaosScorer.wipeTab()
    }

    @Test
    fun noSnitchMetaCapture_respectsGracePeriodDebounceAndGeneratesCharacterSpecificCheekyLines() {
        ChaosScorer.wipeTab()
        // Inactive overlay must ignore meta-capture signals
        assertFalse(ChaosScorer.triggerNoSnitchMetaCapture(nowMs = 10_000L))

        ChaosScorer.setNoSnitchOverlayActive(true, nowMs = 10_000L)
        // Within 650ms grace window (delayed initial shot noise) must be ignored
        assertFalse(ChaosScorer.triggerNoSnitchMetaCapture(nowMs = 10_400L))
        // After 650ms, snapping the No-Snitch screen triggers cleanly!
        assertTrue(ChaosScorer.triggerNoSnitchMetaCapture(nowMs = 11_000L))
        // Duplicate OS + hardware signal inside 1.2s must debounce
        assertFalse(ChaosScorer.triggerNoSnitchMetaCapture(nowMs = 11_500L))
        // Another shot after 1.2s works again
        assertTrue(ChaosScorer.triggerNoSnitchMetaCapture(nowMs = 12_500L))
        ChaosScorer.setNoSnitchOverlayActive(false)
        ChaosScorer.wipeTab()

        for (c in BartenderCharacter.entries) {
            val line = DailyBroadsheetEngine.noSnitchMetaCallout(c, 1)
            assertTrue("Empty cheeky meta-callout for $c", line.length > 20)
            if (c.isCleanMode) {
                assertFalse("Holy One meta-callout must stay 100% clean: $line", ProfanityScrubber.containsProfanity(line))
            }
        }

        // Verify Orange Barron meta-roasts come from his exclusive pack and vary on consecutive calls
        val b1 = OrangeBarronSpeechEngine.composeNoSnitchMetaRoast()
        val b2 = OrangeBarronSpeechEngine.composeNoSnitchMetaRoast()
        assertTrue(b1.isNotBlank() && b2.isNotBlank())
        assertNotEquals(b1, b2)
    }

    @Test
    fun bouncerNotificationTitle_displaysClearSingularAndPluralBlockedCounts() {
        assertEquals("1 Notification Blocked", BartenderNotifier.formatBlockedTitle(1))
        assertEquals("10 Notifications Blocked", BartenderNotifier.formatBlockedTitle(10))
        assertEquals("0 Notifications Blocked", BartenderNotifier.formatBlockedTitle(0))
    }

    @Test
    fun neuralVoiceClient_normalizesUrlsBuildsValidJsonAndSplitsBarronCadence() {
        assertEquals("http://192.168.1.50:8000/v1", NeuralVoiceClient.normalizeVoiceBaseUrl("192.168.1.50:8000"))
        assertEquals("http://192.168.1.50:8880/v1", NeuralVoiceClient.normalizeVoiceBaseUrl("http://192.168.1.50:8880/v1/audio/speech"))
        assertEquals("https://api.openai.com/v1", NeuralVoiceClient.normalizeVoiceBaseUrl("https://api.openai.com/v1/"))

        assertEquals("trump", NeuralVoiceClient.resolveVoiceId(BartenderCharacter.ORANGE_BARRON, "http://192.168.1.50:8000/v1", "trump"))
        assertEquals("onyx", NeuralVoiceClient.resolveVoiceId(BartenderCharacter.ORANGE_BARRON, "https://api.openai.com/v1", "trump"))
        assertEquals("am_adam", NeuralVoiceClient.resolveVoiceId(BartenderCharacter.ORANGE_BARRON, "http://192.168.1.50:8880/v1", ""))

        val json = NeuralVoiceClient.buildSpeechRequestJson(
            model = "gpt-4o-mini-tts",
            voice = "onyx",
            inputText = "Bar's closed. Believe me!",
            speed = 0.94,
            instructions = NeuralVoiceClient.resolveStyleInstructions(BartenderCharacter.ORANGE_BARRON)
        )
        assertTrue(json.contains("\"model\":\"gpt-4o-mini-tts\""))
        assertTrue(json.contains("\"voice\":\"onyx\""))
        assertTrue(json.contains("\"instructions\""))

        val chunks = NeuralVoiceClient.splitIntoCadenceChunks(
            "Listen, folks—by the way, tremendous phone—we locked the bar. Believe me!",
            BartenderCharacter.ORANGE_BARRON
        )
        assertTrue("Expected multi-chunk Barron cadence, got ${chunks.size}", chunks.size >= 3)
        // Verdict chunk ("Believe me!") should drop lower and slower for emphasis
        assertTrue(chunks.last().pitch <= 0.82f)
        assertTrue(chunks.last().rate <= 0.88f)
    }

    @Test
    fun offlineVoicePackManager_convertsPiperJsonToTokensAndWritesValidWavHeader() {
        val piperJson = """{"audio":{"sample_rate":22050},"phoneme_id_map":{"_": [0], "^": [1], "a": [14], "b": [15]}}"""
        val tokens = OfflineVoicePackManager.parsePiperPhonemeMapToTokens(piperJson)
        assertTrue(tokens.contains("_ 0"))
        assertTrue(tokens.contains("^ 1"))
        assertTrue(tokens.contains("a 14"))
        assertTrue(tokens.contains("b 15"))

        val tmpWav = java.io.File.createTempFile("ftap_test_voice", ".wav")
        try {
            val samples = floatArrayOf(0.0f, 0.5f, -0.5f, 1.0f, -1.0f)
            OfflineVoicePackManager.writePcm16Wav(samples, 22050, tmpWav)
            val bytes = tmpWav.readBytes()
            assertEquals(44 + samples.size * 2, bytes.size)
            assertEquals("RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(bytes, 8, 4, Charsets.US_ASCII))
        } finally {
            tmpWav.delete()
        }
    }

    @Test
    fun onnxPiperMetadataPatcher_appendsRequiredSherpaFieldsWithoutDuplicatingAndValidatesGithubUrls() {
        assertTrue(OfflineVoicePackManager.isTrustedHttpsVoiceUrl(OfflineVoicePackManager.DEFAULT_BARRON_PACK_URL))
        assertTrue(OfflineVoicePackManager.isTrustedHttpsVoiceUrl(OfflineVoicePackManager.DEFAULT_CARLIN_PACK_URL))
        assertTrue(OfflineVoicePackManager.isTrustedHttpsVoiceUrl("https://objects.githubusercontent.com/some/file.zip"))
        assertFalse(OfflineVoicePackManager.isTrustedHttpsVoiceUrl("http://github.com/insecure.zip"))
        assertFalse(OfflineVoicePackManager.isTrustedHttpsVoiceUrl("https://evil.example.com/fake.zip"))

        val tmpOnnx = java.io.File.createTempFile("ftap_raw_piper", ".onnx")
        val tmpJson = java.io.File.createTempFile("ftap_raw_piper", ".onnx.json")
        try {
            // Minimal valid ONNX ModelProto header: ir_version=8 (field 1, varint 8 -> 0x08 0x08) + producer_name="piper"
            val initialBytes = byteArrayOf(0x08, 0x08, 0x12, 0x05) + "piper".toByteArray(Charsets.UTF_8) + ByteArray(64)
            tmpOnnx.writeBytes(initialBytes)
            tmpJson.writeText("""{"audio":{"sample_rate":22050},"espeak":{"voice":"en-us"},"num_speakers":1,"inference":{"noise_scale":0.667,"length_scale":1.0,"noise_w":0.8}}""")

            // First patch should append all 10 required sherpa-onnx metadata keys
            assertTrue(OfflineVoicePackManager.ensurePiperOnnxMetadata(tmpOnnx, tmpJson))
            val keysAfter = OfflineVoicePackManager.readExistingOnnxMetadataKeys(tmpOnnx)
            assertTrue("Missing model_type: $keysAfter", "model_type" in keysAfter)
            assertTrue("Missing comment: $keysAfter", "comment" in keysAfter)
            assertTrue("Missing sample_rate: $keysAfter", "sample_rate" in keysAfter)
            assertTrue("Missing has_espeak: $keysAfter", "has_espeak" in keysAfter)
            assertTrue("Missing n_speakers: $keysAfter", "n_speakers" in keysAfter)
            assertTrue("Missing voice: $keysAfter", "voice" in keysAfter)

            // Second call must detect all keys already exist and NOT duplicate bytes!
            val sizeAfterFirst = tmpOnnx.length()
            assertFalse(OfflineVoicePackManager.ensurePiperOnnxMetadata(tmpOnnx, tmpJson))
            assertEquals(sizeAfterFirst, tmpOnnx.length())
        } finally {
            tmpOnnx.delete()
            tmpJson.delete()
        }
    }

    @Test
    fun sherpaSpeechNormalizer_enforcesPeriodsAndCommasOnlyAndPadsTrailingSilence() {
        val messy = "Listen, folks—nobody locks F-Tap like me! —by the way, 100% locked; [#lastcall] Believe me?!"
        val clean = SherpaOfflineVoiceEngine.sanitizeForSpeech(messy)
        assertFalse("Must strip em-dash: $clean", clean.contains("—"))
        assertFalse("Must strip hyphen: $clean", clean.contains("-"))
        assertFalse("Must strip exclamation: $clean", clean.contains("!"))
        assertFalse("Must strip question mark: $clean", clean.contains("?"))
        assertFalse("Must strip bracket tag: $clean", clean.contains("#lastcall"))
        assertTrue("Must normalize F-Tap smoothly: $clean", clean.contains("F Tap"))
        assertTrue("Must end cleanly with a period: $clean", clean.endsWith("."))

        val barronSample = OrangeBarronSpeechEngine.composeBarLine()
        assertFalse("Barron bar line should have no em-dash: $barronSample", barronSample.contains("—"))

        val longBriefing = "Good morning, folks! The F-Tap Daily checking in — by the way, tremendous sleep last night, everybody says so — we blocked 10 texts while your phone stayed totally silent. [#lastcall] Believe me!"
        val chunks = SherpaOfflineVoiceEngine.splitIntoFastSentences(longBriefing, maxChunkChars = 100)
        assertTrue("Expected >= 3 clean chunks, got ${chunks.size}", chunks.size >= 3)
        assertTrue("No chunk should exceed 100 chars: $chunks", chunks.all { it.length <= 100 })
        assertTrue("No chunk should contain dashes: $chunks", chunks.none { it.contains("-") || it.contains("—") })

        val tmpWav = java.io.File.createTempFile("ftap_padded_tail", ".wav")
        try {
            val samples = floatArrayOf(0.1f, -0.1f, 0.2f, -0.2f)
            OfflineVoicePackManager.writePcm16Wav(samples, 22050, tmpWav, trailingSilenceMs = 450)
            val expectedPadSamples = (22050L * 450L / 1000L).toInt()
            assertEquals(44 + (samples.size + expectedPadSamples) * 2, tmpWav.length().toInt())
        } finally {
            tmpWav.delete()
        }
    }

    @Test
    fun sherpaMouthEnvelope_detectsSpeechBurstsAndClosesDuringSilence() {
        val sr = 16000
        val frameSamples = (sr * 60) / 1000 // 960 samples per 60ms frame
        val pcm = FloatArray(frameSamples * 3)
        for (i in frameSamples until frameSamples * 2) {
            pcm[i] = if (i % 2 == 0) 0.6f else -0.6f
        }
        val env = SherpaOfflineVoiceEngine.buildMouthEnvelope(pcm, sr, 60)
        assertEquals(3, env.size)
        assertFalse("Silence frame 0 should keep mouth closed", env[0])
        assertTrue("Speech frame 1 should open mouth", env[1])
        assertFalse("Silence frame 2 should close mouth", env[2])
    }

    @Test
    fun sherpaTrimForFastSpeech_keepsWholeSentencesUnderCharCap() {
        val longText = "Sentence one is short. Sentence two is also crisp and clean. Sentence three pushes the script well over the fast-speech target limit so it should be omitted cleanly."
        val trimmed = SherpaOfflineVoiceEngine.trimForFastSpeech(longText, maxChars = 75)
        assertEquals("Sentence one is short. Sentence two is also crisp and clean.", trimmed)
        assertTrue(trimmed.endsWith("."))
    }

    @Test
    fun expandedElevenCharacterCast_hasSevenVoiceSlotsCleanModeAndZeroEmDashes() {
        assertEquals(11, BartenderCharacter.entries.size)
        assertEquals(7, OfflineVoiceSlot.entries.size)

        for (slot in OfflineVoiceSlot.entries) {
            val url = OfflineVoicePackManager.defaultUrlForSlot(slot)
            assertTrue("Untrusted slot URL: $url", OfflineVoicePackManager.isTrustedHttpsVoiceUrl(url))
            assertTrue("Missing Voices release tag in $url", url.contains("/releases/download/Voices/"))
        }

        assertTrue(BartenderCharacter.B_MODE.isCleanMode)
        assertTrue(BartenderCharacter.J_CORE.isCleanMode)
        val bank = ReplyCombinerCore.defaultDialectBank(GenerationDialect.GEN_Z)
        for (cleanChar in listOf(BartenderCharacter.HOLY_ONE, BartenderCharacter.B_MODE, BartenderCharacter.J_CORE)) {
            val line = ReplyCombinerCore.composeThreePartLine(cleanChar, GenerationDialect.GEN_Z, bank)
            assertFalse("Clean character $cleanChar leaked profanity: $line", ProfanityScrubber.containsProfanity(line))
            assertFalse("Em-dash leaked in $cleanChar: $line", line.contains("—"))
        }
    }

    @Test
    fun selfEchoGuard_blocksYouLoopAndFormatsUnmistakableBartenderIdentity() {
        assertTrue(BlackoutRules.isSelfOrEchoSender("You"))
        assertTrue(BlackoutRules.isSelfOrEchoSender("  me "))
        assertTrue(BlackoutRules.isSelfOrEchoSender("Kyle", selfDisplayName = "Kyle"))
        assertFalse(BlackoutRules.isSelfOrEchoSender("Sandor Mailith", selfDisplayName = "Kyle"))

        assertEquals("Sandor", BlackoutRules.friendlyFirstName("Sandor Mailith"))
        assertEquals("Jermaine", BlackoutRules.friendlyFirstName("Jermaine Brown"))
        assertEquals("", BlackoutRules.friendlyFirstName("You"))
        assertEquals("", BlackoutRules.friendlyFirstName("+1 (705) 555-0199"))

        val branded = ReplyCombinerCore.formatOutgoingBartenderMessage(
            character = BartenderCharacter.ORANGE_BARRON,
            senderName = "Sandor Mailith",
            bodyText = "Phone is locked behind the bar until morning.",
            isAutoReply = true,
            includeCardLink = true
        )
        assertTrue("Header should start cleanly without emoji symbol: $branded", branded.startsWith("[The F-Tap • The Orange Barron]"))
        assertTrue("Missing hosted bartender card URL: $branded", branded.contains("https://rogerskyle0506-ui.github.io/f-TAP/b/orange_barron.html"))
        assertTrue("Missing Hey Sandor intro: $branded", branded.contains("Hey Sandor, The Orange Barron here."))
        assertTrue("Missing auto-reply footer: $branded", branded.contains("Auto-reply by The F-Tap"))
        assertTrue("Own auto-reply detector must match branded text", BlackoutRules.isOwnAutoReplyText(branded))

        ChaosScorer.wipeTab()
        ChaosScorer.recordSentAutoReply("com.whatsapp", "0|com.whatsapp|1|null|100", branded, nowMs = 10_000L)
        assertTrue(
            ChaosScorer.isRecentSentAutoReply("com.whatsapp", "0|com.whatsapp|1|null|100", "Hey Sandor", nowMs = 12_000L)
        )
        assertTrue(
            ChaosScorer.isRecentSentAutoReply("com.whatsapp", "different_key", branded.take(60), nowMs = 25_000L)
        )
        assertFalse(
            ChaosScorer.isRecentSentAutoReply("com.whatsapp", "different_key", "Hey are you awake?", nowMs = 25_000L)
        )
    }

    @Test
    fun reOffenderEscalation_allFiftyDistinctIntentAwareAndClearsOnMorningWipe() {
        // 1. Intent detection: talking to bot vs ignoring bot
        assertEquals(
            ReOffenderIntent.TALKING_TO_BOT,
            ReOffenderEscalationEngine.detectIntent("lol Barron shut up give him his phone", BartenderCharacter.ORANGE_BARRON)
        )
        assertEquals(
            ReOffenderIntent.TALKING_TO_BOT,
            ReOffenderEscalationEngine.detectIntent("Hey Jarvis who is this bot?", BartenderCharacter.J_CORE)
        )
        assertEquals(
            ReOffenderIntent.IGNORING_BOT,
            ReOffenderEscalationEngine.detectIntent("Hey are you awake? Call me right now", BartenderCharacter.ORANGE_BARRON)
        )

        // 2. Verify every strike from 2 to 50 produces a distinct, non-generic reply
        val seen = mutableSetOf<String>()
        for (strike in 2..50) {
            val intent = if (strike % 2 == 0) ReOffenderIntent.TALKING_TO_BOT else ReOffenderIntent.IGNORING_BOT
            val msg = ReOffenderEscalationEngine.composeEscalationReply(
                character = BartenderCharacter.ORANGE_BARRON,
                dialect = GenerationDialect.GEN_X,
                senderName = "Sandor Mailith",
                strike = strike,
                intent = intent
            )
            assertTrue("Missing strike tag #$strike/50 in: $msg", msg.contains("Msg #$strike/50"))
            assertTrue("Must be caught by own auto-reply echo filter", BlackoutRules.isOwnAutoReplyText(msg))
            assertTrue("Duplicate escalation text at strike $strike", seen.add(msg))
        }
        assertEquals(49, seen.size)
        // Verify El Skater removes emoji symbol and varies openers/closers on consecutive banter replies
        val sk2 = ReOffenderEscalationEngine.composeEscalationReply(BartenderCharacter.EL_SKATER, GenerationDialect.GEN_X, "Brenda", 2, ReOffenderIntent.TALKING_TO_BOT)
        val sk4 = ReOffenderEscalationEngine.composeEscalationReply(BartenderCharacter.EL_SKATER, GenerationDialect.GEN_X, "Brenda", 4, ReOffenderIntent.TALKING_TO_BOT)
        assertTrue("Escalation header must start cleanly without emoji: $sk2", sk2.startsWith("[The F-Tap • El Skater • Msg #2/50]"))
        assertNotEquals(sk2.lines()[1].take(32), sk4.lines()[1].take(32))

        // 3. Verify Clean Mode characters stay 100% profanity-free even at strike 50
        for (cleanChar in listOf(BartenderCharacter.HOLY_ONE, BartenderCharacter.B_MODE, BartenderCharacter.J_CORE)) {
            val finalMsg = ReOffenderEscalationEngine.composeEscalationReply(
                character = cleanChar,
                dialect = GenerationDialect.GEN_Z,
                senderName = "Alex",
                strike = 50,
                intent = ReOffenderIntent.IGNORING_BOT
            )
            assertFalse("Clean character $cleanChar leaked profanity: $finalMsg", ProfanityScrubber.containsProfanity(finalMsg))
        }

        // 4. Verify ChaosScorer RAM tracking (1..50 cap, 10s anti-loop gap, and morning clearReOffenderMemory!)
        ChaosScorer.wipeTab()
        val key = "com.whatsapp:sandor"
        assertEquals(1, ChaosScorer.nextEscalationStrikeOrNull(key, nowMs = 100_000L))
        // Inside 10s anti-loop window -> suppressed
        assertNull(ChaosScorer.nextEscalationStrikeOrNull(key, nowMs = 105_000L))
        // After 10s -> strike 2
        assertEquals(2, ChaosScorer.nextEscalationStrikeOrNull(key, nowMs = 111_000L))
        assertTrue(ChaosScorer.hasRepliedToSender(key, nowMs = 112_000L))

        // Morning wake-up / Daily report wipe clears all RAM state back to 0!
        ChaosScorer.clearReOffenderMemory()
        assertEquals(0, ChaosScorer.activeReOffenderCount())
        assertFalse(ChaosScorer.hasRepliedToSender(key, nowMs = 113_000L))
        assertEquals(1, ChaosScorer.nextEscalationStrikeOrNull(key, nowMs = 114_000L))
    }

    @Test
    fun allElevenCharacters_rollUniqueTakeTheBulletAndWingmanLinesNeverStatic() {
        val bank = ReplyCombinerCore.defaultDialectBank(GenerationDialect.GEN_X)
        val rng = kotlin.random.Random(1337)
        for (character in BartenderCharacter.entries) {
            val bullets = (1..20).map {
                ReplyCombinerCore.composeTakeTheBullet(
                    character = character,
                    dialect = GenerationDialect.GEN_X,
                    bank = bank,
                    senderName = "Brenda",
                    scenario = BulletScenario.DRUNK_FRIEND,
                    rng = rng
                )
            }.toSet()
            assertTrue(
                "Take the Bullet must vary for $character (got only ${bullets.size} unique)",
                bullets.size >= 5
            )
            if (character.isCleanMode) {
                for (b in bullets) {
                    assertFalse("Clean character $character leaked profanity in bullet: $b", ProfanityScrubber.containsProfanity(b))
                }
            }

            val wingmen = (1..20).map {
                ReplyCombinerCore.composeWingmanExcuse(
                    character = character,
                    dialect = GenerationDialect.GEN_X,
                    tier = WingmanHeatTier.UNHINGED,
                    targetName = "Brenda",
                    rng = rng
                )
            }.toSet()
            assertTrue(
                "Wingman must vary for $character (got only ${wingmen.size} unique)",
                wingmen.size >= 5
            )
        }
    }

    @Test
    fun allElevenCharacterLibraries_have1200PlusUniqueLinesCleanModeAndZeroBackToBackRepeats() {
        val candidateDirs = listOf(
            java.io.File("src/main/assets/character_libraries"),
            java.io.File("app/src/main/assets/character_libraries"),
            java.io.File("../shared/assets/character_libraries")
        )
        val libDir = candidateDirs.firstOrNull { it.isDirectory }
            ?: error("Could not locate character_libraries directory from ${java.io.File(".").absolutePath}")

        CharacterLibraryEngine.clearAllForTest()
        val rng = kotlin.random.Random(2026)

        for (character in BartenderCharacter.entries) {
            val file = java.io.File(libDir, "${character.id}.json")
            assertTrue("Missing character library file: ${file.path}", file.exists())
            val loaded = CharacterLibraryEngine.loadFromJson(character, file.readText(Charsets.UTF_8))
            assertTrue(
                "Library for $character must have >= 1200 unique lines, got $loaded",
                loaded >= 1200
            )

            // Deal 30 consecutive Take the Bullet lines — shuffle bag guarantees 30/30 unique!
            val dealtBullets = (1..30).map {
                CharacterLibraryEngine.dealTakeTheBullet(
                    character = character,
                    scenario = BulletScenario.DRUNK_FRIEND,
                    senderName = if (it % 2 == 0) "Brenda" else "",
                    rng = rng
                ) ?: error("Null bullet for $character")
            }
            assertEquals("Shuffle bag repeated within 30 bullets for $character", 30, dealtBullets.toSet().size)
            for (line in dealtBullets) {
                assertFalse("Unreplaced {target} in $character: $line", line.contains("{target}"))
                assertFalse("Double space in $character: $line", line.contains("  "))
                if (character.isCleanMode) {
                    assertFalse("Clean character $character leaked profanity: $line", ProfanityScrubber.containsProfanity(line))
                }
            }

            // Deal 20 consecutive Bar lines & 20 Wingman lines — 100% unique
            val dealtBar = (1..20).mapNotNull { CharacterLibraryEngine.dealBarLine(character, rng) }
            assertEquals(20, dealtBar.toSet().size)
            val dealtWing = (1..20).mapNotNull {
                CharacterLibraryEngine.dealWingmanExcuse(character, WingmanHeatTier.UNHINGED, "Brenda", rng)
            }
            assertEquals(20, dealtWing.toSet().size)
        }
        CharacterLibraryEngine.clearSessionDecks()
    }
}
