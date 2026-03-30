package worldGeneration;

abstract class Map {
    public abstract void initiateMap(int length, int width);
    public abstract void generateLabyrinth();
    public abstract void display();
}