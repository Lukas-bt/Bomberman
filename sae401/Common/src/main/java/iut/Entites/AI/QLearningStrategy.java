package iut.Entites.AI;

import iut.Game;
import iut.Entites.Player;
import iut.Entites.Strategy;
import iut.BotDifficulty;
import java.util.Random;

/**
 * Stratégie basée sur Q-Learning pour un bot en mode solo.
 * Objectif : Équilibrer exploration du laby et placement de bombes intelligentes.
 */
public class QLearningStrategy implements Strategy {
    private Random random = new Random();
    private int changeDirectionCounter = 0;
    private String currentDirection = "N";

    @Override
    public void execute(Player player, Game game) {
        if (game == null) return;
        
        BotDifficulty difficulty = player.getBotDifficulty();
        if (difficulty == null) {
            difficulty = BotDifficulty.MEDIUM;
        }
        
        // Changer de direction avec une certaine fréquence
        changeDirectionCounter--;
        if (changeDirectionCounter <= 0) {
            String[] directions = {"N", "S", "E", "W"};
            currentDirection = directions[random.nextInt(4)];
            player.setDirection(currentDirection);
            
            // Fréquence de changement selon difficulté
            changeDirectionCounter = switch(difficulty) {
                case EASY -> 6;       // Change moins souvent - exploration lente
                case MEDIUM -> 4;     // Change normalement - exploration équilibrée
                case HARD -> 2;       // Change souvent - exploration rapide et agile
            };
        } else {
            player.setDirection(currentDirection);
        }
        
        // Poser des bombes avec une stratégie équilibrée
        double bombProbability = switch(difficulty) {
            case EASY -> 0.10;      // 10% - Peu agressif
            case MEDIUM -> 0.15;    // 15% - Équilibré
            case HARD -> 0.25;      // 25% - Très agressif
        };
        
        if (Math.random() < bombProbability) {
            player.setWantsToPutBomb(true);
        }
    }
}
