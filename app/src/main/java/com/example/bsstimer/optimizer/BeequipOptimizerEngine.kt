package com.example.bsstimer.optimizer

import com.example.bsstimer.model.AppliedWaxSlot
import com.example.bsstimer.model.Beequip
import com.example.bsstimer.model.OptimizationResult
import com.example.bsstimer.model.OptimizationStatus
import com.example.bsstimer.model.UserStatGoal
import com.example.bsstimer.model.WaxType

object BeequipOptimizerEngine {

    private val excludedBeequips = listOf(
        "bottle_cap",
        "camo_bandana",
        "electric_candle",
        "pink_eraser",
        "thimble",
        "warm_scarf",
    )

    private val causticFirstBeequips = listOf(
        "bang_snap",
        "smiley_sticker",
        "whistle",
        "paperclip",
        "lei",
        "lump_of_coal",
        "bandage",
        "charm_bracelet",
        "kazoo",
        "pink_shades",
        "bead_lizard",
        "camphor_lip_balm",
        "demon_talisman",
    )

    private val hardWax3TimesBeequips = listOf(
        "reindeer_antlers",
        "warm_scarf",
        "toy_drum",
        "thumbtack",
        "sweatband",
        "icicles",
        "snow_tiara",
        "single_mitten",
        "peppermint_antennas",
        "snowglobe",
        "beesmas_tree_hat",
        "toy_horn",
        "poinsettia",
        "rose_headband",
    )

    private val noGuideBeequips = listOf(
        "beesmas_tree_hat",
    )

    fun optimize(
        beequip: Beequip,
        appliedWaxes: List<AppliedWaxSlot>,
        goals: List<UserStatGoal>,
        ownedStatValues: Map<String, Double?> = emptyMap(),
        ownedTokens: Map<String, Boolean> = emptyMap(),
        potential: Int = 0,
        useGuideRules: Boolean = false,
    ): OptimizationResult {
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
                explanation = "⚠️ Guide Note: According to the official community guide, this beequip (${beequip.name}) is generally NOT worth waxing and is excluded from recommendations.",
            )
        }

        if (noGuideBeequips.contains(beequip.id)) {
            return unverifiedResult("⚠️ UNVERIFIED Status: '${beequip.name}' is not covered by official guide rules. Please use Base Mode for custom stat targeting.")
        }

        val sortedWaxes = appliedWaxes.sortedBy { it.slotNumber }
        if (sortedWaxes.isNotEmpty() && sortedWaxes.first().slotNumber != 1) {
            return invalidHistoryResult("Error: Wax history must start at slot 1.")
        }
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
                explanation = "❌ DESTROYED: A Caustic Wax failed on this beequip. It is permanently destroyed and cannot receive further waxes.",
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
                explanation = "⚠️ Max wax limit reached (5/5 slots used). No more waxes can be applied.",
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
                explanation = "⚠️ Error: Please select at least one target stat goal (P1, P2, or P3).",
            )
        }

        val primaryGoal = goals.find { it.priority == 1 } ?: goals.firstOrNull()
        val targetStatInfo = primaryGoal?.let { g -> beequip.stats.find { it.statName.equals(g.statName, ignoreCase = true) } }

        if (!useGuideRules) {
            val needsCaustic = primaryGoal?.causticNeeded == true && !causticSucceeded
            val statName = primaryGoal?.statName ?: "Stat"
            return if (needsCaustic) {
                OptimizationResult(
                    nextRecommendedWax = WaxType.CAUSTIC,
                    status = OptimizationStatus.VERIFIED,
                    successProbability = 0.25,
                    destructionRisk = 0.75,
                    totalSoftWax = 0,
                    totalHardWax = 0,
                    totalCausticWax = 1,
                    totalSwirledWax = 0,
                    explanation = "👉 BASE MODE (Simplified Recommendation - Slot $currentSlot/5): Caustic Wax required for $statName (25% success, 75% risk).",
                )
            } else if (targetStatInfo?.causticNeeded == false) {
                OptimizationResult(
                    nextRecommendedWax = WaxType.HARD,
                    status = OptimizationStatus.VERIFIED,
                    successProbability = 0.60,
                    destructionRisk = 0.0,
                    totalSoftWax = 0,
                    totalHardWax = 1,
                    totalCausticWax = 0,
                    totalSwirledWax = 0,
                    explanation = "👉 BASE MODE (Simplified Recommendation - Slot $currentSlot/5): Hard Wax (+2 levels, 60% success) to upgrade $statName safely.",
                )
            } else {
                OptimizationResult(
                    nextRecommendedWax = WaxType.SWIRLED,
                    status = OptimizationStatus.VERIFIED,
                    successProbability = 1.00,
                    destructionRisk = 0.0,
                    totalSoftWax = 0,
                    totalHardWax = 0,
                    totalCausticWax = 0,
                    totalSwirledWax = 1,
                    explanation = "👉 BASE MODE (Simplified Recommendation - Slot $currentSlot/5): Swirled Wax (100% success) to reroll for $statName.",
                )
            }
        }

        val (nextWax, successProb, risk, explanation) = if (causticFirstBeequips.contains(beequip.id) && currentSlot == 1 && !causticSucceeded) {
            Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide Rule (${beequip.name} - 1st Wax): 1st Wax Caustic Wax mandatory (25% success, 75% risk).")
        } else if (hardWax3TimesBeequips.contains(beequip.id)) {
            if (currentSlot <= 3) {
                Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide Rule (${beequip.name} - Slot $currentSlot/5): Hard Wax initial mandatory sequence (3 times).")
            } else {
                val hardSuccesses = sortedWaxes.count { it.waxType == WaxType.HARD && it.succeeded }
                if (currentSlot == 4) {
                    if (hardSuccesses >= 2 || potential >= 4) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (${beequip.name} - Slot 4): Hard Wax recommended based on successful sequence.")
                    } else {
                        Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (${beequip.name} - Slot 4): Swirled Wax recommended.")
                    }
                } else {
                    if (hardSuccesses >= 3 || potential >= 5) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (${beequip.name} - Slot 5): Hard Wax recommended.")
                    } else {
                        Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (${beequip.name} - Slot 5): Discard / Swirled Wax recommended.")
                    }
                }
            }
        } else {
            when (beequip.id) {
                "candy_ring" -> {
                    val honeyAtHive = ownedStatValues.getStatValue("Honey At Hive", "%Honey At Hive")
                    val honeyPerGoo = ownedStatValues.getStatValue("Honey Per Goo", "%Honey Per Goo")
                    val slot1Failed = sortedWaxes.firstOrNull()?.let { !it.succeeded } == true

                    if (currentSlot == 1) {
                        if (honeyAtHive == null) {
                            return unverifiedResult("⚠️ UNVERIFIED Status (Candy Ring): 'Honey at Hive' value is missing (null). Please enter its value to evaluate the 1st wax rule safely.")
                        }
                        if (honeyAtHive <= 3.0) {
                            Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Candy Ring - 1st Wax): Honey at Hive <= 3 ➔ Caustic Wax.")
                        } else {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Candy Ring - 1st Wax): Honey at Hive >= 4 ➔ Hard Wax.")
                        }
                    } else if (currentSlot == 2) {
                        if (honeyPerGoo == null || honeyAtHive == null) {
                            return unverifiedResult("⚠️ UNVERIFIED Status (Candy Ring): Required stats ('Honey Per Goo' or 'Honey at Hive') are missing for slot 2.")
                        }
                        if (honeyPerGoo > 3.0 || honeyAtHive > 5.0) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Candy Ring - 2nd Wax): Hard Wax.")
                        } else if (slot1Failed || potential <= 3) {
                            Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Candy Ring - 2nd Wax): Caustic Wax (Hard/Caustic failure on slot 1 or Potential <= 3).")
                        } else {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Candy Ring - 2nd Wax): Swirled Wax.")
                        }
                    } else {
                        Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Candy Ring - Slot $currentSlot): Swirled Wax.")
                    }
                }
                "smiley_sticker" -> {
                    val hasHoneyMark = ownedTokens["Honey Mark"] == true
                    if (currentSlot == 1 && !causticSucceeded) {
                        Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Smiley Sticker - 1st Wax): 1st Wax Caustic Wax.")
                    } else if (hasHoneyMark) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Smiley Sticker): Has Honey Mark token ➔ Hard Wax ONLY.")
                    } else {
                        Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Smiley Sticker): No Honey Mark token ➔ Swirl.")
                    }
                }
                "autumn_sunhat" -> {
                    val wp = ownedStatValues.getStatValue("White Pollen", "%White Pollen")
                    val wfc = ownedStatValues.getStatValue("White Field Capacity", "%White Field Capacity")
                    if (wp == null || wfc == null) {
                        return unverifiedResult("⚠️ UNVERIFIED Status (Autumn Sunhat): Required stats ('White Pollen' or 'White Field Capacity') are missing (null). Please enter them in the interface.")
                    }
                    when (currentSlot) {
                        1 -> {
                            if (wp < 4.0 && wfc < 10.0) {
                                Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Autumn Sunhat - 1st Wax): White Pollen < 4 and White Field Capacity < 10 ➔ Swirl Wax.")
                            } else {
                                Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Autumn Sunhat - 1st Wax): White Pollen >= 4 or White Field Capacity >= 10 ➔ Hard Wax.")
                            }
                        }
                        2 -> {
                            if (wp >= 4.0 || wfc >= 14.0) {
                                Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Autumn Sunhat - 2nd Wax): White Pollen >= 4 or White Field Capacity >= 14 ➔ Hard Wax.")
                            } else {
                                Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Autumn Sunhat - 2nd Wax): Otherwise ➔ Swirl Wax.")
                            }
                        }
                        3 -> {
                            if (wp >= 5.0 || wfc >= 14.0) {
                                Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Autumn Sunhat - 3rd Wax): White Pollen >= 5 or White Field Capacity >= 14 ➔ Hard Wax.")
                            } else {
                                Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Autumn Sunhat - 3rd Wax): Otherwise ➔ Swirl Wax.")
                            }
                        }
                        else -> {
                            return unverifiedResult("⚠️ UNVERIFIED Status: No official guide rule documented for Autumn Sunhat at slot $currentSlot.")
                        }
                    }
                }
                "bang_snap" -> {
                    if (currentSlot == 1 && !causticSucceeded) {
                        Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Bang Snap - 1st Wax): 1st Wax Caustic Wax.")
                    } else {
                        val hasBombPlus = ownedTokens.entries.any { (k, v) -> v && k.contains("Bomb+", ignoreCase = true) }
                        if (hasBombPlus) {
                            Quad(WaxType.SOFT, 1.00, 0.0, "📘 Guide (Bang Snap - Slot $currentSlot): Has Bomb+ token ➔ Soft Wax.")
                        } else {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Bang Snap - Slot $currentSlot): No Bomb+ token ➔ Swirled Wax.")
                        }
                    }
                }
                "whistle" -> {
                    if (currentSlot == 1 && !causticSucceeded) {
                        Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Whistle - 1st Wax): Caustic First Wax.")
                    } else {
                        val melody = ownedTokens["Melody"] == true || ownedStatValues.keys.any { it.contains("Melody", ignoreCase = true) }
                        val beeMovespeed = ownedStatValues.getStatValue("Bee Movespeed", "%Bee Movespeed") ?: 0.0
                        val scp = ownedStatValues.getStatValue("Super Crit Power", "%Super Crit Power") ?: 0.0

                        if (melody || (scp >= 2.0 && beeMovespeed > 0.0) || scp >= 4.0) {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Whistle - Slot $currentSlot): Melody / High SCP achieved ➔ Stop Waxing or Swirl if above threshold.")
                        } else {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Whistle - Slot $currentSlot): Swirled Wax per guide table.")
                        }
                    }
                }
                "bandage" -> {
                    if (currentSlot == 1 && !causticSucceeded) {
                        Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Bandage - 1st Wax): 1st Wax Caustic Wax.")
                    } else {
                        val hasBeeAttack = ownedStatValues.keys.any { it.contains("Bee Attack", ignoreCase = true) } || ownedTokens.keys.any { it.contains("Bee Attack", ignoreCase = true) }
                        Quad(WaxType.SWIRLED, 1.00, 0.0, if (hasBeeAttack) "📘 Guide (Bandage - Slot $currentSlot): Bee Attack Hive Bonus present ➔ Stop Waxing / Swirl." else "📘 Guide (Bandage - Slot $currentSlot): Swirled Wax.")
                    }
                }
                "charm_bracelet" -> {
                    if (currentSlot == 1 && !causticSucceeded) {
                        Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Charm Bracelet - 1st Wax): 1st Wax Caustic Wax.")
                    } else {
                        val hasMelody = ownedTokens.entries.any { (k, v) -> v && k.contains("Melody", ignoreCase = true) }
                        Quad(WaxType.SWIRLED, 1.00, 0.0, if (hasMelody) "📘 Guide (Charm Bracelet - Slot $currentSlot): Melody Ability present ➔ Stop Waxing / Swirl." else "📘 Guide (Charm Bracelet - Slot $currentSlot): Swirled Wax.")
                    }
                }
                "demon_talisman" -> {
                    if (currentSlot == 1 && !causticSucceeded) {
                        Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Demon Talisman - 1st Wax): 1st Wax Caustic Wax.")
                    } else {
                        val hasInferno = ownedTokens.entries.any { (k, v) -> v && k.contains("Inferno", ignoreCase = true) }
                        val scp = ownedStatValues.getStatValue("Super Crit Power", "%Super Crit Power") ?: 0.0
                        Quad(WaxType.SWIRLED, 1.00, 0.0, if (hasInferno || scp >= 4.0) "📘 Guide (Demon Talisman - Slot $currentSlot): Inferno or SCP >= 4 present ➔ Stop Waxing / Swirl." else "📘 Guide (Demon Talisman - Slot $currentSlot): Swirled Wax.")
                    }
                }
                "bead_lizard" -> {
                    if (currentSlot == 1 && !causticSucceeded) {
                        Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Bead Lizard - 1st Wax): 1st Wax Caustic Wax.")
                    } else {
                        val hasTokenLink = ownedTokens.entries.any { (k, v) -> v && k.contains("Token Link", ignoreCase = true) }
                        if (hasTokenLink) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Bead Lizard - Slot $currentSlot): Has Token Link ➔ Hard Wax.")
                        } else {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Bead Lizard - Slot $currentSlot): No Token Link ➔ Swirled Wax.")
                        }
                    }
                }
                "pink_shades" -> {
                    if (currentSlot == 1 && !causticSucceeded) {
                        Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Pink Shades - 1st Wax): Caustic First Wax.")
                    } else {
                        val focus = ownedTokens["Focus"] == true || ownedStatValues.keys.any { it.contains("Focus", ignoreCase = true) }
                        val scp = ownedStatValues.getStatValue("Super Crit Power", "%Super Crit Power") ?: 0.0
                        val scc = ownedStatValues.getStatValue("Super Crit Chance", "%Super Crit Chance") ?: 0.0

                        val totalScore = scp + (5.0 * scc)
                        val debugThreshold = when (potential) {
                            in 0..3 -> when (currentSlot) { 2 -> 9.0; 3 -> 10.0; 4 -> 12.0; else -> 13.0 }
                            4 -> when (currentSlot) { 2 -> 7.0; 3 -> 9.0; 4 -> 10.0; else -> 12.0 }
                            else -> when (currentSlot) { 2 -> 6.0; 3 -> 8.0; 4 -> 10.0; else -> 11.0 }
                        }

                        if (totalScore >= debugThreshold) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Pink Shades - Slot $currentSlot): Debug Worthy threshold met (Score >= $debugThreshold) ➔ Hard Wax.")
                        } else if (scp > 0.0 && scc > 0.0) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Pink Shades - Slot $currentSlot): SCC + SCP present ➔ Hard Wax.")
                        } else if (scc > 0.0) {
                            if (currentSlot <= 3) {
                                if (scc <= 3.0) Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Pink Shades - Slot $currentSlot): SCC <= 3 Star ➔ Hard Wax.")
                                else Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Pink Shades - Slot $currentSlot): SCC >= 4 Star ➔ Swirl.")
                            } else {
                                if (scc <= 4.0) Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Pink Shades - Slot $currentSlot): SCC <= 4 Star ➔ Hard Wax.")
                                else Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Pink Shades - Slot $currentSlot): SCC == 5 Star ➔ Swirl.")
                            }
                        } else if (scp > 0.0) {
                            val scpLimit = if (currentSlot <= 3) 4.0 else 3.0
                            if (scp > scpLimit || (currentSlot >= 4 && scp == 3.0 && focus)) {
                                Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Pink Shades - Slot $currentSlot): SCP > $scpLimit (or 3 SCP + Focus) ➔ Hard Wax.")
                            } else {
                                Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Pink Shades - Slot $currentSlot): SCP <= $scpLimit ➔ Swirl.")
                            }
                        } else if (focus) {
                            if (currentSlot <= 3) {
                                Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Pink Shades - Slot $currentSlot): Focus only ➔ Swirl.")
                            } else {
                                if (potential >= 4) Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Pink Shades - Slot $currentSlot): Focus with 4-5 Star ➔ Swirl.")
                                else Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Pink Shades - Slot $currentSlot): Focus with <= 3 Star ➔ Hard Wax.")
                            }
                        } else {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Pink Shades - Slot $currentSlot): Swirled Wax.")
                        }
                    }
                }
                "camphor_lip_balm" -> {
                    if (currentSlot == 1 && !causticSucceeded) {
                        Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Camphor Lip Balm - 1st Wax): Caustic First Wax.")
                    } else {
                        val gbp = ownedStatValues.getStatValue("Gather Bee Pollen", "%Gather Bee Pollen") ?: 0.0
                        val bp = ownedStatValues.getStatValue("Bee Pollen", "%Bee Pollen") ?: 0.0
                        if (gbp < 5.0 || bp <= 15.0) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Camphor Lip Balm - Slot $currentSlot): GBP < 5 or BP <= 15 ➔ Hard Wax.")
                        } else {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Camphor Lip Balm - Slot $currentSlot): Otherwise ➔ Swirled Wax.")
                        }
                    }
                }
                "beesmas_top" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Beesmas Top - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val cp = ownedStatValues.getStatValue("Critical Power", "%Critical Power")
                        if (cp == null) {
                            return unverifiedResult("Beesmas Top: 'Critical Power' value is missing (null).")
                        }
                        val hardSuccesses = sortedWaxes.count { it.waxType == WaxType.HARD && it.succeeded }
                        if (cp >= 6.0) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Beesmas Top - Slot $currentSlot): Critical Power >= 6 ➔ Hard Wax.")
                        } else if (hardSuccesses >= 2 && cp <= 5.0) {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Beesmas Top - Slot $currentSlot): 2+ Hard Successes and Critical Power <= 5 ➔ Swirled Wax.")
                        } else {
                            if (currentSlot == 5) {
                                Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Beesmas Top - Slot 5): Discard / Swirled Wax.")
                            } else {
                                Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Beesmas Top - Slot $currentSlot): Otherwise ➔ Hard Wax.")
                            }
                        }
                    }
                }
                "beret" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Beret - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val bfc = ownedStatValues.getStatValue("Blue Field Capacity", "%Blue Field Capacity")
                        if (bfc == null) {
                            return unverifiedResult("⚠️ UNVERIFIED Status (Beret): 'Blue Field Capacity' value is missing (null). Please enter its value.")
                        }
                        val hardSuccesses = sortedWaxes.count { it.waxType == WaxType.HARD && it.succeeded }
                        if (bfc >= 1.0) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Beret - Slot $currentSlot): Blue Field Capacity >= 1 ➔ Hard Wax.")
                        } else if (hardSuccesses >= 2 && bfc == 0.0) {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Beret - Slot $currentSlot): 2+ Hard Successes with no BFC ➔ Swirled Wax.")
                        } else {
                            if (currentSlot == 5) {
                                Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Beret - Slot 5): Discard / Swirled Wax.")
                            } else {
                                Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Beret - Slot $currentSlot): Otherwise ➔ Hard Wax.")
                            }
                        }
                    }
                }
                "bubble_light" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Bubble Light - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val speed = ownedStatValues.getStatValue("Bee Movespeed", "%Bee Movespeed")
                        if (speed == null) {
                            return unverifiedResult("⚠️ UNVERIFIED Status (Bubble Light): 'Bee Movespeed' value is missing (null). Please enter its value.")
                        }
                        val hardSuccesses = sortedWaxes.count { it.waxType == WaxType.HARD && it.succeeded }
                        if (speed >= 1.0) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Bubble Light - Slot $currentSlot): Bee Movespeed >= 1 ➔ Hard Wax.")
                        } else if (hardSuccesses >= 2 && speed == 0.0) {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Bubble Light - Slot $currentSlot): 2+ Hard Successes with no Movespeed ➔ Swirled Wax.")
                        } else {
                            if (currentSlot == 5) {
                                Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Bubble Light - Slot 5): Discard / Swirled Wax.")
                            } else {
                                Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Bubble Light - Slot $currentSlot): Otherwise ➔ Hard Wax.")
                            }
                        }
                    }
                }
                "elf_cap" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Elf Cap - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val hah = ownedStatValues.getStatValue("Honey At Hive", "%Honey At Hive")
                        if (hah == null) {
                            return unverifiedResult("⚠️ UNVERIFIED Status (Elf Cap): 'Honey at Hive' value is missing (null). Please enter its value.")
                        }
                        val hardSuccesses = sortedWaxes.count { it.waxType == WaxType.HARD && it.succeeded }
                        val threshold = if (currentSlot == 4) 2.0 else 4.0
                        val swirlThreshold = if (currentSlot == 4) 1.0 else 2.0

                        if (hah >= threshold) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Elf Cap - Slot $currentSlot): Honey at Hive >= $threshold ➔ Hard Wax.")
                        } else if (hardSuccesses >= 2 && hah <= swirlThreshold) {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Elf Cap - Slot $currentSlot): 2+ Hard Successes with low HaH ➔ Swirled Wax.")
                        } else {
                            if (currentSlot == 5) {
                                Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Elf Cap - Slot 5): Discard / Swirled Wax.")
                            } else {
                                Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Elf Cap - Slot $currentSlot): Otherwise ➔ Hard Wax.")
                            }
                        }
                    }
                }
                "pinecone" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Pinecone - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val cap = ownedStatValues.getStatValue("Pine Tree Capacity", "Pine Tree Field Capacity", "Capacity", "%Capacity") ?: 0.0
                        val hardSuccesses = sortedWaxes.count { it.waxType == WaxType.HARD && it.succeeded }

                        if (cap >= 16.0) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Pinecone - Slot $currentSlot): Capacity >= 16 ➔ Hard Wax.")
                        } else if (hardSuccesses >= 2 && cap == 15.0) {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Pinecone - Slot $currentSlot): 2+ Hard Successes with 15 Capacity ➔ Swirled Wax.")
                        } else {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Pinecone - Slot $currentSlot): Otherwise ➔ Hard Wax.")
                        }
                    }
                }
                "paper_angel" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Paper Angel - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val bap = ownedStatValues.getStatValue("Bee Ability Pollen", "%Bee Ability Pollen")
                        if (bap == null) {
                            return unverifiedResult("⚠️ UNVERIFIED Status (Paper Angel): 'Bee Ability Pollen' value is missing (null). Please enter its value.")
                        }
                        val hardSuccesses = sortedWaxes.count { it.waxType == WaxType.HARD && it.succeeded }
                        if (bap >= 1.0) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Paper Angel - Slot $currentSlot): Bee Ability Pollen >= 1 ➔ Hard Wax.")
                        } else if (hardSuccesses >= 2 && bap == 0.0) {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Paper Angel - Slot $currentSlot): 2+ Hard Successes with no BAP ➔ Swirled Wax.")
                        } else {
                            if (currentSlot == 5) {
                                Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Paper Angel - Slot 5): Discard / Swirled Wax.")
                            } else {
                                Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Paper Angel - Slot $currentSlot): Otherwise ➔ Hard Wax.")
                            }
                        }
                    }
                }
                "snow_tiara" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Snow Tiara - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val bfc = ownedStatValues.getStatValue("Blue Field Capacity", "%Blue Field Capacity") ?: 0.0
                        if (potential > 3 && bfc < 4.5) {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Snow Tiara - Slot $currentSlot): Potential > 3 & BFC < 4.5 ➔ Swirled Wax.")
                        } else {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Snow Tiara - Slot $currentSlot): Otherwise ➔ Hard Wax.")
                        }
                    }
                }
                "single_mitten" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Single Mitten - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val rp = ownedStatValues.getStatValue("Red Pollen", "%Red Pollen") ?: 0.0
                        if (rp >= 4.0) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Single Mitten - Slot $currentSlot): Red Pollen >= 4 ➔ Hard Wax.")
                        } else {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Single Mitten - Slot $currentSlot): Red Pollen < 4 ➔ Swirled Wax.")
                        }
                    }
                }
                "peppermint_antennas" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Peppermint Antennas - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val bar = ownedStatValues.getStatValue("Bee Ability Rate", "%Bee Ability Rate", "Ability Rate", "%Ability Rate") ?: 0.0
                        val hardSuccesses = sortedWaxes.count { it.waxType == WaxType.HARD && it.succeeded }
                        if (bar >= 1.0) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Peppermint Antennas - Slot $currentSlot): Ability Rate present ➔ Hard Wax.")
                        } else if (hardSuccesses >= 2) {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Peppermint Antennas - Slot $currentSlot): 2+ Hard Successes without Ability Rate ➔ Swirled Wax.")
                        } else {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Peppermint Antennas - Slot $currentSlot): Otherwise ➔ Hard Wax.")
                        }
                    }
                }
                "snowglobe" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Snowglobe - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val bar = ownedStatValues.getStatValue("Bee Ability Rate", "%Bee Ability Rate", "Ability Rate", "%Ability Rate") ?: 0.0
                        val hardSuccesses = sortedWaxes.count { it.waxType == WaxType.HARD && it.succeeded }
                        if (hardSuccesses >= 2 && bar == 0.0) {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Snowglobe - Slot $currentSlot): 2+ Hard Successes with 0 Ability Rate ➔ Swirled Wax.")
                        } else {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Snowglobe - Slot $currentSlot): Otherwise ➔ Hard Wax.")
                        }
                    }
                }
                "toy_horn" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Toy Horn - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val bap = ownedStatValues.getStatValue("Bee Ability Pollen", "%Bee Ability Pollen") ?: 0.0
                        val hardSuccesses = sortedWaxes.count { it.waxType == WaxType.HARD && it.succeeded }
                        if (bap >= 1.0) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Toy Horn - Slot $currentSlot): Bee Ability Pollen >= 1 ➔ Hard Wax.")
                        } else if (hardSuccesses >= 2 && bap == 0.0) {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Toy Horn - Slot $currentSlot): 2+ Hard Successes with 0 BAP ➔ Swirled Wax.")
                        } else {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Toy Horn - Slot $currentSlot): Otherwise ➔ Hard Wax.")
                        }
                    }
                }
                "poinsettia" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Poinsettia - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val rp = ownedStatValues.getStatValue("Red Pollen", "%Red Pollen") ?: 0.0
                        val hardSuccesses = sortedWaxes.count { it.waxType == WaxType.HARD && it.succeeded }
                        if (rp >= 5.0) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Poinsettia - Slot $currentSlot): Red Pollen >= 5 ➔ Hard Wax.")
                        } else if (hardSuccesses >= 2 && rp <= 4.0) {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Poinsettia - Slot $currentSlot): 2+ Hard Successes with Red Pollen <= 4 ➔ Swirled Wax.")
                        } else {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Poinsettia - Slot $currentSlot): Otherwise ➔ Hard Wax.")
                        }
                    }
                }
                "rose_headband" -> {
                    val ca = ownedStatValues.getStatValue("Convert Amount", "%Convert Amount") ?: 0.0
                    val beeAttack = ownedStatValues.keys.any { it.contains("Bee Attack", ignoreCase = true) } || ownedTokens.keys.any { it.contains("Bee Attack", ignoreCase = true) }
                    if (currentSlot == 1) {
                        if (ca >= 55.0) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Rose Headband - 1st Wax): Convert Amount >= 55% ➔ Hard Wax.")
                        } else if (!causticSucceeded) {
                            Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Rose Headband - 1st Wax): Convert Amount < 55% ➔ Caustic Wax.")
                        } else {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Rose Headband - 1st Wax): Hard Wax.")
                        }
                    } else {
                        if (ca >= 55.0 || beeAttack) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Rose Headband - Slot $currentSlot): Convert Amount >= 55% or Bee Attack present ➔ Hard Wax.")
                        } else {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Rose Headband - Slot $currentSlot): Otherwise ➔ Swirled Wax.")
                        }
                    }
                }
                "reindeer_antlers" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Reindeer Antlers - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val hardSuccesses = sortedWaxes.count { it.waxType == WaxType.HARD && it.succeeded }
                        if (hardSuccesses >= 2 || potential >= 4) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Reindeer Antlers - Slot $currentSlot): Hard Wax for Capacity Hive bonus.")
                        } else {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Reindeer Antlers - Slot $currentSlot): Swirled Wax.")
                        }
                    }
                }
                "toy_drum" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Toy Drum - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val bap = ownedStatValues.getStatValue("Bee Ability Pollen", "%Bee Ability Pollen") ?: 0.0
                        val hardSuccesses = sortedWaxes.count { it.waxType == WaxType.HARD && it.succeeded }
                        if (bap >= 2.0) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Toy Drum - Slot $currentSlot): Bee Ability Pollen >= 2 ➔ Hard Wax.")
                        } else if (hardSuccesses >= 2 && bap < 2.0) {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Toy Drum - Slot $currentSlot): 2+ Hard Successes with BAP < 2 ➔ Swirled Wax.")
                        } else {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Toy Drum - Slot $currentSlot): Otherwise ➔ Hard Wax.")
                        }
                    }
                }
                "thumbtack" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Thumbtack - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val rba = ownedStatValues.getStatValue("Bee Ability Rate", "%Bee Ability Rate", "Ability Rate", "%Ability Rate") ?: 0.0
                        if (rba >= 3.0) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Thumbtack - Slot $currentSlot): RBA >= 3 ➔ Hard Wax.")
                        } else {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Thumbtack - Slot $currentSlot): RBA < 3 ➔ Swirled Wax.")
                        }
                    }
                }
                "icicles" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Icicles - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val respawn = ownedStatValues.getStatValue("Monster Respawn Time", "%Monster Respawn Time") ?: 0.0
                        val hardSuccesses = sortedWaxes.count { it.waxType == WaxType.HARD && it.succeeded }
                        if (respawn >= 1.0) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Icicles - Slot $currentSlot): Monster Respawn Time >= 1 ➔ Hard Wax.")
                        } else if (respawn == 0.0 && hardSuccesses >= 2) {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Icicles - Slot $currentSlot): 2+ Hard Successes with 0 Respawn Time ➔ Swirled Wax.")
                        } else {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Icicles - Slot $currentSlot): Otherwise ➔ Hard Wax.")
                        }
                    }
                }
                "paperclip" -> {
                    if (currentSlot == 1 && !causticSucceeded) {
                        Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Paperclip - 1st Wax): Caustic First Wax.")
                    } else {
                        val hasTokenLink = ownedTokens.entries.any { (k, v) -> v && k.contains("Token Link", ignoreCase = true) }
                        val bap = ownedStatValues.getStatValue("Bee Ability Pollen", "%Bee Ability Pollen") ?: 0.0
                        if (hasTokenLink || bap >= 1.5) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Paperclip - Slot $currentSlot): Token Link or BAP >= 1.5 present ➔ Hard Wax.")
                        } else {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Paperclip - Slot $currentSlot): Otherwise ➔ Swirled Wax.")
                        }
                    }
                }
                "lei" -> {
                    if (currentSlot == 1 && !causticSucceeded) {
                        Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Lei - 1st Wax): Caustic First Wax.")
                    } else {
                        val hasBoost = ownedTokens.entries.any { (k, v) -> v && (k.contains("Red Boost", ignoreCase = true) || k.contains("Blue Boost", ignoreCase = true)) } ||
                                ownedStatValues.keys.any { it.contains("Boost", ignoreCase = true) }
                        if (hasBoost) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Lei - Slot $currentSlot): Red/Blue Boost present ➔ Hard Wax.")
                        } else {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Lei - Slot $currentSlot): No Boost ➔ Swirled Wax.")
                        }
                    }
                }
                "sweatband" -> {
                    if (currentSlot <= 3) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Sweatband - Slot $currentSlot): Hard Wax initial mandatory sequence.")
                    } else {
                        val hardSuccesses = sortedWaxes.count { it.waxType == WaxType.HARD && it.succeeded }
                        if (hardSuccesses >= 2 || potential >= 4) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Sweatband - Slot $currentSlot): Hard Wax.")
                        } else {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Sweatband - Slot $currentSlot): Swirled Wax.")
                        }
                    }
                }
                "lump_of_coal" -> {
                    if (currentSlot == 1 && !causticSucceeded) {
                        Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Lump of Coal - 1st Wax): Caustic First Wax.")
                    } else {
                        val bombPollen = ownedStatValues.keys.any { it.contains("Bomb Pollen", ignoreCase = true) } || ownedTokens.keys.any { it.contains("Bomb", ignoreCase = true) }
                        if (bombPollen) {
                            Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Lump of Coal - Slot $currentSlot): Bomb Pollen present ➔ Hard Wax.")
                        } else {
                            Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Lump of Coal - Slot $currentSlot): Swirled Wax.")
                        }
                    }
                }
                "festive_wreath" -> {
                    if (potential >= 4) {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Festive Wreath): High potential ➔ 5 Hard Waxes recommended.")
                    } else if (currentSlot == 1 && !causticSucceeded) {
                        Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Festive Wreath - 1st Wax): Caustic Wax.")
                    } else {
                        Quad(WaxType.SWIRLED, 1.00, 0.0, "📘 Guide (Festive Wreath - Slot $currentSlot): Swirled Wax.")
                    }
                }
                "kazoo" -> {
                    if (currentSlot == 1 && !causticSucceeded) {
                        Quad(WaxType.CAUSTIC, 0.25, 0.75, "📘 Guide (Kazoo - 1st Wax): Caustic First Wax.")
                    } else {
                        Quad(WaxType.HARD, 0.60, 0.0, "📘 Guide (Kazoo - Slot $currentSlot): Hard Wax per guide table.")
                    }
                }
                else -> {
                    return unverifiedResult("⚠️ UNVERIFIED Status: '${beequip.name}' is not covered by official guide rules. Please use Base Mode for custom stat targeting.")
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
            explanation = explanation,
        )
    }

    private data class Quad(
        val wax: WaxType,
        val prob: Double,
        val risk: Double,
        val exp: String,
    )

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
            explanation = "❌ INVALID HISTORY: $message",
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
            explanation = message,
        )
    }

    private fun Map<String, Double?>.getStatValue(vararg names: String): Double? {
        for (name in names) {
            if (this.containsKey(name)) {
                return this[name]
            }
            val clean = name.removePrefix("%").trim()
            for (k in this.keys) {
                if (k.removePrefix("%").trim().equals(clean, ignoreCase = true)) {
                    return this[k]
                }
            }
        }
        return null
    }
}
