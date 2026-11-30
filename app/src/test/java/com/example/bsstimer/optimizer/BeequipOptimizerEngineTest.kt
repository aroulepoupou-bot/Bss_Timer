package com.example.bsstimer.optimizer

import com.example.bsstimer.model.Beequip
import com.example.bsstimer.model.BeequipStat
import com.example.bsstimer.model.UserStatGoal
import com.example.bsstimer.model.WaxType
import org.junit.Assert.assertEquals
import org.junit.Test

class BeequipOptimizerEngineTest {

    private fun dummyBeequip(id: String, name: String, stats: List<BeequipStat> = emptyList()): Beequip {
        return Beequip(id = id, name = name, sourcePage = 1, stats = stats)
    }

    @Test
    fun testCandyRingGuideRules() {
        val beequip = dummyBeequip("candy_ring", "Candy Ring")
        val goals = listOf(UserStatGoal("Honey At Hive", 1, false))

        // Slot 1: Honey at Hive < 3 -> Caustic
        val res1 = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            waxHistory = emptyList(),
            causticSucceeded = false,
            goals = goals,
            ownedStatValues = mapOf("Honey At Hive" to "2.0"),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(WaxType.CAUSTIC, res1.nextRecommendedWax)

        // Slot 1: Honey at Hive >= 4 -> Hard
        val res1b = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            waxHistory = emptyList(),
            causticSucceeded = false,
            goals = goals,
            ownedStatValues = mapOf("Honey At Hive" to "4.0"),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(WaxType.HARD, res1b.nextRecommendedWax)

        // Slot 2: Hard failed on slot 1 -> Caustic
        val res2 = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            waxHistory = listOf("Hard Wax (Fail)"),
            causticSucceeded = false,
            goals = goals,
            ownedStatValues = mapOf("Honey At Hive" to "4.0", "Honey Per Goo" to "1.0"),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(WaxType.CAUSTIC, res2.nextRecommendedWax)
    }

    @Test
    fun testWhistleGuideRules() {
        val beequip = dummyBeequip("whistle", "Whistle")
        val goals = listOf(UserStatGoal("Super-Crit Power", 1, true))

        // Slot 1 -> Caustic First Wax
        val res1 = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            waxHistory = emptyList(),
            causticSucceeded = false,
            goals = goals,
            ownedStatValues = emptyMap(),
            potential = 5,
            useGuideRules = true
        )
        assertEquals(WaxType.CAUSTIC, res1.nextRecommendedWax)
    }

    @Test
    fun testSmileyStickerGuideRules() {
        val beequip = dummyBeequip("smiley_sticker", "Smiley Sticker")
        val goals = listOf(UserStatGoal("+Honey Mark", 1, true))

        // Slot 1 -> Caustic First Wax
        val res1 = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            waxHistory = emptyList(),
            causticSucceeded = false,
            goals = goals,
            ownedStatValues = emptyMap(),
            potential = 5,
            useGuideRules = true
        )
        assertEquals(WaxType.CAUSTIC, res1.nextRecommendedWax)
    }

    @Test
    fun testBaseRuleCausticOverride() {
        val beequip = dummyBeequip("some_beequip", "Some Beequip", listOf(
            BeequipStat("1", "bee_stat", "1", "Super-Crit Power", "1", "2", "5", "10%", "1", "5", "1", "1", "1", true)
        ))
        val goals = listOf(UserStatGoal("Super-Crit Power", 1, true))

        // If caustic needed and not succeeded, always returns Caustic regardless of guide rules toggle
        val res = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            waxHistory = listOf("Hard Wax (Pass)"),
            causticSucceeded = false,
            goals = goals,
            ownedStatValues = emptyMap(),
            potential = 5,
            useGuideRules = false
        )
        assertEquals(WaxType.CAUSTIC, res.nextRecommendedWax)
    }
}
