# 🤖 Documentation - Systèmes d'IA et Bots Bomberman

Bienvenue dans la documentation des systèmes d'intelligence artificielle du projet Bomberman SAE 4.01 !

Ce package contient l'implémentation de trois approches distinctes pour créer des bots joueurs autonomes :

## 📚 Structure de la Documentation

### 1. **STRATEGIES_GUIDE.md**
Guide complet des trois stratégies "classiques" basées sur des arbres décisionnels :
- **SafeStrategy** : Priorité à la survie, évite les risques
- **AggressiveStrategy** : Attaque agressive des joueurs
- **StealerStrategy** : Vol de powerups et avantages tactiques

### 2. **GENETIC_ALGORITHM.md**
Documentation de l'approche évolutionnaire :
- Architecture du **NeuralNetwork** (réseau de neurones)
- Implémentation de l'**algorithme génétique**
- Processus de sélection, mutation et crossover
- Entraînement inter-parties

### 3. **QLEARNING_BELLMAN.md**
Explication détaillée du **Q-Learning** avec équation de Bellman :
- Apprentissage par renforcement en temps réel
- Système de récompenses immédiate
- Politique epsilon-greedy
- Formule mathématique complète

### 4. **INDEX.md**
Index de navigation et guide de lecture :
- Recommandations par cas d'usage
- Index conceptuel complet
- Questions fréquemment posées

---

## 🎯 Les Trois Approches Comparées

| Aspect | Stratégies Classiques | Génétique | Q-Learning |
|--------|----------------------|-----------|------------|
| **Type d'apprentissage** | Arbre décisionnel | Évolutionnaire | Renforcement |
| **Quand apprend** | Statique | Entre les parties | Pendant le jeu |
| **Récompense** | Logique codée | Fitness finale | Immédiate (Bellman) |
| **État** | Continu | Continu | Discrétisé (6D) |
| **Temps convergence** | N/A | 100+ générations | 1000+ ticks |
| **Complexité** | Basse | Haute | Moyenne |

---

## 🚀 Commencer

### Pour Comprendre les Bases
Commencez par **STRATEGIES_GUIDE.md** pour comprendre comment fonctionne un arbre décisionnel simple.

### Pour l'Apprentissage Évolutionnaire
Consultez **GENETIC_ALGORITHM.md** pour découvrir comment des réseaux de neurones évoluent.

### Pour l'Apprentissage par Renforcement
Lisez **QLEARNING_BELLMAN.md** pour maîtriser l'équation de Bellman et le Q-Learning.

### Pour la Navigation
Utilisez **INDEX.md** pour trouver rapidement ce que vous cherchez.

---

## 📖 Détails Rapides

### SafeStrategy (Prudente)
```java
Hiérarchie des actions :
1. Fuir les bombes ⚠️
2. Collecter les powerups 🎁
3. Détruire les murs 🧱
4. Explorer la carte 🗺️
```

### AggressiveStrategy (Attaque)
```java
Hiérarchie des actions :
1. Poser des bombes 💣
2. Attaquer les joueurs 🎯
3. Collecter les powerups 🎁
4. Détruire les murs 🧱
```

### StealerStrategy (Tactique)
```java
Hiérarchie des actions :
1. Poser des bombes près des powerups 💣
2. Voler les powerups 🎁
3. Attaquer les joueurs distants 🎯
4. Détruire les murs stratégiquement 🧱
```

---

## 🔧 Implémentation

### Classe Strategy (Interface)
```java
public interface Strategy {
    void execute(Player player, Game game);
}
```
Toutes les stratégies implémentent cette interface unique.

### Package Structure
```
iut.Entites.AI/
├── Strategy.java (interface)
├── SafeStrategy.java
├── AggressiveStrategy.java
├── StealerStrategy.java
├── NeuralNetwork.java
├── GeneticAlgorithm.java
├── NeuralNetworkStrategy.java
├── NeuralNetworkExamples.java
├── QLearningNetwork.java
├── QLearningStrategy.java
├── QLearningExample.java
└── Explications/ (ce dossier)
    ├── README.md (vous êtes ici)
    ├── STRATEGIES_GUIDE.md
    ├── GENETIC_ALGORITHM.md
    ├── QLEARNING_BELLMAN.md
    └── INDEX.md
```

---

## 🎓 Concepts Clés

### 1. Discrétisation d'État (Q-Learning)
L'environnement continu est converti en 6 dimensions discrètes :
- **Proximité des bombes** (0=loin, 1=modéré, 2=proche)
- **Proximité des joueurs** (0=loin, 1=modéré, 2=proche)
- **Densité des murs** (0=peu, 1=modéré, 2=beaucoup)
- **Disponibilité des powerups** (0=aucun, 1=disponible)
- **État de santé** (0=bas, 1=moyen, 2=bon)
- **Stock de bombes** (0=vide, 1=peu, 2=beaucoup)

### 2. Équation de Bellman (Q-Learning)
```
Q(s,a) ← Q(s,a) + α[r + γ·max(Q(s',a')) - Q(s,a)]
```
Où :
- **Q(s,a)** : Valeur estimée d'une action dans un état
- **α** : Taux d'apprentissage (0.1)
- **r** : Récompense immédiate
- **γ** : Facteur de discount (0.9)

### 3. Politique Epsilon-Greedy
- **80% exploitation** : Choisir la meilleure action connue
- **20% exploration** : Choisir une action aléatoire

---

## 📊 Système de Récompenses (Q-Learning)

| Événement | Récompense |
|-----------|-----------|
| Survie par tick | +1.0 |
| Ennemi tué | +100.0 |
| Powerup collecté | +10.0 |
| Mur détruit | +2.0 |
| Touché par bombe | -50.0 |
| Inactivité (stuck) | -1.0 |

---

## 🔗 Références

- **AlphaGo** : Utilise Q-Learning pour maîtriser le jeu de Go
- **AlphaZero** : Combine réseaux de neurones et recherche arborescente
- **Bellman Equation** : Fondation du Dynamic Programming
- **Genetic Algorithms** : Inspirés par la sélection naturelle

---

## ❓ Questions ?

Consultez **INDEX.md** pour :
- Une table des matières complète
- Un index conceptuel
- Des questions fréquemment posées
- Des recommandations de lecture

---

**Dernière mise à jour** : Mars 2026
**Package** : `iut.Entites.AI.Explications`
