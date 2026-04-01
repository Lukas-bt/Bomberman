package iut.tests;

import iut.GridPosition;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GridPositionTest {

    @Test
    void record_shouldExposeCoordinates() {
        GridPosition position = new GridPosition(3, 7);

        assertEquals(3, position.x());
        assertEquals(7, position.y());
    }
}