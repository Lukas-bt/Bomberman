package worldGeneration;

public class Main {
    public static void main(String[] args) {
        PerfectMapFactory factory = new PerfectMapFactory();
        Map map = factory.createAndGenerateMap(10, 10);
        map.display();
    }
}