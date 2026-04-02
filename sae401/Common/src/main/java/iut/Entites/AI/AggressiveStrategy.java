package iut.Entites.AI;

import iut.Cell;
import iut.Content;
import iut.Game;
import iut.Entites.Player;
import iut.Entites.PlayerState;
import iut.Entites.Strategy;

import java.util.ArrayList;
import java.util.Set;

public class AggressiveStrategy implements Strategy {
    private static final long DECISION_INTERVAL_MS = 200;
    private static final int BOMB_ATTACK_DISTANCE = 1; // confirmé: adjacent Manhattan

    private long nextDecisionAt = 0L;
    private String currentDirection = "S";
    private ArrayList<int[]> currentPath = new ArrayList<>();
    private int pathIndex = 0;
    private int[] targetCell = null;

    @Override
    public void execute(Player player, Game game) {
        if (player == null || game == null || game.getMap() == null) {
            return;
        }

        int[] me = BotGridUtils.toGrid(game, player);
        ArrayList<ArrayList<Cell>> map = game.getMap().getMap();
        if (!BotGridUtils.inBounds(map, me[0], me[1])) {
            return;
        }

        Set<String> danger = BotGridUtils.computeDangerCells(game);
        if (danger.contains(BotGridUtils.key(me[0], me[1]))) {
            replanEscape(player, game, me, danger);
            followPath(player, game);
            return;
        }

        long now = System.currentTimeMillis();
        if (now >= nextDecisionAt || pathInvalidated(map) || targetChanged(player, game, me)) {
            decideDeterministicAction(player, game, me, danger);
            nextDecisionAt = now + DECISION_INTERVAL_MS;
        }

        followPath(player, game);
    }

    private void decideDeterministicAction(Player player, Game game, int[] me, Set<String> danger) {
        Player closest = BotGridUtils.findClosestOpponent(player, game);
        if (closest == null) {
            currentPath = new ArrayList<>();
            pathIndex = 0;
            return;
        }

        int[] enemyCell = BotGridUtils.toGrid(game, closest);
        targetCell = enemyCell;
        ArrayList<ArrayList<Cell>> map = game.getMap().getMap();

        // 1) attaque si chemin sans casse-mur existe
        ArrayList<int[]> directPath = BotGridUtils.bfsPath(map, me, enemyCell, danger);
        if (directPath != null) {
            currentPath = directPath;
            pathIndex = 1;
            if (BotGridUtils.manhattan(me, enemyCell) == BOMB_ATTACK_DISTANCE && player.getStockBombe() > 0) {
                // Ne poser la bombe QUE si une échappatoire est garantie
                Set<String> postBombDanger = BotGridUtils.computePredictedBombDanger(map, me, player.getBombRadius());
                ArrayList<int[]> escPath = buildEscapePath(me, map, postBombDanger);
                if (escPath != null) {
                    player.setWantsToPutBomb(true);
                    currentPath = escPath;
                    pathIndex = 1;
                    targetCell = escPath.get(escPath.size() - 1);
                }
                // Sinon on n'expllose pas : on continue à avancer vers l'ennemi
            }
            return;
        }

        // 2) sinon casser un mur orienté vers la cible
        int[] wall = findBestBreakableWallTowardTarget(map, me, enemyCell);
        if (wall == null) {
            currentPath = new ArrayList<>();
            pathIndex = 0;
            return;
        }

        if (BotGridUtils.manhattan(me, wall) == 1) {
            if (player.getStockBombe() > 0) {
                Set<String> postBombDanger = BotGridUtils.computePredictedBombDanger(map, me, player.getBombRadius());
                ArrayList<int[]> escPath = buildEscapePath(me, map, postBombDanger);
                if (escPath != null) {
                    player.setWantsToPutBomb(true);
                    currentPath = escPath;
                    pathIndex = 1;
                    targetCell = escPath.get(escPath.size() - 1);
                }
            }
            return;
        }

        int[] adjacent = findWalkableAdjacentTo(map, wall);
        if (adjacent != null) {
            ArrayList<int[]> wallPath = BotGridUtils.bfsPath(map, me, adjacent, danger);
            if (wallPath != null) {
                currentPath = wallPath;
                pathIndex = 1;
                return;
            }
        }

        currentPath = new ArrayList<>();
        pathIndex = 0;
    }

    private void replanEscape(Player player, Game game, int[] me, Set<String> danger) {
        ArrayList<ArrayList<Cell>> map = game.getMap().getMap();
        ArrayList<int[]> path = buildEscapePath(me, map, danger);
        if (path != null) {
            currentPath = path;
            pathIndex = 1;
            targetCell = path.get(path.size() - 1);
        }
    }

    private void replanToSafeCell(int[] me, ArrayList<ArrayList<Cell>> map, Set<String> dangerAfterBomb) {
        ArrayList<int[]> path = buildEscapePath(me, map, dangerAfterBomb);
        if (path != null) {
            currentPath = path;
            pathIndex = 1;
            targetCell = path.get(path.size() - 1);
        }
    }

    /**
     * Construit un chemin de fuite vers la cellule sûre la plus proche.
     * 1er essai : BFS en évitant les cellules de danger (chemin sans risque).
     * 2e essai  : BFS sans contrainte (passage en urgence à travers le blast si nécessaire).
     * Retourne null si le bot est complètement cerné.
     */
    private ArrayList<int[]> buildEscapePath(int[] me, ArrayList<ArrayList<Cell>> map, Set<String> danger) {
        int[] safe = findClosestSafeCell(map, me, danger);
        if (safe == null) return null;
        // Tentative sans risque
        ArrayList<int[]> path = BotGridUtils.bfsPath(map, me, safe, danger);
        if (path != null) return path;
        // Couloir piégé : passer à travers le blast vaut mieux que rester sur place
        return BotGridUtils.bfsPath(map, me, safe, null);
    }

    private int[] findClosestSafeCell(ArrayList<ArrayList<Cell>> map, int[] from, Set<String> danger) {
        ArrayList<int[]> cells = new ArrayList<>();
        for (int y = 0; y < map.size(); y++) {
            for (int x = 0; x < map.get(y).size(); x++) {
                if (!BotGridUtils.isWalkable(map, x, y)) {
                    continue;
                }
                if (danger.contains(BotGridUtils.key(x, y))) {
                    continue;
                }
                cells.add(new int[]{x, y});
            }
        }

        int[] best = null;
        int bestDist = Integer.MAX_VALUE;
        for (int[] c : cells) {
            int d = BotGridUtils.manhattan(from, c);
            if (d < bestDist) {
                bestDist = d;
                best = c;
            }
        }
        return best;
    }

    private int[] findBestBreakableWallTowardTarget(ArrayList<ArrayList<Cell>> map, int[] from, int[] target) {
        int[] best = null;
        int bestScore = Integer.MIN_VALUE;

        for (int y = 0; y < map.size(); y++) {
            for (int x = 0; x < map.get(y).size(); x++) {
                if (map.get(y).get(x).getContent() != Content.BREAKABLE_WALL) {
                    continue;
                }
                if (findWalkableAdjacentTo(map, new int[]{x, y}) == null) {
                    continue;
                }
                int score = -BotGridUtils.manhattan(from, new int[]{x, y})
                    - BotGridUtils.manhattan(new int[]{x, y}, target);
                if (score > bestScore) {
                    bestScore = score;
                    best = new int[]{x, y};
                }
            }
        }
        return best;
    }

    private int[] findWalkableAdjacentTo(ArrayList<ArrayList<Cell>> map, int[] cell) {
        int[][] dirs = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
        for (int[] d : dirs) {
            int nx = cell[0] + d[0];
            int ny = cell[1] + d[1];
            if (BotGridUtils.isWalkable(map, nx, ny)) {
                return new int[]{nx, ny};
            }
        }
        return null;
    }

    private void followPath(Player player, Game game) {
        int[] me = BotGridUtils.toGrid(game, player);
        if (!BotGridUtils.isCentered(player, me)) {
            player.setDirection(currentDirection);
            return;
        }

        if (currentPath == null || pathIndex >= currentPath.size()) {
            player.setDirection(currentDirection);
            return;
        }

        int[] next = currentPath.get(pathIndex);
        if (me[0] == next[0] && me[1] == next[1]) {
            pathIndex++;
            if (pathIndex >= currentPath.size()) {
                player.setDirection(currentDirection);
                return;
            }
            next = currentPath.get(pathIndex);
        }

        String dir = BotGridUtils.directionFromTo(me, next);
        if (dir != null) {
            currentDirection = dir;
        }
        player.setDirection(currentDirection);
    }

    private boolean pathInvalidated(ArrayList<ArrayList<Cell>> map) {
        if (currentPath == null || pathIndex >= currentPath.size()) {
            return true;
        }
        for (int i = pathIndex; i < currentPath.size(); i++) {
            int[] c = currentPath.get(i);
            if (!BotGridUtils.isWalkable(map, c[0], c[1])) {
                return true;
            }
        }
        return false;
    }

    private boolean targetChanged(Player self, Game game, int[] me) {
        if (targetCell == null) {
            return true;
        }
        Player nearest = null;
        int best = Integer.MAX_VALUE;
        for (Player p : game.getPlayers()) {
            if (p == null || p == self || p.getState() == PlayerState.DEAD) {
                continue;
            }
            int[] c = BotGridUtils.toGrid(game, p);
            int d = BotGridUtils.manhattan(me, c);
            if (d < best) {
                best = d;
                nearest = p;
            }
        }
        if (nearest == null) {
            return false;
        }
        int[] nearestCell = BotGridUtils.toGrid(game, nearest);
        return !(nearestCell[0] == targetCell[0] && nearestCell[1] == targetCell[1]);
    }
}

