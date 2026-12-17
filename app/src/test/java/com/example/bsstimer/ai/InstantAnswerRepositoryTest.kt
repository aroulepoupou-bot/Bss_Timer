package com.example.bsstimer.ai

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InstantAnswerRepositoryTest {
    @Test
    fun greetingsAreAnsweredImmediatelyInTheMatchingLanguage() {
        assertTrue(InstantAnswerRepository.answerFor("HI!")!!.contains("I'm BSS AI"))
        assertTrue(InstantAnswerRepository.answerFor("bonjour")!!.contains("Je suis BSS AI"))
    }

    @Test
    fun greetingPrefixDoesNotCaptureARealQuestion() {
        assertNull(InstantAnswerRepository.answerFor("hi, how do I get more pollen?"))
    }

    @Test
    fun identityQuestionHasAnInstantReply() {
        assertNotNull(InstantAnswerRepository.answerFor("who are you?"))
    }

    @Test
    fun reviewedEarlyRedQuestionHasAStoredInstantAnswer() {
        val answer = InstantAnswerRepository.answerFor("est ce que aller early red c'est bien ?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("2 Qd"))
        assertTrue(answer.contains("alts"))
    }
}
