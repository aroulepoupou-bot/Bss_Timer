package com.example.bsstimer.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.example.bsstimer.model.*

@Composable
fun SubCraftNode(
    ingredientName: String,
    requiredQty: Long,
    depth: Int,
    prefs: android.content.SharedPreferences,
    maxDepth: Int = 4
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
            .padding(start = (depth * 8).dp, top = 2.dp, bottom = 2.dp)
    ) {
        if (depth == 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ingredientName,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Required: $reqText | Missing: $missText",
                        color = if (missing > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                        fontSize = 11.sp
                    )
                }
                OutlinedTextField(
                    value = stock,
                    onValueChange = { newValue ->
                        stock = newValue
                        prefs.edit { putString("stock_$ingredientName", newValue) }
                    },
                    label = { Text("Have", fontSize = 10.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(105.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "└─ $ingredientName",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp
                )
                Text(
                    text = "Need: $missText",
                    color = if (missing > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (missing > 0L && subRecipe != null && depth < maxDepth && ingredientName != "Honey") {
            Card(
                shape = RoundedCornerShape(4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 2.dp)
            ) {
                Column(modifier = Modifier.padding(6.dp)) {
                    TextButton(
                        onClick = { isExpanded = !isExpanded },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = if (isExpanded) "▼ 🧪 Hide sub-craft for $missText $ingredientName" else "▶ 🧪 View Blender sub-craft for $missText $ingredientName",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isExpanded) {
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
fun GearGoalsScreen(onNavigate: (String) -> Unit) {
    var selectedItemName by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("bss_craft_stocks", Context.MODE_PRIVATE) }

    val selectedItem = remember(selectedItemName) {
        bssCraftItems.find { it.name == selectedItemName }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (selectedItem == null) {
            val groupedItems = remember { bssCraftItems.groupBy { it.category } }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item(key = "title_gear_goals") {
                    Text(
                        text = "🛠️ Gear Goals & Craft Calculator",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                groupedItems.forEach { (category, items) ->
                    item(key = "header_$category") {
                        Text(
                            text = category,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                    }

                    items(items, key = { it.name }) { item ->
                        MacroMenuButton(text = item.name) {
                            selectedItemName = item.name
                        }
                    }
                }

                item(key = "footer_back") {
                    Spacer(modifier = Modifier.height(16.dp))
                    MacroButton(
                        text = "← Back to Menu",
                        onClick = { onNavigate("menu") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "🛠️ Gear Goals & Craft Calculator",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Recipe: ${selectedItem.name}",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        var allDirectItemsSatisfied = true

                        selectedItem.ingredients.forEach { (ingredient, required) ->
                            val userHaveStr = prefs.getString("stock_$ingredient", "0") ?: "0"
                            val userHaveLong = parseHoneyOrLong(userHaveStr)
                            if (required > userHaveLong) {
                                allDirectItemsSatisfied = false
                            }

                            SubCraftNode(
                                ingredientName = ingredient,
                                requiredQty = required,
                                depth = 0,
                                prefs = prefs,
                                maxDepth = 4
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (allDirectItemsSatisfied) {
                            Card(
                                shape = RoundedCornerShape(6.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "✅ You have all required items in stock! Ready to craft ${selectedItem.name}!",
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        MacroButton(
                            text = "← Back to Gear List",
                            onClick = { selectedItemName = null },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    MacroButton(
                        text = "← Back to Menu",
                        onClick = { onNavigate("menu") },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }
            }
        }
    }
}
