package iut.Entites.AI;

import iut.Game;
import iut.Entites.Player;
import iut.Entites.Strategy;
import java.util.Random;

/**
 * Stratégie agressive pour un bot en mode solo.
 */
public class AggressiveStrategy implements Strategy {
    private Random random = new Random();
    private int changeDirectionCounter = 0;
    private String currentDirection = "N";

    @Override
    public void execute(Player player, Game game) {
        // Implémentation simpifiée : le bot se déplace aléatoirement et pose des bombes
        if (game == null) return;
        
        // Changer de direction tous les 60 frames (6 décisions = ~600ms à 10 exéc/sec)
        changeDirectionCounter--;
        if (changeDirectionCounter <= 0) {
            String[] directions = {"N", "S", "E", "W"};
            currentDirection = directions[random.nextInt(4)];
            player.setDirection(currentDirection);
            changeDirectionCounter = 6; // Garder cette direction pendant 6 décisions
        } else {
            player.setDirection(currentDirection);
        }
        
        // Poser une bombe aléatoirement avec probabilité 10%
        if (Math.random() < 0.1) {
            player.putBomb();
        }
    }
}

