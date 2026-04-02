package iut.Entites.AI;

import iut.Entites.Player;
import iut.Game;
import iut.Entites.Strategy;

/**
 * Stratégie basée sur le réseau de neurones évolutif
 * Utilise un NeuralNetwork pour prendre les décisions
 */
public class NeuralNetworkStrategy implements Strategy {
    private NeuralNetwork network;
    private int ticksSinceCreation = 0;

    /**
     * Constructeur
     * @param brain Le réseau de neurones à utiliser
     * @param name Nom de cette stratégie (pour debug)
     */
    public NeuralNetworkStrategy(NeuralNetwork brain, String name) {
        this.brain = brain;
        this.name = name;
    }

    /**
     * Constructeur simple
     */
    public NeuralNetworkStrategy(NeuralNetwork brain) {
        this(brain, "NeuralNetwork");
    }

    @Override
    public int getTicksSinceCreation() {
        return ticksSinceCreation;
    }

    @Override
    public void incrementTicks() {
        ticksSinceCreation++;
    }

    @Override
    public void execute(Player player, GameEngine gameEngine) {
        // ============================================================
        // COUCHE 1 : CAPTEURS
        // ============================================================
        
        double bombDist = brain.sensorBombDistance(player, game);
        double playerDist = brain.sensorPlayerDistance(player, game);
        double wallDensity = brain.sensorWallDensity(player, game);
        double powerupDensity = brain.sensorPowerupDensity(player, game);
        double health = brain.sensorHealthStatus(player);
        double bombStock = brain.sensorBombStock(player);

        // ============================================================
        // COUCHE 2 : NEURONES CACHÉS
        // ============================================================
        
        double survivalActivation = brain.neuronSurvival(bombDist, playerDist);
        double combatActivation = brain.neuronCombat(playerDist, bombStock, bombDist);
        double destructActivation = brain.neuronDestruction(wallDensity, bombDist, bombStock);
        double bonusActivation = brain.neuronBonus(powerupDensity, health);
        double explorationActivation = brain.neuronExploration(bombDist, playerDist);

        // ============================================================
        // COUCHE 3 : SORTIES (ACTIONS)
        // ============================================================
        
        double northOutput = brain.outputMoveNorth(survivalActivation, combatActivation, 
                                                   destructActivation, bonusActivation, 
                                                   explorationActivation);
        
        double southOutput = brain.outputMoveSouth(survivalActivation, combatActivation, 
                                                   destructActivation, bonusActivation, 
                                                   explorationActivation);
        
        double eastOutput = brain.outputMoveEast(survivalActivation, combatActivation, 
                                                 destructActivation, bonusActivation, 
                                                 explorationActivation);
        
        double westOutput = brain.outputMoveWest(survivalActivation, combatActivation, 
                                                 destructActivation, bonusActivation, 
                                                 explorationActivation);

        // ============================================================
        // DÉCISION MOUVEMENT
        // ============================================================
        
        String bestDirection = brain.decideBestDirection(northOutput, southOutput, eastOutput, westOutput);
        if (bestDirection != null) {
            player.deplacer(bestDirection);
        }

        // ============================================================
        // DÉCISION BOMBE
        // ============================================================
        
        double bombOutput = brain.outputPlaceBomb(combatActivation, destructActivation);
        if (brain.shouldPlaceBomb(bombOutput, bombStock)) {
            player.setWantsToPutBomb(true);
        }
    }

    /**
     * Obtient le cerveau utilisé par cette stratégie
     */
    public NeuralNetwork getBrain() {
        return brain;
    }

    /**
     * Change le cerveau (utile pour l'évolution génétique)
     */
    public void setBrain(NeuralNetwork newBrain) {
        this.brain = newBrain;
    }

    /**
     * Retourne le nom de la stratégie
     */
    @Override
    public String toString() {
        return name;
    }

    /**
     * Debug : Affiche l'état d'activation des neurones
     */
    public void debugPrintActivations(Player player, Game game) {
        double bombDist = brain.sensorBombDistance(player, game);
        double playerDist = brain.sensorPlayerDistance(player, game);
        double wallDensity = brain.sensorWallDensity(player, game);
        double powerupDensity = brain.sensorPowerupDensity(player, game);
        double health = brain.sensorHealthStatus(player);
        double bombStock = brain.sensorBombStock(player);

        System.out.println("\n=== CAPTEURS ===");
        System.out.printf("Bomb: %.2f, Player: %.2f, Walls: %.2f, Powerup: %.2f, Health: %.2f, Bombs: %.2f%n",
            bombDist, playerDist, wallDensity, powerupDensity, health, bombStock);

        double survival = brain.neuronSurvival(bombDist, playerDist);
        double combat = brain.neuronCombat(playerDist, bombStock, bombDist);
        double destruction = brain.neuronDestruction(wallDensity, bombDist, bombStock);
        double bonus = brain.neuronBonus(powerupDensity, health);
        double exploration = brain.neuronExploration(bombDist, playerDist);

        System.out.println("\n=== NEURONES ===");
        System.out.printf("Survival: %.2f, Combat: %.2f, Destruction: %.2f, Bonus: %.2f, Exploration: %.2f%n",
            survival, combat, destruction, bonus, exploration);

        double north = brain.outputMoveNorth(survival, combat, destruction, bonus, exploration);
        double south = brain.outputMoveSouth(survival, combat, destruction, bonus, exploration);
        double east = brain.outputMoveEast(survival, combat, destruction, bonus, exploration);
        double west = brain.outputMoveWest(survival, combat, destruction, bonus, exploration);
        double bomb = brain.outputPlaceBomb(combat, destruction);

        System.out.println("\n=== SORTIES ===");
        System.out.printf("North: %.2f, South: %.2f, East: %.2f, West: %.2f, Bomb: %.2f%n",
            north, south, east, west, bomb);
    }
}
