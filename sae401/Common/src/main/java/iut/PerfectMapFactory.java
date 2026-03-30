package projet;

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
    public Map createMap(int length, int width) {
        PerfectMap map = createPerfectMapInstance(length, width);
        return map;
    }

    /**
     * Crée, initialise et génère une PerfectMap avec les dimensions spécifiées.
     *
     * @param length la hauteur du labyrinthe
     * @param width  la largeur du labyrinthe
     * @return une PerfectMap initialisée et générée
     */
    public Map createAndGenerateMap(int length, int width) {
        PerfectMap map = createPerfectMapInstance(length, width);
        map.generateLabyrinth();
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

    @Override
    public Map createMap() {
        // Cette méthode n'est pas utilisée pour PerfectMap
        // car elle requiert les dimensions
        throw new UnsupportedOperationException("Utilisez createMap(int length, int width)");
    }
}