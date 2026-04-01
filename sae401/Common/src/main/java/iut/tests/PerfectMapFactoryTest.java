package iut.tests;

import iut.Map;
import iut.PerfectMapFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PerfectMapFactoryTest {

    private final PerfectMapFactory factory = new PerfectMapFactory();

    @Test
    void createMap_shouldReturnMap() {
        Map map = factory.createMap(2, 2);

        assertNotNull(map);
        assertEquals(5, map.getMap().size());
        assertEquals(5, map.getMap().get(0).size());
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
