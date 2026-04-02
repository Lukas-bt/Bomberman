package iut.Entites;

import iut.Game;

public interface Strategy {
    void execute(Player player, Game game);
    int getTicksSinceCreation();
    void incrementTicks();
}
