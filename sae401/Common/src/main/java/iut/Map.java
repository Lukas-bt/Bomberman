package iut;

public abstract class Map {
    public abstract void initiateMap(int length, int width);
    public abstract void generateLabyrinth();
    public abstract void display();
    public abstract Cell getCellByPixel(int pixelX, int pixelY);
}