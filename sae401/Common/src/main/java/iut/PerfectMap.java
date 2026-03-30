package projet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

/**
 * Classe représentant un labyrinthe parfait sous forme de grille mur/passage.
 * Chaque case de la grille est directement un mur ou un passage.
 */
public class PerfectMap extends Map {

    private final Random random;
    private ArrayList<ArrayList<Cell>> map;
    private int mazeHeight;
    private int mazeWidth;

    /**
     * Constructeur package-private pour créer une PerfectMap.
     * Accessible uniquement par les classes du même package (notamment la Factory).
     *
     * @param length la hauteur du labyrinthe
     * @param width  la largeur du labyrinthe
     */
    PerfectMap(int length, int width) {
        super();
        this.random = new Random();
        this.map = new ArrayList<>();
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
        if (length <= 0 || width <= 0) {
            throw new IllegalArgumentException("Les dimensions doivent être strictement positives.");
        }

        this.mazeHeight = 2 * length + 1;
        this.mazeWidth = 2 * width + 1;
        this.map.clear();

        int id = 0;

        for (int i = 0; i < mazeHeight; i++) {
            ArrayList<Cell> row = new ArrayList<>();
            for (int j = 0; j < mazeWidth; j++) {
                row.add(new Cell(id++, Content.WALL));
            }
            this.map.add(row);
        }
    }

    /**
     * Génération du labyrinthe parfait par fusion aléatoire de chemins.
     */
    public void generateLabyrinth() {
        generateByRandomPathMerging();
    }

    private void generateByRandomPathMerging() {
        resetToAllWalls();

        int logicalHeight = (mazeHeight - 1) / 2;
        int logicalWidth = (mazeWidth - 1) / 2;
        int logicalCount = logicalHeight * logicalWidth;

        int[] parent = new int[logicalCount];
        int[] rank = new int[logicalCount];

        for (int i = 0; i < logicalCount; i++) {
            parent[i] = i;
        }

        ArrayList<int[]> edges = new ArrayList<>();
        for (int ly = 0; ly < logicalHeight; ly++) {
            for (int lx = 0; lx < logicalWidth; lx++) {
                if (ly + 1 < logicalHeight) {
                    edges.add(new int[]{ly, lx, ly + 1, lx});
                }
                if (lx + 1 < logicalWidth) {
                    edges.add(new int[]{ly, lx, ly, lx + 1});
                }
            }
        }

        Collections.shuffle(edges, random);

        for (int[] edge : edges) {
            int a = logicalIndex(edge[0], edge[1], logicalWidth);
            int b = logicalIndex(edge[2], edge[3], logicalWidth);

            if (find(parent, a) == find(parent, b)) {
                continue;
            }

            union(parent, rank, a, b);

            int y1 = toGridCoord(edge[0]);
            int x1 = toGridCoord(edge[1]);
            int y2 = toGridCoord(edge[2]);
            int x2 = toGridCoord(edge[3]);

            setPassage(y1, x1);
            setPassage(y2, x2);
            setPassage((y1 + y2) / 2, (x1 + x2) / 2);
        }
    }

    private int find(int[] parent, int x) {
        if (parent[x] != x) {
            parent[x] = find(parent, parent[x]);
        }
        return parent[x];
    }

    private void union(int[] parent, int[] rank, int a, int b) {
        int rootA = find(parent, a);
        int rootB = find(parent, b);

        if (rootA == rootB) {
            return;
        }

        if (rank[rootA] < rank[rootB]) {
            parent[rootA] = rootB;
        } else if (rank[rootA] > rank[rootB]) {
            parent[rootB] = rootA;
        } else {
            parent[rootB] = rootA;
            rank[rootA]++;
        }
    }

    private int logicalIndex(int y, int x, int logicalWidth) {
        return y * logicalWidth + x;
    }

    private int toGridCoord(int logicalCoord) {
        return 2 * logicalCoord + 1;
    }

    private void resetToAllWalls() {
        for (ArrayList<Cell> row : map) {
            for (Cell cell : row) {
                cell.setContent(Content.WALL);
            }
        }
    }

    private void setPassage(int y, int x) {
        map.get(y).get(x).setContent(Content.EMPTY);
    }

    private boolean isLogicalCell(int y, int x) {
        return y > 0 && y < mazeHeight - 1 && x > 0 && x < mazeWidth - 1 && (y % 2 == 1) && (x % 2 == 1);
    }

    /**
     * Affiche le labyrinthe dans la console :
     * '#' = mur, espace = passage.
     */
    public void display() {
        if (map == null || map.isEmpty()) {
            System.out.println("Le labyrinthe n'est pas initialisé.");
            return;
        }

        for (ArrayList<Cell> row : map) {
            StringBuilder line = new StringBuilder();
            for (Cell cell : row) {
                line.append(cell.getContent() == Content.WALL ? '#' : '.');
            }
            System.out.println(line);
        }
    }

    public Cell getCellByPixel(double pixelX, double pixelY) {
        Cell firstCell = this.map.get(0).get(0);
        int x = (int) (pixelX / firstCell.length);
        int y = (int) (pixelY / firstCell.width);

        if (y < 0 || y >= map.size() || x < 0 || x >= map.get(0).size()) {
            throw new IndexOutOfBoundsException("Coordonnées pixel hors du labyrinthe");
        }

        return map.get(y).get(x);
    }
}