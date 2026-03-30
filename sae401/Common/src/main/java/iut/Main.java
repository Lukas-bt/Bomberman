package iut;

public class Main {
    public static void main(String[] args) {
        Factory factory = new PerfectMapFactory();
        Map map = factory.createAndGenerateMap(5, 5);
        map.display();
    }
}