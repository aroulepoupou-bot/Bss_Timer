package com.example.bsstimer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bsstimer.ai.memory.PlayerProfile
import com.example.bsstimer.ui.components.*
import com.example.bsstimer.ui.theme.*

@Composable
fun AiAssistantScreen(
    viewModel: AiAssistantViewModel = viewModel(),
    onNavigate: (String) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var inputMessage by remember { mutableStateOf("") }
    var showProfileDialog by remember { mutableStateOf(false) }

    if (showProfileDialog) {
        var beeCountText by remember { mutableStateOf(state.playerProfile.beeCount.toString()) }
        var hiveColorText by remember { mutableStateOf(state.playerProfile.hiveColor) }
        var spiritPetalText by remember { mutableStateOf(state.playerProfile.spiritPetalCount.toString()) }
        var currentGoalText by remember { mutableStateOf(state.playerProfile.currentGoal) }

        Dialog(onDismissRequest = { showProfileDialog = false }) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceBase,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Player Profile (AI Context)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

                    AppTextField(
                        value = beeCountText,
                        onValueChange = { beeCountText = it },
                        label = "Bee Count (e.g. 25, 45)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )

                    AppTextField(
                        value = hiveColorText,
                        onValueChange = { hiveColorText = it },
                        label = "Hive Color (Mixed, Red, Blue, White)"
                    )

                    AppTextField(
                        value = spiritPetalText,
                        onValueChange = { spiritPetalText = it },
                        label = "Spirit Petals (0, 1, 2, 3)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )

                    AppTextField(
                        value = currentGoalText,
                        onValueChange = { currentGoalText = it },
                        label = "Current Goal (e.g. Petal Belt, SSA)"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        PrimaryActionButton(
                            text = "Save Profile",
                            onClick = {
                                val bCount = beeCountText.toIntOrNull() ?: 25
                                val pCount = spiritPetalText.toIntOrNull() ?: 0
                                viewModel.updateProfile(
                                    PlayerProfile(
                                        beeCount = bCount,
                                        hiveColor = hiveColorText,
                                        spiritPetalCount = pCount,
                                        currentGoal = currentGoalText
                                    )
                                )
                                showProfileDialog = false
                            },
                            modifier = Modifier.height(40.dp)
                        )
                    }
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = SurfaceBase
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Engine Status & Profile Summary Header
            PanelCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BSS AI ASSISTANT (RAG)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = state.engineStatus.statusMessage,
                            fontSize = 11.5.sp,
                            color = if (state.engineStatus.ready) StatusReady else StatusWarning
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SecondaryActionButton(
                            text = "Profile",
                            onClick = { showProfileDialog = true },
                            modifier = Modifier.height(32.dp)
                        )
                        SecondaryActionButton(
                            text = "Clear",
                            onClick = { viewModel.clearChat() },
                            modifier = Modifier.height(32.dp)
                        )
                    }
                }
            }

            // Chat Messages List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.messages) { msg ->
                    val isUser = msg.sender == "You"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isUser) MaterialTheme.colorScheme.primaryContainer else SurfaceElevated,
                            border = BorderStroke(1.dp, if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else BorderSubtle),
                            modifier = Modifier.widthIn(max = 300.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = if (isUser) "You" else "BSS AI",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUser) MaterialTheme.colorScheme.primary else TextSecondary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = msg.text,
                                    fontSize = 13.sp,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                if (state.busy && state.streamingText.isNotEmpty()) {
                    item(key = "streaming_reply") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceElevated,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.widthIn(max = 300.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "BSS AI (streaming...)",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = state.streamingText,
                                        fontSize = 13.sp,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // RAG Sources Citation Chips
            if (state.sources.isNotEmpty()) {
                Text(
                    text = "Retrieved RAG Sources:",
                    fontSize = 10.sp,
                    color = TextMuted
                )
                androidx.compose.foundation.lazy.LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.sources) { source ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Text(
                                text = "📖 ${source.documentTitle} (p.${source.pageNumber})",
                                fontSize = 10.sp,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Input Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTextField(
                    value = inputMessage,
                    onValueChange = { inputMessage = it },
                    label = "Ask BSS AI about quests, bees, builds...",
                    modifier = Modifier.weight(1f)
                )

                if (state.busy) {
                    SecondaryActionButton(
                        text = "Stop",
                        onClick = { viewModel.stopGeneration() },
                        modifier = Modifier.height(48.dp)
                    )
                } else {
                    PrimaryActionButton(
                        text = "Send",
                        onClick = {
                            viewModel.sendQuery(inputMessage)
                            inputMessage = ""
                        },
                        modifier = Modifier.height(48.dp),
                        enabled = inputMessage.isNotBlank()
                    )
                }
            }
        }
    }
}
