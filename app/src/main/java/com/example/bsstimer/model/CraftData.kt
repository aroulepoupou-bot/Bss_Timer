package com.example.bsstimer.model

import java.util.Locale

data class CraftItem(
    val name: String,
    val category: String,
    val ingredients: List<Pair<String, Long>>
)

fun formatHoney(amount: Long): String {
    return when {
        amount >= 1_000_000_000_000_000_000L -> String.format(Locale.getDefault(), "%.2fQn", amount / 1_000_000_000_000_000_000.0).replace(".00", "")
        amount >= 1_000_000_000_000_000L -> String.format(Locale.getDefault(), "%.2fQd", amount / 1_000_000_000_000_000.0).replace(".00", "")
        amount >= 1_000_000_000_000L -> String.format(Locale.getDefault(), "%.1fT", amount / 1_000_000_000_000.0).replace(".0", "")
        amount >= 1_000_000_000L -> String.format(Locale.getDefault(), "%.1fB", amount / 1_000_000_000.0).replace(".0", "")
        amount >= 1_000_000L -> String.format(Locale.getDefault(), "%.1fM", amount / 1_000_000.0).replace(".0", "")
        else -> String.format(Locale.getDefault(), "%,d", amount)
    }
}

fun formatNumber(amount: Long): String {
    return String.format(Locale.getDefault(), "%,d", amount)
}

fun parseHoneyOrLong(input: String): Long {
    val clean = input.trim().uppercase(Locale.getDefault())
    if (clean.isEmpty()) return 0L
    val rawLong = clean.toLongOrNull()
    if (rawLong != null) return rawLong

    return try {
        when {
            clean.endsWith("T") -> (clean.dropLast(1).trim().toDouble() * 1_000_000_000_000.0).toLong()
            clean.endsWith("B") -> (clean.dropLast(1).trim().toDouble() * 1_000_000_000.0).toLong()
            clean.endsWith("M") -> (clean.dropLast(1).trim().toDouble() * 1_000_000.0).toLong()
            clean.endsWith("K") -> (clean.dropLast(1).trim().toDouble() * 1_000.0).toLong()
            else -> clean.filter { it.isDigit() }.toLongOrNull() ?: 0L
        }
    } catch (e: Exception) {
        0L
    }
}

val blenderSubRecipes = mapOf(
    "Red Extract" to listOf("Strawberry" to 50L, "Royal Jelly" to 10L),
    "Blue Extract" to listOf("Blueberry" to 50L, "Royal Jelly" to 10L),
    "Enzymes" to listOf("Pineapple" to 50L, "Royal Jelly" to 10L),
    "Oil" to listOf("Sunflower Seed" to 50L, "Royal Jelly" to 10L),
    "Glue" to listOf("Gumdrops" to 50L, "Royal Jelly" to 10L),
    "Gumdrops" to listOf("Pineapple" to 3L, "Strawberry" to 3L, "Blueberry" to 3L),
    "Tropical Drink" to listOf("Coconut" to 10L, "Enzymes" to 2L, "Oil" to 2L),
    "Moon Charm" to listOf("Pineapple" to 5L, "Gumdrops" to 5L, "Royal Jelly" to 1L),
    "Glitter" to listOf("Moon Charm" to 25L, "Magic Bean" to 1L),
    "Star Jelly" to listOf("Royal Jelly" to 100L, "Glitter" to 3L),
    "Purple Potion" to listOf("Neonberry" to 3L, "Red Extract" to 3L, "Blue Extract" to 3L, "Glue" to 3L),
    "Soft Wax" to listOf("Honeysuckle" to 5L, "Oil" to 1L, "Enzymes" to 1L, "Royal Jelly" to 10L),
    "Hard Wax" to listOf("Soft Wax" to 3L, "Enzymes" to 3L, "Bitterberry" to 33L, "Royal Jelly" to 33L),
    "Swirled Wax" to listOf("Hard Wax" to 3L, "Soft Wax" to 9L, "Purple Potion" to 6L, "Royal Jelly" to 3333L),
    "Caustic Wax" to listOf("Hard Wax" to 5L, "Enzymes" to 5L, "Neonberry" to 25L, "Royal Jelly" to 5252L),
    "Field Dice" to listOf("Soft Wax" to 1L, "Whirligig" to 1L, "Red Extract" to 1L, "Blue Extract" to 1L),
    "Smooth Dice" to listOf("Field Dice" to 3L, "Soft Wax" to 3L, "Whirligig" to 3L, "Oil" to 3L),
    "Loaded Dice" to listOf("Smooth Dice" to 3L, "Hard Wax" to 3L, "Oil" to 3L, "Glue" to 1L),
    "Super Smoothie" to listOf("Neonberry" to 3L, "Star Jelly" to 3L, "Purple Potion" to 3L, "Tropical Drink" to 6L),
    "Turpentine" to listOf("Super Smoothie" to 10L, "Caustic Wax" to 10L, "Star Jelly" to 100L, "Honeysuckle" to 1000L)
)

val bssCraftItems = listOf(
    // Tools
    CraftItem("Petal Wand", "Tools", listOf("Honey" to 1500000000L, "Spirit Petal" to 1L, "Star Jelly" to 10L, "Glitter" to 25L, "Enzymes" to 75L)),
    CraftItem("Tide Popper", "Tools", listOf("Honey" to 2500000000000L, "Blue Extract" to 1500L, "Stinger" to 150L, "Tropical Drink" to 150L, "Swirled Wax" to 75L, "Super Smoothie" to 50L, "Comforting Vial" to 3L)),
    CraftItem("Dark Scythe", "Tools", listOf("Honey" to 2500000000000L, "Red Extract" to 1500L, "Stinger" to 150L, "Hard Wax" to 100L, "Caustic Wax" to 50L, "Super Smoothie" to 50L, "Invigorating Vial" to 3L)),
    CraftItem("Gummyballer", "Tools", listOf("Honey" to 10000000000000L, "Glue" to 1500L, "Gumdrops" to 2000L, "Caustic Wax" to 50L, "Super Smoothie" to 50L, "Turpentine" to 5L, "Satisfying Vial" to 3L)),

    // Bags
    CraftItem("Porcelain Port-O-Hive", "Bags", listOf("Honey" to 250000000L, "Glitter" to 3L, "Soft Wax" to 3L, "Moon Charm" to 10L)),
    CraftItem("Coconut Canister", "Bags", listOf("Honey" to 25000000000L, "Tropical Drink" to 150L, "Coconut" to 250L, "Red Extract" to 150L, "Blue Extract" to 150L, "Refreshing Vial" to 2L)),

    // Belts
    CraftItem("Honeycomb Belt", "Belts", listOf("Honey" to 75000000L, "Enzymes" to 50L, "Glue" to 50L, "Oil" to 25L)),
    CraftItem("Petal Belt", "Belts", listOf("Honey" to 15000000000L, "Star Jelly" to 25L, "Glitter" to 50L, "Glue" to 100L, "Spirit Petal" to 1L)),
    CraftItem("Coconut Belt", "Belts", listOf("Honey" to 7500000000000L, "Coconut" to 500L, "Tropical Drink" to 1500L, "Purple Potion" to 200L, "Hard Wax" to 200L, "Turpentine" to 3L, "Refreshing Vial" to 3L)),

    // Masks
    CraftItem("Honey Mask", "Masks", listOf("Honey" to 100000000L, "Treat" to 9999L, "Oil" to 50L, "Enzymes" to 25L, "Gold Egg" to 5L)),
    CraftItem("Fire Mask", "Masks", listOf("Honey" to 100000000L, "Strawberry" to 500L, "Red Extract" to 50L, "Enzymes" to 25L, "Glue" to 15L)),
    CraftItem("Bubble Mask", "Masks", listOf("Honey" to 100000000L, "Blueberry" to 500L, "Blue Extract" to 50L, "Oil" to 25L, "Glitter" to 15L)),
    CraftItem("Gummy Mask", "Masks", listOf("Honey" to 5000000000L, "Glue" to 250L, "Enzymes" to 100L, "Oil" to 100L, "Glitter" to 100L, "Satisfying Vial" to 1L)),
    CraftItem("Demon Mask", "Masks", listOf("Honey" to 5000000000L, "Stinger" to 500L, "Red Extract" to 250L, "Enzymes" to 150L, "Glue" to 100L, "Invigorating Vial" to 1L)),
    CraftItem("Diamond Mask", "Masks", listOf("Honey" to 5000000000L, "Blue Extract" to 250L, "Oil" to 150L, "Glitter" to 100L, "Diamond Egg" to 5L, "Comforting Vial" to 1L)),

    // Boots
    CraftItem("Coconut Clogs", "Boots", listOf("Honey" to 10000000000L, "Coconut" to 150L, "Tropical Drink" to 50L, "Glue" to 100L, "Oil" to 100L, "Refreshing Vial" to 1L)),
    CraftItem("Gummy Boots", "Boots", listOf("Honey" to 100000000000L, "Glue" to 500L, "Glitter" to 250L, "Red Extract" to 250L, "Blue Extract" to 250L, "Satisfying Vial" to 1L, "Motivating Vial" to 1L)),

    // Guards
    CraftItem("Cobalt Guard", "Guards", listOf("Honey" to 200000000L, "Blue Extract" to 100L, "Stinger" to 100L, "Enzymes" to 50L, "Glitter" to 25L)),
    CraftItem("Crimson Guard", "Guards", listOf("Honey" to 200000000L, "Red Extract" to 100L, "Stinger" to 100L, "Oil" to 50L, "Glitter" to 25L)),

    // Endgame Planters
    CraftItem("Heat-Treated Planter", "Planters", listOf("Honey" to 750000000000L, "Magic Bean" to 75L, "Red Extract" to 750L, "Hard Wax" to 150L, "Swirled Wax" to 25L, "Turpentine" to 1L)),
    CraftItem("Hydroponic Planter", "Planters", listOf("Honey" to 750000000000L, "Magic Bean" to 75L, "Blue Extract" to 750L, "Soft Wax" to 500L, "Caustic Wax" to 25L, "Turpentine" to 1L)),
    CraftItem("Petal Planter", "Planters", listOf("Honey" to 5000000000000L, "Magic Bean" to 100L, "Glitter" to 100L, "Soft Wax" to 250L, "Swirled Wax" to 50L, "Super Smoothie" to 25L)),
    CraftItem("Planter Of Plenty", "Planters", listOf("Honey" to 100000000000000L, "Magic Bean" to 500L, "Super Smoothie" to 100L, "Swirled Wax" to 100L, "Caustic Wax" to 100L, "Turpentine" to 25L)),

    // Materials / Blender Crafts
    CraftItem("Gumdrops", "Materials", listOf("Pineapple" to 3L, "Strawberry" to 3L, "Blueberry" to 3L)),
    CraftItem("Red Extract", "Materials", listOf("Royal Jelly" to 10L, "Strawberry" to 50L)),
    CraftItem("Blue Extract", "Materials", listOf("Royal Jelly" to 10L, "Blueberry" to 50L)),
    CraftItem("Enzymes", "Materials", listOf("Royal Jelly" to 10L, "Pineapple" to 50L)),
    CraftItem("Oil", "Materials", listOf("Royal Jelly" to 10L, "Sunflower Seed" to 50L)),
    CraftItem("Glue", "Materials", listOf("Royal Jelly" to 10L, "Gumdrops" to 50L)),
    CraftItem("Tropical Drink", "Materials", listOf("Coconut" to 10L, "Enzymes" to 2L, "Oil" to 2L)),
    CraftItem("Moon Charm", "Materials", listOf("Royal Jelly" to 1L, "Pineapple" to 5L, "Gumdrops" to 5L)),
    CraftItem("Glitter", "Materials", listOf("Moon Charm" to 25L, "Magic Bean" to 1L)),
    CraftItem("Star Jelly", "Materials", listOf("Royal Jelly" to 100L, "Glitter" to 3L)),
    CraftItem("Purple Potion", "Materials", listOf("Neonberry" to 3L, "Red Extract" to 3L, "Blue Extract" to 3L, "Glue" to 3L)),
    CraftItem("Soft Wax", "Materials", listOf("Honeysuckle" to 5L, "Oil" to 1L, "Enzymes" to 1L, "Royal Jelly" to 10L)),
    CraftItem("Hard Wax", "Materials", listOf("Soft Wax" to 3L, "Enzymes" to 3L, "Bitterberry" to 33L, "Royal Jelly" to 33L)),
    CraftItem("Swirled Wax", "Materials", listOf("Hard Wax" to 3L, "Soft Wax" to 9L, "Purple Potion" to 6L, "Royal Jelly" to 3333L)),
    CraftItem("Caustic Wax", "Materials", listOf("Hard Wax" to 5L, "Enzymes" to 5L, "Neonberry" to 25L, "Royal Jelly" to 5252L)),
    CraftItem("Field Dice", "Materials", listOf("Soft Wax" to 1L, "Whirligig" to 1L, "Red Extract" to 1L, "Blue Extract" to 1L)),
    CraftItem("Smooth Dice", "Materials", listOf("Field Dice" to 3L, "Soft Wax" to 3L, "Whirligig" to 3L, "Oil" to 3L)),
    CraftItem("Loaded Dice", "Materials", listOf("Smooth Dice" to 3L, "Hard Wax" to 3L, "Oil" to 3L, "Glue" to 1L)),
    CraftItem("Super Smoothie", "Materials", listOf("Neonberry" to 3L, "Star Jelly" to 3L, "Purple Potion" to 3L, "Tropical Drink" to 6L)),
    CraftItem("Turpentine", "Materials", listOf("Super Smoothie" to 10L, "Caustic Wax" to 10L, "Star Jelly" to 100L, "Honeysuckle" to 1000L))
)
