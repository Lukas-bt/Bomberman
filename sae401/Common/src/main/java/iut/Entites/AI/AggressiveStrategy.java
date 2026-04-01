package iut.Entites.AI;

import iut.BotDifficulty;
import iut.Cell;
import iut.Content;
import iut.Game;
import iut.Entites.Bomb;
import iut.Entites.Player;
import iut.Entites.PlayerState;
import iut.Entites.Strategy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

public class AggressiveStrategy implements Strategy {
    private int decisionCooldown = 0;
    private String currentDirection = "N";

    @Override
    public void execute(Player player, Game game) {
        if (game == null || player == null) {
            return;
        }

        BotDifficulty difficulty = player.getBotDifficulty();
        if (difficulty == null) {
            difficulty = BotDifficulty.MEDIUM;
        }

        Player target = findNearestLivingTarget(player, game);
        if (target == null) {
            return;
        }

        boolean inBombDanger = isInBombDanger(player, game.getBombs(), difficulty, game);
        if (inBombDanger) {
            String escapeDir = findEscapeDirection(player, game);
            if (escapeDir != null) {
                currentDirection = escapeDir;
                player.setDirection(escapeDir);
            }
            return;
        }

        if (decisionCooldown > 0) {
            decisionCooldown--;
            player.setDirection(currentDirection);
        } else {
            ArrayList<int[]> path = shortestPath(player, target, game, true);
            if (path != null && path.size() >= 2) {
                String dir = directionBetween(path.get(0), path.get(1));
                if (dir != null) {
                    currentDirection = dir;
                    player.setDirection(dir);
                }
            }
            decisionCooldown = switch (difficulty) {
                case EASY -> 4;
                case MEDIUM -> 2;
                case HARD -> 1;
            };
        }

        if (player.getStockBombe() <= 0) {
            return;
        }

        if (shouldPlaceBombToKill(player, target, game) || shouldPlaceBombToOpenPath(player, target, game) || shouldPressureTarget(player, target, game)) {
            if (hasEscapeAfterBomb(player, game)) {
                player.setWantsToPutBomb(true);
            }
        }
    }

    private Player findNearestLivingTarget(Player me, Game game) {
        Player nearest = null;
        int best = Integer.MAX_VALUE;
        int[] meCell = toCell(me);
        if (meCell == null) {
            return null;
        }

        for (Player other : game.getPlayers()) {
            if (other == me || other.getState() == PlayerState.DEAD) {
                continue;
            }
            int[] oc = toCell(other);
            if (oc == null) {
                continue;
            }
            int d = manhattan(meCell, oc);
            if (d < best) {
                best = d;
                nearest = other;
            }
        }
        return nearest;
    }

    private boolean shouldPlaceBombToKill(Player me, Player target, Game game) {
        int[] meCell = toCell(me);
        int[] tgCell = toCell(target);
        if (meCell == null || tgCell == null) {
            return false;
        }
        int radius = 1;

        if (meCell[0] == tgCell[0]) {
            int dist = Math.abs(meCell[1] - tgCell[1]);
            if (dist <= radius && isLineClear(game, meCell[0], meCell[1], tgCell[0], tgCell[1])) {
                return true;
            }
        }
        if (meCell[1] == tgCell[1]) {
            int dist = Math.abs(meCell[0] - tgCell[0]);
            if (dist <= radius && isLineClear(game, meCell[0], meCell[1], tgCell[0], tgCell[1])) {
                return true;
            }
        }
        return false;
    }

    private boolean shouldPlaceBombToOpenPath(Player me, Player target, Game game) {
        ArrayList<int[]> path = shortestPath(me, target, game, false);
        if (path == null || path.size() < 2) {
            return false;
        }

        int[] start = path.get(0);
        int[] next = path.get(1);
        Cell c = game.getMap().getMap().get(next[1]).get(next[0]);

        return isBreakable(c.getContent()) && manhattan(start, next) == 1;
    }

    private boolean shouldPressureTarget(Player me, Player target, Game game) {
        int[] meCell = toCell(me);
        int[] tgCell = toCell(target);
        if (meCell == null || tgCell == null) {
            return false;
        }

        int dist = manhattan(meCell, tgCell);
        if (dist > 4) {
            return false;
        }

        // Si on est proche et dans un couloir (même axe), on force plus facilement la bombe.
        return meCell[0] == tgCell[0] || meCell[1] == tgCell[1];
    }

    private boolean hasEscapeAfterBomb(Player me, Game game) {
        int[] start = toCell(me);
        if (start == null) {
            return false;
        }
        boolean[][] visited = new boolean[height(game)][width(game)];
        Deque<int[]> q = new ArrayDeque<>();
        q.add(start);
        visited[start[1]][start[0]] = true;

        while (!q.isEmpty()) {
            int[] cur = q.poll();
            int distFromBomb = manhattan(start, cur);
            if (distFromBomb >= 2 && isWalkableForBot(game, cur[0], cur[1])) {
                return true;
            }
            for (int[] n : neighbors(cur[0], cur[1])) {
                if (!inBounds(game, n[0], n[1]) || visited[n[1]][n[0]]) {
                    continue;
                }
                if (!isWalkableForBot(game, n[0], n[1])) {
                    continue;
                }
                visited[n[1]][n[0]] = true;
                q.add(n);
            }
        }
        return false;
    }

    private String findEscapeDirection(Player me, Game game) {
        int[] start = toCell(me);
        if (start == null) {
            return null;
        }
        String bestDir = null;
        int bestScore = Integer.MIN_VALUE;

        for (int[] n : neighbors(start[0], start[1])) {
            if (!inBounds(game, n[0], n[1]) || !isWalkableForBot(game, n[0], n[1])) {
                continue;
            }

            int score = minBombDistance(n[0], n[1], game.getBombs(), game) * 10;
            if (isThreatenedByPlayers(n[0], n[1], me, game)) {
                score -= 20;
            }

            if (score > bestScore) {
                bestScore = score;
                bestDir = directionBetween(start, n);
            }
        }
        return bestDir;
    }

    private boolean isInBombDanger(Player me, ArrayList<Bomb> bombs, BotDifficulty difficulty, Game game) {
        int[] meCell = toCell(me);
        for (Bomb b : bombs) {
            int[] bc = toCell(b.getPosX(), b.getPosY(), game);
            if (bc == null) {
                continue;
            }
            int bx = bc[0];
            int by = bc[1];
            int r = Math.max(1, difficulty.dangerRadius / 2);

            if (meCell[0] == bx && Math.abs(meCell[1] - by) <= r) {
                return true;
            }
            if (meCell[1] == by && Math.abs(meCell[0] - bx) <= r) {
                return true;
            }
        }
        return false;
    }

    private ArrayList<int[]> shortestPath(Player me, Player target, Game game, boolean allowBreakableAsPassable) {
        int[] start = toCell(me);
        int[] goal = toCell(target);
        if (start == null || goal == null) {
            return null;
        }
        int w = width(game);
        int h = height(game);

        boolean[][] visited = new boolean[h][w];
        int[][][] parent = new int[h][w][2];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                parent[y][x][0] = -1;
                parent[y][x][1] = -1;
            }
        }

        Deque<int[]> q = new ArrayDeque<>();
        q.add(start);
        visited[start[1]][start[0]] = true;

        while (!q.isEmpty()) {
            int[] cur = q.poll();
            if (cur[0] == goal[0] && cur[1] == goal[1]) {
                return rebuildPath(parent, start, goal);
            }

            for (int[] n : neighbors(cur[0], cur[1])) {
                if (!inBounds(game, n[0], n[1]) || visited[n[1]][n[0]]) {
                    continue;
                }
                Content c = game.getMap().getMap().get(n[1]).get(n[0]).getContent();
                if (!isPassable(c, allowBreakableAsPassable)) {
                    continue;
                }
                visited[n[1]][n[0]] = true;
                parent[n[1]][n[0]][0] = cur[0];
                parent[n[1]][n[0]][1] = cur[1];
                q.add(n);
            }
        }
        return null;
    }

    private ArrayList<int[]> rebuildPath(int[][][] parent, int[] start, int[] goal) {
        ArrayList<int[]> path = new ArrayList<>();
        int cx = goal[0];
        int cy = goal[1];
        path.add(new int[]{cx, cy});

        while (!(cx == start[0] && cy == start[1])) {
            int px = parent[cy][cx][0];
            int py = parent[cy][cx][1];
            if (px == -1 || py == -1) {
                return null;
            }
            cx = px;
            cy = py;
            path.add(0, new int[]{cx, cy});
        }
        return path;
    }

    private boolean isLineClear(Game game, int x1, int y1, int x2, int y2) {
        if (x1 == x2) {
            int from = Math.min(y1, y2) + 1;
            int to = Math.max(y1, y2);
            for (int y = from; y < to; y++) {
                Content c = game.getMap().getMap().get(y).get(x1).getContent();
                if (c == Content.WALL || c == Content.BREAKABLE_WALL || c == Content.BOMB) {
                    return false;
                }
            }
            return true;
        }
        if (y1 == y2) {
            int from = Math.min(x1, x2) + 1;
            int to = Math.max(x1, x2);
            for (int x = from; x < to; x++) {
                Content c = game.getMap().getMap().get(y1).get(x).getContent();
                if (c == Content.WALL || c == Content.BREAKABLE_WALL || c == Content.BOMB) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    private boolean isThreatenedByPlayers(int x, int y, Player me, Game game) {
        int min = Integer.MAX_VALUE;
        for (Player p : game.getPlayers()) {
            if (p == me || p.getState() == PlayerState.DEAD) {
                continue;
            }
            int[] pc = toCell(p);
            if (pc == null) {
                continue;
            }
            min = Math.min(min, Math.abs(pc[0] - x) + Math.abs(pc[1] - y));
        }
        return min <= 2;
    }

    private int minBombDistance(int x, int y, ArrayList<Bomb> bombs, Game game) {
        if (bombs == null || bombs.isEmpty()) {
            return 99;
        }
        int best = Integer.MAX_VALUE;
        for (Bomb b : bombs) {
            int[] bc = toCell(b.getPosX(), b.getPosY(), game);
            if (bc == null) {
                continue;
            }
            int bx = bc[0];
            int by = bc[1];
            best = Math.min(best, Math.abs(bx - x) + Math.abs(by - y));
        }
        return best == Integer.MAX_VALUE ? 99 : best;
    }

    private boolean isWalkableForBot(Game game, int x, int y) {
        Content c = game.getMap().getMap().get(y).get(x).getContent();
        return c == Content.EMPTY || c == Content.TREASURE || c == Content.FIRE;
    }

    private boolean isPassable(Content c, boolean allowBreakableAsPassable) {
        if (c == Content.EMPTY || c == Content.TREASURE || c == Content.FIRE) {
            return true;
        }
        return allowBreakableAsPassable && c == Content.BREAKABLE_WALL;
    }

    private boolean isBreakable(Content c) {
        return c == Content.BREAKABLE_WALL;
    }

    private int[] toCell(Player p) {
        int[] c = toCell(p.getPosX(), p.getPosY(), p.getMap());
        if (c != null) {
            return c;
        }
        return fallbackCellFromMapCenter(p.getMap());
    }

    private int[] toCell(int px, int py, Game game) {
        int[] c = toCell(px, py, game.getMap());
        if (c != null) {
            return c;
        }
        return fallbackCellFromMapCenter(game.getMap());
    }

    private int[] toCell(int px, int py, iut.Map map) {
        try {
            int[] coords = map.getCoordonatesByPixel(px, py);
            return new int[]{coords[0], coords[1]};
        } catch (Exception e) {
            return null;
        }
    }

    private int[] fallbackCellFromMapCenter(iut.Map map) {
        int h = map.getMap().size();
        int w = map.getMap().isEmpty() ? 0 : map.getMap().get(0).size();
        if (w <= 0 || h <= 0) {
            return new int[]{1, 1};
        }
        return new int[]{Math.max(1, w / 2), Math.max(1, h / 2)};
    }

    private int[][] neighbors(int x, int y) {
        return new int[][]{{x, y - 1}, {x, y + 1}, {x - 1, y}, {x + 1, y}};
    }

    private boolean inBounds(Game game, int x, int y) {
        return y >= 0 && y < height(game) && x >= 0 && x < width(game);
    }

    private int width(Game game) {
        return game.getMap().getMap().isEmpty() ? 0 : game.getMap().getMap().get(0).size();
    }

    private int height(Game game) {
        return game.getMap().getMap().size();
    }

    private int manhattan(int[] a, int[] b) {
        return Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]);
    }

    private String directionBetween(int[] a, int[] b) {
        int dx = b[0] - a[0];
        int dy = b[1] - a[1];
        if (dx == 1 && dy == 0) return "E";
        if (dx == -1 && dy == 0) return "W";
        if (dx == 0 && dy == 1) return "S";
        if (dx == 0 && dy == -1) return "N";
        return null;
    }
}

