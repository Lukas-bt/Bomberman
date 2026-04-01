package iut.Entites.AI;

import iut.Game;
import iut.Entites.Player;
import iut.Entites.Strategy;

/**
 * Stratégie agressive pour un bot (version simpifiée pour le mode solo).
 */
public class AggressiveStrategy implements Strategy {

    @Override
    public void execute(Player player, Game game) {
        // Implémentation simpifiée : le bot se déplace aléatoirement et pose des bombes
        if (game == null) return;
        
        // Poser une bombe aléatoirement
        if (Math.random() < 0.1) {
            player.putBomb();
        }
    }
}
