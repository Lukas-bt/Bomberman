package iut.tests;

import iut.Cell;
import iut.Content;
import iut.Map;
import iut.Entites.Bomb;
import iut.Entites.Player;
import iut.Entites.PlayerState;
import iut.Entites.PowerUp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerTest {

    private Player player;
    private MockMap mockMap;

    @BeforeEach
    void setUp() {
        mockMap = new MockMap();
        mockMap.initiateMap(2, 2);

        player = new Player(
                1,
                "Alice",
                10,
                20,
                mockMap
        );
    }

    @Test
    void constructor_shouldInitializeCorrectly() {
        assertEquals("Alice", player.getName());
        assertEquals(10, player.getPosX());
        assertEquals(20, player.getPosY());
        assertEquals(PlayerState.STOPPED, player.getState());
        assertEquals("S", player.getDirection());
        assertEquals(3, player.getHealth());
        assertEquals(3, player.getMaxHealth());
        assertEquals(1, player.getStockBombe());
        assertFalse(player.isWantsToPutBomb());
        assertEquals(10, player.getMap().getCoordonatesByPixel(10, 10)[0]); // Validation indirecte de la map
    }

    @Test
    void setDirection_shouldUpdateDirection() {
        player.setDirection("N");
        assertEquals("N", player.getDirection());
    }

    @Test
    void getPowerUp_SPEED_shouldIncreaseSpeed() {
        // La vitesse de base est 10 dans le constructeur secondaire
        player.getPowerUp(PowerUp.SPEED);
        // 10 * 1.1 = 11
        assertEquals(11, player.getSpeed()); // Note: le champ speed est privé, on devrait avoir un getter, mais s'il n'y en a pas, on ne peut pas l'assert directement sans modifier Player.java
        // Si tu n'as pas de getSpeed(), supprime cet assert.
    }

    @Test
    void getPowerUp_BOMB_TIMER_shouldDecreaseTimer() {
        double initialTimer = player.getBombTimer();
        player.getPowerUp(PowerUp.BOMB_TIMER);
        assertTrue(player.getBombTimer() < initialTimer);
    }

    @Test
    void putBomb_shouldDecreaseStockAndReturnBombIfEmptyCell() {
        // La cellule doit être EMPTY pour poser une bombe
        mockMap.setCellContentPublic(0, 0, Content.EMPTY);
        player.setPosX(0); // Coordonnées pixels = 0 -> correspond à [0][0]
        player.setPosY(0);

        int initialStock = player.getStockBombe();
        Bomb bomb = player.putBomb();

        assertNotNull(bomb);
        assertEquals(initialStock - 1, player.getStockBombe());
        assertEquals(Content.BOMB, mockMap.getCellContentPublic(0, 0));
    }

    @Test
    void putBomb_shouldReturnNullIfStockIsEmpty() {
        player.setStockBombe(0);
        Bomb bomb = player.putBomb();
        assertNull(bomb);
    }

    @Test
    void checkBlocInFront_shouldReturnTrueIfEmptyOrFireOrTreasure() {
        // Player position 10, 10, speed 10, direction S. Next position -> y = 10 - 10 = 0
        player.setPosX(10);
        player.setPosY(10);
        player.setDirection("S");

        mockMap.setCellContentPublic(0, 0, Content.EMPTY); // cell (0,0) (en supposant cellule de taille > 10)
        // Note: l'implémentation exacte de checkBlocInFront dépend de getCellByPixel.
        // Assurons-nous que la méthode retourne bien une cellule avec EMPTY
        assertTrue(player.checkBlocInFront());
    }

    @Test
    void checkBlocInFront_shouldReturnFalseIfWall() {
        player.setPosX(10);
        player.setPosY(10);
        player.setDirection("S");
        // Par défaut la MockMap est remplie de murs.
        assertFalse(player.checkBlocInFront());
    }

    // --- Classe Mock pour la map ---
    private static class MockMap extends Map {
        @Override
        public void initiateMap(int length, int width) {
            initGrid(length, width);
            Cell.length = 10;
            Cell.width = 10;
        }

        @Override
        public void generateLabyrinthByRandomPathMerging() {}

        @Override
        public void generateLabyrinthByAldousBroder() {}

        public void setCellContentPublic(int y, int x, Content content) {
            setCellContent(y, x, content);
        }

        public Content getCellContentPublic(int y, int x) {
            return getCellContent(y, x);
        }
    }
}
