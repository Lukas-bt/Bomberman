package iut;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PerfectMapWithBreakeableWallFactoryTest {

    @Test
    void generatedMap_containsBreakableWallsAndKeepsSpawnZonesEmpty() {
        PerfectMapWithBreakeableWallFactory factory = new PerfectMapWithBreakeableWallFactory();

        Map map = factory.createAndGenerateMapByRandomPathMerging(8, 8);

        long breakableCount = map.getMap().stream()
                .flatMap(row -> row.stream())
                .filter(cell -> cell.getContent() == Content.BREAKABLE_WALL)
                .count();

        assertTrue(breakableCount > 0);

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
    }
}

