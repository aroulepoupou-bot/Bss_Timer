package com.example.bsstimer.optimizer

import com.example.bsstimer.model.Beequip
import com.example.bsstimer.model.OptimizationResult
import com.example.bsstimer.model.UserStatGoal
import com.example.bsstimer.model.WaxType

object BeequipOptimizerEngine {

    private val causticFirstBeequips = listOf(
        "bang_snap", "smiley_sticker", "whistle", "thimble", "paperclip",
        "lei", "lump_of_coal", "bandage", "charm_bracelet", "kazoo",
        "pink_shades", "bead_lizard", "camphor_lip_balm", "demon_talisman"
    )

    private val hardWax3TimesBeequips = listOf(
        "bubble_light", "reindeer_antlers", "warm_scarf", "toy_drum",
        "thumbtack", "sweatband", "pinecone", "paper_angel", "icicles",
        "snow_tiara", "elf_cap", "single_mitten", "beesmas_top",
        "peppermint_antennas", "snowglobe", "beesmas_tree_hat", "toy_horn",
        "camo_bandana", "beret", "poinsettia", "autumn_sunhat", "rose_headband"
    )

    fun optimize(
        beequip: Beequip,
        waxHistory: List<String>, // chronological applied wax history (Slots 1 to 5)
        causticSucceeded: Boolean,
        goals: List<UserStatGoal>,
        ownedStatValues: Map<String, String> = emptyMap(),
        potential: Int = 0,
        useGuideRules: Boolean = false,
        simulations: Int = 2000,
        seed: Long = 42L
    ): OptimizationResult {
        if (goals.isEmpty()) {
            return OptimizationResult(
                nextRecommendedWax = WaxType.SOFT,
                successProbability = 0.0,
                destructionRisk = 0.0,
                totalSoftWax = 0,
                totalHardWax = 0,
                totalCausticWax = 0,
                totalSwirledWax = 0,
                explanation = "⚠️ Error: Please select at least one target stat goal (P1, P2, or P3)."
            )
        }

        val waxesUsedCount = waxHistory.count { it != "None" }
        if (waxesUsedCount >= 5) {
            return OptimizationResult(
                nextRecommendedWax = WaxType.SOFT,
                successProbability = 0.0,
                destructionRisk = 0.0,
                totalSoftWax = 0,
                totalHardWax = 0,
                totalCausticWax = 0,
                totalSwirledWax = 0,
                explanation = "⚠️ Max wax limit reached (5/5 slots used). No more waxes can be applied to this beequip."
            )
        }

        val currentSlot = waxesUsedCount + 1
        val primaryGoal = goals.find { it.priority == 1 } ?: goals.first()
        val targetStatInfo = beequip.stats.find { it.statName.equals(primaryGoal.statName, ignoreCase = true) }

        // ==========================================
        // ABSOLUTE RULE #1: CAUSTIC OVERRIDE
        // ==========================================
        val needsCausticFirst = goals.any { it.causticNeeded } && !causticSucceeded
        if (needsCausticFirst) {
            return OptimizationResult(
                nextRecommendedWax = WaxType.CAUSTIC,
                successProbability = 0.25,
                destructionRisk = 0.75,
                totalSoftWax = 0,
                totalHardWax = 0,
                totalCausticWax = 1,
                totalSwirledWax = 0,
                explanation = "👉 ABSOLUTE PRIORITY (Slot $currentSlot/5): Caustic Wax. Mandatory because your target goal (${primaryGoal.statName}) requires Caustic! (25% success, 75% risk of destruction)."
            )
        }

        var nextWax = WaxType.HARD
        var successProb = 0.60
        var risk = 0.0
        var explanation = ""

        val targetRequiresCaustic = targetStatInfo?.causticNeeded == true

        if (useGuideRules) {
            // Strict Guide Rules enforcement from 1st to 5th wax
            if (causticFirstBeequips.contains(beequip.id) && currentSlot == 1 && !causticSucceeded) {
                nextWax = WaxType.CAUSTIC; successProb = 0.25; risk = 0.75
                explanation = "📘 Guide Rule (${beequip.name} - 1st Wax): 1st Wax Caustic Wax mandatory (25% success, 75% risk)."
            } else if (hardWax3TimesBeequips.contains(beequip.id) && currentSlot <= 3) {
                nextWax = WaxType.HARD; successProb = 0.60; risk = 0.0
                explanation = "📘 Guide Rule (${beequip.name} - Slot $currentSlot/5): Hard Wax initial mandatory sequence (3 times)."
            } else {
                val hardSuccesses = waxHistory.count { it.contains("Hard") && it.contains("Pass") }
                when (beequip.id) {
                    "candy_ring" -> {
                        val honeyAtHive = ownedStatValues.entries.find { it.key.contains("Honey At Hive", ignoreCase = true) }?.value?.toDoubleOrNull() ?: 0.0
                        val honeyPerGoo = ownedStatValues.entries.find { it.key.contains("Honey Per Goo", ignoreCase = true) }?.value?.toDoubleOrNull() ?: 0.0
                        val slot1Failed = waxHistory.isNotEmpty() && waxHistory[0].contains("Fail")

                        if (currentSlot == 1) {
                            if (honeyAtHive < 3.0) { nextWax = WaxType.CAUSTIC; successProb = 0.25; risk = 0.75; explanation = "📘 Guide (Candy Ring - 1st Wax): Honey at Hive < 3 ➔ Caustic Wax." }
                            else { nextWax = WaxType.HARD; successProb = 0.60; explanation = "📘 Guide (Candy Ring - 1st Wax): Honey at Hive >= 4 ➔ Hard Wax." }
                        } else if (currentSlot == 2) {
                            if (honeyPerGoo > 3.0 || honeyAtHive > 5.0) { nextWax = WaxType.HARD; successProb = 0.60; explanation = "📘 Guide (Candy Ring - 2nd Wax): Honey Per Goo > 3 or Honey at Hive > 5 ➔ Hard Wax." }
                            else if (slot1Failed || potential <= 3) { nextWax = WaxType.CAUSTIC; successProb = 0.25; risk = 0.75; explanation = "📘 Guide (Candy Ring - 2nd Wax): Otherwise (Hard failed or <=3 Pot) ➔ Caustic Wax." }
                            else { nextWax = WaxType.SWIRLED; successProb = 1.00; explanation = "📘 Guide (Candy Ring - 2nd Wax): Otherwise ➔ Swirled Wax." }
                        } else {
                            if (honeyPerGoo > 3.0 || honeyAtHive > 5.0) { nextWax = WaxType.HARD; explanation = "📘 Guide (Candy Ring - Slot $currentSlot): Hard Wax." }
                            else { nextWax = WaxType.SWIRLED; successProb = 1.00; explanation = "📘 Guide (Candy Ring - Slot $currentSlot): Otherwise ➔ Swirled Wax." }
                        }
                    }
                    "smiley_sticker" -> {
                        if (currentSlot == 1 && !causticSucceeded) {
                            nextWax = WaxType.CAUSTIC; successProb = 0.25; risk = 0.75
                            explanation = "📘 Guide (Smiley Sticker - 1st Wax): 1st Wax Caustic Wax."
                        } else {
                            val hasHoneyMark = ownedStatValues.keys.any { it.contains("Honey Mark", ignoreCase = true) }
                            if (hasHoneyMark) {
                                nextWax = WaxType.HARD; successProb = 0.60
                                explanation = "📘 Guide (Smiley Sticker): If it has Honey Mark ➔ Hard Wax ONLY."
                            } else {
                                nextWax = WaxType.SWIRLED; successProb = 1.00
                                explanation = "📘 Guide (Smiley Sticker): No Honey Mark ➔ Swirl."
                            }
                        }
                    }
                    else -> {
                        nextWax = WaxType.HARD; successProb = 0.60
                        explanation = "📘 Guide Rule (${beequip.name}): Hard Wax recommended for slot $currentSlot."
                    }
                }
            }
        } else {
            // Standard Custom Base Rules
            if (targetStatInfo?.causticNeeded == true && !causticSucceeded) {
                nextWax = WaxType.CAUSTIC; successProb = 0.25; risk = 0.75
                explanation = "👉 BASE RULE (Slot $currentSlot/5): Caustic Wax required for ${primaryGoal.statName} (25% success, 75% risk)."
            } else if (targetStatInfo?.causticNeeded == false) {
                nextWax = WaxType.HARD; successProb = 0.60; risk = 0.0
                explanation = "👉 BASE RULE (Slot $currentSlot/5): Hard Wax (+2 levels, 60% success) to upgrade ${primaryGoal.statName} safely."
            } else {
                nextWax = WaxType.SWIRLED; successProb = 1.00; risk = 0.0
                explanation = "👉 BASE RULE (Slot $currentSlot/5): Swirled Wax (100% success) to reroll for ${primaryGoal.statName}."
            }
        }

        return OptimizationResult(
            nextRecommendedWax = nextWax,
            successProbability = successProb,
            destructionRisk = risk,
            totalSoftWax = if (nextWax == WaxType.SOFT) 1 else 0,
            totalHardWax = if (nextWax == WaxType.HARD) 1 else 0,
            totalCausticWax = if (nextWax == WaxType.CAUSTIC) 1 else 0,
            totalSwirledWax = if (nextWax == WaxType.SWIRLED) 1 else 0,
            explanation = explanation
        )
    }
}
