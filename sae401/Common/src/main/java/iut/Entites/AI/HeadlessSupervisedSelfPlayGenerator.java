package iut.Entites.AI;

import iut.BotDifficulty;
import iut.Cell;
import iut.Content;
import iut.Game;
import iut.Map;
import iut.PerfectMapWithBreakeableWallFactory;
import iut.Entites.Player;
import iut.Entites.PlayerState;
import iut.Entites.Strategy;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class HeadlessSupervisedSelfPlayGenerator {

    public record SelfPlayStats(int gamesPlayed, int ticksPerGame, int samplesCount) {
    }

    public record SelfPlayResult(List<BotTrainingSample> samples, SelfPlayStats stats) {
    }

    private final Random random;
    private final NeuralNetwork sensorNetwork;

    public HeadlessSupervisedSelfPlayGenerator(long seed) {
        this.random = new Random(seed);
        this.sensorNetwork = new NeuralNetwork();
    }

    public SelfPlayResult generate(int gameCount, int ticksPerGame) {
        if (gameCount <= 0) {
            throw new IllegalArgumentException("gameCount doit être > 0");
        }
        if (ticksPerGame <= 0) {
            throw new IllegalArgumentException("ticksPerGame doit être > 0");
        }

        if (Cell.length <= 0 || Cell.width <= 0) {
            Cell.length = 32;
            Cell.width = 32;
        }

        List<BotTrainingSample> samples = new ArrayList<>(gameCount * ticksPerGame);

        for (int gameIndex = 0; gameIndex < gameCount; gameIndex++) {
            runSingleHeadlessGame(samples, ticksPerGame);
        }

        return new SelfPlayResult(samples, new SelfPlayStats(gameCount, ticksPerGame, samples.size()));
    }

    private void runSingleHeadlessGame(List<BotTrainingSample> samples, int ticksPerGame) {
        PerfectMapWithBreakeableWallFactory mapFactory = new PerfectMapWithBreakeableWallFactory();
        Map map = mapFactory.createAndGenerateMapByRandomPathMerging(10, 10);
        Game game = new Game(map);

        List<Player> players = createPlayers(map);
        for (Player player : players) {
            game.addPlayer(player);
        }

        Player teacher = players.get(0);

        for (int tickIndex = 0; tickIndex < ticksPerGame; tickIndex++) {
            for (Player player : players) {
                if (player.getState() == PlayerState.DEAD || player.getState() == PlayerState.DYING) {
                    continue;
                }

                Strategy strategy = player.getStrategy();
                if (strategy == null) {
                    continue;
                }

                if (player == teacher) {
                    double bombDistance = sensorNetwork.sensorBombDistance(teacher, game);
                    double playerDistance = sensorNetwork.sensorPlayerDistance(teacher, game);
                    double wallDensity = sensorNetwork.sensorWallDensity(teacher, game);
                    double powerupDensity = sensorNetwork.sensorPowerupDensity(teacher, game);
                    double health = sensorNetwork.sensorHealthStatus(teacher);
                    double bombStock = sensorNetwork.sensorBombStock(teacher);

                    int previousX = teacher.getPosX();
                    int previousY = teacher.getPosY();
                    int previousBombStock = teacher.getStockBombe();
                    String previousDirection = teacher.getDirection();

                    strategy.execute(teacher, game);

                    SupervisedAction action = inferAction(
                            teacher,
                            previousX,
                            previousY,
                            previousBombStock,
                            previousDirection
                    );

                    samples.add(new BotTrainingSample(
                            bombDistance,
                            playerDistance,
                            wallDensity,
                            powerupDensity,
                            health,
                            bombStock,
                            action
                    ));
                } else {
                    strategy.execute(player, game);
                }
            }

            clearTransientCells(map);
            maybeSpawnTreasure(map);
            replenishBombStocks(players);
        }
    }

    private List<Player> createPlayers(Map map) {
        int height = map.getMap().size();
        int width = map.getMap().get(0).size();

        List<Player> players = new ArrayList<>();
        players.add(createBot(1, "teacher", toPixel(1), toPixel(1), map, pickTeacherStrategy()));
        players.add(createBot(2, "bot-2", toPixel(width - 2), toPixel(1), map, pickOpponentStrategy()));
        players.add(createBot(3, "bot-3", toPixel(1), toPixel(height - 2), map, pickOpponentStrategy()));
        players.add(createBot(4, "bot-4", toPixel(width - 2), toPixel(height - 2), map, pickOpponentStrategy()));
        return players;
    }

    private Player createBot(int id, String name, int posX, int posY, Map map, Strategy strategy) {
        Player player = new Player(
                id,
                name,
                posX,
                posY,
                PlayerState.STOPPED,
                2.0,
                3,
                2,
                map,
                4,
                1,
                true,
                strategy,
                BotDifficulty.MEDIUM
        );
        player.setBotDifficulty(BotDifficulty.MEDIUM);
        player.setState(PlayerState.STOPPED);
        return player;
    }

    private Strategy pickTeacherStrategy() {
        int pick = random.nextInt(3);
        return switch (pick) {
            case 0 -> new SafeStrategy();
            case 1 -> new AggressiveStrategy();
            default -> new StealerStrategy();
        };
    }

    private Strategy pickOpponentStrategy() {
        int pick = random.nextInt(4);
        return switch (pick) {
            case 0 -> new SafeStrategy();
            case 1 -> new AggressiveStrategy();
            case 2 -> new StealerStrategy();
            default -> new QLearningStrategy("q-opponent");
        };
    }

    private SupervisedAction inferAction(
            Player player,
            int previousX,
            int previousY,
            int previousBombStock,
            String previousDirection
    ) {
        if (player.getStockBombe() < previousBombStock) {
            return SupervisedAction.PLACE_BOMB;
        }

        int currentX = player.getPosX();
        int currentY = player.getPosY();
        if (currentX != previousX || currentY != previousY) {
            return actionFromDirection(player.getDirection());
        }

        if (!player.getDirection().equals(previousDirection)) {
            return actionFromDirection(player.getDirection());
        }

        return SupervisedAction.WAIT;
    }

    private SupervisedAction actionFromDirection(String direction) {
        return switch (direction) {
            case "N" -> SupervisedAction.MOVE_NORTH;
            case "S" -> SupervisedAction.MOVE_SOUTH;
            case "E" -> SupervisedAction.MOVE_EAST;
            case "W" -> SupervisedAction.MOVE_WEST;
            default -> SupervisedAction.WAIT;
        };
    }

    private void clearTransientCells(Map map) {
        for (ArrayList<Cell> row : map.getMap()) {
            for (Cell cell : row) {
                if (cell.getContent() == Content.BOMB || cell.getContent() == Content.FIRE) {
                    cell.setContent(Content.EMPTY);
                }
            }
        }
    }

    private void maybeSpawnTreasure(Map map) {
        if (random.nextDouble() > 0.05) {
            return;
        }

        int y = 1 + random.nextInt(Math.max(1, map.getMap().size() - 2));
        int x = 1 + random.nextInt(Math.max(1, map.getMap().get(0).size() - 2));
        Cell cell = map.getMap().get(y).get(x);
        if (cell.getContent() == Content.EMPTY) {
            cell.setContent(Content.TREASURE);
        }
    }

    private void replenishBombStocks(List<Player> players) {
        for (Player player : players) {
            if (player.getStockBombe() < player.getStockBombeMax()) {
                player.setStockBombe(player.getStockBombe() + 1);
            }
        }
    }

    private int toPixel(int gridCoordinate) {
        return gridCoordinate * Cell.length;
    }
}
