package com.theftap.engine

import com.theftap.model.BartenderCharacter

/**
 * PURE-KOTLIN BARTENDER ANIMATION & LIP-SYNC SEQUENCER
 * - Zero Android framework dependency (100% JVM unit-testable)
 * - Drives natural syllable talking cadence, Karen's 3-pose "I want your manager" rant sequence,
 *   and drink-slide choreography with bounded durations (zero runaway animations).
 */
enum class BartenderPose {
    IDLE,
    TALK,
    ACTION,
    ACTION_DISGUST,
    ACTION_MANAGER
}

enum class StageReactionType {
    TALK_ONLY,
    POUR_DRINK_SLIDE,
    LAST_CALL_ACTION,
    MANAGER_RANT,
    SNITCH_TRAP
}

data class PoseKeyframe(
    val pose: BartenderPose,
    val durationMs: Long
)

object BartenderAnimationEngine {

    private const val MIN_TALK_CYCLES = 4
    private const val MAX_TALK_CYCLES = 18

    /**
     * Generates a realistic mouth-flap lip-sync timeline from a line of text.
     * Punctuation pauses settle briefly on IDLE; words alternate TALK <-> IDLE at natural cadence.
     */
    fun buildTalkTimeline(text: String): List<PoseKeyframe> {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return listOf(PoseKeyframe(BartenderPose.IDLE, 120L))

        val wordCount = cleaned.split(Regex("\\s+")).count { it.isNotBlank() }
        val cycles = (wordCount * 2).coerceIn(MIN_TALK_CYCLES, MAX_TALK_CYCLES)
        val frames = ArrayList<PoseKeyframe>(cycles + 1)

        for (i in 0 until cycles) {
            val isOpen = (i % 2 == 0)
            val dur = when {
                isOpen && (i % 4 == 0) -> 165L
                isOpen -> 130L
                i % 6 == 5 -> 190L // brief breath pause between clauses
                else -> 105L
            }
            frames.add(PoseKeyframe(if (isOpen) BartenderPose.TALK else BartenderPose.IDLE, dur))
        }
        frames.add(PoseKeyframe(BartenderPose.IDLE, 100L))
        return frames
    }

    /**
     * Builds the character-specific reaction pose sequence.
     * For The Karen, fires her unmistakable 3-frame facial wording sequence:
     * stern point -> disgust sneer ("I want...") -> wide manager shout ("...your MANAGER!").
     */
    fun buildActionSequence(
        character: BartenderCharacter,
        reaction: StageReactionType
    ): List<PoseKeyframe> {
        if (character == BartenderCharacter.KAREN &&
            (reaction == StageReactionType.MANAGER_RANT ||
                reaction == StageReactionType.LAST_CALL_ACTION ||
                reaction == StageReactionType.SNITCH_TRAP)
        ) {
            return listOf(
                PoseKeyframe(BartenderPose.ACTION, 230L),
                PoseKeyframe(BartenderPose.ACTION_DISGUST, 310L),
                PoseKeyframe(BartenderPose.ACTION_MANAGER, 440L),
                PoseKeyframe(BartenderPose.ACTION_DISGUST, 260L),
                PoseKeyframe(BartenderPose.ACTION_MANAGER, 520L),
                PoseKeyframe(BartenderPose.ACTION, 340L),
                PoseKeyframe(BartenderPose.IDLE, 120L)
            )
        }

        if (character == BartenderCharacter.KAREN && reaction == StageReactionType.POUR_DRINK_SLIDE) {
            return listOf(
                PoseKeyframe(BartenderPose.ACTION_DISGUST, 380L),
                PoseKeyframe(BartenderPose.ACTION, 620L),
                PoseKeyframe(BartenderPose.IDLE, 120L)
            )
        }

        val holdMs = when (reaction) {
            StageReactionType.POUR_DRINK_SLIDE -> 1_650L
            StageReactionType.LAST_CALL_ACTION -> 1_800L
            StageReactionType.SNITCH_TRAP -> 2_100L
            else -> 1_300L
        }
        return listOf(
            PoseKeyframe(BartenderPose.ACTION, holdMs),
            PoseKeyframe(BartenderPose.IDLE, 120L)
        )
    }

    fun shouldSlideWhiskeyGlass(
        character: BartenderCharacter,
        reaction: StageReactionType
    ): Boolean {
        return reaction == StageReactionType.POUR_DRINK_SLIDE &&
            (character == BartenderCharacter.CHILL || character == BartenderCharacter.UNFILTERED || character == BartenderCharacter.DONUT_DAD)
    }
}
