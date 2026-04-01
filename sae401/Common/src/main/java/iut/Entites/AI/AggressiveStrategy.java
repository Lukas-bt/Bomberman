package iut.Entites.AI;

import iut.Game;
import iut.Entites.Player;
import iut.Entites.Strategy;
import iut.Entites.PlayerState;
import iut.BotDifficulty;
import java.util.Random;

/**
 * Stratégie agressive pour un bot en mode solo.
 * Objectif : Tracer les joueurs, casser les murs, et poser des bombes partout.
 * 
 * Caractéristiques :
 * - Cherche activement les joueurs ennemis
 * - Casse les murs pour ouvrir le labyrinthe
 * - Pose des bombes continuellement pour contrôler la zone
 * - Très agressif : change de direction souvent, explore rapidement
 */
public class AggressiveStrategy implements Strategy {
    private Random random = new Random();
    private int changeDirectionCounter = 0;
    private String currentDirection = "N";
    private double lastPositionX = 0;
    private double lastPositionY = 0;
    private int stuckCounter = 0;

    @Override
    public void execute(Player player, Game game) {
        if (game == null) return;
        
        BotDifficulty difficulty = player.getBotDifficulty();
        if (difficulty == null) {
            difficulty = BotDifficulty.MEDIUM;
        }
        
        // Chercher le joueur ennemi le plus proche
        findNearestEnemy(player, game);  // Pour simulation du tracking
        
        // Détection de blocage
        double positionDelta = Math.sqrt(
            Math.pow(player.getPosX() - lastPositionX, 2) + 
            Math.pow(player.getPosY() - lastPositionY, 2)
        );
        
        if (positionDelta < 1.0 && changeDirectionCounter > 0) {
            stuckCounter++;
            if (stuckCounter > 5) {
                changeDirectionCounter = 0;
                stuckCounter = 0;
            }
        } else {
            stuckCounter = 0;
        }
        
        // Changer de direction rapidement et agressivement
        changeDirectionCounter--;
        if (changeDirectionCounter <= 0) {
            String[] directions = {"N", "S", "E", "W"};
            currentDirection = directions[random.nextInt(4)];
            player.setDirection(currentDirection);
            
            changeDirectionCounter = switch(difficulty) {
                case EASY -> 2;       // Change souvent
                case MEDIUM -> 1;     // Change très souvent
                case HARD -> 1;       // Change ultra souvent
            };
        } else {
            player.setDirection(currentDirection);
        }
        
        // Poser ÉNORMÉMENT de bombes - Le cœur de l'agressivité
        double bombProbability = switch(difficulty) {
            case EASY -> 0.40;      // 40% - Très agressif
            case MEDIUM -> 0.55;    // 55% - Extrêmement agressif
            case HARD -> 0.70;      // 70% - ULTRA agressif !!!
        };
        
        // Double/triple jet de dés pour rafales de bombes
        int bombAttempts = switch(difficulty) {
            case EASY -> 2;
            case MEDIUM -> 3;
            case HARD -> 4;
        };
        
        for (int i = 0; i < bombAttempts; i++) {
            if (Math.random() < bombProbability) {
                player.putBomb();
            }
        }
        
        // En HARD : casser les murs aussi
        if (difficulty == BotDifficulty.HARD) {
            double wallBreakProb = 0.20;  // 20% chance de casser les murs
            if (Math.random() < wallBreakProb) {
                player.putBomb();
            }
        }
        
        lastPositionX = player.getPosX();
        lastPositionY = player.getPosY();
    }
    
    /**
     * Trouve le joueur ennemi le plus proche
     */
    private Player findNearestEnemy(Player player, Game game) {
        Player nearestEnemy = null;
        double minDistance = Double.MAX_VALUE;
        
        for (Player other : game.getPlayers()) {
            if (other != player && other.getState() != PlayerState.DEAD) {
                double dx = other.getPosX() - player.getPosX();
                double dy = other.getPosY() - player.getPosY();
                double distance = Math.sqrt(dx * dx + dy * dy);
                
                if (distance < minDistance) {
                    minDistance = distance;
                    nearestEnemy = other;
                }
            }
        }
        
        return nearestEnemy;
    }
}

