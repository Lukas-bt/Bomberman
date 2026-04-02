package iut.Entites.AI;

import iut.Cell;
import iut.Content;
import iut.Game;
import iut.Entites.Player;
import iut.Entites.PlayerState;
import iut.Entites.Strategy;
import iut.BotDifficulty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Stratégie hybride : équilibre entre chasse du joueur et destruction de murs.
 * - Si un joueur est proche  → mode agressif (BFS vers le joueur + bombe)
 * - Si aucun joueur proche  → mode explorateur (casser des murs pour les powerups)
 * Tient compte de la difficulté pour ajuster le rayon de détection et la fréquence de bombe.
 */
public class QLearningStrategy implements Strategy {

    private final Random random = new Random();
    private String currentDirection = "S";
    private int holdCounter = 0;

    @Override
    public void execute(Player player, Game game) {
        if (game == null || game.getMap() == null) return;

        ArrayList<ArrayList<Cell>> map = game.getMap().getMap();
        int[] me = BotGridUtils.toGrid(game, player);
        if (!BotGridUtils.inBounds(map, me[0], me[1])) return;

        BotDifficulty difficulty = player.getBotDifficulty() != null
                ? player.getBotDifficulty() : BotDifficulty.MEDIUM;

        // Rayon de détection des ennemis selon difficulté
        int detectionRadius = switch (difficulty) {
            case EASY   -> 3;
            case MEDIUM -> 6;
            case HARD   -> 12;
        };

        Set<String> danger = BotGridUtils.computeDangerCells(game);

        // ── 1) Fuir si en danger ───────────────────────────────────────────────
        if (danger.contains(BotGridUtils.key(me[0], me[1]))) {
            int[] safe = findClosestSafeCell(map, me, danger);
            if (safe != null) {
                ArrayList<int[]> path = BotGridUtils.bfsPath(map, me, safe, null);
                if (path != null && path.size() > 1) {
                    String dir = BotGridUtils.directionFromTo(me, path.get(1));
                    if (dir != null) {
                        currentDirection = dir;
                        player.setDirection(currentDirection);
                        holdCounter = 0;
                        return;
                    }
                }
            }
        }

        // ── 2) Chercher le joueur/bot le plus proche ───────────────────────────
        Player nearest = BotGridUtils.findClosestOpponent(player, game);
        int distToNearest = nearest != null
                ? BotGridUtils.manhattan(me, BotGridUtils.toGrid(game, nearest))
                : Integer.MAX_VALUE;

        // ── 3) Mode agressif si le joueur est dans le rayon de détection ───────
        if (nearest != null && distToNearest <= detectionRadius) {
            int[] target = BotGridUtils.toGrid(game, nearest);
            ArrayList<int[]> path = BotGridUtils.bfsPath(map, me, target, danger);

            if (path != null && path.size() > 1) {
                String dir = BotGridUtils.directionFromTo(me, path.get(1));
                if (dir != null) {
                    currentDirection = dir;
                    player.setDirection(currentDirection);

                    // Poser une bombe seulement si on peut s'échapper
                    double bombChance = switch (difficulty) {
                        case EASY   -> 0.25;
                        case MEDIUM -> 0.40;
                        case HARD   -> 0.60;
                    };
                    if (distToNearest <= 2 && player.getStockBombe() > 0
                            && random.nextDouble() < bombChance) {
                        Set<String> postDanger = BotGridUtils.computePredictedBombDanger(
                                map, me, player.getBombRadius());
                        postDanger.addAll(danger);
                        int[] safe = findClosestSafeCell(map, me, postDanger);
                        if (safe != null) {
                            ArrayList<int[]> escapePath = BotGridUtils.bfsPath(map, me, safe, postDanger);
                            if (escapePath == null) escapePath = BotGridUtils.bfsPath(map, me, safe, null);
                            if (escapePath != null) {
                                player.setWantsToPutBomb(true);
                                currentDirection = BotGridUtils.directionFromTo(me, escapePath.get(1));
                                if (currentDirection == null) currentDirection = dir;
                            }
                        }
                    }
                    holdCounter = 0;
                    return;
                }
            }
        }

        // ── 4) Mode explorateur : aller vers un mur cassable ──────────────────
        holdCounter--;
        if (holdCounter <= 0 || !isWalkableDir(map, me, currentDirection)) {
            // Chercher mur cassable adjacent en priorité
            if (isAdjacentToBreakableWall(map, me) && player.getStockBombe() > 0) {
                Set<String> postDanger = BotGridUtils.computePredictedBombDanger(
                        map, me, player.getBombRadius());
                int[] safe = findClosestSafeCell(map, me, postDanger);
                if (safe != null) {
                    ArrayList<int[]> path = BotGridUtils.bfsPath(map, me, safe, postDanger);
                    if (path == null) path = BotGridUtils.bfsPath(map, me, safe, null);
                    if (path != null && path.size() > 1) {
                        String dir = BotGridUtils.directionFromTo(me, path.get(1));
                        if (dir != null) {
                            player.setWantsToPutBomb(true);
                            currentDirection = dir;
                            holdCounter = 0;
                        }
                    }
                }
                player.setDirection(currentDirection);
                return;
            }

            // Aller vers le mur cassable le plus proche
            int[] wallTarget = findNearestBreakableWall(map, me);
            if (wallTarget != null) {
                int[] approach = findWalkableAdjacentTo(map, wallTarget);
                if (approach != null) {
                    ArrayList<int[]> path = BotGridUtils.bfsPath(map, me, approach, danger);
                    if (path != null && path.size() > 1) {
                        String dir = BotGridUtils.directionFromTo(me, path.get(1));
                        if (dir != null) {
                            currentDirection = dir;
                            holdCounter = switch (difficulty) {
                                case EASY   -> 4;
                                case MEDIUM -> 3;
                                case HARD   -> 2;
                            };
                            player.setDirection(currentDirection);
                            return;
                        }
                    }
                }
            }

            // Fallback : direction aléatoire walkable
            List<String> dirs = new ArrayList<>(List.of("N", "S", "E", "W"));
            Collections.shuffle(dirs, random);
            for (String d : dirs) {
                if (isWalkableDir(map, me, d)) { currentDirection = d; break; }
            }
            holdCounter = 3;
        }

        player.setDirection(currentDirection);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private int[] findClosestSafeCell(ArrayList<ArrayList<Cell>> map, int[] from, Set<String> danger) {
        int[] best = null; int bestDist = Integer.MAX_VALUE;
        for (int y = 0; y < map.size(); y++)
            for (int x = 0; x < map.get(y).size(); x++) {
                if (!BotGridUtils.isWalkable(map, x, y)) continue;
                if (danger.contains(BotGridUtils.key(x, y))) continue;
                int d = BotGridUtils.manhattan(from, new int[]{x, y});
                if (d < bestDist) { bestDist = d; best = new int[]{x, y}; }
            }
        return best;
    }

    private int[] findNearestBreakableWall(ArrayList<ArrayList<Cell>> map, int[] from) {
        int[] best = null; int bestDist = Integer.MAX_VALUE;
        for (int y = 0; y < map.size(); y++)
            for (int x = 0; x < map.get(y).size(); x++) {
                if (map.get(y).get(x).getContent() != Content.BREAKABLE_WALL) continue;
                int d = BotGridUtils.manhattan(from, new int[]{x, y});
                if (d < bestDist) { bestDist = d; best = new int[]{x, y}; }
            }
        return best;
    }

    private int[] findWalkableAdjacentTo(ArrayList<ArrayList<Cell>> map, int[] cell) {
        int[][] dirs = {{0,-1},{0,1},{-1,0},{1,0}};
        for (int[] d : dirs) {
            int nx = cell[0]+d[0], ny = cell[1]+d[1];
            if (BotGridUtils.isWalkable(map, nx, ny)) return new int[]{nx, ny};
        }
        return null;
    }

    private boolean isAdjacentToBreakableWall(ArrayList<ArrayList<Cell>> map, int[] pos) {
        int[][] dirs = {{0,-1},{0,1},{-1,0},{1,0}};
        for (int[] d : dirs) {
            int nx = pos[0]+d[0], ny = pos[1]+d[1];
            if (BotGridUtils.inBounds(map, nx, ny) &&
                    map.get(ny).get(nx).getContent() == Content.BREAKABLE_WALL)
                return true;
        }
        return false;
    }

    private boolean isWalkableDir(ArrayList<ArrayList<Cell>> map, int[] pos, String dir) {
        int nx = pos[0], ny = pos[1];
        switch (dir) {
            case "N" -> ny--; case "S" -> ny++; case "W" -> nx--; case "E" -> nx++;
            default  -> { return false; }
        }
        if (!BotGridUtils.inBounds(map, nx, ny)) return false;
        Content c = map.get(ny).get(nx).getContent();
        return c != Content.WALL && c != Content.BREAKABLE_WALL && c != Content.BOMB;
    }
}
