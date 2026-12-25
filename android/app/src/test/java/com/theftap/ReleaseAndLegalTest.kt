package com.theftap

import com.theftap.engine.LegalDocuments
import com.theftap.engine.SafetyGate
import com.theftap.model.SafetyVerdict
import org.junit.Assert.*
import org.junit.Test

class ReleaseAndLegalTest {

    @Test
    fun legalConsent_requiresAcceptanceUntilCurrentVersionIsSaved() {
        assertTrue(LegalDocuments.needsConsent(0))
        assertFalse(LegalDocuments.needsConsent(LegalDocuments.LEGAL_VERSION))
        assertFalse(LegalDocuments.needsConsent(LegalDocuments.LEGAL_VERSION + 1))
    }

    @Test
    fun legalDocuments_containCompleteTermsAndPrivacyAndPassSafetyGate() {
        assertTrue(LegalDocuments.quickSummaryBullets.size >= 4)
        assertTrue(LegalDocuments.termsSections.size >= 5)
        assertTrue(LegalDocuments.privacySections.size >= 5)

        val allText = buildString {
            LegalDocuments.quickSummaryBullets.forEach { appendLine(it) }
            LegalDocuments.termsSections.forEach {
                appendLine(it.heading)
                appendLine(it.body)
            }
            LegalDocuments.privacySections.forEach {
                appendLine(it.heading)
                appendLine(it.body)
            }
        }
        assertTrue(allText.contains("RAM"))
        assertTrue(allText.contains("Screen Capture Protection"))
        assertTrue(allText.contains("All Rights Reserved"))
        assertTrue(SafetyGate.check(allText) is SafetyVerdict.Allowed)
    }
}
