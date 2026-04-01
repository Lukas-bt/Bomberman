package iut.messages;

public class GameStartMessage implements Message {
    private final String gameId;
    private final long mapSeed;
    private final boolean withBreakableWalls;

    public GameStartMessage(String gameId, long mapSeed, boolean withBreakableWalls) {
        this.gameId = gameId;
        this.mapSeed = mapSeed;
        this.withBreakableWalls = withBreakableWalls;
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
}