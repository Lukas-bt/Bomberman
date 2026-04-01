package iut.tests;

import iut.Map;
import iut.PerfectMapWithBreakeableWallFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PerfectMapWithBreakeableWallFactoryTest {

    private final PerfectMapWithBreakeableWallFactory factory = new PerfectMapWithBreakeableWallFactory();

    @Test
    void createMap_shouldReturnMap() {
        Map map = factory.createMap(2, 2);

        assertNotNull(map);
        assertEquals(5, map.getMap().size());
    }

    @Test
    void createAndGenerateMapByRandomPathMerging_shouldReturnMap() {
        Map map = factory.createAndGenerateMapByRandomPathMerging(2, 2);

        assertNotNull(map);
        assertEquals(5, map.getMap().size());
    }

    @Test
    void createAndGenerateMapByAldousBroder_shouldReturnMap() {
        Map map = factory.createAndGenerateMapByAldousBroder(2, 2);

        assertNotNull(map);
        assertEquals(5, map.getMap().size());
    }
}