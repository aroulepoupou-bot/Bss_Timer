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

        val resSwirl = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = emptyList(),
            goals = goals,
            ownedStatValues = mapOf("White Pollen" to 2.0, "White Field Capacity" to 5.0),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, resSwirl.status)
        assertEquals(WaxType.SWIRLED, resSwirl.nextRecommendedWax)

        val resHard = BeequipOptimizerEngine.optimize(
            beequip = beequip,
            appliedWaxes = emptyList(),
            goals = goals,
            ownedStatValues = mapOf("White Pollen" to 4.0, "White Field Capacity" to 5.0),
            ownedTokens = emptyMap(),
            potential = 4,
            useGuideRules = true
        )
        assertEquals(OptimizationStatus.VERIFIED, resHard.status)
        assertEquals(WaxType.HARD, resHard.nextRecommendedWax)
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
        assertEquals(WaxType.SWIRLED, res2.nextRecommendedWax)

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
        val noGuide = setOf("beesmas_tree_hat")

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
            "Honey Per Goo" to 4.0,
            "White Pollen" to 4.0,
            "Red Pollen" to 5.0,
            "Blue Field Capacity" to 5.0,
            "White Field Capacity" to 15.0,
            "Critical Power" to 6.0,
            "Bee Movespeed" to 2.0,
            "Bee Ability Pollen" to 2.0,
            "Bee Ability Rate" to 3.0,
            "Super Crit Power" to 4.0,
            "Super Crit Chance" to 4.0,
            "Gather Bee Pollen" to 6.0,
            "Bee Pollen" to 20.0,
            "Pine Tree Capacity" to 16.0,
            "Convert Amount" to 60.0,
            "Monster Respawn Time" to 2.0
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
                useGuideRules = true
            )
            when {
                excluded.contains(id) -> assertEquals("Beequip $id should be EXCLUDED", OptimizationStatus.EXCLUDED, res.status)
                noGuide.contains(id) -> assertEquals("Beequip $id should be UNVERIFIED", OptimizationStatus.UNVERIFIED, res.status)
                else -> assertEquals("Beequip $id should be VERIFIED in guide mode", OptimizationStatus.VERIFIED, res.status)
            }
        }
    }
}
