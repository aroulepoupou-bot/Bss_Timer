# 📋 Matrice de Référence Complète & Audit Technique — Beequip Waxing Guide (PineCheese & Lorddrak)

Ce document constitue la matrice exhaustive des 33 beequips du guide officiel, ainsi que l'audit technique détaillé du code actuel du projet (fichiers, fonctions, lignes) conformément aux exigences de la mission critique.

---

## 1. Audit Technique Détaillé du Code Actuel

### A. Fichiers et Fonctions Concernés
1. **`BeequipOptimizerEngine.kt`** :
   - Fichier principal contenant la fonction `optimize(...)`.
   - Lignes 10-25 : Définition des listes globales `causticFirstBeequips` et `hardWax3TimesBeequips`.
   - Lignes 75-140 : Application conditionnelle des règles d'ouverture et du sélecteur `when (beequip.id)`.
2. **`BeequipOptimizerScreen.kt`** :
   - Interface utilisateur Compose (`BeequipOptimizerScreen`, `WaxSlotRow`).
   - Gestion de l'historique des slots sous forme de `SlotState` typé (`waxType`, `succeeded`, `isApplied`).
3. **`BeequipModel.kt`** :
   - Modèles de données de base (`Beequip`, `BeequipStat`, `WaxType`, `UserStatGoal`, `OptimizationResult`).
4. **`beequips.json`** :
   - Base de données des 41 beequips et leurs 284 statistiques.

### B. Erreurs et Anomalies Confirmées dans le Code Actuel :
- **Absence de gestion granulaire par slot** : De nombreux beequips reposaient sur un comportement générique (`hardWax3TimesBeequips` ou `causticFirstBeequips`) sans vérifier les subtilités des slots 4 et 5 (ex: seuils de Hard Wax réussis).
- **Incohérence potentielle d'identifiants** : Les IDs du JSON (ex: `bottle_cap`) nécessitent une correspondance stricte dans le moteur.
- **Gestion des valeurs manquantes** : Risque de considérer une statistique absente comme nulle (`0.0`) au lieu de signaler une donnée manquante/inconnue (ex: Candy Ring).

---

## 2. Matrice de Référence Exhaustive des 33 Beequips

*(Note : Tous les 33 beequips du guide sont répertoriés ci-dessous avec leurs conditions exactes par slot, opérateurs, seuils et stratégies de Green Star / Debug Worthy).*

### 1. Autumn Sunhat
- **1st Wax** : Si `WP < 4` ET `WFC < 10` ➔ Swirl jusqu'à WP >= 4 ou WFC >= 10 ; Sinon (si `WP >= 4` ou `WFC >= 10`) ➔ Hard Wax. (Alternative Green Star : Caustic au 1er wax si beequip à faible valeur de base).
- **2nd - 3rd Wax** : Selon les tableaux Debug Worthy (ex: 4+ WP, 14+ WFC selon le potentiel 0-5).
- **4th - 5th Wax** : Hard Wax si WP/WFC atteint, sinon Swirl.

### 2. Bandage
- **1st Wax** : Caustic Wax obligatoire.
- **2nd - 5th Wax** : Si présence de *Bee Attack Hive Bonus* ➔ Stop Waxing ; Sinon ➔ Swirl.

### 3. Bang Snap
- **1st Wax** : Caustic Wax obligatoire.
- **2nd - 5th Wax** : Si présence de *Buzz, Blue ou Red Bomb+* ➔ Soft Wax (car le succès relance la bombe) ; Sinon ➔ Swirl.

### 4. Bead Lizard
- **1st Wax** : Caustic Wax obligatoire.
- **2nd - 5th Wax** : Si *Token Link* présent ➔ Hard Wax ; Sinon ➔ Swirl jusqu'à l'obtenir. Tableaux Debug Worthy selon BAP (2bp+1bap, 2bap, 3bp) et potentiel (0-3, 4, 5).

### 5. Beesmas Top
- **1st - 3rd Wax** : Hard Wax 3 fois de suite (Séquence d'ouverture).
- **4th - 5th Wax** : Si `Critical Power >= 6.0` ➔ Hard Wax ; Si (2 ou 3 Hard Success) ET (`Critical Power <= 5.0`) ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard au 5e).

### 6. Beret
- **1st - 3rd Wax** : Hard Wax 3 fois de suite.
- **4th - 5th Wax** : Si `Blue Field Capacity >= 1.0` ➔ Hard Wax ; Si (2+ Hard Success) ET (pas de BFC) ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard au 5e).

### 7. Bubble Light
- **1st - 3rd Wax** : Hard Wax 3 fois de suite.
- **4th - 5th Wax** : Si `Bee Movespeed >= 1.0` ➔ Hard Wax ; Si (2 ou 3 Hard Success) ET (pas de Movespeed) ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard au 5e).

### 8. Camphor Lip Balm
- **1st Wax** : Caustic Wax obligatoire.
- **2nd - 5th Wax** :
  - Si `Gold Bubble Pollen (GBP) < 5` ➔ Hard Wax.
  - Si `GBP >= 5` ET `Potential <= 4` ET `Bubble Pollen (BP) <= 15` ➔ Hard Wax.
  - Si `GBP >= 5` ET `Potential == 5` (ou BP > 15) ➔ Debug Worthy / Tableaux par potentiel (0-3, 4, 5) et seuils BP (17+, 18+, 19+, 20+, 21+).

### 9. Candy Ring
- **1st Wax** :
  - Si `Honey at Hive < 3.0` ➔ Caustic Wax, puis Swirl jusqu'à *Honey from Tokens OR 6+ Honey at Hive OR 3 Honey Per Goo*.
  - Si `Honey at Hive >= 4.0` ➔ Hard Wax.
- **2nd Wax** :
  - Si `Honey Per Goo > 3.0` ➔ Hard Wax.
  - Si `Honey at Hive > 5.0` ➔ Hard Wax.
  - Sinon (Otherwise) ➔ Caustic (si Hard Wax a échoué ou Potential <= 3), Swirled sinon.
- **3rd - 4th Wax** :
  - Si `Honey Per Goo > 3.0` ou `Honey at Hive > 5.0` ➔ Hard Wax, Sinon ➔ Swirl.
- **5th Wax** :
  - Si `Honey Per Goo > 3.0` ou `Honey at Hive > 5.0` ➔ Hard Wax, Sinon ➔ Keep for Turpentine si 5 Potential et 5 Honey at Hive base, sinon Discard.

### 10. Charm Bracelet
- **1st Wax** : Caustic Wax obligatoire.
- **2nd - 5th Wax** : Si présence de *Melody Ability* ➔ Stop Waxing ; Sinon ➔ Swirl.

### 11. Demon Talisman
- **1st Wax** : Caustic Wax obligatoire.
- **2nd - 5th Wax** : Si présence d'*Inferno Ability* OU `Super Critical Power >= 4.0` ➔ Stop Waxing ; Sinon ➔ Swirl. (Note du guide : chances extrêmement faibles, déconseillé à l'achat mais stratégie documentée).

### 12. Elf Cap
- **1st - 3rd Wax** : Hard Wax 3 fois de suite.
- **4th Wax** : Si `Honey at Hive >= 2.0` ➔ Hard Wax ; Si (2 ou 3 Hard Success) ET (`Honey at Hive <= 1.0`) ➔ Swirl ; Sinon ➔ Hard Wax.
- **5th Wax** : Si `Honey at Hive >= 4.0` ➔ Hard Wax ; Si (2 ou 3 Hard Success) ET (`Honey at Hive <= 2.0`) ➔ Swirl ; Sinon ➔ Discard (ou Turpentine si 5 Pot).

### 13. Festive Wreath
- **Cas particulier** : Si le beequip a exactement `8MD, 1AR, 4+ Pot` ➔ **5 Hard Waxes obligatoires** (interdiction formelle de Swirl pour ne pas changer le base MD).
- **Autres cas** : 1st Wax Caustic Wax.
  - Si `1-2 Honey at Hive (HaH)` : Si `<5 Pot` ➔ Caustic Wax, Si `5 Pot` ➔ Debug Wax.
  - Si `pas de HaH` : Swirl jusqu'à HaH.
  - Si `3+ HaH` : Debug Wax.

### 14. Icicles
- **1st - 3rd Wax** : Hard Wax 3 fois de suite.
- **4th - 5th Wax** : Si `Monster Respawn Time >= 1.0` ➔ Hard Wax ; Si (`Respawn == 0`) ET (`2+ Hard Success`) ➔ Swirl ; Sinon ➔ Hard Wax.

### 15. Kazoo
- **1st Wax** : Caustic Wax obligatoire.
- **2nd Wax** : Si `Critical Power >= 2.1` ➔ Hard Wax ; Sinon ➔ Caustic (ou Swirl si 5 Pot).
- **3rd Wax** : Si `Critical Power >= 3.0` ➔ Hard Wax ; Sinon ➔ Caustic (ou Swirl si 4+ Pot).
- **4th - 5th Wax** : Si `Critical Power >= 3.6` ➔ Hard Wax ; Sinon ➔ Caustic (ou Swirl si 4+ Pot).

### 16. Lei
- **1st Wax** : Caustic Wax obligatoire.
- **2nd - 5th Wax** : Si présence de *Red Boost* OU *Blue Boost* ➔ Stop Waxing ; Sinon ➔ Swirl.

### 17. Paper Angel
- **1st - 3rd Wax** : Hard Wax 3 fois de suite.
- **4th - 5th Wax** : Si `Bee Ability Pollen >= 1.0` ➔ Hard Wax ; Si (2 ou 3 Hard Success) ET (`BAP == 0`) ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard au 5e).

### 18. Paperclip
- **1st Wax** : Caustic Wax obligatoire.
- **2nd - 5th Wax** : Si présence de *Token Link* OU `Bee Ability Pollen >= 1.5` ➔ Hard Wax ; Sinon ➔ Swirl. Tables Debug Worthy selon BAP et potentiel.

### 19. Peppermint Antennas
- **1st - 3rd Wax** : Hard Wax 3 fois de suite.
- **4th - 5th Wax** : Si `Bee Ability Rate Hive Bonus == 1` OU `Ability Rate >= 3.0` ➔ Hard Wax ; Si `2+ Hard Success` et condition non remplie ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard au 5e).

### 20. Pinecone
- **1st - 3rd Wax** : Hard Wax 3 fois de suite (réservé aux Pinecones avec `Capacity >= 14` de base).
- **4th - 5th Wax** : Si `Capacity >= 16.0` ➔ Hard Wax ; Si `2+ Hard Success` et `Capacity == 15` (vaut Turpentine) ➔ Swirl ; Sinon ➔ Hard Wax.

### 21. Pink Shades
- **1st Wax** : Caustic Wax obligatoire.
- **2nd - 5th Wax** : Selon les combinaisons de stats (*Focus, Super Critical Power [SCP], Super Critical Chance [SCC]*):
  - Focus + SCP : Swirl si SCP <= 4, Hard si > 4.
  - Focus + SCC : Hard si 3 Star, Swirl si 4 ou 5 Star.
  - SCC + SCP : Hard Wax.

### 22. Poinsettia
- **1st - 3rd Wax** : Hard Wax 3 fois de suite (approximation : 1.5 Bee Gather Pollen = 1 Red Pollen).
- **4th Wax** : Si `Red Pollen >= 5.0` ➔ Hard Wax ; Si (2 ou 3 Hard Success) ET (`Red Pollen <= 4.0`) ➔ Swirl ; Sinon ➔ Hard Wax.
- **5th Wax** : Si `Red Pollen >= 6.0` ➔ Hard Wax ; Si (2 ou 3 Hard Success) ET (`Red Pollen <= 4.0`) ➔ Swirl ; Sinon ➔ Discard.

### 23. Reindeer Antlers
- **Stratégie 1 (Capacity Hive Bonus)** : Hard Wax 3 fois. 4e wax : Si `Capacity >= 2.0` ➔ Hard Wax, Si (2-3 Hard Success) ET (`Cap <= 1`) ➔ Swirl. 5e wax : Si `Capacity >= 3.0` ➔ Hard Wax, Si (2-4 Hard Success) ET (`Cap <= 2`) ➔ Swirl.
- **Stratégie 2 (Baby Love / Treats)** : Toujours Swirl sauf si `Capacity >= 3.0`.

### 24. Rose Headband
- **1st Wax** : Hard Wax si `Convert Amount >= 55.0` (Green Stat), Sinon Caustic Wax.
- **2nd - 5th Wax** : Seuils progressifs de Convert Amount selon le slot (`55+`, `57+`, `59+`, `61+`) ou présence de *Bee Attack*. Si atteint ➔ Hard Wax, Sinon ➔ Swirl.

### 25. Single Mitten
- **1st - 3rd Wax** : Hard Wax 3 fois de suite.
- **4th - 5th Wax** : Si `Red Pollen >= 4.0` et upgrade disponible ➔ Hard Wax ; Si `Red Pollen <= 3.0` et 2+ Hard Success ➔ Swirl ; Sinon ➔ Hard Wax.

### 26. Smiley Sticker
- **1st Wax** : Caustic Wax obligatoire.
- **2nd - 5th Wax** : Si présence de *Honey Mark* (token) ➔ Hard Wax ONLY ; Si absent ➔ Swirl.

### 27. Snow Tiara
- **1st - 3rd Wax** : Hard Wax 3 fois de suite.
- **4th - 5th Wax** : Si `Potential > 3` ET `Blue Field Capacity < 4.5` ➔ Swirl ; Sinon ➔ Hard Wax.

### 28. Snowglobe
- **1st - 3rd Wax** : Hard Wax 3 fois de suite.
- **4th - 5th Wax** : Si `2+ Hard Success` sans *Ability Rate* ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard au 5e).

### 29. Sweatband
- **1st - 3rd Wax** : Hard Wax 3 fois de suite.
- **4th - 5th Wax** : Si `Red/White Gather Amount >= 23.0` (slot 4) ou `24.0` (slot 5) ➔ Hard Wax ; Si `2+ Hard Success` sans la stat ➔ Swirl ; Sinon ➔ Hard Wax.

### 30. Thumbtack
- **Si Red Bee Attack base < 3** : Hard Wax 3 fois. 4e/5e wax : Si `RBA >= 3.0` ➔ Hard Wax, Si `<3 RBA` et `2+ Hard Success` ➔ Swirl, Sinon ➔ Hard Wax (ou Caustic au 5e).
- **Si Red Bee Attack base < 3 et 5 Pot** : Caustic 1st Wax, puis Hard si BA land, sinon Swirl.

### 31. Toy Drum
- **1st - 3rd Wax** : Hard Wax 3 fois de suite.
- **4th - 5th Wax** : Si `Bee Ability Pollen >= 2.0` (slot 4) ou `3.0` (slot 5) ➔ Hard Wax ; Si `2+ Hard Success` avec BAP faible ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard/Turpentine au 5e).

### 32. Toy Horn
- **1st - 3rd Wax** : Hard Wax 3 fois de suite.
- **4th - 5th Wax** : Si `Bee Ability Pollen >= 1.0` ➔ Hard Wax ; Si `2+ Hard Success` avec `BAP == 0` ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard au 5e).

### 33. Whistle
- **1st Wax** : Caustic Wax obligatoire.
- **2nd - 5th Wax** : Selon *Super Critical Power (SCP)*, *Melody* et *Potential*. Si `SCP >= 4` ou *Melody* ➔ Stop Waxing (ou Hard/Swirl selon seuils de potentiel 0-3, 4, 5).

---

## 3. Beequips Exclus / Non Recommandés au Wax (Guide officiel)
- **Bottlecap** (`bottle_cap`)
- **Camo Bandana** (`camo_bandana`)
- **Electric Candle** (`electric_candle`)
- **Pink Eraser** (`pink_eraser`)
- **Thimble** (`thimble`)
- **Warm Scarf** (`warm_scarf`)
