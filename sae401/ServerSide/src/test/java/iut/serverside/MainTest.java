package iut.serverside;

import iut.serverside.dispatcher.MessageDispatcherTest;
import iut.serverside.lobby.LobbyManagerTest;
import iut.serverside.lobby.LobbyTest;
import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;

@Suite
@SelectClasses({
	LobbyTest.class,
	LobbyManagerTest.class,
	MessageDispatcherTest.class
})
public class MainTest {
}