# 🔍 Phase 1 & 2 : Rapport d'Audit Initial & Matrice de Référence

Ce document consigne l'audit complet du code actuel (`BeequipOptimizerEngine.kt`, `BeequipOptimizerScreen.kt`, `beequips.json`) et établit la structure de la matrice de référence conformément aux directives de la mission critique.

---

## 1. Audit de l'implémentation actuelle (Phase 1)

### A. Problématiques identifiées dans le code actuel :
1. **Règles génériques et fallbacks** :
   - L'utilisation de `causticFirstBeequips` et `hardWax3TimesBeequips` applique des comportements uniformes qui ne reflètent pas fidèlement toutes les subtilités par slot du guide PDF.
   - Les branches `else -> Hard Wax` ou des recommandations par défaut risquent de fausser l'optimisation pour des beequips spécifiques.
2. **Incohérence des identifiants (IDs)** :
   - Le JSON (`beequips.json`) utilise des IDs standardisés (ex: `bottle_cap` pour *Bottlecap*), alors que le code de l'engine ou de l'UI pouvait utiliser des variantes (`bottlecap`). Une normalisation rigoureuse est requise.
3. **Gestion des Tokens (ex: *Honey Mark*, *Token Link*)** :
   - La recherche de tokens dans les noms de statistiques textuelles (`ownedStatValues`) est fragile. Les tokens possédés (`ownedTokens`) doivent être explicitement transmis au moteur de manière structurée.
4. **Structure de l'historique des Waxes (`waxHistory`)** :
   - L'utilisation de chaînes de caractères (ex: `"Hard Wax (Pass)"`) pour l'historique des cires manque de robustesse face à la casse ou aux évolutions. Un type structuré (ex: `AppliedWaxSlot` avec `Enum` pour le type de cire et `Boolean` pour le succès/échec) est indispensable.
5. **Gestion des slots max et des échecs Caustic** :
   - Le calcul du slot actuel doit strictement interdire de dépasser 5 slots et marquer l'arrêt définitif en cas de destruction par Caustic Wax.

---

## 2. Matrice de Référence des Règles du Guide (Phase 2)

La matrice suivante formalise les principes d'extraction des règles par beequip d'après le *Beequip Waxing Guide* :

| Beequip | 1st Wax | 2nd Wax | 3rd Wax | 4th Wax | 5th Wax | Exclusions / Notes |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Bottlecap** | — | — | — | — | — | Exclu du guide (non recommandé) |
| **Camo Bandana** | — | — | — | — | — | Exclu du guide (non recommandé) |
| **Electric Candle** | — | — | — | — | — | Exclu du guide (non recommandé) |
| **Pink Eraser** | — | — | — | — | — | Exclu du guide (non recommandé) |
| **Thimble** | — | — | — | — | — | Exclu du guide (non recommandé) |
| **Warm Scarf** | — | — | — | — | — | Exclu du guide (non recommandé) |
| **Smiley Sticker** | Caustic | Si Honey Mark ➔ Hard, Sinon ➔ Swirl | Idem | Idem | Idem | Requiert Honey Mark (token) |
| **Candy Ring** | Conditionnel (<3 HaH ➔ Caustic, >=4 ➔ Hard) | Selon Honey Per Goo / HaH / Hard Fail | Selon Honey Per Goo / HaH | Selon Honey Per Goo / HaH | Selon Honey Per Goo / HaH / Turpentine | Tables de potentiel et Debug Worthy |
| **Whistle** | Caustic | Selon SCP / Melody / Potential | Selon SCP / Melody / Potential | Selon SCP / Melody / Potential | Selon SCP / Melody / Potential | Règles d'arrêt strictes |
