package iut.messages;

import iut.Direction;

import static iut.messages.MessageType.MOVE;

public class MoveMessage implements Message {
    private String playerId;
    private Direction direction;

    public MoveMessage(String playerId, Direction direction) {
        this.playerId = playerId;
        this.direction = direction;
    }

    public MessageType getType() {
        return MessageType.MOVE;
    }

    public String getPlayerId() { return playerId; }
    public Direction getDirection() { return direction; }
}
