package iut.Entites.AI;

import iut.BotDifficulty;
import iut.Cell;
import iut.Content;
import iut.Game;
import iut.Entites.Player;
import iut.Entites.PlayerState;
import iut.Map;

import java.util.Random;

/**
 * Réseau de neurones pour un bot IA intelligent avec apprentissage génétique
 * Architecture : 6 capteurs → 5 neurones cachés → 5 sorties
 *
 * CAPTEURS (6):
 *   - sensorBombDistance: Distance à la bombe la plus proche
 *   - sensorPlayerDistance: Distance au joueur le plus proche
 *   - sensorWallDensity: Densité de murs cassables
 *   - sensorPowerupDensity: Densité de powerups
 *   - sensorHealthStatus: Santé du joueur
 *   - sensorBombStock: Stock de bombes disponibles (à voir car il s'agit d'un timer de recharge)
 *
 * NEURONES CACHÉS (5):
 *   - neuronSurvival: Fuite (danger détecté)
 *   - neuronCombat: Combattre (ennemi détecté)
 *   - neuronDestruction: Casser murs (exploration)
 *   - neuronBonus: Chercher powerups
 *   - neuronExploration: Explorer
 *
 * SORTIES (5):
 *   - outputMoveNorth: Aller au nord
 *   - outputMoveSouth: Aller au sud
 *   - outputMoveEast: Aller à l'est
 *   - outputMoveWest: Aller à l'ouest
 *   - outputPlaceBomb: Poser une bombe
 *
 * ÉVOLUTION GÉNÉTIQUE:
 *   - Mutation: Chaque poids peut être légèrement modifié
 *   - Crossover: Deux réseaux peuvent fusionner pour créer un nouveau
 *   - Évaluation: Score basé sur survie, kills, powerups collectés
 */
public class NeuralNetwork {

    // Générateur de nombres aléatoires (seeded pour reproductibilité)
    private static Random random = new Random();

    // ============================================================
    // POIDS DE CONNEXION : Neurone → Sortie
    // ============================================================

    // Connexions au nord
    private double connectionSurvivalToNorth = 0.3;
    private double connectionCombatToNorth = 0.5;
    private double connectionDestructToNorth = 0.2;
    private double connectionBonusToNorth = 0.4;
    private double connectionExploreToNorth = 0.3;

    // Connexions au sud
    private double connectionSurvivalToSouth = 0.3;
    private double connectionCombatToSouth = 0.5;
    private double connectionDestructToSouth = 0.2;
    private double connectionBonusToSouth = 0.4;
    private double connectionExploreToSouth = 0.3;

    // Connexions à l'est
    private double connectionSurvivalToEast = 0.3;
    private double connectionCombatToEast = 0.5;
    private double connectionDestructToEast = 0.2;
    private double connectionBonusToEast = 0.4;
    private double connectionExploreToEast = 0.3;

    // Connexions à l'ouest
    private double connectionSurvivalToWest = 0.3;
    private double connectionCombatToWest = 0.5;
    private double connectionDestructToWest = 0.2;
    private double connectionBonusToWest = 0.4;
    private double connectionExploreToWest = 0.3;

    // Connexions à la bombe
    private double connectionCombatToBomb = 0.8;
    private double connectionDestructToBomb = 0.6;

    // ============================================================
    // POIDS DES NEURONES (capteurs → neurones cachés)
    // ============================================================

    // Neurone SURVIE
    private double weightSurvivalBomb = 0.7;
    private double weightSurvivalPlayer = 0.5;

    // Neurone COMBAT
    private double weightCombatPlayer = 0.9;
    private double weightCombatBombStock = 0.5;
    private double weightCombatBombDist = 0.3;

    // Neurone DESTRUCTION
    private double weightDestructWall = 0.7;
    private double weightDestructBombDist = 0.4;
    private double weightDestructBombStock = 0.6;

    // Neurone BONUS
    private double weightBonusPowerup = 0.8;
    private double weightBonusHealth = 0.6;

    // Neurone EXPLORATION
    private double weightExploreBombDist = 0.5;
    private double weightExplorePlayerDist = 0.4;

    // ============================================================
    // CONFIGURATION PAR DIFFICULTÉ
    // ============================================================

    /**
     * Configure les poids du réseau selon la difficulté
     * EASY: Plus prudent, moins agressif
     * MEDIUM: Équilibré
     * HARD: Plus agressif, plus offensif
     */
    public void setDifficulty(BotDifficulty difficulty) {
        switch (difficulty) {
            case EASY:
                // Mode prudent
                weightSurvivalBomb = 0.9;        // Plus sensible aux bombes
                weightSurvivalPlayer = 0.6;      // Plus sensible aux joueurs
                weightCombatPlayer = 0.5;        // Moins agressif
                weightCombatBombStock = 0.3;     // Préfère éviter le combat
                weightDestructWall = 0.4;        // Peu de destruction
                weightBonusPowerup = 0.9;        // Priorité aux powerups
                weightBonusHealth = 0.8;
                connectionCombatToNorth = 0.3;   // Moins de suivi d'ennemi
                connectionCombatToSouth = 0.3;
                connectionCombatToEast = 0.3;
                connectionCombatToWest = 0.3;
                connectionCombatToBomb = 0.4;    // Moins de bombes
                break;

            case MEDIUM:
                // Réinitialise les valeurs par défaut
                weightSurvivalBomb = 0.7;
                weightSurvivalPlayer = 0.5;
                weightCombatPlayer = 0.9;
                weightCombatBombStock = 0.5;
                weightDestructWall = 0.7;
                weightBonusPowerup = 0.8;
                weightBonusHealth = 0.6;
                connectionCombatToNorth = 0.5;
                connectionCombatToSouth = 0.5;
                connectionCombatToEast = 0.5;
                connectionCombatToWest = 0.5;
                connectionCombatToBomb = 0.8;
                break;

            case HARD:
                // Mode offensif
                weightSurvivalBomb = 0.5;        // Moins sensible aux bombes
                weightSurvivalPlayer = 0.3;      // Moins sensible aux joueurs
                weightCombatPlayer = 1.0;        // Très agressif
                weightCombatBombStock = 0.8;     // Préfère le combat
                weightDestructWall = 0.9;        // Destruction maximale
                weightBonusPowerup = 0.5;        // Ignore les powerups
                weightBonusHealth = 0.3;
                connectionCombatToNorth = 0.7;   // Suivi agressif d'ennemi
                connectionCombatToSouth = 0.7;
                connectionCombatToEast = 0.7;
                connectionCombatToWest = 0.7;
                connectionCombatToBomb = 1.0;    // Beaucoup de bombes
                break;
        }
    }

    // ============================================================
    // COUCHE D'ENTRÉE : CAPTEURS (6 inputs normalisés 0-1)
    // ============================================================

    /**
     * Capteur : Distance à la bombe la plus proche (normalisée 0-1)
     * 0 = très proche (danger), 1 = loin (sûr)
     */
    public double sensorBombDistance(Player player, Game game) {
        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        int minDistance = Integer.MAX_VALUE;
        int maxRadius = 10;

        for (int i = -maxRadius; i <= maxRadius; i++) {
            for (int j = -maxRadius; j <= maxRadius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getMap().get(y).get(x);
                    if (cell.getContent() == Content.BOMB || cell.getContent() == Content.FIRE) {
                        int distance = Math.abs(i) + Math.abs(j);
                        if (distance < minDistance) {
                            minDistance = distance;
                        }
                    }
                }
            }
        }

        if (minDistance == Integer.MAX_VALUE) return 1.0;
        return Math.max(0.0, 1.0 - (minDistance / (double) maxRadius));
    }

    /**
     * Capteur : Distance au joueur le plus proche (normalisée 0-1)
     */
    public double sensorPlayerDistance(Player player, Game game) {
        int minDistance = Integer.MAX_VALUE;
        int maxRadius = 15;

        for (Player otherPlayer : game.getPlayers()) {
            if (otherPlayer == player || otherPlayer.getState() == PlayerState.DYING) {
                continue;
            }
            int dx = Math.abs(otherPlayer.getPosX() - player.getPosX());
            int dy = Math.abs(otherPlayer.getPosY() - player.getPosY());
            int distance = dx + dy;
            if (distance < minDistance) {
                minDistance = distance;
            }
        }

        if (minDistance == Integer.MAX_VALUE) return 1.0;
        return Math.max(0.0, 1.0 - (minDistance / (double) maxRadius));
    }

    /**
     * Capteur : Densité de murs cassables à proximité (0-1)
     */
    public double sensorWallDensity(Player player, Game game) {
        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        int checkRadius = 3;
        int wallCount = 0;
        int maxWalls = (2 * checkRadius + 1) * (2 * checkRadius + 1);

        for (int i = -checkRadius; i <= checkRadius; i++) {
            for (int j = -checkRadius; j <= checkRadius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getMap().get(y).get(x);
                    if (cell.getContent() == Content.BREAKABLE_WALL) {
                        wallCount++;
                    }
                }
            }
        }

        return wallCount / (double) maxWalls;
    }

    /**
     * Capteur : Densité de powerups à proximité (0-1)
     */
    public double sensorPowerupDensity(Player player, Game game) {
        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        int checkRadius = 4;
        int powerupCount = 0;
        int maxCells = (2 * checkRadius + 1) * (2 * checkRadius + 1);

        for (int i = -checkRadius; i <= checkRadius; i++) {
            for (int j = -checkRadius; j <= checkRadius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getMap().get(y).get(x);
                    if (cell.getContent() == Content.TREASURE) {
                        powerupCount++;
                    }
                }
            }
        }

        return powerupCount / (double) maxCells;
    }

    /**
     * Capteur : Santé du joueur (0-1)
     * 0 = mort, 1 = pleine santé
     */
    public double sensorHealthStatus(Player player) {
        int health = player.getMaxHealth();
        int maxHealth = 3;
        return Math.min(1.0, health / (double) maxHealth);
    }

    /**
     * Capteur : Nombre de bombes disponibles (0-1)
     */
    public double sensorBombStock(Player player) {
        int bombStock = player.getStockBombe();
        int maxBombs = player.getStockBombeMax();
        return maxBombs > 0 ? Math.min(1.0, bombStock / (double) maxBombs) : 0.0;
    }

    // ============================================================
    // COUCHE CACHÉE : NEURONES SPÉCIALISÉS (5 hidden neurons)
    // ============================================================

    /**
     * Neurone SURVIE : Fuite en cas de danger
     * Active si bombe proche ou joueur menaçant
     */
    public double neuronSurvival(double bombDist, double playerDist) {
        double activation = bombDist * weightSurvivalBomb + 
                           playerDist * weightSurvivalPlayer;
        return Math.min(1.0, activation);  // Clippage à 0-1
    }

    /**
     * Neurone COMBAT : Engagement avec ennemi
     * Active si joueur détecté et bombes disponibles
     */
    public double neuronCombat(double playerDist, double bombStock, double bombDist) {
        double activation = (1.0 - playerDist) * weightCombatPlayer + 
                           bombStock * weightCombatBombStock + 
                           (1.0 - bombDist) * weightCombatBombDist;
        return Math.min(1.0, activation);
    }

    /**
     * Neurone DESTRUCTION : Casse murs et explore
     * Active si murs présents et bombes disponibles
     */
    public double neuronDestruction(double wallDensity, double bombDist, double bombStock) {
        double activation = wallDensity * weightDestructWall + 
                           (1.0 - bombDist) * weightDestructBombDist + 
                           bombStock * weightDestructBombStock;
        return Math.min(1.0, activation);
    }

    /**
     * Neurone BONUS : Cherche powerups
     * Active si powerups proches et santé basse
     */
    public double neuronBonus(double powerupDensity, double healthStatus) {
        double activation = powerupDensity * weightBonusPowerup + 
                           (1.0 - healthStatus) * weightBonusHealth;
        return Math.min(1.0, activation);
    }

    /**
     * Neurone EXPLORATION : Exploration sûre
     * Active si peu de danger immédiat
     */
    public double neuronExploration(double bombDist, double playerDist) {
        double activation = (1.0 - bombDist) * weightExploreBombDist + 
                           (1.0 - playerDist) * weightExplorePlayerDist;
        return Math.min(1.0, activation);
    }

    // ============================================================
    // COUCHE DE SORTIE : ACTIONS SIMPLES (5 outputs)
    // ============================================================

    /**
     * Sortie : Aller au nord
     * Somme pondérée de tous les neurones
     */
    public double outputMoveNorth(double survivalActivation, double combatActivation,
                                   double destructActivation, double bonusActivation,
                                   double explorationActivation) {
        return survivalActivation * connectionSurvivalToNorth +
               combatActivation * connectionCombatToNorth +
               destructActivation * connectionDestructToNorth +
               bonusActivation * connectionBonusToNorth +
               explorationActivation * connectionExploreToNorth;
    }

    /**
     * Sortie : Aller au sud
     */
    public double outputMoveSouth(double survivalActivation, double combatActivation,
                                   double destructActivation, double bonusActivation,
                                   double explorationActivation) {
        return survivalActivation * connectionSurvivalToSouth +
               combatActivation * connectionCombatToSouth +
               destructActivation * connectionDestructToSouth +
               bonusActivation * connectionBonusToSouth +
               explorationActivation * connectionExploreToSouth;
    }

    /**
     * Sortie : Aller à l'est
     */
    public double outputMoveEast(double survivalActivation, double combatActivation,
                                  double destructActivation, double bonusActivation,
                                  double explorationActivation) {
        return survivalActivation * connectionSurvivalToEast +
               combatActivation * connectionCombatToEast +
               destructActivation * connectionDestructToEast +
               bonusActivation * connectionBonusToEast +
               explorationActivation * connectionExploreToEast;
    }

    /**
     * Sortie : Aller à l'ouest
     */
    public double outputMoveWest(double survivalActivation, double combatActivation,
                                  double destructActivation, double bonusActivation,
                                  double explorationActivation) {
        return survivalActivation * connectionSurvivalToWest +
               combatActivation * connectionCombatToWest +
               destructActivation * connectionDestructToWest +
               bonusActivation * connectionBonusToWest +
               explorationActivation * connectionExploreToWest;
    }

    /**
     * Sortie : Poser une bombe
     * Principalement contrôlée par Combat et Destruction
     */
    public double outputPlaceBomb(double combatActivation, double destructActivation) {
        return combatActivation * connectionCombatToBomb +
               destructActivation * connectionDestructToBomb;
    }

    // ============================================================
    // DÉCISIONS & ACTIONS
    // ============================================================

    /**
     * Décide la meilleure direction à prendre
     * Retourne la direction avec la plus forte activation
     */
    public String decideBestDirection(double north, double south, double east, double west) {
        double maxActivation = Math.max(north, Math.max(south, Math.max(east, west)));

        if (maxActivation < 0.3) {
            return null;  // Pas assez d'activation
        }

        if (north == maxActivation) return "N";
        if (south == maxActivation) return "S";
        if (east == maxActivation) return "E";
        if (west == maxActivation) return "W";

        return null;
    }

    /**
     * Décide si une action de bombe doit être exécutée
     * Seuil : 0.5 (50% d'activation)
     */
    public boolean shouldPlaceBomb(double bombOutput, double bombStock) {
        return bombOutput > 0.5 && bombStock > 0.1;
    }

    // ============================================================
    // UTILITAIRES
    // ============================================================

    /**
     * Vérifie si une coordonnée est valide sur la carte
     */
    private boolean isValidCoordinate(Map map, int x, int y) {
        return x >= 0 && x < map.getMap().get(0).size() &&
               y >= 0 && y < map.getMap().size();
    }

    // ============================================================
    // ÉVOLUTION GÉNÉTIQUE
    // ============================================================

    /**
     * Crée une copie complète de ce réseau de neurones
     * Utilisé pour créer une nouvelle génération
     */
    public NeuralNetwork clone() {
        NeuralNetwork clone = new NeuralNetwork();
        
        // Copie tous les poids de connexion (neurone → sortie)
        clone.connectionSurvivalToNorth = this.connectionSurvivalToNorth;
        clone.connectionCombatToNorth = this.connectionCombatToNorth;
        clone.connectionDestructToNorth = this.connectionDestructToNorth;
        clone.connectionBonusToNorth = this.connectionBonusToNorth;
        clone.connectionExploreToNorth = this.connectionExploreToNorth;

        clone.connectionSurvivalToSouth = this.connectionSurvivalToSouth;
        clone.connectionCombatToSouth = this.connectionCombatToSouth;
        clone.connectionDestructToSouth = this.connectionDestructToSouth;
        clone.connectionBonusToSouth = this.connectionBonusToSouth;
        clone.connectionExploreToSouth = this.connectionExploreToSouth;

        clone.connectionSurvivalToEast = this.connectionSurvivalToEast;
        clone.connectionCombatToEast = this.connectionCombatToEast;
        clone.connectionDestructToEast = this.connectionDestructToEast;
        clone.connectionBonusToEast = this.connectionBonusToEast;
        clone.connectionExploreToEast = this.connectionExploreToEast;

        clone.connectionSurvivalToWest = this.connectionSurvivalToWest;
        clone.connectionCombatToWest = this.connectionCombatToWest;
        clone.connectionDestructToWest = this.connectionDestructToWest;
        clone.connectionBonusToWest = this.connectionBonusToWest;
        clone.connectionExploreToWest = this.connectionExploreToWest;

        clone.connectionCombatToBomb = this.connectionCombatToBomb;
        clone.connectionDestructToBomb = this.connectionDestructToBomb;

        // Copie tous les poids des neurones (capteurs → neurones cachés)
        clone.weightSurvivalBomb = this.weightSurvivalBomb;
        clone.weightSurvivalPlayer = this.weightSurvivalPlayer;

        clone.weightCombatPlayer = this.weightCombatPlayer;
        clone.weightCombatBombStock = this.weightCombatBombStock;
        clone.weightCombatBombDist = this.weightCombatBombDist;

        clone.weightDestructWall = this.weightDestructWall;
        clone.weightDestructBombDist = this.weightDestructBombDist;
        clone.weightDestructBombStock = this.weightDestructBombStock;

        clone.weightBonusPowerup = this.weightBonusPowerup;
        clone.weightBonusHealth = this.weightBonusHealth;

        clone.weightExploreBombDist = this.weightExploreBombDist;
        clone.weightExplorePlayerDist = this.weightExplorePlayerDist;

        return clone;
    }

    /**
     * Initialise les poids de manière aléatoire (génération 1)
     * Tous les poids sont entre -1 et 1
     */
    public void initializeRandomWeights() {
        // Connexions neurone → sortie
        connectionSurvivalToNorth = random.nextDouble() * 2 - 1;
        connectionCombatToNorth = random.nextDouble() * 2 - 1;
        connectionDestructToNorth = random.nextDouble() * 2 - 1;
        connectionBonusToNorth = random.nextDouble() * 2 - 1;
        connectionExploreToNorth = random.nextDouble() * 2 - 1;

        connectionSurvivalToSouth = random.nextDouble() * 2 - 1;
        connectionCombatToSouth = random.nextDouble() * 2 - 1;
        connectionDestructToSouth = random.nextDouble() * 2 - 1;
        connectionBonusToSouth = random.nextDouble() * 2 - 1;
        connectionExploreToSouth = random.nextDouble() * 2 - 1;

        connectionSurvivalToEast = random.nextDouble() * 2 - 1;
        connectionCombatToEast = random.nextDouble() * 2 - 1;
        connectionDestructToEast = random.nextDouble() * 2 - 1;
        connectionBonusToEast = random.nextDouble() * 2 - 1;
        connectionExploreToEast = random.nextDouble() * 2 - 1;

        connectionSurvivalToWest = random.nextDouble() * 2 - 1;
        connectionCombatToWest = random.nextDouble() * 2 - 1;
        connectionDestructToWest = random.nextDouble() * 2 - 1;
        connectionBonusToWest = random.nextDouble() * 2 - 1;
        connectionExploreToWest = random.nextDouble() * 2 - 1;

        connectionCombatToBomb = random.nextDouble() * 2 - 1;
        connectionDestructToBomb = random.nextDouble() * 2 - 1;

        // Poids capteur → neurone
        weightSurvivalBomb = random.nextDouble() * 2 - 1;
        weightSurvivalPlayer = random.nextDouble() * 2 - 1;

        weightCombatPlayer = random.nextDouble() * 2 - 1;
        weightCombatBombStock = random.nextDouble() * 2 - 1;
        weightCombatBombDist = random.nextDouble() * 2 - 1;

        weightDestructWall = random.nextDouble() * 2 - 1;
        weightDestructBombDist = random.nextDouble() * 2 - 1;
        weightDestructBombStock = random.nextDouble() * 2 - 1;

        weightBonusPowerup = random.nextDouble() * 2 - 1;
        weightBonusHealth = random.nextDouble() * 2 - 1;

        weightExploreBombDist = random.nextDouble() * 2 - 1;
        weightExplorePlayerDist = random.nextDouble() * 2 - 1;
    }

    /**
     * Mute le réseau en modifiant légèrement ses poids
     * Chaque poids a une probabilité mutationRate de être modifié
     * @param mutationRate Probabilité de mutation (0.0 - 1.0)
     * @param mutationStrength Force des mutations (-mutationStrength à +mutationStrength)
     */
    public void mutate(double mutationRate, double mutationStrength) {
        // Mutation des connexions neurone → sortie
        connectionSurvivalToNorth = mutateWeight(connectionSurvivalToNorth, mutationRate, mutationStrength);
        connectionCombatToNorth = mutateWeight(connectionCombatToNorth, mutationRate, mutationStrength);
        connectionDestructToNorth = mutateWeight(connectionDestructToNorth, mutationRate, mutationStrength);
        connectionBonusToNorth = mutateWeight(connectionBonusToNorth, mutationRate, mutationStrength);
        connectionExploreToNorth = mutateWeight(connectionExploreToNorth, mutationRate, mutationStrength);

        connectionSurvivalToSouth = mutateWeight(connectionSurvivalToSouth, mutationRate, mutationStrength);
        connectionCombatToSouth = mutateWeight(connectionCombatToSouth, mutationRate, mutationStrength);
        connectionDestructToSouth = mutateWeight(connectionDestructToSouth, mutationRate, mutationStrength);
        connectionBonusToSouth = mutateWeight(connectionBonusToSouth, mutationRate, mutationStrength);
        connectionExploreToSouth = mutateWeight(connectionExploreToSouth, mutationRate, mutationStrength);

        connectionSurvivalToEast = mutateWeight(connectionSurvivalToEast, mutationRate, mutationStrength);
        connectionCombatToEast = mutateWeight(connectionCombatToEast, mutationRate, mutationStrength);
        connectionDestructToEast = mutateWeight(connectionDestructToEast, mutationRate, mutationStrength);
        connectionBonusToEast = mutateWeight(connectionBonusToEast, mutationRate, mutationStrength);
        connectionExploreToEast = mutateWeight(connectionExploreToEast, mutationRate, mutationStrength);

        connectionSurvivalToWest = mutateWeight(connectionSurvivalToWest, mutationRate, mutationStrength);
        connectionCombatToWest = mutateWeight(connectionCombatToWest, mutationRate, mutationStrength);
        connectionDestructToWest = mutateWeight(connectionDestructToWest, mutationRate, mutationStrength);
        connectionBonusToWest = mutateWeight(connectionBonusToWest, mutationRate, mutationStrength);
        connectionExploreToWest = mutateWeight(connectionExploreToWest, mutationRate, mutationStrength);

        connectionCombatToBomb = mutateWeight(connectionCombatToBomb, mutationRate, mutationStrength);
        connectionDestructToBomb = mutateWeight(connectionDestructToBomb, mutationRate, mutationStrength);

        // Mutation des poids capteur → neurone
        weightSurvivalBomb = mutateWeight(weightSurvivalBomb, mutationRate, mutationStrength);
        weightSurvivalPlayer = mutateWeight(weightSurvivalPlayer, mutationRate, mutationStrength);

        weightCombatPlayer = mutateWeight(weightCombatPlayer, mutationRate, mutationStrength);
        weightCombatBombStock = mutateWeight(weightCombatBombStock, mutationRate, mutationStrength);
        weightCombatBombDist = mutateWeight(weightCombatBombDist, mutationRate, mutationStrength);

        weightDestructWall = mutateWeight(weightDestructWall, mutationRate, mutationStrength);
        weightDestructBombDist = mutateWeight(weightDestructBombDist, mutationRate, mutationStrength);
        weightDestructBombStock = mutateWeight(weightDestructBombStock, mutationRate, mutationStrength);

        weightBonusPowerup = mutateWeight(weightBonusPowerup, mutationRate, mutationStrength);
        weightBonusHealth = mutateWeight(weightBonusHealth, mutationRate, mutationStrength);

        weightExploreBombDist = mutateWeight(weightExploreBombDist, mutationRate, mutationStrength);
        weightExplorePlayerDist = mutateWeight(weightExplorePlayerDist, mutationRate, mutationStrength);
    }

    /**
     * Mute un poids individuel
     * @param weight Poids actuel
     * @param mutationRate Probabilité de mutation
     * @param mutationStrength Force de mutation
     * @return Poids muté (clippé entre -2 et 2)
     */
    private double mutateWeight(double weight, double mutationRate, double mutationStrength) {
        if (random.nextDouble() < mutationRate) {
            double mutation = (random.nextDouble() * 2 - 1) * mutationStrength;
            weight += mutation;
            // Clip le poids pour éviter des valeurs extrêmes
            weight = Math.max(-2.0, Math.min(2.0, weight));
        }
        return weight;
    }

    /**
     * Croisement avec un autre réseau (crossover)
     * Fusionne ce réseau avec un autre pour créer un nouvel individu
     * @param other Autre parent du croisement
     * @return Nouveau réseau combinant les gènes des deux parents
     */
    public NeuralNetwork crossover(NeuralNetwork other) {
        NeuralNetwork offspring = new NeuralNetwork();

        // Pour chaque poids, 50% chance de prendre du parent 1 ou du parent 2
        offspring.connectionSurvivalToNorth = random.nextBoolean() ? this.connectionSurvivalToNorth : other.connectionSurvivalToNorth;
        offspring.connectionCombatToNorth = random.nextBoolean() ? this.connectionCombatToNorth : other.connectionCombatToNorth;
        offspring.connectionDestructToNorth = random.nextBoolean() ? this.connectionDestructToNorth : other.connectionDestructToNorth;
        offspring.connectionBonusToNorth = random.nextBoolean() ? this.connectionBonusToNorth : other.connectionBonusToNorth;
        offspring.connectionExploreToNorth = random.nextBoolean() ? this.connectionExploreToNorth : other.connectionExploreToNorth;

        offspring.connectionSurvivalToSouth = random.nextBoolean() ? this.connectionSurvivalToSouth : other.connectionSurvivalToSouth;
        offspring.connectionCombatToSouth = random.nextBoolean() ? this.connectionCombatToSouth : other.connectionCombatToSouth;
        offspring.connectionDestructToSouth = random.nextBoolean() ? this.connectionDestructToSouth : other.connectionDestructToSouth;
        offspring.connectionBonusToSouth = random.nextBoolean() ? this.connectionBonusToSouth : other.connectionBonusToSouth;
        offspring.connectionExploreToSouth = random.nextBoolean() ? this.connectionExploreToSouth : other.connectionExploreToSouth;

        offspring.connectionSurvivalToEast = random.nextBoolean() ? this.connectionSurvivalToEast : other.connectionSurvivalToEast;
        offspring.connectionCombatToEast = random.nextBoolean() ? this.connectionCombatToEast : other.connectionCombatToEast;
        offspring.connectionDestructToEast = random.nextBoolean() ? this.connectionDestructToEast : other.connectionDestructToEast;
        offspring.connectionBonusToEast = random.nextBoolean() ? this.connectionBonusToEast : other.connectionBonusToEast;
        offspring.connectionExploreToEast = random.nextBoolean() ? this.connectionExploreToEast : other.connectionExploreToEast;

        offspring.connectionSurvivalToWest = random.nextBoolean() ? this.connectionSurvivalToWest : other.connectionSurvivalToWest;
        offspring.connectionCombatToWest = random.nextBoolean() ? this.connectionCombatToWest : other.connectionCombatToWest;
        offspring.connectionDestructToWest = random.nextBoolean() ? this.connectionDestructToWest : other.connectionDestructToWest;
        offspring.connectionBonusToWest = random.nextBoolean() ? this.connectionBonusToWest : other.connectionBonusToWest;
        offspring.connectionExploreToWest = random.nextBoolean() ? this.connectionExploreToWest : other.connectionExploreToWest;

        offspring.connectionCombatToBomb = random.nextBoolean() ? this.connectionCombatToBomb : other.connectionCombatToBomb;
        offspring.connectionDestructToBomb = random.nextBoolean() ? this.connectionDestructToBomb : other.connectionDestructToBomb;

        // Croisement des poids capteur → neurone
        offspring.weightSurvivalBomb = random.nextBoolean() ? this.weightSurvivalBomb : other.weightSurvivalBomb;
        offspring.weightSurvivalPlayer = random.nextBoolean() ? this.weightSurvivalPlayer : other.weightSurvivalPlayer;

        offspring.weightCombatPlayer = random.nextBoolean() ? this.weightCombatPlayer : other.weightCombatPlayer;
        offspring.weightCombatBombStock = random.nextBoolean() ? this.weightCombatBombStock : other.weightCombatBombStock;
        offspring.weightCombatBombDist = random.nextBoolean() ? this.weightCombatBombDist : other.weightCombatBombDist;

        offspring.weightDestructWall = random.nextBoolean() ? this.weightDestructWall : other.weightDestructWall;
        offspring.weightDestructBombDist = random.nextBoolean() ? this.weightDestructBombDist : other.weightDestructBombDist;
        offspring.weightDestructBombStock = random.nextBoolean() ? this.weightDestructBombStock : other.weightDestructBombStock;

        offspring.weightBonusPowerup = random.nextBoolean() ? this.weightBonusPowerup : other.weightBonusPowerup;
        offspring.weightBonusHealth = random.nextBoolean() ? this.weightBonusHealth : other.weightBonusHealth;

        offspring.weightExploreBombDist = random.nextBoolean() ? this.weightExploreBombDist : other.weightExploreBombDist;
        offspring.weightExplorePlayerDist = random.nextBoolean() ? this.weightExplorePlayerDist : other.weightExplorePlayerDist;

        return offspring;
    }

    /**
     * Évalue la performance d'un cerveau pendant une partie
     * Plus le score est haut, meilleur est le cerveau
     *
     * @param survivalTime Nombre de ticks survivis (pondération : 1 point par tick)
     * @param enemiesKilled Nombre d'ennemis tués (pondération : 50 points par kill)
     * @param powerupsCollected Nombre de powerups collectés (pondération : 10 points)
     * @param wallsDestroyed Nombre de murs cassés (pondération : 2 points)
     * @param finalHealth Santé finale du joueur (pondération : 5 points par point de santé)
     * @return Score global (peut être négatif si performance très mauvaise)
     */
    public static double evaluatePerformance(int survivalTime, int enemiesKilled, 
                                             int powerupsCollected, int wallsDestroyed,
                                             int finalHealth) {
        double score = 0.0;

        // Survie : le temps est crucial (chaque tick survivant = 1 point)
        score += survivalTime * 1.0;

        // Kills : récompense importante pour éliminer des ennemis
        score += enemiesKilled * 50.0;

        // Powerups : encourager l'exploration et l'économie
        score += powerupsCollected * 10.0;

        // Murs cassés : explorationet offensive
        score += wallsDestroyed * 2.0;

        // Santé finale : bonus si le bot survit en bonne santé
        score += finalHealth * 5.0;

        return score;
    }

    /**
     * Retourne tous les poids du réseau sous forme de tableau
     * Utile pour la sérialisation/debug
     */
    public double[] getAllWeights() {
        double[] weights = new double[38]; // 27 connections + 11 sensor weights
        int index = 0;

        // Connexions sortie nord
        weights[index++] = connectionSurvivalToNorth;
        weights[index++] = connectionCombatToNorth;
        weights[index++] = connectionDestructToNorth;
        weights[index++] = connectionBonusToNorth;
        weights[index++] = connectionExploreToNorth;

        // Connexions sortie sud
        weights[index++] = connectionSurvivalToSouth;
        weights[index++] = connectionCombatToSouth;
        weights[index++] = connectionDestructToSouth;
        weights[index++] = connectionBonusToSouth;
        weights[index++] = connectionExploreToSouth;

        // Connexions sortie est
        weights[index++] = connectionSurvivalToEast;
        weights[index++] = connectionCombatToEast;
        weights[index++] = connectionDestructToEast;
        weights[index++] = connectionBonusToEast;
        weights[index++] = connectionExploreToEast;

        // Connexions sortie ouest
        weights[index++] = connectionSurvivalToWest;
        weights[index++] = connectionCombatToWest;
        weights[index++] = connectionDestructToWest;
        weights[index++] = connectionBonusToWest;
        weights[index++] = connectionExploreToWest;

        // Connexions bombe
        weights[index++] = connectionCombatToBomb;
        weights[index++] = connectionDestructToBomb;

        // Poids neurone survie
        weights[index++] = weightSurvivalBomb;
        weights[index++] = weightSurvivalPlayer;

        // Poids neurone combat
        weights[index++] = weightCombatPlayer;
        weights[index++] = weightCombatBombStock;
        weights[index++] = weightCombatBombDist;

        // Poids neurone destruction
        weights[index++] = weightDestructWall;
        weights[index++] = weightDestructBombDist;
        weights[index++] = weightDestructBombStock;

        // Poids neurone bonus
        weights[index++] = weightBonusPowerup;
        weights[index++] = weightBonusHealth;

        // Poids neurone exploration
        weights[index++] = weightExploreBombDist;
        weights[index++] = weightExplorePlayerDist;

        return weights;
    }
}
