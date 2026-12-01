# 🛠️ Plan de Correction & Rapport de Bugs Techniques (Beequip Waxing Tool)

Ce document consigne les bugs techniques identifiés dans le moteur actuel, la stratégie de sécurité (affichage de « Règle non vérifiée » pour les cas incertains), la proposition de correction architecturale et les spécifications de tests unitaires, **sans avoir modifié le moindre fichier source**.

---

## 1. Identification des Bugs Techniques (avec Preuves)

1. **Bug n° 1 : Recherche textuelle des Tokens (ex: *Honey Mark*, *Token Link*)**
   - *Preuve* : Le moteur actuel vérifiait `ownedStatValues.keys.any { it.contains("Honey Mark") }` ou `ownedStatNames`, alors que les tokens possédés sont stockés dans `ownedTokens` (checkboxes séparées dans l'interface).
   - *Conséquence* : Un joueur possédant le token *Honey Mark* pouvait ne pas être reconnu par le moteur pour le *Smiley Sticker*, faussant la recommandation vers *Swirl* au lieu de *Hard Wax*.
2. **Bug n° 2 : Confusion entre Statistique Absente et Statistique Négale à 0.0**
   - *Preuve* : L'utilisation de `toDoubleOrNull() ?: 0.0` dans l'évaluation des seuils (ex: *Candy Ring* avec *Honey at Hive* ou *Honey Per Goo*) transformait une donnée non saisie par l'utilisateur en `0.0`.
   - *Conséquence* : Le moteur pouvait interpréter une absence de saisie comme "Inférieur à 3" et recommander un Caustic à tort.
3. **Bug n° 3 : Comptage fragile des Hard Waxes Réussies**
   - *Preuve* : La vérification `waxHistory.count { it.contains("Hard") && it.contains("Pass") }` dépendait de la mise en forme textuelle de l'historique.
   - *Conséquence* : Un changement de format de texte dans l'UI pouvait corrompre les conditions des slots 4 et 5 (ex: *Elf Cap*, *Paper Angel*, *Reindeer Antlers*).
4. **Bug n° 4 : Fallback générique sur Hard Wax**
   - *Preuve* : Les branches `else` de certains beequips basculaient par défaut sur `Hard Wax` au lieu de reconnaître une absence de règle vérifiée.

---

## 2. Stratégie de Sécurité : « Règle non vérifiée »

Pour éliminer toute règle inventée ou approximation :
- Si un beequip ou un slot spécifique ne dispose pas d'une règle formellement confirmée dans le guide PDF (`NON VÉRIFIÉ`), le moteur ne doit **jamais** deviner ou appliquer un fallback générique.
- Il retournera un résultat structuré explicite :
  - `nextRecommendedWax = WaxType.SOFT` (ou un indicateur neutre).
  - `successProbability = 0.0`
  - `explanation = "⚠️ Règle non vérifiée ou non documentée pour ce beequip à ce slot. Aucune recommandation automatique n'est générée par sécurité."`

---

## 3. Proposition de Correction (Moteur & UI)

1. **Typage strict de l'historique (`AppliedWaxSlot`)** :
   - Remplacer les listes de `String` par `List<AppliedWaxSlot>` contenant `slotNumber`, `waxType` (Enum) et `succeeded` (Boolean).
2. **Transmission explicite des Tokens (`ownedTokens`)** :
   - Transmettre `ownedTokens: Map<String, Boolean>` au moteur de calcul pour évaluer avec certitude *Honey Mark*, *Token Link*, etc.
3. **Gestion rigoureuse des données manquantes** :
   - Introduire un type de retour ou un système de `Double?` (nullable) pour distinguer une valeur non renseignée (`null`) d'une valeur valant réellement `0.0`.

---

## 4. Spécifications des Tests Unitaires à Implémenter

Les tests unitaires devront couvrir :
1. **Cas confirmés** :
   - *Smiley Sticker* avec token *Honey Mark* possédé ➔ Recommande *Hard Wax*.
   - *Smiley Sticker* sans token *Honey Mark* ➔ Recommande *Swirl*.
   - *Candy Ring* avec *Honey at Hive < 3.0* ➔ Recommande *Caustic*.
2. **Cas d'échec / réussite de Hard Wax** :
   - Compteur exact de Hard Waxes réussies (Pass vs Fail).
3. **Cas Caustic Obligatoire** :
   - Priorité absolue lorsque `causticNeeded = true` et non réussi.
4. **Cas Non Documenté / Incertain** :
   - Retourne l'avertissement explicite `Règle non vérifiée` sans recommandation hasardeuse.

---

## 5. Plan de Correction en Étapes

1. **Étape A** : Mettre à jour `BeequipModel.kt` pour structurer l'historique (`AppliedWaxSlot`) et les types de données.
2. **Étape B** : Mettre à jour `BeequipOptimizerEngine.kt` pour intégrer le signalement « Règle non vérifiée » et la vérification rigoureuse des tokens (`ownedTokens`) et des types de cires.
3. **Étape C** : Mettre à jour `BeequipOptimizerScreen.kt` pour transmettre proprement `ownedTokens` et l'historique typé.
4. **Étape D** : Exécuter tous les tests unitaires et les builds Debug & Release.
