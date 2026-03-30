package iut.Entites;

import java.util.Random;

/**
 * Stratégie voleuse pour un bot Bomberman.
 * Objectif principal : VOLER le maximum de powerups.
 * 
 * Cycle de priorités :
 * 1. Chercher et VOLER les powerups au sol des autres joueurs
 * 2. Casser les murs pour trouver des powerups cachés
 * 3. ÉVITER les combats (fuir les joueurs)
 * 4. Fuir les bombes
 * 
 * Niveaux de difficulté :
 * - EASY : Vole mal, se fait attraper, peu intelligent
 * - MEDIUM : Vol stratégique, esquive basique
 * - HARD : Vol implacable, esquive expertement, très rapide
 */
public class StealerStrategy implements Strategy {

    private Random random = new Random();

    /**
     * Exécute la stratégie voleuse du bot.
     * Objectif : Accumuler le maximum de powerups.
     */
    @Override
    public void execute(Player player, Game game) {
        BotDifficulty difficulty = player.getBotDifficulty();
        int alivePlayerCount = game.numberPlayer();

        // ============================================================
        // PHASE 1 : CHASSE AUX POWERUPS (Plus de 2 joueurs vivants)
        // Accumule les powerups, évite les combats
        // ============================================================
        if (alivePlayerCount > 2) {
            executePowerupHuntingPhase(player, game, difficulty);
        }
        // ============================================================
        // PHASE 2 : DÉFENSE + VOL (2 joueurs vivants)
        // Cherche toujours les powerups mais devient aussi défensif
        // ============================================================
        else if (alivePlayerCount == 2) {
            executeFinalPhase(player, game, difficulty);
        }
    }

    // ============================================================
    // PHASE 1 : CHASSE AUX POWERUPS
    // ============================================================

    /**
     * Phase de chasse aux powerups : Vol prioritaire.
     * Hiérarchie des actions :
     * 1. VOLER les powerups des joueurs
     * 2. Chercher les powerups au sol
     * 3. Casser les murs pour les powerups cachés
     * 4. ÉVITER les joueurs (fuite)
     */
    private void executePowerupHuntingPhase(Player player, Game game, BotDifficulty difficulty) {
        // 1. PRIORITÉ 1 : Y a-t-il un powerup volable à proximité d'un joueur ?
        if (stealPowerUpFromPlayer(player, game, difficulty)) {
            return;
        }

        // 2. PRIORITÉ 2 : Y a-t-il un powerup au sol visible ?
        if (seekPowerUpOnGround(player, game, difficulty)) {
            return;
        }

        // 3. PRIORITÉ 3 : Casser les murs pour trouver des powerups
        if (breakWallsForPowerups(player, game, difficulty)) {
            return;
        }

        // 4. PRIORITÉ 4 : Y a-t-il une bombe dangereuse ? (FUIR)
        if (isBombNearbyDangerous(player, game, difficulty)) {
            fleeBomb(player, game, difficulty);
            return;
        }

        // 5. PRIORITÉ 5 : Y a-t-il un joueur ? (ÉVITER)
        if (isPlayerNearby(player, game, difficulty)) {
            avoidPlayer(player, game, difficulty);
            return;
        }

        // 6. Exploration par défaut
        exploreForPowerups(player, game, difficulty);
    }

    /**
     * Phase finale : Aussi voleur mais plus défensif.
     * En 1v1, le vol continue mais avec plus de prudence.
     */
    private void executeFinalPhase(Player player, Game game, BotDifficulty difficulty) {
        // 1. PRIORITÉ 1 : Fuir si bombe très dangereuse
        if (isBombNearbyVeryDangerous(player, game, difficulty)) {
            fleeBomb(player, game, difficulty);
            return;
        }

        // 2. PRIORITÉ 2 : Voler les powerups
        if (stealPowerUpFromPlayer(player, game, difficulty)) {
            return;
        }

        // 3. PRIORITÉ 3 : Chercher les powerups au sol
        if (seekPowerUpOnGround(player, game, difficulty)) {
            return;
        }

        // 4. PRIORITÉ 4 : Casser les murs
        if (breakWallsForPowerups(player, game, difficulty)) {
            return;
        }

        // 5. Exploration
        exploreForPowerups(player, game, difficulty);
    }

    // ============================================================
    // VOL DE POWERUPS AUX JOUEURS
    // ============================================================

    /**
     * Cherche à voler les powerups des autres joueurs.
     * Se positionne à proximité des joueurs pour prendre leurs powerups.
     */
    private boolean stealPowerUpFromPlayer(Player player, Game game, BotDifficulty difficulty) {
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        int visionRadius = difficulty.visionRadius + 1;

        // Chercher les joueurs avec des powerups
        for (int i = -visionRadius; i <= visionRadius; i++) {
            for (int j = -visionRadius; j <= visionRadius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getCellByCoordonate(x, y);
                    if (cell.getContent() == Content.PLAYER) {
                        // Joueur trouvé ! Se déplacer vers lui pour voler son powerup
                        moveTowardCoordinate(player, game, x, y, i, j);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // ============================================================
    // RECHERCHE DE POWERUPS AU SOL
    // ============================================================

    /**
     * Cherche et se dirige vers un powerup visible au sol.
     */
    private boolean seekPowerUpOnGround(Player player, Game game, BotDifficulty difficulty) {
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        int visionRadius = difficulty.visionRadius + 2;

        // Chercher les powerups au sol
        for (int i = -visionRadius; i <= visionRadius; i++) {
            for (int j = -visionRadius; j <= visionRadius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getCellByCoordonate(x, y);
                    if (cell.getContent() == Content.TREASURE) {
                        moveTowardCoordinate(player, game, x, y, i, j);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // ============================================================
    // CASSER LES MURS POUR LES POWERUPS
    // ============================================================

    /**
     * Casse stratégiquement les murs pour chercher les powerups cachés.
     * EASY : Casse partout, HARD : Casse intelligemment.
     */
    private boolean breakWallsForPowerups(Player player, Game game, BotDifficulty difficulty) {
        if (!canBreakWallNearby(player, game)) {
            return false;
        }

        double wallBreakChance = switch (difficulty) {
            case EASY -> 0.7;    // 70% - Casse souvent
            case MEDIUM -> 0.55; // 55% - Casse stratégiquement
            case HARD -> 0.4;    // 40% - Très sélectif
        };

        if (player.getStockBombe() > 0 && random.nextDouble() < wallBreakChance) {
            player.putBomb();
            return true;
        }
        return false;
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
    // FUITE DES BOMBES
    // ============================================================

    /**
     * Vérifie si une bombe est dangereuse.
     */
    private boolean isBombNearbyDangerous(Player player, Game game, BotDifficulty difficulty) {
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        int dangerRadius = difficulty.dangerRadius;

        for (int i = -dangerRadius; i <= dangerRadius; i++) {
            for (int j = -dangerRadius; j <= dangerRadius; j++) {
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
     * Vérifie si une bombe est TRÈS dangereuse (très proche).
     */
    private boolean isBombNearbyVeryDangerous(Player player, Game game, BotDifficulty difficulty) {
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        int veryDangerRadius = 2;

        for (int i = -veryDangerRadius; i <= veryDangerRadius; i++) {
            for (int j = -veryDangerRadius; j <= veryDangerRadius; j++) {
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
     * Fuit une bombe en trouvant la meilleure direction.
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

        // EASY : Réaction lente
        if (difficulty == BotDifficulty.EASY && random.nextDouble() < 0.4) {
            bestDirection = null;
        }

        if (bestDirection != null) {
            player.deplacer(bestDirection);
        }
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

    // ============================================================
    // ÉVITE LES JOUEURS
    // ============================================================

    /**
     * Vérifie s'il y a un joueur à proximité.
     */
    private boolean isPlayerNearby(Player player, Game game, BotDifficulty difficulty) {
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        int radius = difficulty.dangerRadius;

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
     * Évite un joueur en se dirigeant dans l'autre direction.
     */
    private void avoidPlayer(Player player, Game game, BotDifficulty difficulty) {
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());

        String[] directions = {"N", "S", "E", "W"};
        int maxDistance = -1;
        String bestDirection = null;

        // Chercher la direction la plus éloignée du joueur
        for (String dir : directions) {
            int distance = calculateDistanceToPlayer(player, game, dir);
            if (distance > maxDistance) {
                maxDistance = distance;
                bestDirection = dir;
            }
        }

        if (bestDirection != null) {
            player.deplacer(bestDirection);
        }
    }

    /**
     * Calcule la distance jusqu'au joueur le plus proche.
     */
    private int calculateDistanceToPlayer(Player player, Game game, String direction) {
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        int minDistance = Integer.MAX_VALUE;
        int searchRadius = 10;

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

    // ============================================================
    // EXPLORATION ET MOUVEMENTS
    // ============================================================

    /**
     * Se déplace vers une coordonnée cible.
     */
    private void moveTowardCoordinate(Player player, Game game, int targetX, int targetY, int deltaX, int deltaY) {
        // Priorité au mouvement selon la distance
        if (Math.abs(deltaX) > Math.abs(deltaY)) {
            // Mouvement horizontal prioritaire
            if (deltaX > 0) player.deplacer("E");
            else player.deplacer("W");
        } else {
            // Mouvement vertical prioritaire
            if (deltaY > 0) player.deplacer("S");
            else player.deplacer("N");
        }
    }

    /**
     * Explore la carte à la recherche de powerups.
     * Adaptation par difficulté : EASY explore partout, HARD intelligemment.
     */
    private void exploreForPowerups(Player player, Game game, BotDifficulty difficulty) {
        double explorationChance = switch (difficulty) {
            case EASY -> 0.85;   // 85% - Explore partout
            case MEDIUM -> 0.75; // 75% - Exploration active
            case HARD -> 0.65;   // 65% - Exploration calculée
        };

        if (random.nextDouble() < explorationChance) {
            String[] directions = {"N", "S", "E", "W"};
            String randomDirection = directions[random.nextInt(directions.length)];
            player.deplacer(randomDirection);
        }
    }

    // ============================================================
    // UTILITAIRES
    // ============================================================

    /**
     * Vérifie si une coordonnée est valide sur la carte.
     */
    private boolean isValidCoordinate(Map map, int x, int y) {
        return x >= 0 && x < map.getMap().get(0).size() &&
                y >= 0 && y < map.getMap().size();
    }
}