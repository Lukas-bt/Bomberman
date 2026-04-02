package iut.Entites;

import iut.Cell;
import iut.Content;

public class Bomb {
    private final Cell cell;
    private final int posX;
    private final int posY;
    private double countdown;
    private final int radius;
    private final boolean destroyWalls;
    private final Player owner;

    public Bomb(Cell cell, int radius, double countdown, boolean destroyWalls, int x, int y, Player owner) {
        this.cell = cell;
        this.radius = radius;
        this.countdown = countdown;
        this.destroyWalls = destroyWalls;
        this.posX = x;
        this.posY = y;
        this.owner = owner;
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

    public Player getOwner() {
        return owner;
    }
}
