package iut;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;

@Suite
@SelectClasses({
        iut.CellTest.class,
        iut.ContentTest.class,
        iut.DirectionTest.class,
        iut.LogLevelTest.class,
        iut.LoggerTest.class
})
public class ComponentsTestSuite {
}


