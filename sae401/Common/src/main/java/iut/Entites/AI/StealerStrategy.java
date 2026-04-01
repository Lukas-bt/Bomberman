package iut.Entites.AI;

import iut.Game;
import iut.Entites.Player;
import iut.Entites.Strategy;
import java.util.Random;

/**
 * Stratégie orientée powerup pour un bot (version simpifiée pour le mode solo).
 */
public class StealerStrategy implements Strategy {
    private Random random = new Random();

    @Override
    public void execute(Player player, Game game) {
        // Implémentation simpifiée : le bot se déplace aléatoirement et cherche les powerups
        if (game == null) return;
        
        // Choisir une direction aléatoire
        String[] directions = {"N", "S", "E", "W"};
        String dir = directions[random.nextInt(4)];
        player.setDirection(dir);
        
        // Poser une bombe moyennement avec probabilité 5%
        if (Math.random() < 0.05) {
            player.putBomb();
        }
    }
}
