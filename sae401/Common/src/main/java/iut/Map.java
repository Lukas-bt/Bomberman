package iut;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.Random;

abstract public class Map {
    public abstract void initiateMap(int length, int width);
    public abstract void generateLabyrinthByRandomPathMerging();
    public abstract void generateLabyrinthByAldousBroder();

    protected final Random random = new Random();
    protected ArrayList<ArrayList<Cell>> map;
    protected int mazeHeight;
    protected int mazeWidth;

    public ArrayList<ArrayList<Cell>> getMap() {
        return map;
    }

    public void setSeed(long seed) {
        random.setSeed(seed);
    }

    protected void initGrid(int length, int width) {
        if (length <= 0 || width <= 0) {
            throw new IllegalArgumentException("Les dimensions doivent etre strictement positives.");
        }

        this.mazeHeight = 2 * length + 1;
        this.mazeWidth = 2 * width + 1;
        if (this.map == null) {
            this.map = new ArrayList<>();
        }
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

    protected void generateByRandomPathMerging() {
        resetToAllWalls();

        int logicalHeight = getLogicalHeight();
        int logicalWidth = getLogicalWidth();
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

    protected void generateByAldousBroder() {
        // "Aldous-Broder" est le nom anglais de la methode d'exploration exhaustive.
        resetToAllWalls();

        int logicalHeight = getLogicalHeight();
        int logicalWidth = getLogicalWidth();

        boolean[][] visited = new boolean[logicalHeight][logicalWidth];
        Deque<int[]> stack = new ArrayDeque<>();

        int startLy = random.nextInt(logicalHeight);
        int startLx = random.nextInt(logicalWidth);

        visited[startLy][startLx] = true;
        setPassage(toGridCoord(startLy), toGridCoord(startLx));
        stack.push(new int[]{startLy, startLx});

        while (!stack.isEmpty()) {
            int[] current = stack.peek();
            int ly = current[0];
            int lx = current[1];

            ArrayList<int[]> unvisitedNeighbors = new ArrayList<>();

            if (ly > 0 && !visited[ly - 1][lx]) {
                unvisitedNeighbors.add(new int[]{ly - 1, lx});
            }
            if (ly + 1 < logicalHeight && !visited[ly + 1][lx]) {
                unvisitedNeighbors.add(new int[]{ly + 1, lx});
            }
            if (lx > 0 && !visited[ly][lx - 1]) {
                unvisitedNeighbors.add(new int[]{ly, lx - 1});
            }
            if (lx + 1 < logicalWidth && !visited[ly][lx + 1]) {
                unvisitedNeighbors.add(new int[]{ly, lx + 1});
            }

            if (!unvisitedNeighbors.isEmpty()) {
                int[] next = unvisitedNeighbors.get(random.nextInt(unvisitedNeighbors.size()));
                int nLy = next[0];
                int nLx = next[1];

                int currentY = toGridCoord(ly);
                int currentX = toGridCoord(lx);
                int nextY = toGridCoord(nLy);
                int nextX = toGridCoord(nLx);

                setPassage(currentY, currentX);
                setPassage((currentY + nextY) / 2, (currentX + nextX) / 2);
                setPassage(nextY, nextX);

                visited[nLy][nLx] = true;
                stack.push(new int[]{nLy, nLx});
            } else {
                stack.pop();
            }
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

    protected int toGridCoord(int logicalCoord) {
        return 2 * logicalCoord + 1;
    }

    protected int getLogicalHeight() {
        return (mazeHeight - 1) / 2;
    }

    protected int getLogicalWidth() {
        return (mazeWidth - 1) / 2;
    }

    protected void resetToAllWalls() {
        for (ArrayList<Cell> row : map) {
            for (Cell cell : row) {
                cell.setContent(Content.WALL);
            }
        }
    }

    protected void setPassage(int y, int x) {
        setCellContent(y, x, Content.EMPTY);
    }

    protected boolean isInBounds(int y, int x) {
        return y >= 0 && y < mazeHeight && x >= 0 && x < mazeWidth;
    }

    protected Content getCellContent(int y, int x) {
        if (!isInBounds(y, x)) {
            return Content.WALL;
        }
        return map.get(y).get(x).getContent();
    }

    protected void setCellContent(int y, int x, Content content) {
        if (!isInBounds(y, x)) {
            return;
        }
        map.get(y).get(x).setContent(content);
    }

    protected boolean isSpawnZoneCell(int y, int x) {
        int minY = 1;
        int minX = 1;
        int maxY = mazeHeight - 2;
        int maxX = mazeWidth - 2;

        return
            // Coin haut-gauche
            (y == minY && x == minX)
            || (y == minY && x == minX + 1)
            || (y == minY + 1 && x == minX)
            // Coin haut-droit
            || (y == minY && x == maxX)
            || (y == minY && x == maxX - 1)
            || (y == minY + 1 && x == maxX)
            // Coin bas-gauche
            || (y == maxY && x == minX)
            || (y == maxY && x == minX + 1)
            || (y == maxY - 1 && x == minX)
            // Coin bas-droit
            || (y == maxY && x == maxX)
            || (y == maxY && x == maxX - 1)
            || (y == maxY - 1 && x == maxX);
    }

    protected void clearSpawnZones() {
        for (int y = 1; y < mazeHeight - 1; y++) {
            for (int x = 1; x < mazeWidth - 1; x++) {
                if (isSpawnZoneCell(y, x)) {
                    setCellContent(y, x, Content.EMPTY);
                }
            }
        }
    }

    public void display() {
        if (map == null || map.isEmpty()) {
            System.out.println("Le labyrinthe n'est pas initialise.");
            return;
        }

        for (ArrayList<Cell> row : map) {
            StringBuilder line = new StringBuilder();
            for (Cell cell : row) {
                if (cell.getContent() == Content.WALL) {
                    line.append('#');
                } else if (cell.getContent() == Content.BREAKABLE_WALL) {
                    line.append('x');
                } else {
                    line.append('.');
                }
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

    public int[] getCoordonatesByPixel(double pixelX, double pixelY) {
        Cell firstCell = this.map.get(0).get(0);

        if (firstCell.length <= 0 || firstCell.width <= 0) {
            throw new IllegalStateException("Cell.length et Cell.width doivent etre initialises a une valeur > 0");
        }

        int x = (int) (pixelX / firstCell.length);
        int y = (int) (pixelY / firstCell.width);

        if (y < 0 || y >= map.size() || x < 0 || x >= map.get(0).size()) {
            throw new IndexOutOfBoundsException("Coordonnées pixel hors du labyrinthe");
        }
        int[] coordonates = {x,y};
        return coordonates;
    }

}