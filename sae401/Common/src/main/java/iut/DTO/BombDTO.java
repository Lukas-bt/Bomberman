package iut.DTO;

import java.io.Serializable;

public class BombDTO implements Serializable {
    private String id;
    private int x;
    private int y;
    private int timer;

    public BombDTO(String id, int x, int y, int timer) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.timer = timer;
    }

    public String getId() { return id; }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getTimer() { return timer; }
}
