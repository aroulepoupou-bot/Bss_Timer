package com.example.bsstimer.ai.rag

/** Version-controlled guidance shipped with every build; add reviewed Discord corrections here. */
object BundledKnowledgeRepository {
    private val earlyRedColorTerms = setOf("red", "rouge", "rojo", "roja")
    private val earlyRedAdviceTerms = setOf(
        "early", "earlygame", "earlyhive", "earlyred", "switch", "switching", "go", "aller", "passer", "changer",
        "bien", "bon", "bonne", "should", "good", "worth", "when", "quand", "tot", "temprano", "temprana", "deberia"
    )

    fun appliesTo(record: KnowledgeRecord, normalizedQuery: String): Boolean {
        if (record.documentId != "bundled_early_red_guidance") return true
        val queryTerms = normalizedQuery.split(' ').toSet()
        return queryTerms.any(earlyRedColorTerms::contains) && queryTerms.any(earlyRedAdviceTerms::contains)
    }

    val EARLY_RED_ANSWER_EN = """
        Usually, do not switch to an early red hive if your main goal is fast, efficient progression. Red is costly and needs a prepared hive and gear to perform well. Community advice commonly points to roughly 2 Qd honey, a high-level and mostly gifted hive, a strong Scorch Saw SSA, Dark Scythe, Digital Bee support, and several useful alt accounts before committing. These are community preparation guidelines, not hard in-game requirements, and the exact threshold varies. If red is simply more fun, the player can still choose it, while expecting slower honey and more setup. Ask about bee count, hive level, SSA, gear, honey, and available alts before tailoring the recommendation.
    """.trimIndent()

    val EARLY_RED_ANSWER_FR = """
        En general, ne passe pas early red si ton objectif principal est de progresser et de faire du miel efficacement. La ruche rouge coute cher et demande une ruche et un equipement bien prepares. Les conseils de la communaute recommandent souvent environ 2 Qd de miel, une ruche de haut niveau presque entierement douee, une bonne SSA Scorch Saw, la Dark Scythe, le soutien de Digital Bee et plusieurs comptes secondaires utiles avant de s'engager. Ce sont des reperes communautaires, pas des conditions obligatoires du jeu, et le seuil exact varie. Si le rouge te plait davantage, tu peux quand meme le choisir, en sachant que la progression et la preparation seront plus lentes. Pour un conseil personnalise, demande le nombre d'abeilles, le niveau de ruche, la SSA, l'equipement, le miel et les alts disponibles.
    """.trimIndent()

    val records = listOf(
        KnowledgeRecord(
            id = 1001,
            documentId = "bundled_early_red_guidance",
            documentTitle = "BSS Assistant Curated Guidance - Early Red",
            pageNumber = 0,
            text = """
                QUESTION / INTENT ALIASES:
                est ce que aller early red c est bien; est-ce bien de passer rouge tot; should I go early red; is early red good; should I switch to a red hive early; early red hive recommendation; red hive too early; when should I switch to red; early-game red hive.

                ENGLISH ANSWER:
                $EARLY_RED_ANSWER_EN

                REPONSE FRANCAISE:
                $EARLY_RED_ANSWER_FR

                SCOPE:
                This is advice about the timing and cost of changing hive color. It is not an Ant Amulet stat guide and does not recommend replacing Ant Amulet pollen stats. Ask for the player's progression before making a personalized switch recommendation.

                PROVENANCE:
                Curated from the developer's submitted correction and community guidance. Community sources: https://www.reddit.com/r/BeeSwarmSimulator/comments/1yah1q3/shouldis_it_possible_for_me_to_go_red_hive/ and https://www.reddit.com/r/BeeSwarmSimulator/comments/1y8nvdj/did_i_switch_too_early/ . The 2 Qd figure is a community rule of thumb, not a universal or in-game requirement. BSSMeta describes red as an expensive hive focused on active boosts and boss fights: https://bssmeta.org/guides/hive-meta .
            """.trimIndent()
        )
    )
}
