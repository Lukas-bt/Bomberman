package iut.tests;

import iut.messages.GameStartMessage;
import iut.messages.MessageType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GameStartMessageTest {

    @Test
    void constructor_shouldStoreFields() {
        GameStartMessage message = new GameStartMessage("game-1");

        assertEquals(MessageType.GAME_START, message.getType());
        assertEquals("game-1", message.getGameId());
    }
}
