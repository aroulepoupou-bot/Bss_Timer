package com.example.bsstimer.ai.memory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionAnswerCorrectionsTest {
    @Test
    fun correctionIsReturnedForTheSameNormalizedQuestionOnly() {
        val corrections = SessionAnswerCorrections()
        corrections.remember("How do I get more pollen?", "Use the field boost and matching pollen bonuses.")

        assertEquals(
            "Use the field boost and matching pollen bonuses.",
            corrections.find(" HOW do I get more pollen?! ")
        )
        assertNull(corrections.find("How do I get more honey?"))
    }
}
