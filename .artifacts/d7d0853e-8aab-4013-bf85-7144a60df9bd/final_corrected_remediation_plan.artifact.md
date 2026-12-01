# 🎯 Plan de Correction Technique Final & Signatures (Sans Modification de Code)

Ce document intègre toutes les exigences obligatoires demandées pour finaliser la préparation de l'architecture, **sans modifier le moindre fichier source pour le moment**.

---

## 1. Exigences Intégrées au Plan

### 1. Rejet de `WaxType.SOFT` comme valeur par défaut
- Le résultat d'optimisation utilisera désormais un type nullable `nextRecommendedWax: WaxType?` et un statut explicite (`OptimizationStatus.VERIFIED`, `OptimizationStatus.UNVERIFIED`, `OptimizationStatus.EXCLUDED`, `OptimizationStatus.DESTROYED`).
- Si une règle est `UNVERIFIED`, `nextRecommendedWax` vaudra `null` et l'interface affichera explicitement « ⚠️ Règle non vérifiée » sans recommander de cire.

### 2. Condition `causticNeeded` affinée par slot et beequip
- Le déclenchement du Caustic ne sera plus un simple booléen global, mais sera validé spécifiquement pour le beequip, le slot en cours et la statistique ciblée d'après les règles du guide PDF.

### 3. Matrice complète des Tests Unitaires à implémenter
Le fichier de test `BeequipOptimizerEngineTest.kt` couvrira obligatoirement :
- **Statistique absente vs égale à 0.0** : Distinction stricte entre `null` (inconnue) et `0.0` (connue).
- **Token possédé vs absent** : Vérification de `ownedTokens` (ex: *Honey Mark*, *Token Link*).
- **Hard réussi vs échoué** : Suivi exact des objets `AppliedWaxSlot` (Pass vs Fail).
- **Plusieurs objectifs simultanés** : Gestion des priorités P1, P2, P3.
- **Historique avec slots manquants ou désordonnés** : Validation de la robustesse séquentielle.
- **Beequip exclu** : Signalement pour *Bottlecap*, *Camo Bandana*, etc.
- **Règle non vérifiée (Slots 1 à 5)** : Vérification du retour `null` / `UNVERIFIED`.
- **Priorité Caustic vs Hard vs Swirled** : Résolution des conflits lorsque plusieurs conditions se croisent.

### 4. Compatibilité avec les données actuelles
- Les structures existantes (`beequips.json`, `BeequipStat`, etc.) sont 100% préservées. Les surcouches typées (`AppliedWaxSlot`, `OptimizationStatus`) s'imbriquent sans casser l'existant.

### 5. Fichiers concernés et Signatures Exactes

#### Fichiers concernés :
1. `com/example/bsstimer/model/BeequipModel.kt`
2. `com/example/bsstimer/optimizer/BeequipOptimizerEngine.kt`
3. `com/example/bsstimer/ui/BeequipOptimizerScreen.kt`

#### Signatures exactes proposées :
```kotlin
enum class OptimizationStatus {
    VERIFIED,
    UNVERIFIED,
    EXCLUDED,
    DESTROYED,
    MAX_SLOTS_REACHED
}

data class AppliedWaxSlot(
    val slotNumber: Int,
    val waxType: WaxType,
    val succeeded: Boolean
)

data class OptimizationResult(
    val nextRecommendedWax: WaxType?, // null if unverified / excluded
    val status: OptimizationStatus,
    val successProbability: Double,
    val destructionRisk: Double,
    val totalSoftWax: Int,
    val totalHardWax: Int,
    val totalCausticWax: Int,
    val totalSwirledWax: Int,
    val explanation: String
)

object BeequipOptimizerEngine {
    fun optimize(
        beequip: Beequip,
        appliedWaxes: List<AppliedWaxSlot>,
        causticSucceeded: Boolean,
        goals: List<UserStatGoal>,
        ownedStatValues: Map<String, Double?>, // null = absent, not 0.0
        ownedTokens: Map<String, Boolean>,
        potential: Int,
        useGuideRules: Boolean
    ): OptimizationResult { ... }
}
```

---

## 6. Analyse des Risques de Régression
- **Risque** : Un utilisateur consultant un beequip non documenté pourrait être bloqué s'il n'y a pas de solution de repli sécurisée.
- **Mitigation** : Le mode Base (objectifs personnalisés P1/P2/P3 basés sur `causticNeeded` et le potentiel) restera toujours entièrement fonctionnel en secours si le mode Guide Officiel est désactivé.
