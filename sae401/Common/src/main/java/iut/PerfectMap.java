package projet;

/**
 * Classe représentant un labyrinthe parfait sous forme de grille mur/passage.
 * Chaque case de la grille est directement un mur ou un passage.
 */
public class PerfectMap extends Map {

    /**
     * Constructeur package-private pour créer une PerfectMap.
     * Accessible uniquement par les classes du même package (notamment la Factory).
     *
     * @param length la hauteur du labyrinthe
     * @param width  la largeur du labyrinthe
     */
    PerfectMap(int length, int width) {
        super();
        this.map = new java.util.ArrayList<>();
        initiateMap(length, width);
    }

    /**
     * Initialise une grille entièrement murée.
     * Les dimensions réelles sont converties en (2*h+1) x (2*w+1)
     * pour alterner cellules logiques et murs.
     *
     * @param length nombre de cellules logiques en hauteur
     * @param width  nombre de cellules logiques en largeur
     */
    public void initiateMap(int length, int width) {
        initGrid(length, width);
    }

    /**
     * Génération du labyrinthe parfait par fusion aléatoire de chemins.
     */
    public void generateLabyrinthByRandomPathMerging() {
        generateByRandomPathMerging();
        clearSpawnZones();
    }

	@Override
	public void generateLabyrinthByAldousBroder() {
        // "Aldous-Broder" est le nom anglais de la methode d'exploration exhaustive.
		generateByAldousBroder();
		clearSpawnZones();
	}
}