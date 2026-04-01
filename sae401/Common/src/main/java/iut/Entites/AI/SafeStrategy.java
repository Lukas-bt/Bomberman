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

public class SafeStrategy implements Strategy {
    private final AggressiveStrategy aggressiveFallback = new AggressiveStrategy();
    private int decisionCooldown = 0;
    private String currentDirection = "N";

    @Override
    public void execute(Player player, Game game) {
        if (game == null || player == null) {
            return;
        }

        // Safe = ne pose jamais de bombe
        player.setWantsToPutBomb(false);

        // Si plus qu'un joueur vivant : mode agressif de fin de partie
        if (game.numberPlayer() <= 1) {
            aggressiveFallback.execute(player, game);
            return;
        }

        BotDifficulty difficulty = player.getBotDifficulty();
        if (difficulty == null) {
            difficulty = BotDifficulty.MEDIUM;
        }

        if (decisionCooldown > 0) {
            decisionCooldown--;
            player.setDirection(currentDirection);
            return;
        }

        int[] me = toCell(player);
        int[] safest = findSafestReachableCell(me[0], me[1], player, game, difficulty);
        if (safest != null && !(safest[0] == me[0] && safest[1] == me[1])) {
            ArrayList<int[]> path = shortestPathToCell(me[0], me[1], safest[0], safest[1], game);
            if (path != null && path.size() >= 2) {
                String dir = directionBetween(path.get(0), path.get(1));
                if (dir != null) {
                    currentDirection = dir;
                    player.setDirection(dir);
                }
            }
        } else {
            // fallback local: choisir le voisin avec meilleur score de sécurité
            String bestLocal = bestLocalSafeDirection(me[0], me[1], player, game, difficulty);
            if (bestLocal != null) {
                currentDirection = bestLocal;
                player.setDirection(bestLocal);
            }
        }

        decisionCooldown = switch (difficulty) {
            case EASY -> 3;
            case MEDIUM -> 2;
            case HARD -> 1;
        };
    }

    private int[] findSafestReachableCell(int sx, int sy, Player me, Game game, BotDifficulty difficulty) {
        int w = width(game);
        int h = height(game);
        boolean[][] visited = new boolean[h][w];
        Deque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{sx, sy});
        visited[sy][sx] = true;

        int[] bestCell = new int[]{sx, sy};
        int bestScore = safetyScore(sx, sy, me, game, difficulty);
        int maxDepth = switch (difficulty) {
            case EASY -> 6;
            case MEDIUM -> 9;
            case HARD -> 12;
        };

        while (!q.isEmpty()) {
            int[] cur = q.poll();
            int depth = Math.abs(cur[0] - sx) + Math.abs(cur[1] - sy);
            int score = safetyScore(cur[0], cur[1], me, game, difficulty) - depth;
            if (score > bestScore) {
                bestScore = score;
                bestCell = cur;
            }

            if (depth >= maxDepth) {
                continue;
            }

            for (int[] n : neighbors(cur[0], cur[1])) {
                if (!inBounds(game, n[0], n[1]) || visited[n[1]][n[0]]) {
                    continue;
                }
                if (!isWalkable(game, n[0], n[1])) {
                    continue;
                }
                visited[n[1]][n[0]] = true;
                q.add(n);
            }
        }
        return bestCell;
    }

    private String bestLocalSafeDirection(int x, int y, Player me, Game game, BotDifficulty difficulty) {
        String bestDir = null;
        int bestScore = Integer.MIN_VALUE;
        for (int[] n : neighbors(x, y)) {
            if (!inBounds(game, n[0], n[1]) || !isWalkable(game, n[0], n[1])) {
                continue;
            }
            int score = safetyScore(n[0], n[1], me, game, difficulty);
            if (score > bestScore) {
                bestScore = score;
                bestDir = directionBetween(new int[]{x, y}, n);
            }
        }
        return bestDir;
    }

    private int safetyScore(int x, int y, Player me, Game game, BotDifficulty difficulty) {
        int score = 0;
        score += minBombDistance(x, y, game.getBombs(), game) * 12;
        score += minEnemyDistance(x, y, me, game) * 6;

        Content c = game.getMap().getMap().get(y).get(x).getContent();
        if (c == Content.FIRE) score -= 120;
        if (c == Content.BOMB) score -= 120;
        if (c == Content.EMPTY) score += 3;

        // Hard anticipe un peu plus les menaces
        if (difficulty == BotDifficulty.HARD && isOnBombAxisSoon(x, y, game.getBombs(), 2, game)) {
            score -= 40;
        } else if (difficulty == BotDifficulty.MEDIUM && isOnBombAxisSoon(x, y, game.getBombs(), 1, game)) {
            score -= 20;
        }
        return score;
    }

    private boolean isOnBombAxisSoon(int x, int y, ArrayList<Bomb> bombs, int extra, Game game) {
        if (bombs == null) return false;
        for (Bomb b : bombs) {
            int[] bc = toCell(b.getPosX(), b.getPosY(), game);
            int bx = bc[0];
            int by = bc[1];
            int r = 1 + extra;
            if (x == bx && Math.abs(y - by) <= r) return true;
            if (y == by && Math.abs(x - bx) <= r) return true;
        }
        return false;
    }

    private int minBombDistance(int x, int y, ArrayList<Bomb> bombs, Game game) {
        if (bombs == null || bombs.isEmpty()) return 20;
        int best = Integer.MAX_VALUE;
        for (Bomb b : bombs) {
            int[] bc = toCell(b.getPosX(), b.getPosY(), game);
            int bx = bc[0];
            int by = bc[1];
            best = Math.min(best, Math.abs(bx - x) + Math.abs(by - y));
        }
        return best;
    }

    private int minEnemyDistance(int x, int y, Player me, Game game) {
        int best = Integer.MAX_VALUE;
        for (Player p : game.getPlayers()) {
            if (p == me || p.getState() == PlayerState.DEAD) {
                continue;
            }
            int[] pc = toCell(p);
            if (pc == null) {
                continue;
            }
            best = Math.min(best, Math.abs(pc[0] - x) + Math.abs(pc[1] - y));
        }
        return best == Integer.MAX_VALUE ? 20 : best;
    }

    private ArrayList<int[]> shortestPathToCell(int sx, int sy, int gx, int gy, Game game) {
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
        q.add(new int[]{sx, sy});
        visited[sy][sx] = true;

        while (!q.isEmpty()) {
            int[] cur = q.poll();
            if (cur[0] == gx && cur[1] == gy) {
                return rebuildPath(parent, sx, sy, gx, gy);
            }
            for (int[] n : neighbors(cur[0], cur[1])) {
                if (!inBounds(game, n[0], n[1]) || visited[n[1]][n[0]]) {
                    continue;
                }
                if (!isWalkable(game, n[0], n[1])) {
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

    private ArrayList<int[]> rebuildPath(int[][][] parent, int sx, int sy, int gx, int gy) {
        ArrayList<int[]> path = new ArrayList<>();
        int cx = gx;
        int cy = gy;
        path.add(new int[]{cx, cy});

        while (!(cx == sx && cy == sy)) {
            int px = parent[cy][cx][0];
            int py = parent[cy][cx][1];
            if (px == -1 || py == -1) return null;
            cx = px;
            cy = py;
            path.add(0, new int[]{cx, cy});
        }
        return path;
    }

    private boolean isWalkable(Game game, int x, int y) {
        Content c = game.getMap().getMap().get(y).get(x).getContent();
        return c == Content.EMPTY || c == Content.TREASURE || c == Content.FIRE;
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

