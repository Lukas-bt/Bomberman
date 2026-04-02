package iut;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;

@Suite
@SelectClasses({
        iut.MapTestSuite.class,
        iut.MessageTestSuite.class,
        iut.ComponentsTestSuite.class
})
public class MainTest {
}


