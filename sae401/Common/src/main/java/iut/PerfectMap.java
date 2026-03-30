package projet;

public class PerfectMap extends Map {


    public PerfectMap() {
        super();

    }

    public Map initiateMap(int length, int width) {
        for (int i = 0; i < length; i++) {
            ArrayList<Cell> row = new ArrayList<Cell>();
            for (int j = 0; j < width; j++) {
                row.add(new Cell(Content.BREAKABLE_WALL));
            }
            this.map.add(row);
        }
    }

    public void 
}