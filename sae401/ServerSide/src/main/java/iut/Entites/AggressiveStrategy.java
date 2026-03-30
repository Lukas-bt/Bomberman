package iut.Entites;package iut.Entites;



import java.util.Random;public class StealerStrategy implements Strategy {

    @Override

/**    public void execute(Player player) {

 * Stratégie agressive pour un bot Bomberman.        // Implémentation de la stratégie de jeu de voleur

 * Objectif principal : TUER les joueurs, peu importe le coût.        // Par exemple, le joueur peut essayer de voler des trésors aux autres joueurs ou d'éviter les combats

 * Utilise un arbre décisionnel adapté au niveau de difficulté.    }

 * }
 * Niveaux de difficulté :
 * - EASY : Peu intelligent, prend des risques inutiles, meurt facilement
 * - MEDIUM : Attaque intelligemment, esquive les bombes
 * - HARD : Attaque implacablement, esquive presque tout, stratégique
 */
public class AggressiveStrategy implements Strategy {

    private Random random = new Random();

    /**
     * Exécute la stratégie agressive du bot.
     * Objectif : Tuer le maximum de joueurs.
     * 
     * Le bot change de comportement selon le nombre de joueurs :
     * - Plus de 2 joueurs : Attaque aléatoirement, prend des risques
     * - 2 joueurs : Attaque ciblée intense
     */
    @Override
    public void execute(Player player, Game game) {
        BotDifficulty difficulty = player.getBotDifficulty();
        int alivePlayerCount = game.numberPlayer();

        // ============================================================
        // PHASE 1 : CHAOS (plus de 2 joueurs vivants)
        // Attaque tous les joueurs, crée du chaos avec les bombes
        // ============================================================
        if (alivePlayerCount > 2) {
            executeChaoticPhase(player, game, difficulty);
        }
        // ============================================================
        // PHASE 2 : DUEL À MORT (2 joueurs vivants seulement)
        // Attaque intensément l'adversaire final
        // ============================================================
        else if (alivePlayerCount == 2) {
            executeDuelPhase(player, game, difficulty);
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
    private void executeChaoticPhase(Player player, Game game, BotDifficulty difficulty) {
        // 1. Poser une bombe OFFENSIF (créer du chaos)
        if (shouldPlaceBombOffensive(player, game, difficulty)) {
            player.putBomb();
            return;
        }

        // 2. Attaquer les joueurs visibles
        if (isPlayerNearby(player, game, difficulty)) {
            attackNearestPlayer(player, game, difficulty);
            return;
        }

        // 3. Chercher les powerups pour devenir plus puissant
        if (seekPowerUp(player, game, difficulty)) {
            return;
        }

        // 4. Explorer et détruire les murs agressivement
        exploreAndDestroyAggressively(player, game, difficulty);
    }

    /**
     * Phase duel : Combat 1v1 intense contre l'adversaire.
     * Hiérarchie des actions :
     * 1. FUIR les bombes (auto-préservation minimale)
     * 2. ATTAQUER l'adversaire
     * 3. Poser les bombes stratégiquement
     * 4. Chercher les powerups
     */
    private void executeDuelPhase(Player player, Game game, BotDifficulty difficulty) {
        // 1. SEULEMENT si en grand danger : fuir
        if (isBombNearbyVeryDangerous(player, game, difficulty)) {
            fleeBomb(player, game, difficulty);
            return;
        }

        // 2. L'adversaire est visible ? ATTAQUER !
        if (isPlayerNearby(player, game, difficulty)) {
            attackAdversaryIntensely(player, game, difficulty);
            return;
        }

        // 3. Chercher l'adversaire et le coincer
        if (seekPowerUp(player, game, difficulty)) {
            return;
        }

        exploreAndDestroyAggressively(player, game, difficulty);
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
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        int radius = difficulty.visionRadius + 1; // Vision augmentée pour l'agression

        for (int i = -radius; i <= radius; i++) {
            for (int j = -radius; j <= radius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getCellByCoordonate(x, y);
                    if (cell.getContent() == Content.PLAYER) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Attaque le joueur le plus proche (phase chaos).
     */
    private void attackNearestPlayer(Player player, Game game, BotDifficulty difficulty) {
        // Poser une bombe offensive
        if (player.getStockBombe() > 0 && random.nextDouble() < difficulty.aggressiveness) {
            player.putBomb();
        }

        // Se déplacer vers le joueur le plus proche
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        
        String[] directions = {"N", "S", "E", "W"};
        int minDistance = Integer.MAX_VALUE;
        String bestDirection = null;

        for (String dir : directions) {
            int distance = calculateDistanceToPlayer(player, game, dir);
            if (distance < minDistance && distance > 0) {
                minDistance = distance;
                bestDirection = dir;
            }
        }

        if (bestDirection != null) {
            player.deplacer(bestDirection);
        }
    }

    /**
     * Attaque intensément l'adversaire (phase duel).
     * Adaptation par difficulté : EASY prend des risques, HARD esquive mieux.
     */
    private void attackAdversaryIntensely(Player player, Game game, BotDifficulty difficulty) {
        // Chance de poser une bombe (augmentée en duel)
        double bombChanceIntensity = switch (difficulty) {
            case EASY -> 0.8;    // 80% - Pose des bombes constamment (risqué)
            case MEDIUM -> 0.65; // 65% - Pose régulièrement
            case HARD -> 0.45;   // 45% - Pose stratégiquement
        };

        if (player.getStockBombe() > 0 && random.nextDouble() < bombChanceIntensity) {
            player.putBomb();
        }

        // Se déplacer vers l'adversaire
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        
        String[] directions = {"N", "S", "E", "W"};
        int minDistance = Integer.MAX_VALUE;
        String bestDirection = null;

        for (String dir : directions) {
            int distance = calculateDistanceToPlayer(player, game, dir);
            if (distance < minDistance && distance > 0) {
                minDistance = distance;
                bestDirection = dir;
            }
        }

        // EASY : Plus stupide, charge l'adversaire même si dangereux
        if (difficulty == BotDifficulty.EASY && random.nextDouble() < 0.3) {
            bestDirection = null; // Parfois ne fait rien de stupide
        }

        if (bestDirection != null) {
            player.deplacer(bestDirection);
        }
    }

    // ============================================================
    // FUITE DE BOMBES
    // ============================================================

    /**
     * Vérifie si une bombe est TRÈS dangereuse (très proche).
     */
    private boolean isBombNearbyVeryDangerous(Player player, Game game, BotDifficulty difficulty) {
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        int dangerRadiusVery = 2; // Très proche

        for (int i = -dangerRadiusVery; i <= dangerRadiusVery; i++) {
            for (int j = -dangerRadiusVery; j <= dangerRadiusVery; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getCellByCoordonate(x, y);
                    if (cell.getContent() == Content.BOMB || cell.getContent() == Content.FIRE) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Fuit une bombe (seulement en danger extrême).
     */
    private void fleeBomb(Player player, Game game, BotDifficulty difficulty) {
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());

        String[] directions = {"N", "S", "E", "W"};
        int maxDistance = -1;
        String bestDirection = null;

        for (String dir : directions) {
            int distance = calculateDistanceToBomb(player, game, dir);
            if (distance > maxDistance) {
                maxDistance = distance;
                bestDirection = dir;
            }
        }

        // EASY : Réaction lente 50% du temps
        if (difficulty == BotDifficulty.EASY && random.nextDouble() < 0.5) {
            bestDirection = null;
        }

        if (bestDirection != null) {
            player.deplacer(bestDirection);
        }
    }

    // ============================================================
    // RECHERCHE DE POWERUPS
    // ============================================================

    /**
     * Cherche et se dirige vers un powerup visible.
     */
    private boolean seekPowerUp(Player player, Game game, BotDifficulty difficulty) {
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        int visionRadius = difficulty.visionRadius + 2; // Vision augmentée

        for (int i = -visionRadius; i <= visionRadius; i++) {
            for (int j = -visionRadius; j <= visionRadius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getCellByCoordonate(x, y);
                    if (cell.getContent() == Content.TREASURE) {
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
                player.putBomb();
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
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        int checkRadius = 2;

        for (int i = -checkRadius; i <= checkRadius; i++) {
            for (int j = -checkRadius; j <= checkRadius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getCellByCoordonate(x, y);
                    if (cell.getContent() == Content.BREAKABLE_WALL) {
                        return true;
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
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        int minDistance = Integer.MAX_VALUE;
        int searchRadius = 15; // Cherche dans un rayon plus grand

        for (int i = -searchRadius; i <= searchRadius; i++) {
            for (int j = -searchRadius; j <= searchRadius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getCellByCoordonate(x, y);
                    if (cell.getContent() == Content.PLAYER) {
                        int distance = Math.abs(i) + Math.abs(j);
                        if (distance < minDistance) {
                            minDistance = distance;
                        }
                    }
                }
            }
        }

        return minDistance == Integer.MAX_VALUE ? 0 : minDistance;
    }

    /**
     * Calcule la distance jusqu'à la bombe la plus proche.
     */
    private int calculateDistanceToBomb(Player player, Game game, String direction) {
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        int minDistance = Integer.MAX_VALUE;
        int radius = 5;

        for (int i = -radius; i <= radius; i++) {
            for (int j = -radius; j <= radius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getCellByCoordonate(x, y);
                    if (cell.getContent() == Content.BOMB || cell.getContent() == Content.FIRE) {
                        int distance = Math.abs(i) + Math.abs(j);
                        if (distance < minDistance) {
                            minDistance = distance;
                        }
                    }
                }
            }
        }

        return minDistance == Integer.MAX_VALUE ? 0 : minDistance;
    }

    /**
     * Vérifie si une coordonnée est valide sur la carte.
     */
    private boolean isValidCoordinate(Map map, int x, int y) {
        return x >= 0 && x < map.getMap().get(0).size() &&
                y >= 0 && y < map.getMap().size();
    }
}
