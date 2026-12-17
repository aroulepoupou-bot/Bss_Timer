package com.example.bsstimer.ui

import android.os.SystemClock
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bsstimer.ai.coordinator.AssistantProcessingPhase
import com.example.bsstimer.ai.memory.PlayerProfile
import com.example.bsstimer.ai.reasoning.ToolAction
import com.example.bsstimer.ui.components.*
import com.example.bsstimer.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun AiAssistantScreen(
    viewModel: AiAssistantViewModel = viewModel(),
    onNavigate: (String) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var inputMessage by remember { mutableStateOf("") }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showAdminDialog by remember { mutableStateOf(false) }
    var showSuggestDialog by remember { mutableStateOf(false) }
    LaunchedEffect(state.answerConfirmed) {
        if (state.answerConfirmed) showSuggestDialog = false
    }

    // Player Profile Dialog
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

    // Admin Moderation Dialog
    if (showAdminDialog) {
        Dialog(onDismissRequest = { showAdminDialog = false }) {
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
                        text = "Admin Panel — Knowledge Proposals",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

                    if (state.pendingProposals.isEmpty()) {
                        Text(
                            text = "No pending knowledge proposals to review.",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 250.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.pendingProposals) { prop ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SurfaceElevated,
                                    border = BorderStroke(1.dp, BorderSubtle)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(text = "Q: ${prop.question}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Text(text = "A: ${prop.proposedAnswer}", fontSize = 11.sp, color = TextSecondary)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TextButton(onClick = { viewModel.verifyAdminProposal(prop.id) }) {
                                                Text("Approve", fontSize = 10.sp, color = StatusReady)
                                            }
                                            TextButton(onClick = { viewModel.rejectAdminProposal(prop.id) }) {
                                                Text("Reject", fontSize = 10.sp, color = StatusDanger)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        SecondaryActionButton(
                            text = "Close",
                            onClick = { showAdminDialog = false },
                            modifier = Modifier.height(36.dp)
                        )
                    }
                }
            }
        }
    }

    // User feedback is a proposal for human review, never an automatic knowledge edit.
    if (showSuggestDialog) {
        var changeText by remember { mutableStateOf("") }
        var keywordsText by remember { mutableStateOf("") }
        var contextText by remember { mutableStateOf("") }
        var draftText by remember { mutableStateOf(state.suggestionDraft) }
        LaunchedEffect(state.suggestionDraft) {
            if (state.suggestionDraft.isNotBlank()) draftText = state.suggestionDraft
        }

        Dialog(onDismissRequest = { if (!state.knowledgeFeedbackSending) showSuggestDialog = false }) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceBase,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp).heightIn(max = 680.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Suggest a response change",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

                    Text("Question: ${state.lastQuestion}", fontSize = 12.sp, color = TextSecondary)
                    Text("The proposal goes to Discord for review; it does not immediately change the shared knowledge base.", fontSize = 10.sp, color = TextMuted)

                    AppTextField(changeText, { changeText = it }, "What should be added, removed, or changed?", singleLine = false)
                    AppTextField(keywordsText, { keywordsText = it }, "Keywords / facts", singleLine = false)
                    AppTextField(contextText, { contextText = it }, "Extra game or player context", singleLine = false)
                    AppTextField(draftText, { draftText = it }, "Proposed answer (review/edit)", singleLine = false)
                    state.suggestionGenerationError?.let { Text(it, fontSize = 10.sp, color = MaterialTheme.colorScheme.error) }
                    state.knowledgeFeedbackError?.let { Text(it, fontSize = 10.sp, color = MaterialTheme.colorScheme.error) }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryActionButton(
                            text = if (state.suggestionGenerationBusy) "Drafting..." else "Build from keywords",
                            onClick = { viewModel.generateSuggestionDraft(changeText, keywordsText, contextText) },
                            modifier = Modifier.weight(1f).height(40.dp),
                            active = state.suggestionGenerationBusy
                        )
                        PrimaryActionButton(
                            text = if (state.knowledgeFeedbackSending) "Sending..." else "Send for review",
                            onClick = {
                                viewModel.submitAnswerSuggestion(changeText, keywordsText, contextText, draftText)
                            },
                            modifier = Modifier.weight(1f).height(40.dp),
                            enabled = !state.knowledgeFeedbackSending && (draftText.isNotBlank() || keywordsText.isNotBlank())
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        SecondaryActionButton(
                            text = "Close",
                            onClick = { showSuggestDialog = false },
                            modifier = Modifier.height(36.dp)
                        )
                    }
                }
            }
        }
    }

    if (state.expectedAnswerDialogVisible) {
        var expectedText by remember { mutableStateOf("") }
        var expectedKeywords by remember { mutableStateOf("") }
        var playerContext by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { viewModel.dismissExpectedAnswerDialog() }) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceBase,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp).heightIn(max = 680.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Help improve this answer", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("You rejected this answer five times. What should the answer say? This proposal will be sent to Discord for review, not added automatically.", fontSize = 11.sp, color = TextSecondary)
                    Text("Question: ${state.lastQuestion}", fontSize = 12.sp, color = TextSecondary)
                    AppTextField(expectedText, { expectedText = it }, "Expected answer", singleLine = false)
                    AppTextField(expectedKeywords, { expectedKeywords = it }, "Important keywords or facts", singleLine = false)
                    AppTextField(playerContext, { playerContext = it }, "What should we know about the player's stage?", singleLine = false)
                    state.knowledgeFeedbackError?.let { Text(it, fontSize = 10.sp, color = MaterialTheme.colorScheme.error) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryActionButton("Close", { viewModel.dismissExpectedAnswerDialog() }, Modifier.weight(1f).height(40.dp))
                        PrimaryActionButton(
                            text = if (state.knowledgeFeedbackSending) "Sending..." else "Send expected answer",
                            onClick = { viewModel.submitExpectedAnswer(expectedText, expectedKeywords, playerContext) },
                            modifier = Modifier.weight(1f).height(40.dp),
                            enabled = expectedText.isNotBlank() && !state.knowledgeFeedbackSending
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
            // Header Card
            PanelCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BSS AI ASSISTANT",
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
                            text = "Admin",
                            onClick = { showAdminDialog = true },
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

            state.errorMessage
                ?.takeUnless { it == state.engineStatus.statusMessage }
                ?.let { message ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = StatusWarningContainer,
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "AI unavailable: $message",
                        color = StatusWarning,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Recommended Tool Action Banner
            if (state.recommendedAction != ToolAction.NONE) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "💡 Recommended Tool Available",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        PrimaryActionButton(
                            text = state.recommendedAction.buttonLabel,
                            onClick = { onNavigate(state.recommendedAction.actionId) },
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

                if (state.busy) {
                    item(key = "ai_thinking_indicator") {
                        AiThinkingIndicator(
                            phase = state.processingPhase,
                            generationStartedAtElapsed = state.generationStartedAtElapsed,
                            question = state.lastQuestion
                        )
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

                if (state.answerFeedbackVisible) {
                    item(key = "answer_feedback") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Does this answer help?", fontSize = 12.sp, color = TextSecondary)
                            if (state.negativeAnswerCount > 0) {
                                Text("Rejected ${state.negativeAnswerCount} time(s).", fontSize = 10.sp, color = TextMuted)
                            }
                            Text(
                                "Yes sends the question, answer and source to the developer’s Discord for review.",
                                fontSize = 10.sp,
                                color = TextMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrimaryActionButton(
                                    text = if (state.answerFeedbackSending) "Sending…" else "Yes, send",
                                    onClick = { viewModel.confirmAnswer() },
                                    modifier = Modifier.height(36.dp),
                                    enabled = !state.answerFeedbackSending
                                )
                                SecondaryActionButton(
                                    text = "No, try another",
                                    onClick = { viewModel.rejectAnswerAndTryNext() },
                                    modifier = Modifier.height(36.dp)
                                )
                            }
                            SecondaryActionButton(
                                text = "Suggest response",
                                onClick = { showSuggestDialog = true },
                                modifier = Modifier.fillMaxWidth().height(36.dp)
                            )
                            state.answerFeedbackError?.let { error ->
                                Text(error, fontSize = 10.sp, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                } else if (state.answerConfirmed) {
                    item(key = "answer_confirmed") {
                        Text(
                            text = "Sent to Discord for review. Shared answers still need to be added to a future app update.",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }

            // RAG Sources Citation Chips
            if (state.sources.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Retrieved RAG Sources:",
                        fontSize = 10.sp,
                        color = TextMuted
                    )
                    Text(
                        text = "Suggest Correction",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { showSuggestDialog = true }
                    )
                }

                LazyRow(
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
                                text = if (source.pageNumber > 0) "📖 ${source.documentTitle} (p.${source.pageNumber})" else "📖 ${source.documentTitle}",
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

@Composable
private fun AiThinkingIndicator(
    phase: AssistantProcessingPhase?,
    generationStartedAtElapsed: Long,
    question: String
) {
    var nowElapsed by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(phase, generationStartedAtElapsed) {
        while (true) {
            nowElapsed = SystemClock.elapsedRealtime()
            delay(250L)
        }
    }

    val isFrench = question.lowercase().split(Regex("[^a-zà-ÿ]+"))
        .any { it in setOf("comment", "pourquoi", "quelle", "quelles", "est", "suis", "abeille", "ruche", "bonjour", "pollen") }
    val timeoutMs = com.example.bsstimer.ai.coordinator.BSSAssistant.GENERATION_TIMEOUT_MS
    val remainingMs = if (generationStartedAtElapsed == 0L) timeoutMs else
        (timeoutMs - (nowElapsed - generationStartedAtElapsed)).coerceAtLeast(0L)
    val remainingSeconds = ((remainingMs + 999L) / 1000L).toInt()
    val isSearching = phase == AssistantProcessingPhase.SEARCHING_KNOWLEDGE

    val transition = rememberInfiniteTransition(label = "honey_thinking")
    val pulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(720), repeatMode = RepeatMode.Reverse),
        label = "honey_pulse"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(3) { index ->
                    key(index) {
                        val dotTransition = rememberInfiniteTransition(label = "thinking_dot_$index")
                        val dotAlpha by dotTransition.animateFloat(
                            initialValue = 0.25f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 600, delayMillis = index * 160),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "thinking_dot_alpha_$index"
                        )
                        Box(
                            modifier = Modifier.size(9.dp)
                                .alpha(dotAlpha * pulse)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val label = when {
                    isSearching && isFrench -> "Recherche dans les guides Bee Swarm..."
                    isSearching -> "Searching Bee Swarm guides..."
                    generationStartedAtElapsed != 0L && remainingMs == 0L && isFrench -> "Finalisation de la réponse..."
                    generationStartedAtElapsed != 0L && remainingMs == 0L -> "Finishing the answer..."
                    isFrench -> "BSS AI réfléchit..."
                    else -> "BSS AI is thinking..."
                }
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                if (!isSearching && generationStartedAtElapsed != 0L && remainingMs > 0L) {
                    Text(
                        text = if (isFrench) "Temps estimé restant : ~${remainingSeconds}s" else "Estimated time remaining: ~${remainingSeconds}s",
                        fontSize = 10.sp,
                        color = TextSecondary
                    )
                } else if (isSearching && isFrench) {
                    Text("Préparation du contexte et des sources", fontSize = 10.sp, color = TextSecondary)
                } else if (isSearching) {
                    Text("Preparing context and sources", fontSize = 10.sp, color = TextSecondary)
                }
            }
        }
    }
}
