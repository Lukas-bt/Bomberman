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
 * Stratégie défensive/aggressive pour un bot en mode solo.
 * Objectif : Fuir intelligemment ET explorer pour trouver les joueurs.
 * 
 * Adaptée selon les 3 niveaux de difficulté :
 * - EASY : Vision réduite, réaction lente, fuite passive
 * - MEDIUM : Vision moyenne, réaction normale, fuite active + murs cassés
 * - HARD : Vision large, réaction rapide, très agressif (casse murs, pose bombes souvent)
 * 
 * Priorités:
 * 1. Fuir des joueurs/bombes proches
 * 2. Casser les murs pour explorer et créer des chemins d'évasion
 * 3. Poser des bombes pour contrôler le terrain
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
        
        BotDifficulty difficulty = player.getBotDifficulty();
        if (difficulty == null) {
            difficulty = BotDifficulty.MEDIUM;
        }
        
        int alivePlayerCount = game.numberPlayer();
        
        // Mode 1v1 : très agressif
        if (alivePlayerCount <= 2) {
            executeOffensive(player, game, difficulty);
        } else {
            // Mode survie multi-joueur : équilibrer fuite et exploration
            executeSurvival(player, game, difficulty);
        }
    }
    
    /**
     * Mode 1v1 : Très agressif - Tracer et placer des bombes partout
     */
    private void executeOffensive(Player player, Game game, BotDifficulty difficulty) {
        ArrayList<ArrayList<Cell>> mapData = game.getMap().getMap();
        int mapWidth = mapData.isEmpty() ? 0 : mapData.get(0).size();
        int mapHeight = mapData.size();
        
        // Chercher le joueur ennemi
        Player enemy = null;
        for (Player p : game.getPlayers()) {
            if (p != player && p.getState() != PlayerState.DEAD) {
                enemy = p;
                break;
            }
        }
        
        // Calculer distance à l'ennemi
        double distanceToEnemy = Double.MAX_VALUE;
        if (enemy != null) {
            double dx = enemy.getPosX() - player.getPosX();
            double dy = enemy.getPosY() - player.getPosY();
            distanceToEnemy = Math.sqrt(dx * dx + dy * dy) / 32.0;
        }
        
        // Si ennemi très proche : fuir d'abord
        if (enemy != null && distanceToEnemy < getDangerRadius(difficulty)) {
            String escapeDir = findBestEscapeDirection(player, enemy, mapData, mapWidth, mapHeight, difficulty);
            if (escapeDir != null) {
                player.setDirection(escapeDir);
                currentDirection = escapeDir;
                changeDirectionCounter = 2;
            }
        } else {
            // Sinon : tracer vers l'ennemi ou explorer
            changeDirectionCounter--;
            if (changeDirectionCounter <= 0) {
                String[] directions = {"N", "S", "E", "W"};
                currentDirection = directions[random.nextInt(4)];
                player.setDirection(currentDirection);
                changeDirectionCounter = switch(difficulty) {
                    case EASY -> 3;
                    case MEDIUM -> 2;
                    case HARD -> 1;
                };
            } else {
                player.setDirection(currentDirection);
            }
        }
        
        // Poser ÉNORMÉMENT de bombes en 1v1
        double bombProbability = switch(difficulty) {
            case EASY -> 0.35;      // 35%
            case MEDIUM -> 0.50;    // 50%
            case HARD -> 0.65;      // 65%
        };
        
        // Essayer 2 fois pour avoir plus de bombes
        for (int i = 0; i < 2; i++) {
            if (Math.random() < bombProbability) {
                player.setWantsToPutBomb(true);
            }
        }
    }
    
    /**
     * Mode survie multi-joueur : Fuir ET explorer en cassant les murs
     */
    private void executeSurvival(Player player, Game game, BotDifficulty difficulty) {
        ArrayList<ArrayList<Cell>> mapData = game.getMap().getMap();
        int mapHeight = mapData.size();
        int mapWidth = mapData.isEmpty() ? 0 : mapData.get(0).size();
        
        int visionRadius = getVisionRadius(difficulty);
        int dangerRadius = getDangerRadius(difficulty);
        
        Player nearestThreat = findNearestThreat(player, game, visionRadius);
        
        // Menace détectée : fuir agressivement
        if (nearestThreat != null) {
            double dx = nearestThreat.getPosX() - player.getPosX();
            double dy = nearestThreat.getPosY() - player.getPosY();
            double distanceCases = Math.sqrt(dx * dx + dy * dy) / 32.0;
            
            if (distanceCases < dangerRadius) {
                // Vérifier si bloqué
                double positionDelta = Math.sqrt(
                    Math.pow(player.getPosX() - lastPositionX, 2) + 
                    Math.pow(player.getPosY() - lastPositionY, 2)
                );
                
                if (positionDelta < 2.0 && changeDirectionCounter > 0) {
                    stuckCounter++;
                    if (stuckCounter > 5) {
                        changeDirectionCounter = 0;
                        stuckCounter = 0;
                    }
                } else {
                    stuckCounter = 0;
                }
                
                // Recalculer direction toutes les 2-3 décisions
                if (changeDirectionCounter <= 0) {
                    String bestDirection = findBestEscapeDirection(player, nearestThreat, mapData, mapWidth, mapHeight, difficulty);
                    if (bestDirection != null) {
                        player.setDirection(bestDirection);
                        currentDirection = bestDirection;
                        changeDirectionCounter = 2;
                    }
                } else {
                    player.setDirection(currentDirection);
                    changeDirectionCounter--;
                }
                
                // Casser les murs pour fuir (MEDIUM et HARD)
                if (difficulty != BotDifficulty.EASY) {
                    double bombProb = switch(difficulty) {
                        case EASY -> 0.0;
                        case MEDIUM -> 0.15;    // 15% - Casse les murs
                        case HARD -> 0.30;      // 30% - Très agressif
                    };
                    if (Math.random() < bombProb) {
                        player.setWantsToPutBomb(true);
                    }
                }
                
                lastPositionX = player.getPosX();
                lastPositionY = player.getPosY();
                return;
            }
        }
        
        // Pas de menace proche : explorer et casser les murs
        changeDirectionCounter--;
        if (changeDirectionCounter <= 0) {
            String[] directions = {"N", "S", "E", "W"};
            currentDirection = directions[random.nextInt(4)];
            player.setDirection(currentDirection);
            changeDirectionCounter = switch(difficulty) {
                case EASY -> 10;      // Exploration lente
                case MEDIUM -> 6;     // Exploration normale
                case HARD -> 4;       // Exploration rapide
            };
        } else {
            player.setDirection(currentDirection);
        }
        
        // Casser les murs pour explorer
        double exploreBombProb = switch(difficulty) {
            case EASY -> 0.03;      // 3% - Peu de bombes
            case MEDIUM -> 0.10;    // 10% - Casse les murs régulièrement
            case HARD -> 0.20;      // 20% - Très agressif
        };
        
        if (Math.random() < exploreBombProb) {
            player.setWantsToPutBomb(true);
        }
        
        lastPositionX = player.getPosX();
        lastPositionY = player.getPosY();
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
                
                if (distance < minDistance && distance < visionRadius * 32) {
                    minDistance = distance;
                    nearestThreat = other;
                }
            }
        }
        
        return nearestThreat;
    }
    
    /**
     * Trouve la meilleure direction pour s'échapper d'une menace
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
                int tileX = (int) ((playerX + dirX * 32) / 32);
                int tileY = (int) ((playerY + dirY * 32) / 32);
                
                if (tileX >= 0 && tileX < mapWidth && tileY >= 0 && tileY < mapHeight) {
                    Cell cell = mapData.get(tileY).get(tileX);
                    if (cell.getContent() == Content.EMPTY) {
                        scores[i] += 2.0;
                    } else if (cell.getContent() == Content.BREAKABLE_WALL) {
                        scores[i] += 0.3;
                    } else {
                        scores[i] = -999;
                    }
                }
            } else if (difficulty == BotDifficulty.MEDIUM) {
                int tileX = (int) ((playerX + dirX * 32) / 32);
                int tileY = (int) ((playerY + dirY * 32) / 32);
                
                if (tileX >= 0 && tileX < mapWidth && tileY >= 0 && tileY < mapHeight) {
                    Cell cell = mapData.get(tileY).get(tileX);
                    if (cell.getContent() == Content.EMPTY) {
                        scores[i] += 0.5;
                    } else {
                        scores[i] = -999;
                    }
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
    
    /**
     * Rayon de vision adapté à la difficulté
     */
    private int getVisionRadius(BotDifficulty difficulty) {
        return switch(difficulty) {
            case EASY -> 8;
            case MEDIUM -> 12;
            case HARD -> 16;
        };
    }
    
    /**
     * Rayon de danger (distance pour déclencher la fuite)
     */
    private int getDangerRadius(BotDifficulty difficulty) {
        return switch(difficulty) {
            case EASY -> 5;
            case MEDIUM -> 8;
            case HARD -> 12;
        };
    }
}
