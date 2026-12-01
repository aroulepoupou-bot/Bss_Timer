package com.example.bsstimer.optimizer

import com.example.bsstimer.model.AppliedWaxSlot
import com.example.bsstimer.model.Beequip
import com.example.bsstimer.model.OptimizationResult
import com.example.bsstimer.model.OptimizationStatus
import com.example.bsstimer.model.UserStatGoal
import com.example.bsstimer.model.WaxType

object BeequipOptimizerEngine {

    private val excludedBeequips = listOf("bottle_cap", "camo_bandana", "electric_candle", "pink_eraser", "thimble", "warm_scarf")

    private val causticFirstBeequips = listOf(
        "bang_snap", "smiley_sticker", "whistle", "paperclip",
        "lei", "lump_of_coal", "bandage", "charm_bracelet", "kazoo",
        "pink_shades", "bead_lizard", "camphor_lip_balm", "demon_talisman"
    )

    private val hardWax3TimesBeequips = listOf(
        "bubble_light", "reindeer_antlers", "warm_scarf", "toy_drum",
        "thumbtack", "sweatband", "pinecone", "paper_angel", "icicles",
        "snow_tiara", "elf_cap", "single_mitten", "beesmas_top",
        "peppermint_antennas", "snowglobe", "beesmas_tree_hat", "toy_horn",
        "beret", "poinsettia", "autumn_sunhat", "rose_headband"
    )

    fun optimize(
        beequip: Beequip,
        appliedWaxes: List<AppliedWaxSlot>,
        goals: List<UserStatGoal>,
        ownedStatValues: Map<String, Double?> = emptyMap(), // null = missing, not 0.0
        ownedTokens: Map<String, Boolean> = emptyMap(),
        potential: Int = 0,
        useGuideRules: Boolean = false
    ): OptimizationResult {
        // 0. Check if beequip is excluded
        if (excludedBeequips.contains(beequip.id)) {
            return OptimizationResult(
                nextRecommendedWax = null,
                status = OptimizationStatus.EXCLUDED,
                successProbability = null,
                destructionRisk = null,
                totalSoftWax = 0,
                totalHardWax = 0,
                totalCausticWax = 0,
                totalSwirledWax = 0,
                explanation = "⚠️ Guide Note: According to the official community guide, this beequip (${beequip.name}) is generally NOT worth waxing and is excluded from recommendations."
            )
        }

        // 1. Validate History Integrity (Slots 1-5, no duplicates, no gaps)
        val sortedWaxes = appliedWaxes.sortedBy { it.slotNumber }
        for (i in sortedWaxes.indices) {
            val slot = sortedWaxes[i]
            if (slot.slotNumber !in 1..5) {
                return invalidHistoryResult("Error: Slot number ${slot.slotNumber} is out of bounds (1-5).")
            }
            if (i > 0 && slot.slotNumber != sortedWaxes[i - 1].slotNumber + 1) {
                return invalidHistoryResult("Error: Gap detected in wax history before slot ${slot.slotNumber}.")
            }
        }
        if (sortedWaxes.map { it.slotNumber }.toSet().size != sortedWaxes.size) {
            return invalidHistoryResult("Error: Duplicate slot numbers detected in wax history.")
        }

        // 2. Check if destroyed by failed Caustic
        val failedCaustic = sortedWaxes.any { it.waxType == WaxType.CAUSTIC && !it.succeeded }
        if (failedCaustic) {
            return OptimizationResult(
                nextRecommendedWax = null,
                status = OptimizationStatus.DESTROYED,
                successProbability = null,
                destructionRisk = null,
                totalSoftWax = sortedWaxes.count { it.waxType == WaxType.SOFT },
                totalHardWax = sortedWaxes.count { it.waxType == WaxType.HARD },
                totalCausticWax = sortedWaxes.count { it.waxType == WaxType.CAUSTIC },
                totalSwirledWax = sortedWaxes.count { it.waxType == WaxType.SWIRLED },
                explanation = "❌ DESTROYED: A Caustic Wax failed on this beequip. It is permanently destroyed and cannot receive further waxes."
            )
        }

        val causticSucceeded = sortedWaxes.any { it.waxType == WaxType.CAUSTIC && it.succeeded }

        val waxesUsedCount = sortedWaxes.size
        if (waxesUsedCount >= 5) {
            return OptimizationResult(
                nextRecommendedWax = null,
                status = OptimizationStatus.MAX_SLOTS_REACHED,
                successProbability = null,
                destructionRisk = null,
                totalSoftWax = sortedWaxes.count { it.waxType == WaxType.SOFT },
                totalHardWax = sortedWaxes.count { it.waxType == WaxType.HARD },
                totalCausticWax = sortedWaxes.count { it.waxType == WaxType.CAUSTIC },
                totalSwirledWax = sortedWaxes.count { it.waxType == WaxType.SWIRLED },
                explanation = "⚠️ Max wax limit reached (5/5 slots used). No more waxes can be applied."
            )
        }

        val currentSlot = waxesUsedCount + 1

        if (goals.isEmpty() && !useGuideRules) {
            return OptimizationResult(
                nextRecommendedWax = null,
                status = OptimizationStatus.UNVERIFIED,
                successProbability = null,
                destructionRisk = null,
                totalSoftWax = 0,
                totalHardWax = 0,
                totalCausticWax = 0,
                totalSwirledWax = 0,
                explanation = "⚠️ Error: Please select at least one target stat goal (P1, P2, or P3)."
            )
        }

        val primaryGoal = goals.find { it.priority == 1 } ?: goals.firstOrNull()
        val targetStatInfo = primaryGoal?.let { g -> beequip.stats.find { it.statName.equals(g.statName, ignoreCase = true) } }

        // ==========================================
        // 3. BASE MODE (Custom Goals Optimization)
        // ==========================================
        if (!useGuideRules) {
            val needsCaustic = primaryGoal?.causticNeeded == true && !causticSucceeded
            val statName = primaryGoal?.statName ?: "Stat"
            if (needsCaustic) {
                return OptimizationResult(
                    nextRecommendedWax = WaxType.CAUSTIC,
                    status = OptimizationStatus.VERIFIED,
                    successProbability = 0.25,
                    destructionRisk = 0.75,
                    totalSoftWax = 0,
                    totalHardWax = 0,
                    totalCausticWax = 1,
                    totalSwirledWax = 0,
                    explanation = "👉 BASE MODE (Simplified Recommendation - Slot $currentSlot/5): Caustic Wax required for $statName (25% success, 75% risk)."
                )
            } else if (targetStatInfo?.causticNeeded == false) {
                return OptimizationResult(
                    nextRecommendedWax = WaxType.HARD,
                    status = OptimizationStatus.VERIFIED,
                    successProbability = 0.60,
                    destructionRisk = 0.0,
                    totalSoftWax = 0,
                    totalHardWax = 1,
                    totalCausticWax = 0,
                    totalSwirledWax = 0,
                    explanation = "👉 BASE MODE (Simplified Recommendation - Slot $currentSlot/5): Hard Wax (+2 levels, 60% success) to upgrade $statName safely."
                )
            } else {
                return OptimizationResult(
                    nextRecommendedWax = WaxType.SWIRLED,
                    status = OptimizationStatus.VERIFIED,
                    successProbability = 1.00,
                    destructionRisk = 0.0,
                    totalSoftWax = 0,
                    totalHardWax = 0,
                    totalCausticWax = 0,
                    totalSwirledWax = 1,
                    explanation = "👉 BASE MODE (Simplified Recommendation - Slot $currentSlot/5): Swirled Wax (100% success) to reroll for $statName."
                )
            }
        }

        // ==========================================
        // 4. GUIDE RULES MODE (Official PDF Meta)
        // ==========================================
        var nextWax: WaxType? = null
        var successProb: Double? = null
        var risk: Double? = null
        var explanation = ""

        if (causticFirstBeequips.contains(beequip.id) && currentSlot == 1 && !causticSucceeded) {
            nextWax = WaxType.CAUSTIC
            successProb = 0.25
            risk = 0.75
            explanation = "📘 Guide Rule (${beequip.name} - 1st Wax): 1st Wax Caustic Wax mandatory (25% success, 75% risk)."
        } else if (hardWax3TimesBeequips.contains(beequip.id) && currentSlot <= 3) {
            nextWax = WaxType.HARD
            successProb = 0.60
            risk = 0.0
            explanation = "📘 Guide Rule (${beequip.name} - Slot $currentSlot/5): Hard Wax initial mandatory sequence (3 times)."
        } else {
            when (beequip.id) {
                "candy_ring" -> {
                    val honeyAtHive = ownedStatValues["Honey At Hive"]
                    val honeyPerGoo = ownedStatValues["Honey Per Goo"]
                    val slot1Failed = sortedWaxes.firstOrNull()?.let { !it.succeeded } == true

                    if (currentSlot == 1) {
                        if (honeyAtHive == null) {
                            return unverifiedResult("Candy Ring: 'Honey at Hive' value is missing (null). Cannot evaluate 1st wax rule safely.")
                        }
                        if (honeyAtHive == 3.0) {
                            return unverifiedResult("Candy Ring: Honey at Hive = 3.0 is unverified in guide (guide specifies < 3.0 or >= 4.0).")
                        }
                        if (honeyAtHive < 3.0) {
                            nextWax = WaxType.CAUSTIC; successProb = 0.25; risk = 0.75
                            explanation = "📘 Guide (Candy Ring - 1st Wax): Honey at Hive < 3 ➔ Caustic Wax."
                        } else {
                            nextWax = WaxType.HARD; successProb = 0.60; risk = 0.0
                            explanation = "📘 Guide (Candy Ring - 1st Wax): Honey at Hive >= 4 ➔ Hard Wax."
                        }
                    } else if (currentSlot == 2) {
                        if (honeyPerGoo == null || honeyAtHive == null) {
                            return unverifiedResult("Candy Ring: Required stats ('Honey Per Goo' or 'Honey at Hive') are missing.")
                        }
                        if (honeyPerGoo > 3.0 || honeyAtHive > 5.0) {
                            nextWax = WaxType.HARD; successProb = 0.60; risk = 0.0
                            explanation = "📘 Guide (Candy Ring - 2nd Wax): Hard Wax."
                        } else if (slot1Failed || potential <= 3) {
                            nextWax = WaxType.CAUSTIC; successProb = 0.25; risk = 0.75
                            explanation = "📘 Guide (Candy Ring - 2nd Wax): Caustic Wax (Hard/Caustic failure on slot 1 or Potential <= 3)."
                        } else {
                            nextWax = WaxType.SWIRLED; successProb = 1.00; risk = 0.0
                            explanation = "📘 Guide (Candy Ring - 2nd Wax): Swirled Wax."
                        }
                    } else {
                        nextWax = WaxType.SWIRLED; successProb = 1.00; risk = 0.0
                        explanation = "📘 Guide (Candy Ring - Slot $currentSlot): Swirled Wax."
                    }
                }
                "smiley_sticker" -> {
                    val hasHoneyMark = ownedTokens["Honey Mark"] == true
                    if (currentSlot == 1 && !causticSucceeded) {
                        nextWax = WaxType.CAUSTIC; successProb = 0.25; risk = 0.75
                        explanation = "📘 Guide (Smiley Sticker - 1st Wax): 1st Wax Caustic Wax."
                    } else if (hasHoneyMark) {
                        nextWax = WaxType.HARD; successProb = 0.60; risk = 0.0
                        explanation = "📘 Guide (Smiley Sticker): Has Honey Mark token ➔ Hard Wax ONLY."
                    } else {
                        nextWax = WaxType.SWIRLED; successProb = 1.00; risk = 0.0
                        explanation = "📘 Guide (Smiley Sticker): No Honey Mark token ➔ Swirl."
                    }
                }
                else -> {
                    return unverifiedResult("⚠️ Règle non vérifiée / Non documentée pour le beequip '${beequip.name}' à ce slot. Aucune recommandation automatique n'est générée.")
                }
            }
        }

        return OptimizationResult(
            nextRecommendedWax = nextWax,
            status = OptimizationStatus.VERIFIED,
            successProbability = successProb,
            destructionRisk = risk,
            totalSoftWax = sortedWaxes.count { it.waxType == WaxType.SOFT },
            totalHardWax = sortedWaxes.count { it.waxType == WaxType.HARD },
            totalCausticWax = sortedWaxes.count { it.waxType == WaxType.CAUSTIC },
            totalSwirledWax = sortedWaxes.count { it.waxType == WaxType.SWIRLED },
            explanation = explanation
        )
    }

    private fun invalidHistoryResult(message: String): OptimizationResult {
        return OptimizationResult(
            nextRecommendedWax = null,
            status = OptimizationStatus.INVALID_HISTORY,
            successProbability = null,
            destructionRisk = null,
            totalSoftWax = 0,
            totalHardWax = 0,
            totalCausticWax = 0,
            totalSwirledWax = 0,
            explanation = "❌ INVALID HISTORY: $message"
        )
    }

    private fun unverifiedResult(message: String): OptimizationResult {
        return OptimizationResult(
            nextRecommendedWax = null,
            status = OptimizationStatus.UNVERIFIED,
            successProbability = null,
            destructionRisk = null,
            totalSoftWax = 0,
            totalHardWax = 0,
            totalCausticWax = 0,
            totalSwirledWax = 0,
            explanation = message
        )
    }
}
