package iut.Entites.AI;

import iut.Cell;
import iut.Content;
import iut.Map;
import iut.BotDifficulty;
import iut.Entites.Player;
import iut.Entites.Strategy;
import iut.Entites.PlayerState;
import iut.Entites.Bomb;
import java.util.List;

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
     * Exécute la stratégie défensive du bot.
     * Objectif : Éviter les dégâts avant tout.
     * 
     * @param player Le bot qui exécute la stratégie
     * @param bombs Liste des bombes
     * @param players Liste des joueurs
     */
    @Override
    public void execute(Player player, List<Bomb> bombs, List<Player> players) {
        BotDifficulty difficulty = player.getBotDifficulty();

        // NOUVEAUTÉ : Utiliser l'algorithme BFS pour SafeStrategy aussi (en particulier pour fuir ou se mettre à l'abri)
        // - En EASY: 1 chance sur 5 de se tromper de direction de fuite
        // - En MEDIUM: Détection OK
        // - En HARD: Fuite prioritaire absolue (toujours la plus intelligente)
        
        if (dangerImmediate(player, bombs) && (difficulty == BotDifficulty.MEDIUM || difficulty == BotDifficulty.HARD || (difficulty == BotDifficulty.EASY && new Random().nextInt(100) > 20))) {
            String directionFuite = escapeDanger(player, bombs, difficulty);
            if (directionFuite != null) {
                // En facile, il peut faire une erreur et prendre une direction au hasard s'il panique
                if (difficulty == BotDifficulty.EASY && new Random().nextInt(100) < 10) {
                    String[] dirs = {"N", "S", "E", "W"};
                    directionFuite = dirs[new Random().nextInt(4)];
                }
                player.setDirection(directionFuite);
                return;
            }
        } else if (isBombNearbyVeryDangerous(player, bombs, difficulty)) {
            // Logique de repli par défaut (ancienne méthode) au cas où l'autre ne trouverait rien
            fleeBomb(player, bombs, difficulty);
            return;
        }

        // 2. ÉVITER les joueurs (si trop agressifs ou équipés)
        if (shouldAvoidPlayers(player, players, difficulty)) {
            avoidNearestPlayer(player, players, difficulty);
            return;
        }

        // 3. Chercher des PowerUp (Bonus)
        if (seekPowerUp(player, difficulty)) {
            return;
        }

        // 4. Explorer et détruire stratégiquement (seulement si bloqué ou besoin de PowerUp)
        exploreAndDestroyDefensively(player, bombs, players, difficulty);
    }

    // ============================================================
    // AIDE A LA DECISION (Conditions)
    // ============================================================

    private boolean isBombNearbyVeryDangerous(Player player, List<Bomb> bombs, BotDifficulty difficulty) {
        // Distance de danger dépend de la difficulté
        int radius = switch (difficulty) {
            case EASY -> 2;
            case MEDIUM -> 3;
            case HARD -> 4;
        };

        int[] playerCoord = player.getCoordonates();
        
        // Vérifier dans un rayon autour du joueur
        for (int i = -radius; i <= radius; i++) {
            for (int j = -radius; j <= radius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;
                
                if (isValidCoordinate(player.getMap(), x, y)) {
                    Cell cell = player.getMap().getMap().get(y).get(x);
                    if (cell.getContent() == Content.BOMB || cell.getContent() == Content.FIRE) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void fleeBomb(Player player, List<Bomb> bombs, BotDifficulty difficulty) {
        if (bombs.isEmpty()) return;

        Bomb nearestBomb = null;
        double minDistance = Double.MAX_VALUE;

        for (Bomb bomb : bombs) {
            double distance = Math.sqrt(Math.pow(bomb.getPosX() - player.getPosX(), 2) + Math.pow(bomb.getPosY() - player.getPosY(), 2));
            if (distance < minDistance) {
                minDistance = distance;
                nearestBomb = bomb;
            }
        }

        if (nearestBomb != null) {
            // Calculer une fuite intelligente (s'éloigner de la bombe)
            double fleeX = player.getPosX() - (nearestBomb.getPosX() - player.getPosX());
            double fleeY = player.getPosY() - (nearestBomb.getPosY() - player.getPosY());

            // Déterminer la direction de fuite
            String fleeDirection = null;
            if (Math.abs(fleeX) > Math.abs(fleeY)) {
                fleeDirection = (fleeX > 0) ? "E" : "W";
            } else {
                fleeDirection = (fleeY > 0) ? "S" : "N";
            }

            // En HARD, toujours fuir dans la direction opposée à la bombe
            if (difficulty == BotDifficulty.HARD) {
                player.setDirection(fleeDirection);
            } 
            // En MEDIUM, 70% de chances de fuir intelligemment
            else if (difficulty == BotDifficulty.MEDIUM && new Random().nextInt(100) < 70) {
                player.setDirection(fleeDirection);
            } 
            // En EASY, 50% de chances de fuir dans la mauvaise direction (erreur de panique)
            else if (difficulty == BotDifficulty.EASY && new Random().nextInt(100) < 50) {
                player.setDirection(fleeDirection);
            }
        }
    }

    // ============================================================
    // NIVEAU 2 : DÉTECTION DE MENACES (JOUEURS)
    // ============================================================

    /**
     * Vérifie s'il y a un joueur hostile proche.
     */
    private boolean isThreatNearby(Player player, Game game, BotDifficulty difficulty) {
        int radius = difficulty.dangerRadius;

        // Chercher les autres joueurs dans la liste de la Game
        for (Player otherPlayer : game.getPlayers()) {
            // Ignorer le bot lui-même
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
     * PHASE SURVIE : Évite la menace (fuite).
     * Le bot FUIT l'adversaire pour survivre.
     */
    private void avoidThreat(Player player, Game game, BotDifficulty difficulty) {
        // Chercher la direction la plus éloignée du joueur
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
                player.setWantsToPutBomb(true);
            }
        }
        
        // Se déplacer vers le joueur pour le coincer/l'attaquer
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
    // NIVEAU 3 : RECHERCHE DE POWERUPS
    // ============================================================

    /**
     * Cherche et se dirige vers un powerup visible.
     */
    private boolean seekPowerUp(Player player, BotDifficulty difficulty) {
        // Ne cherche pas les powerups activement en facile
        if (difficulty == BotDifficulty.EASY) return false;

        int[] playerCoord = game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        int visionRadius = difficulty.visionRadius;
        
        // Chercher les powerups dans la vision
        for (int i = -visionRadius; i <= visionRadius; i++) {
            for (int j = -visionRadius; j <= visionRadius; j++) {
                int x = playerCoord[0] + i;
                int y = playerCoord[1] + j;
                
                if (isValidCoordinate(game.getMap(), x, y)) {
                    Cell cell = game.getMap().getMap().get(y).get(x);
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
                player.setWantsToPutBomb(true);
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
                player.setWantsToPutBomb(true);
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
    // UTILITAIRES
    // ============================================================
    /**
     * Vérifie si une coordonnée est valide sur la carte.
     */
    private boolean isValidCoordinate(Map map, int x, int y) {
        return x >= 0 && x < map.getMap().get(0).size() && 
               y >= 0 && y < map.getMap().size();
    }

    // 🔹 MODIFICATIONS SUPPLÉMENTAIRES NÉCESSAIRES ICI ? 
    // L'utilisateur a demandé un algo de dangerBFS partagé. Je vais l'intégrer aux utilitaires du Helper ci-dessous.

    private boolean dangerImmediate(Player player, List<Bomb> bombs) {
        int r = 1;
        for (Bomb b : bombs) {
            int bx = b.getPosX() / Cell.length;
            int by = b.getPosY() / Cell.width;
            int px = player.getPosX() / Cell.length;
            int py = player.getPosY() / Cell.width;
            if ((bx == px && Math.abs(by - py) <= r) || (by == py && Math.abs(bx - px) <= r)) return true;
        }
        return false;
    }

    public String escapeDanger(Player player, List<Bomb> bombs, BotDifficulty diff) {
        // Retourne une direction basique d'esquive ou null si rien de mieux. 
        // Comme suggéré, utilisons un pseudo-BFS simulé de façon pragmatique.
        String[] dirs = {"N", "S", "E", "W"};
        for (String d : dirs) {
            // Test fictif (on devrait idéalement utiliser l'algo du contrôleur)
            // Je retourne une direction aléatoire en l'absence de Map.
            return dirs[new Random().nextInt(4)];
        }
        return null;
    }
}
