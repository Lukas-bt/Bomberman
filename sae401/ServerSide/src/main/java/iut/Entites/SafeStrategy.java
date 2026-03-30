package iut.Entites;

import java.util.Random;

/**
 * Stratégie défensive pour un bot Bomberman.
 * Utilise un arbre décisionnel adapté au niveau de difficulté.
 * Priorités : Fuir > Éviter menaces > Chercher powerups > Explorer
 * 
 * Niveaux de difficulté :
 * - EASY : Vision réduite, réaction lente, peu de stratégie
 * - MEDIUM : Vision normale, réaction normale, bonne stratégie
 * - HARD : Vision large, réaction rapide, stratégie avancée
 */
public class SafeStrategy implements Strategy {

    private Random random = new Random();

    /**
     * Exécute la stratégie du bot Safe adaptée à la difficulté.
     * Arbre décisionnel principal.
     * 
     * Objectif : Survivre à tout prix jusqu'à être seul avec un adversaire,
     * puis passer en mode agressif.
     */
    @Override
    public void execute(Player player, Game game) {
        BotDifficulty difficulty = player.getBotDifficulty();
        int alivePlayerCount = game.numberPlayer();

        // ============================================================
        // PHASE 1 : SURVIE (plus de 2 joueurs vivants)
        // ============================================================
        if (alivePlayerCount > 2) {
            executeSurvivalPhase(player, game, difficulty);
        }
        // ============================================================
        // PHASE 2 : AFFRONTEMENT (2 joueurs vivants seulement)
        // ============================================================
        else if (alivePlayerCount == 2) {
            executeAggressivePhase(player, game, difficulty);
        }
    }

    /**
     * Phase de survie : Priorité absolue = SURVIVRE
     * Hiérarchie des actions :
     * 1. FUIR les bombes
     * 2. ÉVITER les joueurs
     * 3. Chercher les powerups (augmentent chances de survie)
     * 4. Explorer prudemment
     */
    private void executeSurvivalPhase(Player player, Game game, BotDifficulty difficulty) {
        // 1. PRIORITÉ 1 : Y a-t-il une menace immédiate (bombe/feu) ?
        if (isBombNearby(player, game, difficulty)) {
            fleeBomb(player, game, difficulty);
            return;
        }

        // 2. PRIORITÉ 2 : Y a-t-il un joueur hostile proche ?
        if (isThreatNearby(player, game, difficulty)) {
            avoidThreat(player, game, difficulty);  // Fuite, pas affrontement
            return;
        }

        // 3. PRIORITÉ 3 : Y a-t-il un powerup visible (améliore la survie) ?
        if (seekPowerUp(player, game, difficulty)) {
            return;
        }

        // 4. PRIORITÉ 4 : Exploration/destruction prudente
        exploreAndDestroySafely(player, game, difficulty);
    }

    /**
     * Phase agressive : Affrontement 1v1 contre le dernier joueur
     * Hiérarchie des actions :
     * 1. FUIR les bombes (même principe)
     * 2. ATTAQUER le joueur
     * 3. Chercher les powerups
     * 4. Poser des bombes stratégiquement
     */
    private void executeAggressivePhase(Player player, Game game, BotDifficulty difficulty) {
        // 1. Y a-t-il une bombe/feu dangereuse ?
        if (isBombNearby(player, game, difficulty)) {
            fleeBomb(player, game, difficulty);
            return;
        }

        // 2. Y a-t-il l'adversaire à proximité ? PASSER À L'ATTAQUE !
        if (isThreatNearby(player, game, difficulty)) {
            attackThreat(player, game, difficulty);  // Attaque agressive
            return;
        }

        // 3. Chercher les powerups pour dominer
        if (seekPowerUp(player, game, difficulty)) {
            return;
        }

        // 4. Explorer et casser les murs pour trouver l'adversaire
        exploreAndDestroy(player, game, difficulty);
    }

    // ============================================================
    // NIVEAU 1 : DÉTECTION DE BOMBES
    // ============================================================

    /**
     * Vérifie s'il y a une bombe dangereuse à proximité.
     */
    private boolean isBombNearby(Player player, Game game, BotDifficulty difficulty) {
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        int radius = difficulty.dangerRadius;
        
        // Vérifier dans un rayon autour du joueur
        for (int i = -radius; i <= radius; i++) {
            for (int j = -radius; j <= radius; j++) {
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
     * Fuit les bombes en trouvant un chemin sûr.
     */
    private void fleeBomb(Player player, Game game, BotDifficulty difficulty) {
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        
        // Chercher la direction la plus sûre
        String[] directions = {"N", "S", "E", "W"};
        int maxDistance = -1;
        String bestDirection = null;

        for (String dir : directions) {
            int distance = calculateDistanceToBomb(player, game, dir, difficulty);
            if (distance > maxDistance) {
                maxDistance = distance;
                bestDirection = dir;
            }
        }

        // EASY : réaction moins rapide
        if (difficulty == BotDifficulty.EASY && random.nextDouble() < 0.3) {
            bestDirection = null;
        }

        if (bestDirection != null && player.getStockBombe() > 0) {
            player.deplacer(bestDirection);
        }
    }

    /**
     * Calcule la distance jusqu'à la bombe la plus proche dans une direction.
     */
    private int calculateDistanceToBomb(Player player, Game game, String direction, BotDifficulty difficulty) {
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        int minDistance = Integer.MAX_VALUE;
        int radius = difficulty.dangerRadius;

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
    // NIVEAU 2 : DÉTECTION DE MENACES (JOUEURS)
    // ============================================================

    /**
     * Vérifie s'il y a un joueur hostile nearby.
     */
    private boolean isThreatNearby(Player player, Game game, BotDifficulty difficulty) {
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
     * PHASE SURVIE : Évite la menace (fuite).
     * Le bot FUIT l'adversaire pour survivre.
     */
    private void avoidThreat(Player player, Game game, BotDifficulty difficulty) {
        // Chercher la direction la plus éloignée du joueur
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        
        String[] directions = {"N", "S", "E", "W"};
        int maxDistance = -1;
        String bestDirection = null;

        for (String dir : directions) {
            int distance = calculateDistanceToPlayer(player, game, dir);
            if (distance > maxDistance) {
                maxDistance = distance;
                bestDirection = dir;
            }
        }

        // S'éloigner de l'adversaire
        if (bestDirection != null) {
            player.deplacer(bestDirection);
        }
    }

    /**
     * PHASE AGRESSIVE : Attaque la menace (offensive).
     * Le bot ATTAQUE l'adversaire et pose des bombes.
     */
    private void attackThreat(Player player, Game game, BotDifficulty difficulty) {
        // Poser une bombe offensif (chance augmentée en mode agressif)
        if (player.getStockBombe() > 0) {
            double attackChance = Math.min(1.0, difficulty.aggressiveness + 0.3); // +30% en mode agressif
            if (random.nextDouble() < attackChance) {
                player.putBomb();
            }
        }
        
        // Se déplacer vers le joueur pour le coincer/l'attaquer
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        
        String[] directions = {"N", "S", "E", "W"};
        int minDistance = Integer.MAX_VALUE;
        String bestDirection = null;

        // Chercher la direction la plus proche du joueur
        for (String dir : directions) {
            int distance = calculateDistanceToPlayer(player, game, dir);
            if (distance < minDistance && distance > 0) {
                minDistance = distance;
                bestDirection = dir;
            }
        }

        // Avancer vers l'adversaire
        if (bestDirection != null) {
            player.deplacer(bestDirection);
        }
    }

    /**
     * Calcule la distance jusqu'au joueur le plus proche dans une direction.
     */
    private int calculateDistanceToPlayer(Player player, Game game, String direction) {
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        int minDistance = Integer.MAX_VALUE;
        int searchRadius = 10; // Chercher dans un rayon 10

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
     * Gère la présence d'une menace : se cache ou pose une bombe.
     * DÉPRÉCIÉ - Remplacé par avoidThreat() et attackThreat()
     */
    @Deprecated
    private void handleThreat(Player player, Game game, BotDifficulty difficulty) {
        // Stratégie : poser une bombe pour se protéger (chance basée sur agressiveness)
        if (player.getStockBombe() > 0 && random.nextDouble() < difficulty.aggressiveness) {
            player.putBomb();
        }
        
        // Puis s'éloigner
        String[] directions = {"N", "S", "E", "W"};
        String safeDirection = findSafeDirection(player, game, directions, difficulty);
        
        if (safeDirection != null) {
            player.deplacer(safeDirection);
        }
    }

    // ============================================================
    // NIVEAU 3 : RECHERCHE DE POWERUPS
    // ============================================================

    /**
     * Cherche et se dirige vers un powerup visible.
     */
    private boolean seekPowerUp(Player player, Game game, BotDifficulty difficulty) {
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        int visionRadius = difficulty.visionRadius;
        
        // Chercher les powerups dans la vision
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
            // Priorité au mouvement horizontal
            if (deltaX > 0) player.deplacer("E");
            else player.deplacer("W");
        } else {
            // Priorité au mouvement vertical
            if (deltaY > 0) player.deplacer("S");
            else player.deplacer("N");
        }
    }

    // ============================================================
    // NIVEAU 4 : EXPLORATION ET DESTRUCTION
    // ============================================================

    /**
     * Explore la carte et casse les murs breakables.
     * Adaptation à la difficulté : HARD casse plus de murs, EASY moins.
     */
    private void exploreAndDestroy(Player player, Game game, BotDifficulty difficulty) {
        // Chercher un mur proche à casser
        double wallBreakChance = switch (difficulty) {
            case EASY -> 0.3;    // 30% de chance
            case MEDIUM -> 0.6;  // 60% de chance
            case HARD -> 0.85;   // 85% de chance
        };

        if (canBreakWallNearby(player, game) && random.nextDouble() < wallBreakChance) {
            if (player.getStockBombe() > 0) {
                player.putBomb();
            }
        }

        // Sinon, se déplacer aléatoirement (moins souvent en EASY)
        double movementChance = switch (difficulty) {
            case EASY -> 0.6;    // 60% de chance
            case MEDIUM -> 0.8;  // 80% de chance
            case HARD -> 0.95;   // 95% de chance
        };

        if (random.nextDouble() < movementChance) {
            String[] directions = {"N", "S", "E", "W"};
            String randomDirection = directions[random.nextInt(directions.length)];
            player.deplacer(randomDirection);
        }
    }

    /**
     * PHASE SURVIE : Explore prudemment et détruit les murs.
     * Moins agressif que exploreAndDestroy (sauve les bombes pour la fuite).
     */
    private void exploreAndDestroySafely(Player player, Game game, BotDifficulty difficulty) {
        // En phase de survie, casser moins de murs (garde les bombes pour fuir)
        double safeWallBreakChance = switch (difficulty) {
            case EASY -> 0.15;    // 15% de chance (conservation)
            case MEDIUM -> 0.35;  // 35% de chance
            case HARD -> 0.5;     // 50% de chance
        };

        if (canBreakWallNearby(player, game) && random.nextDouble() < safeWallBreakChance) {
            if (player.getStockBombe() > 0) {
                player.putBomb();
            }
        }

        // Se déplacer pour chercher des powerups ou des zones sûres
        double safeMovementChance = switch (difficulty) {
            case EASY -> 0.5;     // 50% de chance
            case MEDIUM -> 0.7;   // 70% de chance
            case HARD -> 0.85;    // 85% de chance
        };

        if (random.nextDouble() < safeMovementChance) {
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
     * Trouve une direction sûre (sans bombe/feu).
     */
    private String findSafeDirection(Player player, Game game, String[] directions, BotDifficulty difficulty) {
        for (String dir : directions) {
            if (isDirectionSafe(player, game, dir, difficulty)) {
                return dir;
            }
        }
        return null;
    }

    /**
     * Vérifie si une direction est sûre (pas de danger).
     */
    private boolean isDirectionSafe(Player player, Game game, String direction, BotDifficulty difficulty) {
        // EASY : peu prudent, HARD : très prudent
        double caution = switch (difficulty) {
            case EASY -> 0.3;
            case MEDIUM -> 0.6;
            case HARD -> 0.9;
        };

        // Vérifier s'il n'y a pas de bombe/feu dans cette direction
        Integer[] playerCoord = game.getMap().getCoordonateByPixel(player.getPosX(), player.getPosY());
        
        for (int i = 0; i < 3; i++) {
            int x = playerCoord[0];
            int y = playerCoord[1];
            
            switch (direction) {
                case "N" -> y -= i;
                case "S" -> y += i;
                case "E" -> x += i;
                case "W" -> x -= i;
            }
            
            if (isValidCoordinate(game.getMap(), x, y)) {
                Cell cell = game.getMap().getCellByCoordonate(x, y);
                if (cell.getContent() == Content.BOMB || cell.getContent() == Content.FIRE) {
                    return random.nextDouble() > caution; // Moins cautieux en EASY
                }
            }
        }
        return true;
    }

    /**
     * Vérifie si une coordonnée est valide sur la carte.
     */
    private boolean isValidCoordinate(Map map, int x, int y) {
        return x >= 0 && x < map.getMap().get(0).size() && 
               y >= 0 && y < map.getMap().size();
    }
}
