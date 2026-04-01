package iut;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CellTest {

    @Test
    void defaultCell_startsEmptyAndWithAllWalls() {
        Cell cell = new Cell();

        assertEquals(Content.EMPTY, cell.getContent());
        assertTrue(cell.hasWall(Direction.NORTH));
        assertTrue(cell.hasWall(Direction.EAST));
        assertTrue(cell.hasWall(Direction.SOUTH));
        assertTrue(cell.hasWall(Direction.WEST));
    }

    @Test
    void setWalls_updatesOnlyRequestedDirection() {
        Cell cell = new Cell();

        cell.setWalls(Direction.EAST, false);

        assertTrue(cell.hasWall(Direction.NORTH));
        assertFalse(cell.hasWall(Direction.EAST));
        assertTrue(cell.hasWall(Direction.SOUTH));
        assertTrue(cell.hasWall(Direction.WEST));
    }

    @Test
    void setters_updateIdAndContent() {
        Cell cell = new Cell();

        cell.setId(42);
        cell.setContent(Content.BREAKABLE_WALL);

        assertEquals(42, cell.getId());
        assertEquals(Content.BREAKABLE_WALL, cell.getContent());
    }
}

