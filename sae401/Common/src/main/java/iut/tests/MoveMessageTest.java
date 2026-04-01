package iut.tests;

import iut.Direction;
import iut.messages.MessageType;
import iut.messages.MoveMessage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MoveMessageTest {

    @Test
    void constructor_shouldStoreFields() {
        MoveMessage message = new MoveMessage("player-1", 4, 9, Direction.NORTH);

        assertEquals(MessageType.MOVE, message.getType());
        assertEquals("player-1", message.getPlayerId());
        assertEquals(4, message.getX());
        assertEquals(9, message.getY());
        assertEquals(Direction.NORTH, message.getDirection());
    }
}
