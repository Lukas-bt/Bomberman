package iut.messages;

public class PlayerJoinMessage implements Message {
    private String playerId;
    private String playerName;

    public PlayerJoinMessage(String playerId, String playerName) {
        this.playerId = playerId;
        this.playerName = playerName;
    }

    public MessageType getType() {
        return MessageType.PLAYER_JOIN;
    }

    public String getPlayerId() { return playerId; }
    public String getPlayerName() { return playerName; }
}
