package iut.Entites.AI;

import iut.Cell;
import iut.Content;
import iut.Game;
import iut.Entites.Bomb;
import iut.Entites.Player;
import iut.Entites.PlayerState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

final class BotGridUtils {
    static final int CENTER_TOLERANCE_PIXELS = 3;
    private static final int[][] DIRS = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};

    private BotGridUtils() {
    }

    static int cellWidth() {
        return Cell.length > 0 ? Cell.length : 32;
    }

    static int cellHeight() {
        return Cell.width > 0 ? Cell.width : 32;
    }

    static int[] toGrid(Game game, int pixelX, int pixelY) {
        try {
            return game.getMap().getCoordonatesByPixel(pixelX, pixelY);
        } catch (RuntimeException e) {
            return new int[]{Math.max(0, pixelX / cellWidth()), Math.max(0, pixelY / cellHeight())};
        }
    }

    static int[] toGrid(Game game, Player player) {
        return toGrid(game, player.getPosX(), player.getPosY());
    }

    static int[] toGrid(Game game, Bomb bomb) {
        return toGrid(game, bomb.getPosX(), bomb.getPosY());
    }

    static boolean isCentered(Player player, int[] cell) {
        int w = cellWidth();
        int h = cellHeight();
        int expectedX = cell[0] * w;
        int expectedY = cell[1] * h;
        return Math.abs(player.getPosX() - expectedX) <= CENTER_TOLERANCE_PIXELS
            && Math.abs(player.getPosY() - expectedY) <= CENTER_TOLERANCE_PIXELS;
    }

    static boolean inBounds(ArrayList<ArrayList<Cell>> map, int x, int y) {
        return map != null
            && !map.isEmpty()
            && !map.get(0).isEmpty()
            && y >= 0
            && y < map.size()
            && x >= 0
            && x < map.get(0).size();
    }

    static boolean isWalkable(ArrayList<ArrayList<Cell>> map, int x, int y) {
        if (!inBounds(map, x, y)) {
            return false;
        }
        Content content = map.get(y).get(x).getContent();
        return content == Content.EMPTY || content == Content.FIRE || content == Content.TREASURE;
    }

    static String key(int x, int y) {
        return x + ":" + y;
    }

    static int manhattan(int[] a, int[] b) {
        return Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]);
    }

    static String directionFromTo(int[] from, int[] to) {
        int dx = to[0] - from[0];
        int dy = to[1] - from[1];
        if (dx == 1 && dy == 0) return "E";
        if (dx == -1 && dy == 0) return "W";
        if (dx == 0 && dy == 1) return "S";
        if (dx == 0 && dy == -1) return "N";
        return null;
    }

    static Set<String> computeDangerCells(Game game) {
        Set<String> danger = new HashSet<>();
        ArrayList<ArrayList<Cell>> map = game.getMap().getMap();
        if (map == null || map.isEmpty()) {
            return danger;
        }

        ArrayList<Bomb> bombs = game.getBombs();
        if (bombs == null) {
            return danger;
        }

        for (Bomb bomb : bombs) {
            if (bomb == null) {
                continue;
            }
            int[] bombCell = toGrid(game, bomb);
            danger.add(key(bombCell[0], bombCell[1]));

            for (int[] dir : DIRS) {
                for (int s = 1; s <= bomb.getRadius(); s++) {
                    int nx = bombCell[0] + dir[0] * s;
                    int ny = bombCell[1] + dir[1] * s;
                    if (!inBounds(map, nx, ny)) {
                        break;
                    }
                    Content content = map.get(ny).get(nx).getContent();
                    if (content == Content.WALL) {
                        break;
                    }
                    danger.add(key(nx, ny));
                    if (content == Content.BREAKABLE_WALL) {
                        break;
                    }
                }
            }
        }
        return danger;
    }

    static Set<String> computePredictedBombDanger(ArrayList<ArrayList<Cell>> map, int[] bombCell, int radius) {
        Set<String> danger = new HashSet<>();
        danger.add(key(bombCell[0], bombCell[1]));
        for (int[] dir : DIRS) {
            for (int s = 1; s <= radius; s++) {
                int nx = bombCell[0] + dir[0] * s;
                int ny = bombCell[1] + dir[1] * s;
                if (!inBounds(map, nx, ny)) {
                    break;
                }
                Content content = map.get(ny).get(nx).getContent();
                if (content == Content.WALL) {
                    break;
                }
                danger.add(key(nx, ny));
                if (content == Content.BREAKABLE_WALL) {
                    break;
                }
            }
        }
        return danger;
    }

    static ArrayList<int[]> bfsPath(
        ArrayList<ArrayList<Cell>> map,
        int[] start,
        int[] goal,
        Set<String> forbidden
    ) {
        if (!inBounds(map, start[0], start[1]) || !inBounds(map, goal[0], goal[1])) {
            return null;
        }

        if (start[0] == goal[0] && start[1] == goal[1]) {
            ArrayList<int[]> same = new ArrayList<>();
            same.add(new int[]{start[0], start[1]});
            return same;
        }

        int height = map.size();
        int width = map.get(0).size();
        boolean[][] visited = new boolean[height][width];
        int[][][] parent = new int[height][width][2];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                parent[y][x][0] = -1;
                parent[y][x][1] = -1;
            }
        }

        Deque<int[]> queue = new ArrayDeque<>();
        queue.addLast(new int[]{start[0], start[1]});
        visited[start[1]][start[0]] = true;

        while (!queue.isEmpty()) {
            int[] cur = queue.removeFirst();
            for (int[] d : DIRS) {
                int nx = cur[0] + d[0];
                int ny = cur[1] + d[1];
                if (!inBounds(map, nx, ny) || visited[ny][nx]) {
                    continue;
                }

                boolean isGoal = nx == goal[0] && ny == goal[1];
                if (!isGoal && !isWalkable(map, nx, ny)) {
                    continue;
                }
                if (!isGoal && forbidden != null && forbidden.contains(key(nx, ny))) {
                    continue;
                }

                visited[ny][nx] = true;
                parent[ny][nx] = Arrays.copyOf(cur, 2);
                queue.addLast(new int[]{nx, ny});
            }
        }

        if (!visited[goal[1]][goal[0]]) {
            return null;
        }

        ArrayList<int[]> rev = new ArrayList<>();
        int cx = goal[0];
        int cy = goal[1];
        rev.add(new int[]{cx, cy});
        while (!(cx == start[0] && cy == start[1])) {
            int px = parent[cy][cx][0];
            int py = parent[cy][cx][1];
            if (px < 0 || py < 0) {
                return null;
            }
            cx = px;
            cy = py;
            rev.add(new int[]{cx, cy});
        }

        ArrayList<int[]> path = new ArrayList<>();
        for (int i = rev.size() - 1; i >= 0; i--) {
            path.add(rev.get(i));
        }
        return path;
    }

    /**
     * BFS qui peut traverser les BREAKABLE_WALL (les traite comme couloirs).
     * Seuls les WALL indestructibles sont bloquants.
     * Retourne le chemin "idéal" si tous les murs cassables étaient déjà détruits.
     */
    static ArrayList<int[]> bfsPathThroughBreakableWalls(
            ArrayList<ArrayList<Cell>> map, int[] start, int[] goal) {
        if (!inBounds(map, start[0], start[1]) || !inBounds(map, goal[0], goal[1])) return null;
        if (start[0] == goal[0] && start[1] == goal[1]) {
            ArrayList<int[]> s = new ArrayList<>();
            s.add(new int[]{start[0], start[1]});
            return s;
        }
        int height = map.size(), width = map.get(0).size();
        boolean[][] visited = new boolean[height][width];
        int[][][] parent = new int[height][width][2];
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                parent[y][x][0] = parent[y][x][1] = -1;

        Deque<int[]> queue = new ArrayDeque<>();
        queue.addLast(new int[]{start[0], start[1]});
        visited[start[1]][start[0]] = true;

        while (!queue.isEmpty()) {
            int[] cur = queue.removeFirst();
            for (int[] d : DIRS) {
                int nx = cur[0] + d[0], ny = cur[1] + d[1];
                if (!inBounds(map, nx, ny) || visited[ny][nx]) continue;
                // Seuls les murs indestructibles bloquent
                if (map.get(ny).get(nx).getContent() == Content.WALL) continue;
                visited[ny][nx] = true;
                parent[ny][nx] = Arrays.copyOf(cur, 2);
                queue.addLast(new int[]{nx, ny});
            }
        }
        if (!visited[goal[1]][goal[0]]) return null;

        ArrayList<int[]> rev = new ArrayList<>();
        int cx = goal[0], cy = goal[1];
        rev.add(new int[]{cx, cy});
        while (!(cx == start[0] && cy == start[1])) {
            int px = parent[cy][cx][0], py = parent[cy][cx][1];
            if (px < 0 || py < 0) return null;
            cx = px; cy = py;
            rev.add(new int[]{cx, cy});
        }
        ArrayList<int[]> path = new ArrayList<>();
        for (int i = rev.size() - 1; i >= 0; i--) path.add(rev.get(i));
        return path;
    }

    /**
     * Retourne le premier BREAKABLE_WALL sur le chemin idéal (à travers murs cassables)
     * entre start et goal. Null si aucun mur cassable sur le chemin ou chemin impossible.
     */
    static int[] findFirstBreakableWallOnPath(
            ArrayList<ArrayList<Cell>> map, int[] start, int[] goal) {
        ArrayList<int[]> path = bfsPathThroughBreakableWalls(map, start, goal);
        if (path == null) return null;
        for (int[] cell : path) {
            if (inBounds(map, cell[0], cell[1]) &&
                    map.get(cell[1]).get(cell[0]).getContent() == Content.BREAKABLE_WALL)
                return cell;
        }
        return null;
    }

    /**
     * Parmi les cases walkable adjacentes à `wall`, retourne la plus proche de `from`
     * en évitant les cellules de danger. Fallback sur toutes les adjacentes si nécessaire.
     */
    static int[] bestApproachToWall(
            ArrayList<ArrayList<Cell>> map, int[] wall, int[] from, Set<String> danger) {
        int[][] dirs = {{0,-1},{0,1},{-1,0},{1,0}};
        int[] best = null; int bestDist = Integer.MAX_VALUE;
        // 1er passage : cases sûres seulement
        for (int[] d : dirs) {
            int nx = wall[0]+d[0], ny = wall[1]+d[1];
            if (!isWalkable(map, nx, ny)) continue;
            if (danger != null && danger.contains(key(nx, ny))) continue;
            int dist = manhattan(from, new int[]{nx, ny});
            if (dist < bestDist) { bestDist = dist; best = new int[]{nx, ny}; }
        }
        if (best != null) return best;
        // 2e passage : accepte cases dangereuses si aucune autre option
        bestDist = Integer.MAX_VALUE;
        for (int[] d : dirs) {
            int nx = wall[0]+d[0], ny = wall[1]+d[1];
            if (!isWalkable(map, nx, ny)) continue;
            int dist = manhattan(from, new int[]{nx, ny});
            if (dist < bestDist) { bestDist = dist; best = new int[]{nx, ny}; }
        }
        return best;
    }

    static Player findClosestOpponent(Player self, Game game) {
        Player nearest = null;
        int best = Integer.MAX_VALUE;
        int[] me = toGrid(game, self);
        for (Player p : game.getPlayers()) {
            if (p == null || p == self || p.getState() == PlayerState.DEAD) {
                continue;
            }
            int[] other = toGrid(game, p);
            int dist = manhattan(me, other);
            if (dist < best) {
                best = dist;
                nearest = p;
            }
        }
        return nearest;
    }
}

