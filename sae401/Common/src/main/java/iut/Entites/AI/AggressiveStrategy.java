package iut.Entites.AI;

import iut.Cell;
import iut.Content;
import iut.Game;
import iut.Entites.Bomb;
import iut.Entites.Player;
import iut.Entites.PlayerState;
import iut.Entites.Strategy;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;

public class AggressiveStrategy implements Strategy {
    private static final int DETECTION_RANGE_CELLS = 5;
    private static final int CENTER_TOLERANCE_PIXELS = 3;
    private String currentDirection = "S";

    @Override
    public void execute(Player player, Game game) {
        if (player == null || game == null || game.getMap() == null) {
            return;
        }

        int[] playerCell = getCellCoordinates(player, game);
        if (playerCell == null) {
            keepDirection(player);
            return;
        }

        if (!isCenteredInCell(player, game, playerCell)) {
            keepDirection(player);
            return;
        }

        // Priorité 1: bombe proche (<= 5 cases) -> esquive
        Bomb nearestBomb = findNearestBombInRange(playerCell, game.getBombs(), game);
        if (nearestBomb != null) {
            int[] bombCell = getCellCoordinates(nearestBomb, game);
            String escapeDirection = pickDirection(playerCell, bombCell, game, true);
            if (escapeDirection != null) {
                currentDirection = escapeDirection;
                player.setDirection(currentDirection);
                return;
            }
        }

        // Comportement 1: si un joueur est atteignable sans casser de mur -> poursuite BFS
        PathTarget reachableTarget = findReachableEnemyPath(player, playerCell, game);
        if (reachableTarget != null) {
            if (isAdjacent(playerCell, reachableTarget.targetCell) && player.getStockBombe() > 0) {
                player.setWantsToPutBomb(true);
            }

            if (reachableTarget.nextStep != null) {
                String chaseDirection = toDirection(playerCell, reachableTarget.nextStep);
                if (chaseDirection != null) {
                    currentDirection = chaseDirection;
                    player.setDirection(currentDirection);
                    return;
                }
            }

            keepDirection(player);
            return;
        }

        // Comportement 2: sinon casser les murs proches (adjacent)
        int[] adjacentBreakable = findAdjacentBreakableWall(playerCell, game);
        if (adjacentBreakable != null) {
            if (player.getStockBombe() > 0) {
                player.setWantsToPutBomb(true);
            }
            keepDirection(player);
            return;
        }

        // Si aucun mur adjacent, aller vers le mur cassable le plus proche.
        int[] nearestBreakableWall = findNearestBreakableWall(playerCell, game);
        if (nearestBreakableWall != null) {
            int[] stepToWall = findNextStepToward(playerCell, nearestBreakableWall, game);
            if (stepToWall != null) {
                String towardWall = toDirection(playerCell, stepToWall);
                if (towardWall != null) {
                    currentDirection = towardWall;
                    player.setDirection(currentDirection);
                    return;
                }
            }
            String greedyTowardWall = pickDirection(playerCell, nearestBreakableWall, game, false);
            if (greedyTowardWall != null) {
                currentDirection = greedyTowardWall;
                player.setDirection(currentDirection);
                return;
            }
        }

        keepDirection(player);
    }

    private void keepDirection(Player player) {
        player.setDirection(currentDirection);
    }

    private int[] getCellCoordinates(Player player, Game game) {
        try {
            return game.getMap().getCoordonatesByPixel(player.getPosX(), player.getPosY());
        } catch (RuntimeException e) {
            int cellWidth = Cell.length > 0 ? Cell.length : 32;
            int cellHeight = Cell.width > 0 ? Cell.width : 32;
            return new int[]{Math.max(0, player.getPosX() / cellWidth), Math.max(0, player.getPosY() / cellHeight)};
        }
    }

    private int[] getCellCoordinates(Bomb bomb, Game game) {
        try {
            return game.getMap().getCoordonatesByPixel(bomb.getPosX(), bomb.getPosY());
        } catch (RuntimeException e) {
            int cellWidth = Cell.length > 0 ? Cell.length : 32;
            int cellHeight = Cell.width > 0 ? Cell.width : 32;
            return new int[]{Math.max(0, bomb.getPosX() / cellWidth), Math.max(0, bomb.getPosY() / cellHeight)};
        }
    }

    private boolean isCenteredInCell(Player player, Game game, int[] cell) {
        ArrayList<ArrayList<Cell>> mapData = game.getMap().getMap();
        if (mapData == null || mapData.isEmpty() || mapData.get(0).isEmpty()) {
            return false;
        }

        int cellWidth = Cell.length > 0 ? Cell.length : 32;
        int cellHeight = Cell.width > 0 ? Cell.width : 32;
        int centerX = cell[0] * cellWidth + (cellWidth / 2);
        int centerY = cell[1] * cellHeight + (cellHeight / 2);
        return Math.abs(player.getPosX() - centerX) <= CENTER_TOLERANCE_PIXELS
            && Math.abs(player.getPosY() - centerY) <= CENTER_TOLERANCE_PIXELS;
    }

    private Bomb findNearestBombInRange(int[] playerCell, ArrayList<Bomb> bombs, Game game) {
        if (bombs == null || bombs.isEmpty()) {
            return null;
        }

        Bomb nearest = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Bomb bomb : bombs) {
            if (bomb == null) {
                continue;
            }

            int[] bombCell = getCellCoordinates(bomb, game);
            if (bombCell == null) {
                continue;
            }

            int manhattan = manhattan(playerCell, bombCell);
            if (manhattan <= DETECTION_RANGE_CELLS && manhattan < bestDistance) {
                bestDistance = manhattan;
                nearest = bomb;
            }
        }
        return nearest;
    }

    private int[] findNearestBreakableWall(int[] playerCell, Game game) {
        ArrayList<ArrayList<Cell>> mapData = game.getMap().getMap();
        if (mapData == null || mapData.isEmpty()) {
            return null;
        }

        int bestDistance = Integer.MAX_VALUE;
        int[] best = null;
        for (int y = 0; y < mapData.size(); y++) {
            for (int x = 0; x < mapData.get(y).size(); x++) {
                if (mapData.get(y).get(x).getContent() != Content.BREAKABLE_WALL) {
                    continue;
                }
                int distance = Math.abs(x - playerCell[0]) + Math.abs(y - playerCell[1]);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = new int[]{x, y};
                }
            }
        }
        return best;
    }

    private int[] findAdjacentBreakableWall(int[] playerCell, Game game) {
        int[][] delta = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
        for (int[] d : delta) {
            int nx = playerCell[0] + d[0];
            int ny = playerCell[1] + d[1];
            if (isBreakableWall(nx, ny, game)) {
                return new int[]{nx, ny};
            }
        }
        return null;
    }

    private PathTarget findReachableEnemyPath(Player self, int[] startCell, Game game) {
        ArrayList<ArrayList<Cell>> mapData = game.getMap().getMap();
        if (mapData == null || mapData.isEmpty() || mapData.get(0).isEmpty()) {
            return null;
        }

        PathTarget best = null;
        for (Player other : game.getPlayers()) {
            if (other == null || other == self || other.getState() == PlayerState.DEAD) {
                continue;
            }
            int[] enemyCell = getCellCoordinates(other, game);
            if (enemyCell == null) {
                continue;
            }

            int[] nextStep = findNextStepToward(startCell, enemyCell, game);
            if (nextStep == null) {
                continue;
            }

            int distance = manhattan(startCell, enemyCell);
            if (best == null || distance < best.estimatedDistance) {
                best = new PathTarget(enemyCell, nextStep, distance);
            }
        }
        return best;
    }

    private int[] findNextStepToward(int[] start, int[] goal, Game game) {
        if (start[0] == goal[0] && start[1] == goal[1]) {
            return null;
        }

        ArrayList<ArrayList<Cell>> mapData = game.getMap().getMap();
        int height = mapData.size();
        int width = mapData.get(0).size();
        boolean[][] visited = new boolean[height][width];
        Node[][] parent = new Node[height][width];
        Deque<Node> queue = new ArrayDeque<>();

        queue.add(new Node(start[0], start[1]));
        visited[start[1]][start[0]] = true;

        int[][] delta = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
        while (!queue.isEmpty()) {
            Node current = queue.removeFirst();
            if (current.x == goal[0] && current.y == goal[1]) {
                break;
            }

            for (int[] d : delta) {
                int nx = current.x + d[0];
                int ny = current.y + d[1];
                if (nx < 0 || ny < 0 || ny >= height || nx >= width) {
                    continue;
                }
                if (visited[ny][nx]) {
                    continue;
                }
                if (!isWalkable(nx, ny, game) && !(nx == goal[0] && ny == goal[1])) {
                    continue;
                }

                visited[ny][nx] = true;
                parent[ny][nx] = current;
                queue.addLast(new Node(nx, ny));
            }
        }

        if (!visited[goal[1]][goal[0]]) {
            return null;
        }

        Node cursor = new Node(goal[0], goal[1]);
        while (parent[cursor.y][cursor.x] != null
            && !(parent[cursor.y][cursor.x].x == start[0] && parent[cursor.y][cursor.x].y == start[1])) {
            cursor = parent[cursor.y][cursor.x];
        }

        if (parent[cursor.y][cursor.x] == null) {
            return new int[]{goal[0], goal[1]};
        }
        return new int[]{cursor.x, cursor.y};
    }

    private String toDirection(int[] from, int[] to) {
        int dx = to[0] - from[0];
        int dy = to[1] - from[1];
        if (dx == 1 && dy == 0) return "E";
        if (dx == -1 && dy == 0) return "W";
        if (dx == 0 && dy == 1) return "S";
        if (dx == 0 && dy == -1) return "N";
        return null;
    }

    private String pickDirection(int[] from, int[] target, Game game, boolean moveAway) {
        if (target == null) {
            return null;
        }

        String[] dirs = {"N", "S", "W", "E"};
        int[][] delta = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
        String bestDirection = null;
        int bestScore = Integer.MIN_VALUE;

        for (int i = 0; i < dirs.length; i++) {
            int nx = from[0] + delta[i][0];
            int ny = from[1] + delta[i][1];
            if (!isWalkable(nx, ny, game)) {
                continue;
            }

            int distance = Math.abs(nx - target[0]) + Math.abs(ny - target[1]);
            int score = moveAway ? distance : -distance;
            if (score > bestScore) {
                bestScore = score;
                bestDirection = dirs[i];
            }
        }

        return bestDirection;
    }

    private boolean isWalkable(int x, int y, Game game) {
        ArrayList<ArrayList<Cell>> mapData = game.getMap().getMap();
        if (mapData == null || mapData.isEmpty()) {
            return false;
        }

        if (y < 0 || y >= mapData.size() || x < 0 || x >= mapData.get(0).size()) {
            return false;
        }

        Content content = mapData.get(y).get(x).getContent();
        return content == Content.EMPTY || content == Content.FIRE || content == Content.TREASURE;
    }

    private boolean isBreakableWall(int x, int y, Game game) {
        ArrayList<ArrayList<Cell>> mapData = game.getMap().getMap();
        if (mapData == null || mapData.isEmpty()) {
            return false;
        }
        if (y < 0 || y >= mapData.size() || x < 0 || x >= mapData.get(0).size()) {
            return false;
        }
        return mapData.get(y).get(x).getContent() == Content.BREAKABLE_WALL;
    }

    private int manhattan(int[] a, int[] b) {
        return Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]);
    }

    private boolean isAdjacent(int[] a, int[] b) {
        return manhattan(a, b) == 1;
    }

    private static class Node {
        final int x;
        final int y;

        Node(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }

    private static class PathTarget {
        final int[] targetCell;
        final int[] nextStep;
        final int estimatedDistance;

        PathTarget(int[] targetCell, int[] nextStep, int estimatedDistance) {
            this.targetCell = targetCell;
            this.nextStep = nextStep;
            this.estimatedDistance = estimatedDistance;
        }
    }
}

