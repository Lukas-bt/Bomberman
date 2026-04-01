package iut.tests;

import iut.Cell;
import iut.Content;
import iut.PerfectMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

class PerfectMapTest {

    private PerfectMap map;

    @BeforeEach
    void setUp() {
        map = new PerfectMapFactoryForTest().create();
    }

    @Test
    void createMap_shouldCreateExpectedDimensions() {
        assertEquals(5, map.getMap().size());
        assertEquals(5, map.getMap().get(0).size());
    }

    @Test
    void createMap_shouldInitializeWithWalls() {
        for (ArrayList<Cell> row : map.getMap()) {
            for (Cell cell : row) {
                assertEquals(Content.WALL, cell.getContent());
            }
        }
    }

    @Test
    void generateLabyrinthByRandomPathMerging_shouldProduceNonNullMap() {
        map.generateLabyrinthByRandomPathMerging();

        assertNotNull(map.getMap());
        assertFalse(map.getMap().isEmpty());
    }

    @Test
    void generateLabyrinthByAldousBroder_shouldProduceNonNullMap() {
        map.generateLabyrinthByAldousBroder();

        assertNotNull(map.getMap());
        assertFalse(map.getMap().isEmpty());
    }

    private static class PerfectMapFactoryForTest {
        PerfectMap create() {
            return new PerfectMap(2, 2);
        }
    }
}
