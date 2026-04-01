package iut.messages;

import iut.Direction;

public class MoveMessage implements Message {
    private String playerId;
    private int x;
    private int y;
    private Direction direction;
    private int spriteId;

    public MoveMessage(String playerId, int x, int y, Direction direction, int spriteId) {
        this.playerId = playerId;
        this.x = x;
        this.y = y;
        this.direction = direction;
        this.spriteId = spriteId;
    }

    public MessageType getType() {
        return MessageType.MOVE;
    }

    public String getPlayerId() {
        return playerId;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public Direction getDirection() {
        return direction;
    }

    public int getSpriteId() {
        return spriteId;
    }
}