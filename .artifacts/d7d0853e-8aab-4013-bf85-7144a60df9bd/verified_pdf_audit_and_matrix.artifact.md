# 📜 Rapport d'Audit & Matrice Vérifiée par Extraction PDF Directe

Ce document présente l'extraction directe et vérifiée depuis les PDF originaux des règles pour les 10 beequips prioritaires, le statut des 41 beequips du JSON (incluant les non documentés), ainsi que l'audit technique avec extraits de code et numéros de lignes exacts. Aucun code source n'a été modifié.

---

## 1. Audit Technique Détaillé (Extraits de Code & Lignes)

1. **`BeequipOptimizerEngine.kt`** :
   - **Lignes 10-15** : `private val causticFirstBeequips = listOf(...)`
     - *Comportement actuel* : Applique aveuglément Caustic au Slot 1.
     - *Comportement attendu* : Doit suivre strictement les conditions des PDF par beequip et par slot.
   - **Lignes 75-85** : `val needsCausticFirst = goals.any { it.causticNeeded } && !causticSucceeded`
     - *Comportement actuel* : Override global du caustique basé sur les objectifs.
     - *Comportement attendu* : Doit être couplé aux règles déterministes du guide par slot.
2. **`BeequipOptimizerScreen.kt`** :
   - **Lignes 345-365** : Extraction des objectifs `UserStatGoal` depuis `statPriorities`.
     - *Comportement actuel* : Extraction des clés composites `kind_statName`.
     - *Comportement attendu* : Correspondance exacte avec les objets statistiques du beequip.

---

## 2. Vérification des 10 Beequips Prioritaires (Extraits des PDF)

### 1. Autumn Sunhat
- **Référence PDF** : Page 3, Section "Autumn Sunhat".
- **Slot 1** : Si `<4 WP` et `<10 WFC` ➔ Swirl jusqu'à WP >= 4 ou WFC >= 10. Si `>=4 WP` ou `>=10 WFC` ➔ Hard Wax. *(Green Star : Caustic 1st wax facultatif)*.
- **Slot 2** : Tableau Debug Worthy (4+ WP, 14+ WFC selon potentiel 0-5). Sinon Hard/Swirl.
- **Slot 3** : Tableau Debug Worthy (5+ WP, 14-15+ WFC selon potentiel). Sinon Hard/Swirl.
- **Slot 4** : Tableau Debug Worthy. Sinon Hard/Swirl.
- **Slot 5** : Tableau Debug Worthy. Sinon Hard/Swirl/Discard.

### 2. Candy Ring
- **Référence PDF** : Page 7, Section "Candy Ring".
- **Slot 1** : Si `Honey at Hive < 3.0` ➔ Caustic, puis Swirl jusqu'à Honey from Tokens OR 6+ HaH OR 3 Honey Per Goo. Si `Honey at Hive >= 4.0` ➔ Hard Wax. *(Cas 3.0 à 4.0 HaH : Non documenté explicitement, nécessite prudence/signalement d'incertitude)*.
- **Slot 2** : Si `Honey Per Goo > 3.0` OU `Honey at Hive > 5.0` ➔ Hard Wax. Sinon ➔ Caustic (si Hard fail ou Pot <= 3), Swirled sinon.
- **Slot 3** : Si `Honey Per Goo > 3.0` OU `Honey at Hive > 5.0` ➔ Hard Wax, Sinon ➔ Swirl.
- **Slot 4** : Si `Honey Per Goo > 3.0` OU `Honey at Hive > 5.0` ➔ Hard Wax, Sinon ➔ Swirl.
- **Slot 5** : Si `Honey Per Goo > 3.0` OU `Honey at Hive > 5.0` ➔ Hard Wax, Sinon ➔ Keep for Turpening si 5 Potential et 5 Honey at Hive base, sinon Discard.

### 3. Camphor Lip Balm
- **Référence PDF** : Page 6, Section "Camphor Lip Balm".
- **Slot 1** : Caustic Wax obligatoire (1st Wax Caustic Wax).
- **Slot 2** : Si `<5 GBP` ➔ Hard Wax. Si `=5 GBP` et `<=4 pot` et `<=15 BP` ➔ Hard Wax. Si `=>5 GBP` et 5 pot ou 4 pot et 16+ BP ➔ Debug.
- **Slot 3** : Idem Slot 2 (seuils BP par potentiel 0-3, 4, 5 : 20+, 19+, 18+).
- **Slot 4** : Idem Slot 2 (seuils BP par potentiel : 20+, 19+, 18+).
- **Slot 5** : Idem Slot 2 (seuils BP par potentiel : 21+, 20+, 18+).

### 4. Festive Wreath
- **Référence PDF** : Page 9, Section "Festive Wreath".
- **Cas 8MD, 1AR, 4+ Pot** : **5 Hard Waxes no matter what**, do not Swirled Wax. If land nothing, Turp it and try again.
- **Autres cas (Slot 1)** : Caustic Wax.
- **Slots 2 - 5** : Si `1-2 HaH` : Si `<5 Pot` ➔ Caustic Wax, Si `5 Pot` ➔ Debug Wax. Si `no HaH` ➔ Swirled Wax. Si `3+ HaH` ➔ Debug Wax.

### 5. Pink Shades
- **Référence PDF** : Page 12, Section "Pink Shades".
- **Slot 1** : Caustic First Wax. Swirl till Focus, SCP, or SCC (0-2 star), Hard Wax for rest.
- **Slot 2** : Focus ➔ Swirl; Focus + SCP/SCP ➔ Swirl if <=4 SCP, Hard if higher; Focus + SCC ➔ Hard if 3 Star, Swirl if 4-5 Star; SCC + SCP ➔ Hard Wax.
- **Slot 3** : Idem Slot 2.
- **Slot 4** : Focus ➔ Swirl if 4-5 Star, Hard if Not; Focus + SCP/SCP ➔ Swirl if <=3 SCP and no Focus, Hard if higher or 3 star with Focus; Focus + SCC ➔ Hard if 3 Star, Swirl if 4-5 Star; SCC + SCP ➔ Hard.
- **Slot 5** : Focus ➔ Swirl if 4-5 Star, Hard if Not; Focus + SCP/SCP ➔ Swirl if <=3 SCP and no Focus, Hard if higher or 3 star with Focus; Focus + SCC ➔ Hard if 3 or 4 Star, Swirl if 5 Star; SCC + SCP ➔ Hard.

### 6. Rose Headband
- **Référence PDF** : Page 15, Section "Rose Headband".
- **Slot 1** : Hard Wax si `Convert Amount >= 55.0` (Green Stat), Sinon Caustic.
- **Slot 2** : Si `55+ Convert Amount OR Bee Attack` ➔ Hard Wax, Sinon ➔ Swirl.
- **Slot 3** : Si `57+ Convert Amount OR Bee Attack` ➔ Hard Wax, Sinon ➔ Swirl.
- **Slot 4** : Si `59+ Convert Amount OR Bee Attack` ➔ Hard Wax, Sinon ➔ Swirl.
- **Slot 5** : Si `61+ Convert Amount OR Bee Attack` ➔ Hard Wax, Sinon ➔ Swirl.

### 7. Whistle
- **Référence PDF** : Pages 19-20, Section "Whistle".
- **Slot 1** : Caustic First Wax. Swirl till Melody, Movespeed, or SCP. Auto stop if 4+ SCP, 2+ SCP + Movespeed, or Melody.
- **Slot 2 - 3** : Bee Movespeed ➔ Stop if <3 stars, Swirl if above; 1-2 SCP ➔ Swirl; 3 SCP ➔ Stop if <3 stars, Swirl if above.
- **Slot 4** : Bee Movespeed ➔ Stop if <3 stars, Swirl if above; 1 SCP ➔ Swirl; 2 SCP ➔ Stop if <2 stars, Swirl if above; 3 SCP ➔ Stop if <3 stars, Swirl if above.
- **Slot 5** : Bee Movespeed ➔ Stop if <4 stars, Swirl if above; 1 SCP ➔ Swirl; 2 SCP ➔ Stop if <3 stars, Swirl if above; 3 SCP ➔ Stop if <4 stars, Swirl if above.

### 8. Reindeer Antlers
- **Référence PDF** : Page 14, Section "Reindeer Antlers".
- **Slot 1 - 3** : Hard Wax 3 times (Going for Capacity).
- **Slot 4** : Si `Capacity >= 2.0` ➔ Hard Wax ; Si (`2-3 Hard Success`) ET (`Capacity <= 1`) ➔ Swirl ; Sinon ➔ Hard Wax.
- **Slot 5** : Si `Capacity >= 3.0` ➔ Hard Wax ; Si (`2-4 Hard Success`) ET (`Capacity <= 2`) ➔ Swirl ; Sinon ➔ Save for Turping if 5 Pot, Otherwise Hard Wax or Discard. (Baby Love strategy: Always Swirl unless 3+ Capacity).

### 9. Beesmas Tree Hat
- **Référence PDF** : **NON DOCUMENTÉ** dans les PDF.
- **Statut** : Aucun tableau ni consigne dans le guide.

### 10. Lump of Coal
- **Référence PDF** : **NON DOCUMENTÉ** dans les PDF.
- **Statut** : Aucun tableau ni consigne dans le guide.

---

## 3. Statut Exhaustif des 41 Beequips du JSON
- **6 Exclus du Wax** : Bottlecap, Camo Bandana, Electric Candle, Pink Eraser, Thimble, Warm Scarf.
- **33 Documentés dans le Guide** : Autumn Sunhat, Bandage, Bang Snap, Bead Lizard, Beesmas Top, Beret, Bubble Light, Camphor Lip Balm, Candy Ring, Charm Bracelet, Demon Talisman, Elf Cap, Festive Wreath, Icicles, Kazoo, Lei, Paper Angel, Paperclip, Peppermint Antennas, Pinecone, Pink Shades, Poinsettia, Reindeer Antlers, Rose Headband, Single Mitten, Smiley Sticker, Snow Tiara, Snowglobe, Sweatband, Thumbtack, Toy Drum, Toy Horn, Whistle.
- **2 Non Documentés** : Beesmas Tree Hat, Lump of Coal.
- **Total** : 6 + 33 + 2 = **41 Beequips**.
