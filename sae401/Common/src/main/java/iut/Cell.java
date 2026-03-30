package projet;

public class Cell{
    private Content content;
    public static double length = 0;
    public static double width = 0;
    private Boolean[] walls; 

    public Cell() {
        this.content = Content.EMPTY;
        this.walls = new Boolean[]{true, true, true, true}; // N, E, S, W
    }
    public Cell(Content content) {
        this.content = content;
    }
    public Cell(Content content, Boolean[] walls) {
        this.content = content;
        this.walls = walls;
    }
}