package iut.Entites.AI;

import iut.Game;
import iut.Entites.Player;
import iut.Entites.Strategy;
import iut.Entites.PlayerState;
import iut.Cell;
import iut.Content;
import java.util.ArrayList;
import java.util.Random;

/**
 * Stratégie défensive pour un bot en mode solo.
 * Objectif : Survivre jusqu'au 1v1, puis passer en mode agressif.
 * 
 * Priorités:
 * 1. S'éloigner des autres joueurs
 * 2. Casser les murs pour fuir si nécessaire (difficulté haute)
 * 3. Poser des bombes rarement
 */
public class SafeStrategy implements Strategy {
    private Random random = new Random();
    private int changeDirectionCounter = 0;
    private String currentDirection = "N";

    @Override
    public void execute(Player player, Game game) {
        if (game == null) return;
        
        // Compter les joueurs vivants
        int alivePlayerCount = game.numberPlayer();
        
        // Si 1v1, passer en mode agressif
        if (alivePlayerCount <= 2) {
            executeAggressive(player, game);
        } else {
            // Mode survie : s'éloigner des joueurs
            executeSurvival(player, game);
        }
    }
    
    /**
     * Mode survie : s'éloigner des joueurs vivants
     */
    private void executeSurvival(Player player, Game game) {
        ArrayList<ArrayList<Cell>> mapData = game.getMap().getMap();
        int mapHeight = mapData.size();
        int mapWidth = mapData.isEmpty() ? 0 : mapData.get(0).size();
        
        // Trouver les autres joueurs vivants dans un rayon de vision
        int visionRadius = 10; // cases
        int dangerRadius = 8;  // cases
        
        Player nearestThreat = null;
        double minDistance = Double.MAX_VALUE;
        
        for (Player other : game.getPlayers()) {
            if (other != player && other.getState() != PlayerState.DEAD) {
                // Distance en pixels
                double dx = other.getPosX() - player.getPosX();
                double dy = other.getPosY() - player.getPosY();
                double distance = Math.sqrt(dx * dx + dy * dy);
                
                if (distance < minDistance && distance < visionRadius * 32) { // 32 = taille tuile
                    minDistance = distance;
                    nearestThreat = other;
                }
            }
        }
        
        if (nearestThreat != null && minDistance < dangerRadius * 32) {
            // Menace détectée ! Fuir !
            String bestDirection = findBestEscapeDirection(player, nearestThreat, mapData, mapWidth, mapHeight);
            if (bestDirection != null) {
                player.setDirection(bestDirection);
                currentDirection = bestDirection;
                changeDirectionCounter = 3; // Garder cette direction 3 décisions (~300ms)
            }
        } else {
            // Pas de menace proche, explorer normalement
            changeDirectionCounter--;
            if (changeDirectionCounter <= 0) {
                String[] directions = {"N", "S", "E", "W"};
                currentDirection = directions[random.nextInt(4)];
                player.setDirection(currentDirection);
                changeDirectionCounter = 3; // Garder cette direction 3 décisions
            } else {
                player.setDirection(currentDirection);
            }
        }
        
        // Poser une bombe rarement (2%)
        if (Math.random() < 0.02) {
            player.putBomb();
        }
    }
    
    /**
     * Mode agressif : attaquer quand on est seul contre un adversaire
     */
    private void executeAggressive(Player player, Game game) {
        changeDirectionCounter--;
        if (changeDirectionCounter <= 0) {
            String[] directions = {"N", "S", "E", "W"};
            currentDirection = directions[random.nextInt(4)];
            player.setDirection(currentDirection);
            changeDirectionCounter = 2; // Plus agressif, changer plus souvent
        } else {
            player.setDirection(currentDirection);
        }
        
        // Poser des bombes plus souvent (15%)
        if (Math.random() < 0.15) {
            player.putBomb();
        }
    }
    
    /**
     * Trouve la meilleure direction pour s'échapper d'une menace
     * Préfère s'éloigner et casser les murs si nécessaire
     */
    private String findBestEscapeDirection(Player player, Player threat, 
                                           ArrayList<ArrayList<Cell>> mapData, 
                                           int mapWidth, int mapHeight) {
        double playerX = player.getPosX();
        double playerY = player.getPosY();
        double threatX = threat.getPosX();
        double threatY = threat.getPosY();
        
        // Vecteur d'évasion (opposé à la menace)
        double escapeX = playerX - threatX;
        double escapeY = playerY - threatY;
        
        // Normaliser
        double norm = Math.sqrt(escapeX * escapeX + escapeY * escapeY);
        if (norm > 0) {
            escapeX /= norm;
            escapeY /= norm;
        }
        
        // Évaluer les 4 directions
        String[] directions = {"N", "S", "E", "W"};
        double[] scores = new double[4];
        
        for (int i = 0; i < directions.length; i++) {
            String dir = directions[i];
            double dirX = 0, dirY = 0;
            
            if ("N".equals(dir)) dirY = -1;
            else if ("S".equals(dir)) dirY = 1;
            else if ("W".equals(dir)) dirX = -1;
            else if ("E".equals(dir)) dirX = 1;
            
            // Score : produit scalaire avec direction d'évasion
            scores[i] = dirX * escapeX + dirY * escapeY;
            
            // Bonus si la direction est libre
            int tileX = (int) ((playerX + dirX * 32) / 32);
            int tileY = (int) ((playerY + dirY * 32) / 32);
            
            if (tileX >= 0 && tileX < mapWidth && tileY >= 0 && tileY < mapHeight) {
                Cell cell = mapData.get(tileY).get(tileX);
                if (cell.getContent() == Content.EMPTY) {
                    scores[i] += 0.5; // Bonus pour pas de mur
                } else if (cell.getContent() == Content.BREAKABLE_WALL) {
                    // Peut casser le mur pour fuir
                    scores[i] += 0.2; // Bonus mineur (risqué)
                } else {
                    scores[i] = -999; // Pas possible (mur solide)
                }
            }
        }
        
        // Trouver la direction avec le meilleur score
        int bestIdx = 0;
        double bestScore = scores[0];
        for (int i = 1; i < scores.length; i++) {
            if (scores[i] > bestScore) {
                bestScore = scores[i];
                bestIdx = i;
            }
        }
        
        return directions[bestIdx];
    }
}
