package iut.tests;

import iut.Cell;
import iut.Content;
import iut.Entites.Bomb;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BombTest {

    @Test
    void constructor_shouldStoreFields() {
        Cell cell = new Cell(1, Content.EMPTY);
        Bomb bomb = new Bomb(cell, 2, 3, true, 10, 20);

        assertSame(cell, bomb.getCell());
        assertEquals(2, bomb.getRadius());
        assertEquals(3.0, bomb.getCountdown());
        assertTrue(bomb.isDestroyWalls());
        assertEquals(10, bomb.getPosX());
        assertEquals(20, bomb.getPosY());
    }

    @Test
    void setCountdown_shouldUpdateValue() {
        Bomb bomb = new Bomb(new Cell(1, Content.EMPTY), 2, 3, false, 10, 20);

        bomb.setCountdown(1.5);

        assertEquals(1.5, bomb.getCountdown());
    }
}
