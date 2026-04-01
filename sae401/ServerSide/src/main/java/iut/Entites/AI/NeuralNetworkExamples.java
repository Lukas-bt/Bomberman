package iut.Entites.AI;

import iut.Entites.BotDifficulty;
/**
 * Classe d'exemples et de tests pour le réseau de neurones
 * À adapter selon vos besoins
 */
public class NeuralNetworkExamples {

    /**
     * Exemple 1 : Créer et tester un cerveau simple
     */
    public static void example1_SimpleTest() {
        System.out.println("=== EXEMPLE 1 : Test simple d'un cerveau ===\n");

        // Créer un cerveau
        NeuralNetwork brain = new NeuralNetwork();
        brain.initializeRandomWeights();

        // Simuler des capteurs
        double bombDist = 0.3;       // Bombe proche
        double playerDist = 0.8;     // Joueur loin
        double wallDensity = 0.5;    // Murs modérés
        double powerupDensity = 0.2; // Peu de powerups
        double health = 0.7;         // Santé bonne
        double bombStock = 0.9;      // Beaucoup de bombes

        // Calculer neurones
        double survival = brain.neuronSurvival(bombDist, playerDist);
        double combat = brain.neuronCombat(playerDist, bombStock, bombDist);
        double destruction = brain.neuronDestruction(wallDensity, bombDist, bombStock);
        double bonus = brain.neuronBonus(powerupDensity, health);
        double exploration = brain.neuronExploration(bombDist, playerDist);

        System.out.println("Capteurs:");
        System.out.printf("  Bomb: %.2f, Player: %.2f, Walls: %.2f, Powerup: %.2f, Health: %.2f, BombStock: %.2f%n",
            bombDist, playerDist, wallDensity, powerupDensity, health, bombStock);

        System.out.println("\nNeurones activés:");
        System.out.printf("  Survival: %.2f, Combat: %.2f, Destruction: %.2f, Bonus: %.2f, Exploration: %.2f%n",
            survival, combat, destruction, bonus, exploration);

        // Calculer sorties
        double north = brain.outputMoveNorth(survival, combat, destruction, bonus, exploration);
        double south = brain.outputMoveSouth(survival, combat, destruction, bonus, exploration);
        double east = brain.outputMoveEast(survival, combat, destruction, bonus, exploration);
        double west = brain.outputMoveWest(survival, combat, destruction, bonus, exploration);
        double bombOutput = brain.outputPlaceBomb(combat, destruction);

        System.out.println("\nSorties:");
        System.out.printf("  North: %.2f, South: %.2f, East: %.2f, West: %.2f, Bomb: %.2f%n",
            north, south, east, west, bombOutput);

        String direction = brain.decideBestDirection(north, south, east, west);
        boolean shouldBomb = brain.shouldPlaceBomb(bombOutput, bombStock);

        System.out.println("\nDécision:");
        System.out.printf("  Direction: %s, Bombe: %s%n", direction, shouldBomb);
    }

    /**
     * Exemple 2 : Mutation d'un cerveau
     */
    public static void example2_MutationTest() {
        System.out.println("\n\n=== EXEMPLE 2 : Test de mutation ===\n");

        // Créer cerveau parent
        NeuralNetwork parent = new NeuralNetwork();
        parent.initializeRandomWeights();

        // Cloner et muter
        NeuralNetwork mutant = parent.clone();
        System.out.println("Parent cloné. Avant mutation:");
        double[] parentWeights = parent.getAllWeights();
        System.out.printf("  Premiers poids: %.2f, %.2f, %.2f%n",
            parentWeights[0], parentWeights[1], parentWeights[2]);

        mutant.mutate(0.5, 0.5);  // 50% de poids mutent, avec force 0.5
        System.out.println("\nAprès mutation (50% rate, 0.5 strength):");
        double[] mutantWeights = mutant.getAllWeights();
        System.out.printf("  Premiers poids: %.2f, %.2f, %.2f%n",
            mutantWeights[0], mutantWeights[1], mutantWeights[2]);

        System.out.println("\nChangements:");
        int changes = 0;
        for (int i = 0; i < parentWeights.length; i++) {
            if (Math.abs(parentWeights[i] - mutantWeights[i]) > 0.001) {
                changes++;
            }
        }
        System.out.printf("  %d poids sur %d ont changé (%.1f%%)%n",
            changes, parentWeights.length, 100.0 * changes / parentWeights.length);
    }

    /**
     * Exemple 3 : Crossover entre deux cerveaux
     */
    public static void example3_CrossoverTest() {
        System.out.println("\n\n=== EXEMPLE 3 : Test de crossover ===\n");

        // Créer deux parents
        NeuralNetwork parent1 = new NeuralNetwork();
        parent1.initializeRandomWeights();
        double[] p1Weights = parent1.getAllWeights();

        NeuralNetwork parent2 = new NeuralNetwork();
        parent2.initializeRandomWeights();
        double[] p2Weights = parent2.getAllWeights();

        // Croiser
        NeuralNetwork offspring = parent1.crossover(parent2);
        double[] offWeights = offspring.getAllWeights();

        System.out.println("Parent 1 vs Parent 2 vs Offspring (premiers poids):");
        System.out.printf("  P1: %.2f, P2: %.2f, Off: %.2f%n", p1Weights[0], p2Weights[0], offWeights[0]);
        System.out.printf("  P1: %.2f, P2: %.2f, Off: %.2f%n", p1Weights[1], p2Weights[1], offWeights[1]);
        System.out.printf("  P1: %.2f, P2: %.2f, Off: %.2f%n", p1Weights[2], p2Weights[2], offWeights[2]);

        // Vérifier que chaque poids vient d'un parent
        int fromP1 = 0;
        for (int i = 0; i < offWeights.length; i++) {
            if (Math.abs(offWeights[i] - p1Weights[i]) < 0.0001) fromP1++;
        }
        int fromP2 = offWeights.length - fromP1;

        System.out.printf("\nOffspring: %d poids de P1, %d poids de P2%n", fromP1, fromP2);
    }

    /**
     * Exemple 4 : Évaluation de performance
     */
    public static void example4_EvaluationTest() {
        System.out.println("\n\n=== EXEMPLE 4 : Test d'évaluation ===\n");

        // Cas 1 : Bot excellent
        double score1 = NeuralNetwork.evaluatePerformance(
            1000,  // 1000 ticks de survie
            5,     // 5 kills
            20,    // 20 powerups
            50,    // 50 murs cassés
            3      // Santé = 3
        );
        System.out.println("Bot excellent (1000 ticks, 5 kills, 20 powerups, 50 walls, health=3):");
        System.out.printf("  Score: %.0f%n", score1);

        // Cas 2 : Bot moyen
        double score2 = NeuralNetwork.evaluatePerformance(
            500, 1, 5, 10, 2
        );
        System.out.println("\nBot moyen (500 ticks, 1 kill, 5 powerups, 10 walls, health=2):");
        System.out.printf("  Score: %.0f%n", score2);

        // Cas 3 : Bot mauvais
        double score3 = NeuralNetwork.evaluatePerformance(
            100, 0, 0, 0, 1
        );
        System.out.println("\nBot mauvais (100 ticks, 0 kill, 0 powerup, 0 walls, health=1):");
        System.out.printf("  Score: %.0f%n", score3);

        System.out.printf("\nDifférence excellent vs mauvais: %.0f points%n", score1 - score3);
    }

    /**
     * Exemple 5 : Simulation mini d'une génération
     */
    public static void example5_MiniEvolution() {
        System.out.println("\n\n=== EXEMPLE 5 : Mini-évolution (3 générations) ===\n");

        GeneticAlgorithm ga = new GeneticAlgorithm();
        ga.initializeGeneration1();

        // 3 générations
        for (int gen = 0; gen < 3; gen++) {
            System.out.printf("=== Génération %d ===%n", gen + 1);

            // Simuler des scores aléatoires
            for (int i = 0; i < ga.getPopulationSize(); i++) {
                // Score = nombre aléatoire de 1000 à 100000
                double score = 1000 + Math.random() * 99000;
                ga.recordPerformance(i, score);
            }

            // Afficher stats
            ga.evolveNextGeneration();
        }

        System.out.println("\nMeilleur cerveau trouvé !");
        NeuralNetwork best = ga.getBestBrain();
        if (best != null) {
            double[] weights = best.getAllWeights();
            System.out.printf("Premiers poids du meilleur: %.2f, %.2f, %.2f%n",
                weights[0], weights[1], weights[2]);
        }
    }

    /**
     * Exemple 6 : Difficulté et configuration
     */
    public static void example6_DifficultyTest() {
        System.out.println("\n\n=== EXEMPLE 6 : Test des difficulté ===\n");

        NeuralNetwork easyBrain = new NeuralNetwork();
        easyBrain.initializeRandomWeights();
        easyBrain.setDifficulty(BotDifficulty.EASY);

        NeuralNetwork mediumBrain = new NeuralNetwork();
        mediumBrain.initializeRandomWeights();
        mediumBrain.setDifficulty(BotDifficulty.MEDIUM);

        NeuralNetwork hardBrain = new NeuralNetwork();
        hardBrain.initializeRandomWeights();
        hardBrain.setDifficulty(BotDifficulty.HARD);

        // Comparer les poids après configuration
        double[] easyWeights = easyBrain.getAllWeights();
        double[] mediumWeights = mediumBrain.getAllWeights();
        double[] hardWeights = hardBrain.getAllWeights();

        System.out.println("Comparaison de poids typiques après setDifficulty:");
        System.out.printf("  Easy   - Premiers: %.2f, Derniers: %.2f%n",
            easyWeights[0], easyWeights[easyWeights.length - 1]);
        System.out.printf("  Medium - Premiers: %.2f, Derniers: %.2f%n",
            mediumWeights[0], mediumWeights[mediumWeights.length - 1]);
        System.out.printf("  Hard   - Premiers: %.2f, Derniers: %.2f%n",
            hardWeights[0], hardWeights[hardWeights.length - 1]);
    }

    /**
     * Main pour tester tous les exemples
     */
    public static void main(String[] args) {
        example1_SimpleTest();
        example2_MutationTest();
        example3_CrossoverTest();
        example4_EvaluationTest();
        example5_MiniEvolution();
        example6_DifficultyTest();

        System.out.println("\n\n✅ Tous les exemples terminés !");
    }
}
