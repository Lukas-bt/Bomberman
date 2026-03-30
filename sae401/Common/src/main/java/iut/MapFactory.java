package projet;

public class Factory implements Factory {
    @Override
    public Map createMap() {
        return new Map();
    }
}