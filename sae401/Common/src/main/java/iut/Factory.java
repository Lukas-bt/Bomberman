package projet;

interface Factory {
    public Map createMap(int length, int width);
    public Map createAndGenerateMapByRandomPathMerging(int length, int width);
    public Map createAndGenerateMapByAldousBroder(int length,int width);
}