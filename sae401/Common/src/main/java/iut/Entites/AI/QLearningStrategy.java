package iut.Entites.AI;

import iut.Game;
import iut.Entites.Player;
import iut.Entites.Strategy;

/**
 * Stratégie basée sur Q-Learning pour un bot (version simpifiée pour le mode solo).
 */
public class QLearningStrategy implements Strategy {

    @Override
    public void execute(Player player, Game game) {
        // Implémentation simpifiée : le bot se déplace aléatoirement avec une IA basée sur Q-Learning
        if (game == null) return;
        
        // Poser une bombe aléatoirement avec une probabilité moyenne
        if (Math.random() < 0.08) {
            player.putBomb();
        }
    }
}
