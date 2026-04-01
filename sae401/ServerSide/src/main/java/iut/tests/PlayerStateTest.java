package iut.tests;

import iut.Entites.PlayerState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerStateTest {

    @Test
    void enum_shouldContainExpectedValues() {
        assertEquals(PlayerState.DEAD, PlayerState.valueOf("DEAD"));
        assertEquals(PlayerState.DYING, PlayerState.valueOf("DYING"));
        assertEquals(PlayerState.WALKING, PlayerState.valueOf("WALKING"));
        assertEquals(PlayerState.STOPPED, PlayerState.valueOf("STOPPED"));
        assertEquals(PlayerState.WINNER, PlayerState.valueOf("WINNER"));
    }
}
