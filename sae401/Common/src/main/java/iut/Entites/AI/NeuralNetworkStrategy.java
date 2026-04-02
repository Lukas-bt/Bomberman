package iut.Entites.AI;

import iut.Cell;
import iut.Content;
import iut.Map;
import iut.Entites.Player;
import iut.Entites.Strategy;
import iut.Entites.Bomb;
import java.util.List;

/**
 * Stratégie basée sur un réseau de neurones multicouche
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
    public void execute(Player player, List<Bomb> bombs, List<Player> players) {
        // Collecter les entrées
        double[] inputs = collectInputs(player, bombs, players);

        // Obtenir la décision du réseau
        double survivalActivation = brain.neuronSurvival(inputs[0], inputs[1]);
        double combatActivation = brain.neuronCombat(inputs[1], inputs[6], inputs[0]);
        double destructActivation = brain.neuronDestruction(inputs[2], inputs[0], inputs[6]);
        double bonusActivation = brain.neuronBonus(inputs[3], inputs[7]);
        double explorationActivation = brain.neuronExploration(inputs[0], inputs[1]);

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
        if (brain.shouldPlaceBomb(bombOutput, inputs[6])) {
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

    /**
     * Collecte les 14 entrées requises pour le réseau :
     * 0-3  : Distance du mur le plus proche (H, B, G, D) (0: bloqué, 1: adj, 2: 2 cases, 3: >= 3)
     * 4-7  : Distance de la bombe la plus proche (H, B, G, D) (0: danger, etc.)
     * 8-11 : Distance de l'adversaire le plus proche (H, B, G, D)
     * 12   : Peut poser bombe (1.0 = oui, 0.0 = non)
     * 13   : PV restants (normalisés 0.0 -> 1.0)
     */
    private double[] collectInputs(Player player, List<Bomb> bombs, List<Player> players) {
        double[] inputs = new double[14];
        int px = player.getPosX() / Cell.length;
        int py = player.getPosY() / Cell.width;

        // 1. Murs (0-3)
        inputs[0] = normalizeDistance(getWallDistance(player, py, py-10, px, py, true)); // H
        inputs[1] = normalizeDistance(getWallDistance(player, py+1, py+10, px, py, true)); // B
        inputs[2] = normalizeDistance(getWallDistance(player, py-1, py-10, px, py, false)); // G
        inputs[3] = normalizeDistance(getWallDistance(player, py+1, py+10, px, py, false)); // D

        // 2. Bombes (4-7)
        // Simplification : on cherche la bombe la plus proche
        Bomb nearestBomb = null;
        double minDistance = Double.MAX_VALUE;
        for (Bomb b : bombs) {
            double dist = Math.abs(b.getPosX() - player.getPosX()) + Math.abs(b.getPosY() - player.getPosY());
            if (dist < minDistance) {
                minDistance = dist;
                nearestBomb = b;
            }
        }
        if (nearestBomb != null) {
            int bx = nearestBomb.getPosX() / Cell.length;
            int by = nearestBomb.getPosY() / Cell.width;
            inputs[4] = normalizeDistance(getWallDistance(player, py, by, px, bx, true)); // H
            inputs[5] = normalizeDistance(getWallDistance(player, py+1, by, px, bx, true)); // B
            inputs[6] = normalizeDistance(getWallDistance(player, py-1, by, px, bx, false)); // G
            inputs[7] = normalizeDistance(getWallDistance(player, py+1, by, px, bx, false)); // D
        } else {
            inputs[4] = inputs[5] = inputs[6] = inputs[7] = 3.0; // Pas de bombe en vue
        }

        // 3. Adversaires (8-11)
        Player nearestOpponent = null;
        minDistance = Double.MAX_VALUE;
        for (Player p : players) {
            if (p == player) continue;
            double dist = Math.abs(p.getPosX() - player.getPosX()) + Math.abs(p.getPosY() - player.getPosY());
            if (dist < minDistance) {
                minDistance = dist;
                nearestOpponent = p;
            }
        }
        if (nearestOpponent != null) {
            int ox = nearestOpponent.getPosX() / Cell.length;
            int oy = nearestOpponent.getPosY() / Cell.width;
            inputs[8] = normalizeDistance(getWallDistance(player, py, oy, px, ox, true)); // H
            inputs[9] = normalizeDistance(getWallDistance(player, py+1, oy, px, ox, true)); // B
            inputs[10] = normalizeDistance(getWallDistance(player, py-1, oy, px, ox, false)); // G
            inputs[11] = normalizeDistance(getWallDistance(player, py+1, oy, px, ox, false)); // D
        } else {
            inputs[8] = inputs[9] = inputs[10] = inputs[11] = 3.0; // Pas d'adversaire en vue
        }

        // 4. Possibilité de poser une bombe (12)
        inputs[12] = (player.getNbBombes() > 0) ? 1.0 : 0.0;

        // 5. PV restants (13)
        inputs[13] = player.getPv() / 100.0;

        return inputs;
    }

    private double normalizeDistance(double distance) {
        // Normalisation de la distance pour qu'elle soit entre 0 et 1
        // 0: bloqué, 1: adj, 2: 2 cases, 3: >= 3
        return Math.min(distance, 3.0);
    }

    private double getWallDistance(Player player, int y, int yOffset, int x, int xOffset, boolean isHorizontal) {
        // ... logique pour calculer la distance jusqu'au mur ...
    }
}
