package com.example.bsstimer.model

data class BeequipStat(
    val id: String,
    val kind: String,
    val slotLabel: String,
    val statName: String,
    val minBaseValue: String,
    val maxBaseValue: String,
    val maxTotalValue: String,
    val baseStatChance: String,
    val upgradeWeight: String,
    val maxUpgrades: String,
    val upgradeValue1: String,
    val bias: String,
    val upgradeValue2: String,
    val causticNeeded: Boolean
)

data class Beequip(
    val id: String,
    val name: String,
    val sourcePage: Int,
    val stats: List<BeequipStat>
)

data class BeequipDatabase(
    val schemaVersion: Int,
    val beequips: List<Beequip>
)

enum class WaxType(val displayName: String, val levelBonus: Int, val successRate: Double) {
    SOFT("Soft Wax (+1 lvl, 100%)", 1, 1.0),
    HARD("Hard Wax (+2 lvls, 60%)", 2, 0.6),
    CAUSTIC("Caustic Wax (+4 lvls, 25%, Destroys on fail)", 4, 0.25),
    SWIRLED("Swirled Wax (Rerolls stats, 100%)", 0, 1.0)
}

enum class OptimizationStatus {
    VERIFIED,
    UNVERIFIED,
    EXCLUDED,
    DESTROYED,
    MAX_SLOTS_REACHED,
    INVALID_HISTORY
}

data class UserStatGoal(
    val statName: String,
    val priority: Int, // 1 = Indispensable, 2 = Importante, 3 = Bonus
    val causticNeeded: Boolean = false,
    val targetValue: Double? = null,
    val statKind: String? = null
)

data class AppliedWaxSlot(
    val slotNumber: Int,
    val waxType: WaxType,
    val succeeded: Boolean
)

data class OptimizationResult(
    val nextRecommendedWax: WaxType?,
    val status: OptimizationStatus,
    val successProbability: Double?,
    val destructionRisk: Double?,
    val totalSoftWax: Int,
    val totalHardWax: Int,
    val totalCausticWax: Int,
    val totalSwirledWax: Int,
    val explanation: String,
    val activeMethodName: String? = null,
    val nextConditionsToWatch: String? = null,
    val proposeTurpentine: Boolean = false,
    val isDebugWorthy: Boolean = false,
    val debugThresholdInfo: String? = null
)
