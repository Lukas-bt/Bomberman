package iut.serverside.lobby;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LobbyManagerTest {

    @org.testng.annotations.Test
    void defaultLobby_isPresent() {
        LobbyManager manager = LobbyManager.getInstance();

        List<Lobby> lobbies = manager.getAllLobbies();

        assertFalse(lobbies.isEmpty());
        assertNotNull(manager.getLobbyByName("Arena-0"));
    }

    @Test
    void createLobby_rejectsDuplicateNames() {
        LobbyManager manager = LobbyManager.getInstance();

        Lobby duplicate = manager.createLobby("Arena-0", 4);

        assertNull(duplicate);
    }

    @Test
    void createLobby_acceptsUniqueNames() {
        LobbyManager manager = LobbyManager.getInstance();
        String uniqueName = "TestArena-" + System.nanoTime();

        Lobby lobby = manager.createLobby(uniqueName, 3);

        assertNotNull(lobby);
        assertTrue(manager.getAllLobbies().stream().anyMatch(l -> uniqueName.equals(l.getName())));
    }
}

