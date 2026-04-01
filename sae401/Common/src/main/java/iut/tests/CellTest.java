package iut.tests;

import iut.Cell;
import iut.Content;
import iut.Direction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CellTest {

    @Test
    void defaultConstructor_shouldCreateEmptyCellWithAllWalls() {
        Cell cell = new Cell();

        assertEquals(0, cell.getId());
        assertEquals(Content.EMPTY, cell.getContent());
        assertTrue(cell.hasWall(Direction.NORTH));
        assertTrue(cell.hasWall(Direction.EAST));
        assertTrue(cell.hasWall(Direction.SOUTH));
        assertTrue(cell.hasWall(Direction.WEST));
    }

    @Test
    void constructorWithIdAndContent_shouldSetValues() {
        Cell cell = new Cell(42, Content.TREASURE);

        assertEquals(42, cell.getId());
        assertEquals(Content.TREASURE, cell.getContent());
        assertTrue(cell.hasWall(Direction.NORTH));
        assertTrue(cell.hasWall(Direction.EAST));
        assertTrue(cell.hasWall(Direction.SOUTH));
        assertTrue(cell.hasWall(Direction.WEST));
    }

    @Test
    void setWalls_shouldUpdateEachDirection() {
        Cell cell = new Cell();

        cell.setWalls(Direction.NORTH, false);
        cell.setWalls(Direction.EAST, false);
        cell.setWalls(Direction.SOUTH, true);
        cell.setWalls(Direction.WEST, false);

        assertFalse(cell.hasWall(Direction.NORTH));
        assertFalse(cell.hasWall(Direction.EAST));
        assertTrue(cell.hasWall(Direction.SOUTH));
        assertFalse(cell.hasWall(Direction.WEST));
    }

    @Test
    void setters_shouldUpdateIdAndContent() {
        Cell cell = new Cell();

        cell.setId(12);
        cell.setContent(Content.BOMB);

        assertEquals(12, cell.getId());
        assertEquals(Content.BOMB, cell.getContent());
    }
}