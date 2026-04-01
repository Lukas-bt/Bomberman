package iut.messages;

public class GameStartMessage implements Message {
    private final String gameId;
    private final long mapSeed;
    private final boolean withBreakableWalls;
    private final int spawnCellX;
    private final int spawnCellY;

    public GameStartMessage(String gameId, long mapSeed, boolean withBreakableWalls, int spawnCellX, int spawnCellY) {
        this.gameId = gameId;
        this.mapSeed = mapSeed;
        this.withBreakableWalls = withBreakableWalls;
        this.spawnCellX = spawnCellX;
        this.spawnCellY = spawnCellY;
    }

    @Override
    public MessageType getType() {
        return MessageType.GAME_START;
    }

    public String getGameId() {
        return gameId;
    }

    public long getMapSeed() {
        return mapSeed;
    }

    public boolean isWithBreakableWalls() {
        return withBreakableWalls;
    }

    public int getSpawnCellX() {
        return spawnCellX;
    }

    public int getSpawnCellY() {
        return spawnCellY;
    }
}