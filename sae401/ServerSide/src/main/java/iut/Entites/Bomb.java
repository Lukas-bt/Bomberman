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
    private boolean destroyWalls;

    public Bomb(Cell cell, int radius, int countdown, boolean destroyWalls, int x, int y) {
        this.cell = cell;
        this.radius = radius;
        this.countdown = countdown;
        this.destroyWalls = destroyWalls;
        this.posX = x;
        this.posY = y;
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
