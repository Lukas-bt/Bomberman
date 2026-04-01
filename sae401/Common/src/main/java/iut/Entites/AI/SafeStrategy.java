package iut.Entites.AI;

import iut.Game;
import iut.Entites.Player;
import iut.Entites.Strategy;
import iut.Entites.PlayerState;
import iut.BotDifficulty;
import iut.Cell;
import iut.Content;
import java.util.ArrayList;
import java.util.Random;

/**
 * Stratégie défensive pour un bot en mode solo.
 * Objectif : Survivre jusqu'au 1v1, puis passer en mode agressif.
 * 
 * Adaptée selon les 3 niveaux de difficulté :
 * - EASY : Vision réduite (5 cases), réaction lente, peu de fuite
 * - MEDIUM : Vision normale (8 cases), réaction normale, fuite intelligente
 * - HARD : Vision large (12 cases), réaction rapide, fuite aggressive + casse murs
 * 
 * Priorités:
 * 1. Fuir des joueurs proches
 * 2. Casser les murs pour fuir si nécessaire (HARD uniquement)
 * 3. Poser des bombes rarement en mode survie, plus souvent en 1v1
 */
public class SafeStrategy implements Strategy {
    private Random random = new Random();
    private int changeDirectionCounter = 0;
    private String currentDirection = "N";
    private double lastPositionX = 0;
    private double lastPositionY = 0;
    private int stuckCounter = 0;

    @Override
    public void execute(Player player, Game game) {
        if (game == null) return;
        
        // Récupérer la difficulté du bot
        BotDifficulty difficulty = player.getBotDifficulty();
        if (difficulty == null) {
            difficulty = BotDifficulty.MEDIUM; // Par défaut
        }
        
        // Compter les joueurs vivants
        int alivePlayerCount = game.numberPlayer();
        
        // Si 1v1, passer en mode agressif
        if (alivePlayerCount <= 2) {
            executeAggressive(player, game, difficulty);
        } else {
            // Mode survie : s'éloigner des joueurs
            executeSurvival(player, game, difficulty);
        }
    }
    
    /**
     * Mode survie : s'éloigner des joueurs vivants
     */
    private void executeSurvival(Player player, Game game, BotDifficulty difficulty) {
        ArrayList<ArrayList<Cell>> mapData = game.getMap().getMap();
        int mapHeight = mapData.size();
        int mapWidth = mapData.isEmpty() ? 0 : mapData.get(0).size();
        
        // Rayon de vision adapté à la difficulté
        int visionRadius = getVisionRadius(difficulty);
        int dangerRadius = getDangerRadius(difficulty);
        
        // Chercher les menaces
        Player nearestThreat = findNearestThreat(player, game, visionRadius);
        
        if (nearestThreat != null) {
            double dx = nearestThreat.getPosX() - player.getPosX();
            double dy = nearestThreat.getPosY() - player.getPosY();
            double distancePixels = Math.sqrt(dx * dx + dy * dy);
            double distanceCases = distancePixels / 32.0;
            
            // Si menace proche, FUIR !
            if (distanceCases < dangerRadius) {
                // Vérifier si bloqué : si distance de position < 1 pixel après 10 frames
                double positionDelta = Math.sqrt(
                    Math.pow(player.getPosX() - lastPositionX, 2) + 
                    Math.pow(player.getPosY() - lastPositionY, 2)
                );
                
                if (positionDelta < 1.0 && changeDirectionCounter > 0) {
                    stuckCounter++;
                    if (stuckCounter > 10) {
                        // Bloqué ! Changer de direction immédiatement
                        changeDirectionCounter = 0;
                        stuckCounter = 0;
                    }
                } else {
                    stuckCounter = 0;
                }
                
                if (changeDirectionCounter <= 0) {
                    String bestDirection = findBestEscapeDirection(player, nearestThreat, mapData, mapWidth, mapHeight, difficulty);
                    if (bestDirection != null) {
                        player.setDirection(bestDirection);
                        currentDirection = bestDirection;
                        changeDirectionCounter = getDirectionDuration(difficulty);
                    }
                } else {
                    player.setDirection(currentDirection);
                    changeDirectionCounter--;
                }
                
                // En HARD, si blocé, casser un mur pour fuir
                if (difficulty == BotDifficulty.HARD && Math.random() < 0.05) {
                    player.putBomb();
                }
                
                // Mémoriser position
                lastPositionX = player.getPosX();
                lastPositionY = player.getPosY();
                return;
            }
        }
        
        // Pas de menace proche, explorer
        changeDirectionCounter--;
        if (changeDirectionCounter <= 0) {
            String[] directions = {"N", "S", "E", "W"};
            currentDirection = directions[random.nextInt(4)];
            player.setDirection(currentDirection);
            changeDirectionCounter = getDirectionDuration(difficulty);
        } else {
            player.setDirection(currentDirection);
        }
        
        // Poser une bombe rarement selon difficulté
        double bombProbability = switch(difficulty) {
            case EASY -> 0.01;      // 1% en EASY
            case MEDIUM -> 0.015;   // 1.5% en MEDIUM
            case HARD -> 0.02;      // 2% en HARD
        };
        if (Math.random() < bombProbability) {
            player.putBomb();
        }
        
        // Mémoriser position
        lastPositionX = player.getPosX();
        lastPositionY = player.getPosY();
    }
    
    /**
     * Mode agressif : attaquer quand on est seul contre un adversaire
     */
    private void executeAggressive(Player player, Game game, BotDifficulty difficulty) {
        changeDirectionCounter--;
        if (changeDirectionCounter <= 0) {
            String[] directions = {"N", "S", "E", "W"};
            currentDirection = directions[random.nextInt(4)];
            player.setDirection(currentDirection);
            changeDirectionCounter = switch(difficulty) {
                case EASY -> 3;       // Change moins souvent
                case MEDIUM -> 2;     // Change plus souvent
                case HARD -> 1;       // Change très souvent
            };
        } else {
            player.setDirection(currentDirection);
        }
        
        // Poser des bombes plus souvent selon difficulté
        double bombProbability = switch(difficulty) {
            case EASY -> 0.08;      // 8% en EASY
            case MEDIUM -> 0.12;    // 12% en MEDIUM
            case HARD -> 0.20;      // 20% en HARD
        };
        if (Math.random() < bombProbability) {
            player.putBomb();
        }
    }
    
    /**
     * Trouve le joueur le plus proche dans le rayon de vision
     */
    private Player findNearestThreat(Player player, Game game, int visionRadius) {
        Player nearestThreat = null;
        double minDistance = Double.MAX_VALUE;
        
        for (Player other : game.getPlayers()) {
            if (other != player && other.getState() != PlayerState.DEAD) {
                double dx = other.getPosX() - player.getPosX();
                double dy = other.getPosY() - player.getPosY();
                double distance = Math.sqrt(dx * dx + dy * dy);
                
                if (distance < minDistance && distance < visionRadius * 32) { // 32 = taille tuile
                    minDistance = distance;
                    nearestThreat = other;
                }
            }
        }
        
        return nearestThreat;
    }
    
    /**
     * Trouve la meilleure direction pour s'échapper d'une menace
     * Prend en compte la difficulté pour plus ou moins de stratégie
     */
    private String findBestEscapeDirection(Player player, Player threat, 
                                           ArrayList<ArrayList<Cell>> mapData, 
                                           int mapWidth, int mapHeight,
                                           BotDifficulty difficulty) {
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
            
            // Bonus/pénalité selon la difficulté
            if (difficulty == BotDifficulty.HARD) {
                // En HARD, préfère les chemins dégagés
                int tileX = (int) ((playerX + dirX * 32) / 32);
                int tileY = (int) ((playerY + dirY * 32) / 32);
                
                if (tileX >= 0 && tileX < mapWidth && tileY >= 0 && tileY < mapHeight) {
                    Cell cell = mapData.get(tileY).get(tileX);
                    if (cell.getContent() == Content.EMPTY) {
                        scores[i] += 2.0; // Très bon bonus
                    } else if (cell.getContent() == Content.BREAKABLE_WALL) {
                        scores[i] += 0.3; // Peut casser
                    } else {
                        scores[i] = -999; // Pas possible
                    }
                }
            } else if (difficulty == BotDifficulty.MEDIUM) {
                // En MEDIUM, considère les obstacles
                int tileX = (int) ((playerX + dirX * 32) / 32);
                int tileY = (int) ((playerY + dirY * 32) / 32);
                
                if (tileX >= 0 && tileX < mapWidth && tileY >= 0 && tileY < mapHeight) {
                    Cell cell = mapData.get(tileY).get(tileX);
                    if (cell.getContent() == Content.EMPTY) {
                        scores[i] += 0.5; // Petit bonus
                    } else {
                        scores[i] = -999; // Pas possible
                    }
                }
            }
            // En EASY, pas de considération d'obstacles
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
    
    /**
     * Rayon de vision adapté à la difficulté
     */
    private int getVisionRadius(BotDifficulty difficulty) {
        return switch(difficulty) {
            case EASY -> 8;      // 8 cases de vision (était 5)
            case MEDIUM -> 12;   // 12 cases de vision (était 8)
            case HARD -> 16;     // 16 cases de vision (était 12)
        };
    }
    
    /**
     * Rayon de danger (distance pour déclencher la fuite)
     */
    private int getDangerRadius(BotDifficulty difficulty) {
        return switch(difficulty) {
            case EASY -> 5;      // Fuit si à 5 cases (était 3)
            case MEDIUM -> 8;    // Fuit si à 8 cases (était 6)
            case HARD -> 12;     // Fuit si à 12 cases (était 10)
        };
    }
    
    /**
     * Durée de la direction actuelle (décisions)
     * À 30 exécutions/sec, on veut les mêmes durées qu'avant :
     * - EASY: ~500ms → 15 décisions
     * - MEDIUM: ~300ms → 9 décisions
     * - HARD: ~200ms → 6 décisions
     */
    private int getDirectionDuration(BotDifficulty difficulty) {
        return switch(difficulty) {
            case EASY -> 15;    // ~500ms à 30 exéc/sec
            case MEDIUM -> 9;   // ~300ms à 30 exéc/sec
            case HARD -> 6;     // ~200ms à 30 exéc/sec
        };
    }
}
