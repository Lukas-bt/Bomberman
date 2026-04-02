package iut.Entites.AI;

import iut.Cell;
import iut.Content;
import iut.Game;
import iut.Map;
import iut.Entites.Player;
import iut.Entites.Strategy;
import iut.Entites.PlayerState;
import iut.BotDifficulty;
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
     * Phase finale : Le bot devient plus agressif en 1v1.
     * Objectif : Voler powerups ET attaquer l'adversaire avec des bombes offensives.
     * Hiérarchie des actions :
     * 1. Fuir si bombe très dangereuse (auto-préservation)
     * 2. Attaquer l'adversaire offensivement (nouvelles priorités en 1v1)
     * 3. Voler les powerups des joueurs
     * 4. Approcher les murs pour casser offensivement
     * 5. Chercher les powerups au sol
     * 6. Exploration agressive
     */
    private void executeFinalPhase(Player player, Game game, BotDifficulty difficulty) {
        // 1. PRIORITÉ 1 : Fuir si bombe très dangereuse
        if (isBombNearbyVeryDangerous(player, game, difficulty)) {
            fleeBomb(player, game, difficulty);
            return;
        }

        // 2. PRIORITÉ 2 : NOUVEAU - Attaquer l'adversaire offensivement
        // Le bot devient agressif en phase finale, pose des bombes pour coincer l'ennemi
        if (isPlayerNearby(player, game, difficulty)) {
            attackAdversaryOffensively(player, game, difficulty);
            return;
        }

        // 3. PRIORITÉ 3 : Voler les powerups de l'adversaire
        if (stealPowerUpFromPlayer(player, game, difficulty)) {
            return;
        }

        // 4. PRIORITÉ 4 : NOUVEAU - Approcher les murs pour les casser offensivement
        if (approachWallsForBreaking(player, game, difficulty)) {
            return;
        }

        // 5. PRIORITÉ 5 : Chercher les powerups au sol
        if (seekPowerUpOnGround(player, game, difficulty)) {
            return;
        }

        // 6. Exploration agressive (cherche l'adversaire)
        exploreAggressivelyForAdversary(player, game, difficulty);
    }

    // ============================================================
    // VOL DE POWERUPS AUX JOUEURS
    // ============================================================

    /**
     * Cherche à voler les powerups des autres joueurs.
     * Se positionne à proximité des joueurs pour prendre leurs powerups.
     */
    private boolean stealPowerUpFromPlayer(Player player, Game game, BotDifficulty difficulty) {
        int visionRadius = difficulty.visionRadius + 1;

        // Chercher les joueurs à proximité
        for (Player otherPlayer : game.getPlayers()) {
            // Ignorer le bot lui-même et les joueurs morts
            if (otherPlayer == player || otherPlayer.getState() == PlayerState.DYING) {
                continue;
            }

            // Calculer la distance jusqu'à cet autre joueur
            int dx = Math.abs(otherPlayer.getPosX() - player.getPosX());
            int dy = Math.abs(otherPlayer.getPosY() - player.getPosY());
            int distance = dx + dy; // Manhattan distance

            if (distance <= visionRadius && distance > 0) {
                // Joueur trouvé ! Se déplacer vers lui pour voler son powerup
                int deltaX = otherPlayer.getPosX() - player.getPosX();
                int deltaY = otherPlayer.getPosY() - player.getPosY();
                moveTowardCoordinate(player, game, otherPlayer.getPosX(), otherPlayer.getPosY(), deltaX, deltaY);
                return true;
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
        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        int visionRadius = difficulty.visionRadius + 2;

        // Chercher les powerups au sol
        for (int i = -visionRadius; i <= visionRadius; i++) {
            for (int j = -visionRadius; j <= visionRadius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getMap().get(y).get(x);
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
            player.setWantsToPutBomb(true);
            return true;
        }
        return false;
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

    // ============================================================
    // FUITE DES BOMBES
    // ============================================================

    /**
     * Vérifie si une bombe est dangereuse.
     */
    private boolean isBombNearbyDangerous(Player player, Game game, BotDifficulty difficulty) {
        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        int dangerRadius = difficulty.dangerRadius;

        for (int i = -dangerRadius; i <= dangerRadius; i++) {
            for (int j = -dangerRadius; j <= dangerRadius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getMap().get(y).get(x);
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
        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        int veryDangerRadius = 2;

        for (int i = -veryDangerRadius; i <= veryDangerRadius; i++) {
            for (int j = -veryDangerRadius; j <= veryDangerRadius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getMap().get(y).get(x);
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
        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        int minDistance = Integer.MAX_VALUE;
        int radius = 5;

        for (int i = -radius; i <= radius; i++) {
            for (int j = -radius; j <= radius; j++) {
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

        return minDistance == Integer.MAX_VALUE ? 0 : minDistance;
    }

    // ============================================================
    // PHASE FINALE : OFFENSIVE
    // ============================================================

    /**
     * Attaque l'adversaire offensivement en phase finale (1v1).
     * Le bot pose des bombes pour coincer et suit l'ennemi.
     * Adaptation par difficulté : EASY pose partout, HARD stratégiquement.
     */
    private void attackAdversaryOffensively(Player player, Game game, BotDifficulty difficulty) {
        // Poser une bombe offensive (chance augmentée en phase finale)
        double bombChanceOffensive = switch (difficulty) {
            case EASY -> 0.75;   // 75% - Pose des bombes agressivement
            case MEDIUM -> 0.6;  // 60% - Pose régulièrement
            case HARD -> 0.4;    // 40% - Pose stratégiquement
        };

        if (player.getStockBombe() > 0 && random.nextDouble() < bombChanceOffensive) {
            player.setWantsToPutBomb(true);
        }

        // Se déplacer vers l'adversaire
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
     * Approche les murs pour les casser offensivement en phase finale.
     * Le bot casse les murs pour créer des voies vers l'adversaire.
     */
    private boolean approachWallsForBreaking(Player player, Game game, BotDifficulty difficulty) {
        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        int searchRadius = difficulty.visionRadius;

        // Chercher un mur dans le rayon de vision
        for (int i = -searchRadius; i <= searchRadius; i++) {
            for (int j = -searchRadius; j <= searchRadius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;

                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getMap().get(y).get(x);
                    if (cell.getContent() == Content.BREAKABLE_WALL) {
                        // Trouver le mur et s'en approcher, puis le casser
                        moveTowardCoordinate(player, game, x, y, i, j);

                        // Chance de poser une bombe pour casser le mur
                        double wallBreakChance = switch (difficulty) {
                            case EASY -> 0.8;    // 80% - Casse agressivement
                            case MEDIUM -> 0.65; // 65% - Casse régulièrement
                            case HARD -> 0.5;    // 50% - Casse stratégiquement
                        };

                        if (player.getStockBombe() > 0 && random.nextDouble() < wallBreakChance) {
                            player.setWantsToPutBomb(true);
                            return true;
                        }
                        return true; // Au moins on s'approche du mur
                    }
                }
            }
        }
        return false;
    }

    /**
     * Explore la carte agressivement pour trouver et traquer l'adversaire.
     * Utilise une probabilité adaptée à la difficulté.
     */
    private void exploreAggressivelyForAdversary(Player player, Game game, BotDifficulty difficulty) {
        double explorationChance = switch (difficulty) {
            case EASY -> 0.9;    // 90% - Cherche partout
            case MEDIUM -> 0.85; // 85% - Exploration active
            case HARD -> 0.75;   // 75% - Exploration calculée
        };

        if (random.nextDouble() < explorationChance) {
            String[] directions = {"N", "S", "E", "W"};
            String randomDirection = directions[random.nextInt(directions.length)];
            player.deplacer(randomDirection);
        }
    }

    // ============================================================
    // ÉVITE LES JOUEURS
    // ============================================================

    /**
     * Vérifie s'il y a un joueur à proximité.
     */
    private boolean isPlayerNearby(Player player, Game game, BotDifficulty difficulty) {
        int radius = difficulty.dangerRadius;

        // Chercher les autres joueurs dans la liste de la Game
        for (Player otherPlayer : game.getPlayers()) {
            // Ignorer le bot lui-même et les joueurs morts
            if (otherPlayer == player || otherPlayer.getState() == PlayerState.DYING) {
                continue;
            }

            // Calculer la distance jusqu'à cet autre joueur
            int dx = Math.abs(otherPlayer.getPosX() - player.getPosX());
            int dy = Math.abs(otherPlayer.getPosY() - player.getPosY());
            int distance = dx + dy; // Manhattan distance

            if (distance <= radius && distance > 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Évite un joueur en se dirigeant dans l'autre direction.
     */
    private void avoidPlayer(Player player, Game game, BotDifficulty difficulty) {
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
        int minDistance = Integer.MAX_VALUE;

        // Chercher le plus proche joueur dans la direction donnée
        for (Player otherPlayer : game.getPlayers()) {
            // Ignorer le bot lui-même et les joueurs morts
            if (otherPlayer == player || otherPlayer.getState() == PlayerState.DYING) {
                continue;
            }

            int dx = otherPlayer.getPosX() - player.getPosX();
            int dy = otherPlayer.getPosY() - player.getPosY();

            // Vérifier si le joueur est dans la direction demandée
            boolean inDirection = false;
            switch (direction) {
                case "N" -> inDirection = (dy > 0);      // Nord = augmenter Y
                case "S" -> inDirection = (dy < 0);      // Sud = diminuer Y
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
