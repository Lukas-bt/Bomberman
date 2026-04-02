package iut.serverside.lobby;

import iut.serverside.TestClientHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class LobbyManagerTest {

    @BeforeEach
    void resetSingleton() throws Exception {
        Field instanceField = LobbyManager.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        instanceField.set(null, null);
    }

    @Test
    void defaultLobbyExists() {
        LobbyManager manager = LobbyManager.getInstance();

        List<Lobby> lobbies = manager.getAllLobbies();

        assertFalse(lobbies.isEmpty());
        assertNotNull(manager.getLobbyByName("Arena-0"));
    }

    @Test
    void duplicateNameRejected() {
        LobbyManager manager = LobbyManager.getInstance();

        Lobby duplicate = manager.createLobby("arena-0", 4);

        assertNull(duplicate);
    }

    @Test
    void uniqueNameAccepted() {
        LobbyManager manager = LobbyManager.getInstance();
        String uniqueName = "TestArena-" + System.nanoTime();

        Lobby lobby = manager.createLobby(uniqueName, 3);

        assertNotNull(lobby);
        assertTrue(manager.getAllLobbies().stream().anyMatch(l -> uniqueName.equals(l.getName())));
    }

    @Test
    void clientLookupReturnsLobby() {
        LobbyManager manager = LobbyManager.getInstance();
        Lobby lobby = manager.createLobby("Arena-Client", 4);
        TestClientHandler client = new TestClientHandler("Alice");

        assertNotNull(lobby);
        assertTrue(lobby.join(client));
        assertEquals(lobby, manager.getLobbyByClient(client));
    }

    @Test
    void clientLookupReturnsNull() {
        LobbyManager manager = LobbyManager.getInstance();
        TestClientHandler client = new TestClientHandler("Ghost");

        assertNull(manager.getLobbyByClient(client));
    }

    @Test
    void createLobbyWhenAllFull() {
        LobbyManager manager = LobbyManager.getInstance();
        Lobby defaultLobby = manager.getLobbyByName("Arena-0");

        assertNotNull(defaultLobby);
        assertTrue(defaultLobby.join(new TestClientHandler("P1")));
        assertTrue(defaultLobby.join(new TestClientHandler("P2")));
        assertTrue(defaultLobby.join(new TestClientHandler("P3")));
        assertTrue(defaultLobby.join(new TestClientHandler("P4")));
        assertFalse(defaultLobby.canJoin());

        Lobby created = manager.findOrCreateAvailableLobby();

        assertNotNull(created);
        assertEquals("Arena-1", created.getName());
        assertTrue(created.canJoin());
    }

    @Test
    void availableLobbyReturnedFirst() {
        LobbyManager manager = LobbyManager.getInstance();
        Lobby defaultLobby = manager.getLobbyByName("Arena-0");

        assertNotNull(defaultLobby);

        Lobby available = manager.findOrCreateAvailableLobby();

        assertSame(defaultLobby, available);
    }
}


