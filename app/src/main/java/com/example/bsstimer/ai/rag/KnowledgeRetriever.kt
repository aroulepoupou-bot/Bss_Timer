package com.example.bsstimer.ai.rag

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.example.bsstimer.ai.memory.KnowledgeStatus
import com.example.bsstimer.ai.memory.VerifiedKnowledgeProvider
import java.io.File
import java.io.FileOutputStream
import java.text.Normalizer
import java.util.Locale

data class RetrievedPassage(
    val id: Int,
    val documentId: String,
    val documentTitle: String,
    val pageNumber: Int,
    val text: String,
    val relevanceScore: Double,
    val isVerifiedCollective: Boolean = false
) {
    val citation: String
        get() = if (pageNumber > 0) "$documentTitle, page $pageNumber" else documentTitle
}

data class KnowledgeRecord(
    val id: Int,
    val documentId: String,
    val documentTitle: String,
    val pageNumber: Int,
    val text: String,
    val isVerifiedCollective: Boolean = false
)

fun interface KnowledgeCorpusSource {
    fun loadPassages(): List<KnowledgeRecord>
}

internal object MultilingualSearchHelper {

    private val stopWords = setOf(
        // French
        "le", "la", "les", "un", "une", "des", "du", "de", "d", "et", "ou", "mais", "donc", "ni",
        "car", "que", "qui", "quoi", "dont", "ou", "est", "sont", "pour", "dans", "sur",
        "avec", "par", "pas", "plus", "comment", "pourquoi", "quel", "quelle", "quels",
        "quelles", "suis", "es", "sommes", "etes", "faire", "veux", "peux", "dois", "faut",
        "mon", "ma", "mes", "ton", "ta", "tes", "son", "sa", "ses", "ce", "cet", "cette", "ces",
        "il", "elle", "on", "nous", "vous", "ils", "elles", "en", "au", "aux", "se", "si",
        // English
        "the", "a", "an", "and", "or", "but", "in", "on", "at", "to", "for", "with", "is",
        "are", "am", "be", "been", "was", "were", "do", "does", "did", "how", "what", "why",
        "when", "where", "which", "who", "can", "should", "would", "could", "my", "your",
        "his", "her", "its", "our", "their", "this", "that", "these", "those", "of", "from", "into",
        // Spanish
        "el", "los", "las", "uno", "unos", "unas", "del", "al", "con", "sin", "por", "para",
        "como", "cual", "quien", "donde", "cuando", "cuanto", "es", "son", "esta", "estan",
        "soy", "eres", "somos", "puedo", "debo", "hacer", "mi", "tu", "su", "sus", "y", "o"
    )

    private val shortDomainTokens = setOf("rj", "cp", "bp", "ar", "tl", "cd", "gb", "ss", "ds")

    private val phraseExpansions: List<Pair<String, List<String>>> = listOf(
        "cire caustique" to listOf("caustic", "wax"),
        "cera caustica" to listOf("caustic", "wax"),
        "cire tourbillonnee" to listOf("swirled", "wax"),
        "cire tourbillon" to listOf("swirled", "wax"),
        "cera remolino" to listOf("swirled", "wax"),
        "cire dure" to listOf("hard", "wax"),
        "cera dura" to listOf("hard", "wax"),
        "cire douce" to listOf("soft", "wax"),
        "cera suave" to listOf("soft", "wax"),
        "noix de coco" to listOf("coconut"),
        "gelee royale" to listOf("royal", "jelly"),
        "jalea real" to listOf("royal", "jelly"),
        "petale d esprit" to listOf("spirit", "petal"),
        "petale esprit" to listOf("spirit", "petal"),
        "petalo de espiritu" to listOf("spirit", "petal"),
        "etoile supreme" to listOf("supreme", "star", "amulet", "ssa"),
        "estrella suprema" to listOf("supreme", "star", "amulet", "ssa"),
        "miel a la ruche" to listOf("honey", "hive"),
        "lien de jeton" to listOf("token", "link"),
        "champ de pins" to listOf("pine", "tree"),
        "foret de pins" to listOf("pine", "tree"),
        "planteur de l abondance" to listOf("planter", "plenty"),
        "extrait rouge" to listOf("red", "extract"),
        "extrait bleu" to listOf("blue", "extract"),
        "extracto rojo" to listOf("red", "extract"),
        "extracto azul" to listOf("blue", "extract")
    )

    private val conceptGroups: List<Set<String>> = listOf(
        setOf("abeille", "abeilles", "abeja", "abejas", "bee", "bees", "bienen", "abelha", "abelhas", "蜜蜂"),
        setOf("ruche", "ruches", "colmena", "colmenas", "hive", "hives", "bienenstock", "colmeia", "蜂巢"),
        setOf("bleu", "bleue", "bleus", "bleues", "azul", "blue", "blau", "蓝色"),
        setOf("rouge", "rouges", "rojo", "roja", "red", "rot", "vermelho", "vermelha", "红色"),
        setOf("blanc", "blanche", "blanches", "blanco", "blanca", "white", "weiss", "weiß", "branco", "branca", "白色"),
        setOf("mixte", "mixta", "mixed"),
        setOf("debutant", "debutants", "commencer", "principiante", "empezar", "beginner", "early", "starter", "anfänger", "iniciante"),
        setOf("progression", "progresser", "progreso", "avancer", "guide", "midgame", "endgame"),
        setOf("cire", "cires", "cera", "ceras", "wax", "waxes", "waxing", "wachs"),
        setOf("caustique", "caustica", "caustic"),
        setOf("tourbillon", "tourbillonnee", "remolino", "swirled", "swirl"),
        setOf("terebenthine", "therebentine", "trementina", "turpentine", "turp"),
        setOf("planteur", "planteurs", "maceta", "macetas", "planter", "planters"),
        setOf("masque", "masques", "mascara", "mask", "masks", "maske", "máscara"),
        setOf("ceinture", "cinturon", "belt", "belts"),
        setOf("baguette", "varita", "wand"),
        setOf("bottes", "botas", "boots"),
        setOf("gardes", "epaulettes", "guardas", "guard", "guards"),
        setOf("sac", "mochila", "bag", "canister"),
        setOf("petale", "petales", "petalo", "petal", "petals"),
        setOf("esprit", "espiritu", "spirit"),
        setOf("quete", "quetes", "mision", "misiones", "quest", "quests", "missão", "missões", "任务"),
        setOf("recompense", "recompenses", "recompensa", "reward", "rewards", "drop"),
        setOf("obtenir", "avoir", "fabriquer", "crafter", "recette", "recettes", "cout", "conseguir", "receta", "craft", "recipe", "cost", "blender"),
        setOf("miel", "honey", "honig", "mel", "蜂蜜"),
        setOf("colle", "pegamento", "glue"),
        setOf("fraise", "fraises", "fresa", "strawberry", "strawberries"),
        setOf("myrtille", "myrtilles", "arandano", "blueberry", "blueberries"),
        setOf("ananas", "pina", "pineapple"),
        setOf("tournesol", "girasol", "sunflower"),
        setOf("coco", "coconut"),
        setOf("graine", "graines", "semilla", "seed", "seeds"),
        setOf("huile", "aceite", "oil"),
        setOf("paillettes", "brillant", "glitter"),
        setOf("etoile", "etoiles", "estrella", "star"),
        setOf("amulette", "amulettes", "amuleto", "amulet", "ssa"),
        setOf("gelee", "jalea", "jelly", "rj", "royal"),
        setOf("bonbon", "friandise", "friandises", "caramelo", "treat", "treats"),
        setOf("niveau", "niveaux", "nivel", "niveles", "level", "levels"),
        setOf("amitie", "lien", "vinculo", "bond"),
        setOf("doue", "douee", "don", "regalo", "gifted"),
        setOf("capacite", "capacidad", "capacity"),
        setOf("attaque", "ataque", "attack"),
        setOf("vitesse", "velocidad", "movespeed", "speed"),
        setOf("critique", "critico", "critical", "crit"),
        setOf("convertir", "conversion", "convert"),
        setOf("pollen", "polen"),
        setOf("ours", "ourson", "oso", "bear", "tunnel"),
        setOf("crabe", "cangrejo", "crab"),
        setOf("escargot", "caracol", "snail"),
        setOf("scarabee", "escarabajo", "beetle"),
        setOf("poussin", "pollito", "chick", "mondo", "commando"),
        setOf("bouffon", "champignon", "puff", "puffshroom"),
        setOf("pop", "plenty"),
        setOf("beequip", "beequips"),
        setOf("gomme", "gommeux", "gummy", "goo", "gummyballer"),
        setOf("faux", "scythe", "dark"),
        setOf("maree", "tide", "popper")
    )

    private val tokenToConcepts: Map<String, Set<String>> by lazy {
        val map = mutableMapOf<String, MutableSet<String>>()
        for (group in conceptGroups) {
            for (term in group) {
                val bucket = map.getOrPut(term) { mutableSetOf() }
                bucket.addAll(group)
            }
        }
        map
    }

    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        val withoutAccents = decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return withoutAccents
            .lowercase(Locale.ROOT)
            .replace(Regex("['’`/_-]+"), " ")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun stem(token: String): String {
        return when {
            token.length > 5 && token.endsWith("ies") -> token.dropLast(3) + "y"
            token.length > 5 && token.endsWith("aux") -> token.dropLast(3) + "al"
            token.length > 5 && token.endsWith("ing") -> token.dropLast(3)
            token.length > 4 && token.endsWith("es") -> token.dropLast(2)
            token.length > 3 && token.endsWith("s") && !token.endsWith("ss") -> token.dropLast(1)
            else -> token
        }
    }

    data class ExpandedQuery(
        val normalizedQuery: String,
        val directTerms: Set<String>,
        val expandedTerms: Set<String>,
        val trigrams: Set<String>
    )

    fun expandQuery(query: String): ExpandedQuery {
        val norm = normalize(query)
        val rawTokens = norm.split(" ")
            .filter { it.isNotBlank() && !stopWords.contains(it) }
            .filter { it.length > 2 || shortDomainTokens.contains(it) }

        val direct = LinkedHashSet<String>()
        val expanded = LinkedHashSet<String>()

        for (token in rawTokens) {
            direct.add(token)
            val stemmed = stem(token)
            if (stemmed.length > 2) direct.add(stemmed)

            tokenToConcepts[token]?.let { expanded.addAll(it) }
            tokenToConcepts[stemmed]?.let { expanded.addAll(it) }
        }

        for ((phrase, targets) in phraseExpansions) {
            if (norm.contains(phrase)) {
                expanded.addAll(targets)
            }
        }

        expanded.removeAll(direct)

        return ExpandedQuery(
            normalizedQuery = norm,
            directTerms = direct,
            expandedTerms = expanded,
            trigrams = charTrigrams(norm)
        )
    }

    fun charTrigrams(normalizedText: String): Set<String> {
        val compact = normalizedText.replace(" ", "_")
        if (compact.length < 3) return if (compact.isEmpty()) emptySet() else setOf(compact)
        val result = HashSet<String>(compact.length)
        for (i in 0..compact.length - 3) {
            result.add(compact.substring(i, i + 3))
        }
        return result
    }

    fun scoreRecord(record: KnowledgeRecord, expandedQuery: ExpandedQuery): Double {
        if (expandedQuery.normalizedQuery.isBlank()) return 0.0
        val normText = normalize("${record.documentTitle} ${record.text}")
        if (normText.isBlank()) return 0.0

        val docTokens = normText.split(" ").filter { it.isNotBlank() }
        if (docTokens.isEmpty()) return 0.0

        val tokenCounts = HashMap<String, Int>(docTokens.size)
        for (tok in docTokens) {
            tokenCounts[tok] = (tokenCounts[tok] ?: 0) + 1
            val s = stem(tok)
            if (s != tok) {
                tokenCounts[s] = (tokenCounts[s] ?: 0) + 1
            }
        }

        var score = 0.0
        var matchedDirectCount = 0
        var matchedConceptCount = 0

        if (expandedQuery.normalizedQuery.length >= 4 && normText.contains(expandedQuery.normalizedQuery)) {
            score += 15.0
        }

        for (term in expandedQuery.directTerms) {
            val tf = tokenCounts[term] ?: 0
            if (tf > 0) {
                matchedDirectCount++
                matchedConceptCount++
                score += 3.0 * (tf.toDouble() / (tf + 1.0)) + 1.5
            } else if (term.length >= 4 && normText.contains(term)) {
                matchedDirectCount++
                matchedConceptCount++
                score += 1.6
            }
        }

        for (syn in expandedQuery.expandedTerms) {
            val tf = tokenCounts[syn] ?: 0
            if (tf > 0) {
                matchedConceptCount++
                score += 2.0 * (tf.toDouble() / (tf + 1.2)) + 1.0
            } else if (syn.length >= 4 && normText.contains(syn)) {
                matchedConceptCount++
                score += 1.1
            }
        }

        if (matchedConceptCount >= 2) {
            score += (matchedConceptCount - 1) * 1.8
        }

        // Fuzzy trigram fallback for typos or cross-language inflections
        if (expandedQuery.trigrams.isNotEmpty()) {
            val docTrigrams = charTrigrams(normText)
            if (docTrigrams.isNotEmpty()) {
                val intersection = expandedQuery.trigrams.count { it in docTrigrams }
                val jaccard = intersection.toDouble() / (expandedQuery.trigrams.size + docTrigrams.size - intersection).coerceAtLeast(1)
                if (jaccard >= 0.12) {
                    score += jaccard * 8.0
                } else if (matchedDirectCount == 0 && matchedConceptCount == 0 && intersection >= 4) {
                    val recall = intersection.toDouble() / expandedQuery.trigrams.size.toDouble()
                    if (recall >= 0.45) {
                        score += recall * 3.5
                    }
                }
            }
        }

        if (score > 0.0 && record.isVerifiedCollective) {
            score += 5.0
        }

        return score
    }
}

class SqliteKnowledgeCorpusSource(private val context: Context) : KnowledgeCorpusSource {
    @Volatile
    private var cachedRecords: List<KnowledgeRecord>? = null

    private fun getDatabase(): SQLiteDatabase? {
        val dbFile = File(context.getDatabasePath("bss_knowledge.db").path)
        if (!dbFile.exists()) {
            dbFile.parentFile?.mkdirs()
            try {
                context.assets.open("bss_knowledge_base.sqlite").use { input ->
                    FileOutputStream(dbFile).use { output ->
                        input.copyTo(output)
                    }
                }
            } catch (_: Exception) {
                return null
            }
        }
        return try {
            SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
        } catch (_: Exception) {
            null
        }
    }

    override fun loadPassages(): List<KnowledgeRecord> {
        cachedRecords?.let { return it }

        return synchronized(this) {
            cachedRecords?.let { return it }

            val db = getDatabase() ?: return emptyList()
            val records = mutableListOf<KnowledgeRecord>()
            try {
                val query = """
                    SELECT p.id, p.document_id, COALESCE(d.title, p.document_id) as doc_title, p.page_number, p.text
                    FROM paragraphs p
                    LEFT JOIN documents d ON p.document_id = d.id
                """.trimIndent()

                val cursor = db.rawQuery(query, null)
                while (cursor.moveToNext()) {
                    records.add(
                        KnowledgeRecord(
                            id = cursor.getInt(0),
                            documentId = cursor.getString(1),
                            documentTitle = cursor.getString(2),
                            pageNumber = cursor.getInt(3),
                            text = cursor.getString(4),
                            isVerifiedCollective = false
                        )
                    )
                }
                cursor.close()
            } catch (_: Exception) {
                // Fallback safely if the SQLite schema is unavailable
            } finally {
                try {
                    db.close()
                } catch (_: Exception) {
                }
            }

            if (records.isNotEmpty()) {
                cachedRecords = records
            }
            records
        }
    }
}

class KnowledgeRetriever internal constructor(
    private val corpusSource: KnowledgeCorpusSource,
    private val verifiedKnowledgeProvider: VerifiedKnowledgeProvider? = null
) {
    constructor(
        context: Context,
        verifiedKnowledgeProvider: VerifiedKnowledgeProvider? = null
    ) : this(SqliteKnowledgeCorpusSource(context), verifiedKnowledgeProvider)

    fun retrieveRelevantPassages(userQuery: String, maxPassages: Int = 3): List<RetrievedPassage> {
        if (maxPassages <= 0) return emptyList()

        val expandedQuery = MultilingualSearchHelper.expandQuery(userQuery)
        if (expandedQuery.directTerms.isEmpty() && expandedQuery.expandedTerms.isEmpty() && expandedQuery.normalizedQuery.isBlank()) {
            return emptyList()
        }

        // Defense-in-depth: strictly include only VERIFIED collective knowledge, never PENDING/REJECTED/SUPERSEDED.
        val verifiedRecords = verifiedKnowledgeProvider
            ?.getVerifiedKnowledge()
            .orEmpty()
            .filter { it.status == KnowledgeStatus.VERIFIED }
            .map { proposal ->
                KnowledgeRecord(
                    id = -proposal.id.toInt(),
                    documentId = "verified_${proposal.category}",
                    documentTitle = "Admin Verified (${proposal.category})",
                    pageNumber = 0,
                    text = "${proposal.question}\n${proposal.proposedAnswer}",
                    isVerifiedCollective = true
                )
            }

        val bundledRecords = BundledKnowledgeRepository.records.filter {
            BundledKnowledgeRepository.appliesTo(it, expandedQuery.normalizedQuery)
        }
        val allRecords = verifiedRecords + bundledRecords + corpusSource.loadPassages()
        if (allRecords.isEmpty()) return emptyList()

        return allRecords.asSequence()
            .map { record ->
                record to MultilingualSearchHelper.scoreRecord(record, expandedQuery)
            }
            .filter { (_, score) -> score >= 1.5 }
            .sortedWith(
                compareByDescending<Pair<KnowledgeRecord, Double>> { it.second }
                    .thenByDescending { it.first.isVerifiedCollective }
            )
            .take(maxPassages)
            .map { (record, score) ->
                RetrievedPassage(
                    id = record.id,
                    documentId = record.documentId,
                    documentTitle = record.documentTitle,
                    pageNumber = record.pageNumber,
                    text = record.text.trim(),
                    relevanceScore = score,
                    isVerifiedCollective = record.isVerifiedCollective
                )
            }
            .toList()
    }
}
