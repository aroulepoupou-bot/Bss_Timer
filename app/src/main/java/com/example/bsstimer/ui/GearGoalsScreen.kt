package com.example.bsstimer.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.edit
import com.example.bsstimer.model.*
import com.example.bsstimer.ui.components.*
import com.example.bsstimer.ui.theme.*

@Composable
fun SubCraftNode(
    ingredientName: String,
    requiredQty: Long,
    depth: Int,
    prefs: android.content.SharedPreferences,
    maxDepth: Int = 4,
    onStockChanged: () -> Unit = {}
) {
    var stock by remember(ingredientName) {
        mutableStateOf(prefs.getString("stock_$ingredientName", "0") ?: "0")
    }
    val stockLong = remember(stock) { parseHoneyOrLong(stock) }
    val missing = (requiredQty - stockLong).coerceAtLeast(0L)

    val reqText = if (ingredientName == "Honey") formatHoney(requiredQty) else formatNumber(requiredQty)
    val missText = if (ingredientName == "Honey") formatHoney(missing) else formatNumber(missing)

    val subRecipe = remember(ingredientName) { blenderSubRecipes[ingredientName] }
    var isExpanded by remember(ingredientName, depth) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (depth > 0) {
                    Modifier
                        .padding(start = 10.dp, top = 4.dp, bottom = 2.dp)
                        .background(SurfaceBase.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .padding(start = 10.dp, top = 4.dp, bottom = 4.dp, end = 6.dp)
                } else {
                    Modifier
                }
            )
    ) {
        if (depth == 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = ingredientName,
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (missing > 0L) {
                            "Need $reqText · Missing $missText"
                        } else {
                            "Need $reqText · Ready"
                        },
                        color = if (missing > 0L) StatusDanger else StatusReady,
                        style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                AppTextField(
                    value = stock,
                    onValueChange = { newValue ->
                        stock = newValue
                        prefs.edit { putString("stock_$ingredientName", newValue) }
                        onStockChanged()
                    },
                    label = "Have",
                    placeholder = if (ingredientName == "Honey") "0 / 1.5B" else "0 / 500K",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.width(120.dp)
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ingredientName,
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (missing > 0L) "Missing $missText" else "Ready",
                    color = if (missing > 0L) StatusDanger else StatusReady,
                    style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle).copy(
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }

        if (missing > 0L && subRecipe != null && depth < maxDepth && ingredientName != "Honey") {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                onClick = { isExpanded = !isExpanded },
                shape = RoundedCornerShape(8.dp),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isExpanded) {
                                "Hide blender sub-craft ($missText)"
                            } else {
                                "Blender sub-craft for $missText"
                            },
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (isExpanded) {
                            ChevronDownIcon(tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        } else {
                            ChevronRightIcon(tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        }
                    }

                    if (isExpanded) {
                        Spacer(modifier = Modifier.height(6.dp))
                        subRecipe.forEach { (subName, subRatio) ->
                            SubCraftNode(
                                ingredientName = subName,
                                requiredQty = missing * subRatio,
                                depth = depth + 1,
                                prefs = prefs,
                                maxDepth = maxDepth
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GearGoalsScreen(
    selectedItemName: String?,
    onSelectItem: (String?) -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("bss_craft_stocks", Context.MODE_PRIVATE) }
    var searchQuery by remember { mutableStateOf("") }
    var showInventoryDialog by remember { mutableStateOf(false) }

    if (showInventoryDialog) {
        InventoryDialog(prefs = prefs, onDismiss = { showInventoryDialog = false })
    }

    val selectedItem = remember(selectedItemName) {
        bssCraftItems.find { it.name == selectedItemName }
    }

    if (selectedItem == null) {
        val groupedItems = remember(searchQuery) {
            val filtered = if (searchQuery.isBlank()) {
                bssCraftItems
            } else {
                bssCraftItems.filter {
                    it.name.contains(searchQuery, ignoreCase = true) ||
                        it.category.contains(searchQuery, ignoreCase = true)
                }
            }
            filtered.groupBy { it.category }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "gear_search") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = "Search gear or material",
                        placeholder = "Tide Popper, Gummy Boots...",
                        leadingIcon = { SearchIcon(tint = TextMuted, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryActionButton(
                        text = "📦 Inventory",
                        onClick = { showInventoryDialog = true },
                        modifier = Modifier.height(52.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (groupedItems.isEmpty()) {
                item(key = "empty_search") {
                    PanelCard {
                        Text(
                            text = "No craft items match \"$searchQuery\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                groupedItems.forEach { (category, items) ->
                    item(key = "header_$category") {
                        Spacer(modifier = Modifier.height(6.dp))
                        SectionLabel(
                            text = category,
                            trailing = {
                                Text(
                                    text = "${items.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                        )
                    }

                    itemsIndexed(items, key = { _, it -> "${category}_${it.name}" }) { index, item ->
                        Surface(
                            onClick = { onSelectItem(item.name) },
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceBase,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.name,
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${item.ingredients.size} items",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                    ChevronRightIcon(tint = TextMuted, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        var stockRevision by remember(selectedItem.name) { mutableIntStateOf(0) }
        val satisfiedCount = remember(selectedItem.name, stockRevision) {
            selectedItem.ingredients.count { (ingredient, required) ->
                val userHaveStr = prefs.getString("stock_$ingredient", "0") ?: "0"
                parseHoneyOrLong(userHaveStr) >= required
            }
        }
        val allSatisfied = satisfiedCount == selectedItem.ingredients.size

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Summary
            PanelCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedItem.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = selectedItem.category,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    StatusBadge(
                        text = if (allSatisfied) "READY" else "$satisfiedCount / ${selectedItem.ingredients.size}",
                        textColor = if (allSatisfied) StatusReady else MaterialTheme.colorScheme.primary,
                        containerColor = if (allSatisfied) StatusReadyContainer else MaterialTheme.colorScheme.primaryContainer,
                        dotColor = if (allSatisfied) StatusReady else MaterialTheme.colorScheme.primary
                    )
                }

                if (allSatisfied) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StatusReadyContainer,
                        border = BorderStroke(1.dp, StatusReady.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "All required materials are in stock. Ready to craft ${selectedItem.name}.",
                            color = StatusReady,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            SectionLabel(text = "Required Ingredients")

            PanelCard(contentPadding = PaddingValues(0.dp)) {
                selectedItem.ingredients.forEachIndexed { index, (ingredient, required) ->
                    Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        SubCraftNode(
                            ingredientName = ingredient,
                            requiredQty = required,
                            depth = 0,
                            prefs = prefs,
                            maxDepth = 4,
                            onStockChanged = { stockRevision++ }
                        )
                    }
                    if (index < selectedItem.ingredients.lastIndex) {
                        HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                    }
                }
            }

            PrimaryActionButton(
                text = if (allSatisfied) "✨ Craft ${selectedItem.name} (Deduct Ingredients)" else "⚠️ Craft & Deduct Ingredients",
                onClick = {
                    selectedItem.ingredients.forEach { (ingredient, required) ->
                        val currentHaveStr = prefs.getString("stock_$ingredient", "0") ?: "0"
                        val currentHave = parseHoneyOrLong(currentHaveStr)
                        val newHave = (currentHave - required).coerceAtLeast(0L)
                        val newHaveStr = if (ingredient == "Honey") formatHoney(newHave) else newHave.toString()
                        prefs.edit { putString("stock_$ingredient", newHaveStr) }
                    }
                    stockRevision++
                    Toast.makeText(
                        context,
                        "Successfully crafted ${selectedItem.name}! Ingredients deducted.",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                modifier = Modifier.fillMaxWidth()
            )

            SecondaryActionButton(
                text = "Browse All Gear",
                onClick = { onSelectItem(null) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun InventoryDialog(
    prefs: android.content.SharedPreferences,
    onDismiss: () -> Unit
) {
    val commonItems = remember {
        listOf(
            "Honey", "Glue", "Turpentine", "Caustic Wax", "Swirled Wax",
            "Super Smoothie", "Red Extract", "Blue Extract", "Royal Jelly",
            "Neonberry", "Loaded Dice", "Stinger", "Oil", "Enzymes",
            "Glitter", "Moon Charm", "Tropical Drink", "Hard Wax", "Soft Wax"
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceBase,
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📦 Crafting Inventory",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Done", fontSize = 13.sp)
                    }
                }

                Text(
                    text = "Enter your item stock. Crafting gear will automatically deduct required ingredients from here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

                commonItems.forEach { itemName ->
                    var stock by remember {
                        mutableStateOf(prefs.getString("stock_$itemName", "0") ?: "0")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = itemName,
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        AppTextField(
                            value = stock,
                            onValueChange = { newVal ->
                                stock = newVal
                                prefs.edit { putString("stock_$itemName", newVal) }
                            },
                            label = "Have",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                            modifier = Modifier.width(130.dp)
                        )
                    }
                }
            }
        }
    }
}
