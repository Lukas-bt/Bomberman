package iut.Entites.AI;

import iut.Cell;
import iut.Content;
import iut.Game;
import iut.Entites.Bomb;
import iut.Entites.Player;
import iut.Entites.PlayerState;
import iut.Entites.Strategy;

import java.util.ArrayList;

public class SafeStrategy implements Strategy {
    private static final int DETECTION_RANGE_CELLS = 5;
    private static final int CENTER_TOLERANCE_PIXELS = 3;
    private String currentDirection = "S";
    private final AggressiveStrategy aggressiveFallback = new AggressiveStrategy();

    @Override
    public void execute(Player player, Game game) {
        if (player == null || game == null || game.getMap() == null) {
            return;
        }

        // 1v1 -> bascule en mode agressif
        if (game.numberPlayer() <= 2) {
            aggressiveFallback.execute(player, game);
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

        // Priorité 2: ennemi proche (<= 5 cases) -> fuite du plus proche
        Player nearestEnemy = findNearestEnemyInRange(player, playerCell, game);
        if (nearestEnemy != null) {
            int[] enemyCell = getCellCoordinates(nearestEnemy, game);
            String fleeDirection = pickDirection(playerCell, enemyCell, game, true);
            if (fleeDirection != null) {
                currentDirection = fleeDirection;
                player.setDirection(currentDirection);
                return;
            }
        }

        // Priorité 3: aller vers mur cassable le plus proche + poser bombe si adjacent
        int[] nearestBreakableWall = findNearestBreakableWall(playerCell, game);
        if (nearestBreakableWall != null) {
            if (isAdjacent(playerCell, nearestBreakableWall)) {
                if (player.getStockBombe() > 0) {
                    player.setWantsToPutBomb(true);
                }

                if (nearestEnemy != null) {
                    int[] enemyCell = getCellCoordinates(nearestEnemy, game);
                    String fleeDirection = pickDirection(playerCell, enemyCell, game, true);
                    if (fleeDirection != null) {
                        currentDirection = fleeDirection;
                        player.setDirection(currentDirection);
                        return;
                    }
                }

                String safeDirection = pickAnyWalkableDirection(playerCell, game);
                if (safeDirection != null) {
                    currentDirection = safeDirection;
                    player.setDirection(currentDirection);
                } else {
                    keepDirection(player);
                }
                return;
            }

            String towardWall = pickDirection(playerCell, nearestBreakableWall, game, false);
            if (towardWall != null) {
                currentDirection = towardWall;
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

    private Player findNearestEnemyInRange(Player self, int[] playerCell, Game game) {
        Player nearest = null;
        int bestDistance = Integer.MAX_VALUE;

        for (Player other : game.getPlayers()) {
            if (other == null || other == self || other.getState() == PlayerState.DEAD) {
                continue;
            }

            int[] otherCell = getCellCoordinates(other, game);
            if (otherCell == null) {
                continue;
            }

            int manhattan = manhattan(playerCell, otherCell);
            if (manhattan <= DETECTION_RANGE_CELLS && manhattan < bestDistance) {
                bestDistance = manhattan;
                nearest = other;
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

    private String pickAnyWalkableDirection(int[] from, Game game) {
        String[] dirs = {"N", "S", "W", "E"};
        int[][] delta = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
        for (int i = 0; i < dirs.length; i++) {
            int nx = from[0] + delta[i][0];
            int ny = from[1] + delta[i][1];
            if (isWalkable(nx, ny, game)) {
                return dirs[i];
            }
        }
        return null;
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

    private int manhattan(int[] a, int[] b) {
        return Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]);
    }

    private boolean isAdjacent(int[] a, int[] b) {
        return manhattan(a, b) == 1;
    }
}

