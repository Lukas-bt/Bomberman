package iut.tests;

import iut.Content;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ContentTest {

    @Test
    void enum_shouldContainExpectedValues() {
        assertEquals(Content.EMPTY, Content.valueOf("EMPTY"));
        assertEquals(Content.WALL, Content.valueOf("WALL"));
        assertEquals(Content.BREAKABLE_WALL, Content.valueOf("BREAKABLE_WALL"));
        assertEquals(Content.TREASURE, Content.valueOf("TREASURE"));
        assertEquals(Content.BOMB, Content.valueOf("BOMB"));
        assertEquals(Content.FIRE, Content.valueOf("FIRE"));
        assertEquals(Content.PLAYER, Content.valueOf("PLAYER"));
    }
}