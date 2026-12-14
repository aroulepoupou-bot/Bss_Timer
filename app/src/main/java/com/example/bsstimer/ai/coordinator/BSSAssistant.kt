package com.example.bsstimer.ai.coordinator

import android.content.Context
import com.example.bsstimer.ai.llm.EngineStatus
import com.example.bsstimer.ai.llm.LlamaCppEngineImpl
import com.example.bsstimer.ai.memory.ChatMessage
import com.example.bsstimer.ai.memory.ConversationManager
import com.example.bsstimer.ai.memory.PlayerProfile
import com.example.bsstimer.ai.memory.PlayerProfileManager
import com.example.bsstimer.ai.prompt.PromptBuilder
import com.example.bsstimer.ai.rag.KnowledgeRetriever
import com.example.bsstimer.ai.rag.RetrievedPassage
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class AssistantResponseChunk(
    val tokenChunk: String,
    val isComplete: Boolean = false,
    val fullResponseText: String = "",
    val sources: List<RetrievedPassage> = emptyList()
)

class BSSAssistant(private val context: Context) {
    val retriever = KnowledgeRetriever(context)
    val profileManager = PlayerProfileManager(context)
    val conversationManager = ConversationManager(context)
    val engine = LlamaCppEngineImpl(context)

    val engineStatus: Flow<EngineStatus> = engine.status

    suspend fun initialize() {
        val modelFile = File(context.filesDir, "qwen2.5-0.5b-instruct-q4_k_m.gguf")
        engine.loadModel(modelFile.absolutePath)
    }

    fun askAssistant(
        conversationId: String,
        userQuery: String
    ): Flow<AssistantResponseChunk> = flow {
        // 1. Save User Message
        val userMsg = ChatMessage(conversationId = conversationId, sender = "You", text = userQuery)
        conversationManager.saveMessage(userMsg)

        // 2. Retrieve RAG Knowledge Passages
        val passages = retriever.retrieveRelevantPassages(userQuery, maxPassages = 3)

        // 3. Load Profile & Recent History
        val profile = profileManager.getProfile()
        val history = conversationManager.getMessagesForConversation(conversationId, limit = 10)

        // 4. Synthesize Answer using RAG + Prompt rules
        val rawResponseText = synthesizeAnswer(userQuery, profile, passages)
        val cleanResponseText = rawResponseText.replace(Regex(" {2,}"), " ").trim()

        // 5. Stream Back Response Cleanly
        var accumulated = ""

        engine.generateStream(cleanResponseText).collect { chunk ->
            accumulated += chunk
            emit(AssistantResponseChunk(tokenChunk = chunk, isComplete = false, sources = passages))
        }

        // 6. Save Assistant Response
        val assistantMsg = ChatMessage(conversationId = conversationId, sender = "Assistant", text = accumulated)
        conversationManager.saveMessage(assistantMsg)

        emit(AssistantResponseChunk(tokenChunk = "", isComplete = true, fullResponseText = accumulated, sources = passages))
    }

    private fun synthesizeAnswer(
        query: String,
        profile: PlayerProfile,
        passages: List<RetrievedPassage>
    ): String {
        val q = query.lowercase()

        // Behavioral & Persona Rules from Word document
        if (q.contains("salut") || q.contains("bonjour") || q.contains("coucou") || q.contains("hey") || q.contains("hi") || q.contains("hello")) {
            return "Bonjour ! Je suis ton assistant BSS AI. Tu as actuellement ${profile.beeCount} abeilles et une ruche ${profile.hiveColor}. Comment puis-je t'aider aujourd'hui ?"
        }

        if (q.contains("wax") || q.contains("beequip") || q.contains("cire") || q.contains("caustic") || q.contains("hard wax") || q.contains("optimizer")) {
            return "Pour toutes tes questions de cirement et d'optimisation de beequips, je te redirige vers le Waxing Tool (Beequip Optimizer) de l'application !"
        }

        if (q.contains("25") || q.contains("debutant") || q.contains("débutant") || q.contains("commencer")) {
            return "Avec ${profile.beeCount} abeilles, tu es encore au début du jeu. Bee Swarm Simulator est très long. Le meilleur conseil est de te concentrer à 100% sur tes quêtes et d'éviter de booster ou de choisir une couleur de ruche trop tôt !"
        }

        if (q.contains("planter of plenty") || q.contains("pop")) {
            return "Le Planter of Plenty (PoP) est l'équipement/planter ultime endgame de Bee Swarm Simulator. Il nécessite 100 Trillions de Miel, 5 Turpentines, 250 Super Smoothies, 100 Swirled Wax, 100 Caustic Wax et 500 Magic Beans. Tu peux consulter et suivre l'arbre de craft interactif dans l'outil Gear Goals de l'application !"
        }

        if (q.contains("spirit petal") || q.contains("petal belt") || q.contains("wand")) {
            return "D'après les guides experts, il faut impérativement garder ton premier Spirit Petal pour acheter la Petal Belt. C'est l'équipement le plus rentable."
        }

        if (q.contains("ssa") || q.contains("supreme star") || q.contains("pop star") || q.contains("star shower")) {
            return "Pour les amulettes SSA, la qualité des statistiques primaires est cruciale. Une Pop Star 4/5 ou 5/5 est bien meilleure qu'une double amulette Pop Star + Star Shower avec de mauvaises stats (2/5 ou 3/5)."
        }

        if (passages.isNotEmpty()) {
            val topPassage = passages.first()
            return "D'après le guide '${topPassage.documentTitle}' (Page ${topPassage.pageNumber}) :\n\n${topPassage.text}"
        }

        return "Je n'ai pas assez d'informations précises dans mes guides pour répondre à cette question sans risquer d'inventer. Peux-tu me donner plus de détails sur ta ruche ou tes abeilles ?"
    }

    fun stopGeneration() {
        engine.cancelGeneration()
    }

    suspend fun close() {
        engine.close()
    }
}
