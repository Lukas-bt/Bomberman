package iut.DTO;

import java.io.Serializable;

public class PlayerUpdateDTO implements Serializable {
    private String id;
    private int x;
    private int y;

    public PlayerUpdateDTO(String id, int x, int y) {
        this.id = id;
        this.x = x;
        this.y = y;
    }

    public String getId() { return id; }
    public int getX() { return x; }
    public int getY() { return y; }
}