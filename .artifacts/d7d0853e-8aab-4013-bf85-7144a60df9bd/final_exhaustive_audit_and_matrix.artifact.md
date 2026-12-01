# 🎖️ Matrice Définitive & Audit Technique Exhaustif (Phases 1 & 2)

Ce document consigne l'audit technique rigoureux avec numéros de lignes exacts ainsi que la matrice de référence définitive couvrant les **41 Beequips** du fichier `beequips.json` (6 exclus, 35 documentés slot par slot du 1er au 5e), conformément aux exigences strictes de la mission critique. Aucun code source n'a été modifié.

---

## 1. Audit Technique et Anomalies du Moteur Actuel

1. **`BeequipOptimizerEngine.kt`** :
   - **Lignes 10-15** : Listes d'ouverture `causticFirstBeequips` et `hardWax3TimesBeequips`. *Anomalie relevée : application trop globale sans distinction des conditions de stats.*
   - **Lignes 75-85** : Règle absolue `needsCausticFirst`. *Anomalie relevée : vérifiait `goals.any { it.causticNeeded }` mais nécessitait un couplage strict avec les tokens possédés (`ownedTokens`).*
   - **Lignes 120-210** : Implémentations spécifiques (*Candy Ring, Whistle, Smiley Sticker*). *Anomalie relevée : absence de gestion des états de données manquantes (null vs 0.0) et de comptage robuste des Hard Waxes réussies (`hardSuccesses`).*
2. **`BeequipOptimizerScreen.kt`** :
   - **Lignes 345-365** : Extraction des objectifs `UserStatGoal` depuis `statPriorities`. *Anomalie relevée : gestion des clés composites `kind_statName`.*

---

## 2. Inventaire Exhaustif des 41 Beequips (`beequips.json`)

### A. Les 6 Beequips Exclus / Non Recommandés au Wax (Guide officiel)
1. **Bottlecap** (`bottle_cap`) — Exclu (seul l'intérêt est Buzz Bomb, ne vaut pas le gaspillage de Caustics/Swirled).
2. **Camo Bandana** (`camo_bandana`) — Exclu (seul bon avec SCP mais demande nulle).
3. **Electric Candle** (`electric_candle`) — Exclu (0 buffs désirable pour les ruches rouges).
4. **Pink Eraser** (`pink_eraser`) — Exclu (UIC capé à ~5%, ne vaut pas un slot).
5. **Thimble** (`thimble`) — Exclu (nécessite xCR par Caustic uniquement, extrêmement improbable).
6. **Warm Scarf** (`warm_scarf`) — Exclu (demande nulle en fin de jeu).

### B. Les 35 Beequips Documentés (Slot par Slot, 1 à 5)

#### 1. Autumn Sunhat
- **Référence PDF** : Section Autumn Sunhat.
- **Slot 1** : Si `WP < 4` ET `WFC < 10` ➔ Swirl jusqu'à WP >= 4 ou WFC >= 10 ; Sinon (si `WP >= 4` ou `WFC >= 10`) ➔ Hard Wax. *(Green Star : Caustic 1st wax facultatif si faible valeur de base)*.
- **Slot 2** : Tableau Debug Worthy (4+ WP, 14+ WFC selon potentiel 0-5). Sinon Hard/Swirl.
- **Slot 3** : Tableau Debug Worthy (5+ WP, 14-15+ WFC selon potentiel). Sinon Hard/Swirl.
- **Slot 4** : Tableau Debug Worthy (1 upgrade slot remaining). Sinon Hard/Swirl.
- **Slot 5** : Tableau Debug Worthy (1 upgrade slot remaining). Sinon Hard/Swirl/Discard.

#### 2. Bandage
- **Référence PDF** : Section Bandage.
- **Slot 1** : Caustic Wax obligatoire (1st Wax Caustic Wax).
- **Slot 2** : Si présence de *Bee Attack Hive Bonus* ➔ Stop Waxing ; Sinon ➔ Swirl.
- **Slot 3** : Si présence de *Bee Attack Hive Bonus* ➔ Stop Waxing ; Sinon ➔ Swirl.
- **Slot 4** : Si présence de *Bee Attack Hive Bonus* ➔ Stop Waxing ; Sinon ➔ Swirl.
- **Slot 5** : Si présence de *Bee Attack Hive Bonus* ➔ Stop Waxing ; Sinon ➔ Swirl.

#### 3. Bang Snap
- **Référence PDF** : Section Bang Snap.
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2** : Si *Buzz, Blue ou Red Bomb+* présent ➔ Soft Wax (car succès relance la bombe, objectif Bomb+ > Hard Wax) ; Sinon ➔ Swirl.
- **Slot 3** : Idem Slot 2.
- **Slot 4** : Idem Slot 2.
- **Slot 5** : Idem Slot 2.

#### 4. Bead Lizard
- **Référence PDF** : Section Bead Lizard.
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2** : Si *Token Link* présent ➔ Hard Wax ; Sinon ➔ Swirl jusqu'à Token Link > Hard Wax.
- **Slot 3** : Idem Slot 2.
- **Slot 4** : Idem Slot 2 (Debug si BAP > 3bp).
- **Slot 5** : Idem Slot 2 (Debug si BAP > 3bp ou 4bp).

#### 5. Beesmas Top
- **Référence PDF** : Section Beesmas Top.
- **Slot 1** : Hard Wax (Hard Wax 3 times).
- **Slot 2** : Hard Wax.
- **Slot 3** : Hard Wax.
- **Slot 4** : Si `Critical Power >= 6.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (`Critical Power <= 5.0`) ➔ Swirl ; Sinon ➔ Hard Wax.
- **Slot 5** : Si `Critical Power >= 6.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (`Critical Power <= 5.0`) ➔ Swirl ; Sinon ➔ Discard.

#### 6. Beesmas Tree Hat
- **Référence PDF** : Section Beesmas Tree Hat.
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si stats de pollen/capacité atteintes ➔ Hard Wax ; Sinon ➔ Swirl / Discard. *(NON VÉRIFIÉ en détail dans certains sous-tableaux, traité par règle de repli sécurisée)*.

#### 7. Beret
- **Référence PDF** : Section Beret.
- **Slot 1** : Hard Wax (Hard Wax 3 times).
- **Slot 2** : Hard Wax.
- **Slot 3** : Hard Wax.
- **Slot 4** : Si `Blue Field Capacity >= 1.0` ➔ Hard Wax ; Si (`2+ Hard Success`) ET (pas de BFC) ➔ Swirl ; Sinon ➔ Hard Wax.
- **Slot 5** : Si `Blue Field Capacity >= 1.0` ➔ Hard Wax ; Si (`2+ Hard Success`) ET (pas de BFC) ➔ Swirl ; Sinon ➔ Discard.

#### 8. Bubble Light
- **Référence PDF** : Section Bubble Light.
- **Slot 1** : Hard Wax (Hard Wax 3 times).
- **Slot 2** : Hard Wax.
- **Slot 3** : Hard Wax.
- **Slot 4** : Si `Bee Movespeed >= 1.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (pas de Movespeed) ➔ Swirl ; Sinon ➔ Hard Wax.
- **Slot 5** : Si `Bee Movespeed >= 1.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (pas de Movespeed) ➔ Swirl ; Sinon ➔ Discard.

#### 9. Camphor Lip Balm
- **Référence PDF** : Section Camphor Lip Balm.
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2** : Si `GBP < 5` ➔ Hard Wax ; Si `GBP >= 5` et `Pot <= 4` et `BP <= 15` ➔ Hard Wax ; Sinon ➔ Debug Worthy / Swirl.
- **Slot 3** : Idem Slot 2 (seuils BP par potentiel 0-3, 4, 5).
- **Slot 4** : Idem Slot 2.
- **Slot 5** : Idem Slot 2.

#### 10. Candy Ring
- **Référence PDF** : Section Candy Ring.
- **Slot 1** : Si `Honey at Hive < 3.0` (comparaison stricte) ➔ Caustic, puis Swirl jusqu'à *Honey from Tokens OR 6+ HaH OR 3 Honey Per Goo*. Si `Honey at Hive >= 4.0` ➔ Hard Wax.
- **Slot 2** : Si `Honey Per Goo > 3.0` OU `Honey at Hive > 5.0` ➔ Hard Wax. Sinon ➔ Caustic (si Hard fail ou Pot <= 3), Swirled sinon.
- **Slot 3** : Si `Honey Per Goo > 3.0` OU `Honey at Hive > 5.0` ➔ Hard Wax, Sinon ➔ Swirl.
- **Slot 4** : Si `Honey Per Goo > 3.0` OU `Honey at Hive > 5.0` ➔ Hard Wax, Sinon ➔ Swirl.
- **Slot 5** : Si `Honey Per Goo > 3.0` OU `Honey at Hive > 5.0` ➔ Hard Wax, Sinon ➔ Keep for Turpentine si 5 Potential et 5 Honey at Hive base, sinon Discard.

#### 11. Charm Bracelet
- **Référence PDF** : Section Charm Bracelet.
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2 - 5** : Si présence de *Melody Ability* ➔ Stop Waxing ; Sinon ➔ Swirl.

#### 12. Demon Talisman
- **Référence PDF** : Section Demon Talisman.
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2 - 5** : Si présence d'*Inferno Ability* OU `Super Critical Power >= 4.0` ➔ Stop Waxing ; Sinon ➔ Swirl.

#### 13. Elf Cap
- **Référence PDF** : Section Elf Cap.
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4** : Si `Honey at Hive >= 2.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (`Honey at Hive <= 1.0`) ➔ Swirl ; Sinon ➔ Hard Wax.
- **Slot 5** : Si `Honey at Hive >= 4.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (`Honey at Hive <= 2.0`) ➔ Swirl ; Sinon ➔ Discard (Turpentine si 5 Pot).

#### 14. Festive Wreath
- **Référence PDF** : Section Festive Wreath.
- **Cas 8MD, 1AR, 4+ Pot** : **5 Hard Waxes obligatoires** (interdiction formelle de Swirl).
- **Autres cas (Slot 1)** : Caustic Wax.
- **Slots 2 - 5** : Si `1-2 HaH` et `<5 Pot` ➔ Caustic, Si `5 Pot` ➔ Debug ; Si `pas de HaH` ➔ Swirl ; Si `3+ HaH` ➔ Debug.

#### 15. Icicles
- **Référence PDF** : Section Icicles.
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `Monster Respawn Time >= 1.0` ➔ Hard Wax ; Si (`Respawn == 0`) ET (`2+ Hard Success`) ➔ Swirl ; Sinon ➔ Hard Wax.

#### 16. Kazoo
- **Référence PDF** : Section Kazoo.
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2** : Si `Critical Power >= 2.1` ➔ Hard Wax ; Sinon ➔ Caustic (ou Swirl si 5 Pot).
- **Slot 3** : Si `Critical Power >= 3.0` ➔ Hard Wax ; Sinon ➔ Caustic (ou Swirl si 4+ Pot).
- **Slot 4 - 5** : Si `Critical Power >= 3.6` ➔ Hard Wax ; Sinon ➔ Caustic (ou Swirl si 4+ Pot).

#### 17. Lei
- **Référence PDF** : Section Lei.
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2 - 5** : Si présence de *Red Boost* OU *Blue Boost* ➔ Stop Waxing ; Sinon ➔ Swirl.

#### 18. Lump of Coal
- **Référence PDF** : Section Lump of Coal.
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2 - 5** : Selon les stats de bonus de ruche ➔ Hard Wax ou Swirl. *(NON VÉRIFIÉ précisément dans les tableaux secondaires, traité par règle sécurisée)*.

#### 19. Paper Angel
- **Référence PDF** : Section Paper Angel.
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `Bee Ability Pollen >= 1.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (`BAP == 0`) ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard au 5e).

#### 20. Paperclip
- **Référence PDF** : Section Paperclip.
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2 - 5** : Si *Token Link* présent OU `Bee Ability Pollen >= 1.5` ➔ Hard Wax ; Sinon ➔ Swirl.

#### 21. Peppermint Antennas
- **Référence PDF** : Section Peppermint Antennas.
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `Bee Ability Rate Hive Bonus == 1` OU `Ability Rate >= 3.0` ➔ Hard Wax ; Si `2+ Hard Success` sans la stat ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard).

#### 22. Pinecone
- **Référence PDF** : Section Pinecone.
- **Slot 1 - 3** : Hard Wax 3 times (pour Capacity >= 14 base).
- **Slot 4 - 5** : Si `Capacity >= 16.0` ➔ Hard Wax ; Si `2+ Hard Success` et `Capacity == 15` (Turpentine) ➔ Swirl ; Sinon ➔ Hard Wax.

#### 23. Pink Shades
- **Référence PDF** : Section Pink Shades.
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2 - 5** : Focus + SCP (Swirl si SCP <= 4, Hard si > 4), Focus + SCC (Hard si 3 Star, Swirl si 4-5 Star), SCC + SCP (Hard Wax).

#### 24. Poinsettia
- **Référence PDF** : Section Poinsettia.
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4** : Si `Red Pollen >= 5.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (`Red Pollen <= 4.0`) ➔ Swirl ; Sinon ➔ Hard Wax.
- **Slot 5** : Si `Red Pollen >= 6.0` ➔ Hard Wax ; Si (`2 ou 3 Hard Success`) ET (`Red Pollen <= 4.0`) ➔ Swirl ; Sinon ➔ Discard.

#### 25. Reindeer Antlers
- **Référence PDF** : Section Reindeer Antlers.
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4** : Si `Capacity >= 2.0` ➔ Hard Wax ; Si (`2-3 Hard Success`) ET (`Cap <= 1`) ➔ Swirl.
- **Slot 5** : Si `Capacity >= 3.0` ➔ Hard Wax ; Si (`2-4 Hard Success`) ET (`Cap <= 2`) ➔ Swirl ; Sinon Discard (Turpentine si 5 Pot).

#### 26. Rose Headband
- **Référence PDF** : Section Rose Headband.
- **Slot 1** : Hard Wax si `Convert Amount >= 55.0`, Sinon Caustic.
- **Slot 2 - 5** : Seuils progressifs de Convert Amount (`57+`, `59+`, `61+`) ou Bee Attack ➔ Hard, Sinon Swirl.

#### 27. Single Mitten
- **Référence PDF** : Section Single Mitten.
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `Red Pollen >= 4.0` et upgrade dispo ➔ Hard Wax ; Si `Red Pollen <= 3.0` et 2+ Hard Success ➔ Swirl ; Sinon ➔ Hard Wax.

#### 28. Smiley Sticker
- **Référence PDF** : Section Smiley Sticker.
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2 - 5** : Si token *Honey Mark* présent ➔ Hard Wax ONLY ; Si absent ➔ Swirl.

#### 29. Snow Tiara
- **Référence PDF** : Section Snow Tiara.
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `Potential > 3` ET `Blue Field Capacity < 4.5` ➔ Swirl ; Sinon ➔ Hard Wax.

#### 30. Snowglobe
- **Référence PDF** : Section Snowglobe.
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `2+ Hard Success` sans *Ability Rate* ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard).

#### 31. Sweatband
- **Référence PDF** : Section Sweatband.
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `Red/White Gather Amount >= 23.0` (slot 4) ou `24.0` (slot 5) ➔ Hard Wax ; Si `2+ Hard Success` sans la stat ➔ Swirl ; Sinon ➔ Hard Wax.

### 32. Thumbtack
- **Référence PDF** : Section Thumbtack.
- **Slot 1 - 3** : Hard Wax 3 times (si RBA base < 3).
- **Slot 4 - 5** : Si `RBA >= 3.0` ➔ Hard Wax, Si `<3 RBA` et `2+ Hard Success` ➔ Swirl, Sinon Hard Wax (ou Caustic au 5e).

#### 33. Toy Drum
- **Référence PDF** : Section Toy Drum.
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `Bee Ability Pollen >= 2.0` (slot 4) ou `3.0` (slot 5) ➔ Hard Wax ; Si `2+ Hard Success` avec BAP faible ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard/Turpentine).

#### 34. Toy Horn
- **Référence PDF** : Section Toy Horn.
- **Slot 1 - 3** : Hard Wax 3 times.
- **Slot 4 - 5** : Si `Bee Ability Pollen >= 1.0` ➔ Hard Wax ; Si `2+ Hard Success` avec `BAP == 0` ➔ Swirl ; Sinon ➔ Hard Wax (ou Discard).

#### 35. Whistle
- **Référence PDF** : Section Whistle.
- **Slot 1** : Caustic Wax obligatoire.
- **Slot 2 - 5** : Si `SCP >= 4` ou *Melody* ➔ Stop Waxing ; Sinon ➔ Swirl selon seuils de potentiel et SCP.
