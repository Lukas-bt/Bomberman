# 📑 Index et Guide de Navigation

Bienvenue dans l'index complet de la documentation IA/Bots. Utilisez ce guide pour trouver rapidement ce que vous cherchez.

---

## 🎯 Par Cas d'Usage

### "Je veux juste comprendre comment les bots fonctionnent"
→ Commencez par **STRATEGIES_GUIDE.md**
- Les 3 stratégies de base
- Facile à comprendre
- Pas de maths complexes

### "Je veux en savoir plus sur l'apprentissage"
→ Lire **GENETIC_ALGORITHM.md** puis **QLEARNING_BELLMAN.md**
- Deux approches d'apprentissage
- Explications progressives
- Comparaison incluse

### "Je dois déboguer un bot"
→ Consultez **STRATEGIES_GUIDE.md** d'abord, puis la section "Débogage"
- Arbre décisionnel clair
- Facile à tracer
- Identifier le problème rapidement

### "Je dois implémenter une nouvelle stratégie"
→ Inspirez-vous de **STRATEGIES_GUIDE.md**
- Pattern de l'interface Strategy
- Hiérarchie d'actions recommandée
- Paramètres par difficulté

### "Je veux optimiser la performance"
→ Consultez **GENETIC_ALGORITHM.md**
- Comment fonctionne l'apprentissage
- Hyperparamètres clés
- Convergence et timing

### "Je dois améliorer l'apprentissage en jeu"
→ Lisez **QLEARNING_BELLMAN.md**
- Système de récompenses
- Discrétisation d'état
- Politique epsilon-greedy

---

## 📚 Table des Matières Détaillée

### README.md (ce package)
- Vue d'ensemble des trois approches
- Métaphores et concepts clés
- Comment commencer

### STRATEGIES_GUIDE.md

**SafeStrategy (Prudente)**
- Objectif : Survivre
- Hiérarchie : Fuite → Powerups → Murs → Exploration
- Paramètres : Difficulté EASY/MEDIUM/HARD
- Avantages : Stable, prévisible, survit longtemps
- Inconvénients : N'attaque pas, craintive

**AggressiveStrategy (Attaque)**
- Objectif : Tuer les joueurs
- Phase Chaos : 3+ joueurs → attaque aléatoire
- Phase Duel : 2 joueurs → combat intensif
- NOUVEAU : Casse les murs pour atteindre les joueurs
- Avantages : Très efficace pour éliminer
- Inconvénients : Meurt souvent

**StealerStrategy (Tactique)**
- Objectif : Accumuler des powerups
- Vol stratégique de powerups
- Attaque des joueurs affaiblis
- Pose de bombes justifiée
- Avantages : Stratégique, balance
- Inconvénients : Lente au démarrage

### GENETIC_ALGORITHM.md

**NeuralNetwork (Architecture)**
- Entrées : 6 (position, santé, bombes, ennemis, powerups)
- Couche cachée : ~20 neurones
- Sorties : 5 (N, S, E, W, BOMB)
- Activation : Sigmoid

**GeneticAlgorithm (Évolution)**
- Population : 100 réseaux
- Générations : 100+
- Sélection : Top 20%
- Crossover : Fusion de parents
- Mutation : Perturbation gaussienne

**Cycle d'Entraînement**
- [1] Initialiser population
- [2] Évaluer fitness (jouer des parties)
- [3] Sélectionner meilleurs
- [4] Reproduction (crossover + mutation)
- [5] Répéter

**Hyperparamètres**
- Population Size : 100
- Mutation Rate : 0.1
- Mutation Scale : 0.2
- Elite Size : 20%

**Performance**
- Converge lentement (100+ générations)
- Très gourmand en ressources
- Résultat non-déterministe
- Performance excellente une fois entraîné

### QLEARNING_BELLMAN.md

**Équation de Bellman**
```
Q(s, a) ← Q(s, a) + α[r + γ·max(Q(s', a')) - Q(s, a)]
```
- α = Taux d'apprentissage (0.1)
- r = Récompense immédiate
- γ = Facteur de discount (0.9)

**Système de Récompenses**
- Survie : +1.0
- Kill ennemi : +100.0
- Powerup : +10.0
- Mur cassé : +2.0
- Touché bombe : -50.0
- Stuck : -1.0

**Discrétisation d'État**
- 6 dimensions (bombe, joueur, murs, powerup, santé, bombes)
- 3 niveaux par dimension (0=bas, 1=moyen, 2=haut)
- Total : 3^6 = 729 états possibles

**Politique Epsilon-Greedy**
- 80% : Exploiter (meilleure Q-value)
- 20% : Explorer (action aléatoire)

**Tableau Q**
- Structure : Map<State → Map<Action → Q-value>>
- Croissance : ~200 états après 1000 actions
- Apprentissage : Mise à jour via Bellman

**Convergence**
- Phase 1 (0-300) : Exploration, performance mauvaise
- Phase 2 (300-1000) : Amélioration rapide
- Phase 3 (1000+) : Stable, amélioration lente

---

## 🔍 Index Conceptuel

### A

**Activation Function**
- Sigmoid utilisée dans les réseaux
- Voir : GENETIC_ALGORITHM.md → Architecture du NeuralNetwork

**Algorithme Génétique**
- Voir : GENETIC_ALGORITHM.md complet
- Métaphore : Évolution naturelle
- Cycle : Initialisation → Évaluation → Sélection → Reproduction

**Arbre Décisionnel**
- Voir : STRATEGIES_GUIDE.md
- Utilisé par toutes les stratégies classiques
- Hiérarchie d'actions

**Apprentissage**
- Génétique : Entre les parties (100+ générations)
- Q-Learning : Temps réel (action par action)
- Stratégies : Aucun (statique)

### B

**Bellman, Équation de**
- Voir : QLEARNING_BELLMAN.md complet
- Fondation du Q-Learning
- Formule : Q(s, a) ← Q(s, a) + α[r + γ·max(Q(s', a')) - Q(s, a)]

**Bias (Biais)**
- Neurone : Terme constant
- Voir : GENETIC_ALGORITHM.md → Architecture du NeuralNetwork

**Bombe (Mécanique)**
- SafeStrategy : FUIR
- AggressiveStrategy : POSER
- StealerStrategy : Stratégique

### C

**Convergence**
- Q-Learning : ~1000-2000 actions
- Génétique : ~100 générations
- Voir : QLEARNING_BELLMAN.md et GENETIC_ALGORITHM.md

**Crossover**
- Reproduction de réseaux
- Voir : GENETIC_ALGORITHM.md → Reproduction

### D

**Débogage**
- Stratégies : Tracer l'arbre décisionnel
- Génétique : Inspecter les poids du réseau
- Q-Learning : Vérifier la table Q

**Difficulté (Niveau)**
- EASY : Plus stupide, prend des risques
- MEDIUM : Équilibré
- HARD : Plus intelligent, stratégique
- Voir : STRATEGIES_GUIDE.md

**Discount Factor (γ)**
- Valeur : 0.9 (standard)
- Signification : Valorise le futur à 90%
- Haut : Focus futur, Bas : Focus présent
- Voir : QLEARNING_BELLMAN.md

**Discrétisation d'État**
- Conversion continu → discret
- 6 dimensions, 3 niveaux chacun
- Voir : QLEARNING_BELLMAN.md

### E

**Élitisme (Selection)**
- Garder les meilleurs sans modification
- Génétique : Top 20%
- Voir : GENETIC_ALGORITHM.md → Sélection

**Epsilon-Greedy**
- 80% exploitation, 20% exploration
- Voir : QLEARNING_BELLMAN.md complet

**État**
- Continu dans le jeu réel
- Discrétisé pour Q-Learning
- Voir : QLEARNING_BELLMAN.md → Discrétisation

**Évaluation (Fitness)**
- Mesure la qualité d'un réseau
- Génétique : Jouer des parties
- Voir : GENETIC_ALGORITHM.md

### F

**Fitness**
- Score de qualité du réseau
- Formule : Kills×100 + Health×10 + Powerups×5 - Deaths×50 + Bonus victoire
- Voir : GENETIC_ALGORITHM.md → Évaluation

**Forward Pass**
- Prédiction via le réseau
- Voir : GENETIC_ALGORITHM.md → Processus Forward

### G

**Gène (Gene)**
- Poids des neurones
- Voir : GENETIC_ALGORITHM.md

**Génération**
- Une itération du cycle génétique
- 100+ généralement
- Voir : GENETIC_ALGORITHM.md

### H

**Hidden Layer (Couche cachée)**
- 20 neurones par défaut
- Entre entrées et sorties
- Voir : GENETIC_ALGORITHM.md → Architecture

**Hiérarchie d'Actions**
- Ordre de priorité des décisions
- SafeStrategy : Fuite → Powerups → Murs → Exploration
- Voir : STRATEGIES_GUIDE.md

### L

**Learning Rate (α)**
- Valeur : 0.1 (standard)
- Signification : Apprendre 10% de la différence
- Haut : Converge vite mais instable
- Bas : Converge lent mais stable
- Voir : QLEARNING_BELLMAN.md

### M

**Mutation (Génétique)**
- Perturbation aléatoire des poids
- Taux : 0.1 (10% de chance)
- Magnitude : 0.2 (Gaussienne)
- Voir : GENETIC_ALGORITHM.md

### N

**NeuralNetwork**
- 6 entrées, 20 cachées, 5 sorties
- Entraîné par algorithme génétique
- Voir : GENETIC_ALGORITHM.md

**NeuralNetworkStrategy**
- Utilise le réseau entraîné
- Prédiction : inputs → outputs
- Sélection d'action : argmax des sorties
- Voir : GENETIC_ALGORITHM.md

### P

**Performance**
- Stratégies : Moyenne
- Génétique : Excellente (une fois entraîné)
- Q-Learning : Bonne
- Voir : Comparaisons dans chaque doc

**Politique (Policy)**
- Stratégie de décision
- Epsilon-greedy pour Q-Learning
- Déterministe pour stratégies
- Voir : QLEARNING_BELLMAN.md

**Population**
- Ensemble de réseaux
- Taille : 100
- Voir : GENETIC_ALGORITHM.md

**Powerup**
- SafeStrategy : CHERCHE
- AggressiveStrategy : SECONDAIRE
- StealerStrategy : VOL

**Précision (Difficulté)**
- Voir Difficulté

### Q

**Q-Learning**
- Apprentissage par renforcement
- Équation Bellman
- Voir : QLEARNING_BELLMAN.md complet

**Q-Value**
- Valeur estimée d'une action
- Stockée dans table Q
- Voir : QLEARNING_BELLMAN.md

### R

**Récompense (Reward)**
- Immédiate dans Q-Learning
- Finale dans Génétique
- Voir : Système de récompenses dans chaque doc

**Reproduction**
- Crossover + Mutation
- Voir : GENETIC_ALGORITHM.md

**Réseau de Neurones**
- Voir : NeuralNetwork
- Voir : GENETIC_ALGORITHM.md

### S

**SafeStrategy**
- Voir : STRATEGIES_GUIDE.md section SafeStrategy
- Objectif : Survivre
- Hiérarchie : Fuite → Powerups → Murs → Exploration

**Sélection (Génétique)**
- Choisir les meilleurs pour reproduire
- Méthode : Top 20% (élitisme)
- Voir : GENETIC_ALGORITHM.md

**Sigmoid (Fonction)**
- Activation des neurones
- Sortie : [0, 1]
- Voir : GENETIC_ALGORITHM.md

**State (État)**
- Description de la situation
- Discrétisé en 6 dimensions
- Voir : QLEARNING_BELLMAN.md

**StealerStrategy**
- Voir : STRATEGIES_GUIDE.md section StealerStrategy
- Objectif : Accumuler powerups
- Hiérarchie : Vol → Attaque faibles → Recherche → Bombe stratégique

**Strategy (Interface)**
- Implémentée par tous les bots
- Méthode : execute(Player, Game)
- Voir : STRATEGIES_GUIDE.md → Implémentation

### T

**Table Q**
- Stockage des Q-values
- Structure : Map<State → Map<Action → Q-value>>
- Croissance : ~200-600 états après 1000-10000 actions
- Voir : QLEARNING_BELLMAN.md

**Temporal Difference (TD)**
- Différence temporelle
- Formule : r + γ·max(Q(s', a')) - Q(s, a)
- Voir : QLEARNING_BELLMAN.md

### W

**Weights (Poids)**
- Connexions entre neurones
- Partie du "gène"
- Evoluent dans l'algorithme génétique
- Voir : GENETIC_ALGORITHM.md

---

## ❓ Questions Fréquentes

### Q1 : Quelle stratégie choisir ?
**R :** Dépend du cas :
- Survie longue ? → SafeStrategy
- Éliminer rapidement ? → AggressiveStrategy
- Jeu équilibré ? → StealerStrategy
- Ou utiliser Q-Learning pour adapter en temps réel
- Voir : STRATEGIES_GUIDE.md

### Q2 : Comment déboguer un bot qui perd ?
**R :**
1. Vérifier l'arbre décisionnel (STRATEGIES_GUIDE.md)
2. Logger chaque décision et son résultat
3. Vérifier les paramètres de difficulté
4. Voir : STRATEGIES_GUIDE.md → Concepts Implémentation

### Q3 : Q-Learning ou Génétique ?
**R :**
- Q-Learning : Apprendre en temps réel, plus rapide
- Génétique : Meilleur résultat final, mais plus lent
- Voir : Comparaison dans QLEARNING_BELLMAN.md et GENETIC_ALGORITHM.md

### Q4 : Comment améliorer la performance du Q-Learning ?
**R :**
- Augmenter les récompenses positives
- Améliorer le système de récompenses (voir QLEARNING_BELLMAN.md)
- Ajuster α, γ, ε
- Discrétiser différemment

### Q5 : Comment entraîner un réseau génétique ?
**R :**
- Consulter GENETIC_ALGORITHM.md
- Ajuster hyperparamètres
- Laisser tourner 100+ générations
- Sauvegarder le meilleur réseau

### Q6 : Pourquoi mon bot est-il stupide ?
**R :**
- Vérifier les paramètres de difficulté
- Vérifier le système de récompenses (Q-Learning)
- Vérifier l'arbre décisionnel (Stratégies)
- Augmenter le temps d'entraînement (Génétique)

### Q7 : Comment combiner plusieurs stratégies ?
**R :**
- Créer une stratégie composite
- Implémenter Strategy interface
- Utiliser d'autres stratégies internes
- Exemple dans STRATEGIES_GUIDE.md

### Q8 : Quelle est la complexité computationnelle ?
**R :**
- Stratégies : O(n) où n = taille de la vision
- Q-Learning : O(états × actions) pour table Q
- Génétique : O(population × parties × temps_partie)

### Q9 : Comment déboguer un réseau neuronâl ?
**R :**
- Inspecter les poids (GENETIC_ALGORITHM.md)
- Vérifier les sorties (forward pass)
- Afficher la fitness au cours de l'entraînement
- Sauvegarder et charger les réseaux

### Q10 : Quelle est la meilleure approche ?
**R :**
- Dépend des objectifs
- Stratégies : Simple, efficace, prévisible
- Génétique : Haute performance, complexe
- Q-Learning : Équilibré, adaptif
- Recommandé : Commencer par Stratégies, puis Q-Learning

---

## 📊 Comparaison Rapide

| Aspect | Stratégies | Génétique | Q-Learning |
|--------|-----------|-----------|------------|
| **Complexité** | Basse | Haute | Moyenne |
| **Performance** | ⭐⭐⭐ | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐ |
| **Temps Setup** | 5 min | 1+ jour | 1+ heure |
| **Compréhensibilité** | ⭐⭐⭐⭐⭐ | ⭐ | ⭐⭐⭐ |
| **Adaptabilité** | Basse | Moyenne | Haute |
| **Ressources** | Basse | Très haute | Moyenne |

---

## 🎓 Ordre de Lecture Recommandé

### Pour Comprendre
1. README.md (vue d'ensemble)
2. STRATEGIES_GUIDE.md (concepts de base)
3. QLEARNING_BELLMAN.md (apprentissage simple)
4. GENETIC_ALGORITHM.md (apprentissage complexe)

### Pour Implémenter
1. STRATEGIES_GUIDE.md (patterns simples)
2. QLEARNING_BELLMAN.md (si temps réel)
3. GENETIC_ALGORITHM.md (si haute performance)

### Pour Déboguer
1. STRATEGIES_GUIDE.md (vérifier logique)
2. QLEARNING_BELLMAN.md (inspecter table Q)
3. GENETIC_ALGORITHM.md (analyser poids)

### Pour Optimiser
1. QLEARNING_BELLMAN.md (hyperparamètres)
2. GENETIC_ALGORITHM.md (hyperparamètres)
3. STRATEGIES_GUIDE.md (ajuster la logique)

---

## 🔗 Références Croisées

**SafeStrategy** → STRATEGIES_GUIDE.md
**AggressiveStrategy** → STRATEGIES_GUIDE.md
**StealerStrategy** → STRATEGIES_GUIDE.md
**NeuralNetwork** → GENETIC_ALGORITHM.md
**GeneticAlgorithm** → GENETIC_ALGORITHM.md
**QLearningNetwork** → QLEARNING_BELLMAN.md
**QLearningStrategy** → QLEARNING_BELLMAN.md

---

**Dernière mise à jour** : Mars 2026
**Maintenu par** : Équipe SAE 4.01
