package iut.Entites.AI;

import iut.Game;
import iut.Entites.Player;
import iut.Entites.Strategy;
import iut.BotDifficulty;
import java.util.Random;

/**
 * Stratégie orientée powerup pour un bot en mode solo.
 * Objectif : Trouver et casser les murs rapidement pour récupérer les powerups.
 */
public class StealerStrategy implements Strategy {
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
        
        // Changer de direction régulièrement pour explorer
        changeDirectionCounter--;
        if (changeDirectionCounter <= 0) {
            String[] directions = {"N", "S", "E", "W"};
            currentDirection = directions[random.nextInt(4)];
            player.setDirection(currentDirection);
            
            // Fréquence de changement selon difficulté
            changeDirectionCounter = switch(difficulty) {
                case EASY -> 5;       // Change moins souvent
                case MEDIUM -> 4;     // Change normalement
                case HARD -> 3;       // Change plus souvent pour explorer vite
            };
        } else {
            player.setDirection(currentDirection);
        }
        
        // Poser des bombes pour casser les murs et récupérer les powerups
        double bombProbability = switch(difficulty) {
            case EASY -> 0.08;      // 8% - Casse les murs lentement
            case MEDIUM -> 0.12;    // 12% - Casse les murs normalement
            case HARD -> 0.18;      // 18% - Casse les murs agressivement
        };
        
        if (Math.random() < bombProbability) {
            player.setWantsToPutBomb(true);
        }
    }
}
