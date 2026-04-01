package iut.Entites.AI;

import iut.BotDifficulty;
import iut.Cell;
import iut.Content;
import iut.Game;
import iut.Entites.Player;
import iut.Entites.PlayerState;
import iut.Entites.Strategy;

import java.util.ArrayList;
import java.util.Random;

public class SafeStrategy implements Strategy {
    private final AggressiveStrategy aggressiveFallback = new AggressiveStrategy();
    private final Random random = new Random();
    private int decisionCooldown = 0;
    private String currentDirection = "N";

    @Override
    public void execute(Player player, Game game) {
        if (player == null || game == null) {
            return;
        }

        // 1v1 => bascule agressive
        if (game.numberPlayer() <= 2) {
            aggressiveFallback.execute(player, game);
            return;
        }

        BotDifficulty difficulty = player.getBotDifficulty();
        if (difficulty == null) {
            difficulty = BotDifficulty.MEDIUM;
        }

        Player nearestEnemy = findNearestLivingEnemy(player, game);
        if (nearestEnemy == null) {
            keepMovingOrRandom(difficulty, player);
            return;
        }

        if (decisionCooldown > 0) {
            decisionCooldown--;
            player.setDirection(currentDirection);
            return;
        }

        String fleeDirection = computeFleeDirection(player, nearestEnemy);
        String safeDirection = pickBestPracticableDirection(player, game, fleeDirection, nearestEnemy);

        if (safeDirection != null) {
            currentDirection = safeDirection;
            player.setDirection(safeDirection);
        } else {
            // Aucun passage praticable -> essayer de casser un mur cassable devant
            maybeBreakWallToFlee(player, game, fleeDirection);
        }

        decisionCooldown = switch (difficulty) {
            case EASY -> 3;
            case MEDIUM -> 2;
            case HARD -> 1;
        };
    }

    private void keepMovingOrRandom(BotDifficulty difficulty, Player player) {
        if (decisionCooldown > 0) {
            decisionCooldown--;
            player.setDirection(currentDirection);
            return;
        }

        String[] dirs = {"N", "S", "E", "W"};
        currentDirection = dirs[random.nextInt(dirs.length)];
        player.setDirection(currentDirection);
        decisionCooldown = switch (difficulty) {
            case EASY -> 5;
            case MEDIUM -> 3;
            case HARD -> 2;
        };
    }

    private Player findNearestLivingEnemy(Player me, Game game) {
        Player nearest = null;
        double best = Double.MAX_VALUE;

        for (Player other : game.getPlayers()) {
            if (other == me || other.getState() == PlayerState.DEAD) {
                continue;
            }
            double dx = other.getPosX() - me.getPosX();
            double dy = other.getPosY() - me.getPosY();
            double dist = Math.sqrt(dx * dx + dy * dy);
            if (dist < best) {
                best = dist;
                nearest = other;
            }
        }
        return nearest;
    }

    private String computeFleeDirection(Player me, Player enemy) {
        int dx = me.getPosX() - enemy.getPosX();
        int dy = me.getPosY() - enemy.getPosY();

        if (Math.abs(dx) >= Math.abs(dy)) {
            return dx >= 0 ? "E" : "W";
        }
        return dy >= 0 ? "S" : "N";
    }

    private String pickBestPracticableDirection(Player me, Game game, String preferred, Player enemy) {
        ArrayList<String> candidates = new ArrayList<>();
        candidates.add(preferred);
        candidates.add(getPerpendicularLeft(preferred));
        candidates.add(getPerpendicularRight(preferred));
        candidates.add(getOppositeDirection(preferred));

        String best = null;
        double bestScore = -Double.MAX_VALUE;

        for (String dir : candidates) {
            int[] next = nextCell(me, game, dir);
            if (next == null) {
                continue;
            }

            Content c = game.getMap().getMap().get(next[1]).get(next[0]).getContent();
            if (c != Content.EMPTY && c != Content.TREASURE && c != Content.FIRE) {
                continue;
            }

            double score = distanceToEnemy(next[0], next[1], enemy, game);
            if (dir.equals(preferred)) {
                score += 0.5;
            }
            if (score > bestScore) {
                bestScore = score;
                best = dir;
            }
        }

        return best;
    }

    private void maybeBreakWallToFlee(Player me, Game game, String fleeDirection) {
        if (me.getStockBombe() <= 0) {
            return;
        }

        int[] blockedCell = nextCell(me, game, fleeDirection);
        if (blockedCell == null) {
            return;
        }

        Content front = game.getMap().getMap().get(blockedCell[1]).get(blockedCell[0]).getContent();
        if (front == Content.BREAKABLE_WALL) {
            me.setWantsToPutBomb(true);
        }
    }

    private double distanceToEnemy(int cx, int cy, Player enemy, Game game) {
        int[] ec = toCell(enemy.getPosX(), enemy.getPosY(), game);
        if (ec == null) {
            return 0.0;
        }
        int dx = cx - ec[0];
        int dy = cy - ec[1];
        return Math.sqrt(dx * dx + dy * dy);
    }

    private int[] nextCell(Player me, Game game, String direction) {
        int[] cur = toCell(me.getPosX(), me.getPosY(), game);
        if (cur == null) {
            return null;
        }

        int nx = cur[0];
        int ny = cur[1];

        switch (direction) {
            case "N" -> ny -= 1;
            case "S" -> ny += 1;
            case "W" -> nx -= 1;
            case "E" -> nx += 1;
            default -> {
                return null;
            }
        }

        if (ny < 0 || ny >= game.getMap().getMap().size()) {
            return null;
        }
        if (nx < 0 || nx >= game.getMap().getMap().get(0).size()) {
            return null;
        }

        return new int[]{nx, ny};
    }

    private int[] toCell(int px, int py, Game game) {
        try {
            int[] coords = game.getMap().getCoordonatesByPixel(px, py);
            return new int[]{coords[0], coords[1]};
        } catch (Exception e) {
            return new int[]{Math.max(1, game.getMap().getMap().get(0).size() / 2), Math.max(1, game.getMap().getMap().size() / 2)};
        }
    }

    private String getOppositeDirection(String direction) {
        return switch (direction) {
            case "N" -> "S";
            case "S" -> "N";
            case "E" -> "W";
            case "W" -> "E";
            default -> "N";
        };
    }

    private String getPerpendicularLeft(String direction) {
        return switch (direction) {
            case "N" -> "W";
            case "S" -> "E";
            case "E" -> "N";
            case "W" -> "S";
            default -> "N";
        };
    }

    private String getPerpendicularRight(String direction) {
        return switch (direction) {
            case "N" -> "E";
            case "S" -> "W";
            case "E" -> "S";
            case "W" -> "N";
            default -> "N";
        };
    }
}

