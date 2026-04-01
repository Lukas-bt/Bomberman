package iut.tests;

import iut.messages.MessageType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MessageTypeTest {

    @Test
    void enum_shouldContainExpectedValues() {
        assertEquals(MessageType.MOVE, MessageType.valueOf("MOVE"));
        assertEquals(MessageType.BOMB_PLACED, MessageType.valueOf("BOMB_PLACED"));
        assertEquals(MessageType.BOMB_EXPLODED, MessageType.valueOf("BOMB_EXPLODED"));
        assertEquals(MessageType.WALL_DESTROYED, MessageType.valueOf("WALL_DESTROYED"));
        assertEquals(MessageType.CHAT, MessageType.valueOf("CHAT"));
        assertEquals(MessageType.PLAYER_JOIN, MessageType.valueOf("PLAYER_JOIN"));
        assertEquals(MessageType.PLAYER_LEAVE, MessageType.valueOf("PLAYER_LEAVE"));
        assertEquals(MessageType.PLAYER_DEATH, MessageType.valueOf("PLAYER_DEATH"));
        assertEquals(MessageType.LOBBY_CREATED, MessageType.valueOf("LOBBY_CREATED"));
        assertEquals(MessageType.LOBBY_DELETED, MessageType.valueOf("LOBBY_DELETED"));
        assertEquals(MessageType.LOBBY_LIST, MessageType.valueOf("LOBBY_LIST"));
        assertEquals(MessageType.LOBBY_UPDATE, MessageType.valueOf("LOBBY_UPDATE"));
        assertEquals(MessageType.GAME_START, MessageType.valueOf("GAME_START"));
        assertEquals(MessageType.GAME_END, MessageType.valueOf("GAME_END"));
        assertEquals(MessageType.PLAYER_READY, MessageType.valueOf("PLAYER_READY"));
        assertEquals(MessageType.PLAYER_UNREADY, MessageType.valueOf("PLAYER_UNREADY"));
        assertEquals(MessageType.ERROR, MessageType.valueOf("ERROR"));
        assertEquals(MessageType.ACK, MessageType.valueOf("ACK"));
    }
}
