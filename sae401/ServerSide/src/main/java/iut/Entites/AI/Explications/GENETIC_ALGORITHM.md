# 🧬 Algorithme Génétique et Réseau de Neurones

## Vue d'Ensemble

L'approche génétique utilise un **réseau de neurones entraîné par algorithme génétique**. 

Contrairement aux stratégies classiques (statiques) et au Q-Learning (apprentissage en temps réel), cette approche apprend **entre les parties** en simulant l'évolution naturelle.

### Métaphore Biologique

```
Réalité Biologique         →  Implémentation
─────────────────────────────────────────────
Population de créatures    →  Population de réseaux
ADN (gènes)               →  Poids des neurones
Sélection naturelle       →  Sélection par fitness
Mutation génétique        →  Perturbation des poids
Crossover                 →  Combinaison de parents
```

---

## Architecture du NeuralNetwork

### Structure Générale

```
Couche d'Entrée     Couche Cachée     Couche de Sortie
(Capteurs)          (Traitement)      (Décisions)

position_x ─┐
position_y  ├─→ [Neurone 1] ─┐
health ─────┤               ├─→ [Sortie 1] action1
bombs ──────┤ [Neurone N] ─┤   [Sortie 2] action2
enemies ────┼─→           ├─→ [Sortie M] actionM
powerups ───┘              ┘
```

### Composition

#### Entrées (Senseurs) - 6 entrées
```java
double positionX;      // Position X normalisée [0-1]
double positionY;      // Position Y normalisée [0-1]
double health;         // Santé normalisée [0-1]
double bombStock;      // Stock de bombes normalisé [0-1]
double enemyDistance;  // Distance moyenne aux ennemis [0-1]
double powerupDistance;// Distance moyenne aux powerups [0-1]
```

#### Couche Cachée - N neurones (10-50 par défaut)
```java
public class Neuron {
    double[] weights;    // Poids des connexions entrantes
    double bias;         // Biais du neurone
    
    double activate(double[] inputs) {
        double sum = bias;
        for (int i = 0; i < inputs.length; i++) {
            sum += inputs[i] * weights[i];
        }
        return sigmoid(sum);  // Fonction d'activation
    }
}
```

#### Fonction d'Activation - Sigmoid
```
f(x) = 1 / (1 + e^(-x))

Propriété : Sortie entre 0 et 1
Dérivée : f'(x) = f(x) × (1 - f(x))
```

#### Sorties (Actions) - 5 sorties
```java
double northOutput;    // Aller nord
double southOutput;    // Aller sud
double eastOutput;     // Aller est
double westOutput;     // Aller ouest
double bombOutput;     // Poser bombe
```

### Processus Forward (Inférence)

```java
// 1. Récupérer les entrées (capteurs)
double[] inputs = {
    player.getPosX() / mapWidth,
    player.getPosY() / mapHeight,
    player.getHealth() / maxHealth,
    player.getStockBombe() / maxBombs,
    estimateEnemyDistance(player),
    estimatePowerupDistance(player)
};

// 2. Calculer les sorties via réseau
double[] hiddenValues = new double[hiddenNeurons.size()];
for (int i = 0; i < hiddenNeurons.size(); i++) {
    hiddenValues[i] = hiddenNeurons.get(i).activate(inputs);
}

// 3. Calculer les sorties finales
double[] outputs = new double[5];
for (int i = 0; i < outputNeurons.size(); i++) {
    outputs[i] = outputNeurons.get(i).activate(hiddenValues);
}

// 4. Décoder l'action
int action = selectAction(outputs);  // Argmax
```

---

## Algorithme Génétique

### Cycle d'Évolution

```
Génération 0
    ↓
[1] Initialiser population aléatoire (100 réseaux)
    ↓
┌─→ [2] Pour chaque réseau : jouer une partie
│       (Mesurer performance = fitness)
│   ↓
│   [3] Sélectionner les meilleurs (top 20%)
│   ↓
│   [4] Reproduction (20% → 100%)
│       └─ Crossover + Mutation
│   ↓
│   Génération suivante
└─── [5] Répéter X générations
    ↓
Réseau converge → Meilleure stratégie
```

### Détails de Chaque Étape

#### Étape 1 : Initialisation
```java
public class GeneticAlgorithm {
    private List<NeuralNetwork> population;
    private static final int POPULATION_SIZE = 100;
    
    public void initialize() {
        population = new ArrayList<>();
        for (int i = 0; i < POPULATION_SIZE; i++) {
            // Créer réseau avec poids aléatoires [-1, 1]
            NeuralNetwork nn = new NeuralNetwork();
            nn.randomizeWeights(-1.0, 1.0);
            population.add(nn);
        }
    }
}
```

#### Étape 2 : Évaluation (Fitness)
```java
private double evaluateFitness(NeuralNetwork network, int numberOfGames) {
    double totalScore = 0.0;
    
    for (int game = 0; game < numberOfGames; game++) {
        Game gameInstance = new Game();
        Player botPlayer = new Player(
            new NeuralNetworkStrategy(network),
            "Bot"
        );
        gameInstance.addPlayer(botPlayer);
        gameInstance.addPlayer(createRandomBot());
        gameInstance.addPlayer(createRandomBot());
        
        gameInstance.play();  // Simuler la partie
        
        // Calculer le score (fitness)
        double score = calculateFitness(botPlayer, gameInstance);
        totalScore += score;
    }
    
    return totalScore / numberOfGames;  // Moyenne
}

private double calculateFitness(Player player, Game game) {
    double fitness = 0.0;
    
    fitness += player.getKills() * 100.0;      // Kills : +100 chacun
    fitness += player.getHealth() * 10.0;      // Santé : +10 par point
    fitness += player.getTreasuresCollected() * 5.0;  // Powerups : +5 chacun
    fitness -= 50.0 * player.getDeathCount();  // Morts : -50 chacune
    
    if (game.isWinner(player)) {
        fitness += 500.0;  // Bonus victoire : +500
    }
    
    return Math.max(0, fitness);  // Min 0
}
```

#### Étape 3 : Sélection
```java
// Sélection par tournoi (Tournament Selection)
private List<NeuralNetwork> selectParents(List<NeuralNetwork> population) {
    List<NeuralNetwork> parents = new ArrayList<>();
    
    // Garder les meilleurs 20% (élitisme)
    Collections.sort(population, Comparator.comparingDouble(n -> -n.fitness));
    int eliteSize = (int) (POPULATION_SIZE * 0.2);
    
    for (int i = 0; i < eliteSize; i++) {
        parents.add(population.get(i));
    }
    
    return parents;
}
```

#### Étape 4 : Reproduction

##### Crossover (Croisement)
```java
private NeuralNetwork crossover(NeuralNetwork parent1, NeuralNetwork parent2) {
    NeuralNetwork child = new NeuralNetwork();
    
    // Pour chaque neurone : prendre aléatoirement du parent 1 ou 2
    for (int i = 0; i < child.hiddenNeurons.size(); i++) {
        if (random.nextDouble() < 0.5) {
            // Copier du parent 1
            child.hiddenNeurons.get(i).copyFrom(parent1.hiddenNeurons.get(i));
        } else {
            // Copier du parent 2
            child.hiddenNeurons.get(i).copyFrom(parent2.hiddenNeurons.get(i));
        }
    }
    
    // Même logique pour les neurones de sortie
    for (int i = 0; i < child.outputNeurons.size(); i++) {
        if (random.nextDouble() < 0.5) {
            child.outputNeurons.get(i).copyFrom(parent1.outputNeurons.get(i));
        } else {
            child.outputNeurons.get(i).copyFrom(parent2.outputNeurons.get(i));
        }
    }
    
    return child;
}
```

##### Mutation (Perturbation)
```java
private void mutate(NeuralNetwork network, double mutationRate) {
    // Mutater les neurones cachés
    for (Neuron neuron : network.hiddenNeurons) {
        for (int i = 0; i < neuron.weights.length; i++) {
            if (random.nextDouble() < mutationRate) {
                // Perturbation gaussienne
                double delta = random.nextGaussian() * mutationScale;
                neuron.weights[i] += delta;
                
                // Clipper pour rester dans [-5, 5]
                neuron.weights[i] = Math.max(-5.0, 
                    Math.min(5.0, neuron.weights[i]));
            }
        }
        
        // Mutater le biais
        if (random.nextDouble() < mutationRate) {
            neuron.bias += random.nextGaussian() * mutationScale;
        }
    }
    
    // Même logique pour les neurones de sortie
    for (Neuron neuron : network.outputNeurons) {
        // ... même code ...
    }
}
```

### Cycle Complet
```java
public void evolve(int generations) {
    for (int gen = 0; gen < generations; gen++) {
        // Évaluer chaque réseau
        for (NeuralNetwork network : population) {
            network.fitness = evaluateFitness(network, 3);  // 3 parties par réseau
        }
        
        // Sélectionner les meilleurs
        List<NeuralNetwork> parents = selectParents(population);
        
        // Reproduire pour remplir la population
        List<NeuralNetwork> newPopulation = new ArrayList<>(parents);
        while (newPopulation.size() < POPULATION_SIZE) {
            // Choisir 2 parents aléatoirement
            NeuralNetwork p1 = parents.get(random.nextInt(parents.size()));
            NeuralNetwork p2 = parents.get(random.nextInt(parents.size()));
            
            // Croisement
            NeuralNetwork child = crossover(p1, p2);
            
            // Mutation
            mutate(child, MUTATION_RATE);
            
            newPopulation.add(child);
        }
        
        population = newPopulation;
        
        // Afficher progression
        double bestFitness = population.stream()
            .mapToDouble(n -> n.fitness)
            .max()
            .orElse(0.0);
        System.out.printf("Génération %d : Fitness = %.2f%n", gen, bestFitness);
    }
}
```

---

## Hyperparamètres Clés

### Configuration Standard

| Paramètre | Valeur | Description |
|-----------|--------|-------------|
| **Population Size** | 100 | Nombre de réseaux par génération |
| **Elite Size** | 20% | Pourcentage gardé sans modification |
| **Mutation Rate** | 0.1 | Probabilité de mutation par poids |
| **Mutation Scale** | 0.2 | Magnitude des perturbations gaussiennes |
| **Hidden Neurons** | 20 | Neurones dans la couche cachée |
| **Generations** | 100+ | Nombre de générations |
| **Games per Evaluation** | 3 | Parties jouées pour évaluer un réseau |

### Ajustements Recommandés

**Pour convergence rapide :**
```java
MUTATION_RATE = 0.2    // Plus de mutation
ELITE_SIZE = 0.3       // Garder plus d'élites
POPULATION_SIZE = 50   // Population plus petite
```

**Pour meilleure qualité :**
```java
MUTATION_RATE = 0.05   // Moins de mutation
ELITE_SIZE = 0.1       // Garder moins d'élites
POPULATION_SIZE = 200  // Population plus grande
GENERATIONS = 500      // Plus long d'entraînement
```

---

## Convergence et Performance

### Courbe de Convergence Typique

```
Fitness
  ↑
  │     ╱╲
  │    ╱  ╲╱╲
  │   ╱      ╲╱╲╱─────  ← Convergence
  │  ╱
  │ ╱
  └────────────────────→ Générations
    0  20  40  60  100
```

### Indicateurs de Convergence

- **Fitness moyenne** : Augmente rapidement au début, puis se stabilise
- **Meilleure fitness** : Continue d'augmenter légèrement
- **Écart-type** : Diminue (population devient homogène)

### Critères d'Arrêt

```java
boolean shouldStop = 
    (generation >= maxGenerations) ||                    // Max générations atteint
    (bestFitnessPlateau >= 10) ||                       // Plateau 10 générations
    (averageFitnessImprovement < 0.001);               // Amélioration < 0.1%
```

---

## NeuralNetworkStrategy

La classe `NeuralNetworkStrategy` utilise le réseau entraîné pendant le jeu :

```java
public class NeuralNetworkStrategy implements Strategy {
    private NeuralNetwork network;
    
    @Override
    public void execute(Player player, Game game) {
        // Récupérer l'état du jeu
        double[] inputs = extractSensors(player, game);
        
        // Prédire l'action via le réseau
        double[] outputs = network.predict(inputs);
        
        // Décoder et exécuter
        int bestAction = selectBestAction(outputs);
        executeAction(player, bestAction);
    }
    
    private int selectBestAction(double[] outputs) {
        int bestAction = 0;
        double bestValue = outputs[0];
        for (int i = 1; i < outputs.length; i++) {
            if (outputs[i] > bestValue) {
                bestValue = outputs[i];
                bestAction = i;
            }
        }
        return bestAction;
    }
}
```

---

## NeuralNetworkExamples

Inclut des démonstrations d'entraînement :

```java
public class NeuralNetworkExamples {
    public static void main(String[] args) {
        // Créer un algorithme génétique
        GeneticAlgorithm ga = new GeneticAlgorithm();
        
        // Entraîner pendant 100 générations
        System.out.println("Début d'entraînement...");
        ga.evolve(100);
        
        // Récupérer le meilleur réseau
        NeuralNetwork bestNetwork = ga.getBestNetwork();
        
        // Le sauvegarder pour utilisation future
        bestNetwork.save("best_network.json");
        
        // L'utiliser dans une stratégie
        Strategy strategy = new NeuralNetworkStrategy(bestNetwork);
        System.out.println("Réseau prêt à l'emploi !");
    }
}
```

---

## Avantages et Inconvénients

### Avantages ✅
- Peut trouver des stratégies complexes et non-triviales
- Adaptatif à différentes cartes et configurations
- Pas besoin de coder manuellement les décisions
- Peut détecter des patterns cachés dans le jeu

### Inconvénients ❌
- Très gourmand en temps de calcul (100+ parties par génération)
- Converge lentement (100+ générations)
- Résultat non-déterministe (varie à chaque entraînement)
- Difficile à comprendre ou déboguer (boîte noire)
- Nécessite beaucoup de RAM pour la population

---

## Comparaison avec d'autres Approches

| Aspect | Génétique | Q-Learning | Stratégies |
|--------|-----------|-----------|-----------|
| Complexité | Très Haute | Moyenne | Basse |
| Temps Apprentissage | Très Lent (100+ générations) | Modéré (1000+ ticks) | N/A (Statique) |
| Performance | Excellente | Bonne | Moyenne |
| Compréhensibilité | Faible (boîte noire) | Moyenne | Très Haute |
| Déterminisme | Non | Oui | Oui |
| Adaptabilité | Très Haute | Haute | Basse |

---

## 📚 Voir Aussi

- **QLEARNING_BELLMAN.md** : Alternative d'apprentissage en temps réel
- **STRATEGIES_GUIDE.md** : Approche déterministe simple
- **INDEX.md** : Navigation complète

**Dernière mise à jour** : Mars 2026
