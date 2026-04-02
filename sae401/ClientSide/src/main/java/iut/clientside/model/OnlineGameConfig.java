package iut.clientside.model;

/**
 * Stocke la configuration d'une partie en ligne côté client.
 *
 * <p>Cette configuration est alimentée lors de la création/join d'un lobby,
 * puis relue par la vue de jeu pour reconstruire la même map que le serveur
 * (seed, murs cassables, position de spawn).</p>
 */
public class OnlineGameConfig {
    private static OnlineGameConfig instance;

    private long mapSeed;
    private boolean withBreakableWalls;
    private int spawnCellX;
    private int spawnCellY;

    private OnlineGameConfig() {
    }

    /**
     * Retourne l'instance unique de la configuration online.
     */
    public static OnlineGameConfig getInstance() {
        if (instance == null) {
            instance = new OnlineGameConfig();
        }
        return instance;
    }

    /**
     * Retourne le seed de génération de la map.
     */
    public long getMapSeed() {
        return mapSeed;
    }

    /**
     * Définit le seed utilisé pour régénérer exactement la même map côté client.
     */
    public void setMapSeed(long mapSeed) {
        this.mapSeed = mapSeed;
    }

    /**
     * Indique si la map contient des murs cassables.
     */
    public boolean isWithBreakableWalls() {
        return withBreakableWalls;
    }

    /**
     * Active ou non les murs cassables pour la partie online.
     */
    public void setWithBreakableWalls(boolean withBreakableWalls) {
        this.withBreakableWalls = withBreakableWalls;
    }

    /**
     * Coordonnée X de spawn du joueur local (en cases).
     */
    public int getSpawnCellX() {
        return spawnCellX;
    }

    /**
     * Définit la coordonnée X de spawn du joueur local (en cases).
     */
    public void setSpawnCellX(int spawnCellX) {
        this.spawnCellX = spawnCellX;
    }

    /**
     * Coordonnée Y de spawn du joueur local (en cases).
     */
    public int getSpawnCellY() {
        return spawnCellY;
    }

    /**
     * Définit la coordonnée Y de spawn du joueur local (en cases).
     */
    public void setSpawnCellY(int spawnCellY) {
        this.spawnCellY = spawnCellY;
    }
}