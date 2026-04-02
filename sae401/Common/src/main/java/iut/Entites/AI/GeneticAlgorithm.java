package iut.Entites.AI;

import java.util.*;

/**
 * Algorithme génétique pour l'évolution des réseaux de neurones
 * 
 * Utilisation typique :
 * 1. Créer 100 cerveaux aléatoires
 * 2. Les faire jouer et évaluer leur performance
 * 3. Sélectionner les meilleurs (top 20%)
 * 4. Générer nouvelle génération via mutation et crossover
 * 5. Répéter 100-1000 fois
 */
public class GeneticAlgorithm {

    private static final int POPULATION_SIZE = 100;
    private static final int ELITE_SIZE = 20;  // Top 20% survivent
    private static final double MUTATION_RATE = 0.2;  // 20% de poids mutent
    private static final double MUTATION_STRENGTH = 0.3;  // Intensité de mutation
    
    private List<BrainGenotype> population;
    private int generation = 0;

    public GeneticAlgorithm() {
        population = new ArrayList<>();
    }

    /**
     * Initialise la première génération avec des cerveaux aléatoires
     */
    public void initializeGeneration1() {
        population.clear();
        generation = 0;

        for (int i = 0; i < POPULATION_SIZE; i++) {
            NeuralNetwork brain = new NeuralNetwork();
            brain.initializeRandomWeights();
            population.add(new BrainGenotype(brain, 0.0));
        }

        System.out.println("[GA] Génération 1 initialisée : " + POPULATION_SIZE + " cerveaux aléatoires");
    }

    /**
     * Enregistre la performance d'un cerveau après une partie
     * @param brainIndex Index du cerveau dans la population
     * @param performance Score de performance (résultat de NeuralNetwork.evaluatePerformance)
     */
    public void recordPerformance(int brainIndex, double performance) {
        if (brainIndex >= 0 && brainIndex < population.size()) {
            population.get(brainIndex).fitness = performance;
        }
    }

    /**
     * Génère la génération suivante basée sur les performances
     * Les meilleurs cerveaux survivent et génèrent des mutants/crossovers
     */
    public void evolveNextGeneration() {
        generation++;

        // Trier par performance (meilleur en premier)
        population.sort((a, b) -> Double.compare(b.fitness, a.fitness));

        // Afficher les stats
        System.out.println("\n[GA] Génération " + generation);
        System.out.println("  Meilleur score : " + population.get(0).fitness);
        System.out.println("  Score moyen : " + population.stream()
            .mapToDouble(b -> b.fitness)
            .average()
            .orElse(0.0));
        System.out.println("  Pire score : " + population.get(POPULATION_SIZE - 1).fitness);

        // Garder les élites
        List<BrainGenotype> newPopulation = new ArrayList<>();
        for (int i = 0; i < ELITE_SIZE; i++) {
            newPopulation.add(new BrainGenotype(
                population.get(i).brain.clone(),
                population.get(i).fitness
            ));
        }

        // Générer le reste de la population par mutation et crossover
        while (newPopulation.size() < POPULATION_SIZE) {
            int method = new Random().nextInt(2);

            if (method == 0) {
                // Mutation d'un élite
                int eliteIndex = new Random().nextInt(ELITE_SIZE);
                NeuralNetwork mutant = population.get(eliteIndex).brain.clone();
                mutant.mutate(MUTATION_RATE, MUTATION_STRENGTH);
                newPopulation.add(new BrainGenotype(mutant, 0.0));
            } else {
                // Crossover de deux élites
                int parent1 = new Random().nextInt(ELITE_SIZE);
                int parent2 = new Random().nextInt(ELITE_SIZE);
                NeuralNetwork offspring = population.get(parent1).brain
                    .crossover(population.get(parent2).brain);
                offspring.mutate(MUTATION_RATE, MUTATION_STRENGTH);
                newPopulation.add(new BrainGenotype(offspring, 0.0));
            }
        }

        population = newPopulation;
    }

    /**
     * Obtient le meilleur cerveau de la génération actuelle
     */
    public NeuralNetwork getBestBrain() {
        return population.stream()
            .max(Comparator.comparingDouble(b -> b.fitness))
            .map(b -> b.brain)
            .orElse(null);
    }

    /**
     * Obtient un cerveau de la population par index
     */
    public NeuralNetwork getBrain(int index) {
        if (index >= 0 && index < population.size()) {
            return population.get(index).brain;
        }
        return null;
    }

    /**
     * Obtient la taille actuelle de la population
     */
    public int getPopulationSize() {
        return population.size();
    }

    /**
     * Obtient la génération courante
     */
    public int getGeneration() {
        return generation;
    }

    /**
     * Classe interne pour stocker un cerveau avec sa fitness
     */
    private static class BrainGenotype {
        NeuralNetwork brain;
        double fitness;

        BrainGenotype(NeuralNetwork brain, double fitness) {
            this.brain = brain;
            this.fitness = fitness;
        }
    }

    /**
     * Exemple d'utilisation complet (pseudo-code)
     * 
     * GeneticAlgorithm ga = new GeneticAlgorithm();
     * ga.initializeGeneration1();
     * 
     * for (int gen = 0; gen < 1000; gen++) {
     *     // Pour chaque cerveau dans la population
     *     for (int i = 0; i < ga.getPopulationSize(); i++) {
     *         NeuralNetwork brain = ga.getBrain(i);
     *         
     *         // Créer un joueur avec ce cerveau
     *         Player player = new NeuralNetworkPlayer(brain);
     *         
     *         // Le faire jouer dans une partie
     *         Game game = new Game();
     *         game.addPlayer(player);
     *         game.addPlayer(new AIPlayer()); // Adversaires
     *         game.play();
     *         
     *         // Évaluer ses performances
     *         int survivalTime = player.getTicksSurvived();
     *         int kills = player.getKills();
     *         int powerups = player.getPowerupsCollected();
     *         int walls = player.getWallsDestroyed();
     *         int health = player.getHealth();
     *         
     *         double score = NeuralNetwork.evaluatePerformance(
     *             survivalTime, kills, powerups, walls, health
     *         );
     *         
     *         ga.recordPerformance(i, score);
     *     }
     *     
     *     // Générer la prochaine génération
     *     ga.evolveNextGeneration();
     * }
     * 
     * // Récupérer le meilleur cerveau
     * NeuralNetwork bestBrain = ga.getBestBrain();
     */
}
