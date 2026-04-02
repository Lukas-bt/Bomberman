package iut;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;

@Suite
@SelectClasses({
        iut.MapTest.class,
        iut.PerfectMapFactoryTest.class,
        iut.PerfectMapTest.class,
        iut.PerfectMapWithBreakeableWallFactoryTest.class,
        iut.PerfectMapWithBreakableWallTest.class
})
public class MapTestSuite {
}


