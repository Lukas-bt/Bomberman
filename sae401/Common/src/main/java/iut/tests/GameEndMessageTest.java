package iut.tests;

import iut.messages.GameEndMessage;
import iut.messages.MessageType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GameEndMessageTest {

    @Test
    void constructor_shouldStoreFields() {
        GameEndMessage message = new GameEndMessage("game-1", "winner-1");

        assertEquals(MessageType.GAME_END, message.getType());
        assertEquals("game-1", message.getGameId());
        assertEquals("winner-1", message.getWinnerId());
    }
}
