package iut.messages;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BombExplodedMessage implements Message {
    private int x;
    private int y;
    private List<GridPosition> fireCells;
    private List<GridPosition> destroyedWalls;
    private List<String> affectedPlayerIds;
    private List<String> deadPlayerIds;

    public BombExplodedMessage(int x, int y) {
        this(x, y, Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
    }

    public BombExplodedMessage(
            int x,
            int y,
            List<GridPosition> fireCells,
            List<GridPosition> destroyedWalls,
            List<String> affectedPlayerIds,
            List<String> deadPlayerIds
    ) {
        this.x = x;
        this.y = y;
        this.fireCells = new ArrayList<>(fireCells);
        this.destroyedWalls = new ArrayList<>(destroyedWalls);
        this.affectedPlayerIds = new ArrayList<>(affectedPlayerIds);
        this.deadPlayerIds = new ArrayList<>(deadPlayerIds);
    }

    public MessageType getType() {
        return MessageType.BOMB_EXPLODED;
    }

    public int getX() { return x; }
    public int getY() { return y; }

    public List<GridPosition> getFireCells() {
        return Collections.unmodifiableList(fireCells);
    }

    public List<GridPosition> getDestroyedWalls() {
        return Collections.unmodifiableList(destroyedWalls);
    }

    public List<String> getAffectedPlayerIds() {
        return Collections.unmodifiableList(affectedPlayerIds);
    }

    public List<String> getDeadPlayerIds() {
        return Collections.unmodifiableList(deadPlayerIds);
    }
}
