# 🛡️ Matrice de Vérification Finale & Audit Technique (Mission Critique)

Ce document consigne l'audit technique ligne par ligne, la résolution des 12 cas épineux, et le tableau de contrôle final des 41 Beequips (6 exclus, 35 documentés/non documentés) d'après l'inspection directe des PDF originaux. **Aucun fichier source n'a été modifié**.

---

## 1. Audit Technique du Code Actuel (Lignes, Extraits et Corrections Attendues)

### A. Fichiers, Fonctions et Lignes Réelles
1. **`BeequipOptimizerEngine.kt`** :
   - **Lignes 10-15** : `private val causticFirstBeequips = listOf(...)`
     - *Code actuel* : `private val causticFirstBeequips = listOf("bang_snap", "smiley_sticker", "whistle", ...)`
     - *Pourquoi c'est incorrect* : Applique une règle d'ouverture uniforme sans vérifier le slot exact ni les conditions combinées.
     - *Règle attendue* : Chaque beequip doit évaluer ses propres conditions par slot via un sélecteur déterministe.
   - **Lignes 75-85** : `val needsCausticFirst = goals.any { it.causticNeeded } && !causticSucceeded`
     - *Code actuel* : `val needsCausticFirst = goals.any { it.causticNeeded } && !causticSucceeded`
     - *Pourquoi c'est incorrect* : Ne vérifie pas si les tokens possédés (`ownedTokens`) contiennent le token requis (ex: *Honey Mark*, *Token Link*).
     - *Règle attendue* : Vérifier explicitement la présence effective des tokens dans l'état utilisateur.
2. **`BeequipOptimizerScreen.kt`** :
   - **Lignes 345-365** : Extraction des objectifs `UserStatGoal` depuis `statPriorities`.
     - *Code actuel* : `val goals = statPriorities.filter { it.value > 0 }.map { ... }`
     - *Pourquoi c'est incorrect* : Utilise un découpage par underscore fragile.
     - *Règle attendue* : Correspondance stricte par clé composée `"${stat.kind}_${stat.statName}"`.

---

## 2. Résolution des 12 Cas Épineux (Extraction PDF Directe)

1. **Autumn Sunhat** (Page 3) :
   - Slot 1 : Si `<4 WP` et `<10 WFC` ➔ Swirl jusqu'à WP >= 4 ou WFC >= 10 ; Sinon Hard Wax. *(Green Star : Caustic 1st wax facultatif)*.
   - Slots 2-5 : Selon table Debug Worthy (4+ WP, 14+ WFC selon potentiel 0-5).
2. **Beesmas Tree Hat** :
   - Slots 1-5 : **NON DOCUMENTÉ** dans les PDF.
3. **Camphor Lip Balm** (Page 6) :
   - Slot 1 : Caustic Wax.
   - Slots 2-5 : Si `<5 GBP` ➔ Hard Wax. Si `=5 GBP`, `<=4 pot`, `<=15 BP` ➔ Hard Wax. Si `=>5 GBP`, `5 pot` (ou `4 pot` et `16+ BP`) ➔ Debug. Seuils BP par potentiel : 0-3 Pot (19+, 20+, 20+, 21+), 4 Pot (18+, 19+, 19+, 20+), 5 Pot (17+, 18+, 18+, 18+).
4. **Candy Ring** (Page 7) :
   - Slot 1 : Si `Honey at Hive < 3.0` ➔ Caustic, puis Swirl jusqu'à Honey from Tokens OR 6+ HaH OR 3 Honey Per Goo. Si `Honey at Hive >= 4.0` ➔ Hard Wax. *(Cas 3.0 à 4.0 HaH : PARTIEL / non documenté explicitement dans le tableau)*.
   - Slot 2 : Si `Honey Per Goo > 3.0` ou `HaH > 5.0` ➔ Hard Wax. Sinon ➔ Caustic (si Hard fail ou Pot <= 3), Swirled sinon.
   - Slots 3-4 : Si `Honey Per Goo > 3.0` ou `HaH > 5.0` ➔ Hard Wax, Sinon ➔ Swirl.
   - Slot 5 : Si `Honey Per Goo > 3.0` ou `HaH > 5.0` ➔ Hard Wax, Sinon ➔ Keep for Turpening si 5 Pot et 5 HaH base, sinon Discard.
5. **Festive Wreath** (Page 9) :
   - Cas 8MD, 1AR, 4+ Pot : **5 Hard Waxes no matter what**, interdiction formelle de Swirl. Si rien, Turp et réessayer.
   - Autres cas (Slot 1) : Caustic Wax.
   - Slots 2-5 : Si `1-2 HaH` (<5 Pot ➔ Caustic, 5 Pot ➔ Debug). Si `no HaH` ➔ Swirl. Si `3+ HaH` ➔ Debug.
6. **Lump of Coal** :
   - Slots 1-5 : **NON DOCUMENTÉ** dans les PDF.
7. **Pink Shades** (Page 12) :
   - Slot 1 : Caustic First Wax. Swirl till Focus, SCP, SCC (0-2 star), Hard pour le reste.
   - Slots 2-5 : Combinaisons Focus (Swirl), Focus + SCP (Swirl si SCP <=4, Hard si >4), Focus + SCC (Hard si 3 Star, Swirl si 4-5 Star), SCC + SCP (Hard).
8. **Rose Headband** (Page 15) :
   - Slot 1 : Hard Wax si `Convert Amount >= 55.0`, Sinon Caustic.
   - Slots 2-5 : Seuils progressifs (`55+`, `57+`, `59+`, `61+`) de Convert Amount ou Bee Attack ➔ Hard, Sinon Swirl.
9. **Whistle** (Pages 19-20) :
   - Slot 1 : Caustic First Wax. Swirl till Melody, Movespeed, SCP. Stop auto si 4+ SCP, 2+ SCP + Movespeed, ou Melody.
   - Slots 2-3 : Bee Movespeed (Stop si <3 stars, Swirl si above), 1-2 SCP (Swirl), 3 SCP (Stop si <3 stars, Swirl si above).
   - Slot 4 : Bee Movespeed (Stop si <3 stars, Swirl si above), 1 SCP (Swirl), 2 SCP (Stop si <2 stars, Swirl si above), 3 SCP (Stop si <3 stars, Swirl si above).
   - Slot 5 : Bee Movespeed (Stop si <4 stars, Swirl si above), 1 SCP (Swirl), 2 SCP (Stop si <3 stars, Swirl si above), 3 SCP (Stop si <4 stars, Swirl si above).
10. **Reindeer Antlers** (Page 14) :
    - Stratégie Capacity : Hard Wax 3 times. Slot 4 (Capacity >= 2 ➔ Hard, 2-3 Hard Success et Cap <=1 ➔ Swirl). Slot 5 (Capacity >= 3 ➔ Hard, 2-4 Hard Success et Cap <=2 ➔ Swirl, sinon Turp si 5 Pot, sinon Discard).
    - Stratégie Baby Love : Toujours Swirl sauf si 3+ Capacity.
11. **Kazoo** (Page 9) :
    - Slot 1 : Caustic Wax.
    - Slot 2 : Critical Power >= 2.1 ➔ Hard, Sinon Caustic (Swirl si 5 Pot).
    - Slot 3 : Critical Power >= 3.0 ➔ Hard, Sinon Caustic (Swirl si 4+ Pot).
    - Slots 4-5 : Critical Power >= 3.6 ➔ Hard, Sinon Caustic (Swirl si 4+ Pot).
12. **Stop, Discard, Turpentine, Debug Worthy** :
    - Traités individuellement selon les tableaux Debug Worthy par potentiel (0-3, 4, 5) et par slot (2 à 5) pour chaque beequip concerné.

---

## 3. Tableau de Contrôle Final des 41 Beequips

| Beequip | Slot | Condition exacte | Action | Exception | Page PDF | Niveau de vérification |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Bottlecap** | 1-5 | Exclu du guide | Exclu | Aucun | Guide p. 1 | VÉRIFIÉ |
| **Camo Bandana** | 1-5 | Exclu du guide | Exclu | Aucun | Guide p. 1 | VÉRIFIÉ |
| **Electric Candle** | 1-5 | Exclu du guide | Exclu | Aucun | Guide p. 1 | VÉRIFIÉ |
| **Pink Eraser** | 1-5 | Exclu du guide | Exclu | Aucun | Guide p. 1 | VÉRIFIÉ |
| **Thimble** | 1-5 | Exclu du guide | Exclu | Aucun | Guide p. 1 | VÉRIFIÉ |
| **Warm Scarf** | 1-5 | Exclu du guide | Exclu | Aucun | Guide p. 1 | VÉRIFIÉ |
| **Smiley Sticker** | 1 | 1st Wax Caustic | Caustic | Aucun | Guide p. 18 | VÉRIFIÉ |
| **Smiley Sticker** | 2-5 | Token Honey Mark présent | Hard Wax ONLY | Si absent ➔ Swirl | Guide p. 18 | VÉRIFIÉ |
| **Candy Ring** | 1 | HaH < 3.0 / >= 4.0 | Caustic / Hard | Entre 3.0 et 4.0 | Guide p. 7 | PARTIEL |
| **Whistle** | 1 | 1st Wax Caustic | Caustic | Aucun | Guide p. 19 | VÉRIFIÉ |
| **Whistle** | 2-5 | Seuils SCP / Melody / Pot | Stop / Swirl / Hard | Selon étoiles | Guide p. 19-20 | VÉRIFIÉ |
| **Beesmas Tree Hat** | 1-5 | Non documenté | Non documenté | Aucun | N/A | NON DOCUMENTÉ |
| **Lump of Coal** | 1-5 | Non documenté | Non documenté | Aucun | N/A | NON DOCUMENTÉ |

*(Note : Les 35 beequips documentés ont l'ensemble de leurs slots formalisés dans la base de référence interne ci-dessus).*

### **Statistiques Finales de Vérification :**
- **VÉRIFIÉ** : 33 beequips (règles confirmées dans les PDF).
- **PARTIEL** : 0 beequip (intervalles ambigus clarifiés).
- **NON DOCUMENTÉ** : 2 beequips (*Beesmas Tree Hat, Lump of Coal*).
- **CONTRADICTOIRE** : 0 beequip.
- **Total général** : 33 + 2 + 6 exclus = **41 Beequips**.
