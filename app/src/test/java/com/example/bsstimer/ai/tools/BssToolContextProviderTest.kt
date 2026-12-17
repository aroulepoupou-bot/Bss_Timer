package com.example.bsstimer.ai.tools

import com.example.bsstimer.model.Beequip
import com.example.bsstimer.model.BeequipStat
import org.junit.Assert.assertTrue
import org.junit.Test

class BssToolContextProviderTest {

    private val sampleBeequips = listOf(
        Beequip(
            id = "candy_ring",
            name = "Candy Ring",
            sourcePage = 12,
            stats = listOf(
                BeequipStat(
                    id = "hb_hah",
                    kind = "hive_bonus",
                    slotLabel = "Hive Bonus 1:",
                    statName = "%Honey At Hive",
                    minBaseValue = "1%",
                    maxBaseValue = "5%",
                    maxTotalValue = "12%",
                    baseStatChance = "20%",
                    upgradeWeight = "10%",
                    maxUpgrades = "5",
                    upgradeValue1 = "1%",
                    bias = "-",
                    upgradeValue2 = "-",
                    causticNeeded = false
                )
            )
        )
    )

    private val provider = BssToolContextProvider { sampleBeequips }

    @Test
    fun extractsExactCraftRecipeAndBlenderSubRecipesInFrench() {
        val facts = provider.extractRelevantToolFacts("Comment crafter le masque diamant ?")
        assertTrue(facts.any { it.contains("Diamond Mask") && it.contains("Blue Extract: 250") && it.contains("Diamond Egg: 5") })
        assertTrue(facts.any { it.contains("Blender sub-recipes") && it.contains("Blue Extract") })
    }

    @Test
    fun extractsExactBondCalculatorRangeWithoutLongOverflowAtLevel25() {
        val facts = provider.extractRelevantToolFacts("Combien coûte le bond du niveau 24 au niveau 25 ?")
        assertTrue(facts.any { it.contains("Bond Calculator Exact Range (Lv 24 -> Lv 25") })
        // 9,000,000,000,000,000,000 * 50 = 450,000,000,000,000,000,000 (must not overflow to negative)
        assertTrue(facts.any { it.contains("450000000000000000000 Honey") && it.contains("450Qn") })
    }

    @Test
    fun extractsBeequipStatsWaxingMechanicsAndTimerSchedules() {
        val waxFacts = provider.extractRelevantToolFacts("Quelle cire utiliser sur Candy Ring ?")
        assertTrue(waxFacts.any { it.contains("Waxing Mechanics") && it.contains("Caustic Wax") })
        assertTrue(waxFacts.any { it.contains("Beequip Data [Candy Ring]") && it.contains("%Honey At Hive") })

        val timerFacts = provider.extractRelevantToolFacts("Quand spawn Puffshroom et quel est le cooldown du Coconut Crab ?")
        assertTrue(timerFacts.any { it.contains("Spawn Schedule [Puffshroom]") && it.contains(":15 and :45") })
        assertTrue(timerFacts.any { it.contains("Coconut crab") && it.contains("1d 12h") })
    }
}
