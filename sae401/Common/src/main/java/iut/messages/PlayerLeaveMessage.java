package iut.messages;

public class PlayerLeaveMessage implements Message {
    private String playerId;

    public PlayerLeaveMessage(String playerId) {
        this.playerId = playerId;
    }

    public MessageType getType() {
        return MessageType.PLAYER_LEAVE;
    }

    public String getPlayerId() { return playerId; }
}
