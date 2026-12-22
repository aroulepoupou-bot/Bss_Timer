package com.example.bsstimer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bsstimer.data.BeequipMarketValue
import com.example.bsstimer.data.BeequipValueRepository
import com.example.bsstimer.ui.theme.TextMuted
import com.example.bsstimer.ui.theme.TextPrimary
import com.example.bsstimer.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale

@Composable
fun BeequipValueDialog(beequipName: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var value by remember(beequipName) { mutableStateOf<BeequipMarketValue?>(null) }
    var loading by remember(beequipName) { mutableStateOf(true) }
    var error by remember(beequipName) { mutableStateOf<String?>(null) }
    var search by remember(beequipName) { mutableStateOf("") }

    LaunchedEffect(beequipName) {
        loading = true
        error = null
        try {
            value = BeequipValueRepository.getValue(context, beequipName)
        } catch (exception: Exception) {
            error = exception.message ?: "Could not load Beequip values."
        } finally {
            loading = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$beequipName value", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 540.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Community trade estimates in Star Signs (★). Match the stat roll and wax state for the closest value.", color = TextSecondary, fontSize = 12.sp)
                Text(
                    text = "Values by BSS Values · Open source page ↗",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { uriHandler.openUri("https://bssmvalues.com/values/beequips") }
                )
                when {
                    loading -> Text("Loading current values…", color = TextSecondary)
                    value == null -> Text(error ?: "No value data is available.", color = TextSecondary)
                    else -> {
                        val data = value!!
                        data.lastUpdated?.let { updated ->
                            Text(
                                text = "Beequip data updated ${updated.substringBefore('T')}${if (data.isCached) " · offline cache" else ""}",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                        data.note?.let { Text(it, color = TextSecondary, fontSize = 12.sp) }
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            label = { Text("Search stat rolls") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val filtered = data.rolls.filter {
                            search.isBlank() || it.name.contains(search, true) || it.group.contains(search, true)
                        }
                        val grouped = filtered.groupBy { it.group }
                        if (filtered.isEmpty()) {
                            Text("No matching stat rolls.", color = TextSecondary, fontSize = 12.sp)
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                grouped.forEach { (group, rolls) ->
                                    item(key = "group-$group") {
                                        Text(
                                            text = group,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(top = 8.dp, bottom = 3.dp)
                                        )
                                    }
                                    items(rolls, key = { "$group-${it.name}" }) { roll ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(roll.name, color = TextPrimary, fontSize = 12.sp)
                                                roll.demand?.let { Text("Demand $it/5", color = TextMuted, fontSize = 10.sp) }
                                            }
                                            Text(roll.price, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.heightIn(min = 1.dp))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
