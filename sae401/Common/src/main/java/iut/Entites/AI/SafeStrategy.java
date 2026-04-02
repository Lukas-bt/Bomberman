package iut.Entites.AI;

import iut.Cell;
import iut.Content;
import iut.Game;
import iut.Entites.Player;
import iut.Entites.PlayerState;
import iut.Entites.Strategy;

import java.util.ArrayList;
import java.util.Set;

public class SafeStrategy implements Strategy {
    private static final long DECISION_INTERVAL_MS = 200;
    private static final int FLEE_PLAYER_RANGE = 5;
    private static final int RETREAT_AFTER_BOMB_TILES = 2;

    private long nextDecisionAt = 0L;
    private String currentDirection = "S";
    private ArrayList<int[]> currentPath = new ArrayList<>();
    private int pathIndex = 0;
    private boolean waitingPostBombRetreat = false;
    private final AggressiveStrategy aggressiveFallback = new AggressiveStrategy();

    @Override
    public void execute(Player player, Game game) {
        if (player == null || game == null || game.getMap() == null) {
            return;
        }

        if (countOpponentsAlive(player, game) <= 1) {
            aggressiveFallback.execute(player, game);
            return;
        }

        int[] me = BotGridUtils.toGrid(game, player);
        ArrayList<ArrayList<Cell>> map = game.getMap().getMap();
        if (!BotGridUtils.inBounds(map, me[0], me[1])) {
            return;
        }

        Set<String> danger = BotGridUtils.computeDangerCells(game);
        if (danger.contains(BotGridUtils.key(me[0], me[1]))) {
            replanEscape(me, map, danger);
            followPath(player, game);
            return;
        }

        long now = System.currentTimeMillis();
        if (now >= nextDecisionAt || pathInvalidated(map)) {
            decideSafeAction(player, game, me, map, danger);
            nextDecisionAt = now + DECISION_INTERVAL_MS;
        }

        followPath(player, game);
    }

    private void decideSafeAction(Player player, Game game, int[] me, ArrayList<ArrayList<Cell>> map, Set<String> danger) {
        if (waitingPostBombRetreat) {
            int[] retreatTarget = findSafeRetreatCell(map, me, danger, RETREAT_AFTER_BOMB_TILES);
            if (retreatTarget != null) {
                ArrayList<int[]> retreatPath = BotGridUtils.bfsPath(map, me, retreatTarget, danger);
                if (retreatPath != null) {
                    currentPath = retreatPath;
                    pathIndex = 1;
                    waitingPostBombRetreat = false;
                    return;
                }
            }
            waitingPostBombRetreat = false;
        }

        Player nearest = nearestOpponent(player, game);
        if (nearest != null) {
            int[] enemy = BotGridUtils.toGrid(game, nearest);
            int dist = BotGridUtils.manhattan(me, enemy);
            if (dist <= FLEE_PLAYER_RANGE) {
                int[] safest = findSafestCellAwayFromEnemies(player, game, me, map, danger);
                if (safest != null) {
                    ArrayList<int[]> fleePath = BotGridUtils.bfsPath(map, me, safest, danger);
                    if (fleePath != null) {
                        currentPath = fleePath;
                        pathIndex = 1;
                        return;
                    }
                }
            }
        }

        int[] safestGeneral = findClosestSafeCell(map, me, danger);
        if (safestGeneral != null) {
            ArrayList<int[]> safePath = BotGridUtils.bfsPath(map, me, safestGeneral, danger);
            if (safePath != null) {
                currentPath = safePath;
                pathIndex = 1;
                return;
            }
        }

        int[] adjacentWall = findAdjacentBreakableWall(map, me);
        if (adjacentWall != null && player.getStockBombe() > 0) {
            Set<String> postDanger = BotGridUtils.computePredictedBombDanger(map, me, player.getBombRadius());
            int[] retreat = findSafeRetreatCell(map, me, postDanger, RETREAT_AFTER_BOMB_TILES);
            if (retreat == null) retreat = findClosestSafeCell(map, me, postDanger);
            if (retreat != null) {
                // Essai chemin sans danger, sinon passage forcé
                ArrayList<int[]> retreatPath = BotGridUtils.bfsPath(map, me, retreat, postDanger);
                if (retreatPath == null) retreatPath = BotGridUtils.bfsPath(map, me, retreat, null);
                if (retreatPath != null) {
                    player.setWantsToPutBomb(true);
                    waitingPostBombRetreat = true;
                    currentPath = retreatPath;
                    pathIndex = 1;
                    return;
                }
            }
            // Pas d'échappatoire garantie → ne pas poser la bombe
        }

        int[] wall = findNearestBreakableWall(map, me);
        if (wall != null) {
            int[] approach = findWalkableAdjacentTo(map, wall);
            if (approach != null) {
                ArrayList<int[]> wallPath = BotGridUtils.bfsPath(map, me, approach, danger);
                if (wallPath != null) {
                    currentPath = wallPath;
                    pathIndex = 1;
                    return;
                }
            }
        }

        currentPath = new ArrayList<>();
        pathIndex = 0;
    }

    private void replanEscape(int[] me, ArrayList<ArrayList<Cell>> map, Set<String> danger) {
        int[] safe = findClosestSafeCell(map, me, danger);
        if (safe == null) return;
        ArrayList<int[]> path = BotGridUtils.bfsPath(map, me, safe, danger);
        if (path == null) path = BotGridUtils.bfsPath(map, me, safe, null); // couloir piégé
        if (path != null) {
            currentPath = path;
            pathIndex = 1;
        }
    }

    private int[] findSafestCellAwayFromEnemies(Player self, Game game, int[] me, ArrayList<ArrayList<Cell>> map, Set<String> danger) {
        ArrayList<int[]> candidates = new ArrayList<>();
        for (int y = 0; y < map.size(); y++) {
            for (int x = 0; x < map.get(y).size(); x++) {
                if (!BotGridUtils.isWalkable(map, x, y) || danger.contains(BotGridUtils.key(x, y))) {
                    continue;
                }
                candidates.add(new int[]{x, y});
            }
        }

        int[] best = null;
        int bestScore = Integer.MIN_VALUE;
        for (int[] c : candidates) {
            int nearestEnemyDist = Integer.MAX_VALUE;
            for (Player p : game.getPlayers()) {
                if (p == null || p == self || p.getState() == PlayerState.DEAD) {
                    continue;
                }
                int[] pc = BotGridUtils.toGrid(game, p);
                nearestEnemyDist = Math.min(nearestEnemyDist, BotGridUtils.manhattan(c, pc));
            }
            int myDist = BotGridUtils.manhattan(me, c);
            int score = nearestEnemyDist * 10 - myDist;
            if (score > bestScore) {
                bestScore = score;
                best = c;
            }
        }
        return best;
    }

    private int[] findClosestSafeCell(ArrayList<ArrayList<Cell>> map, int[] from, Set<String> danger) {
        int[] best = null;
        int bestDist = Integer.MAX_VALUE;
        for (int y = 0; y < map.size(); y++) {
            for (int x = 0; x < map.get(y).size(); x++) {
                if (!BotGridUtils.isWalkable(map, x, y) || danger.contains(BotGridUtils.key(x, y))) {
                    continue;
                }
                int d = BotGridUtils.manhattan(from, new int[]{x, y});
                if (d < bestDist) {
                    bestDist = d;
                    best = new int[]{x, y};
                }
            }
        }
        return best;
    }

    private int[] findSafeRetreatCell(ArrayList<ArrayList<Cell>> map, int[] from, Set<String> danger, int minDistance) {
        int[] best = null;
        int bestDist = Integer.MAX_VALUE;
        for (int y = 0; y < map.size(); y++) {
            for (int x = 0; x < map.get(y).size(); x++) {
                if (!BotGridUtils.isWalkable(map, x, y) || danger.contains(BotGridUtils.key(x, y))) {
                    continue;
                }
                int d = BotGridUtils.manhattan(from, new int[]{x, y});
                if (d >= minDistance && d < bestDist) {
                    bestDist = d;
                    best = new int[]{x, y};
                }
            }
        }
        return best;
    }

    private int[] findAdjacentBreakableWall(ArrayList<ArrayList<Cell>> map, int[] me) {
        int[][] dirs = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
        for (int[] d : dirs) {
            int nx = me[0] + d[0];
            int ny = me[1] + d[1];
            if (BotGridUtils.inBounds(map, nx, ny) && map.get(ny).get(nx).getContent() == Content.BREAKABLE_WALL) {
                return new int[]{nx, ny};
            }
        }
        return null;
    }

    private int[] findNearestBreakableWall(ArrayList<ArrayList<Cell>> map, int[] me) {
        int[] best = null;
        int bestDist = Integer.MAX_VALUE;
        for (int y = 0; y < map.size(); y++) {
            for (int x = 0; x < map.get(y).size(); x++) {
                if (map.get(y).get(x).getContent() != Content.BREAKABLE_WALL) {
                    continue;
                }
                int d = BotGridUtils.manhattan(me, new int[]{x, y});
                if (d < bestDist) {
                    bestDist = d;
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

    private Player nearestOpponent(Player self, Game game) {
        Player best = null;
        int[] me = BotGridUtils.toGrid(game, self);
        int bestDist = Integer.MAX_VALUE;
        for (Player p : game.getPlayers()) {
            if (p == null || p == self || p.getState() == PlayerState.DEAD) {
                continue;
            }
            int[] pc = BotGridUtils.toGrid(game, p);
            int d = BotGridUtils.manhattan(me, pc);
            if (d < bestDist) {
                bestDist = d;
                best = p;
            }
        }
        return best;
    }

    private int countOpponentsAlive(Player self, Game game) {
        int count = 0;
        for (Player p : game.getPlayers()) {
            if (p != null && p != self && p.getState() != PlayerState.DEAD) {
                count++;
            }
        }
        return count;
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
}

