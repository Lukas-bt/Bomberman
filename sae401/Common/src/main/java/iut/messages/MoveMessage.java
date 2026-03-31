package iut.messages;

import iut.Direction;

import static iut.messages.MessageType.MOVE;

public class MoveMessage implements Message {
    private String playerId;
    private int x;
    private int y;
    private Direction direction;

    public MoveMessage(String playerId, int x, int y, Direction direction) {
        this.playerId = playerId;
        this.x = x;
        this.y = y;
        this.direction = direction;
    }

    public MessageType getType() {
        return MessageType.MOVE;
    }

    public String getPlayerId() { return playerId; }
    public int getX() { return x; }
    public int getY() { return y; }
    public Direction getDirection() { return direction; }
}
