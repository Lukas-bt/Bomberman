package projet;

import java.util.ArrayList;
import java.util.Random;

/**
 * Classe représentant un labyrinthe parfait généré avec l'algorithme d'union-find.
 * Hérite de la classe Map et génère un labyrinthe sans cycles.
 */
public class PerfectMap extends Map {

    private ArrayList<ArrayList<Cell>> map;
    private int cellCount; // Nombre total de cellules à unifier
    private int unionCount; // Nombre d'unions effectuées

    /**
     * Constructeur package-private pour créer une PerfectMap.
     * Accessible uniquement par les classes du même package (notamment la Factory).
     *
     * @param length la hauteur du labyrinthe
     * @param width  la largeur du labyrinthe
     */
    PerfectMap(int length, int width) {
        super();
        this.map = new ArrayList<>();
        this.cellCount = length * width;
        this.unionCount = 0;
        initiateMap(length, width);
    }

    /**
     * Initialise la carte avec les dimensions spécifiées.
     * Remplit la carte de cellules avec des IDs uniques (0 à n*m-1).
     * Calcule le nombre total d'unions nécessaires pour fusionner tous les groupes.
     *
     * @param length la hauteur du labyrinthe
     * @param width  la largeur du labyrinthe
     * @return this pour la chaînabilité des méthodes
     */
    public Map initiateMap(int length, int width) {
        int id = 0;
        this.cellCount = length * width;
        this.unionCount = 0;
        
        for (int i = 0; i < length; i++) {
            ArrayList<Cell> row = new ArrayList<>();
            for (int j = 0; j < width; j++) {
                row.add(new Cell(id++, Content.BREAKABLE_WALL));
            }
            this.map.add(row);
        }
        return this;
    }

    /**
     * Génère le labyrinthe en gravant des passages entre les cellules.
     * Le labyrinthe est parfait quand tous les IDs sont unifiés à 0.
     * Nécessite exactement (cellCount - 1) unions pour unifier tous les groupes.
     */
    public void generateLabyrinth() {
        Random random = new Random();
        
        // Continue jusqu'à ce que toutes les cellules soient dans le même groupe
        while (unionCount < cellCount - 1) {
            int y = random.nextInt(map.size());
            int x = random.nextInt(map.get(0).size());
            if (carvePassage(y, x, Direction.randomDirection())) {
                unionCount++;
            }
        }
    }

    /**
     * Grave un passage entre deux cellules adjacentes.
     * Supprime les murs entre la cellule actuelle et sa voisine,
     * puis synchronise les IDs des deux cellules.
     * Ne crée un passage que si la cellule voisine est valide (à l'intérieur du labyrinthe).
     *
     * @param y   la position en y de la cellule courante
     * @param x   la position en x de la cellule courante
     * @param dir la direction vers la cellule voisine
     * @return true si une union a été effectuée (IDs différents), false sinon
     */
    private boolean carvePassage(int y, int x, Direction dir) {
        int[] delta = getDirectionDelta(dir);
        int ny = y + delta[0];
        int nx = x + delta[1];

        // Vérifier que la cellule voisine est bien dans les limites de la carte
        if (!isValidCell(ny, nx)) {
            return false; // Cellule hors limites, pas d'action
        }

        Cell current = map.get(y).get(x);
        Cell neighbor = map.get(ny).get(nx);

        // Vérifier si les deux cellules sont dans des groupes différents
        if (current.getId() == neighbor.getId()) {
            return false; // Déjà dans le même groupe, pas d'union
        }

        // Effectuer l'union : fusionner les deux groupes
        current.setWalls(dir, false);
        neighbor.setWalls(getOppositeDirection(dir), false);

        int smallerId = Math.min(current.getId(), neighbor.getId());
        updateGroupId(smallerId, Math.max(current.getId(), neighbor.getId()));

        return true; // Union effectuée
    }

    /**
     * Vérifie si une cellule est valide (à l'intérieur du labyrinthe).
     *
     * @param y la position en y
     * @param x la position en x
     * @return true si la cellule est à l'intérieur des limites, false sinon
     */
    private boolean isValidCell(int y, int x) {
        return y >= 0 && y < map.size() && x >= 0 && x < map.get(0).size();
    }

    /**
     * Met à jour tous les IDs d'un groupe à une nouvelle valeur.
     * Cette méthode garantit que tous les cellules du même groupe ont le même ID.
     *
     * @param newId   le nouvel ID du groupe
     * @param oldId   l'ancien ID du groupe à remplacer
     */
    private void updateGroupId(int newId, int oldId) {
        for (ArrayList<Cell> row : map) {
            for (Cell cell : row) {
                if (cell.getId() == oldId) {
                    cell.setId(newId);
                }
            }
        }
    }

    /**
     * Retourne les coordonnées de déplacement pour une direction donnée.
     *
     * @param dir la direction
     * @return un tableau [dy, dx] représentant le déplacement
     */
    private int[] getDirectionDelta(Direction dir) {
        return switch (dir) {
            case NORTH -> new int[]{-1, 0};
            case SOUTH -> new int[]{1, 0};
            case EAST -> new int[]{0, 1};
            case WEST -> new int[]{0, -1};
        };
    }

    /**
     * Retourne la direction opposée à celle donnée.
     *
     * @param dir la direction
     * @return la direction opposée
     */
    private Direction getOppositeDirection(Direction dir) {
        return switch (dir) {
            case NORTH -> Direction.SOUTH;
            case SOUTH -> Direction.NORTH;
            case EAST -> Direction.WEST;
            case WEST -> Direction.EAST;
        };
    }

    /**
     * Affiche le labyrinthe dans la console en utilisant des caractères ASCII.
     * Format :
     * - '+' pour les coins
     * - '-' pour les murs horizontaux
     * - '|' pour les murs verticaux
     * - ' ' pour les passages
     */
    public void display() {
        if (map == null || map.isEmpty()) {
            System.out.println("Le labyrinthe n'est pas initialisé.");
            return;
        }

        int rows = map.size();
        int cols = map.get(0).size();

        // Afficher le labyrinthe
        for (int y = 0; y < rows; y++) {
            // Ligne supérieure (murs nord et coins)
            for (int x = 0; x < cols; x++) {
                System.out.print("+");
                Cell cell = map.get(y).get(x);
                if (hasWall(cell, Direction.NORTH)) {
                    System.out.print("---");
                } else {
                    System.out.print("   ");
                }
            }
            System.out.println("+");

            // Ligne des cellules (murs est/ouest)
            for (int x = 0; x < cols; x++) {
                Cell cell = map.get(y).get(x);
                if (hasWall(cell, Direction.WEST)) {
                    System.out.print("|");
                } else {
                    System.out.print(" ");
                }
                System.out.print("   ");
            }
            System.out.println("|");
        }

        // Dernière ligne (murs sud)
        for (int x = 0; x < cols; x++) {
            System.out.print("+---");
        }
        System.out.println("+");
    }

    /**
     * Vérifie si une cellule a un mur dans la direction spécifiée.
     *
     * @param cell la cellule
     * @param dir  la direction
     * @return true si la cellule a un mur dans cette direction
     */
    private boolean hasWall(Cell cell, Direction dir) {
        return cell.hasWall(dir);
    }

    public Cell getCellByPixel(Map map, double pixelX, double pixelY) {
        Cell cell = map.get(0).get(0)
        int x = (int)(pixelX / cell.length);
        int y = (int)(pixelY / cell.width);

        return map.get(y).get(x);
    }
}