package iut.Entites.AI;

import iut.Game;
import iut.Entites.Player;
import iut.Entites.Strategy;
import java.util.Random;

/**
 * Stratégie agressive pour un bot (version simpifiée pour le mode solo).
 */
public class AggressiveStrategy implements Strategy {
    private Random random = new Random();

    @Override
    public void execute(Player player, Game game) {
        // Implémentation simpifiée : le bot se déplace aléatoirement et pose des bombes
        if (game == null) return;
        
        // Choisir une direction aléatoire
        String[] directions = {"N", "S", "E", "W"};
        String dir = directions[random.nextInt(4)];
        player.setDirection(dir);
        
        // Poser une bombe aléatoirement avec probabilité 10%
        if (Math.random() < 0.1) {
            player.putBomb();
        }
    }
}
