package com.example.bsstimer.ai.rag

import com.example.bsstimer.ai.memory.KnowledgeProposal
import com.example.bsstimer.ai.memory.KnowledgeStatus
import com.example.bsstimer.ai.memory.VerifiedKnowledgeProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KnowledgeRetrieverTest {

    private val sampleCorpus = listOf(
        KnowledgeRecord(
            id = 1,
            documentId = "wax_guide",
            documentTitle = "Beequip Waxing Guide",
            pageNumber = 2,
            text = "Caustic Wax upgrades a stat by +4 levels with a 25% success rate and destroys the beequip on failure."
        ),
        KnowledgeRecord(
            id = 2,
            documentId = "prog_guide",
            documentTitle = "Hive Progression Guide",
            pageNumber = 5,
            text = "Early game beginner players with 25 bees should stay mixed hive before choosing Blue, Red, or White."
        ),
        KnowledgeRecord(
            id = 3,
            documentId = "gear_guide",
            documentTitle = "Endgame Tools",
            pageNumber = 9,
            text = "Gummyballer is a white endgame collector requiring Glue, Gumdrops, Caustic Wax, Super Smoothie, and Turpentine."
        ),
        KnowledgeRecord(
            id = 4,
            documentId = "planter_guide",
            documentTitle = "Planters Overview",
            pageNumber = 3,
            text = "Planter of Plenty yields high nectar and swirled wax drops on long rotations."
        )
    )

    @Test
    fun verifiedCollectiveKnowledgeIsRetrievedAndPendingIsStrictlyExcluded() {
        val mixedProvider = VerifiedKnowledgeProvider {
            listOf(
                KnowledgeProposal(
                    id = 10,
                    category = "Spirit Petal",
                    question = "Should I get Petal Belt or Petal Wand first?",
                    proposedAnswer = "Admin verified rule: Get Petal Belt first with your first Spirit Petal.",
                    status = KnowledgeStatus.VERIFIED
                ),
                KnowledgeProposal(
                    id = 11,
                    category = "Spirit Petal",
                    question = "Should I get Petal Belt or Petal Wand first?",
                    proposedAnswer = "PENDING unverified rumor: Donate first petal to Wind Shrine.",
                    status = KnowledgeStatus.PENDING
                ),
                KnowledgeProposal(
                    id = 12,
                    category = "Spirit Petal",
                    question = "Should I get Petal Belt or Petal Wand first?",
                    proposedAnswer = "REJECTED bad advice: Never craft Petal Belt.",
                    status = KnowledgeStatus.REJECTED
                )
            )
        }

        val retriever = KnowledgeRetriever(
            corpusSource = { sampleCorpus },
            verifiedKnowledgeProvider = mixedProvider
        )

        val results = retriever.retrieveRelevantPassages("Petal Belt vs Petal Wand first Spirit Petal", maxPassages = 5)

        assertTrue(results.isNotEmpty())
        assertTrue(results.any { it.isVerifiedCollective && it.text.contains("Get Petal Belt first") })
        assertFalse(results.any { it.text.contains("PENDING unverified rumor") })
        assertFalse(results.any { it.text.contains("REJECTED bad advice") })
    }

    @Test
    fun multilingualQueriesMatchEnglishCorpusWithoutExactRawKeywordOverlap() {
        val retriever = KnowledgeRetriever(corpusSource = { sampleCorpus })

        val frenchWaxResults = retriever.retrieveRelevantPassages("Comment fonctionne la cire caustique sur un beequip ?")
        assertTrue("Expected Caustic Wax guide passage for French query", frenchWaxResults.isNotEmpty())
        assertEquals("wax_guide", frenchWaxResults.first().documentId)

        val spanishProgressionResults = retriever.retrieveRelevantPassages("Consejos para principiante con colmena mixta y abejas")
        assertTrue("Expected Progression guide passage for Spanish query", spanishProgressionResults.isNotEmpty())
        assertEquals("prog_guide", spanishProgressionResults.first().documentId)

        val frenchAccentedResults = retriever.retrieveRelevantPassages("Débutant 25 abeilles quelle couleur de ruche ?")
        assertTrue("Expected Progression guide passage for accented French query", frenchAccentedResults.isNotEmpty())
        assertEquals("prog_guide", frenchAccentedResults.first().documentId)
    }

    @Test
    fun stemAndFuzzyTrigramMatchingHandlesPluralsAndTypos() {
        val retriever = KnowledgeRetriever(corpusSource = { sampleCorpus })

        val pluralPlanter = retriever.retrieveRelevantPassages("planters nectar drops")
        assertTrue(pluralPlanter.isNotEmpty())
        assertEquals("planter_guide", pluralPlanter.first().documentId)

        val typoGummyballer = retriever.retrieveRelevantPassages("gummibaler")
        assertTrue("Expected fuzzy trigram match for gummibaler -> Gummyballer", typoGummyballer.isNotEmpty())
        assertEquals("gear_guide", typoGummyballer.first().documentId)
    }
}
