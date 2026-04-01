# 🧠 Q-Learning et Équation de Bellman

## Vue d'Ensemble

Le **Q-Learning** est une technique d'apprentissage par renforcement où l'agent apprend les valeurs des actions **en temps réel pendant le jeu**.

Contrairement à l'algorithme génétique (qui apprend entre les parties) ou aux stratégies classiques (qui ne changent jamais), le Q-Learning améliore continuellement sa décision **action par action**.

### Métaphore Intuitive

```
Vous ne savez pas si aller au restaurant A ou B.
Vous allez au A → Vous aimez → Valeur(A) augmente
Vous allez au B → Vous n'aimez pas → Valeur(B) diminue
Prochain fois : Vous allez au A (expérience vous a appris)
```

---

## Équation de Bellman Complète

### Formule Mathématique

```
Q(s, a) ← Q(s, a) + α[r + γ·max(Q(s', a')) - Q(s, a)]
```

### Décomposition

```
Q(s, a)              = Valeur estimée de faire 'a' en état 's'
α (alpha)            = Taux d'apprentissage (0.1)
r                    = Récompense immédiate
γ (gamma)            = Facteur de réduction (0.9)
max(Q(s', a'))       = Meilleure Q-value de l'état suivant
```

### Interprétation Intuitive

```
Nouvelle Q-value = Ancienne Q-value + α × [Récompense + γ × Futur - Ancienne Q-value]
                                        └─────────────────────────────────┘
                                              Temporal Difference (TD)
```

---

## Explication Détaillée - Pas à Pas

### Étape 1 : État Initial

```
Situation actuelle du jeu → État 's'

Capteurs:
- Distance aux bombes : 0.5
- Distance aux joueurs : 0.3
- Densité des murs : 0.4
- Powerups disponibles : Oui (0.2)
- Santé : 100% → Normalisée (1.0)
- Stock de bombes : 2/4 → (0.5)
```

L'état est **discrétisé** en 6 dimensions :

```java
// État continu → État discret
boolean far_bomb = distance_bomb > 3;     // 0 ou 1
boolean far_player = distance_player > 5; // 0 ou 1
boolean many_walls = wall_count > 5;      // 0 ou 1
// etc.

// Résultat : état s = (0, 1, 1, 1, 1, 0) par ex.
```

### Étape 2 : Sélection d'Action (Epsilon-Greedy)

```
Générer nombre aléatoire : x ∈ [0, 1]

Si x < 0.2 (20%) → Choisir action ALÉATOIRE
       ↓ (Exploration)
       Actions possibles: [N, S, E, W, BOMB]
       Choisir random : ex. "MOVE_NORTH"

Sinon → Choisir meilleure Q-value connue
       ↓ (Exploitation)
       Q(s, N) = 5.2     ← Meilleure
       Q(s, S) = 3.1
       Q(s, E) = 4.8
       Q(s, W) = 2.3
       Q(s, B) = 1.9
       Choisir "MOVE_NORTH"
```

### Étape 3 : Exécution et Observation

```
Action : MOVE_NORTH
Résultat : Bot se déplace vers le nord

Nouveaux capteurs :
- Position change
- Bombe explose près (boom!) → Distance augmente
- Joueur se rapproche

Nouvel état observé → État 's''
Récompense reçue → 'r'
```

### Étape 4 : Calcul de la Récompense Immédiate

```
Récompense = Somme des critères

r = +1.0  (survie)
r += -50  (touché par bombe)  → Total = -49

OU

r = +1.0  (survie)
r += +100 (ennemi tué) → Total = +101

OU

r = +1.0  (survie) seule → Total = +1.0
```

### Étape 5 : Calcul de la Meilleure Q-value Future

```
État suivant : s'
Q-values de s' :
    Q(s', N) = 8.1
    Q(s', S) = 6.3
    Q(s', E) = 7.9
    Q(s', W) = 5.2
    Q(s', B) = 4.1

max(Q(s', a')) = 8.1  (action NORTH au tour suivant)
```

### Étape 6 : Application de Bellman

```
Paramètres fixes :
    α = 0.1     (apprendre 10% de la différence)
    γ = 0.9     (le futur vaut 90% du présent)

Calcul Temporal Difference :
    TD = r + γ·max(Q(s', a')) - Q(s, a)
    TD = -49 + 0.9 × 8.1 - 5.2
    TD = -49 + 7.29 - 5.2
    TD = -46.91

Mise à jour :
    Q_new(s, a) = Q_old(s, a) + α × TD
    Q_new(s, N) = 5.2 + 0.1 × (-46.91)
    Q_new(s, N) = 5.2 - 4.691
    Q_new(s, N) = 0.509
```

**Interprétation :**
- L'action NORTH avait valeur 5.2
- On a reçu récompense -49 (bombe!)
- La future meilleure action vaut 8.1
- Résultat final : 0.509 (l'action était mauvaise, elle a puni)

---

## Système de Récompenses Détaillé

### Récompenses Multiples

```
Base         : +1.0    (survie chaque tick)
Kill ennemi  : +100.0  (beaucoup)
Powerup      : +10.0   (gratifiant)
Mur cassé    : +2.0    (bonus mineur)
Touché bombe : -50.0   (gros malus)
Stuck        : -1.0    (inactivité)
```

### Combinaison de Récompenses

```
Scénario 1 : Juste survit
    r = 1.0

Scénario 2 : Tue un ennemi
    r = 1.0 + 100.0 = 101.0

Scénario 3 : Tue un ennemi + cassé un mur
    r = 1.0 + 100.0 + 2.0 = 103.0

Scénario 4 : Se fait toucher par une bombe
    r = 1.0 - 50.0 = -49.0

Scénario 5 : Reste immobile 3 ticks
    r = 1.0 - 1.0 = 0.0 (nul)
```

### Calcul Implémentation

```java
private Reward calculateReward(int deltaKills, int deltaPowerups, 
                              int deltaWalls, boolean bombHit, boolean wasStuck) {
    double reward = 0.0;
    
    // Base : survie
    reward += 1.0;
    
    // Événements positifs
    reward += deltaKills * 100.0;
    reward += deltaPowerups * 10.0;
    reward += deltaWalls * 2.0;
    
    // Événements négatifs
    if (bombHit) reward -= 50.0;
    if (wasStuck) reward -= 1.0;
    
    return Math.max(-50, reward);  // Min -50
}
```

---

## Discrétisation d'État

### Problème

Le jeu fournit des **données continues** :
- Position : (5.23, 10.87)
- Santé : 87.5%
- Distance : 2.3 cellules
- etc.

Mais Q-Learning a besoin d'états **discrets** pour la table Q.

### Solution : Discrétisation

```
Valeur continue [0, 1] → 3 catégories

Dimension : Proximité de bombes
  Distance 0-2 cellules   → 2 (très proche)
  Distance 2-5 cellules   → 1 (modéré)
  Distance >5 cellules    → 0 (loin)

Dimension : Santé
  0-33%                   → 0 (bas)
  33-66%                  → 1 (moyen)
  66-100%                 → 2 (bon)
```

### Code Implémentation

```java
public static State fromSensors(double bombDist, double playerDist, 
                               double wallDensity, double powerupDensity,
                               double health, double bombStock) {
    State s = new State();
    
    // Discrétiser en 3 niveaux (0, 1, 2)
    s.bombProximity = discretize(bombDist, 0.33, 0.66);
    s.playerProximity = discretize(playerDist, 0.33, 0.66);
    s.wallDensity = discretize(wallDensity, 0.33, 0.66);
    s.powerupAvailable = powerupDensity > 0.3 ? 1 : 0;  // Binaire
    s.healthStatus = discretize(health, 0.33, 0.66);
    s.bombStock = discretize(bombStock, 0.33, 0.66);
    
    return s;
}

private static int discretize(double value, double t1, double t2) {
    if (value < t1) return 0;      // Bas
    if (value < t2) return 1;      // Moyen
    return 2;                       // Haut
}
```

### Résultat

```
État discret : (1, 2, 0, 1, 2, 1)
│  │  │  │  │  │
│  │  │  │  │  └─ Bombe stock: moyen
│  │  │  │  └────  Santé: bon
│  │  │  └─────── Powerup: disponible
│  │  └──────────  Densité murs: peu
│  └─────────────  Proximité joueur: très proche
└────────────────  Proximité bombe: modéré
```

---

## Politique Epsilon-Greedy

### Motivation

Sans exploration, le bot resterait bloqué aux mauvaises stratégies initiales.
L'exploration aléatoire permet de découvrir de meilleures actions.

### Algorithme

```
À chaque action :
    random = nombre aléatoire [0, 1]
    
    Si random < ε (epsilon) :
        ↓
        Choisir action ALÉATOIRE
        (Exploration)
    
    Sinon :
        ↓
        Choisir meilleure Q-value
        (Exploitation)
```

### Avec ε = 0.2

```
20% du temps : Tenter des actions nouvelles/mauvaises
80% du temps : Utiliser les meilleures actions apprises

Avantage : Découvrir des chemins meilleurs
Inconvénient : Parfois prend des décisions stupides
```

### Adaptation Temporelle

Optionnellement, diminuer ε au fil du temps :

```
ε(t) = ε₀ × (1 - t / T)

Où t = tick actuel, T = total de ticks

Effet : Beaucoup d'exploration au début, 
        moins à la fin quand apprendre est terminé
```

---

## Convergence et Apprentissage

### Courbe d'Apprentissage Typique

```
Performance
     ↑
     │         ╱╲
     │        ╱  ╲╱╲
 Bon │   ___╱     ╲╱╲───  ← Convergence atteinte
     │  ╱
     │ ╱
Mauvais
     │╱
     └──────────────────→ Nombre d'actions
       0   500  1000  2000
```

### Phases d'Apprentissage

**Phase 1 : Exploration (0-300 actions)**
- Performance très mauvaise
- Bot teste beaucoup d'actions aléatoires
- Q-values remplissent progressivement

**Phase 2 : Transition (300-1000 actions)**
- Performance s'améliore rapidement
- Bot commence à exploiter ce qu'il apprend
- Découvertes importantes

**Phase 3 : Convergence (1000+ actions)**
- Performance stabilisée
- Q-values se stabilisent
- Amélioration très lente

---

## Hyperparamètres Clés

### Taux d'Apprentissage α

```
α = 0.1  (Standard)

Haut (0.5) : Apprendre vite mais instable
            nouvelle_Q = ancienne_Q + 0.5 × TD
                       (change beaucoup)

Bas (0.01) : Apprendre lentement mais stable
            nouvelle_Q = ancienne_Q + 0.01 × TD
                       (change peu)
```

### Facteur de Discount γ

```
γ = 0.9  (Standard)

Élevé (0.99) : Valoriser beaucoup le futur
              bonus_future = 0.99 × 8.1 = 8.019

Bas (0.5) : Valoriser surtout le présent
           bonus_future = 0.5 × 8.1 = 4.05
```

### Exploration ε

```
ε = 0.2  (Standard - 20% aléatoire)

Haut (0.5) : Beaucoup d'exploration, moins stable
Bas (0.05) : Peu d'exploration, converge plus vite
```

---

## Tableau Q

### Structure

```
Table Q = Map de <State → Map de <Action → Q-value>>

Exemple avec 3 états et 5 actions :

State_1:  {N: 5.2, S: 3.1, E: 4.8, W: 2.3, B: 1.9}
State_2:  {N: 8.1, S: 6.3, E: 7.9, W: 5.2, B: 4.1}
State_3:  {N: -2.1, S: 0.3, E: 1.2, W: -1.8, B: -3.5}
...
```

### Croissance

```
Avec 6 dimensions ternaires et 5 actions :
Nombre d'états possibles = 3^6 = 729
Nombre d'entrées Q = 729 × 5 = 3645

Pratiquement :
Après 1000 actions → ~200 états visités
Après 10000 actions → ~600 états visités
```

---

## QLearningStrategy en Pratique

### Cycle Complet

```java
// 1. Observer l'état actuel
State currentState = State.fromSensors(...);

// 2. Choisir action (epsilon-greedy)
String action = qNetwork.selectAction(currentState);

// 3. Exécuter
executeAction(player, action);

// 4. Observer les conséquences
State nextState = State.fromSensors(...);
double reward = calculateReward(...);

// 5. Apprendre via Bellman
qNetwork.updateQValue(currentState, action, reward, nextState);
```

### Code Implémentation

```java
public void updateQValue(State currentState, String action, 
                         double reward, State nextState) {
    // Lire Q(s, a) actuelle
    double currentQ = getQValue(currentState, action);
    
    // Calculer max(Q(s', a'))
    double maxNextQ = getMaxQValue(nextState);
    
    // Appliquer Bellman
    double newQ = currentQ + learningRate * 
                  (reward + discountFactor * maxNextQ - currentQ);
    
    // Stocker
    setQValue(currentState, action, newQ);
}
```

---

## Avantages et Inconvénients

### Avantages ✅
- Apprend **en temps réel** (pas d'attendre entre les parties)
- Converge généralement bien
- Moins complexe que les réseaux de neurones
- Table Q facile à inspecter/déboguer
- Flexible (peut changer l'environnement)

### Inconvénients ❌
- Nécessite **discrétisation** d'état (perte d'information)
- Explose en dimensionalité (trop d'états)
- Converge lentement
- Nécessite beaucoup de mémoire pour grande table Q
- Peut rester bloqué sur mauvaise stratégie

---

## Comparaison des Trois Approches

```
                    Stratégies   Génétique    Q-Learning
─────────────────────────────────────────────────────────
Apprentissage       N/A          Inter-part   Temps réel
Récompense          Codée        Finale       Immédiate
Complexité Math     Basse        Moyenne      Basse-Moyenne
Convergence         N/A          Très lente   Modérée
Performance         Moyenne      Très bonne   Bonne
Stabilité           Haute        Moyenne      Bonne
Déterminisme        Oui          Non          Partiellement
Compréhensibilité   Très Haute   Basse        Haute
```

---

## 📚 Voir Aussi

- **STRATEGIES_GUIDE.md** : Approches statiques simples
- **GENETIC_ALGORITHM.md** : Approche évolutionnaire
- **INDEX.md** : Navigation complète

---

## Références Mathématiques

### Fonction Sigmoid (utilisée dans les réseaux)
```
f(x) = 1 / (1 + e^(-x))
Dérivée : f'(x) = f(x)(1 - f(x))
```

### Équation Bellman Générale (Dynamic Programming)
```
V(s) = E[r + γ·V(s') | s, a]
```

### Convergence Q-Learning
Garantie si :
- Chaque état-action visité infiniment
- α(n) → 0, Σα(n) = ∞
- γ < 1
```

**Dernière mise à jour** : Mars 2026
