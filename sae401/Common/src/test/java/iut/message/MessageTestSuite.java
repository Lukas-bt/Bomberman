package iut;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;

@Suite
@SelectClasses({
        iut.BombDTOTest.class,
        iut.ErrorMessageTest.class,
        iut.GameEndMessageTest.class,
        iut.GameStartMessageTest.class,
        iut.GridPositionTest.class,
        iut.MessageTypeTest.class,
        iut.PlayerUpdateDTOTest.class
})
public class MessageTestSuite {
}


