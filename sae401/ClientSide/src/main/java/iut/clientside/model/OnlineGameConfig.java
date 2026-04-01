package iut.clientside.model;

public class OnlineGameConfig {
    private static OnlineGameConfig instance;

    private long mapSeed;
    private boolean withBreakableWalls;
    private int spawnCellX;
    private int spawnCellY;

    private OnlineGameConfig() {
    }

    public static OnlineGameConfig getInstance() {
        if (instance == null) {
            instance = new OnlineGameConfig();
        }
        return instance;
    }

    public long getMapSeed() {
        return mapSeed;
    }

    public void setMapSeed(long mapSeed) {
        this.mapSeed = mapSeed;
    }

    public boolean isWithBreakableWalls() {
        return withBreakableWalls;
    }

    public void setWithBreakableWalls(boolean withBreakableWalls) {
        this.withBreakableWalls = withBreakableWalls;
    }

    public int getSpawnCellX() {
        return spawnCellX;
    }

    public void setSpawnCellX(int spawnCellX) {
        this.spawnCellX = spawnCellX;
    }

    public int getSpawnCellY() {
        return spawnCellY;
    }

    public void setSpawnCellY(int spawnCellY) {
        this.spawnCellY = spawnCellY;
    }
}