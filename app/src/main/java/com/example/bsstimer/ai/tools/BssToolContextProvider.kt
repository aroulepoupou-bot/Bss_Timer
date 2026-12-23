package com.example.bsstimer.ai.tools

import android.content.Context
import com.example.bsstimer.ai.rag.MultilingualSearchHelper
import com.example.bsstimer.data.BeequipRepository
import com.example.bsstimer.model.Beequip
import com.example.bsstimer.model.CraftItem
import com.example.bsstimer.model.WaxType
import com.example.bsstimer.model.blenderSubRecipes
import com.example.bsstimer.model.bssCraftItems
import com.example.bsstimer.model.formatHoney
import com.example.bsstimer.model.formatNumber
import com.example.bsstimer.ui.completeBssTable
import com.example.bsstimer.ui.components.cleanTimerLabel
import com.example.bsstimer.ui.components.formatDurationShort
import com.example.bsstimer.ui.getTimerDetails
import java.math.BigInteger

class BssToolContextProvider internal constructor(
    private val beequipsProvider: () -> List<Beequip>
) {
    constructor(context: Context) : this({
        try {
            BeequipRepository.getBeequips(context)
        } catch (_: Exception) {
            emptyList()
        }
    })

    private val excludedGuideIds = setOf(
        "bottle_cap", "camo_bandana", "electric_candle", "pink_eraser", "thimble", "warm_scarf"
    )
    private val noGuideIds = setOf("beesmas_tree_hat", "lump_of_coal")

    private val craftAliases: Map<String, String> = mapOf(
        "baguette petale" to "Petal Wand",
        "petal wand" to "Petal Wand",
        "tide popper" to "Tide Popper",
        "dark scythe" to "Dark Scythe",
        "faux sombre" to "Dark Scythe",
        "gummyballer" to "Gummyballer",
        "porcelain port o hive" to "Porcelain Port-O-Hive",
        "coconut canister" to "Coconut Canister",
        "sac coco" to "Coconut Canister",
        "honeycomb belt" to "Honeycomb Belt",
        "petal belt" to "Petal Belt",
        "ceinture petale" to "Petal Belt",
        "coconut belt" to "Coconut Belt",
        "ceinture coco" to "Coconut Belt",
        "honey mask" to "Honey Mask",
        "masque miel" to "Honey Mask",
        "fire mask" to "Fire Mask",
        "masque feu" to "Fire Mask",
        "bubble mask" to "Bubble Mask",
        "masque bulle" to "Bubble Mask",
        "gummy mask" to "Gummy Mask",
        "masque gomme" to "Gummy Mask",
        "demon mask" to "Demon Mask",
        "masque demon" to "Demon Mask",
        "diamond mask" to "Diamond Mask",
        "masque diamant" to "Diamond Mask",
        "coconut clogs" to "Coconut Clogs",
        "gummy boots" to "Gummy Boots",
        "bottes gommeuses" to "Gummy Boots",
        "cobalt guard" to "Cobalt Guard",
        "crimson guard" to "Crimson Guard",
        "heat treated planter" to "Heat-Treated Planter",
        "hydroponic planter" to "Hydroponic Planter",
        "petal planter" to "Petal Planter",
        "planteur petale" to "Petal Planter",
        "planter of plenty" to "Planter Of Plenty",
        "planteur de l abondance" to "Planter Of Plenty",
        "pop" to "Planter Of Plenty",
        "cire douce" to "Soft Wax",
        "cire dure" to "Hard Wax",
        "cire tourbillon" to "Swirled Wax",
        "cire tourbillonnee" to "Swirled Wax",
        "cire caustique" to "Caustic Wax",
        "cera caustica" to "Caustic Wax",
        "terebenthine" to "Turpentine",
        "therebentine" to "Turpentine",
        "trementina" to "Turpentine",
        "extrait rouge" to "Red Extract",
        "extrait bleu" to "Blue Extract",
        "colle" to "Glue",
        "paillettes" to "Glitter",
        "super smoothie" to "Super Smoothie"
    )

    private val timerAliases: List<Pair<List<String>, String>> = listOf(
        listOf("coconut crab", "crabe", "cangrejo") to "🦀 Coconut crab",
        listOf("tunnel bear", "ours tunnel", "oso") to "🐻 Tunnel bear",
        listOf("king beetle", "scarabee", "escarabajo") to "🪲 King beetle",
        listOf("commando chick", "commando") to "🐥 Commando chick",
        listOf("stick bug", "stick") to "🪵 Stick",
        listOf("stump snail", "snail", "escargot", "caracol") to "🐌 Snail",
        listOf("glue dispenser", "distributeur colle", "colle") to "🧴 Glue",
        listOf("robo pass") to "🤖 Robo pass",
        listOf("ant pass") to "🐜 Ant pass",
        listOf("royal jelly dispenser") to "👑 Royal jelly",
        listOf("strawberry dispenser") to "🍓 Strawberry",
        listOf("blueberry dispenser") to "🫐 Blueberry",
        listOf("coconut dispenser") to "🥥 Coconut",
        listOf("meteor shower", "meteor", "meteore", "pluie de meteores") to "☄️ Meteor",
        listOf("honey storm", "honeystorm", "tempete de miel") to "🌩️ Honey storm",
        listOf("heat treated planter") to "🔥 Heat-Treated Planter",
        listOf("hydroponic planter") to "💧 Hydroponic Planter",
        listOf("petal planter", "planteur petale") to "🌸 Petal Planter",
        listOf("planter of plenty", "planteur de l abondance") to "🏆 Planter Of Plenty"
    )

    fun extractRelevantToolFacts(userQuery: String): List<String> {
        val norm = MultilingualSearchHelper.normalize(userQuery)
        if (norm.isBlank()) return emptyList()

        val facts = mutableListOf<String>()
        collectCraftFacts(norm, facts)
        collectBondFacts(norm, facts)
        collectBeequipAndWaxFacts(norm, facts)
        collectTimerFacts(norm, facts)
        return facts
    }

    private fun collectCraftFacts(normQuery: String, out: MutableList<String>) {
        val matched = LinkedHashSet<CraftItem>()

        for ((alias, itemName) in craftAliases) {
            if (containsWholeTerm(normQuery, alias)) {
                bssCraftItems.find { it.name.equals(itemName, ignoreCase = true) }?.let { matched.add(it) }
            }
        }

        for (item in bssCraftItems) {
            val itemNorm = MultilingualSearchHelper.normalize(item.name)
            if (itemNorm.length >= 4 && containsWholeTerm(normQuery, itemNorm)) {
                matched.add(item)
            }
        }

        matched.take(3).forEach { item ->
            val ingredientsText = item.ingredients.joinToString(", ") { (name, qty) ->
                val formatted = if (name == "Honey") formatHoney(qty) else formatNumber(qty)
                "$name: $formatted"
            }
            val subDetails = item.ingredients.mapNotNull { (ingName, qty) ->
                val sub = blenderSubRecipes[ingName] ?: return@mapNotNull null
                val recipeStr = sub.joinToString(" + ") { (subName, ratio) ->
                    "${formatNumber(ratio)} $subName"
                }
                "$ingName (x$qty) -> 1 unit = [$recipeStr]"
            }
            val line = buildString {
                append("Craft Recipe [${item.category}] ${item.name}: $ingredientsText.")
                if (subDetails.isNotEmpty()) {
                    append(" Blender sub-recipes: ${subDetails.joinToString("; ")}.")
                }
            }
            out.add(line)
        }
    }

    private fun collectBondFacts(normQuery: String, out: MutableList<String>) {
        val bondKeywords = listOf(
            "bond", "niveau", "niveaux", "nivel", "niveles", "level", "lvl",
            "treat", "treats", "friandise", "bonbon", "amitie"
        )
        if (bondKeywords.none { containsWholeTerm(normQuery, it) }) return

        val numbers = Regex("\\b([1-9]|1[0-9]|2[0-5])\\b")
            .findAll(normQuery)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .distinct()
            .sorted()
            .toList()

        val selectedSteps = if (numbers.isNotEmpty()) {
            val minLvl = numbers.min()
            val maxLvl = numbers.max()
            if (numbers.size == 2 && maxLvl > minLvl) {
                val rangeSteps = completeBssTable.filter { it.level in (minLvl + 1)..maxLvl }
                val singleBeeBase = rangeSteps.fold(BigInteger.ZERO) { acc, step ->
                    acc + BigInteger.valueOf(step.baseCost)
                }
                val fiftyBeesBase = singleBeeBase * BigInteger.valueOf(50L)
                out.add(
                    "Bond Calculator Exact Range (Lv $minLvl -> Lv $maxLvl, 0% Bond Bonus): " +
                        "1 bee base cost = $singleBeeBase Honey (~${formatBigHoney(singleBeeBase)}); " +
                        "50 bees base cost = $fiftyBeesBase Honey (~${formatBigHoney(fiftyBeesBase)}). " +
                        "Formula with Bond Bonus%: cost * (1 - bonus/100)."
                )
            }
            completeBssTable.filter { it.level in numbers }
        } else {
            completeBssTable.filter { it.level in listOf(10, 12, 15, 18, 20, 21, 22, 25) }
        }

        if (selectedSteps.isNotEmpty()) {
            val summary = selectedSteps.joinToString("; ") { step ->
                "Lv ${step.level}: ${step.bondRequired} Bond (${formatHoney(step.baseCost)} Honey base at 0% Bond)"
            }
            out.add("Bond Table (App Bond Calculator, 1 Treat = 10 Bond = 10,000 Honey base): $summary.")
        }
    }

    private fun collectBeequipAndWaxFacts(normQuery: String, out: MutableList<String>) {
        val beequips = beequipsProvider()
        val matchedBeequips = beequips.filter { b ->
            val normName = MultilingualSearchHelper.normalize(b.name)
            val normId = MultilingualSearchHelper.normalize(b.id)
            containsWholeTerm(normQuery, normName) || containsWholeTerm(normQuery, normId)
        }.take(2)

        val waxKeywords = listOf(
            "wax", "waxes", "waxing", "cire", "cires", "cera",
            "caustic", "caustique", "swirl", "swirled", "turpentine", "terebenthine",
            "beequip", "beequips"
        )
        val mentionsWax = waxKeywords.any { containsWholeTerm(normQuery, it) }

        if (mentionsWax || matchedBeequips.isNotEmpty()) {
            val waxSummary = WaxType.entries.joinToString("; ") { it.displayName }
            out.add("Waxing Mechanics (App Waxing Tool, max 5 wax slots per beequip): $waxSummary.")
        }

        matchedBeequips.forEach { beequip ->
            val guideStatus = when (beequip.id) {
                in excludedGuideIds -> "Excluded by official community guide (generally not worth waxing)."
                in noGuideIds -> "No official guide rules (custom stat targeting only)."
                else -> "Supported by official guide rules in Beequip Optimizer."
            }
            val statsSummary = beequip.stats.take(10).joinToString("; ") { s ->
                val range = if (s.minBaseValue != "-" || s.maxBaseValue != "-") {
                    "base ${s.minBaseValue}..${s.maxBaseValue}, max ${s.maxTotalValue}"
                } else {
                    "max ${s.maxTotalValue}"
                }
                val causticFlag = if (s.causticNeeded) ", Caustic required" else ""
                "${s.kind}:${s.statName} ($range$causticFlag)"
            }
            out.add("Beequip Data [${beequip.name}]: $guideStatus Stats: $statsSummary.")
        }
    }

    private fun collectTimerFacts(normQuery: String, out: MutableList<String>) {
        if (containsWholeTerm(normQuery, "puff") || containsWholeTerm(normQuery, "puffshroom")) {
            out.add("Spawn Schedule [Puffshroom]: Spawns every 30 min at :15 and :45 (App alert triggers 5m before at :10 and :40).")
        }
        if (containsWholeTerm(normQuery, "mondo")) {
            out.add("Spawn Schedule [Mondo Chick]: Spawns hourly at :00 (App alert triggers 5m before at :55).")
        }

        val addedTimers = HashSet<String>()
        for ((aliases, timerKey) in timerAliases) {
            if (aliases.any { containsWholeTerm(normQuery, it) } && addedTimers.add(timerKey)) {
                val (durationSec, category) = getTimerDetails(timerKey)
                if (durationSec > 0) {
                    val label = cleanTimerLabel(timerKey)
                    val respawnNote = if (timerKey.contains("King beetle") || timerKey.contains("Coconut crab") ||
                        timerKey.contains("Tunnel bear") || timerKey.contains("Snail") || timerKey.contains("Commando chick")
                    ) {
                        " (reduced by Boss Respawn Reduction % setting)"
                    } else {
                        ""
                    }
                    out.add("App Timer [$category] $label: base cooldown ${formatDurationShort(durationSec)} (${durationSec}s)$respawnNote.")
                }
            }
        }
    }

    private fun containsWholeTerm(normalizedText: String, normalizedTerm: String): Boolean {
        if (normalizedTerm.isBlank()) return false
        return Regex("\\b${Regex.escape(normalizedTerm)}\\b").containsMatchIn(normalizedText)
    }

    private fun formatBigHoney(amount: BigInteger): String {
        val longVal = amount.takeIf { it <= BigInteger.valueOf(Long.MAX_VALUE) }?.toLong()
        if (longVal != null) return formatHoney(longVal)
        val qn = BigInteger.valueOf(1_000_000_000_000_000_000L)
        val wholeQn = amount / qn
        return "${wholeQn}Qn"
    }
}
