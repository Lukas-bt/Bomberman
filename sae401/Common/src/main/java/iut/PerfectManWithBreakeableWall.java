package iut;

import java.util.ArrayList;

/**
 * Carte Bomberman autonome basee sur une grille mur/passage.
 * Elle genere d'abord un labyrinthe parfait puis convertit une partie
 * des cases internes en murs cassables.
 */
public class PerfectManWithBreakeableWall extends Map {

    private static final double BREAKABLE_FROM_PASSAGE_RATIO = 0.60;
    private static final double BREAKABLE_FROM_WALL_RATIO = 0.45;

    public PerfectManWithBreakeableWall(int length, int width) {
        this.map = new ArrayList<>();
        initiateMap(length, width);
    }

    @Override
    public void initiateMap(int length, int width) {
        initGrid(length, width);
    }

    @Override
    public void generateLabyrinthByRandomPathMerging() {
        generateByRandomPathMerging();
        addBreakableWalls();
        clearSpawnZones();
    }
    
    @Override
    public void generateLabyrinthByAldousBroder() {
        // "Aldous-Broder" est le nom anglais de la methode d'exploration exhaustive.
    	generateByAldousBroder();
    	addBreakableWalls();
		clearSpawnZones();
    }

    private void addBreakableWalls() {
        // On modifie toutes les cases internes, mais jamais la bordure externe.
        for (int y = 1; y < mazeHeight - 1; y++) {
            for (int x = 1; x < mazeWidth - 1; x++) {
                if (isSafeStartZone(y, x)) {
                    continue;
                }

                Content content = getCellContent(y, x);
                if (content == Content.EMPTY && random.nextDouble() < BREAKABLE_FROM_PASSAGE_RATIO) {
                    setCellContent(y, x, Content.BREAKABLE_WALL);
                } else if (content == Content.WALL && random.nextDouble() < BREAKABLE_FROM_WALL_RATIO) {
                    setCellContent(y, x, Content.BREAKABLE_WALL);
                }
            }
        }
    }

    private boolean isSafeStartZone(int y, int x) {
        return isSpawnZoneCell(y, x);
    }
}
