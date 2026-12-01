# 🟢 Feu Vert Technique Définitif & Stratégie de Migration

Ce document formalise les derniers ajustements demandés et constitue le feu vert technique avant l'implémentation, **sans avoir modifié le moindre fichier source**.

---

## 1. Ajustements Validés

### A. Définition précise du statut `DESTROYED`
- Le statut `OptimizationStatus.DESTROYED` est déclenché **exclusivement** lorsqu'un **Caustic Wax a échoué** (`waxType == WaxType.CAUSTIC && !succeeded`).
- Un échec de *Hard Wax* (`WaxType.HARD && !succeeded`) ne détruit **jamais** le beequip : il marque simplement l'échec de la tentative et incrémente l'historique sans risque de destruction.

### B. Validation rigoureuse de l'historique par le moteur
Avant de calculer la recommandation, le moteur validera l'intégrité de la liste `appliedWaxes` :
1. **Bornes** : Chaque slot doit être compris entre 1 et 5.
2. **Unicité** : Aucun doublon de numéro de slot.
3. **Séquentialité** : Pas de trou dans l'historique chronologique (ex: pas de slot 3 renseigné si le slot 2 est vide).
4. **Cohérence** : Le slot actuel à recommander doit être strictement égal au nombre de cires valides + 1.

### C. Nullabilité des Probabilités et Risques (`Double?`)
- `successProbability: Double?` et `destructionRisk: Double?` vaudront `null` lorsque les valeurs ne sont pas mathématiquement simulées ou définies par les sources (notamment pour les règles `UNVERIFIED` ou les calculs de base non déterministes).
- Aucune information manquante ne sera remplacée par `0.0` par défaut.

### D. Séparation stricte Mode Base vs Mode Guide
- **Mode Base (`useGuideRules = false`)** : Utilise exclusivement les règles de priorités personnalisées (P1/P2/P3) et le besoin en caustique (`causticNeeded`). Il ne prétend jamais appliquer les règles du guide officiel.
- **Mode Guide (`useGuideRules = true`)** : Utilise exclusivement les arbres de décision de la matrice de référence.

---

## 2. Stratégie de Migration & Analyse des Appels à `optimize()`

### A. Fichiers concernés par la migration :
1. **`app/src/main/java/com/example/bsstimer/model/BeequipModel.kt`**
   - Ajout de l'enum `OptimizationStatus`.
   - Ajout du type structuré `AppliedWaxSlot`.
   - Mise à jour de `OptimizationResult` (`nextRecommendedWax: WaxType?`, `status`, `successProbability: Double?`, `destructionRisk: Double?`).
2. **`app/src/main/java/com/example/bsstimer/optimizer/BeequipOptimizerEngine.kt`**
   - Mise à jour de la fonction `optimize(...)` pour accepter `appliedWaxes: List<AppliedWaxSlot>`, `ownedTokens: Map<String, Boolean>`, et `useGuideRules: Boolean`.
   - Implémentation de la validation d'historique et du statut `UNVERIFIED`.
3. **`app/src/main/java/com/example/bsstimer/ui/BeequipOptimizerScreen.kt`**
   - Transmission de `ownedTokens` et de l'historique typé `AppliedWaxSlot`.
   - Adaptation de l'affichage des résultats aux nouveaux statuts (gestion de `null` et affichage de « Règle non vérifiée »).
4. **`app/src/test/java/com/example/bsstimer/optimizer/BeequipOptimizerEngineTest.kt`**
   - Implémentation des tests unitaires complets couvrant les 8 cas exigés.

---

## 3. Tests à Exécuter après Implémentation
1. Test unitaire : Distinction statistique absente (`null`) vs 0.0.
2. Test unitaire : Vérification effective des tokens possédés (`ownedTokens`).
3. Test unitaire : Comptage exact des Hard Waxes réussies (Pass vs Fail).
4. Test unitaire : Gestion du statut `DESTROYED` suite à un Caustic raté.
5. Test unitaire : Validation d'intégrité de l'historique (trous, doublons, bornes).
6. Test unitaire : Comportement des beequips exclus (*Bottlecap*, etc.).
7. Test unitaire : Comportement du statut `UNVERIFIED` (retour `null` et message d'avertissement).
8. Compilation Gradle Debug et Release sans erreur ni avertissement.
