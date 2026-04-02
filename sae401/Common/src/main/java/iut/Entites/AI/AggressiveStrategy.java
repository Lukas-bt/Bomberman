package iut.Entites.AI;

import iut.Cell;
import iut.Content;
import iut.Entites.Bomb;
import java.util.List;
import iut.Map;
import iut.BotDifficulty;
import iut.Entites.Player;
import iut.Entites.Strategy;
import iut.Entites.PlayerState;

import java.util.Random;

/**
 * Stratégie agressive pour un bot Bomberman.
 * Objectif principal : TUER les joueurs, peu importe le coût.
 * Utilise un arbre décisionnel adapté au niveau de difficulté.
 * 
 * Niveaux de difficulté :
 * - EASY : Peu intelligent, prend des risques inutiles, meurt facilement
 * - MEDIUM : Attaque intelligemment, esquive les bombes
 * - HARD : Attaque implacablement, esquive presque tout, stratégique
 */
public class AggressiveStrategy implements Strategy {
    private int ticksSinceCreation = 0;

    @Override
    public int getTicksSinceCreation() {
        return ticksSinceCreation;
    }

    @Override
    public void incrementTicks() {
        ticksSinceCreation++;
    }

    /**
     * Exécute la stratégie agressive du bot.
     * Objectif : Tuer le maximum de joueurs.
     * 
     * Le bot change de comportement selon le nombre de joueurs :
     * - Plus de 2 joueurs : Attaque aléatoirement, prend des risques
     * - 2 joueurs : Attaque ciblée intense
     */
    public void execute(Player player, List<Bomb> bombs, List<Player> players) {
        BotDifficulty difficulty = player.getBotDifficulty();
        int alivePlayerCount = 0;
        for (Player p : players) {
            if (p.getState() != PlayerState.DEAD) {
                alivePlayerCount++;
            }
        }

        // ============================================================
        // PHASE 1 : CHAOS (plus de 2 joueurs vivants)
        // Attaque tous les joueurs, crée du chaos avec les bombes
        // ============================================================
        if (alivePlayerCount > 2) {
            executeChaoticPhase(player, bombs, players, difficulty);
        }
        // ============================================================
        // PHASE 2 : DUEL À MORT (2 joueurs vivants seulement)
        // Attaque intensément l'adversaire final
        // ============================================================
        else if (alivePlayerCount <= 2) {
            executeDuelPhase(player, bombs, players, difficulty);
        }
    }

    // ============================================================
    // PHASE 1 : CHAOS (Attaque tous les joueurs)
    // ============================================================

    /**
     * Phase chaotique : Attaque tous les joueurs visibles.
     * Hiérarchie des actions :
     * 1. Poser une bombe (créer du chaos)
     * 2. Attaquer les joueurs visibles
     * 3. Chercher les powerups (devenir plus fort)
     * 4. Explorer et détruire les murs
     */
    private void executeChaoticPhase(Player player, List<Bomb> bombs, List<Player> players, BotDifficulty difficulty) {
        // 0. SEULEMENT si danger : fuir (priorité absolue)
        if (isBombNearbyVeryDangerous(player, bombs, difficulty)) {
            fleeBomb(player, bombs, difficulty);
            return;
        }

        // 1. Poser une bombe OFFENSIF (créer du chaos)
        if (shouldPlaceBombOffensive(player, players, difficulty)) {
            player.setWantsToPutBomb(true);
            return;
        }

        // 2. Attaquer les joueurs visibles
        if (isPlayerNearby(player, players, difficulty)) {
            attackNearestPlayer(player, players, difficulty);
            return;
        }

        // 3. Chercher les powerups pour devenir plus puissant
        if (seekPowerUp(player, difficulty)) {
            return;
        }

        // 4. Explorer et détruire les murs agressivement
        exploreAndDestroyAggressively(player, difficulty);
    }

    /**
     * Phase duel : Combat 1v1 intense contre l'adversaire.
     * Hiérarchie des actions :
     * 1. FUIR les bombes (auto-préservation minimale)
     * 2. ATTAQUER l'adversaire
     * 3. Poser les bombes stratégiquement
     * 4. Chercher les powerups
     */
    private void executeDuelPhase(Player player, List<Bomb> bombs, List<Player> players, BotDifficulty difficulty) {
        // 1. SEULEMENT si en grand danger : fuir
        if (isBombNearbyVeryDangerous(player, bombs, difficulty)) {
            fleeBomb(player, bombs, difficulty);
            return;
        }

        // 2. ATTAQUER agressivement
        if (isPlayerNearby(player, players, difficulty)) {
            attackNearestPlayer(player, players, difficulty);
            return;
        }

        // 3. Chercher l'adversaire (pathfinding vers sa position estimée)
        huntOpponent(player, players, difficulty);
    }

    // ============================================================
    // PLACEMENT DE BOMBES
    // ============================================================

    /**
     * Décide si le bot doit poser une bombe offensive.
     * Différencie par difficulté : EASY pose partout, HARD à bon escient.
     */
    private boolean shouldPlaceBombOffensive(Player player, Game game, BotDifficulty difficulty) {
        if (player.getStockBombe() <= 0) return false;

        double bombChance = switch (difficulty) {
            case EASY -> 0.5;    // 50% - Pose des bombes partout (risqué)
            case MEDIUM -> 0.65; // 65% - Pose souvent mais pas tout le temps
            case HARD -> 0.3;    // 30% - Pose stratégiquement
        };

        return random.nextDouble() < bombChance;
    }

    // ============================================================
    // DÉTECTION DE JOUEURS
    // ============================================================

    /**
     * Vérifie s'il y a un joueur à proximité.
     */
    private boolean isPlayerNearby(Player player, Game game, BotDifficulty difficulty) {
        int radius = difficulty.visionRadius + 1; // Vision augmentée pour l'agression
        int[] myCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());

        // Chercher les autres joueurs dans la liste de la Game
        for (Player otherPlayer : game.getPlayers()) {
            // Ignorer le bot lui-même et les joueurs morts
            if (otherPlayer == player || otherPlayer.getState() == PlayerState.DYING) {
                continue;
            }

            int[] otherCoord = game.getMap().getCoordonatesByPixel(otherPlayer.getPosX(), otherPlayer.getPosY());
            // Calculer la distance jusqu'à cet autre joueur (EN CASES)
            int dx = Math.abs(otherCoord[0] - myCoord[0]);
            int dy = Math.abs(otherCoord[1] - myCoord[1]);
            int distance = dx + dy; // Manhattan distance

            if (distance <= radius && distance > 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Attaque le joueur le plus proche (phase chaos).
     * Ajoute logique : Casser les murs qui bloquent le chemin vers le joueur.
     */
    private String getBestDirectionTowardsPlayer(Player player, Game game, BotDifficulty difficulty) {
        int[] myCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        String[] directions = {"N", "S", "E", "W"};
        int minDistance = Integer.MAX_VALUE;
        String bestDir = null;

        for (Player otherPlayer : game.getPlayers()) {
            if (otherPlayer == player || otherPlayer.getState() == PlayerState.DYING) continue;
            int[] otherCoord = game.getMap().getCoordonatesByPixel(otherPlayer.getPosX(), otherPlayer.getPosY());

            for (String dir : directions) {
                int nextX = myCoord[0];
                int nextY = myCoord[1];
                switch (dir) {
                    case "N" -> nextY--;
                    case "S" -> nextY++;
                    case "E" -> nextX++;
                    case "W" -> nextX--;
                }

                if (!isValidCoordinate(game.getMap(), nextX, nextY)) continue;
                Content nextContent = game.getMap().getMap().get(nextY).get(nextX).getContent();
                
                // On ne va jamais volontairement dans un mur indestructible ou une bombe
                if (nextContent == Content.WALL || nextContent == Content.BOMB) continue;

                int dx = otherCoord[0] - nextX;
                int dy = otherCoord[1] - nextY;
                int distance = Math.abs(dx) + Math.abs(dy);

                // Pénalité temporaire si c'est un mur cassable (on préfère marcher dans le vide si c'est la même distance)
                if (nextContent == Content.BREAKABLE_WALL) {
                    distance += 2;
                }

                if (distance < minDistance) {
                    minDistance = distance;
                    bestDir = dir;
                }
            }
        }
        return bestDir;
    }

    private void attackNearestPlayer(Player player, Game game, BotDifficulty difficulty) {
        boolean playerVeryClose = false;
        int[] myCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        for (Player other : game.getPlayers()) {
            if (other == player || other.getState() == PlayerState.DYING) continue;
            int[] otherCoord = game.getMap().getCoordonatesByPixel(other.getPosX(), other.getPosY());
            int dist = Math.abs(otherCoord[0] - myCoord[0]) + Math.abs(otherCoord[1] - myCoord[1]);
            if (dist <= 2) { playerVeryClose = true; break; }
        }

        if (player.getStockBombe() > 0 && (playerVeryClose || random.nextDouble() < difficulty.aggressiveness)) {
            player.setWantsToPutBomb(true);
        }

        String bestDirection = getBestDirectionTowardsPlayer(player, game, difficulty);

        if (bestDirection == null) {
            if (shouldDestroyWallToReachPlayer(player, game, difficulty) && player.getStockBombe() > 0) {
                player.setWantsToPutBomb(true);
            }
            return;
        }

        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        int nextX = playerCoord[0];
        int nextY = playerCoord[1];
        switch (bestDirection) {
            case "N" -> nextY--;
            case "S" -> nextY++;
            case "E" -> nextX++;
            case "W" -> nextX--;
        }
        
        if (isValidCoordinate(game.getMap(), nextX, nextY)) {
            Content nextContent = game.getMap().getMap().get(nextY).get(nextX).getContent();
            if (nextContent == Content.BREAKABLE_WALL && player.getStockBombe() > 0) {
                player.setWantsToPutBomb(true);
                return;
            }
        }

        player.deplacer(bestDirection);
    }

    private void attackAdversaryIntensely(Player player, Game game, BotDifficulty difficulty) {
        double bombChanceIntensity = switch (difficulty) {
            case EASY -> 0.8;
            case MEDIUM -> 0.65;
            case HARD -> 0.45;
        };

        boolean playerVeryClose = false;
        int[] myCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        for (Player other : game.getPlayers()) {
            if (other == player || other.getState() == PlayerState.DYING) continue;
            int[] otherCoord = game.getMap().getCoordonatesByPixel(other.getPosX(), other.getPosY());
            int dist = Math.abs(otherCoord[0] - myCoord[0]) + Math.abs(otherCoord[1] - myCoord[1]);
            if (dist <= 2) { playerVeryClose = true; break; }
        }

        if (player.getStockBombe() > 0 && (playerVeryClose || random.nextDouble() < bombChanceIntensity)) {
            player.setWantsToPutBomb(true);
        }

        String bestDirection = getBestDirectionTowardsPlayer(player, game, difficulty);

        if (bestDirection == null) {
            if (shouldDestroyWallToReachPlayer(player, game, difficulty) && player.getStockBombe() > 0) {
                player.setWantsToPutBomb(true);
            }
            return;
        }

        if (difficulty == BotDifficulty.EASY && random.nextDouble() < 0.3) {
            bestDirection = null;
        }

        if (bestDirection != null) {
            int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
            int nextX = playerCoord[0];
            int nextY = playerCoord[1];
            switch (bestDirection) {
                case "N" -> nextY--;
                case "S" -> nextY++;
                case "E" -> nextX++;
                case "W" -> nextX--;
            }
            
            if (isValidCoordinate(game.getMap(), nextX, nextY)) {
                Content nextContent = game.getMap().getMap().get(nextY).get(nextX).getContent();
                if (nextContent == Content.BREAKABLE_WALL && player.getStockBombe() > 0) {
                    player.setWantsToPutBomb(true);
                    return;
                }
            }
            player.deplacer(bestDirection);
        }
    }

    // ============================================================
    // FUITE DE BOMBES
    // ============================================================

    /**
     * Vérifie si une bombe est TRÈS dangereuse (très proche).
     */
    private boolean isBombNearbyVeryDangerous(Player player, List<Bomb> bombs, BotDifficulty difficulty) {
        int threshold = 3; // Distance critique
        if (difficulty == BotDifficulty.HARD) threshold = 4; // Plus prudent en difficile
        if (difficulty == BotDifficulty.EASY) threshold = 1; // Kamikaze en facile

        for (Bomb bomb : bombs) {
            if (getDistance(player, bomb.getPosX(), bomb.getPosY()) < threshold) {
                return true;
            }
        }
        return false;
    }

    private void fleeBomb(Player player, List<Bomb> bombs, BotDifficulty difficulty) {
        // Logique de fuite (simplifiée : on va dans une direction opposée à la première bombe trouvée)
        if (bombs.isEmpty()) return;

        int[] myCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        Bomb nearestBomb = null;
        int minDistance = Integer.MAX_VALUE;

        // Trouver la bombe la plus proche
        for (Bomb bomb : bombs) {
            int distance = getDistance(player, bomb.getPosX(), bomb.getPosY());
            if (distance < minDistance) {
                minDistance = distance;
                nearestBomb = bomb;
            }
        }

        if (nearestBomb != null) {
            int bombX = nearestBomb.getPosX();
            int bombY = nearestBomb.getPosY();

            // Déterminer une direction de fuite (opposée à la bombe)
            String fleeDirection = null;
            if (myCoord[0] < bombX) fleeDirection = "W";
            else if (myCoord[0] > bombX) fleeDirection = "E";
            else if (myCoord[1] < bombY) fleeDirection = "N";
            else if (myCoord[1] > bombY) fleeDirection = "S";

            // Vérifier si la direction de fuite est valide
            if (fleeDirection != null && isValidCoordinate(game.getMap(), myCoord[0] + (fleeDirection.equals("E") ? 1 : fleeDirection.equals("W") ? -1 : 0), myCoord[1] + (fleeDirection.equals("S") ? 1 : fleeDirection.equals("N") ? -1 : 0))) {
                player.deplacer(fleeDirection);
            }
        }
    }

    // ============================================================
    // RECHERCHE DE POWERUPS
    // ============================================================

    /**
     * Cherche et se dirige vers un powerup visible.
     * NOUVEAU : Ignore les powerups si le joueur est plus proche et ne crée pas de détour.
     * Stratégie : Prioriser traquer le joueur plutôt que chercher des powerups.
     */
    private boolean seekPowerUp(Player player, Game game, BotDifficulty difficulty) {
        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        int visionRadius = difficulty.visionRadius + 2; // Vision augmentée

        // D'abord vérifier s'il y a un joueur à proximité (+ prioritaire)
        int closestPlayerDistance = Integer.MAX_VALUE;
        for (Player otherPlayer : game.getPlayers()) {
            if (otherPlayer == player || otherPlayer.getState() == PlayerState.DYING) {
                continue;
            }

            int[] otherCoord = game.getMap().getCoordonatesByPixel(otherPlayer.getPosX(), otherPlayer.getPosY());
            int dx = Math.abs(otherCoord[0] - playerCoord[0]);
            int dy = Math.abs(otherCoord[1] - playerCoord[1]);
            int distance = dx + dy;
            if (distance < closestPlayerDistance) {
                closestPlayerDistance = distance;
            }
        }

        // Chercher les powerups
        for (int i = -visionRadius; i <= visionRadius; i++) {
            for (int j = -visionRadius; j <= visionRadius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getMap().get(y).get(x);
                    if (cell.getContent() == Content.TREASURE) {
                        // Calculer la distance au powerup
                        int powerupDistance = Math.abs(i) + Math.abs(j);

                        // LOGIQUE : Ignorer le powerup si :
                        // 1. Il y a un joueur plus proche
                        // 2. Le powerup crée un détour (distance + 5 > distance joueur)
                        if (closestPlayerDistance < Integer.MAX_VALUE &&
                            powerupDistance + 5 > closestPlayerDistance) {
                            continue; // Ignorer ce powerup, traquer le joueur
                        }

                        moveTowardsPowerUp(player, game, i, j);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Se déplace vers un powerup.
     */
    private void moveTowardsPowerUp(Player player, Game game, int deltaX, int deltaY) {
        if (Math.abs(deltaX) > Math.abs(deltaY)) {
            if (deltaX > 0) player.deplacer("E");
            else player.deplacer("W");
        } else {
            if (deltaY > 0) player.deplacer("S");
            else player.deplacer("N");
        }
    }

    // ============================================================
    // EXPLORATION ET DESTRUCTION
    // ============================================================

    /**
     * Explore et casse les murs AGRESSIVEMENT.
     * EASY : Détruit tout, HARD : Destruction stratégique.
     */
    private void exploreAndDestroyAggressively(Player player, Game game, BotDifficulty difficulty) {
        // Chercher un mur proche à casser
        double wallBreakChance = switch (difficulty) {
            case EASY -> 0.95;   // 95% - Détruit presque tout
            case MEDIUM -> 0.75; // 75% - Destruction fréquente
            case HARD -> 0.6;    // 60% - Destruction stratégique
        };

        if (canBreakWallNearby(player, game) && random.nextDouble() < wallBreakChance) {
            if (player.getStockBombe() > 0) {
                player.setWantsToPutBomb(true);
            }
        }

        // Se déplacer agressivement
        double movementChance = switch (difficulty) {
            case EASY -> 0.9;    // 90% - Se déplace partout
            case MEDIUM -> 0.85; // 85% - Exploration active
            case HARD -> 0.8;    // 80% - Mouvements calculés
        };

        if (random.nextDouble() < movementChance) {
            String[] directions = {"N", "S", "E", "W"};
            String randomDirection = directions[random.nextInt(directions.length)];
            player.deplacer(randomDirection);
        }
    }

    /**
     * Vérifie s'il y a un mur cassable à proximité.
     */
    private boolean canBreakWallNearby(Player player, Game game) {
        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        int checkRadius = 2;

        for (int i = -checkRadius; i <= checkRadius; i++) {
            for (int j = -checkRadius; j <= checkRadius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getMap().get(y).get(x);
                    if (cell.getContent() == Content.BREAKABLE_WALL) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Décide s'il faut casser un mur pour atteindre le joueur.
     * Cherche les murs qui bloquent la vue directe vers le joueur.
     */
    private boolean shouldDestroyWallToReachPlayer(Player player, Game game, BotDifficulty difficulty) {
        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        int searchRadius = difficulty.visionRadius;

        // Chercher un mur qui se trouve entre nous et un joueur
        for (int i = -searchRadius; i <= searchRadius; i++) {
            for (int j = -searchRadius; j <= searchRadius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getMap().get(y).get(x);
                    // Si c'est un mur cassable
                    if (cell.getContent() == Content.BREAKABLE_WALL) {
                        // Si le mur est immédiatement adjacent à nous, c'est un bon candidat pour être cassé
                        if (Math.abs(i) <= 1 && Math.abs(j) <= 1 && (i != 0 || j != 0)) {
                             // Chercher si un joueur est grosso-modo dans la direction de ce mur
                            for (Player otherPlayer : game.getPlayers()) {
                                if (otherPlayer == player || otherPlayer.getState() == PlayerState.DYING) {
                                    continue;
                                }
                                int[] otherCoord = game.getMap().getCoordonatesByPixel(otherPlayer.getPosX(), otherPlayer.getPosY());
                                int dxPlayer = otherCoord[0] - playerCoord[0];
                                int dyPlayer = otherCoord[1] - playerCoord[1];
                                
                                // Vérifier si le joueur est dans la même direction que le mur
                                if ((i != 0 && Integer.signum(i) == Integer.signum(dxPlayer)) ||
                                    (j != 0 && Integer.signum(j) == Integer.signum(dyPlayer))) {
                                    return true; // Le mur est sur le chemin, à casser
                                }
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    // ============================================================
    // UTILITAIRES
    // ============================================================

    /**
     * Calcule la distance jusqu'au joueur le plus proche.
     */
    private int calculateDistanceToPlayer(Player player, Game game, String direction) {
        int minDistance = Integer.MAX_VALUE;
        int[] myCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());

        // Chercher le plus proche joueur dans la direction donnée
        for (Player otherPlayer : game.getPlayers()) {
            // Ignorer le bot lui-même et les joueurs morts
            if (otherPlayer == player || otherPlayer.getState() == PlayerState.DYING) {
                continue;
            }

            int[] otherCoord = game.getMap().getCoordonatesByPixel(otherPlayer.getPosX(), otherPlayer.getPosY());
            int dx = otherCoord[0] - myCoord[0];
            int dy = otherCoord[1] - myCoord[1];

            // Vérifier si le joueur est dans la direction demandée
            boolean inDirection = false;
            switch (direction) {
                case "N" -> inDirection = (dy < 0);      // Nord = diminuer Y (les coord y descendent vers le nord sur un écran)
                case "S" -> inDirection = (dy > 0);      // Sud = augmenter Y
                case "E" -> inDirection = (dx > 0);      // Est = augmenter X
                case "W" -> inDirection = (dx < 0);      // Ouest = diminuer X
            }

            if (inDirection) {
                int distance = Math.abs(dx) + Math.abs(dy);
                if (distance < minDistance) {
                    minDistance = distance;
                }
            }
        }

        return minDistance == Integer.MAX_VALUE ? 100 : minDistance; // Remplacer le 0 si pas de joueur par 100 (distance arbitraire)
    }

    /**
     * Calcule la distance jusqu'à la bombe la plus proche.
     */
    private int calculateDistanceToBomb(Player player, Game game, String direction) {
        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        
        int targetX = playerCoord[0];
        int targetY = playerCoord[1];
        
        switch (direction) {
            case "N" -> targetY--;
            case "S" -> targetY++;
            case "E" -> targetX++;
            case "W" -> targetX--;
        }

        if (!isValidCoordinate(game.getMap(), targetX, targetY)) return -1;
        
        Cell targetCell = game.getMap().getMap().get(targetY).get(targetX);
        Content cellContent = targetCell.getContent();
        if (cellContent == Content.WALL || cellContent == Content.BREAKABLE_WALL || cellContent == Content.BOMB) {
            return -1; // Ne peut pas fuir dans cette direction car il y a un mur ou une bombe
        }

        int minDistance = Integer.MAX_VALUE;
        int radius = 5;

        for (int i = -radius; i <= radius; i++) {
            for (int j = -radius; j <= radius; j++) {
                int x = targetX + i;
                int y = targetY + j;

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

        return minDistance == Integer.MAX_VALUE ? 100 : minDistance;
    }

    /**
     * Vérifie si une coordonnée est valide sur la carte.
     */
    private boolean isValidCoordinate(Map map, int x, int y) {
        return x >= 0 && x < map.getMap().get(0).size() &&
                y >= 0 && y < map.getMap().size();
    }
}
