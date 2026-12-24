package com.theftap

import com.theftap.engine.AiSwitchboardCore
import com.theftap.engine.BartenderAnimationEngine
import com.theftap.engine.BartenderPose
import com.theftap.engine.StageReactionType
import com.theftap.model.BartenderCharacter
import org.junit.Assert.*
import org.junit.Test

class Phase8AnimationAndSecurityTest {

    @Test
    fun talkTimeline_boundsLengthAndEndsInIdle() {
        val shortSeq = BartenderAnimationEngine.buildTalkTimeline("Bar's closed.")
        val longSeq = BartenderAnimationEngine.buildTalkTimeline(
            "One two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen"
        )
        assertTrue(shortSeq.size >= 5)
        assertTrue(longSeq.size <= 19)
        assertEquals(BartenderPose.IDLE, shortSeq.last().pose)
        assertEquals(BartenderPose.IDLE, longSeq.last().pose)
    }

    @Test
    fun karenManagerRantSequence_cyclesDisgustAndManagerPosesAndReturnsToIdle() {
        val seq = BartenderAnimationEngine.buildActionSequence(
            BartenderCharacter.KAREN,
            StageReactionType.MANAGER_RANT
        )
        val poses = seq.map { it.pose }
        assertTrue("Expected ACTION_DISGUST in Karen rant", BartenderPose.ACTION_DISGUST in poses)
        assertTrue("Expected ACTION_MANAGER in Karen rant", BartenderPose.ACTION_MANAGER in poses)
        assertEquals(BartenderPose.IDLE, poses.last())
    }

    @Test
    fun drinkSlideTrigger_appliesOnlyToPourOnChillAndUnfiltered() {
        assertTrue(BartenderAnimationEngine.shouldSlideWhiskeyGlass(BartenderCharacter.CHILL, StageReactionType.POUR_DRINK_SLIDE))
        assertTrue(BartenderAnimationEngine.shouldSlideWhiskeyGlass(BartenderCharacter.UNFILTERED, StageReactionType.POUR_DRINK_SLIDE))
        assertFalse(BartenderAnimationEngine.shouldSlideWhiskeyGlass(BartenderCharacter.KAREN, StageReactionType.POUR_DRINK_SLIDE))
        assertFalse(BartenderAnimationEngine.shouldSlideWhiskeyGlass(BartenderCharacter.CHILL, StageReactionType.LAST_CALL_ACTION))
    }

    @Test
    fun transportSecurity_allowsPrivateLanHttpAndHttps_blocksPublicCleartextHttp() {
        assertTrue(AiSwitchboardCore.isTransportAllowed("http://192.168.1.50:11434/v1"))
        assertTrue(AiSwitchboardCore.isTransportAllowed("http://10.0.0.15:1234/v1"))
        assertTrue(AiSwitchboardCore.isTransportAllowed("http://172.16.0.4:11434/v1"))
        assertTrue(AiSwitchboardCore.isTransportAllowed("http://localhost:11434/v1"))
        assertTrue(AiSwitchboardCore.isTransportAllowed("https://raw.githubusercontent.com/user/repo/main/slang_ota.json"))

        // Public cleartext HTTP MUST be blocked!
        assertFalse(AiSwitchboardCore.isTransportAllowed("http://example.com/v1"))
        assertFalse(AiSwitchboardCore.isTransportAllowed("http://8.8.8.8:11434/v1"))
        assertFalse(AiSwitchboardCore.isTransportAllowed("ftp://192.168.1.50/file"))
    }
}
