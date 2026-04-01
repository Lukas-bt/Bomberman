package iut.Entites.AI;

import iut.Game;
import iut.Entites.Player;
import iut.Entites.Strategy;

/**
 * Stratégie défensive pour un bot (version simpifiée pour le mode solo).
 */
public class SafeStrategy implements Strategy {

    @Override
    public void execute(Player player, Game game) {
        // Implémentation simpifiée : le bot se déplace aléatoirement mais pose des bombes rarement
        if (game == null) return;
        
        // Poser une bombe rarement
        if (Math.random() < 0.02) {
            player.putBomb();
        }
    }
}
