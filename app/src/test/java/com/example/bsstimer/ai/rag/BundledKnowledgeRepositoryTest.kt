package com.example.bsstimer.ai.rag

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BundledKnowledgeRepositoryTest {
    @Test
    fun earlyRedAdviceIsRetrievedForAParaphrasedQuestion() {
        val retriever = KnowledgeRetriever(corpusSource = { emptyList() })

        val passages = retriever.retrieveRelevantPassages(
            "Should I switch to a red hive early if I want faster progression?",
            maxPassages = 1
        )

        assertEquals("bundled_early_red_guidance", passages.single().documentId)
        assertTrue(passages.single().text.contains("several useful alt accounts"))
        assertEquals(0, passages.single().pageNumber) // In-code FAQ entry, not a document page.
    }
}
