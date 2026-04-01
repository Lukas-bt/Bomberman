
package iut;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PerfectMapFactoryTest {

    @Test
    void createMap_initializesExpectedGridSize() {
        PerfectMapFactory factory = new PerfectMapFactory();

        Map map = factory.createMap(3, 4);

        assertEquals(7, map.getMap().size());
        assertEquals(9, map.getMap().get(0).size());
    }

    @Test
    void createMap_withInvalidSize_throwsException() {
        PerfectMapFactory factory = new PerfectMapFactory();

        assertThrows(IllegalArgumentException.class, () -> factory.createMap(0, 4));
        assertThrows(IllegalArgumentException.class, () -> factory.createMap(3, 0));
    }

    @Test
    void generatedMap_clearsSpawnCorners() {
        PerfectMapFactory factory = new PerfectMapFactory();

        Map map = factory.createAndGenerateMapByRandomPathMerging(6, 6);

        int maxY = map.getMap().size() - 2;
        int maxX = map.getMap().get(0).size() - 2;

        assertEquals(Content.EMPTY, map.getMap().get(1).get(1).getContent());
        assertEquals(Content.EMPTY, map.getMap().get(1).get(2).getContent());
        assertEquals(Content.EMPTY, map.getMap().get(2).get(1).getContent());

        assertEquals(Content.EMPTY, map.getMap().get(1).get(maxX).getContent());
        assertEquals(Content.EMPTY, map.getMap().get(1).get(maxX - 1).getContent());
        assertEquals(Content.EMPTY, map.getMap().get(2).get(maxX).getContent());

        assertEquals(Content.EMPTY, map.getMap().get(maxY).get(1).getContent());
        assertEquals(Content.EMPTY, map.getMap().get(maxY).get(2).getContent());
        assertEquals(Content.EMPTY, map.getMap().get(maxY - 1).get(1).getContent());

        assertEquals(Content.EMPTY, map.getMap().get(maxY).get(maxX).getContent());
        assertEquals(Content.EMPTY, map.getMap().get(maxY).get(maxX - 1).getContent());
        assertEquals(Content.EMPTY, map.getMap().get(maxY - 1).get(maxX).getContent());

        long emptyCount = map.getMap().stream()
                .flatMap(row -> row.stream())
                .filter(cell -> cell.getContent() == Content.EMPTY)
                .count();
        assertTrue(emptyCount > 0);
    }
}

