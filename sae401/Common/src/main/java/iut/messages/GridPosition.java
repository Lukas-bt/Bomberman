package iut.messages;

import java.io.Serializable;

public class GridPosition implements Serializable {
    private static final long serialVersionUID = 1L;

    private int x;
    private int y;

    public GridPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

}