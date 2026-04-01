package iut.tests;

import iut.Cell;
import iut.Content;
import iut.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

class MapTest {

    private TestMap map;

    @BeforeEach
    void setUp() {
        map = new TestMap();
        map.initiateMap(2, 2);
        Cell.length = 10;
        Cell.width = 10;
    }

    @Test
    void initiateMap_shouldCreateExpectedDimensions() {
        assertEquals(5, map.getMap().size());
        assertEquals(5, map.getMap().get(0).size());
    }

    @Test
    void initiateMap_shouldFillWithWalls() {
        for (ArrayList<Cell> row : map.getMap()) {
            for (Cell cell : row) {
                assertEquals(Content.WALL, cell.getContent());
            }
        }
    }

    @Test
    void getCellByPixel_shouldReturnCorrectCell() {
        Cell cell = map.getCellByPixelPublic(15, 15);

        assertNotNull(cell);
    }

    @Test
    void getCoordinatesByPixel_shouldReturnCorrectCoordinates() {
        int[] coordinates = map.getCoordinatesByPixelPublic(15, 25);

        assertEquals(1, coordinates[0]);
        assertEquals(2, coordinates[1]);
    }

    @Test
    void getCellByPixel_shouldThrowWhenOutOfBounds() {
        assertThrows(IndexOutOfBoundsException.class, () -> map.getCellByPixelPublic(999, 999));
    }

    @Test
    void getCoordinatesByPixel_shouldThrowWhenCellSizeIsInvalid() {
        Cell.length = 0;
        Cell.width = 0;

        assertThrows(IllegalStateException.class, () -> map.getCoordinatesByPixelPublic(10, 10));
    }

    @Test
    void setCellContent_shouldUpdateCell() {
        map.setCellContentPublic(1, 1, Content.EMPTY);

        assertEquals(Content.EMPTY, map.getMap().get(1).get(1).getContent());
    }

    @Test
    void isInBounds_shouldDetectValidAndInvalidCoordinates() {
        assertTrue(map.isInBoundsPublic(0, 0));
        assertTrue(map.isInBoundsPublic(4, 4));
        assertFalse(map.isInBoundsPublic(-1, 0));
        assertFalse(map.isInBoundsPublic(5, 0));
        assertFalse(map.isInBoundsPublic(0, 5));
    }

    private static class TestMap extends Map {
        @Override
        public void initiateMap(int length, int width) {
            initGrid(length, width);
        }

        @Override
        public void generateLabyrinthByRandomPathMerging() {
            generateByRandomPathMerging();
        }

        @Override
        public void generateLabyrinthByAldousBroder() {
            generateByAldousBroder();
        }

        public void setCellContentPublic(int y, int x, Content content) {
            setCellContent(y, x, content);
        }

        public boolean isInBoundsPublic(int y, int x) {
            return isInBounds(y, x);
        }

        public Cell getCellByPixelPublic(double pixelX, double pixelY) {
            return getCellByPixel(pixelX, pixelY);
        }

        public int[] getCoordinatesByPixelPublic(double pixelX, double pixelY) {
            return getCoordonatesByPixel(pixelX, pixelY);
        }
    }
}