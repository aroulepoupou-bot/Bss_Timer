package com.example.bsstimer.optimizer

import com.example.bsstimer.model.AppliedWaxSlot
import com.example.bsstimer.model.Beequip
import com.example.bsstimer.model.BeequipStat
import com.example.bsstimer.model.OptimizationStatus
import com.example.bsstimer.model.UserStatGoal
import com.example.bsstimer.model.WaxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BeequipOptimizerEngineTest {

    private fun dummyBeequip(id: String, name: String, stats: List<BeequipStat> = emptyList()): Beequip {
        return Beequip(id = id, name = name, sourcePage = 1, stats = stats)
    }

    @Test
    fun testExcludedBeequipBottleCap() {
        val beequip = dummyBeequip("bottle_cap", "Bottlecap")
        val res = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = emptyList(),
            goals = listOf(UserStatGoal("Pollen", 1, false)),
            ownedStatValues = emptyMap(),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.EXCLUDED, res.status)
        assertNull(res.nextRecommendedWax)
    }

    @Test
    fun testAllSixExcludedBeequips() {
        val excludedIds = listOf("bottle_cap", "camo_bandana", "electric_candle", "pink_eraser", "thimble", "warm_scarf")
        excludedIds.forEach { id ->
            val beequip = dummyBeequip(id, id)
            val res = BeequipOptimizerEngine.optimize(
                beequip = beequip,
                appliedWaxes = emptyList(),
                goals = listOf(UserStatGoal("Pollen", 1, false)),
                ownedStatValues = emptyMap(),
                ownedTokens = emptyMap(),
                potential = 4,
                useGuideRules = true
            )
            assertEquals("Beequip $id should be EXCLUDED", OptimizationStatus.EXCLUDED, res.status)
        }
    }

    @Test
    fun testInvalidHistoryDuplicates() {
        val beequip = dummyBeequip("candy_ring", "Candy Ring")
        val applied = listOf(
            AppliedWaxSlot(1, WaxType.HARD, true),
            AppliedWaxSlot(1, WaxType.HARD, true)
        )
        val res = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = applied,
            goals = listOf(UserStatGoal("Honey At Hive", 1, false)),
            ownedStatValues = emptyMap(),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.INVALID_HISTORY, res.status)
    }

    @Test
    fun testInvalidHistoryOutOfBounds() {
        val beequip = dummyBeequip("candy_ring", "Candy Ring")
        val applied = listOf(
            AppliedWaxSlot(6, WaxType.HARD, true)
        )
        val res = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = applied,
            goals = listOf(UserStatGoal("Honey At Hive", 1, false)),
            ownedStatValues = emptyMap(),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.INVALID_HISTORY, res.status)
    }

    @Test
    fun testInvalidHistoryGaps() {
        val beequip = dummyBeequip("candy_ring", "Candy Ring")
        val applied = listOf(
            AppliedWaxSlot(1, WaxType.HARD, true),
            AppliedWaxSlot(3, WaxType.HARD, true)
        )
        val res = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = applied,
            goals = listOf(UserStatGoal("Honey At Hive", 1, false)),
            ownedStatValues = emptyMap(),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.INVALID_HISTORY, res.status)
    }

    @Test
    fun testInvalidHistoryNotStartingAtSlot1() {
        val beequip = dummyBeequip("candy_ring", "Candy Ring")
        val applied = listOf(
            AppliedWaxSlot(3, WaxType.HARD, true)
        )
        val res = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = applied,
            goals = listOf(UserStatGoal("Honey At Hive", 1, false)),
            ownedStatValues = emptyMap(),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.INVALID_HISTORY, res.status)
    }

    @Test
    fun testFailedCausticDestruction() {
        val beequip = dummyBeequip("candy_ring", "Candy Ring")
        val applied = listOf(
            AppliedWaxSlot(1, WaxType.CAUSTIC, false)
        )
        val res = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = applied,
            goals = listOf(UserStatGoal("Honey At Hive", 1, false)),
            ownedStatValues = emptyMap(),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.DESTROYED, res.status)
        assertNull(res.nextRecommendedWax)
    }

    @Test
    fun testHardSuccessVsFailHistory() {
        val beequip = dummyBeequip("candy_ring", "Candy Ring")
        val goals = listOf(UserStatGoal("Honey At Hive", 1, false))

        val appliedSuccess = listOf(AppliedWaxSlot(1, WaxType.HARD, true))
        val resPass = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = appliedSuccess,
            goals = goals,
            ownedStatValues = mapOf("Honey At Hive" to 2.0, "Honey Per Goo" to 1.0),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, resPass.status)
        assertEquals(WaxType.SWIRLED, resPass.nextRecommendedWax)

        val appliedFail = listOf(AppliedWaxSlot(1, WaxType.HARD, false))
        val resFail = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = appliedFail,
            goals = goals,
            ownedStatValues = mapOf("Honey At Hive" to 2.0, "Honey Per Goo" to 1.0),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, resFail.status)
        assertEquals(WaxType.CAUSTIC, resFail.nextRecommendedWax)
    }

    @Test
    fun testMissingStatNullVsZero() {
        val beequip = dummyBeequip("candy_ring", "Candy Ring")
        val goals = listOf(UserStatGoal("Honey At Hive", 1, false))

        val resNull = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = emptyList(),
            goals = goals,
            ownedStatValues = mapOf("Honey At Hive" to null),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.UNVERIFIED, resNull.status)

        val resZero = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = emptyList(),
            goals = goals,
            ownedStatValues = mapOf("Honey At Hive" to 0.0),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, resZero.status)
        assertEquals(WaxType.CAUSTIC, resZero.nextRecommendedWax)
    }

    @Test
    fun testUndocumentedBeequipReturnsUnverified() {
        val beequip = dummyBeequip("unknown_beequip", "Unknown Beequip")
        val res = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = emptyList(),
            goals = listOf(UserStatGoal("Pollen", 1, false)),
            ownedStatValues = emptyMap(),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.UNVERIFIED, res.status)
        assertNull(res.nextRecommendedWax)
    }

    @Test
    fun testCandyRingHaHValues0_3_4() {
        val beequip = dummyBeequip("candy_ring", "Candy Ring")
        val goals = listOf(UserStatGoal("Honey At Hive", 1, false))

        val res0 = BeequipOptimizerEngine.optimize(beequip, emptyList(), goals, mapOf("Honey At Hive" to 0.0), emptyMap(), 4, true)
        assertEquals(WaxType.CAUSTIC, res0.nextRecommendedWax)

        val res3 = BeequipOptimizerEngine.optimize(beequip, emptyList(), goals, mapOf("Honey At Hive" to 3.0), emptyMap(), 4, true)
        assertEquals(OptimizationStatus.VERIFIED, res3.status)
        assertEquals(WaxType.CAUSTIC, res3.nextRecommendedWax)

        val res4 = BeequipOptimizerEngine.optimize(beequip, emptyList(), goals, mapOf("Honey At Hive" to 4.0), emptyMap(), 4, true)
        assertEquals(WaxType.HARD, res4.nextRecommendedWax)
    }

    @Test
    fun testSmileyStickerTokenCheck() {
        val beequip = dummyBeequip("smiley_sticker", "Smiley Sticker")
        val goals = listOf(UserStatGoal("+Honey Mark", 1, true))

        val res1 = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = listOf(AppliedWaxSlot(1, WaxType.CAUSTIC, true)),
            goals = goals,
            ownedStatValues = emptyMap(),
            ownedTokens = mapOf("Honey Mark" to true),
            potential = 5,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, res1.status)
        assertEquals(WaxType.HARD, res1.nextRecommendedWax)

        val res2 = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = listOf(AppliedWaxSlot(1, WaxType.CAUSTIC, true)),
            goals = goals,
            ownedStatValues = emptyMap(),
            ownedTokens = mapOf("Honey Mark" to false),
            potential = 5,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, res2.status)
        assertEquals(WaxType.SWIRLED, res2.nextRecommendedWax)
    }

    @Test
    fun testCandyRingWithPercentStatKey() {
        val beequip = dummyBeequip("candy_ring", "Candy Ring")
        val goals = listOf(UserStatGoal("Honey At Hive", 1, false))

        val res = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = emptyList(),
            goals = goals,
            ownedStatValues = mapOf("%Honey At Hive" to 4.0),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, res.status)
        assertEquals(WaxType.HARD, res.nextRecommendedWax)
    }

    @Test
    fun testAutumnSunhatSlot1Rules() {
        val beequip = dummyBeequip("autumn_sunhat", "Autumn Sunhat")
        val goals = listOf(UserStatGoal("White Pollen", 1, false))

        val resCaustic1 = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = emptyList(),
            goals = goals,
            ownedStatValues = mapOf("White Pollen" to 2.0, "White Field Capacity" to 5.0),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, resCaustic1.status)
        assertEquals(WaxType.CAUSTIC, resCaustic1.nextRecommendedWax)

        val resCaustic2 = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = emptyList(),
            goals = goals,
            ownedStatValues = mapOf("White Pollen" to 4.0, "White Field Capacity" to 5.0),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, resCaustic2.status)
        assertEquals(WaxType.CAUSTIC, resCaustic2.nextRecommendedWax)
    }

    @Test
    fun testAutumnSunhatSlot2And3Rules() {
        val beequip = dummyBeequip("autumn_sunhat", "Autumn Sunhat")
        val goals = listOf(UserStatGoal("White Pollen", 1, false))

        val resSlot2 = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = listOf(AppliedWaxSlot(1, WaxType.HARD, true)),
            goals = goals,
            ownedStatValues = mapOf("White Pollen" to 4.0, "White Field Capacity" to 10.0),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, resSlot2.status)
        assertEquals(WaxType.HARD, resSlot2.nextRecommendedWax)

        val resSlot3 = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = listOf(AppliedWaxSlot(1, WaxType.HARD, true), AppliedWaxSlot(2, WaxType.HARD, true)),
            goals = goals,
            ownedStatValues = mapOf("White Pollen" to 5.0, "White Field Capacity" to 10.0),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, resSlot3.status)
        assertEquals(WaxType.HARD, resSlot3.nextRecommendedWax)
    }

    @Test
    fun testBangSnapSlot2Rules() {
        val beequip = dummyBeequip("bang_snap", "Bang Snap")
        val applied = listOf(AppliedWaxSlot(1, WaxType.CAUSTIC, true))
        val goals = listOf(UserStatGoal("Bomb Pollen", 1, false))

        val resSwirl = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = applied,
            goals = goals,
            ownedStatValues = emptyMap(),
            ownedTokens = mapOf("+Pool: Bomb" to true),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, resSwirl.status)
        assertEquals(WaxType.SWIRLED, resSwirl.nextRecommendedWax)

        val resSoft = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = applied,
            goals = goals,
            ownedStatValues = emptyMap(),
            ownedTokens = mapOf("+Pool: Bomb+" to true),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, resSoft.status)
        assertEquals(WaxType.SOFT, resSoft.nextRecommendedWax)
    }

    @Test
    fun testWhistleSlot2Rules() {
        val beequip = dummyBeequip("whistle", "Whistle")
        val applied = listOf(AppliedWaxSlot(1, WaxType.CAUSTIC, true))
        val goals = listOf(UserStatGoal("Super Crit Power", 1, false))

        val res = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = applied,
            goals = goals,
            ownedStatValues = mapOf("Super Crit Power" to 3.0),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, res.status)
        assertEquals(WaxType.SWIRLED, res.nextRecommendedWax)
    }

    @Test
    fun testBeretSlot4Rules() {
        val beequip = dummyBeequip("beret", "Beret")
        val applied = listOf(
            AppliedWaxSlot(1, WaxType.HARD, true),
            AppliedWaxSlot(2, WaxType.HARD, true),
            AppliedWaxSlot(3, WaxType.HARD, true)
        )
        val goals = listOf(UserStatGoal("Blue Field Capacity", 1, false))

        val res = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = applied,
            goals = goals,
            ownedStatValues = mapOf("Blue Field Capacity" to 0.0),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, res.status)
        assertEquals(WaxType.SWIRLED, res.nextRecommendedWax)
    }

    @Test
    fun testBeesmasTopStatusSlot4() {
        val beequip = dummyBeequip("beesmas_top", "Beesmas Top")
        val applied = listOf(
            AppliedWaxSlot(1, WaxType.HARD, true),
            AppliedWaxSlot(2, WaxType.HARD, true),
            AppliedWaxSlot(3, WaxType.HARD, true)
        )
        val goals = listOf(UserStatGoal("Critical Power", 1, false))

        val res = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = applied,
            goals = goals,
            ownedStatValues = mapOf("Critical Power" to 4.0),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, res.status)
        assertEquals(WaxType.SWIRLED, res.nextRecommendedWax)
    }

    @Test
    fun testEverySingleBeequipAcrossAllSituations() {
        val all41Ids = listOf(
            "bubble_light", "thumbtack", "reindeer_antlers", "warm_scarf", "toy_drum",
            "smiley_sticker", "bang_snap", "sweatband", "pinecone", "bottle_cap",
            "paper_angel", "whistle", "electric_candle", "thimble", "festive_wreath",
            "snow_tiara", "paperclip", "lei", "elf_cap", "lump_of_coal",
            "single_mitten", "bandage", "beesmas_top", "peppermint_antennas", "snowglobe",
            "charm_bracelet", "kazoo", "icicles", "beesmas_tree_hat", "toy_horn",
            "pink_shades", "bead_lizard", "camo_bandana", "beret", "poinsettia",
            "autumn_sunhat", "camphor_lip_balm", "candy_ring", "demon_talisman", "pink_eraser",
            "rose_headband"
        )
        assertEquals(41, all41Ids.size)

        all41Ids.forEach { id ->
            val beequip = dummyBeequip(id, id, listOf(BeequipStat("1", "bee_stat", "1", "White Pollen", "1", "2", "5", "10%", "1", "5", "1", "1", "1", false)))

            val baseRes = BeequipOptimizerEngine.optimize(
                beequip = beequip,
                appliedWaxes = emptyList(),
                goals = listOf(UserStatGoal("White Pollen", 1, false)),
                ownedStatValues = emptyMap(),
                ownedTokens = emptyMap(),
                potential = 3,
                useGuideRules = false
            )
            assertNotNull(baseRes.status)

            for (slotCount in 0..5) {
                val appliedWaxes = (1..slotCount).map { slotNum ->
                    AppliedWaxSlot(slotNum, WaxType.HARD, slotNum % 2 == 0)
                }
                val resGuide = BeequipOptimizerEngine.optimize(
                    beequip = beequip,
                    appliedWaxes = appliedWaxes,
                    goals = listOf(UserStatGoal("White Pollen", 1, false)),
                    ownedStatValues = mapOf(
                        "Honey At Hive" to 4.0,
                        "White Pollen" to 4.0,
                        "White Field Capacity" to 10.0,
                        "Critical Power" to 6.0
                    ),
                    ownedTokens = mapOf("Honey Mark" to true, "+Pool: Bomb+" to true, "Token Link" to true),
                    potential = 4,
                    useGuideRules = true
                )
                assertNotNull(resGuide.status)
                assertNotNull(resGuide.explanation)
            }
        }
    }

    @Test
    fun testOracleVerificationMatrix() {
        val candyRing = dummyBeequip("candy_ring", "Candy Ring")
        val res1 = BeequipOptimizerEngine.optimize(candyRing, emptyList(), listOf(UserStatGoal("Honey At Hive", 1, false)), mapOf("Honey At Hive" to 2.0), emptyMap(), 4, true)
        assertEquals(WaxType.CAUSTIC, res1.nextRecommendedWax)

        val sunhat = dummyBeequip("autumn_sunhat", "Autumn Sunhat")
        val res2 = BeequipOptimizerEngine.optimize(sunhat, emptyList(), listOf(UserStatGoal("White Pollen", 1, false)), mapOf("White Pollen" to 2.0, "White Field Capacity" to 5.0), emptyMap(), 4, true)
        assertEquals(WaxType.CAUSTIC, res2.nextRecommendedWax)

        val bangSnap = dummyBeequip("bang_snap", "Bang Snap")
        val res3 = BeequipOptimizerEngine.optimize(bangSnap, listOf(AppliedWaxSlot(1, WaxType.CAUSTIC, true)), listOf(UserStatGoal("Bomb Pollen", 1, false)), emptyMap(), mapOf("+Pool: Bomb+" to true), 4, true)
        assertEquals(WaxType.SOFT, res3.nextRecommendedWax)

        val beesmasTop = dummyBeequip("beesmas_top", "Beesmas Top")
        val res4 = BeequipOptimizerEngine.optimize(beesmasTop, listOf(AppliedWaxSlot(1, WaxType.HARD, true), AppliedWaxSlot(2, WaxType.HARD, true), AppliedWaxSlot(3, WaxType.HARD, true)), listOf(UserStatGoal("Critical Power", 1, false)), mapOf("Critical Power" to 4.0), emptyMap(), 4, true)
        assertEquals(WaxType.SWIRLED, res4.nextRecommendedWax)
    }

    @Test
    fun testVerifyEveryBeequipHasExplicitStatus() {
        val excluded = setOf("bottle_cap", "camo_bandana", "electric_candle", "pink_eraser", "thimble", "warm_scarf")
        val noGuide = setOf("beesmas_tree_hat", "lump_of_coal")

        val all41Ids = listOf(
            "bubble_light", "thumbtack", "reindeer_antlers", "warm_scarf", "toy_drum",
            "smiley_sticker", "bang_snap", "sweatband", "pinecone", "bottle_cap",
            "paper_angel", "whistle", "electric_candle", "thimble", "festive_wreath",
            "snow_tiara", "paperclip", "lei", "elf_cap", "lump_of_coal",
            "single_mitten", "bandage", "beesmas_top", "peppermint_antennas", "snowglobe",
            "charm_bracelet", "kazoo", "icicles", "beesmas_tree_hat", "toy_horn",
            "pink_shades", "bead_lizard", "camo_bandana", "beret", "poinsettia",
            "autumn_sunhat", "camphor_lip_balm", "candy_ring", "demon_talisman", "pink_eraser",
            "rose_headband"
        )

        val fullStatsMap = mapOf(
            "Honey At Hive" to 4.0,
            "hive_bonus_%Honey At Hive" to 4.0,
            "hive_bonus_%Honey Per Goo" to 4.0,
            "hive_bonus_%White Pollen" to 4.0,
            "hive_bonus_%Red Pollen" to 5.0,
            "hive_bonus_%Blue Capacity" to 5.0,
            "hive_bonus_%White Field Capacity" to 15.0,
            "hive_bonus_%Critical Power" to 6.0,
            "hive_bonus_%Bee Movespeed" to 2.0,
            "hive_bonus_%Bee Ability Pollen" to 2.0,
            "hive_bonus_%Ability Rate" to 3.0,
            "hive_bonus_%Super-Crit Power" to 4.0,
            "hive_bonus_%Super-Crit Chance" to 4.0,
            "hive_bonus_%Pine Tree Capacity" to 16.0,
            "hive_bonus_%Capacity" to 5.0,
            "hive_bonus_%Red Bee Attack" to 3.0,
            "hive_bonus_xBee Attack" to 1.0,
            "bee_stat_%Convert Amount" to 60.0,
            "bee_stat_%Mark Duration" to 8.0,
            "bee_stat_%Ability Rate" to 3.0,
            "hive_bonus_%Monster Resp. Time" to 2.0
        )
        val fullTokensMap = mapOf(
            "Honey Mark" to true,
            "+Pool: Bomb+" to true,
            "Melody" to true,
            "Inferno" to true,
            "Token Link" to true,
            "Focus" to true,
            "Bee Attack" to true,
            "Red Boost" to true,
            "Blue Boost" to true
        )

        all41Ids.forEach { id ->
            val beequip = dummyBeequip(id, id)
            val res = BeequipOptimizerEngine.optimize(
                beequip = beequip,
                appliedWaxes = emptyList(),
                goals = listOf(UserStatGoal("Pollen", 1, false)),
                ownedStatValues = fullStatsMap,
                ownedTokens = fullTokensMap,
                potential = 4,
                useGuideRules = true,
                strategyChoice = "capacity",
                thumbtackPreference = "caustic"
            )
            when {
                excluded.contains(id) -> assertEquals("Beequip $id should be EXCLUDED", OptimizationStatus.EXCLUDED, res.status)
                noGuide.contains(id) -> assertEquals("Beequip $id should be UNVERIFIED", OptimizationStatus.UNVERIFIED, res.status)
                else -> assertEquals("Beequip $id should be VERIFIED in guide mode", OptimizationStatus.VERIFIED, res.status)
            }
        }
    }

    @Test
    fun testBaseModeRespectsTargetValueAndAllowsCustomExcludedBeequips() {
        val bottleCap = dummyBeequip(
            "bottle_cap",
            "Bottlecap",
            listOf(BeequipStat("1", "bee_stat", "1", "Bee Pollen", "1", "3", "6", "10%", "1", "5", "1", "1", "1", false))
        )

        // Already at target -> stop waxing
        val alreadyReached = BeequipOptimizerEngine.optimize(
            beequip = bottleCap,
            appliedWaxes = emptyList(),
            goals = listOf(UserStatGoal("Bee Pollen", 1, false, targetValue = 4.0)),
            ownedStatValues = mapOf("Bee Pollen" to 4.0),
            potential = 3,
            useGuideRules = false
        )
        assertEquals(OptimizationStatus.VERIFIED, alreadyReached.status)
        assertNull(alreadyReached.nextRecommendedWax)

        // Small gap <= 1.0 -> Soft Wax
        val smallGap = BeequipOptimizerEngine.optimize(
            beequip = bottleCap,
            appliedWaxes = emptyList(),
            goals = listOf(UserStatGoal("Bee Pollen", 1, false, targetValue = 4.0)),
            ownedStatValues = mapOf("Bee Pollen" to 3.0),
            potential = 3,
            useGuideRules = false
        )
        assertEquals(OptimizationStatus.VERIFIED, smallGap.status)
        assertEquals(WaxType.SOFT, smallGap.nextRecommendedWax)

        // Larger gap -> Hard Wax
        val largerGap = BeequipOptimizerEngine.optimize(
            beequip = bottleCap,
            appliedWaxes = emptyList(),
            goals = listOf(UserStatGoal("Bee Pollen", 1, false, targetValue = 6.0)),
            ownedStatValues = mapOf("Bee Pollen" to 2.0),
            potential = 3,
            useGuideRules = false
        )
        assertEquals(OptimizationStatus.VERIFIED, largerGap.status)
        assertEquals(WaxType.HARD, largerGap.nextRecommendedWax)
    }

    @Test
    fun testAll33GuideBeequipsWithExactJsonKeysAcrossCases() {
        fun slot(n: Int, w: WaxType, ok: Boolean = true) = AppliedWaxSlot(n, w, ok)
        val hard3 = listOf(slot(1, WaxType.HARD, true), slot(2, WaxType.HARD, true), slot(3, WaxType.HARD, false))
        val hard4 = hard3 + slot(4, WaxType.HARD, true)
        val caustic1 = listOf(slot(1, WaxType.CAUSTIC, true))
        val dummyGoal = listOf(UserStatGoal("Guide", 1, false))

        fun runGuide(
            id: String,
            applied: List<AppliedWaxSlot> = emptyList(),
            stats: Map<String, Double?> = emptyMap(),
            tokens: Map<String, Boolean> = emptyMap(),
            pot: Int = 4,
            strategy: String? = "capacity",
            thumbtackPref: String? = "caustic"
        ) = BeequipOptimizerEngine.optimize(
            beequip = dummyBeequip(id, id),
            appliedWaxes = applied,
            goals = dummyGoal,
            ownedStatValues = stats,
            ownedTokens = tokens,
            potential = pot,
            useGuideRules = true,
            strategyChoice = strategy,
            thumbtackPreference = thumbtackPref
        )

        // 1. Autumn Sunhat (slots 1-5)
        assertEquals(WaxType.CAUSTIC, runGuide("autumn_sunhat", emptyList(), mapOf("hive_bonus_%White Pollen" to 0.0, "hive_bonus_%White Field Capacity" to 0.0)).nextRecommendedWax)
        assertEquals(WaxType.CAUSTIC, runGuide("autumn_sunhat", emptyList()).nextRecommendedWax)
        assertEquals(WaxType.CAUSTIC, runGuide("autumn_sunhat", emptyList(), mapOf("hive_bonus_%White Pollen" to 2.0, "hive_bonus_%White Field Capacity" to 8.0)).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("autumn_sunhat", caustic1, mapOf("hive_bonus_%White Pollen" to 4.0, "hive_bonus_%White Field Capacity" to 5.0)).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("autumn_sunhat", hard3, mapOf("hive_bonus_%White Pollen" to 2.0, "hive_bonus_%White Field Capacity" to 5.0)).nextRecommendedWax)

        // 2. Bandage (Bee Attack hive bonus vs bee_stat isolation)
        assertEquals(WaxType.CAUSTIC, runGuide("bandage").nextRecommendedWax)
        assertEquals(WaxType.CAUSTIC, runGuide("bandage", listOf(slot(1, WaxType.HARD, true))).nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("bandage", caustic1, mapOf("bee_stat_%Bee Attack" to 5.0, "bee_stat_+Bee Attack" to 1.0, "hive_bonus_xBee Attack" to 0.0)).nextRecommendedWax)
        assertNull(runGuide("bandage", caustic1, mapOf("hive_bonus_xBee Attack" to 1.01)).nextRecommendedWax)

        // 3. Bang Snap (+Pool: Bomb [36] vs +Pool: Bomb+ [37])
        assertEquals(WaxType.CAUSTIC, runGuide("bang_snap").nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("bang_snap", caustic1, tokens = mapOf("+Pool: Bomb [36]" to true)).nextRecommendedWax)
        assertEquals(WaxType.SOFT, runGuide("bang_snap", caustic1, tokens = mapOf("+Pool: Bomb+ [37]" to true)).nextRecommendedWax)

        // 4. Bead Lizard (+Token Link)
        assertEquals(WaxType.CAUSTIC, runGuide("bead_lizard").nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("bead_lizard", caustic1).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("bead_lizard", caustic1, tokens = mapOf("+Token Link" to true)).nextRecommendedWax)

        // 5. Beesmas Top (slots 1-5)
        assertEquals(WaxType.HARD, runGuide("beesmas_top", emptyList(), mapOf("hive_bonus_%Critical Power" to 4.0)).nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("beesmas_top", hard3, mapOf("hive_bonus_%Critical Power" to 5.0)).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("beesmas_top", hard3, mapOf("hive_bonus_%Critical Power" to 6.0)).nextRecommendedWax)
        assertNull(runGuide("beesmas_top", listOf(slot(1, WaxType.HARD, false), slot(2, WaxType.HARD, false), slot(3, WaxType.HARD, false), slot(4, WaxType.HARD, true)), mapOf("hive_bonus_%Critical Power" to 4.0)).nextRecommendedWax)

        // 6. Beret (%Blue Capacity & +Blue Boost)
        assertEquals(WaxType.HARD, runGuide("beret", hard3, mapOf("hive_bonus_%Blue Capacity" to 1.0)).nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("beret", hard3, mapOf("hive_bonus_%Blue Capacity" to 0.0)).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("beret", caustic1, mapOf("hive_bonus_%Blue Capacity" to 0.0), mapOf("+Blue Boost" to true)).nextRecommendedWax)

        // 7. Bubble Light (bee_stat_+Bee Movespeed must NOT trigger hive_bonus_%Bee Movespeed)
        assertEquals(WaxType.SWIRLED, runGuide("bubble_light", hard3, mapOf("bee_stat_+Bee Movespeed" to 5.0, "hive_bonus_%Bee Movespeed" to 0.0)).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("bubble_light", hard3, mapOf("hive_bonus_%Bee Movespeed" to 1.0)).nextRecommendedWax)

        // 8. Camphor Lip Balm (%Gold Bubble Pollen & %Bubble Pollen)
        assertEquals(WaxType.CAUSTIC, runGuide("camphor_lip_balm").nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("camphor_lip_balm", caustic1, mapOf("hive_bonus_%Gold Bubble Pollen" to 5.0, "hive_bonus_%Bubble Pollen" to 10.0), pot = 4).nextRecommendedWax)

        // 9. Candy Ring (slots 1-5)
        assertEquals(WaxType.CAUSTIC, runGuide("candy_ring", emptyList(), mapOf("hive_bonus_%Honey At Hive" to 3.0)).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("candy_ring", emptyList(), mapOf("hive_bonus_%Honey At Hive" to 4.0)).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("candy_ring", listOf(slot(1, WaxType.HARD, false)), mapOf("hive_bonus_%Honey At Hive" to 2.0, "hive_bonus_xHoney From Tokens" to 1.01)).nextRecommendedWax)
        assertNull(runGuide("candy_ring", hard4, mapOf("hive_bonus_%Honey At Hive" to 5.0, "hive_bonus_%Honey Per Goo" to 2.0), pot = 5).nextRecommendedWax)

        // 10. Charm Bracelet (+Melody)
        assertEquals(WaxType.CAUSTIC, runGuide("charm_bracelet").nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("charm_bracelet", caustic1).nextRecommendedWax)
        assertNull(runGuide("charm_bracelet", caustic1, tokens = mapOf("+Melody" to true)).nextRecommendedWax)

        // 11. Demon Talisman (+Inferno or 4+ Super-Crit Power)
        assertEquals(WaxType.CAUSTIC, runGuide("demon_talisman").nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("demon_talisman", caustic1, mapOf("hive_bonus_%Super-Crit Power" to 3.0)).nextRecommendedWax)
        assertNull(runGuide("demon_talisman", caustic1, mapOf("hive_bonus_%Super-Crit Power" to 4.0)).nextRecommendedWax)
        assertNull(runGuide("demon_talisman", caustic1, tokens = mapOf("+Inferno" to true)).nextRecommendedWax)

        // 12. Elf Cap (slots 4 & 5)
        assertEquals(WaxType.HARD, runGuide("elf_cap", hard3, mapOf("hive_bonus_%Honey At Hive" to 2.0)).nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("elf_cap", hard3, mapOf("hive_bonus_%Honey At Hive" to 1.0)).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("elf_cap", hard4, mapOf("hive_bonus_%Honey At Hive" to 3.0)).nextRecommendedWax)

        // 13. Festive Wreath (8+ MD, 1+ AR, 4+ Pot -> Hard x5; else Caustic/Swirl/Caustic)
        assertEquals(WaxType.HARD, runGuide("festive_wreath", emptyList(), mapOf("bee_stat_%Mark Duration" to 8.0, "bee_stat_%Ability Rate" to 1.0), pot = 4).nextRecommendedWax)
        assertEquals(WaxType.CAUSTIC, runGuide("festive_wreath", emptyList(), mapOf("bee_stat_%Mark Duration" to 6.0, "bee_stat_%Ability Rate" to 1.0), pot = 4).nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("festive_wreath", caustic1, mapOf("hive_bonus_%Honey At Hive" to 0.0), pot = 4).nextRecommendedWax)
        assertEquals(WaxType.CAUSTIC, runGuide("festive_wreath", caustic1, mapOf("hive_bonus_%Honey At Hive" to 2.0), pot = 4).nextRecommendedWax)

        // 14. Icicles (%Monster Resp. Time)
        assertEquals(WaxType.HARD, runGuide("icicles", hard3, mapOf("hive_bonus_%Monster Resp. Time" to 1.0)).nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("icicles", hard3, mapOf("hive_bonus_%Monster Resp. Time" to 0.0)).nextRecommendedWax)

        // 15. Kazoo (1 SCP = 1.8 CP)
        assertEquals(WaxType.CAUSTIC, runGuide("kazoo").nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("kazoo", caustic1, mapOf("hive_bonus_%Super-Crit Power" to 2.0), pot = 3).nextRecommendedWax) // 3.6 >= 2.1
        assertEquals(WaxType.SWIRLED, runGuide("kazoo", caustic1, mapOf("hive_bonus_%Critical Power" to 2.0), pot = 5).nextRecommendedWax)
        assertEquals(WaxType.CAUSTIC, runGuide("kazoo", caustic1, mapOf("hive_bonus_%Critical Power" to 2.0), pot = 4).nextRecommendedWax)

        // 16. Lei (+Pool: Boost [82])
        assertEquals(WaxType.CAUSTIC, runGuide("lei").nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("lei", caustic1).nextRecommendedWax)
        assertNull(runGuide("lei", caustic1, tokens = mapOf("+Pool: Boost [82]" to true)).nextRecommendedWax)

        // 17. Paper Angel (1 TL = 0.5 BAP only when TL >= 4)
        assertEquals(WaxType.SWIRLED, runGuide("paper_angel", hard3, mapOf("hive_bonus_%Token Lifespan" to 3.0)).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("paper_angel", hard3, mapOf("hive_bonus_%Token Lifespan" to 4.0)).nextRecommendedWax)

        // 18. Paperclip (Token Link or 1.5+ effective BAP)
        assertEquals(WaxType.CAUSTIC, runGuide("paperclip").nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("paperclip", caustic1, mapOf("hive_bonus_%Token Lifespan" to 3.0)).nextRecommendedWax) // 1.5 effective BAP
        assertEquals(WaxType.SWIRLED, runGuide("paperclip", caustic1, mapOf("hive_bonus_%Bee Ability Pollen" to 1.0)).nextRecommendedWax)

        // 19. Peppermint Antennas (isolation: bee_stat_%Ability rate = 2.0 must NOT count as hive_bonus_%Ability Rate)
        assertEquals(WaxType.SWIRLED, runGuide("peppermint_antennas", hard3, mapOf("bee_stat_%Ability rate" to 2.0)).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("peppermint_antennas", hard3, mapOf("bee_stat_%Ability rate" to 3.0)).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("peppermint_antennas", hard3, mapOf("hive_bonus_%Ability Rate" to 1.0)).nextRecommendedWax)

        // 20. Pinecone (%Pine Tree Capacity)
        assertEquals(WaxType.HARD, runGuide("pinecone", hard3, mapOf("hive_bonus_%Pine Tree Capacity" to 16.0)).nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("pinecone", hard3, mapOf("hive_bonus_%Pine Tree Capacity" to 15.0)).nextRecommendedWax)

        // 21. Pink Shades (bee_stat_%Super-Crit Chance must NOT fake Caustic hive_bonus_%Super-Crit Chance!)
        assertEquals(WaxType.CAUSTIC, runGuide("pink_shades").nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("pink_shades", caustic1, mapOf("bee_stat_%Super-Crit Chance" to 12.0), pot = 4).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("pink_shades", caustic1, mapOf("hive_bonus_%Super-Crit Chance" to 1.0), pot = 3).nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("pink_shades", caustic1, mapOf("hive_bonus_%Super-Crit Chance" to 1.0), pot = 4).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("pink_shades", caustic1, mapOf("hive_bonus_%Super-Crit Chance" to 1.0, "hive_bonus_%Super-Crit Power" to 3.0), pot = 5).nextRecommendedWax)

        // 22. Poinsettia (1.5 Bee Gather Pollen = 1 Red Pollen)
        assertEquals(WaxType.HARD, runGuide("poinsettia", hard3, mapOf("hive_bonus_%Red Pollen" to 3.0, "hive_bonus_%Bee Gather Pollen" to 3.0)).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("poinsettia", hard4, mapOf("hive_bonus_%Red Pollen" to 6.0)).nextRecommendedWax)
        assertNull(runGuide("poinsettia", hard4, mapOf("hive_bonus_%Red Pollen" to 5.0)).nextRecommendedWax)

        // 23. Reindeer Antlers (Capacity route + Baby Love route)
        assertEquals(WaxType.HARD, runGuide("reindeer_antlers", hard3, mapOf("hive_bonus_%Capacity" to 2.0), strategy = "capacity").nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("reindeer_antlers", hard3, mapOf("hive_bonus_%Capacity" to 1.0), strategy = "capacity").nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("reindeer_antlers", caustic1, mapOf("hive_bonus_%Capacity" to 1.0), strategy = "baby_love").nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("reindeer_antlers", caustic1, mapOf("hive_bonus_%Capacity" to 1.0), tokens = mapOf("+Baby Love" to true), strategy = "baby_love").nextRecommendedWax)

        // 24. Rose Headband (slots 1-5)
        assertEquals(WaxType.CAUSTIC, runGuide("rose_headband", emptyList(), mapOf("bee_stat_%Convert Amount" to 54.0)).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("rose_headband", emptyList(), mapOf("bee_stat_%Convert Amount" to 55.0)).nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("rose_headband", caustic1, mapOf("bee_stat_%Convert Amount" to 54.0)).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("rose_headband", hard4, mapOf("bee_stat_%Convert Amount" to 50.0, "hive_bonus_%Bee Attack" to 1.0)).nextRecommendedWax)

        // 25. Single Mitten
        assertEquals(WaxType.HARD, runGuide("single_mitten", hard3, mapOf("hive_bonus_%Red Pollen" to 4.0)).nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("single_mitten", hard3, mapOf("hive_bonus_%Red Pollen" to 3.0)).nextRecommendedWax)

        // 26. Smiley Sticker
        assertEquals(WaxType.CAUSTIC, runGuide("smiley_sticker").nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("smiley_sticker", caustic1, tokens = mapOf("+Honey Mark" to true)).nextRecommendedWax)

        // 27. Snowglobe (bee_stat_%Ability rate)
        assertEquals(WaxType.SWIRLED, runGuide("snowglobe", hard3, mapOf("bee_stat_%Ability rate" to 0.0)).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("snowglobe", hard3, mapOf("bee_stat_%Ability rate" to 1.0)).nextRecommendedWax)

        // 28. Snow Tiara (%Blue Capacity)
        assertEquals(WaxType.SWIRLED, runGuide("snow_tiara", hard3, mapOf("hive_bonus_%Blue Capacity" to 4.0), pot = 4).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("snow_tiara", hard3, mapOf("hive_bonus_%Blue Capacity" to 4.5), pot = 4).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("snow_tiara", hard3, mapOf("hive_bonus_%Blue Capacity" to 2.0), pot = 3).nextRecommendedWax)

        // 29. Sweatband (%Red Gather Amt. + 2 * Red Pollen)
        assertEquals(WaxType.HARD, runGuide("sweatband", hard3, mapOf("bee_stat_%Red Gather Amt." to 19.0, "hive_bonus_%Red Pollen" to 2.0)).nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("sweatband", hard3, mapOf("bee_stat_%Red Gather Amt." to 18.0, "hive_bonus_%Red Pollen" to 2.0)).nextRecommendedWax)

        // 30. Thumbtack (isolation: bee_stat_%Bee Attack must NOT trigger hive_bonus_%Bee Attack)
        assertEquals(WaxType.CAUSTIC, runGuide("thumbtack", emptyList(), mapOf("hive_bonus_%Red Bee Attack" to 3.0), pot = 3).nextRecommendedWax)
        assertEquals(WaxType.CAUSTIC, runGuide("thumbtack", emptyList(), mapOf("hive_bonus_%Red Bee Attack" to 2.0), pot = 5).nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("thumbtack", caustic1, mapOf("hive_bonus_%Red Bee Attack" to 2.0, "hive_bonus_%Bee Attack" to 0.0, "bee_stat_%Bee Attack" to 5.0), pot = 5).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("thumbtack", caustic1, mapOf("hive_bonus_%Red Bee Attack" to 2.0, "hive_bonus_%Bee Attack" to 1.0), pot = 5).nextRecommendedWax)
        assertEquals(WaxType.HARD, runGuide("thumbtack", emptyList(), mapOf("hive_bonus_%Red Bee Attack" to 2.0), pot = 4).nextRecommendedWax)

        // 31. Toy Drum
        assertEquals(WaxType.HARD, runGuide("toy_drum", hard3, mapOf("hive_bonus_%Bee Ability Pollen" to 2.0)).nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("toy_drum", hard3, mapOf("hive_bonus_%Bee Ability Pollen" to 1.0)).nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("toy_drum", hard4, mapOf("hive_bonus_%Bee Ability Pollen" to 2.0), pot = 5).nextRecommendedWax)
        val hard1Success3Fails = listOf(slot(1, WaxType.HARD, true), slot(2, WaxType.HARD, false), slot(3, WaxType.HARD, false), slot(4, WaxType.HARD, false))
        assertNull(runGuide("toy_drum", hard1Success3Fails, mapOf("hive_bonus_%Bee Ability Pollen" to 2.0), pot = 5).nextRecommendedWax)

        // 32. Toy Horn
        assertEquals(WaxType.HARD, runGuide("toy_horn", hard3, mapOf("hive_bonus_%Bee Ability Pollen" to 1.0)).nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("toy_horn", hard3, mapOf("hive_bonus_%Bee Ability Pollen" to 0.0)).nextRecommendedWax)

        // 33. Whistle (stop & star thresholds)
        assertEquals(WaxType.CAUSTIC, runGuide("whistle").nextRecommendedWax)
        assertNull(runGuide("whistle", caustic1, tokens = mapOf("+Melody" to true), pot = 5).nextRecommendedWax)
        assertNull(runGuide("whistle", caustic1, mapOf("hive_bonus_%Super-Crit Power" to 2.0, "hive_bonus_%Bee Movespeed" to 1.0), pot = 5).nextRecommendedWax)
        assertNull(runGuide("whistle", caustic1, mapOf("hive_bonus_%Bee Movespeed" to 1.0), pot = 2).nextRecommendedWax)
        assertEquals(WaxType.SWIRLED, runGuide("whistle", caustic1, mapOf("hive_bonus_%Bee Movespeed" to 1.0), pot = 3).nextRecommendedWax)
        assertNull(runGuide("whistle", caustic1 + slot(2, WaxType.SWIRLED) + slot(3, WaxType.SWIRLED) + slot(4, WaxType.SWIRLED), mapOf("hive_bonus_%Bee Movespeed" to 1.0), pot = 3).nextRecommendedWax)
    }
}
