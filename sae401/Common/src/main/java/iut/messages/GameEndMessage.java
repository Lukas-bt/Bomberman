package iut.messages;

public class GameEndMessage implements Message {
    private String gameId;
    private String winnerId;

    public GameEndMessage(String gameId, String winnerId) {
        this.gameId = gameId;
        this.winnerId = winnerId;
    }

    public MessageType getType() {
        return MessageType.GAME_END;
    }

    public String getGameId() { return gameId; }
    public String getWinnerId() { return winnerId; }
}
