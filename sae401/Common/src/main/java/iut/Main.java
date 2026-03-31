package iut;

public class Main {
    public static void main(String[] args) {
        PerfectMapFactory factory = new PerfectMapFactory();
        Map map = factory.createAndGenerateMapByRandomPathMerging(10, 10);
        map.display();
        System.out.println();
        map = factory.createAndGenerateMapByAldousBroder(10,10);
        map.display();
        System.out.println();
        PerfectMapWithBreakeableWallFactory factory2 = new PerfectMapWithBreakeableWallFactory();
        Map map2 = factory2.createAndGenerateMapByRandomPathMerging(10,10);
        map2.display();
        System.out.println();
        map2 = factory2.createAndGenerateMapByAldousBroder(10,10);
        map2.display();

    }
}