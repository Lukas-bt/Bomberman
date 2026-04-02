package iut;

import iut.messages.GameStartMessage;
import iut.messages.MessageType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameStartMessageTest {

    @Test
    void constructor_shouldStoreFields() {
        GameStartMessage message = new GameStartMessage("game-1", 123456L, true, 3, 5);

        assertEquals(MessageType.GAME_START, message.getType());
        assertEquals("game-1", message.getGameId());
        assertEquals(123456L, message.getMapSeed());
        assertTrue(message.isWithBreakableWalls());
        assertEquals(3, message.getSpawnCellX());
        assertEquals(5, message.getSpawnCellY());
    }
}


