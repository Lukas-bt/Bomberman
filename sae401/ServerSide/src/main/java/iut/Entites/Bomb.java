package iut.Entites;

import iut.Cell;
import iut.Content;
import iut.Map;

public class Bomb {
    private Cell cell;
    private int posX;
    private int posY;
    private double countdown;
    private int radius;
    private Map map;
    private boolean destroyWalls;

    public Bomb(Cell cell, int radius, int countdown, Map map, boolean destroyWalls, int x, int y) {
        this.cell = cell;
        this.radius = radius;
        this.countdown = countdown;
        this.map = map;
        this.destroyWalls = destroyWalls;
        this.posX = x;
        this.posY = y;
    }

    public void explode() {
        // La cellule de la bombe elle-même
        cell.setContent(Content.FIRE);

        // Les 4 directions : [dx, dy]
        int[][] directions = {
                {0, -Cell.length},  // Nord
                {0,  Cell.length},  // Sud
                {-Cell.width, 0},   // Ouest
                { Cell.width, 0}    // Est
        };

        for (int[] dir : directions) {
            for (int step = 1; step <= radius; step++) {
                int px = posX + dir[0] * step;
                int py = posY + dir[1] * step;

                Cell current = map.getCellByPixel(px, py);
                if (current == null) break;

                Content content = current.getContent();

                if (content == Content.WALL) {
                    break; // On s'arrête, on ne touche pas
                }

                current.setContent(Content.FIRE);

                if (content == Content.BREAKABLE_WALL) {
                    break; // On détruit et on s'arrête dans cette direction
                }
            }
        }
    }

    public Cell getCell() {
        return cell;
    }

    public double getCountdown() {
        return countdown;
    }
    public void setCountdown(double countdown) {
        this.countdown = countdown;
    }

    public int getRadius() {
        return radius;
    }

    public int getPosX() {
        return posX;
    }

    public int getPosY() {
        return posY;
    }

    public boolean isDestroyWalls() {
        return destroyWalls;
    }
}
