package iut;

import iut.Cell;
import iut.Content;
import iut.Map;
import iut.PerfectManWithBreakeableWall;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

class PerfectMapWithBreakableWallTest {

    private Map map;

    @BeforeEach
    void setUp() {
        map = new PerfectMapWithBreakableWallFactoryForTest().create();
    }

    @Test
    void createMap_shouldCreateExpectedDimensions() {
        assertEquals(5, map.getMap().size());
        assertEquals(5, map.getMap().get(0).size());
    }

    @Test
    void createMap_shouldContainAtLeastWallsOrEmptyCells() {
        boolean hasWall = false;
        boolean hasEmpty = false;

        for (ArrayList<Cell> row : map.getMap()) {
            for (Cell cell : row) {
                if (cell.getContent() == Content.WALL) {
                    hasWall = true;
                }
                if (cell.getContent() == Content.EMPTY) {
                    hasEmpty = true;
                }
            }
        }

        assertTrue(hasWall || hasEmpty);
    }

    @Test
    void generateLabyrinthByRandomPathMerging_shouldNotFail() {
        assertDoesNotThrow(() -> map.generateLabyrinthByRandomPathMerging());
    }

    @Test
    void generateLabyrinthByAldousBroder_shouldNotFail() {
        assertDoesNotThrow(() -> map.generateLabyrinthByAldousBroder());
    }

    private static class PerfectMapWithBreakableWallFactoryForTest {
        Map create() {
            // CrÃƒÆ’Ã‚Â©ation d'une instance pour les tests avec des petites dimensions
            return new PerfectManWithBreakeableWall(2, 2);
        }
    }
}


