package iut.Entites.AI;

import iut.Game;
import iut.Entites.Player;
import iut.Entites.Strategy;
import iut.BotDifficulty;
import java.util.Random;

/**
 * Stratégie agressive pour un bot en mode solo - 1v1.
 * Objectif : Dominer en posant beaucoup de bombes et en harcelant l'adversaire.
 * 
 * Le bot devient TRÈS agressif en 1v1 :
 * - Pose des bombes très souvent (jusqu'à 50%+ selon difficulté)
 * - Change de direction plus souvent pour circuler vite
 * - Reste en mouvement constant pour éviter ses propres bombes
 */
public class AggressiveStrategy implements Strategy {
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
        
        // Changer de direction rapidement pour circuler dans le labyrinthe
        changeDirectionCounter--;
        if (changeDirectionCounter <= 0) {
            String[] directions = {"N", "S", "E", "W"};
            currentDirection = directions[random.nextInt(4)];
            player.setDirection(currentDirection);
            
            // Fréquence de changement selon difficulté
            changeDirectionCounter = switch(difficulty) {
                case EASY -> 4;       // Change relativement souvent
                case MEDIUM -> 3;     // Change plus souvent
                case HARD -> 2;       // Change très souvent pour circuler vite
            };
        } else {
            player.setDirection(currentDirection);
        }
        
        // Poser BEAUCOUP de bombes - Le cœur de la stratégie agressive
        double bombProbability = switch(difficulty) {
            case EASY -> 0.25;      // 25% - Pose une bombe tous les 4 décisions
            case MEDIUM -> 0.40;    // 40% - Pose une bombe 40% des décisions
            case HARD -> 0.50;      // 50% - Pose une bombe la moitié du temps !
        };
        
        // Triple jet de dés pour plus de variabilité dans la pose de bombes
        // Cela crée des "rafales" de bombes (2-3 de suite) qui sont très dangereuses
        for (int i = 0; i < 3; i++) {
            if (Math.random() < bombProbability) {
                player.putBomb();
            }
        }
    }
}

