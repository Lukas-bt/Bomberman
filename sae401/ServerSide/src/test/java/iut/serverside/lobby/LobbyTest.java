package iut.serverside.lobby;

import iut.messages.ChatMessage;
import iut.serverside.TestClientHandler;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class LobbyTest {

    @Test
    void joinStopsAtMaxPlayers() {
        Lobby lobby = new Lobby("Arena-Test", 2);
        TestClientHandler player1 = new TestClientHandler("Alice");
        TestClientHandler player2 = new TestClientHandler("Bob");
        TestClientHandler player3 = new TestClientHandler("Charlie");

        assertTrue(lobby.join(player1));
        assertTrue(lobby.join(player2));
        assertFalse(lobby.join(player3));
        assertEquals(2, lobby.getPlayerCount());
    }

    @Test
    void joinRejectsWhenRunning() throws Exception {
        Lobby lobby = new Lobby("Arena-Running", 4);
        setLobbyState(lobby);

        boolean joined = lobby.join(new TestClientHandler("Alice"));

        assertFalse(joined);
        assertEquals(0, lobby.getPlayerCount());
    }

    @Test
    void leaveRemovesPlayer() {
        Lobby lobby = new Lobby("Arena-Leave", 4);
        TestClientHandler player = new TestClientHandler("Alice");

        assertTrue(lobby.join(player));
        assertTrue(lobby.hasClient(player));

        lobby.leave(player);

        assertFalse(lobby.hasClient(player));
        assertEquals(0, lobby.getPlayerCount());
    }

    @Test
    void nicknamesUseClientIdFallback() {
        Lobby lobby = new Lobby("Arena-Names", 4);
        TestClientHandler withoutNickname = new TestClientHandler(null);
        TestClientHandler withNickname = new TestClientHandler("Bob");

        assertTrue(lobby.join(withoutNickname));
        assertTrue(lobby.join(withNickname));

        List<String> nicknames = lobby.getPlayerNicknames();

        assertTrue(nicknames.contains("client-" + withoutNickname.getClientId()));
        assertTrue(nicknames.contains("Bob"));
    }

    @Test
    void formattedListShowsReadyFlag() {
        Lobby lobby = new Lobby("Arena-Ready", 4);
        TestClientHandler player = new TestClientHandler("Alice");

        assertTrue(lobby.join(player));
        lobby.setPlayerReady(player, true);

        List<String> formatted = lobby.getFormattedPlayerList();

        assertEquals(1, formatted.size());
        assertTrue(formatted.get(0).contains("Alice"));
        assertTrue(formatted.get(0).contains("[ PRÊT ]"));
    }

    @Test
    void statusReflectsLobbyState() throws Exception {
        Lobby waitingLobby = new Lobby("Arena-Wait", 2);
        assertEquals("EN ATTENTE", waitingLobby.getStatus());

        Lobby fullLobby = new Lobby("Arena-Full", 1);
        assertTrue(fullLobby.join(new TestClientHandler("Solo")));
        assertEquals("PLEIN", fullLobby.getStatus());

        Lobby runningLobby = new Lobby("Arena-Run", 4);
        setLobbyState(runningLobby);
        assertEquals("EN PARTIE", runningLobby.getStatus());
    }

    @Test
    void broadcastReachesAllPlayers() {
        Lobby lobby = new Lobby("Arena-Broadcast", 4);
        TestClientHandler player1 = new TestClientHandler("Alice");
        TestClientHandler player2 = new TestClientHandler("Bob");
        ChatMessage message = new ChatMessage("Alice", "Hello");

        assertTrue(lobby.join(player1));
        assertTrue(lobby.join(player2));

        lobby.broadcast(message);

        assertEquals(1, player1.getSentMessages().size());
        assertEquals(1, player2.getSentMessages().size());
        assertSame(message, player1.getSentMessages().get(0));
        assertSame(message, player2.getSentMessages().get(0));
    }

    @Test
    void readyAllPlayersStartsCountdown() {
        Lobby lobby = new Lobby("Arena-Countdown", 4);
        TestClientHandler player1 = new TestClientHandler("Alice");
        TestClientHandler player2 = new TestClientHandler("Bob");

        assertTrue(lobby.join(player1));
        assertTrue(lobby.join(player2));

        lobby.setPlayerReady(player1, true);
        lobby.setPlayerReady(player2, true);

        assertEquals(Lobby.State.COUNTDOWN, lobby.getCurrentState());
    }

    @Test
    void unreadyCancelsCountdown() {
        Lobby lobby = new Lobby("Arena-Cancel", 4);
        TestClientHandler player1 = new TestClientHandler("Alice");
        TestClientHandler player2 = new TestClientHandler("Bob");

        assertTrue(lobby.join(player1));
        assertTrue(lobby.join(player2));

        lobby.setPlayerReady(player1, true);
        lobby.setPlayerReady(player2, true);
        assertEquals(Lobby.State.COUNTDOWN, lobby.getCurrentState());

        lobby.setPlayerReady(player2, false);

        assertEquals(Lobby.State.PENDING, lobby.getCurrentState());
        assertTrue(player1.getSentMessages().stream()
                .filter(ChatMessage.class::isInstance)
                .map(ChatMessage.class::cast)
                .anyMatch(msg -> "Compte à rebours annulé.".equals(msg.getContent())));
    }

    @Test
    void leaveDuringCountdownCancels() {
        Lobby lobby = new Lobby("Arena-LeaveCountdown", 4);
        TestClientHandler player1 = new TestClientHandler("Alice");
        TestClientHandler player2 = new TestClientHandler("Bob");

        assertTrue(lobby.join(player1));
        assertTrue(lobby.join(player2));

        lobby.setPlayerReady(player1, true);
        lobby.setPlayerReady(player2, true);
        assertEquals(Lobby.State.COUNTDOWN, lobby.getCurrentState());

        lobby.leave(player2);

        assertEquals(Lobby.State.PENDING, lobby.getCurrentState());
    }

    @Test
    void readyIgnoredForOutsider() {
        Lobby lobby = new Lobby("Arena-Ignore", 4);
        TestClientHandler outsider = new TestClientHandler("Ghost");

        lobby.setPlayerReady(outsider, true);

        assertEquals(0, lobby.getPlayerCount());
        assertEquals(Lobby.State.PENDING, lobby.getCurrentState());
    }

    private void setLobbyState(Lobby lobby) throws Exception {
        Field stateField = Lobby.class.getDeclaredField("currentState");
        stateField.setAccessible(true);
        stateField.set(lobby, Lobby.State.RUNNING);
    }
}