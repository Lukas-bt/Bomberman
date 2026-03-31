package iut.messages;

public class BombExplodedMessage implements Message {
    private int x;
    private int y;

    public BombExplodedMessage(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public MessageType getType() {
        return MessageType.BOMB_EXPLODED;
    }

    public int getX() { return x; }
    public int getY() { return y; }
}
