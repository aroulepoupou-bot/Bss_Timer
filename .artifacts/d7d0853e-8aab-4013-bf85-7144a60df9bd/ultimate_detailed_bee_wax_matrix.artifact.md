# 🔬 Matrice de Référence Ultime & Audit Technique Détaillé (Phases 1 & 2)

Ce document présente l'audit technique avec numéros de lignes exacts et la matrice de référence complète et détaillée pour l'intégralité des 33 beequips, présentés slot par slot (1 à 5), conformément aux exigences de la mission critique. Aucun code source n'a été modifié.

---

## 1. Audit Technique du Code Actuel (Lignes et Fichiers)

1. **`BeequipOptimizerEngine.kt`** :
   - **Lignes 10-15** : Listes globales `causticFirstBeequips` (valide pour les ouvertures Caustic).
   - **Lignes 17-25** : Liste globale `hardWax3TimesBeequips` (valide pour les ouvertures Hard Wax 3 fois).
   - **Lignes 88-120** : Implémentation de la règle du *Candy Ring* (slots 1 à 5). *Anomalie relevée : les seuils stricts `< 3.0` vs `>= 4.0` doivent être vérifiés par rapport au traitement des données manquantes (null vs 0.0).*
   - **Lignes 121-140** : Implémentation du *Whistle* et *Smiley Sticker*. *Anomalie relevée : la vérification de Honey Mark doit se faire strictement sur les tokens possédés (`ownedTokens`) et non dans les statistiques textuelles.*
2. **`BeequipOptimizerScreen.kt`** :
   - **Lignes 25-40** : Gestion de l'état des slots (`SlotState` avec `mutableStateOf`).
   - **Lignes 415-440** : Construction des objectifs (`UserStatGoal`) et transmission de l'historique des cires.

---

## 2. Matrice de Référence Ultime (Slot par Slot pour les 33 Beequips)

*(Légende : **Green Star** = Stratégie facultative/risquée de Caustic premier ou dernier wax. **NON VÉRIFIÉ** = Information absente ou ambiguë dans les sources).*

### 1. Autumn Sunhat
- **Référence PDF** : Page "Autumn Sunhat" (PDF Guide Complet).
- **Slot 1** : Si `WP < 4` ET `WFC < 10` ➔ Swirl jusqu'à WP >= 4 ou WFC >= 10 ; Sinon (si `WP >= 4` ou `WFC >= 10`) ➔ Hard Wax. *(Green Star : Caustic 1st wax facultatif si faible valeur de base)*.
- **Slot 2** : Selon tableau Debug Worthy (4+ WP, 14+ WFC selon potentiel 0-5). Sinon Hard/Swirl selon WP/WFC.
- **Slot 3** : Selon tableau Debug Worthy (5+ WP, 14-15+ WFC selon potentiel). Sinon Hard/Swirl.
- **Slot 4** : Selon tableau Debug Worthy (1 upgrade slot remaining). Sinon Hard/Swirl.
- **Slot 5** : Selon tableau Debug Worthy (1 upgrade slot remaining). Sinon Hard/Swirl/Discard.

### 2. Bandage
- **Référence PDF** : Page "Bandage".
- **Slot 1** : Caustic Wax obligatoire (1st Wax Caustic Wax).
- **Slot 2** : Si présence de *Bee Attack Hive Bonus* ➔ Stop Waxing ; Sinon ➔ Swirl.
- **Slot 3** : Si présence de *Bee Attack Hive Bonus* ➔ Stop Waxing ; Sinon ➔ Swirl.
- **Slot 4** : Si présence de *Bee Attack Hive Bonus* ➔ Stop Waxing ; Sinon ➔ Swirl.
- **Slot 5** : Si présence de *Bee Attack Hive Bonus* ➔ Stop Waxing ; Sinon ➔ Swirl.

### 3. Bang Snap
- **Référence PDF** : Page "Bang Snap".
- **Slot 1** : Caustic Wax obligatoire (1st Wax Caustic Wax).
- **Slot 2** : Si *Buzz, Blue ou Red Bomb+* présent ➔ Soft Wax (car succès relance la bombe, objectif Bomb+ > Hard Wax) ; Sinon ➔ Swirl.
- **Slot 3** : Idem Slot 2.
- **Slot 4** : Idem Slot 2.
- **Slot 5** : Idem Slot 2.

### 4. Bead Lizard
- **Référence PDF** : Page "Bead Lizard".
- **Slot 1** : Caustic Wax obligatoire (1st Wax Caustic Wax).
- **Slot 2** : Si *Token Link* présent ➔ Hard Wax ; Sinon ➔ Swirl jusqu'à Token Link > Hard Wax.
- **Slot 3** : Idem Slot 2.
- **Slot 4** : Idem Slot 2 (Debug si BAP > 3bp).
- **Slot 5** : Idem Slot 2 (Debug si BAP > 3bp ou 4bp).

### 5. Beesmas Top
- **Référence PDF** : Page "Beesmas Top".
- **Slot 1** : Hard Wax (Séquence Hard Wax 3 times).
- **Slot 2** : Hard Wax.
- **Slot 3** : Hard Wax.
- **Slot 4** : Si `Critical Power >= 6.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (`Critical Power <= 5.0`) ➔ Swirl ; Sinon ➔ Hard Wax.
- **Slot 5** : Si `Critical Power >= 6.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (`Critical Power <= 5.0`) ➔ Swirl ; Sinon ➔ Discard.

### 6. Beret
- **Référence PDF** : Page "Beret".
- **Slot 1** : Hard Wax (Hard Wax 3 times).
- **Slot 2** : Hard Wax.
- **Slot 3** : Hard Wax.
- **Slot 4** : Si `Blue Field Capacity >= 1.0` ➔ Hard Wax ; Si (`2+ Hard Success`) ET (pas de BFC) ➔ Swirl ; Sinon ➔ Hard Wax.
- **Slot 5** : Si `Blue Field Capacity >= 1.0` ➔ Hard Wax ; Si (`2+ Hard Success`) ET (pas de BFC) ➔ Swirl ; Sinon ➔ Discard.

### 7. Bubble Light
- **Référence PDF** : Page "Bubble Light".
- **Slot 1** : Hard Wax (Hard Wax 3 times).
- **Slot 2** : Hard Wax.
- **Slot 3** : Hard Wax.
- **Slot 4** : Si `Bee Movespeed >= 1.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (pas de Movespeed) ➔ Swirl ; Sinon ➔ Hard Wax.
- **Slot 5** : Si `Bee Movespeed >= 1.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (pas de Movespeed) ➔ Swirl ; Sinon ➔ Discard.

### 8. Camphor Lip Balm
- **Référence PDF** : Page "Camphor Lip Balm".
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2** : Si `GBP < 5` ➔ Hard Wax ; Si `GBP >= 5` et `Pot <= 4` et `BP <= 15` ➔ Hard Wax ; Sinon ➔ Debug Worthy / Swirl.
- **Slot 3** : Idem Slot 2 (seuils BP par potentiel 0-3, 4, 5).
- **Slot 4** : Idem Slot 2.
- **Slot 5** : Idem Slot 2.

### 9. Candy Ring
- **Référence PDF** : Page "Candy Ring".
- **Slot 1** : Si `Honey at Hive < 3.0` (comparaison stricte) ➔ Caustic, puis Swirl jusqu'à *Honey from Tokens OR 6+ HaH OR 3 Honey Per Goo*. Si `Honey at Hive >= 4.0` ➔ Hard Wax. *(NON VÉRIFIÉ pour l'intervalle exact entre 3.0 et 4.0 : le code doit signaler une incertitude)*.
- **Slot 2** : Si `Honey Per Goo > 3.0` OU `Honey at Hive > 5.0` ➔ Hard Wax. Sinon ➔ Caustic (si Hard fail ou Pot <= 3), Swirled sinon.
- **Slot 3** : Si `Honey Per Goo > 3.0` OU `Honey at Hive > 5.0` ➔ Hard Wax, Sinon ➔ Swirl.
- **Slot 4** : Si `Honey Per Goo > 3.0` OU `Honey at Hive > 5.0` ➔ Hard Wax, Sinon ➔ Swirl.
- **Slot 5** : Si `Honey Per Goo > 3.0` OU `Honey at Hive > 5.0` ➔ Hard Wax, Sinon ➔ Keep for Turpentine si 5 Potential et 5 Honey at Hive base, sinon Discard.

### 10. Charm Bracelet
- **Référence PDF** : Page "Charm Bracelet".
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2 - 5** : Si présence de *Melody Ability* ➔ Stop Waxing ; Sinon ➔ Swirl.

### 11. Demon Talisman
- **Référence PDF** : Page "Demon Talisman".
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2 - 5** : Si présence d'*Inferno Ability* OU `Super Critical Power >= 4.0` ➔ Stop Waxing ; Sinon ➔ Swirl.

### 12. Elf Cap
- **Référence PDF** : Page "Elf Cap".
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4** : Si `Honey at Hive >= 2.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (`Honey at Hive <= 1.0`) ➔ Swirl ; Sinon ➔ Hard Wax.
- **Slot 5** : Si `Honey at Hive >= 4.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (`Honey at Hive <= 2.0`) ➔ Swirl ; Sinon ➔ Discard (Turpentine si 5 Pot).

### 13. Festive Wreath
- **Référence PDF** : Page "Festive Wreath".
- **Cas 8MD, 1AR, 4+ Pot** : **5 Hard Waxes obligatoires** (interdiction formelle de Swirl).
- **Autres cas (Slot 1)** : Caustic Wax.
- **Slots 2 - 5** : Si `1-2 HaH` et `<5 Pot` ➔ Caustic, Si `5 Pot` ➔ Debug ; Si `pas de HaH` ➔ Swirl ; Si `3+ HaH` ➔ Debug.

### 14. Icicles
- **Référence PDF** : Page "Icicles".
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `Monster Respawn Time >= 1.0` ➔ Hard Wax ; Si (`Respawn == 0`) ET (`2+ Hard Success`) ➔ Swirl ; Sinon ➔ Hard Wax.

### 15. Kazoo
- **Référence PDF** : Page "Kazoo".
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2** : Si `Critical Power >= 2.1` ➔ Hard Wax ; Sinon ➔ Caustic (ou Swirl si 5 Pot).
- **Slot 3** : Si `Critical Power >= 3.0` ➔ Hard Wax ; Sinon ➔ Caustic (ou Swirl si 4+ Pot).
- **Slot 4 - 5** : Si `Critical Power >= 3.6` ➔ Hard Wax ; Sinon ➔ Caustic (ou Swirl si 4+ Pot).

### 16. Lei
- **Référence PDF** : Page "Lei".
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2 - 5** : Si présence de *Red Boost* OU *Blue Boost* ➔ Stop Waxing ; Sinon ➔ Swirl.

### 17. Paper Angel
- **Référence PDF** : Page "Paper Angel".
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `Bee Ability Pollen >= 1.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (`BAP == 0`) ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard au 5e).

### 18. Paperclip
- **Référence PDF** : Page "Paperclip".
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2 - 5** : Si *Token Link* présent OU `Bee Ability Pollen >= 1.5` ➔ Hard Wax ; Sinon ➔ Swirl.

### 19. Peppermint Antennas
- **Référence PDF** : Page "Peppermint Antennas".
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `Bee Ability Rate Hive Bonus == 1` OU `Ability Rate >= 3.0` ➔ Hard Wax ; Si `2+ Hard Success` sans la stat ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard).

### 20. Pinecone
- **Référence PDF** : Page "Pinecone".
- **Slot 1 - 3** : Hard Wax 3 times (pour Capacity >= 14 base).
- **Slot 4 - 5** : Si `Capacity >= 16.0` ➔ Hard Wax ; Si `2+ Hard Success` et `Capacity == 15` (Turpentine) ➔ Swirl ; Sinon ➔ Hard Wax.

### 21. Pink Shades
- **Référence PDF** : Page "Pink Shades".
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2 - 5** : Focus + SCP (Swirl si SCP <= 4, Hard si > 4), Focus + SCC (Hard si 3 Star, Swirl si 4-5 Star), SCC + SCP (Hard Wax).

### 22. Poinsettia
- **Référence PDF** : Page "Poinsettia".
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4** : Si `Red Pollen >= 5.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (`Red Pollen <= 4.0`) ➔ Swirl ; Sinon ➔ Hard Wax.
- **Slot 5** : Si `Red Pollen >= 6.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (`Red Pollen <= 4.0`) ➔ Swirl ; Sinon ➔ Discard.

### 23. Reindeer Antlers
- **Référence PDF** : Page "Reindeer Antlers".
- **Slot 1 - 3** : Hard Wax 3 times (Stratégie Capacity).
- **Slot 4** : Si `Capacity >= 2.0` ➔ Hard Wax ; Si (`2-3 Hard Success`) ET (`Cap <= 1`) ➔ Swirl.
- **Slot 5** : Si `Capacity >= 3.0` ➔ Hard Wax ; Si (`2-4 Hard Success`) ET (`Cap <= 2`) ➔ Swirl ; Sinon Discard (ou Turpentine si 5 Pot).

### 24. Rose Headband
- **Référence PDF** : Page "Rose Headband".
- **Slot 1** : Hard Wax si `Convert Amount >= 55.0`, Sinon Caustic.
- **Slot 2 - 5** : Seuils progressifs de Convert Amount (`57+`, `59+`, `61+`) ou Bee Attack ➔ Hard, Sinon Swirl.

### 25. Single Mitten
- **Référence PDF** : Page "Single Mitten".
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `Red Pollen >= 4.0` et upgrade dispo ➔ Hard Wax ; Si `Red Pollen <= 3.0` et 2+ Hard Success ➔ Swirl ; Sinon ➔ Hard Wax.

### 26. Smiley Sticker
- **Référence PDF** : Page "Smiley Sticker".
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2 - 5** : Si token *Honey Mark* présent ➔ Hard Wax ONLY ; Si absent ➔ Swirl.

### 27. Snow Tiara
- **Référence PDF** : Page "Snow Tiara".
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `Potential > 3` ET `Blue Field Capacity < 4.5` ➔ Swirl ; Sinon ➔ Hard Wax.

### 28. Snowglobe
- **Référence PDF** : Page "Snowglobe".
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `2+ Hard Success` sans *Ability Rate* ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard).

### 29. Sweatband
- **Référence PDF** : Page "Sweatband".
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `Red/White Gather Amount >= 23.0` (slot 4) ou `24.0` (slot 5) ➔ Hard Wax ; Si `2+ Hard Success` sans la stat ➔ Swirl ; Sinon ➔ Hard Wax.

### 30. Thumbtack
- **Référence PDF** : Page "Thumbtack".
- **Slot 1 - 3** : Hard Wax 3 times (si RBA base < 3).
- **Slot 4 - 5** : Si `RBA >= 3.0` ➔ Hard Wax, Si `<3 RBA` et `2+ Hard Success` ➔ Swirl, Sinon Hard Wax (ou Caustic au 5e). (Cas 5 Pot avec Caustic 1st wax si BA base < 3).

### 31. Toy Drum
- **Référence PDF** : Page "Toy Drum".
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `Bee Ability Pollen >= 2.0` (slot 4) ou `3.0` (slot 5) ➔ Hard Wax ; Si `2+ Hard Success` avec BAP faible ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard/Turpentine).

### 32. Toy Horn
- **Référence PDF** : Page "Toy Horn".
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `Bee Ability Pollen >= 1.0` ➔ Hard Wax ; Si `2+ Hard Success` avec `BAP == 0` ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard).

### 33. Whistle
- **Référence PDF** : Page "Whistle".
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2 - 5** : Si `SCP >= 4` ou *Melody* ➔ Stop Waxing ; Sinon ➔ Swirl selon seuils de potentiel et SCP.

---

## 3. Beequips Exclus / Non Recommandés au Wax
- **Bottlecap** (`bottle_cap`)
- **Camo Bandana** (`camo_bandana`)
- **Electric Candle** (`electric_candle`)
- **Pink Eraser** (`pink_eraser`)
- **Thimble** (`thimble`)
- **Warm Scarf** (`warm_scarf`)
