package iut;

/**
 * Factory pour creer des cartes Bomberman.
 */
public class PerfectMapWithBreakeableWallFactory implements Factory {

    @Override
    public Map createMap(int length, int width) {
        return new PerfectManWithBreakeableWall(length, width);
    }

    public Map createAndGenerateMapByRandomPathMerging(int length, int width) {
        Map map = createMap(length, width);
        map.generateLabyrinthByRandomPathMerging();
        return map;
    }

	@Override
	public Map createAndGenerateMapByAldousBroder(int length, int width) {
        // "Aldous-Broder" est le nom anglais de la methode d'exploration exhaustive.
		Map map = createMap(length,width);
        map.generateLabyrinthByAldousBroder();
		return map;
	}
}
