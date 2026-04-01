package iut;

/**
 * Classe représentant une cellule du labyrinthe.
 * Chaque cellule a un ID, un contenu, et 4 murs (NORD, EST, SUD, OUEST).
 */
public class Cell {
    private Content content;
    private PowerUpType powerUpType;
    private int id;
    public static int length = 48;
    public static int width = 48;
    private Boolean[] walls; // [NORTH, EAST, SOUTH, WEST]

    /**
     * Constructeur par défaut.
     */
    public Cell() {
        this.content = Content.EMPTY;
        this.id = 0;
        this.walls = new Boolean[]{true, true, true, true}; // N, E, S, W
        this.powerUpType = null;
    }

    /**
     * Constructeur avec ID et contenu.
     *
     * @param id      l'identifiant de la cellule
     * @param content le contenu de la cellule
     */
    public Cell(int id, Content content) {
        this.content = content;
        this.id = id;
        this.walls = new Boolean[]{true, true, true, true}; // N, E, S, W
        this.powerUpType = null;
    }

    /**
     * Constructeur avec ID, contenu et murs.
     *
     * @param id    l'identifiant de la cellule
     * @param content le contenu de la cellule
     * @param walls les murs de la cellule
     */
    public Cell(int id, Content content, Boolean[] walls) {
        this.id = id;
        this.content = content;
        this.walls = walls;
        this.powerUpType = null;
    }

    /**
     * Définit l'état d'un mur dans une direction.
     *
     * @param direction la direction
     * @param hasWall   true si le mur existe, false sinon
     */
    public void setWalls(Direction direction, Boolean hasWall) {
        switch (direction) {
            case NORTH:
                this.walls[0] = hasWall;
                break;
            case EAST:
                this.walls[1] = hasWall;
                break;
            case SOUTH:
                this.walls[2] = hasWall;
                break;
            case WEST:
                this.walls[3] = hasWall;
                break;
        }
    }

    /**
     * Retourne l'identifiant de la cellule.
     *
     * @return l'ID de la cellule
     */
    public int getId() {
        return this.id;
    }

    /**
     * Définit l'identifiant de la cellule.
     *
     * @param id le nouvel ID
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * Vérifie si une cellule a un mur dans une direction donnée.
     *
     * @param direction la direction
     * @return true si le mur existe, false sinon
     */
    public boolean hasWall(Direction direction) {
        return switch (direction) {
            case NORTH -> this.walls[0];
            case EAST -> this.walls[1];
            case SOUTH -> this.walls[2];
            case WEST -> this.walls[3];
        };
    }

    /**
     * Retourne le contenu de la cellule.
     *
     * @return le contenu
     */
    public Content getContent() {
        return this.content;
    }

    /**
     * Définit le contenu de la cellule.
     *
     * @param content le nouveau contenu
     */
    public void setContent(Content content) {
        this.content = content;
    }

    public PowerUpType getPowerUpType() {
        return powerUpType;
    }

    public void setPowerUpType(PowerUpType powerUpType) {
        this.powerUpType = powerUpType;
    }

    public boolean hasPowerUp() {
        return powerUpType != null;
    }

    public void clearPowerUp() {
        this.powerUpType = null;
    }
}
