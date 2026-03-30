package iut.messages;

public class PlayerUnreadyMessage implements Message {
    private String playerId;

    public PlayerUnreadyMessage(String playerId) {
        this.playerId = playerId;
    }

    public MessageType getType() {
        return MessageType.PLAYER_UNREADY;
    }

    public String getPlayerId() { return playerId; }
}
