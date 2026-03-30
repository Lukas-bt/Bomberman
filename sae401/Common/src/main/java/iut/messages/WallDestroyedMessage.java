package iut.messages;

public class WallDestroyedMessage implements Message {
    private int x;
    private int y;

    public WallDestroyedMessage(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public MessageType getType() {
        return MessageType.WALL_DESTROYED;
    }

    public int getX() { return x; }
    public int getY() { return y; }
}
