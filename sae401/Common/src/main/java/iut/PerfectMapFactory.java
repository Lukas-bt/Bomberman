package iut;

import java.util.ArrayList;

/**
 * Factory pour créer des instances de PerfectMap.
 * Implémente le pattern Factory Method.
 * Ne crée que des PerfectMap initialisées avec dimensions.
 */
public class PerfectMapFactory implements Factory {

    /**
     * Crée et initialise une nouvelle PerfectMap avec les dimensions spécifiées.
     * La PerfectMap est créée sans constructeur public.
     *
     * @param length la hauteur du labyrinthe
     * @param width  la largeur du labyrinthe
     * @return une nouvelle PerfectMap initialisée
     */
    @Override
    public Map createMap(int length, int width) {
        Map map = createPerfectMapInstance(length, width);
        return map;
    }

    /**
     * Crée, initialise et génère une PerfectMap avec les dimensions spécifiées.
     *
     * @param length la hauteur du labyrinthe
     * @param width  la largeur du labyrinthe
     * @return une PerfectMap initialisée et générée
     */
    @Override
    public Map createAndGenerateMapByRandomPathMerging(int length, int width) {
        Map map = createPerfectMapInstance(length, width);
        map.generateLabyrinthByRandomPathMerging();
        return map;
    }
    
    @Override
    public Map createAndGenerateMapByAldousBroder(int length,int width) {
		// "Aldous-Broder" est le nom anglais de la methode d'exploration exhaustive.
    	Map map = createPerfectMapInstance(length,width);
        map.generateLabyrinthByAldousBroder();
    	return map;
    }

    /**
     * Méthode privée pour créer une instance de PerfectMap initialisée.
     * Simule un constructeur sans utiliser 'new PerfectMap()'.
     *
     * @param length la hauteur du labyrinthe
     * @param width  la largeur du labyrinthe
     * @return une PerfectMap initialisée
     */
    private Map createPerfectMapInstance(int length, int width) {
        // Création via réflexion ou utilisation directe du constructeur package-private si disponible
        PerfectMap map = new PerfectMap(length, width);
        return map;
    }

	
}