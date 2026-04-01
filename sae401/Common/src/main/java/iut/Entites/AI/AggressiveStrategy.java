package iut.Entites.AI;

import iut.Game;
import iut.Entites.Player;
import iut.Entites.Strategy;
import iut.Entites.PlayerState;
import iut.Entites.Bomb;
import iut.BotDifficulty;
import java.util.Random;
import java.util.ArrayList;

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
    private int changeDirectionCounter = 3;  // Initialiser à 3, pas 0 !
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
        
        // Chercher le joueur ennemi le plus proche dans la vision radius
        Player nearestEnemy = findNearestEnemy(player, game, difficulty);
        
        // PRIORITÉ : Vérifier danger immédiat de bombes
        boolean inImmediateDanger = isInImmediateDanger(player, game.getBombs());
        
        if (inImmediateDanger) {
            // FUITE URGENTE - changer direction aléatoirement pour fuir
            String[] directions = {"N", "S", "E", "W"};
            currentDirection = directions[random.nextInt(4)];
            player.setDirection(currentDirection);
            changeDirectionCounter = 3;
            
            lastPositionX = player.getPosX();
            lastPositionY = player.getPosY();
            return; // Ne pas poser de bombe si en danger
        }
        
        // Détection de blocage améliorée
        double positionDelta = Math.sqrt(
            Math.pow(player.getPosX() - lastPositionX, 2) + 
            Math.pow(player.getPosY() - lastPositionY, 2)
        );
        
        if (positionDelta < 1.0 && changeDirectionCounter > 0) {
            stuckCounter++;
            if (stuckCounter > 20 && player.getStockBombe() > 0) {
                // Poser une bombe pour casser l'obstacle
                player.setWantsToPutBomb(true);
                stuckCounter = 0;
            } else if (stuckCounter > 10) {
                // Essayer direction opposée
                String oppositeDir = getOppositeDirection(currentDirection);
                currentDirection = oppositeDir;
                player.setDirection(oppositeDir);
                changeDirectionCounter = 4;
                stuckCounter = 0;
            }
        } else {
            stuckCounter = 0;
        }
        
        // Changer de direction : poursuivre un ennemi visible, sinon explorer aléatoirement
        changeDirectionCounter--;
        if (changeDirectionCounter <= 0) {
            if (nearestEnemy != null) {
                currentDirection = getDirectionToward(player, nearestEnemy);
            } else {
                String[] directions = {"N", "S", "E", "W"};
                currentDirection = directions[random.nextInt(4)];
            }
            player.setDirection(currentDirection);
            
            // Durées selon difficulté - différences plus marquées
            changeDirectionCounter = switch(difficulty) {
                case EASY -> 8;       // 267ms - Lent et prévisible
                case MEDIUM -> 4;     // 133ms - Normal
                case HARD -> 2;       // 67ms - Rapide et réactif
            };
        } else {
            player.setDirection(currentDirection);
        }
        
        // Poser des bombes - vérifier stock ET si pas de danger
        if (player.getStockBombe() > 0 && !inImmediateDanger) {
            double bombProbability = switch(difficulty) {
                case EASY -> 0.20;      // 20% - Peu de bombes
                case MEDIUM -> 0.35;    // 35% - Modéré
                case HARD -> 0.55;      // 55% - Très agressif
            };

            // Bonus si un ennemi visible est proche (favorise l'attaque réelle)
            if (nearestEnemy != null) {
                double dx = nearestEnemy.getPosX() - player.getPosX();
                double dy = nearestEnemy.getPosY() - player.getPosY();
                double distanceCases = Math.sqrt(dx * dx + dy * dy) / 32.0;
                if (distanceCases <= 3.0) {
                    bombProbability += 0.25;
                } else if (distanceCases <= 6.0) {
                    bombProbability += 0.10;
                }
            }
            bombProbability = Math.min(0.90, bombProbability);
            
            // Une tentative par frame
            if (Math.random() < bombProbability) {
                player.setWantsToPutBomb(true);
            }
        }
        
        lastPositionX = player.getPosX();
        lastPositionY = player.getPosY();
    }
    
    /**
     * Trouve le joueur ennemi le plus proche dans la vision radius
     */
    private Player findNearestEnemy(Player player, Game game, BotDifficulty difficulty) {
        Player nearestEnemy = null;
        double minDistance = Double.MAX_VALUE;
        
        // Vision radius selon la difficulté (en pixels)
        int visionRadius = switch(difficulty) {
            case EASY -> 5 * 32;      // 5 cases = 160 pixels
            case MEDIUM -> 8 * 32;    // 8 cases = 256 pixels
            case HARD -> 12 * 32;     // 12 cases = 384 pixels
        };
        
        for (Player other : game.getPlayers()) {
            if (other != player && other.getState() != PlayerState.DEAD) {
                double dx = other.getPosX() - player.getPosX();
                double dy = other.getPosY() - player.getPosY();
                double distance = Math.sqrt(dx * dx + dy * dy);
                
                // Appliquer la limite de vision
                if (distance < minDistance && distance < visionRadius) {
                    minDistance = distance;
                    nearestEnemy = other;
                }
            }
        }
        
        return nearestEnemy;
    }
    
    /**
     * Vérifie si le bot est en danger immédiat de bombe (2 cases)
     */
    private boolean isInImmediateDanger(Player player, ArrayList<Bomb> bombs) {
        if (bombs == null || bombs.isEmpty()) {
            return false;
        }
        
        int playerCellX = player.getPosX() / 32;
        int playerCellY = player.getPosY() / 32;
        
        for (Bomb bomb : bombs) {
            int bombCellX = bomb.getPosX() / 32;
            int bombCellY = bomb.getPosY() / 32;
            int bombRadius = bomb.getRadius();
            
            // Danger zone = 2 cases pour réaction rapide
            int dangerZone = 2;
            
            // Vérifier si dans la zone de danger horizontale
            if (playerCellY == bombCellY) {
                int distance = Math.abs(playerCellX - bombCellX);
                if (distance <= dangerZone) {
                    return true;
                }
            }
            
            // Vérifier si dans la zone de danger verticale
            if (playerCellX == bombCellX) {
                int distance = Math.abs(playerCellY - bombCellY);
                if (distance <= dangerZone) {
                    return true;
                }
            }
        }
        
        return false;
    }
    
    /**
     * Retourne la direction opposée
     */
    private String getOppositeDirection(String direction) {
        return switch(direction) {
            case "N" -> "S";
            case "S" -> "N";
            case "E" -> "W";
            case "W" -> "E";
            default -> "N";
        };
    }

    private String getDirectionToward(Player player, Player target) {
        int dx = target.getPosX() - player.getPosX();
        int dy = target.getPosY() - player.getPosY();

        if (Math.abs(dx) >= Math.abs(dy)) {
            return dx >= 0 ? "E" : "W";
        }
        return dy >= 0 ? "S" : "N";
    }
}

