package iut.Entites.AI;

import iut.Game;
import iut.Entites.Player;
import iut.Entites.Strategy;

/**
 * Stratégie orientée powerup pour un bot (version simpifiée pour le mode solo).
 */
public class StealerStrategy implements Strategy {

    @Override
    public void execute(Player player, Game game) {
        // Implémentation simpifiée : le bot se déplace aléatoirement et cherche les powerups
        if (game == null) return;
        
        // Poser une bombe moyennement
        if (Math.random() < 0.05) {
            player.putBomb();
        }
    }
}
