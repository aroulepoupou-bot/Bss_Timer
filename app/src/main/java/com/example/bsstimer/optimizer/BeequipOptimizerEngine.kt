package com.example.bsstimer.optimizer

import com.example.bsstimer.model.AppliedWaxSlot
import com.example.bsstimer.model.Beequip
import com.example.bsstimer.model.OptimizationResult
import com.example.bsstimer.model.OptimizationStatus
import com.example.bsstimer.model.UserStatGoal
import com.example.bsstimer.model.WaxType
import kotlin.math.max

object BeequipOptimizerEngine {

    private val excludedBeequips = setOf(
        "bottle_cap",
        "camo_bandana",
        "electric_candle",
        "pink_eraser",
        "thimble",
        "warm_scarf",
    )

    private val noGuideBeequips = setOf(
        "beesmas_tree_hat",
        "lump_of_coal",
    )

    fun optimize(
        beequip: Beequip,
        appliedWaxes: List<AppliedWaxSlot>,
        goals: List<UserStatGoal>,
        ownedStatValues: Map<String, Double?> = emptyMap(),
        ownedTokens: Map<String, Boolean> = emptyMap(),
        potential: Int = 0,
        useGuideRules: Boolean = false,
        strategyChoice: String? = null,
        thumbtackPreference: String? = null,
    ): OptimizationResult {
        if (useGuideRules && excludedBeequips.contains(beequip.id)) {
            return OptimizationResult(
                nextRecommendedWax = null,
                status = OptimizationStatus.EXCLUDED,
                successProbability = null,
                destructionRisk = null,
                totalSoftWax = 0,
                totalHardWax = 0,
                totalCausticWax = 0,
                totalSwirledWax = 0,
                explanation = "Guide Note: According to the official community guide, ${beequip.name} is generally not worth waxing and is excluded from guide recommendations.",
            )
        }

        if (useGuideRules && noGuideBeequips.contains(beequip.id)) {
            return unverifiedResult("UNVERIFIED: '${beequip.name}' is not covered by the official guide. Disable Official Guide Rules to target custom stats.")
        }

        val sortedWaxes = appliedWaxes.sortedBy { it.slotNumber }
        if (sortedWaxes.isNotEmpty() && sortedWaxes.first().slotNumber != 1) {
            return invalidHistoryResult("Wax history must start at slot 1.")
        }
        for (i in sortedWaxes.indices) {
            val slot = sortedWaxes[i]
            if (slot.slotNumber !in 1..5) {
                return invalidHistoryResult("Slot number ${slot.slotNumber} is out of bounds (1-5).")
            }
            if (i > 0 && slot.slotNumber != sortedWaxes[i - 1].slotNumber + 1) {
                return invalidHistoryResult("Gap detected in wax history before slot ${slot.slotNumber}.")
            }
        }
        if (sortedWaxes.map { it.slotNumber }.toSet().size != sortedWaxes.size) {
            return invalidHistoryResult("Duplicate slot numbers detected in wax history.")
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
                explanation = "DESTROYED: A Caustic Wax failed on this beequip. It is permanently destroyed and cannot receive further waxes.",
            )
        }

        val causticSucceeded = sortedWaxes.any { it.waxType == WaxType.CAUSTIC && it.succeeded }
        val waxesUsedCount = sortedWaxes.size
        if (waxesUsedCount >= 5) {
            val md = ownedStatValues.getStatValue("bee_stat", "Mark Duration") ?: 0.0
            val ar = ownedStatValues.getStatValue("bee_stat", "Ability Rate") ?: 0.0
            val hah = ownedStatValues.getStatValue("hive_bonus", "Honey At Hive") ?: 0.0
            val ticketChance = ownedStatValues.getStatValue("hive_bonus", "Ticket Chance") ?: ownedStatValues.getStatValue("bee_stat", "Ticket Chance") ?: 0.0
            val isFestiveTurp = useGuideRules && beequip.id == "festive_wreath" && md >= 8.0 && ar >= 1.0 && potential >= 4 && md <= 8.0 && hah <= 0.0 && ticketChance <= 0.0
            val isReindeerTurp = useGuideRules && beequip.id == "reindeer_antlers" && strategyChoice == "capacity" && potential >= 5
            val isCandyTurp = useGuideRules && beequip.id == "candy_ring" && potential >= 5
            val isPineconeTurp = useGuideRules && beequip.id == "pinecone" && potential >= 5
            val isToyTurp = useGuideRules && beequip.id == "toy_drum" && potential >= 5

            if (isFestiveTurp || isReindeerTurp || isCandyTurp || isPineconeTurp || isToyTurp) {
                return OptimizationResult(
                    nextRecommendedWax = null,
                    status = OptimizationStatus.VERIFIED,
                    successProbability = null,
                    destructionRisk = null,
                    totalSoftWax = sortedWaxes.count { it.waxType == WaxType.SOFT },
                    totalHardWax = sortedWaxes.count { it.waxType == WaxType.HARD },
                    totalCausticWax = sortedWaxes.count { it.waxType == WaxType.CAUSTIC },
                    totalSwirledWax = sortedWaxes.count { it.waxType == WaxType.SWIRLED },
                    explanation = "Guide (${beequip.name}): 5 Hard Waxes completed and stats not met -> Turpentine it and try again.",
                    proposeTurpentine = true
                )
            }

            return OptimizationResult(
                nextRecommendedWax = null,
                status = OptimizationStatus.MAX_SLOTS_REACHED,
                successProbability = null,
                destructionRisk = null,
                totalSoftWax = sortedWaxes.count { it.waxType == WaxType.SOFT },
                totalHardWax = sortedWaxes.count { it.waxType == WaxType.HARD },
                totalCausticWax = sortedWaxes.count { it.waxType == WaxType.CAUSTIC },
                totalSwirledWax = sortedWaxes.count { it.waxType == WaxType.SWIRLED },
                explanation = "Max wax limit reached (5/5 slots used). No more waxes can be applied.",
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
                explanation = "Select at least one target stat goal (P1, P2, or P3).",
            )
        }

        val orderedGoals = goals.sortedBy { it.priority }
        val activeGoal = orderedGoals.firstOrNull { goal ->
            val target = goal.targetValue
            val owned = ownedStatValues.getStatValue(goal.statKind, goal.statName)
            target == null || owned == null || owned < target
        }

        if (!useGuideRules) {
            if (activeGoal == null) {
                val summary = orderedGoals.joinToString(", ") { g ->
                    val owned = ownedStatValues.getStatValue(g.statKind, g.statName)
                    "${g.statName}: ${owned ?: "-"} / ${g.targetValue}"
                }
                return OptimizationResult(
                    nextRecommendedWax = null,
                    status = OptimizationStatus.VERIFIED,
                    successProbability = 1.0,
                    destructionRisk = 0.0,
                    totalSoftWax = sortedWaxes.count { it.waxType == WaxType.SOFT },
                    totalHardWax = sortedWaxes.count { it.waxType == WaxType.HARD },
                    totalCausticWax = sortedWaxes.count { it.waxType == WaxType.CAUSTIC },
                    totalSwirledWax = sortedWaxes.count { it.waxType == WaxType.SWIRLED },
                    explanation = "BASE MODE: All target stat values are already reached ($summary). Stop waxing to preserve this roll.",
                )
            }

            val targetStatInfo = beequip.stats.find {
                it.statName.equals(activeGoal.statName, ignoreCase = true) &&
                    (activeGoal.statKind == null || it.kind == activeGoal.statKind)
            } ?: beequip.stats.find { it.statName.equals(activeGoal.statName, ignoreCase = true) }

            val needsCaustic = activeGoal.causticNeeded && !causticSucceeded
            val statName = activeGoal.statName
            val ownedVal = ownedStatValues.getStatValue(activeGoal.statKind, statName)
            val targetVal = activeGoal.targetValue
            val targetInfoSuffix = if (targetVal != null) {
                " (Current: ${ownedVal ?: 0.0} -> Target: $targetVal)"
            } else {
                ""
            }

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
                    explanation = "BASE MODE (Slot $currentSlot/5): Caustic Wax required for $statName$targetInfoSuffix (25% success, 75% destruction risk).",
                )
            } else if (targetStatInfo?.causticNeeded == false) {
                val remainingDelta = if (targetVal != null && ownedVal != null) targetVal - ownedVal else null
                val smallUpgradeStep = targetStatInfo.upgradeValue1.toDoubleOrNull() ?: 1.0
                if (remainingDelta != null && remainingDelta > 0.0 && remainingDelta <= smallUpgradeStep) {
                    OptimizationResult(
                        nextRecommendedWax = WaxType.SOFT,
                        status = OptimizationStatus.VERIFIED,
                        successProbability = 1.00,
                        destructionRisk = 0.0,
                        totalSoftWax = 1,
                        totalHardWax = 0,
                        totalCausticWax = 0,
                        totalSwirledWax = 0,
                        explanation = "BASE MODE (Slot $currentSlot/5): Soft Wax (+1 level, 100% safe) is enough to reach $statName$targetInfoSuffix.",
                    )
                } else {
                    OptimizationResult(
                        nextRecommendedWax = WaxType.HARD,
                        status = OptimizationStatus.VERIFIED,
                        successProbability = 0.60,
                        destructionRisk = 0.0,
                        totalSoftWax = 0,
                        totalHardWax = 1,
                        totalCausticWax = 0,
                        totalSwirledWax = 0,
                        explanation = "BASE MODE (Slot $currentSlot/5): Hard Wax (+2 levels, 60% success) to upgrade $statName$targetInfoSuffix.",
                    )
                }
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
                    explanation = "BASE MODE (Slot $currentSlot/5): Swirled Wax (100% success) to reroll for $statName$targetInfoSuffix.",
                )
            }
        }

        val hardSuccesses = sortedWaxes.count { it.waxType == WaxType.HARD && it.succeeded }

        val step: GuideStep = when (beequip.id) {
            "autumn_sunhat" -> {
                val wp = ownedStatValues.getStatValue("hive_bonus", "White Pollen")
                val wfc = ownedStatValues.getStatValue("hive_bonus", "White Field Capacity")
                if (currentSlot == 1 && !causticSucceeded) {
                    caustic("Guide (Autumn Sunhat - Slot 1): 1st Wax Caustic Wax mandatory.")
                } else {
                    if (wp == null && wfc == null) {
                        return unverifiedResult("UNVERIFIED (Autumn Sunhat): 'White Pollen' or 'White Field Capacity' value is missing. Enter value (0 if none).")
                    }
                    val currentWp = wp ?: 0.0
                    val currentWfc = wfc ?: 0.0
                    when (currentSlot) {
                        2 -> if (currentWp >= 4.0 || currentWfc >= 14.0) {
                            hard("Guide (Autumn Sunhat - Slot 2): White Pollen >= 4 or White Field Capacity >= 14 -> Hard Wax.")
                        } else {
                            swirl("Guide (Autumn Sunhat - Slot 2): Below 4 WP and 14 WFC -> Swirl.")
                        }
                        3 -> if (currentWp >= 5.0 || currentWfc >= 14.0) {
                            hard("Guide (Autumn Sunhat - Slot 3): White Pollen >= 5 or White Field Capacity >= 14 -> Hard Wax.")
                        } else {
                            swirl("Guide (Autumn Sunhat - Slot 3): Below 5 WP and 14 WFC -> Swirl.")
                        }
                        else -> {
                            val startedHardOnly = sortedWaxes.isNotEmpty() && sortedWaxes.all { it.waxType == WaxType.HARD }
                            if (currentWp >= 4.0 || currentWfc >= 10.0 || startedHardOnly) {
                                hard("Guide (Autumn Sunhat - Slot $currentSlot): Continue Hard Waxing (5 Hard Waxes / post-threshold route).")
                            } else {
                                swirl("Guide (Autumn Sunhat - Slot $currentSlot): Below 4 WP and 10 WFC -> Swirl until 4+ WP or 10+ WFC.")
                            }
                        }
                    }
                }
            }

            "bandage" -> {
                if (!causticSucceeded) {
                    caustic("Guide (Bandage - Slot $currentSlot): Caustic Wax mandatory.")
                } else {
                    val beeAttackHive = ownedStatValues.getStatValue("hive_bonus", "Bee Attack")
                    if (beeAttackHive == null) {
                        return unverifiedResult("UNVERIFIED (Bandage): 'Bee Attack' hive bonus value is missing. Enter value (0 if none).")
                    }
                    if (beeAttackHive > 0.0) {
                        stop("Guide (Bandage - Slot $currentSlot): Bee Attack Hive Bonus landed -> Stop Waxing (or optionally Caustic for +1 Bee Attack).")
                    } else {
                        swirl("Guide (Bandage - Slot $currentSlot): No Bee Attack Hive Bonus -> Swirl.")
                    }
                }
            }

            "bang_snap" -> {
                if (!causticSucceeded) {
                    caustic("Guide (Bang Snap - Slot $currentSlot): Caustic Wax mandatory.")
                } else {
                    val hasBombPlus = hasToken(ownedTokens, ownedStatValues, "Bomb+")
                    if (hasBombPlus) {
                        soft("Guide (Bang Snap - Slot $currentSlot): Bomb+ token present -> Soft Wax until matching Bomb and Bomb+.")
                    } else {
                        swirl("Guide (Bang Snap - Slot $currentSlot): No Bomb+ token -> Swirl until Buzz, Blue, or Red Bomb+.")
                    }
                }
            }

            "bead_lizard" -> {
                if (!causticSucceeded) {
                    caustic("Guide (Bead Lizard - Slot $currentSlot): Caustic Wax mandatory.")
                } else {
                    val hasTokenLink = hasToken(ownedTokens, ownedStatValues, "Token Link")
                    if (hasTokenLink) {
                        hard("Guide (Bead Lizard - Slot $currentSlot): Token Link present -> Hard Wax.")
                    } else {
                        swirl("Guide (Bead Lizard - Slot $currentSlot): No Token Link -> Swirl until Token Link.")
                    }
                }
            }

            "beesmas_top" -> {
                val cp = ownedStatValues.getStatValue("hive_bonus", "Critical Power")
                when {
                    currentSlot <= 3 -> hard("Guide (Beesmas Top - Slot $currentSlot/5): Mandatory Hard Wax (slots 1-3).")
                    currentSlot == 4 -> {
                        if (cp == null) return unverifiedResult("UNVERIFIED (Beesmas Top): 'Critical Power' value is missing. Enter value (0 if none).")
                        when {
                            cp >= 6.0 -> hard("Guide (Beesmas Top - Slot 4): Critical Power >= 6 -> Hard Wax.")
                            hardSuccesses >= 2 -> swirl("Guide (Beesmas Top - Slot 4): 2-3 Hard Wax successes with <= 5 Critical Power -> Swirl.")
                            else -> hard("Guide (Beesmas Top - Slot 4): Otherwise -> Hard Wax.")
                        }
                    }
                    else -> {
                        if (cp == null) return unverifiedResult("UNVERIFIED (Beesmas Top): 'Critical Power' value is missing. Enter value (0 if none).")
                        when {
                            cp >= 6.0 -> hard("Guide (Beesmas Top - Slot 5): Critical Power >= 6 -> Hard Wax.")
                            hardSuccesses >= 2 -> swirl("Guide (Beesmas Top - Slot 5): 2-3 Hard Wax successes with <= 5 Critical Power -> Swirl.")
                            else -> stop("Guide (Beesmas Top - Slot 5): Otherwise -> Discard (do not spend 5th wax).")
                        }
                    }
                }
            }

            "beret" -> {
                val bfc = ownedStatValues.getStatValue("hive_bonus", "Blue Field Capacity", "Blue Capacity")
                val hasBlueBoost = hasToken(ownedTokens, ownedStatValues, "Blue Boost")
                if (causticSucceeded && (bfc ?: 0.0) < 1.0 && currentSlot >= 2) {
                    if (hasBlueBoost) {
                        hard("Guide (Beret - Caustic Route Slot $currentSlot): Blue Boost present -> Hard Wax.")
                    } else {
                        swirl("Guide (Beret - Caustic Route Slot $currentSlot): No BFC and no Blue Boost -> Swirl until Blue Boost or Capacity/BFC.")
                    }
                } else {
                    when {
                        currentSlot <= 3 -> hard("Guide (Beret - Slot $currentSlot/5): Mandatory Hard Wax (slots 1-3).")
                        currentSlot == 4 -> {
                            if (bfc == null) return unverifiedResult("UNVERIFIED (Beret): 'Blue Capacity' value is missing. Enter value (0 if none).")
                            when {
                                bfc >= 1.0 -> hard("Guide (Beret - Slot 4): Blue Capacity >= 1 -> Hard Wax.")
                                hardSuccesses >= 2 -> swirl("Guide (Beret - Slot 4): 2+ Hard Wax successes with 0 Blue Capacity -> Swirl.")
                                else -> hard("Guide (Beret - Slot 4): Otherwise -> Hard Wax.")
                            }
                        }
                        else -> {
                            if (bfc == null) return unverifiedResult("UNVERIFIED (Beret): 'Blue Capacity' value is missing. Enter value (0 if none).")
                            when {
                                bfc >= 1.0 -> hard("Guide (Beret - Slot 5): Blue Capacity >= 1 -> Hard Wax.")
                                hardSuccesses >= 2 -> swirl("Guide (Beret - Slot 5): 2+ Hard Wax successes with 0 Blue Capacity -> Swirl.")
                                else -> stop("Guide (Beret - Slot 5): Otherwise -> Discard (do not spend 5th wax).")
                            }
                        }
                    }
                }
            }

            "bubble_light" -> {
                val speed = ownedStatValues.getStatValue("hive_bonus", "Bee Movespeed")
                when {
                    currentSlot <= 3 -> hard("Guide (Bubble Light - Slot $currentSlot/5): Mandatory Hard Wax (slots 1-3).")
                    currentSlot == 4 -> {
                        if (speed == null) return unverifiedResult("UNVERIFIED (Bubble Light): 'Bee Movespeed' value is missing. Enter value (0 if none).")
                        when {
                            speed >= 1.0 -> hard("Guide (Bubble Light - Slot 4): Bee Movespeed >= 1 -> Hard Wax.")
                            hardSuccesses >= 2 -> swirl("Guide (Bubble Light - Slot 4): 2-3 Hard Wax successes with 0 Bee Movespeed -> Swirl.")
                            else -> hard("Guide (Bubble Light - Slot 4): Otherwise -> Hard Wax.")
                        }
                    }
                    else -> {
                        if (speed == null) return unverifiedResult("UNVERIFIED (Bubble Light): 'Bee Movespeed' value is missing. Enter value (0 if none).")
                        when {
                            speed >= 1.0 -> hard("Guide (Bubble Light - Slot 5): Bee Movespeed >= 1 -> Hard Wax.")
                            hardSuccesses >= 2 -> swirl("Guide (Bubble Light - Slot 5): 2-3 Hard Wax successes with 0 Bee Movespeed -> Swirl.")
                            else -> stop("Guide (Bubble Light - Slot 5): Otherwise -> Discard (do not spend 5th wax).")
                        }
                    }
                }
            }

            "camphor_lip_balm" -> {
                if (!causticSucceeded) {
                    caustic("Guide (Camphor Lip Balm - Slot $currentSlot): Caustic Wax mandatory.")
                } else {
                    val gbp = ownedStatValues.getStatValue("hive_bonus", "Gold Bubble Pollen")
                    val bp = ownedStatValues.getStatValue("hive_bonus", "Bubble Pollen")
                    if (gbp == null && bp == null) {
                        return unverifiedResult("UNVERIFIED (Camphor Lip Balm): 'Gold Bubble Pollen' / 'Bubble Pollen' value is missing. Enter value (0 if none).")
                    }
                    val currentGbp = gbp ?: 0.0
                    val currentBp = bp ?: 0.0
                    val effectiveBp = currentGbp + currentBp
                    when {
                        currentGbp < 5.0 -> hard("Guide (Camphor Lip Balm - Slot $currentSlot): Gold Bubble Pollen < 5 -> Hard Wax.")
                        currentGbp == 5.0 && potential <= 4 && effectiveBp <= 15.0 ->
                            hard("Guide (Camphor Lip Balm - Slot $currentSlot): 5 GBP, <= 4 Pot, and <= 15 effective BP -> Hard Wax.")
                        else ->
                            hard(
                                exp = "Guide (Camphor Lip Balm - Slot $currentSlot): High GBP + BP -> Hard Wax / Debug Wax.",
                                debug = true,
                                debugInfo = "Debug Worthy: High Gold Bubble Pollen + Bubble Pollen combination reaches Debug Worthy threshold."
                            )
                    }
                }
            }

            "candy_ring" -> {
                val honeyAtHive = ownedStatValues.getStatValue("hive_bonus", "Honey At Hive")
                val honeyPerGoo = ownedStatValues.getStatValue("hive_bonus", "Honey Per Goo")
                val honeyFromTokens = ownedStatValues.getStatValue("hive_bonus", "Honey From Tokens") ?: 0.0
                val slot1Failed = sortedWaxes.firstOrNull()?.let { !it.succeeded } == true

                when (currentSlot) {
                    1 -> {
                        if (honeyAtHive == null) {
                            return unverifiedResult("UNVERIFIED (Candy Ring): 'Honey At Hive' value is missing. Enter its value (0 if none) to evaluate slot 1.")
                        }
                        if (honeyAtHive <= 3.0) {
                            caustic("Guide (Candy Ring - Slot 1): Honey at Hive <= 3 -> Caustic Wax.")
                        } else {
                            hard("Guide (Candy Ring - Slot 1): Honey at Hive >= 4 -> Hard Wax.")
                        }
                    }
                    2 -> {
                        if (honeyAtHive == null) {
                            return unverifiedResult("UNVERIFIED (Candy Ring): 'Honey At Hive' value is missing for slot 2.")
                        }
                        val hpg = honeyPerGoo ?: 0.0
                        when {
                            hpg > 3.0 || honeyAtHive > 5.0 || honeyFromTokens > 0.0 ->
                                hard("Guide (Candy Ring - Slot 2): Honey Per Goo > 3, HaH > 5, or Honey From Tokens present -> Hard Wax.")
                            slot1Failed || potential <= 3 ->
                                caustic("Guide (Candy Ring - Slot 2): Slot 1 failed or <= 3 Potential -> Caustic Wax.")
                            else ->
                                swirl("Guide (Candy Ring - Slot 2): Otherwise -> Swirl.")
                        }
                    }
                    3, 4 -> {
                        val hpg = honeyPerGoo ?: 0.0
                        val hah = honeyAtHive ?: 0.0
                        if (hpg > 3.0 || hah > 5.0 || honeyFromTokens > 0.0) {
                            hard("Guide (Candy Ring - Slot $currentSlot): Honey Per Goo > 3, Honey at Hive > 5, or Honey From Tokens present -> Hard Wax.")
                        } else {
                            swirl("Guide (Candy Ring - Slot $currentSlot): Otherwise -> Swirl.")
                        }
                    }
                    else -> {
                        val hpg = honeyPerGoo ?: 0.0
                        val hah = honeyAtHive ?: 0.0
                        if (hpg > 3.0 || hah > 5.0 || honeyFromTokens > 0.0) {
                            hard("Guide (Candy Ring - Slot 5): Honey Per Goo > 3, Honey at Hive > 5, or Honey From Tokens present -> Hard Wax.")
                        } else if (potential >= 5 && hah >= 5.0) {
                            stop("Guide (Candy Ring - Slot 5): 5 Potential with 5 HaH base -> Keep for Turpentine.")
                        } else {
                            stop("Guide (Candy Ring - Slot 5): Otherwise -> Discard.")
                        }
                    }
                }
            }

            "charm_bracelet" -> {
                if (!causticSucceeded) {
                    caustic("Guide (Charm Bracelet - Slot $currentSlot): Caustic Wax mandatory.")
                } else {
                    val hasMelody = hasToken(ownedTokens, ownedStatValues, "Melody")
                    if (hasMelody) {
                        stop("Guide (Charm Bracelet - Slot $currentSlot): Melody Ability landed -> Stop Waxing (or Hard Wax only for starter field pollen).")
                    } else {
                        swirl("Guide (Charm Bracelet - Slot $currentSlot): No Melody Ability -> Swirl.")
                    }
                }
            }

            "demon_talisman" -> {
                if (!causticSucceeded) {
                    caustic("Guide (Demon Talisman - Slot $currentSlot): Caustic Wax mandatory.")
                } else {
                    val hasInferno = hasToken(ownedTokens, ownedStatValues, "Inferno")
                    val scp = ownedStatValues.getStatValue("hive_bonus", "Super-Crit Power", "Super Crit Power") ?: 0.0
                    if (hasInferno || scp >= 4.0) {
                        stop("Guide (Demon Talisman - Slot $currentSlot): Inferno Ability or 4+ Super-Crit Power landed -> Stop Waxing.")
                    } else {
                        swirl("Guide (Demon Talisman - Slot $currentSlot): Neither Inferno nor 4+ SCP -> Swirl.")
                    }
                }
            }

            "elf_cap" -> {
                val hah = ownedStatValues.getStatValue("hive_bonus", "Honey At Hive")
                when {
                    currentSlot <= 3 -> hard("Guide (Elf Cap - Slot $currentSlot/5): Mandatory Hard Wax (slots 1-3).")
                    currentSlot == 4 -> {
                        if (hah == null) return unverifiedResult("UNVERIFIED (Elf Cap): 'Honey At Hive' value is missing. Enter value (0 if none).")
                        when {
                            hah >= 2.0 -> hard("Guide (Elf Cap - Slot 4): 2+ Honey at Hive -> Hard Wax.")
                            hardSuccesses >= 2 -> swirl("Guide (Elf Cap - Slot 4): 2-3 Hard Wax successes with <= 1 HaH -> Swirl.")
                            else -> hard("Guide (Elf Cap - Slot 4): Otherwise -> Hard Wax.")
                        }
                    }
                    else -> {
                        if (hah == null) return unverifiedResult("UNVERIFIED (Elf Cap): 'Honey At Hive' value is missing. Enter value (0 if none).")
                        when {
                            hah >= 4.0 -> hard("Guide (Elf Cap - Slot 5): 4+ Honey at Hive -> Hard Wax.")
                            hah >= 2.0 -> hard("Guide (Elf Cap - Slot 5): 2-3 Honey at Hive -> Hard Wax.")
                            hardSuccesses >= 2 -> swirl("Guide (Elf Cap - Slot 5): 2+ Hard Wax successes with <= 1 HaH -> Swirl.")
                            else -> stop("Guide (Elf Cap - Slot 5): Otherwise -> Discard.")
                        }
                    }
                }
            }

            "festive_wreath" -> {
                val md = ownedStatValues.getStatValue("bee_stat", "Mark Duration")
                val ar = ownedStatValues.getStatValue("bee_stat", "Ability Rate")
                val hah = ownedStatValues.getStatValue("hive_bonus", "Honey At Hive")
                when {
                    md != null && ar != null && md >= 8.0 && ar >= 1.0 && potential >= 4 ->
                        hard("Guide (Festive Wreath - Slot $currentSlot): 8+ Mark Duration, 1+ Ability Rate, 4+ Pot -> Hard Wax (do not Swirl).")
                    !causticSucceeded ->
                        caustic("Guide (Festive Wreath - Slot $currentSlot): Caustic Wax mandatory.")
                    hah == null ->
                        return unverifiedResult("UNVERIFIED (Festive Wreath): 'Honey At Hive' value is missing. Enter value (0 if none).")
                    hah <= 0.0 ->
                        swirl("Guide (Festive Wreath - Slot $currentSlot): No Honey at Hive -> Swirl until HaH.")
                    hah < 3.0 && potential < 5 ->
                        caustic("Guide (Festive Wreath - Slot $currentSlot): 1-2 HaH and < 5 Potential -> Caustic Wax.")
                    else ->
                        hard(
                            exp = "Guide (Festive Wreath - Slot $currentSlot): 3+ HaH or (1-2 HaH at 5 Pot) -> Hard Wax / Debug Wax.",
                            debug = true,
                            debugInfo = "Debug Worthy: 3+ Honey At Hive or 1-2 HaH at 5 Potential reaches Debug Worthy threshold."
                        )
                }
            }

            "icicles" -> {
                val respawn = ownedStatValues.getStatValue("hive_bonus", "Monster Resp. Time", "Monster Respawn Time")
                when {
                    currentSlot <= 3 -> hard("Guide (Icicles - Slot $currentSlot/5): Mandatory Hard Wax (slots 1-3).")
                    else -> {
                        if (respawn == null) return unverifiedResult("UNVERIFIED (Icicles): 'Monster Respawn Time' value is missing. Enter value (0 if none).")
                        val isDebug = respawn >= 3.0
                        val dInfo = if (isDebug) "Debug Worthy: 3+ Monster Respawn Time reaches Debug Worthy threshold." else null
                        when {
                            respawn >= 1.0 -> hard(
                                exp = "Guide (Icicles - Slot $currentSlot): 1+ Monster Respawn Time -> Hard Wax.",
                                debug = isDebug,
                                debugInfo = dInfo
                            )
                            hardSuccesses >= 2 -> swirl("Guide (Icicles - Slot $currentSlot): 0 Monster Respawn Time and 2+ Hard Wax successes -> Swirl.")
                            else -> hard("Guide (Icicles - Slot $currentSlot): Otherwise -> Hard Wax.")
                        }
                    }
                }
            }

            "kazoo" -> {
                if (!causticSucceeded) {
                    caustic("Guide (Kazoo - Slot $currentSlot): Caustic Wax mandatory.")
                } else {
                    val cp = ownedStatValues.getStatValue("hive_bonus", "Critical Power")
                    val scp = ownedStatValues.getStatValue("hive_bonus", "Super-Crit Power", "Super Crit Power")
                    if (cp == null && scp == null) {
                        return unverifiedResult("UNVERIFIED (Kazoo): 'Critical Power' / 'Super-Crit Power' value is missing. Enter value (0 if none).")
                    }
                    val effectiveCp = (cp ?: 0.0) + (1.8 * (scp ?: 0.0))

                    val debugThreshold = when (potential) {
                        in 0..3 -> when (currentSlot) { 2 -> null; 3 -> 7.5; 4 -> 8.0; else -> 8.5 }
                        4 -> when (currentSlot) { 2 -> null; 3 -> 7.0; 4 -> 7.5; else -> 8.0 }
                        else -> when (currentSlot) { 2 -> 6.0; 3 -> 6.5; 4 -> 7.0; else -> 7.5 }
                    }
                    val isDebug = debugThreshold != null && effectiveCp >= debugThreshold
                    val dInfo = if (isDebug) "Debug Worthy: Effective Critical Power reaches $debugThreshold+ threshold for $potential★ Potential at slot $currentSlot." else null

                    when (currentSlot) {
                        2 -> when {
                            effectiveCp >= 2.1 -> hard("Guide (Kazoo - Slot 2): 2.1+ effective Critical Power -> Hard Wax.", debug = isDebug, debugInfo = dInfo)
                            potential >= 5 -> swirl("Guide (Kazoo - Slot 2): <= 2 effective CP at 5 Potential -> Swirl.", debug = isDebug, debugInfo = dInfo)
                            else -> caustic("Guide (Kazoo - Slot 2): <= 2 effective CP (< 5 Potential) -> Caustic Wax.", debug = isDebug, debugInfo = dInfo)
                        }
                        3 -> when {
                            effectiveCp >= 3.0 -> hard("Guide (Kazoo - Slot 3): 3+ effective Critical Power -> Hard Wax.", debug = isDebug, debugInfo = dInfo)
                            potential >= 4 -> swirl("Guide (Kazoo - Slot 3): <= 3 effective CP at 4+ Potential -> Swirl.", debug = isDebug, debugInfo = dInfo)
                            else -> caustic("Guide (Kazoo - Slot 3): <= 3 effective CP (< 4 Potential) -> Caustic Wax.", debug = isDebug, debugInfo = dInfo)
                        }
                        else -> when {
                            effectiveCp >= 3.6 -> hard("Guide (Kazoo - Slot $currentSlot): 3.6+ effective Critical Power -> Hard Wax.", debug = isDebug, debugInfo = dInfo)
                            potential >= 4 -> swirl("Guide (Kazoo - Slot $currentSlot): <= 3.5 effective CP at 4+ Potential -> Swirl.", debug = isDebug, debugInfo = dInfo)
                            else -> caustic("Guide (Kazoo - Slot $currentSlot): <= 3.5 effective CP (< 4 Potential) -> Caustic Wax.", debug = isDebug, debugInfo = dInfo)
                        }
                    }
                }
            }

            "lei" -> {
                if (!causticSucceeded) {
                    caustic("Guide (Lei - Slot $currentSlot): Caustic Wax mandatory.")
                } else {
                    val hasBoost = hasToken(ownedTokens, ownedStatValues, "Boost", "Red Boost", "Blue Boost")
                    if (hasBoost) {
                        stop("Guide (Lei - Slot $currentSlot): Red or Blue Boost landed -> Stop Waxing.")
                    } else {
                        swirl("Guide (Lei - Slot $currentSlot): No Red/Blue Boost -> Swirl.")
                    }
                }
            }

            "paper_angel" -> {
                val bap = ownedStatValues.getStatValue("hive_bonus", "Bee Ability Pollen") ?: 0.0
                val tl = ownedStatValues.getStatValue("hive_bonus", "Token Lifespan", "Ability Token Lifespan") ?: 0.0
                val effectiveBap = bap + if (tl >= 4.0) 0.5 * tl else 0.0
                when {
                    currentSlot <= 3 -> hard("Guide (Paper Angel - Slot $currentSlot/5): Mandatory Hard Wax (slots 1-3).")
                    currentSlot == 4 -> when {
                        effectiveBap >= 1.0 -> hard("Guide (Paper Angel - Slot 4): 1+ effective Bee Ability Pollen -> Hard Wax.")
                        hardSuccesses >= 2 -> swirl("Guide (Paper Angel - Slot 4): 2-3 Hard Wax successes with 0 BAP -> Swirl.")
                        else -> hard("Guide (Paper Angel - Slot 4): Otherwise -> Hard Wax.")
                    }
                    else -> when {
                        effectiveBap >= 1.0 -> hard("Guide (Paper Angel - Slot 5): 1+ effective Bee Ability Pollen -> Hard Wax.")
                        hardSuccesses >= 2 -> swirl("Guide (Paper Angel - Slot 5): 2-3 Hard Wax successes with 0 BAP -> Swirl.")
                        else -> stop("Guide (Paper Angel - Slot 5): Otherwise -> Discard.")
                    }
                }
            }

            "paperclip" -> {
                if (!causticSucceeded) {
                    caustic("Guide (Paperclip - Slot $currentSlot): Caustic Wax mandatory.")
                } else {
                    val hasTokenLink = hasToken(ownedTokens, ownedStatValues, "Token Link")
                    val bap = ownedStatValues.getStatValue("hive_bonus", "Bee Ability Pollen") ?: 0.0
                    val tl = ownedStatValues.getStatValue("hive_bonus", "Token Lifespan", "Ability Token Lifespan") ?: 0.0
                    val effectiveBap = bap + (0.5 * tl)
                    if (hasTokenLink || effectiveBap >= 1.5) {
                        hard("Guide (Paperclip - Slot $currentSlot): Token Link or 1.5+ effective BAP -> Hard Wax.")
                    } else {
                        swirl("Guide (Paperclip - Slot $currentSlot): No Token Link and < 1.5 effective BAP -> Swirl.")
                    }
                }
            }

            "peppermint_antennas" -> {
                val hiveAr = ownedStatValues.getStatValue("hive_bonus", "Ability Rate", "Bee Ability Rate") ?: 0.0
                val greenAr = ownedStatValues.getStatValue("bee_stat", "Ability rate", "Ability Rate") ?: 0.0
                val meetsGoal = hiveAr >= 1.0 || greenAr >= 3.0
                when {
                    currentSlot <= 3 -> hard("Guide (Peppermint Antennas - Slot $currentSlot/5): Mandatory Hard Wax (slots 1-3).")
                    currentSlot == 4 -> when {
                        meetsGoal -> hard("Guide (Peppermint Antennas - Slot 4): 1+ Ability Rate Hive Bonus or 3+ green Ability Rate -> Hard Wax.")
                        hardSuccesses >= 2 -> swirl("Guide (Peppermint Antennas - Slot 4): 2+ Hard Wax successes without target Ability Rate -> Swirl.")
                        else -> hard("Guide (Peppermint Antennas - Slot 4): Otherwise -> Hard Wax.")
                    }
                    else -> when {
                        meetsGoal -> hard("Guide (Peppermint Antennas - Slot 5): 1+ Ability Rate Hive Bonus or 3+ green Ability Rate -> Hard Wax.")
                        hardSuccesses >= 2 -> swirl("Guide (Peppermint Antennas - Slot 5): 2+ Hard Wax successes without target Ability Rate -> Swirl.")
                        else -> stop("Guide (Peppermint Antennas - Slot 5): Otherwise -> Discard.")
                    }
                }
            }

            "pinecone" -> {
                val cap = ownedStatValues.getStatValue("hive_bonus", "Pine Tree Capacity", "Pine Tree Field Capacity", "Capacity")
                when {
                    currentSlot <= 3 -> hard("Guide (Pinecone - Slot $currentSlot/5): Mandatory Hard Wax (slots 1-3, 14+ Capacity base).")
                    else -> {
                        if (cap == null) return unverifiedResult("UNVERIFIED (Pinecone): 'Pine Tree Capacity' value is missing. Enter value (0 if none).")
                        when {
                            cap >= 16.0 -> hard("Guide (Pinecone - Slot $currentSlot): 16+ Pine Tree Capacity -> Hard Wax.")
                            hardSuccesses >= 2 && cap == 15.0 -> swirl("Guide (Pinecone - Slot $currentSlot): 2+ Hard Wax successes at 15 Capacity -> Swirl.")
                            currentSlot == 5 && potential >= 5 -> stop(
                                exp = "Guide (Pinecone - Slot 5): 5 Potential -> Save for Turpentine.",
                                turp = true
                            )
                            currentSlot == 5 -> stop("Guide (Pinecone - Slot 5): Otherwise -> Discard.")
                            else -> hard("Guide (Pinecone - Slot $currentSlot): Otherwise -> Hard Wax.")
                        }
                    }
                }
            }

            "pink_shades" -> {
                if (!causticSucceeded) {
                    caustic("Guide (Pink Shades - Slot $currentSlot): Caustic Wax mandatory.")
                } else {
                    val focus = hasToken(ownedTokens, ownedStatValues, "Focus")
                    val scp = ownedStatValues.getStatValue("hive_bonus", "Super-Crit Power", "Super Crit Power") ?: 0.0
                    val scc = ownedStatValues.getStatValue("hive_bonus", "Super-Crit Chance", "Super Crit Chance") ?: 0.0

                    if (potential <= 2) {
                        if (focus || scp > 0.0 || scc > 0.0) {
                            hard("Guide (Pink Shades 0-2★ - Slot $currentSlot): Target stat present -> Hard Wax rest of slots.")
                        } else {
                            swirl("Guide (Pink Shades 0-2★ - Slot $currentSlot): No SCP, Focus, or SCC -> Swirl.")
                        }
                    } else {
                        when {
                            scc > 0.0 && scp > 0.0 ->
                                hard("Guide (Pink Shades - Slot $currentSlot): SCC + SCP present -> Hard Wax.")
                            scc > 0.0 -> {
                                val hardAllowed = if (currentSlot <= 4) potential == 3 else potential <= 4
                                if (hardAllowed) {
                                    hard("Guide (Pink Shades - Slot $currentSlot): SCC present at $potential★ -> Hard Wax.")
                                } else {
                                    swirl("Guide (Pink Shades - Slot $currentSlot): SCC at $potential★ -> Swirl.")
                                }
                            }
                            scp > 0.0 -> {
                                val isHard = if (currentSlot <= 3) {
                                    scp > 4.0
                                } else {
                                    scp > 3.0 || (potential == 3 && focus)
                                }
                                if (isHard) {
                                    hard("Guide (Pink Shades - Slot $currentSlot): SCP threshold met -> Hard Wax.")
                                } else {
                                    swirl("Guide (Pink Shades - Slot $currentSlot): Low SCP -> Swirl.")
                                }
                            }
                            focus -> {
                                if (currentSlot <= 3 || potential >= 4) {
                                    swirl("Guide (Pink Shades - Slot $currentSlot): Focus only -> Swirl.")
                                } else {
                                    hard("Guide (Pink Shades - Slot $currentSlot): Focus only at 3★ -> Hard Wax.")
                                }
                            }
                            else -> swirl("Guide (Pink Shades - Slot $currentSlot): No SCP, SCC, or Focus -> Swirl.")
                        }
                    }
                }
            }

            "poinsettia" -> {
                val rp = ownedStatValues.getStatValue("hive_bonus", "Red Pollen") ?: 0.0
                val bgp = ownedStatValues.getStatValue("hive_bonus", "Bee Gather Pollen") ?: 0.0
                val effectiveRp = rp + (bgp / 1.5)
                when {
                    currentSlot <= 3 -> hard("Guide (Poinsettia - Slot $currentSlot/5): Mandatory Hard Wax (slots 1-3).")
                    currentSlot == 4 -> when {
                        effectiveRp >= 5.0 -> hard("Guide (Poinsettia - Slot 4): 5+ effective Red Pollen -> Hard Wax.")
                        hardSuccesses >= 2 -> swirl("Guide (Poinsettia - Slot 4): 2-3 Hard Wax successes with <= 4 effective Red Pollen -> Swirl.")
                        else -> hard("Guide (Poinsettia - Slot 4): Otherwise -> Hard Wax.")
                    }
                    else -> when {
                        effectiveRp >= 6.0 -> hard("Guide (Poinsettia - Slot 5): 6+ effective Red Pollen -> Hard Wax.")
                        hardSuccesses >= 2 && effectiveRp <= 4.0 -> swirl("Guide (Poinsettia - Slot 5): 2-3 Hard Wax successes with <= 4 effective Red Pollen -> Swirl.")
                        else -> stop("Guide (Poinsettia - Slot 5): Otherwise -> Discard.")
                    }
                }
            }

            "reindeer_antlers" -> {
                val cap = ownedStatValues.getStatValue("hive_bonus", "Capacity")
                val bondFromTreats = ownedStatValues.getStatValue("hive_bonus", "Bond From Treats")
                val hasBabyLove = hasToken(ownedTokens, ownedStatValues, "Baby Love")

                when (strategyChoice) {
                    "capacity" -> {
                        when {
                            currentSlot <= 3 -> hard("Guide (Reindeer Antlers Capacity - Slot $currentSlot/5): Mandatory Hard Wax (slots 1-3).")
                            currentSlot == 4 -> {
                                if (cap == null) return unverifiedResult("UNVERIFIED (Reindeer Antlers): 'Capacity' value is missing. Enter value (0 if none).")
                                when {
                                    cap >= 2.0 -> hard("Guide (Reindeer Antlers Capacity - Slot 4): 2+ Capacity -> Hard Wax.")
                                    hardSuccesses in 2..3 && cap <= 1.0 -> swirl("Guide (Reindeer Antlers Capacity - Slot 4): 2-3 Hard Wax successes with <= 1 Capacity -> Swirl.")
                                    else -> hard("Guide (Reindeer Antlers Capacity - Slot 4): Otherwise -> Hard Wax.")
                                }
                            }
                            else -> {
                                if (cap == null) return unverifiedResult("UNVERIFIED (Reindeer Antlers): 'Capacity' value is missing. Enter value (0 if none).")
                                when {
                                    cap >= 3.0 -> hard("Guide (Reindeer Antlers Capacity - Slot 5): 3+ Capacity -> Hard Wax.")
                                    hardSuccesses in 2..4 && cap <= 2.0 -> swirl("Guide (Reindeer Antlers Capacity - Slot 5): 2-4 Hard Wax successes with <= 2 Capacity -> Swirl.")
                                    potential >= 5 -> stop(
                                        exp = "Guide (Reindeer Antlers Capacity - Slot 5): 5 Potential -> Save for Turpentine.",
                                        turp = true
                                    )
                                    else -> stop("Guide (Reindeer Antlers Capacity - Slot 5): Otherwise -> Discard.")
                                }
                            }
                        }
                    }
                    "baby_love" -> {
                        if (!causticSucceeded) {
                            caustic("Guide (Reindeer Antlers Baby Love - Slot $currentSlot): Caustic Wax for chance at Baby Love (Takes about 400 5 Pot Antlers on average, odds are extremely bad).")
                        } else if (hasBabyLove || (bondFromTreats != null && bondFromTreats > 0.0)) {
                            hard("Guide (Reindeer Antlers Baby Love - Slot $currentSlot): Baby Love / Bond From Treats present -> Hard Wax.")
                        } else if (cap != null && cap >= 3.0) {
                            hard("Guide (Reindeer Antlers Baby Love - Slot $currentSlot): 3+ Capacity -> Hard Wax.")
                        } else {
                            swirl("Guide (Reindeer Antlers Baby Love - Slot $currentSlot): Always Swirl until Baby Love or 3+ Capacity.")
                        }
                    }
                    else -> {
                        return unverifiedResult("UNVERIFIED (Reindeer Antlers): Please select your strategy ('Capacity Hive Bonus' or 'Going for Baby Love') before running the optimizer.")
                    }
                }
            }

            "rose_headband" -> {
                val ca = ownedStatValues.getStatValue("bee_stat", "Convert Amount")
                val beeAttackHive = ownedStatValues.getStatValue("hive_bonus", "Bee Attack") ?: 0.0
                if (ca == null) {
                    return unverifiedResult("UNVERIFIED (Rose Headband): 'Convert Amount' value is missing. Enter its value (0 if none).")
                }
                when (currentSlot) {
                    1 -> if (ca >= 55.0) {
                        hard("Guide (Rose Headband - Slot 1): Convert Amount >= 55% -> Hard Wax.")
                    } else if (!causticSucceeded) {
                        caustic("Guide (Rose Headband - Slot 1): Convert Amount < 55% -> Caustic Wax.")
                    } else {
                        hard("Guide (Rose Headband - Slot 1): Hard Wax.")
                    }
                    2 -> if (ca >= 55.0 || beeAttackHive > 0.0) {
                        hard("Guide (Rose Headband - Slot 2): Convert Amount >= 55% or Bee Attack present -> Hard Wax.")
                    } else {
                        swirl("Guide (Rose Headband - Slot 2): Below 55% Convert Amount and no Bee Attack -> Swirl.")
                    }
                    3 -> if (ca >= 57.0 || beeAttackHive > 0.0) {
                        hard("Guide (Rose Headband - Slot 3): Convert Amount >= 57% or Bee Attack present -> Hard Wax.")
                    } else {
                        swirl("Guide (Rose Headband - Slot 3): Below 57% Convert Amount and no Bee Attack -> Swirl.")
                    }
                    4 -> if (ca >= 59.0 || beeAttackHive > 0.0) {
                        hard("Guide (Rose Headband - Slot 4): Convert Amount >= 59% or Bee Attack present -> Hard Wax.")
                    } else {
                        swirl("Guide (Rose Headband - Slot 4): Below 59% Convert Amount and no Bee Attack -> Swirl.")
                    }
                    else -> if (ca >= 61.0 || beeAttackHive > 0.0) {
                        hard("Guide (Rose Headband - Slot 5): Convert Amount >= 61% or Bee Attack present -> Hard Wax.")
                    } else {
                        swirl("Guide (Rose Headband - Slot 5): Below 61% Convert Amount and no Bee Attack -> Swirl.")
                    }
                }
            }

            "single_mitten" -> {
                val rp = ownedStatValues.getStatValue("hive_bonus", "Red Pollen")
                when {
                    currentSlot <= 3 -> hard("Guide (Single Mitten - Slot $currentSlot/5): Mandatory Hard Wax (slots 1-3).")
                    else -> {
                        if (rp == null) return unverifiedResult("UNVERIFIED (Single Mitten): 'Red Pollen' value is missing. Enter value (0 if none).")
                        when {
                            rp >= 4.0 -> hard("Guide (Single Mitten - Slot $currentSlot): 4+ Red Pollen -> Hard Wax.")
                            hardSuccesses >= 2 -> swirl("Guide (Single Mitten - Slot $currentSlot): <= 3 Red Pollen with 2+ Hard Wax successes -> Swirl.")
                            else -> hard("Guide (Single Mitten - Slot $currentSlot): Otherwise -> Hard Wax.")
                        }
                    }
                }
            }

            "smiley_sticker" -> {
                if (!causticSucceeded) {
                    caustic("Guide (Smiley Sticker - Slot $currentSlot): Caustic Wax mandatory.")
                } else {
                    val hasHoneyMark = hasToken(ownedTokens, ownedStatValues, "Honey Mark")
                    if (hasHoneyMark) {
                        hard("Guide (Smiley Sticker - Slot $currentSlot): Honey Mark present -> Hard Wax ONLY.")
                    } else {
                        swirl("Guide (Smiley Sticker - Slot $currentSlot): No Honey Mark -> Swirl.")
                    }
                }
            }

            "snowglobe" -> {
                val ar = ownedStatValues.getStatValue("bee_stat", "Ability rate", "Ability Rate", "Bee Ability Rate")
                when {
                    currentSlot <= 3 -> hard("Guide (Snowglobe - Slot $currentSlot/5): Mandatory Hard Wax (slots 1-3).")
                    else -> {
                        if (ar == null) return unverifiedResult("UNVERIFIED (Snowglobe): 'Ability Rate' value is missing. Enter value (0 if none).")
                        when {
                            hardSuccesses >= 2 && ar == 0.0 -> swirl("Guide (Snowglobe - Slot $currentSlot): 2+ Hard Wax successes with 0 Ability Rate -> Swirl.")
                            else -> hard("Guide (Snowglobe - Slot $currentSlot): Otherwise -> Hard Wax.")
                        }
                    }
                }
            }

            "snow_tiara" -> {
                val bfc = ownedStatValues.getStatValue("hive_bonus", "Blue Capacity", "Blue Field Capacity")
                when {
                    currentSlot <= 3 -> hard("Guide (Snow Tiara - Slot $currentSlot/5): Mandatory Hard Wax (slots 1-3).")
                    else -> {
                        if (bfc == null) return unverifiedResult("UNVERIFIED (Snow Tiara): 'Blue Capacity' value is missing. Enter value (0 if none).")
                        when {
                            potential > 3 && bfc < 4.5 -> swirl("Guide (Snow Tiara - Slot $currentSlot): > 3 Potential and Blue Capacity < 4.5 -> Swirl.")
                            else -> hard("Guide (Snow Tiara - Slot $currentSlot): Otherwise -> Hard Wax.")
                        }
                    }
                }
            }

            "sweatband" -> {
                val rga = ownedStatValues.getStatValue("bee_stat", "Red Gather Amt.", "Red Gather Amount") ?: 0.0
                val wga = ownedStatValues.getStatValue("bee_stat", "White Gather Amt.", "White Gather Amount") ?: 0.0
                val redPollen = ownedStatValues.getStatValue("hive_bonus", "Red Pollen") ?: 0.0
                val whitePollen = ownedStatValues.getStatValue("hive_bonus", "White Pollen") ?: 0.0
                val bestGather = max(rga + (2.0 * redPollen), wga + (2.0 * whitePollen))
                val threshold = if (currentSlot <= 4) 23.0 else 24.0
                when {
                    currentSlot <= 3 -> hard("Guide (Sweatband - Slot $currentSlot/5): Mandatory Hard Wax (slots 1-3).")
                    bestGather >= threshold -> hard("Guide (Sweatband - Slot $currentSlot): ${threshold.toInt()}+ effective Red/White Gather -> Hard Wax.")
                    hardSuccesses >= 2 -> swirl("Guide (Sweatband - Slot $currentSlot): 2+ Hard Wax successes below ${threshold.toInt()} -> Swirl.")
                    else -> hard("Guide (Sweatband - Slot $currentSlot): Otherwise -> Hard Wax.")
                }
            }

            "thumbtack" -> {
                val rba = ownedStatValues.getStatValue("hive_bonus", "Red Bee Attack")
                val ba = ownedStatValues.getStatValue("hive_bonus", "Bee Attack")

                if (rba == null) {
                    return unverifiedResult("UNVERIFIED (Thumbtack): 'Red Bee Attack' value is missing. Enter its value (0 if none).")
                }

                when {
                    rba >= 3.0 -> {
                        when (thumbtackPreference) {
                            "safe" -> hard("Guide (Thumbtack - Slot $currentSlot): Play Safe (Hard Wax all 5 times).")
                            "caustic" -> {
                                if (!causticSucceeded) {
                                    caustic("Guide (Thumbtack - Slot $currentSlot): 3+ Red Bee Attack base -> Caustic Wax mandatory.")
                                } else {
                                    hard("Guide (Thumbtack - Slot $currentSlot): 3+ Red Bee Attack -> Hard Wax.")
                                }
                            }
                            else -> return unverifiedResult("UNVERIFIED (Thumbtack): Please select your preference ('Go for Caustic' or 'Play Safe / Hard Wax all 5 times') before running the optimizer.")
                        }
                    }
                    potential >= 5 -> {
                        if (!causticSucceeded) {
                            caustic("Guide (Thumbtack 5★ - Slot $currentSlot): < 3 RBA at 5 Potential -> Caustic Wax mandatory.")
                        } else {
                            if (ba == null) {
                                return unverifiedResult("UNVERIFIED (Thumbtack 5★): 'Bee Attack' hive bonus value is missing. Enter value (0 if none).")
                            }
                            if (ba > 0.0) {
                                hard("Guide (Thumbtack 5★ - Slot $currentSlot): Bee Attack landed -> Hard Wax.")
                            } else {
                                swirl("Guide (Thumbtack 5★ - Slot $currentSlot): Bee Attack did not land -> Swirl.")
                            }
                        }
                    }
                    else -> {
                        when {
                            currentSlot <= 3 -> hard("Guide (Thumbtack - Slot $currentSlot/5): < 3 RBA base -> Hard Wax (slots 1-3).")
                            currentSlot == 4 -> when {
                                rba >= 3.0 -> hard("Guide (Thumbtack - Slot 4): 3+ RBA -> Hard Wax.")
                                hardSuccesses >= 2 -> swirl("Guide (Thumbtack - Slot 4): < 3 RBA with 2+ Hard Wax successes -> Swirl.")
                                else -> hard("Guide (Thumbtack - Slot 4): Otherwise -> Hard Wax.")
                            }
                            else -> when {
                                rba >= 3.0 -> hard("Guide (Thumbtack - Slot 5): 3+ RBA -> Hard Wax.")
                                hardSuccesses >= 2 -> swirl("Guide (Thumbtack - Slot 5): < 3 RBA with 2+ Hard Wax successes -> Swirl.")
                                else -> caustic("Guide (Thumbtack - Slot 5): Otherwise -> Caustic Wax for Bee Attack.")
                            }
                        }
                    }
                }
            }

            "toy_drum" -> {
                val bap = ownedStatValues.getStatValue("hive_bonus", "Bee Ability Pollen")
                when {
                    currentSlot <= 3 -> hard("Guide (Toy Drum - Slot $currentSlot/5): Mandatory Hard Wax (slots 1-3).")
                    currentSlot == 4 -> {
                        if (bap == null) return unverifiedResult("UNVERIFIED (Toy Drum): 'Bee Ability Pollen' value is missing. Enter value (0 if none).")
                        when {
                            bap >= 2.0 -> hard("Guide (Toy Drum - Slot 4): 2+ Bee Ability Pollen -> Hard Wax.")
                            hardSuccesses >= 2 -> swirl("Guide (Toy Drum - Slot 4): 2-3 Hard Wax successes with < 2 BAP -> Swirl.")
                            else -> hard("Guide (Toy Drum - Slot 4): Otherwise -> Hard Wax.")
                        }
                    }
                    else -> {
                        if (bap == null) return unverifiedResult("UNVERIFIED (Toy Drum): 'Bee Ability Pollen' value is missing. Enter value (0 if none).")
                        when {
                            bap >= 3.0 -> hard("Guide (Toy Drum - Slot 5): 3+ Bee Ability Pollen -> Hard Wax.")
                            hardSuccesses >= 2 -> swirl("Guide (Toy Drum - Slot 5): 2+ Hard Wax successes with <= 2 BAP -> Swirl.")
                            potential >= 5 -> stop(
                                exp = "Guide (Toy Drum - Slot 5): 5 Potential -> Keep for Turpentine.",
                                turp = true
                            )
                            else -> stop("Guide (Toy Drum - Slot 5): Otherwise -> Discard.")
                        }
                    }
                }
            }

            "toy_horn" -> {
                val bap = ownedStatValues.getStatValue("hive_bonus", "Bee Ability Pollen")
                when {
                    currentSlot <= 3 -> hard("Guide (Toy Horn - Slot $currentSlot/5): Mandatory Hard Wax (slots 1-3).")
                    currentSlot == 4 -> {
                        if (bap == null) return unverifiedResult("UNVERIFIED (Toy Horn): 'Bee Ability Pollen' value is missing. Enter value (0 if none).")
                        when {
                            bap >= 1.0 -> hard("Guide (Toy Horn - Slot 4): 1+ Bee Ability Pollen -> Hard Wax.")
                            hardSuccesses >= 2 -> swirl("Guide (Toy Horn - Slot 4): 2-3 Hard Wax successes with 0 BAP -> Swirl.")
                            else -> hard("Guide (Toy Horn - Slot 4): Otherwise -> Hard Wax.")
                        }
                    }
                    else -> {
                        if (bap == null) return unverifiedResult("UNVERIFIED (Toy Horn): 'Bee Ability Pollen' value is missing. Enter value (0 if none).")
                        when {
                            bap >= 1.0 -> hard("Guide (Toy Horn - Slot 5): 1+ Bee Ability Pollen -> Hard Wax.")
                            hardSuccesses >= 2 -> swirl("Guide (Toy Horn - Slot 5): 2+ Hard Wax successes with 0 BAP -> Swirl.")
                            else -> stop("Guide (Toy Horn - Slot 5): Otherwise -> Discard.")
                        }
                    }
                }
            }

            "whistle" -> {
                if (!causticSucceeded) {
                    caustic("Guide (Whistle - Slot $currentSlot): Caustic Wax mandatory.")
                } else {
                    val melody = hasToken(ownedTokens, ownedStatValues, "Melody")
                    val bms = ownedStatValues.getStatValue("hive_bonus", "Bee Movespeed") ?: 0.0
                    val scp = ownedStatValues.getStatValue("hive_bonus", "Super-Crit Power", "Super Crit Power") ?: 0.0

                    when {
                        melody || scp >= 4.0 || (scp >= 2.0 && bms > 0.0) ->
                            stop("Guide (Whistle - Slot $currentSlot): Melody, 4+ SCP, or 2+ SCP + Bee Movespeed achieved -> Stop Waxing.")
                        bms > 0.0 -> {
                            val stopThreshold = if (currentSlot <= 4) 3 else 4
                            if (potential < stopThreshold) {
                                stop("Guide (Whistle - Slot $currentSlot): Bee Movespeed at $potential★ (< $stopThreshold★) -> Stop Waxing.")
                            } else {
                                swirl("Guide (Whistle - Slot $currentSlot): Bee Movespeed at $potential★ -> Swirl.")
                            }
                        }
                        scp >= 3.0 -> {
                            val stopThreshold = if (currentSlot <= 4) 3 else 4
                            if (potential < stopThreshold) {
                                stop("Guide (Whistle - Slot $currentSlot): 3 SCP at $potential★ (< $stopThreshold★) -> Stop Waxing.")
                            } else {
                                swirl("Guide (Whistle - Slot $currentSlot): 3 SCP at $potential★ -> Swirl.")
                            }
                        }
                        scp >= 2.0 -> {
                            when (currentSlot) {
                                2, 3 -> swirl("Guide (Whistle - Slot $currentSlot): 1-2 SCP -> Swirl.")
                                4 -> if (potential < 2) {
                                    stop("Guide (Whistle - Slot 4): 2 SCP below 2★ -> Stop Waxing.")
                                } else {
                                    swirl("Guide (Whistle - Slot 4): 2 SCP at $potential★ -> Swirl.")
                                }
                                else -> if (potential < 3) {
                                    stop("Guide (Whistle - Slot 5): 2 SCP below 3★ -> Stop Waxing.")
                                } else {
                                    swirl("Guide (Whistle - Slot 5): 2 SCP at $potential★ -> Swirl.")
                                }
                            }
                        }
                        scp >= 1.0 -> swirl("Guide (Whistle - Slot $currentSlot): 1 SCP -> Swirl.")
                        else -> swirl("Guide (Whistle - Slot $currentSlot): No Melody, BMS, or SCP -> Swirl.")
                    }
                }
            }

            else -> {
                return unverifiedResult("UNVERIFIED: '${beequip.name}' is not covered by official guide rules. Disable Official Guide Rules to use custom goals.")
            }
        }

        val finalStep = when {
            currentSlot == 4 && step.exp.isNotEmpty() && !step.exp.contains("5th") -> {
                step.copy(exp = step.exp + " (Note: 4th wax step — make sure to apply the 5th and final wax next.)")
            }
            currentSlot == 5 && step.exp.isNotEmpty() && !step.exp.contains("final") -> {
                step.copy(exp = step.exp + " (Note: This is the 5th and final wax step.)")
            }
            else -> step
        }

        return OptimizationResult(
            nextRecommendedWax = finalStep.wax,
            status = OptimizationStatus.VERIFIED,
            successProbability = finalStep.prob,
            destructionRisk = finalStep.risk,
            totalSoftWax = sortedWaxes.count { it.waxType == WaxType.SOFT },
            totalHardWax = sortedWaxes.count { it.waxType == WaxType.HARD },
            totalCausticWax = sortedWaxes.count { it.waxType == WaxType.CAUSTIC },
            totalSwirledWax = sortedWaxes.count { it.waxType == WaxType.SWIRLED },
            explanation = finalStep.exp,
            activeMethodName = finalStep.activeMethodName,
            nextConditionsToWatch = finalStep.nextConditionsToWatch,
            proposeTurpentine = finalStep.proposeTurpentine,
            isDebugWorthy = finalStep.isDebugWorthy,
            debugThresholdInfo = finalStep.debugThresholdInfo
        )
    }

    private data class GuideStep(
        val wax: WaxType?,
        val prob: Double?,
        val risk: Double?,
        val exp: String,
        val activeMethodName: String? = null,
        val nextConditionsToWatch: String? = null,
        val proposeTurpentine: Boolean = false,
        val isDebugWorthy: Boolean = false,
        val debugThresholdInfo: String? = null
    )

    private fun soft(
        exp: String,
        method: String? = null,
        watch: String? = null,
        turp: Boolean = false,
        debug: Boolean = false,
        debugInfo: String? = null
    ) = GuideStep(WaxType.SOFT, 1.00, 0.0, exp, method, watch, turp, debug, debugInfo)

    private fun hard(
        exp: String,
        method: String? = null,
        watch: String? = null,
        turp: Boolean = false,
        debug: Boolean = false,
        debugInfo: String? = null
    ) = GuideStep(WaxType.HARD, 0.60, 0.0, exp, method, watch, turp, debug, debugInfo)

    private fun caustic(
        exp: String,
        method: String? = null,
        watch: String? = null,
        turp: Boolean = false,
        debug: Boolean = false,
        debugInfo: String? = null
    ) = GuideStep(WaxType.CAUSTIC, 0.25, 0.75, exp, method, watch, turp, debug, debugInfo)

    private fun swirl(
        exp: String,
        method: String? = null,
        watch: String? = null,
        turp: Boolean = false,
        debug: Boolean = false,
        debugInfo: String? = null
    ) = GuideStep(WaxType.SWIRLED, 1.00, 0.0, exp, method, watch, turp, debug, debugInfo)

    private fun stop(
        exp: String,
        method: String? = null,
        watch: String? = null,
        turp: Boolean = false,
        debug: Boolean = false,
        debugInfo: String? = null
    ) = GuideStep(null, null, null, exp, method, watch, turp, debug, debugInfo)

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
            explanation = "INVALID HISTORY: $message",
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

    private fun normalizeStatName(raw: String): String {
        return raw
            .replace(Regex("\\[\\d+]"), "")
            .trim()
            .removePrefix("+")
            .removePrefix("-")
            .removePrefix("x")
            .removePrefix("%")
            .replace("-", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
    }

    private fun Map<String, Double?>.getStatValue(kind: String?, vararg names: String): Double? {
        if (kind != null) {
            for (name in names) {
                val targetNorm = normalizeStatName(name)
                for ((k, v) in this) {
                    if (k.startsWith("${kind}_")) {
                        val stripped = k.removePrefix("${kind}_")
                        if (normalizeStatName(stripped) == targetNorm) {
                            return v
                        }
                    }
                }
            }
        }
        val forbiddenPrefixes = when (kind) {
            "hive_bonus" -> listOf("bee_stat_", "bee_ability_token_")
            "bee_stat" -> listOf("hive_bonus_", "bee_ability_token_")
            else -> emptyList()
        }
        for (name in names) {
            if (this.containsKey(name)) {
                return this[name]
            }
            val targetNorm = normalizeStatName(name)
            for ((k, v) in this) {
                if (forbiddenPrefixes.any { k.startsWith(it) }) continue
                val keyWithoutKind = k
                    .removePrefix("hive_bonus_")
                    .removePrefix("bee_stat_")
                    .removePrefix("bee_ability_token_")
                if (normalizeStatName(keyWithoutKind) == targetNorm) {
                    return v
                }
            }
        }
        return null
    }

    private fun hasToken(
        ownedTokens: Map<String, Boolean>,
        ownedStatValues: Map<String, Double?>,
        vararg tokenNames: String
    ): Boolean {
        val norms = tokenNames.map { normalizeStatName(it) }
        val inTokens = ownedTokens.entries.any { (k, enabled) ->
            if (!enabled) return@any false
            val normK = normalizeStatName(k)
            norms.any { norm -> normK == norm || normK.contains(norm) }
        }
        return inTokens || ownedStatValues.entries.any { (k, value) ->
            if (value == null || value <= 0.0) return@any false
            val normK = normalizeStatName(k)
            norms.any { norm -> normK == norm || normK.contains(norm) }
        }
    }
}
