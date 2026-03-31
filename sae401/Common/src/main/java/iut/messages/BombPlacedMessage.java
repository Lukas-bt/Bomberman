package iut.messages;

public class BombPlacedMessage implements Message {
    private String playerId;
    private int x;
    private int y;

    public BombPlacedMessage(String playerId, int x, int y) {
        this.playerId = playerId;
        this.x = x;
        this.y = y;
    }

    public MessageType getType() {
        return MessageType.BOMB_PLACED;
    }

    public String getPlayerId() { return playerId; }
    public int getX() { return x; }
    public int getY() { return y; }
}
