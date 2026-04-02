package iut.Entites.AI;

import iut.*;
import iut.Entites.Player;
import iut.Entites.Strategy;
import iut.Entites.PlayerState;

/**
 * Stratégie basée sur Q-Learning avec équation de Bellman
 * 
 * Cette stratégie apprend EN TEMPS RÉEL pendant le jeu via l'équation de Bellman :
 * 
 *     Q(s, a) ← Q(s, a) + α[r + γ·max(Q(s', a')) - Q(s, a)]
 * 
 * Contrairement au NeuralNetwork (algorithme génétique) qui apprend entre les générations,
 * cette stratégie apprend d'une action à la suivante pendant les parties.
 */
public class QLearningStrategy implements Strategy {

    private QLearningNetwork qNetwork;
    private String name;

    // Tracking pour le calcul de récompenses
    private int previousX = -1;
    private int previousY = -1;
    private int previousHealth = 3;           // Santé précédente (pour détecter dégâts)
    private int previousBombStock = 1;        // Stock de bombe précédent (pour détecter utilisation)
    private int previousPlayerCount = 0;      // Nombre de joueurs vivants précédents
    private int previousWallsCount = 0;       // Nombre de murs précédents

    // État précédent pour Bellman
    private QLearningNetwork.State lastState = null;
    private String lastAction = null;

    public QLearningStrategy(QLearningNetwork qNetwork, String name) {
        this.qNetwork = qNetwork;
        this.name = name;
        this.previousHealth = 3;
        this.previousPlayerCount = 0;
        this.previousWallsCount = 0;
    }

    public QLearningStrategy(String name) {
        this(new QLearningNetwork(), name);
    }

    @Override
    public void execute(Player player, Game game) {
        // ========================================================
        // ÉTAPE 1 : Obtenir les capteurs de l'état actuel
        // ========================================================

        double bombDist = estimateBombDistance(player, game);
        double playerDist = estimatePlayerDistance(player, game);
        double wallDensity = estimateWallDensity(player, game);
        double powerupDensity = estimatePowerupDensity(player, game);
        double health = (double) player.getMaxHealth() / 3.0;  // Normaliser
        double bombStock = (double) player.getStockBombe() / (double) player.getStockBombeMax();

        QLearningNetwork.State currentState = QLearningNetwork.State.fromSensors(
            bombDist, playerDist, wallDensity, powerupDensity, health, bombStock
        );

        // ========================================================
        // ÉTAPE 2 : Apprentissage Bellman (si ce n'est pas la première action)
        // ========================================================

        if (lastState != null && lastAction != null) {
            // Calculer la récompense immédiate via la nouvelle méthode
            double reward = calculateReward(player, game);

            // APPLIQUER ÉQUATION DE BELLMAN
            qNetwork.updateQValue(lastState, lastAction, reward, currentState);
        }

        // ========================================================
        // ÉTAPE 3 : Sélectionner action (Epsilon-Greedy)
        // ========================================================

        String action = qNetwork.selectAction(currentState);

        // ========================================================
        // ÉTAPE 4 : Exécuter action
        // ========================================================

        executeAction(player, action);

        // ========================================================
        // ÉTAPE 5 : Sauvegarder pour prochaine itération
        // ========================================================

        lastState = currentState;
        lastAction = action;
        previousX = player.getPosX();
        previousY = player.getPosY();
        previousHealth = player.getHealth();
        previousBombStock = player.getStockBombe();
    }

    /**
     * Exécute l'action Q-Learning recommandée
     */
    private void executeAction(Player player, String action) {
        switch (action) {
            case "MOVE_NORTH":
                player.deplacer("N");
                break;
            case "MOVE_SOUTH":
                player.deplacer("S");
                break;
            case "MOVE_EAST":
                player.deplacer("E");
                break;
            case "MOVE_WEST":
                player.deplacer("W");
                break;
            case "PLACE_BOMB":
                if (player.getStockBombe() > 0) {
                    player.setWantsToPutBomb(true);
                }
                break;
        }
    }

    /**
     * Calcule la récompense basée sur les événements du dernier tick.
     * 
     * Système de récompenses :
     * +1.0   : Survie par seconde (tick)
     * -50.0  : Touché par une bombe (perte de santé)
     * +10.0  : Joueur ennemi touché par une bombe placée à proximité
     * -1.0   : Inactif pendant un tick (pas de mouvement)
     * +1.0   : Mur cassé par bombe placée
     * +20.0  : Power-up ramassé
     * +50.0  : Joueur éliminé à proximité de la bombe posée
     */
    private double calculateReward(Player player, Game game) {
        double reward = 0.0;

        // ========================================================
        // 1. RÉCOMPENSE DE SURVIE (+1 par tick/seconde)
        // ========================================================
        reward += 1.0;

        // ========================================================
        // 2. PÉNALITÉ SI TOUCHÉ PAR BOMBE (-50)
        // ========================================================
        if (player.getHealth() < previousHealth) {
            reward -= 50.0;
            previousHealth = player.getHealth();
        }

        // ========================================================
        // 3. PÉNALITÉ SI INACTIF (-1 par tick inactif)
        // ========================================================
        boolean wasInactive = (previousX == player.getPosX() && previousY == player.getPosY());
        if (wasInactive && lastAction != null && !lastAction.equals("PLACE_BOMB")) {
            reward -= 1.0;
        }

        // ========================================================
        // 4. RÉCOMPENSE SI BOMBE PLACÉE ET JOUEUR TOUCHÉ (+10)
        // RÉCOMPENSE SI JOUEUR ÉLIMINÉ (+50)
        // ========================================================
        if (lastAction != null && lastAction.equals("PLACE_BOMB")) {
            int currentPlayerCount = 0;
            int playersNearBomb = 0;

            try {
                for (Player p : game.getPlayers()) {
                    if (p.getState() != PlayerState.DYING) {
                        currentPlayerCount++;

                        // Vérifier si joueur est près de notre dernière position
                        int dx = Math.abs(p.getPosX() - previousX);
                        int dy = Math.abs(p.getPosY() - previousY);
                        if (dx + dy <= 40 && p != player) {  // Dans un rayon proche
                            playersNearBomb++;
                        }
                    }
                }

                // Détection d'élimination (nombre de joueurs réduit)
                if (previousPlayerCount > 0 && currentPlayerCount < previousPlayerCount) {
                    reward += 50.0;  // Joueur éliminé !
                }

                // Détection si joueur touché (pas assez pour élimination)
                if (playersNearBomb > 0) {
                    reward += 10.0;  // Joueur touché par bombe
                }

                previousPlayerCount = currentPlayerCount;
            } catch (Exception e) {
                // Erreur lors du check, pas de récompense
            }
        }

        // ========================================================
        // 5. RÉCOMPENSE SI MUR CASSÉ (+1 par mur)
        // ========================================================
        if (lastAction != null && lastAction.equals("PLACE_BOMB")) {
            try {
                int[] playerCoord = game.getMap().getCoordonatesByPixel(previousX, previousY);
                int currentWallsCount = 0;
                int checkRadius = 3;

                // Compter les murs actuels autour de l'endroit où la bombe a été placée
                for (int i = -checkRadius; i <= checkRadius; i++) {
                    for (int j = -checkRadius; j <= checkRadius; j++) {
                        int x = playerCoord[0] + i;
                        int y = playerCoord[1] + j;
                        if (isValidCoord(game.getMap(), x, y)) {
                            Cell cell = game.getMap().getMap().get(y).get(x);
                            if (cell.getContent() == Content.BREAKABLE_WALL) {
                                currentWallsCount++;
                            }
                        }
                    }
                }

                // Si moins de murs qu'avant = un mur a été cassé
                if (previousWallsCount > currentWallsCount) {
                    reward += 1.0 * (previousWallsCount - currentWallsCount);
                }

                previousWallsCount = currentWallsCount;
            } catch (Exception e) {
                // Erreur lors du comptage, pas de récompense supplémentaire
            }
        }

        // ========================================================
        // 6. RÉCOMPENSE SI POWER-UP RAMASSÉ (+20)
        // ========================================================
        if (player.getStockBombe() > previousBombStock) {
            reward += 20.0;  // Power-up attrapé (plus de bombe)
            previousBombStock = player.getStockBombe();
        }

        // ========================================================
        // 7. RÉCOMPENSE VICTOIRE : DERNIER JOUEUR EN VIE (+200)
        // ========================================================
        try {
            int alivePlayerCount = 0;
            for (Player p : game.getPlayers()) {
                if (p.getState() != PlayerState.DYING) {
                    alivePlayerCount++;
                }
            }
            
            // Si le joueur courant est vivant et qu'il est le seul
            if (player.getState() != PlayerState.DYING && alivePlayerCount == 1) {
                reward += 200.0;  // VICTOIRE ! 🏆
            }
        } catch (Exception e) {
            // Erreur lors du check, pas de récompense supplémentaire
        }

        return reward;
    }

    // ========================================================
    // ESTIMATEURS DE CAPTEURS
    // ========================================================

    private double estimateBombDistance(Player player, Game game) {
        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        int minDistance = Integer.MAX_VALUE;
        int maxRadius = 10;

        try {
            for (int i = -maxRadius; i <= maxRadius; i++) {
                for (int j = -maxRadius; j <= maxRadius; j++) {
                    int x = playerCoord[0] + i;
                    int y = playerCoord[1] + j;
                    if (isValidCoord(game.getMap(), x, y)) {
                        Cell cell = game.getMap().getMap().get(y).get(x);
                        if (cell.getContent() == Content.BOMB || cell.getContent() == Content.FIRE) {
                            int dist = Math.abs(i) + Math.abs(j);
                            minDistance = Math.min(minDistance, dist);
                        }
                    }
                }
            }
        } catch (Exception e) {
            return 1.0;  // Pas de bombe détectée
        }

        if (minDistance == Integer.MAX_VALUE) return 1.0;
        return Math.max(0.0, 1.0 - (minDistance / (double) maxRadius));
    }

    private double estimatePlayerDistance(Player player, Game game) {
        int minDistance = Integer.MAX_VALUE;
        int maxRadius = 15;

        try {
            for (Player other : game.getPlayers()) {
                if (other == player || other.getState() == PlayerState.DYING) continue;
                int dx = Math.abs(other.getPosX() - player.getPosX());
                int dy = Math.abs(other.getPosY() - player.getPosY());
                minDistance = Math.min(minDistance, dx + dy);
            }
        } catch (Exception e) {
            return 1.0;
        }

        if (minDistance == Integer.MAX_VALUE) return 1.0;
        return Math.max(0.0, 1.0 - (minDistance / (double) maxRadius));
    }

    private double estimateWallDensity(Player player, Game game) {
        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        int checkRadius = 3;
        int wallCount = 0;
        int maxWalls = (2 * checkRadius + 1) * (2 * checkRadius + 1);

        try {
            for (int i = -checkRadius; i <= checkRadius; i++) {
                for (int j = -checkRadius; j <= checkRadius; j++) {
                    int x = playerCoord[0] + i;
                    int y = playerCoord[1] + j;
                    if (isValidCoord(game.getMap(), x, y)) {
                        Cell cell = game.getMap().getMap().get(y).get(x);
                        if (cell.getContent() == Content.BREAKABLE_WALL) wallCount++;
                    }
                }
            }
        } catch (Exception e) {
            return 0.0;
        }

        return wallCount / (double) maxWalls;
    }

    private double estimatePowerupDensity(Player player, Game game) {
        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        int checkRadius = 4;
        int powerupCount = 0;
        int maxCells = (2 * checkRadius + 1) * (2 * checkRadius + 1);

        try {
            for (int i = -checkRadius; i <= checkRadius; i++) {
                for (int j = -checkRadius; j <= checkRadius; j++) {
                    int x = playerCoord[0] + i;
                    int y = playerCoord[1] + j;
                    if (isValidCoord(game.getMap(), x, y)) {
                        Cell cell = game.getMap().getMap().get(y).get(x);
                        if (cell.getContent() == Content.TREASURE) powerupCount++;
                    }
                }
            }
        } catch (Exception e) {
            return 0.0;
        }

        return powerupCount / (double) maxCells;
    }

    private boolean isValidCoord(Map map, int x, int y) {
        try {
            return x >= 0 && x < map.getMap().get(0).size() &&
                   y >= 0 && y < map.getMap().size();
        } catch (Exception e) {
            return false;
        }
    }

    // ========================================================
    // ACCESSEURS
    // ========================================================

    public QLearningNetwork getQNetwork() {
        return qNetwork;
    }

    public void setQNetwork(QLearningNetwork newNetwork) {
        this.qNetwork = newNetwork;
    }

    @Override
    public String toString() {
        return name + " (Q-Learning)";
    }
}
