package iut.Entites;

import java.util.List;

public interface Strategy {
    void execute(Player player, List<Bomb> bombs, List<Player> players);
    int getTicksSinceCreation();
    void incrementTicks();
}
