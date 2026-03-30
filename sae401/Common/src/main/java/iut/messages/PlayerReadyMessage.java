package iut.messages;

public class PlayerReadyMessage implements Message {
    private String playerId;

    public PlayerReadyMessage(String playerId) {
        this.playerId = playerId;
    }

    public MessageType getType() {
        return MessageType.PLAYER_READY;
    }

    public String getPlayerId() { return playerId; }
}
