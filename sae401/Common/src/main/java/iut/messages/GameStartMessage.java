package iut.messages;

public class GameStartMessage implements Message {
    private String gameId;

    public GameStartMessage(String gameId) {
        this.gameId = gameId;
    }

    public MessageType getType() {
        return MessageType.GAME_START;
    }

    public String getGameId() { return gameId; }
}
