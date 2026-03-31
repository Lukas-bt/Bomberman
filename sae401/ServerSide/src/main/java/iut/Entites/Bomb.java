package iut.Entites;

public class Bomb {
    private Cell cell;
    private double countdown;
    private int radius;

    public Bomb(Cell cell, int radius,  int countdown) {
        this.cell = cell;
        this.radius = radius;
        this.countdown = countdown;
    }

    public Cell getCell() {
        return cell;
    }

    public double getCountdown() {
        return countdown;
    }

    public int getRadius() {
        return radius;
    }
}
