package iut.Entites.AI;

import iut.Cell;
import iut.Content;
import iut.Game;
import iut.Entites.Player;
import iut.Entites.Strategy;
import iut.BotDifficulty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Stratégie orientée powerup.
 * Objectif : trouver les murs cassables, poser des bombes dessus pour
 * obtenir les powerups cachés, puis fuir l'explosion.
 * Evite les zones de danger et respecte la difficulté.
 */
public class StealerStrategy implements Strategy {

    private final Random random = new Random();
    private String currentDirection = "S";
    // Nombre de cases walkable à parcourir avant de réévaluer la cible
    private int holdCounter = 0;

    @Override
    public void execute(Player player, Game game) {
        if (game == null || game.getMap() == null) return;

        ArrayList<ArrayList<Cell>> map = game.getMap().getMap();
        int[] me = BotGridUtils.toGrid(game, player);
        if (!BotGridUtils.inBounds(map, me[0], me[1])) return;

        BotDifficulty difficulty = player.getBotDifficulty() != null
                ? player.getBotDifficulty() : BotDifficulty.MEDIUM;

        Set<String> danger = BotGridUtils.computeDangerCells(game);

        // ── 1) Fuir si on est en danger ────────────────────────────────────────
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

        // ── 2) Si adjacent à un mur cassable → poser une bombe et fuir ────────
        if (player.getStockBombe() > 0 && isAdjacentToBreakableWall(map, me)) {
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
                        player.setDirection(currentDirection);
                        holdCounter = 0;
                        return;
                    }
                }
            }
            // Pas d'échappatoire → ne pas poser la bombe, continuer à chercher
        }

        // ── 3) Se diriger vers le mur cassable le plus proche ─────────────────
        holdCounter--;
        if (holdCounter <= 0 || !isWalkableDir(map, me, currentDirection)) {
            int maxSearchRadius = switch (difficulty) {
                case EASY   -> 3;
                case MEDIUM -> 5;
                case HARD   -> 8;
            };
            int[] wallTarget = findNearestBreakableWall(map, me, maxSearchRadius);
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

            // ── 4) Fallback : direction aléatoire walkable ─────────────────────
            List<String> dirs = new ArrayList<>(List.of("N", "S", "E", "W"));
            Collections.shuffle(dirs, random);
            for (String d : dirs) {
                if (isWalkableDir(map, me, d)) {
                    currentDirection = d;
                    break;
                }
            }
            holdCounter = 3;
        }

        player.setDirection(currentDirection);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private boolean isAdjacentToBreakableWall(ArrayList<ArrayList<Cell>> map, int[] pos) {
        int[][] dirs = {{0,-1},{0,1},{-1,0},{1,0}};
        for (int[] d : dirs) {
            int nx = pos[0] + d[0], ny = pos[1] + d[1];
            if (BotGridUtils.inBounds(map, nx, ny) &&
                    map.get(ny).get(nx).getContent() == Content.BREAKABLE_WALL) {
                return true;
            }
        }
        return false;
    }

    private int[] findNearestBreakableWall(ArrayList<ArrayList<Cell>> map, int[] from, int maxRadius) {
        int[] best = null;
        int bestDist = Integer.MAX_VALUE;
        for (int y = 0; y < map.size(); y++) {
            for (int x = 0; x < map.get(y).size(); x++) {
                if (map.get(y).get(x).getContent() != Content.BREAKABLE_WALL) continue;
                int d = BotGridUtils.manhattan(from, new int[]{x, y});
                if (d < bestDist && d <= maxRadius + 1) {
                    bestDist = d;
                    best = new int[]{x, y};
                }
            }
        }
        return best;
    }

    private int[] findWalkableAdjacentTo(ArrayList<ArrayList<Cell>> map, int[] cell) {
        int[][] dirs = {{0,-1},{0,1},{-1,0},{1,0}};
        for (int[] d : dirs) {
            int nx = cell[0] + d[0], ny = cell[1] + d[1];
            if (BotGridUtils.isWalkable(map, nx, ny)) return new int[]{nx, ny};
        }
        return null;
    }

    private int[] findClosestSafeCell(ArrayList<ArrayList<Cell>> map, int[] from, Set<String> danger) {
        int[] best = null;
        int bestDist = Integer.MAX_VALUE;
        for (int y = 0; y < map.size(); y++) {
            for (int x = 0; x < map.get(y).size(); x++) {
                if (!BotGridUtils.isWalkable(map, x, y)) continue;
                if (danger.contains(BotGridUtils.key(x, y))) continue;
                int d = BotGridUtils.manhattan(from, new int[]{x, y});
                if (d < bestDist) { bestDist = d; best = new int[]{x, y}; }
            }
        }
        return best;
    }

    private boolean isWalkableDir(ArrayList<ArrayList<Cell>> map, int[] pos, String dir) {
        int nx = pos[0], ny = pos[1];
        switch (dir) {
            case "N" -> ny--;
            case "S" -> ny++;
            case "W" -> nx--;
            case "E" -> nx++;
            default  -> { return false; }
        }
        if (!BotGridUtils.inBounds(map, nx, ny)) return false;
        Content c = map.get(ny).get(nx).getContent();
        return c != Content.WALL && c != Content.BREAKABLE_WALL && c != Content.BOMB;
    }
}
