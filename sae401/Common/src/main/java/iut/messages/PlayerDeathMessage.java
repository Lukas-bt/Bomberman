package iut.messages;

public class PlayerDeathMessage implements Message {
    private String playerId;

    public PlayerDeathMessage(String playerId) {
        this.playerId = playerId;
    }

    public MessageType getType() {
        return MessageType.PLAYER_DEATH;
    }

    public String getPlayerId() { return playerId; }
}
