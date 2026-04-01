package iut.tests;

import iut.Entites.PowerUp;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PowerUpTest {

    @Test
    void enum_shouldContainExpectedValues() {
        assertEquals(PowerUp.SPEED, PowerUp.valueOf("SPEED"));
        assertEquals(PowerUp.BOMB_TIMER, PowerUp.valueOf("BOMB_TIMER"));
        assertEquals(PowerUp.BOMB_RADIUS, PowerUp.valueOf("BOMB_RADIUS"));
        assertEquals(PowerUp.DESTROY_WALL, PowerUp.valueOf("DESTROY_WALL"));
    }
}
