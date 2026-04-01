# 📋 Guide des Stratégies Classiques

## Vue d'Ensemble

Les trois stratégies classiques sont basées sur des **arbres décisionnels** : des hiérarchies d'actions prédéfinies où chaque décision dépend de l'état du jeu.

Contrairement aux approches d'apprentissage (Génétique, Q-Learning), ces stratégies sont **statiques** : elles ne s'améliorent pas avec l'expérience.

---

## 1. SafeStrategy (Prudente)

### Objectif Principal
**Survivre le plus longtemps possible**

Cette stratégie privilégie la sécurité et l'évitement du danger. Elle ne cherche pas à attaquer ou à dominer, mais à rester en vie.

### Hiérarchie des Actions

```
Tick du jeu
    ↓
[1] Y a-t-il une bombe dangereuse ? → FUIR
    ↓ NON
[2] Y a-t-il un powerup proche ? → COLLECTER
    ↓ NON / PAS ACCESSIBLE
[3] Y a-t-il un mur cassable ? → DÉTRUIRE
    ↓ NON / TROP RISQUÉ
[4] Sinon → EXPLORER PRUDEMMENT
```

### Détails Implémentation

#### 1. Fuite de Bombes (Priorité maximale)
```java
// Rayon de détection : 3-4 cellules
if (bombWithinRadius(3)) {
    moveAwayFromBomb();  // Direction opposée
    return;
}
```
- Détecte les bombes dans un rayon proche
- Se déplace dans la direction opposée
- **Fait rien d'autre quand menacée**

#### 2. Collecte de Powerups
```java
// Vision : 6 cellules
if (treasureNearby(visionRadius)) {
    moveTowardsPowerUp();
    return;
}
```
- Cherche les trésors (powerups) à proximité
- Se rapproche progressivement
- Accepte les détours mineurs

#### 3. Destruction de Murs
```java
// Peu agressif : chance réduite de poser bombe
if (canBreakWall() && random() < 0.3) {
    if (bombStock > 0) putBomb();
}
```
- Cherche les murs cassables proches (rayon 2-3)
- Pose une bombe que 30% du temps
- Détruit les murs comme effet secondaire

#### 4. Exploration
```java
// Mouvement aléatoire prudent
if (random() < 0.6) {
    moveRandomly();  // 60% de chance de bouger
}
```
- Se déplace lentement et prudemment
- Direction aléatoire
- Souvent immobile pour économiser l'énergie

### Paramètres par Difficulté

| Paramètre | EASY | MEDIUM | HARD |
|-----------|------|--------|------|
| Vision Radius | 4 | 6 | 8 |
| Bomb Avoidance | 80% | 100% | 100% |
| Aggressiveness | 0.2 | 0.3 | 0.4 |
| Movement Chance | 50% | 60% | 70% |
| Wall Break Chance | 20% | 30% | 40% |
| Dangerosity Radius | 4 | 3 | 2 |

### Avantages
✅ Survit longtemps dans les jeux chaotiques
✅ Compréhensible et prévisible
✅ Peu gourmande en ressources

### Inconvénients
❌ Ne tue presque jamais les autres joueurs
❌ Craintive, perd souvent contre les stratégies agressives
❌ Peut rester bloquée longtemps au même endroit

---

## 2. AggressiveStrategy (Attaque)

### Objectif Principal
**Tuer les autres joueurs, peu importe le coût**

Cette stratégie cherche activement les joueurs et les élimine. Elle accepte les risques pour éliminer des adversaires.

### Hiérarchie des Actions (Phase Chaos : 3+ joueurs)

```
Tick du jeu (3+ joueurs vivants)
    ↓
[1] Poser une bombe offensive ? → OUI (50-80% chance)
    ↓
[2] Y a-t-il un joueur proche ? → ATTAQUER
    ↓ NON
[3] Y a-t-il un powerup ? → CHERCHER (opportuniste)
    ↓ NON
[4] Sinon → EXPLORER ET DÉTRUIRE
```

### Hiérarchie des Actions (Phase Duel : 2 joueurs)

```
Tick du jeu (2 joueurs vivants)
    ↓
[1] Y a-t-il une bombe EXTRÊMEMENT dangereuse ? → FUIR LÉGÈREMENT
    ↓ NON
[2] L'adversaire est-il visible ? → ATTAQUER INTENSÉMENT
    ↓ NON / PAS ASSEZ PROCHE
[3] Y a-t-il un powerup ? → CHERCHER
    ↓ NON
[4] Sinon → EXPLORER AGRESSIVEMENT
```

### Détails Implémentation

#### Phase Chaos (3+ joueurs)

##### 1. Placement Offensif de Bombes
```java
double bombChance = switch (difficulty) {
    case EASY -> 0.5;    // 50% - Pose partout
    case MEDIUM -> 0.65; // 65% - Souvent
    case HARD -> 0.3;    // 30% - Stratégiquement
};

if (bombStock > 0 && random() < bombChance) {
    putBomb();  // Créer du chaos
}
```

##### 2. Attaque des Joueurs Proches
```java
if (isPlayerNearby(visionRadius + 1)) {
    // Poser bombe offensive
    if (random() < aggressiveness) putBomb();
    
    // Se rapprocher du joueur le plus proche
    moveTowardNearestPlayer();
}
```
- Rayon de vision augmenté
- Pose bombes fréquemment
- Charge les joueurs

##### 3. Destruction des Murs
```java
double wallBreakChance = switch (difficulty) {
    case EASY -> 0.95;   // Presque tout
    case MEDIUM -> 0.75; // Fréquemment
    case HARD -> 0.6;    // Sélectivement
};
```

#### Phase Duel (2 joueurs)

##### 1. Fuite Minimale
```java
// SEULEMENT si en grand danger
if (isBombNearbyVeryDangerous(dangerRadius=2)) {
    fleeBomb();
    return;  // Ignore tout le reste
}
```
- Fuit uniquement si très menacée
- Ignorer tout le reste en duel

##### 2. Attaque Intensive de l'Adversaire
```java
double bombChanceIntensity = switch (difficulty) {
    case EASY -> 0.8;    // 80% - Constamment
    case MEDIUM -> 0.65; // 65% - Régulièrement
    case HARD -> 0.45;   // 45% - Stratégiquement
};
```
- Plus de bombes qu'en phase chaos
- Mouvement plus agressif
- Cherche à coincer l'adversaire

### NOUVEAU : Destruction Stratégique de Murs

L'AggressiveStrategy peut maintenant casser les murs pour atteindre les joueurs :

```java
// Chercher les murs qui bloquent l'accès à un joueur
if (shouldDestroyWallToReachPlayer()) {
    putBomb();  // Casser le mur
}
```

### Paramètres par Difficulté

| Paramètre | EASY | MEDIUM | HARD |
|-----------|------|--------|------|
| Vision Radius | 5 | 6 | 8 |
| Bomb Offensive (Chaos) | 50% | 65% | 30% |
| Bomb Intensive (Duel) | 80% | 65% | 45% |
| Aggressiveness | 0.8 | 0.6 | 0.5 |
| Danger Radius | 4 | 3 | 2 |
| Wall Break (Chaos) | 95% | 75% | 60% |
| Wall Break (Duel) | 90% | 70% | 55% |

### Avantages
✅ Très efficace pour éliminer les autres joueurs
✅ Crée de la pression et du chaos
✅ Adapte son comportement selon le nombre de joueurs

### Inconvénients
❌ Meurt souvent elle-même (prend beaucoup de risques)
❌ Peut se retrouver bloquée par ses propres bombes
❌ EASY : Stupide, HARD : Imprévisible

---

## 3. StealerStrategy (Tactique)

### Objectif Principal
**Voler les powerups et attaquer stratégiquement**

Cette stratégie est tactique : elle accumule des avantages (powerups) avant d'attaquer. Elle cherche à dominer en possédant plus de puissance.

### Hiérarchie des Actions

```
Tick du jeu
    ↓
[1] Powerup directement accessible ? → VOLER
    ↓ NON / PAS PROCHE
[2] Joueur affaibli visible ? → ATTAQUER
    ↓ NON
[3] Powerup présent mais pas accessible ? → CHERCHER
    ↓ NON / TROP LOIN
[4] Joueur dans les parages ? → POSER BOMBE STRATÉGIQUE
    ↓ NON
[5] Sinon → EXPLORER ET ACCUMULER
```

### Détails Implémentation

#### 1. Vol de Powerups (Priorité maximale)
```java
// Chercher les powerups sans protection
if (isDirectlyAccessible(powerup)) {
    moveTowardsPowerUp();
    
    // S'il faut attaquer quelqu'un qui le protège
    if (playerGuarding(powerup)) {
        putBomb();
    }
    return;
}
```
- Détecte les powerups directement accessibles
- Ignore les powerups derrière des murs
- Attaque les joueurs qui gardent les powerups

#### 2. Attaque des Joueurs Affaiblis
```java
// Chercher les joueurs avec peu de santé
for (Player other : game.getPlayers()) {
    if (other.getHealth() < maxHealth / 3) {
        // Joueur affaibli trouvé !
        moveTowardPlayer(other);
        putBomb();
        return;
    }
}
```
- Cible les joueurs avec peu de santé
- Ignore les joueurs forts (pas rentable)
- Rend la justice aux joueurs déjà endommagés

#### 3. Recherche Stratégique de Powerups
```java
// Chercher tous les powerups visibles
if (powerupVisible(visionRadius)) {
    // Évaluer la difficulté d'accès
    int accessCost = calculateAccessDifficulty(powerup);
    
    if (accessCost < riskThreshold) {
        moveTowardsPowerUp();
    } else {
        // Trop risqué, chercher ailleurs
        exploreForBetterPowerup();
    }
}
```
- Évalue le coût d'accès (murs à casser, bombes à éviter)
- Ne va chercher que les powerups "rentables"
- Ignore les pièges

#### 4. Pose Stratégique de Bombes
```java
// Poser une bombe peut piéger un joueur ET révéler un mur derrière
if (isJustifiedToPutBomb()) {
    // La bombe doit :
    // - Tuer ou repousser un joueur OU
    // - Casser un mur menant à un powerup
    putBomb();
}
```
- Chaque bombe doit avoir une raison
- Peut servir à :
  - Repousser un joueur
  - Révéler des powerups cachés
  - Casser les murs tactiquement

### Paramètres par Difficulté

| Paramètre | EASY | MEDIUM | HARD |
|-----------|------|--------|------|
| Vision Radius | 5 | 7 | 10 |
| Powerup Priority | 70% | 80% | 90% |
| Attack Weakened | 40% | 60% | 80% |
| Risk Threshold | 5 | 3 | 1 |
| Bomb Placement Wisdom | 50% | 75% | 95% |
| Powerup Detection Range | 6 | 8 | 12 |

### Avantages
✅ Très efficace à long terme (accumule des powerups)
✅ Stratégique et intelligente
✅ Balance entre attaque et défense

### Inconvénients
❌ Lente au démarrage (pas encore de powerups)
❌ Peut se faire surprendre en cherchant des powerups
❌ Dépend beaucoup de la disponibilité des powerups

---

## 📊 Comparaison des Trois Stratégies

### Tableau Comparatif

| Aspect | Safe | Aggressive | Stealer |
|--------|------|-----------|---------|
| **Survie** | ⭐⭐⭐⭐⭐ | ⭐⭐ | ⭐⭐⭐ |
| **Kills** | ⭐ | ⭐⭐⭐⭐⭐ | ⭐⭐⭐ |
| **Efficacité** | Moyenne | Haute | Très Haute |
| **Prévisibilité** | Très High | Moyenne | Basse |
| **Adaptabilité** | Basse | Moyenne | Haute |
| **Complexité** | Basse | Moyenne | Haute |

### Matrice de Victoire (1 vs 1)

```
        Safe    Aggressive  Stealer
Safe    50%     35%         45%
Aggressive 65%  50%         40%
Stealer 55%     60%         50%
```

### Scénarios Idéaux

**SafeStrategy brille quand :**
- Beaucoup d'autres joueurs (chaos = protection)
- Peu de powerups (pas d'avantage à chercher)
- Cartes très exposées (fuite est facile)

**AggressiveStrategy brille quand :**
- 1v1 contre un joueur faible
- Beaucoup d'espace pour les bombes
- Objectif = éliminer rapidement

**StealerStrategy brille quand :**
- Beaucoup de powerups disponibles
- Cartes labyrinthiques
- Jeu à long terme (accumulation)

---

## 🎮 Utilisation en Code

### Utiliser SafeStrategy
```java
Strategy botStrategy = new SafeStrategy(BotDifficulty.MEDIUM);
player.setStrategy(botStrategy);
```

### Utiliser AggressiveStrategy
```java
Strategy botStrategy = new AggressiveStrategy(BotDifficulty.HARD);
player.setStrategy(botStrategy);
```

### Utiliser StealerStrategy
```java
Strategy botStrategy = new StealerStrategy(BotDifficulty.MEDIUM);
player.setStrategy(botStrategy);
```

### Utiliser Avec Difficultés Variables
```java
// Créer plusieurs bots avec différentes stratégies et difficultés
players.add(new Player(new SafeStrategy(BotDifficulty.EASY), "SafeEasy"));
players.add(new Player(new AggressiveStrategy(BotDifficulty.HARD), "AggHard"));
players.add(new Player(new StealerStrategy(BotDifficulty.MEDIUM), "StealMed"));
```

---

## 🔧 Concepts Implémentation

### Arbre Décisionnel
Chaque stratégie suit un arbre de décisions :
```
Condition 1 ? → Action 1
      ↓ NON
Condition 2 ? → Action 2
      ↓ NON
Condition 3 ? → Action 3
      ↓ NON
Action par défaut
```

### Capteurs
Toutes les stratégies utilisent les mêmes capteurs :
- Distance aux bombes
- Distance aux joueurs
- Présence de powerups
- Présence de murs cassables

### Paramètres par Difficulté
Chaque stratégie adapte ses paramètres :
- EASY : Plus stupide, prend plus de risques
- MEDIUM : Équilibré
- HARD : Plus intelligent, stratégique

---

## 📚 Voir Aussi

- **NeuralNetworkStrategy** : Approche par réseau de neurones
- **QLearningStrategy** : Approche par Q-Learning
- **INDEX.md** : Navigation complète

**Dernière mise à jour** : Mars 2026
