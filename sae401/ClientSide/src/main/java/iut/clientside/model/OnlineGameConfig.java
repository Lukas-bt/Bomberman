package iut.clientside.model;

/**
 * Singleton gérant la configuration d'une partie en ligne (multijoueur) pour le client local.
 * Stocke les paramètres vitaux transmis par le serveur lors du démarrage du jeu pour s'assurer
 * que le client génère le même terrain et apparaît au bon endroit.
 */
public class OnlineGameConfig {
    
    /** L'instance unique du singleton (Anti-pattern ou Singleton Pattern). */
    private static OnlineGameConfig instance;

    /** La graine (seed) générée par le serveur pour la génération procédurale du labyrinthe. */
    private long mapSeed;
    
    /** Indique si le labyrinthe distribué par le serveur contient des obstacles (blocs) destructibles. */
    private boolean withBreakableWalls;
    
    /** Coordonnée X de la case de départ assignée au joueur par le serveur. */
    private int spawnCellX;
    
    /** Coordonnée Y de la case de départ assignée au joueur par le serveur. */
    private int spawnCellY;

    /**
     * Constructeur privé garantissant l'accès unique via {@link #getInstance()}.
     */
    private OnlineGameConfig() {
    }

    /**
     * Obtient (ou crée si inexistante) l'instance unique du module de configuration en ligne.
     * @return L'instance unique de {@link OnlineGameConfig}.
     */
    public static OnlineGameConfig getInstance() {
        if (instance == null) {
            instance = new OnlineGameConfig();
        }
        return instance;
    }

    /**
     * Obtient la graine de la carte fixée par le serveur.
     * @return La seed du labyrinthe local.
     */
    public long getMapSeed() {
        return mapSeed;
    }

    /**
     * Définit la graine du système procédural pour dupliquer exactement la carte du serveur sur le client local.
     * @param mapSeed La seed cible.
     */
    public void setMapSeed(long mapSeed) {
        this.mapSeed = mapSeed;
    }

    /**
     * Indique si la carte contiendra des murs cassables.
     * @return true si le mode jeu implique des murs cassables, faux sinon.
     */
    public boolean isWithBreakableWalls() {
        return withBreakableWalls;
    }

    /**
     * Définit l'état du mode blocs destructibles selon les indications du serveur.
     * @param withBreakableWalls L'état voulu du mode de jeu.
     */
    public void setWithBreakableWalls(boolean withBreakableWalls) {
        this.withBreakableWalls = withBreakableWalls;
    }

    /**
     * Obtient la coordonnée en ligne / X (colonne) où le joueur doit apparaître.
     * @return La position X sur la grille.
     */
    public int getSpawnCellX() {
        return spawnCellX;
    }

    /**
     * Définit la coordonnée X d'apparition du joueur.
     * @param spawnCellX La position X du spawn reçu.
     */
    public void setSpawnCellX(int spawnCellX) {
        this.spawnCellX = spawnCellX;
    }

    /**
     * Obtient la coordonnée en colonne / Y (ligne) où le joueur doit apparaître.
     * @return La position Y sur la grille.
     */
    public int getSpawnCellY() {
        return spawnCellY;
    }

    /**
     * Définit la coordonnée Y d'apparition du joueur.
     * @param spawnCellY La position Y du spawn reçu.
     */
    public void setSpawnCellY(int spawnCellY) {
        this.spawnCellY = spawnCellY;
    }
}