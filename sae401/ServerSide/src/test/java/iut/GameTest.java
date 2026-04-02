package iut;

import iut.Entites.Bomb;
import iut.Entites.Player;
import iut.Entites.PlayerState;
import iut.messages.BombExplodedMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

public class GameTest {

    @BeforeEach
    void resetCellSize() {
        Cell.length = 48;
        Cell.width = 48;
    }

    @Test
    void startsWithEmptyState() {
        Game game = new Game(new TestMap(1, 1));

        assertNotNull(game.getMap());
        assertTrue(game.getPlayers().isEmpty());
        assertTrue(game.getBombs().isEmpty());
    }

    @Test
    void countsOnlyActivePlayers() {
        Game game = new Game(new TestMap(1, 1));
        game.addPlayer(player(1, "Alice", PlayerState.STOPPED, 3, 48, 48));
        game.addPlayer(player(2, "Bob", PlayerState.WALKING, 3, 48, 48));
        game.addPlayer(player(3, "Charlie", PlayerState.DYING, 3, 48, 48));
        game.addPlayer(player(4, "Dana", PlayerState.DEAD, 0, 48, 48));

        assertEquals(2, game.numberPlayer());
    }

    @Test
    void addBombMovesToActiveList() throws Exception {
        Game game = new Game(new TestMap(1, 1));
        TestMap map = (TestMap) game.getMap();
        Cell bombCell = map.getMap().get(1).get(1);
        bombCell.setContent(Content.EMPTY);
        Bomb bomb = new Bomb(bombCell, 1, 3, false, 48, 48);

        game.addBomb(bomb);
        invokePrivate(game, "updateBombs");

        assertEquals(1, game.getBombs().size());
        assertSame(bomb, game.getBombs().get(0));
        assertTrue(bomb.getCountdown() < 3.0);
        assertTrue(bomb.getCountdown() > 2.9);
    }

    @Test
    void explosionDamagesAndNotifies() throws Exception {
        Game game = new Game(new TestMap(1, 1));
        TestMap map = (TestMap) game.getMap();

        prepareCrossMap(map);

        Player victim = new Player(1, "Alice", 48, 0, map);
        victim.setState(PlayerState.STOPPED);
        victim.setHealth(1);
        game.addPlayer(victim);

        AtomicReference<BombExplodedMessage> callback = new AtomicReference<>();
        game.setOnBombExploded(callback::set);

        Bomb bomb = new Bomb(map.getMap().get(1).get(1), 1, 3, true, 48, 48);
        invokePrivate(game, "explodeBomb", new Class<?>[]{Bomb.class}, bomb);

        assertNotNull(callback.get());
        assertEquals(1, callback.get().getX());
        assertEquals(1, callback.get().getY());
        assertTrue(callback.get().getFireCells().stream().anyMatch(cell -> cell.getX() == 1 && cell.getY() == 1));
        assertTrue(callback.get().getAffectedPlayerIds().contains("Alice"));
        assertTrue(callback.get().getDeadPlayerIds().contains("Alice"));
        assertEquals(0, victim.getHealth());
        assertEquals(PlayerState.DYING, victim.getState());
        assertEquals(Content.FIRE, map.getMap().get(1).get(1).getContent());
    }

    @Test
    void endGameDeclaresWinner() throws Exception {
        Game game = new Game(new TestMap(1, 1));
        Player winner = player(1, "Alice", PlayerState.STOPPED, 3, 48, 48);
        Player dead = player(2, "Bob", PlayerState.DEAD, 0, 96, 48);
        game.addPlayer(winner);
        game.addPlayer(dead);

        AtomicReference<String> endedWith = new AtomicReference<>(null);
        game.setOnGameEnded(endedWith::set);

        setPrivateField(game, "running", true);
        invokePrivate(game, "checkEndGame");

        assertEquals(PlayerState.WINNER, winner.getState());
        assertEquals("Alice", endedWith.get());
        assertFalse((Boolean) getPrivateField(game, "running"));
    }

    @Test
    void endGameWithoutAliveReturnsEmptyWinner() throws Exception {
        Game game = new Game(new TestMap(1, 1));
        game.addPlayer(player(1, "Alice", PlayerState.DEAD, 0, 48, 48));
        game.addPlayer(player(2, "Bob", PlayerState.DYING, 0, 96, 48));

        AtomicReference<String> endedWith = new AtomicReference<>("not-called");
        game.setOnGameEnded(endedWith::set);

        setPrivateField(game, "running", true);
        invokePrivate(game, "checkEndGame");

        assertEquals("", endedWith.get());
        assertFalse((Boolean) getPrivateField(game, "running"));
    }

    private Player player(int id, String name, PlayerState state, int health, int posX, int posY) {
        Player player = new Player(id, name, posX, posY, new TestMap(1, 1));
        player.setState(state);
        player.setHealth(health);
        return player;
    }

    private void prepareCrossMap(TestMap map) {
        ArrayList<ArrayList<Cell>> cells = map.getMap();
        for (int y = 0; y < cells.size(); y++) {
            for (int x = 0; x < cells.get(y).size(); x++) {
                cells.get(y).get(x).setContent(Content.WALL);
            }
        }
        cells.get(1).get(1).setContent(Content.BOMB);
        cells.get(0).get(1).setContent(Content.EMPTY);
        cells.get(2).get(1).setContent(Content.EMPTY);
        cells.get(1).get(0).setContent(Content.EMPTY);
        cells.get(1).get(2).setContent(Content.BREAKABLE_WALL);
    }

    private Object invokePrivate(Game game, String methodName) throws Exception {
        Method method = Game.class.getDeclaredMethod(methodName);
        method.setAccessible(true);
        return method.invoke(game);
    }

    private Object invokePrivate(Game game, String methodName, Class<?>[] parameterTypes, Object... args) throws Exception {
        Method method = Game.class.getDeclaredMethod(methodName, parameterTypes);
        method.setAccessible(true);
        return method.invoke(game, args);
    }

    private void setPrivateField(Game game, String fieldName, Object value) throws Exception {
        Field field = Game.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(game, value);
    }

    private Object getPrivateField(Game game, String fieldName) throws Exception {
        Field field = Game.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(game);
    }

    private static class TestMap extends Map {
        TestMap(int length, int width) {
            initGrid(length, width);
        }

        @Override
        public void initiateMap(int length, int width) {
            initGrid(length, width);
        }

        @Override
        public void generateLabyrinthByRandomPathMerging() {
        }

        @Override
        public void generateLabyrinthByAldousBroder() {
        }
    }
}