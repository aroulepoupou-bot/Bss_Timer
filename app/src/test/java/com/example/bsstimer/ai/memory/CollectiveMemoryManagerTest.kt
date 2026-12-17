package com.example.bsstimer.ai.memory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CollectiveMemoryManagerTest {

    private class InMemoryCollectiveStore : CollectiveMemoryStore {
        private val proposals = mutableListOf<KnowledgeProposal>()
        private val errors = mutableListOf<ErrorMemory>()
        private var nextId = 1L

        override fun insertProposal(
            category: String,
            question: String,
            proposedAnswer: String,
            source: String,
            timestamp: Long
        ): Long {
            val id = nextId++
            proposals.add(
                KnowledgeProposal(
                    id = id,
                    category = category,
                    question = question,
                    proposedAnswer = proposedAnswer,
                    status = KnowledgeStatus.PENDING,
                    source = source,
                    timestamp = timestamp
                )
            )
            return id
        }

        override fun insertError(
            question: String,
            incorrectAnswer: String,
            correctAnswer: String,
            reason: String,
            timestamp: Long
        ): Long {
            val id = nextId++
            errors.add(ErrorMemory(id, question, incorrectAnswer, correctAnswer, reason, timestamp))
            return id
        }

        override fun updateProposalStatus(id: Long, status: KnowledgeStatus) {
            val idx = proposals.indexOfFirst { it.id == id }
            if (idx >= 0) {
                proposals[idx] = proposals[idx].copy(status = status)
            }
        }

        override fun getProposalsByStatus(status: KnowledgeStatus): List<KnowledgeProposal> {
            return proposals.filter { it.status == status }
        }

        override fun getErrorMemories(limit: Int): List<ErrorMemory> {
            return errors.takeLast(limit).reversed()
        }
    }

    @Test
    fun pendingVerifiedAndRejectedProposalsRemainStrictlySeparated() {
        val manager = CollectiveMemoryManager(InMemoryCollectiveStore())

        val idPending = manager.proposeCorrection("Wax", "Candy Ring slot 1?", "Always Hard Wax (unverified)")
        val idVerified = manager.proposeCorrection("Gear", "Petal Belt vs Wand?", "Petal Belt is recommended first.")
        val idRejected = manager.proposeCorrection("Bees", "How many Gifted Basic Bees?", "Stack 5 Gifted Basic Bees.")

        assertEquals(3, manager.getPendingProposals().size)
        assertTrue(manager.getVerifiedKnowledge().isEmpty())

        manager.verifyProposal(idVerified)
        manager.rejectProposal(idRejected)

        val pending = manager.getPendingProposals()
        val verified = manager.getVerifiedKnowledge()

        assertEquals(listOf(idPending), pending.map { it.id })
        assertEquals(listOf(idVerified), verified.map { it.id })
        assertTrue(verified.none { it.status != KnowledgeStatus.VERIFIED })
        assertTrue(pending.none { it.status != KnowledgeStatus.PENDING })
    }
}
