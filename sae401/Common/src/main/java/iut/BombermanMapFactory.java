package projet;

/**
 * Factory pour creer des cartes Bomberman.
 */
public class BombermanMapFactory implements Factory {

    public Map createMap(int length, int width) {
        return new BombermanMap(length, width);
    }

    public Map createAndGenerateMap(int length, int width) {
        Map map = createMap(length, width);
        map.generateLabyrinth();
        return map;
    }

    @Override
    public Map createMap() {
        throw new UnsupportedOperationException("Utilisez createMap(int length, int width)");
    }
}
