package iut.Entites.AI;

import iut.Game;
import iut.Entites.Player;
import iut.Entites.Strategy;
import iut.Entites.PlayerState;
import iut.Entites.Bomb;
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
    private int changeDirectionCounter = 2;
    private String currentDirection = "N";
    private double lastPositionX = 0;
    private double lastPositionY = 0;
    private int stuckCounter = 0;
    private String lastDirection = "N";
    private String secondLastDirection = "N";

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
                if (enemy != null) {
                    currentDirection = getDirectionToward(player, enemy);
                } else {
                    String[] directions = {"N", "S", "E", "W"};
                    currentDirection = directions[random.nextInt(4)];
                }
                player.setDirection(currentDirection);
                changeDirectionCounter = switch(difficulty) {
                    case EASY -> 5;      // Lent
                    case MEDIUM -> 3;    // Normal
                    case HARD -> 1;      // Très rapide
                };
            } else {
                player.setDirection(currentDirection);
            }
        }
        
        // Poser des bombes en 1v1 (vérifier stock)
        // Probabilités ajustées pour différences marquées
        if (player.getStockBombe() > 0) {
            double bombProbability = switch(difficulty) {
                case EASY -> 0.25;      // 25% - Prudent
                case MEDIUM -> 0.45;    // 45% - Équilibré
                case HARD -> 0.70;      // 70% - Très agressif
            };
            
            // Une tentative par frame pour éviter gaspillage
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
        
        // PRIORITÉ 1 : Vérifier danger de bombes
        boolean inBombDanger = isInBombDangerZone(player, game.getBombs(), mapData);
        Bomb nearestBomb = findNearestBomb(player, game.getBombs());
        
        if (inBombDanger && nearestBomb != null) {
            // FUITE URGENTE DES BOMBES
            String escapeDirection = findBestBombEscapeDirection(player, nearestBomb, mapData, mapWidth, mapHeight, difficulty);
            if (escapeDirection != null) {
                player.setDirection(escapeDirection);
                currentDirection = escapeDirection;
            }
            
            lastPositionX = player.getPosX();
            lastPositionY = player.getPosY();
            return;
        }
        
        // PRIORITÉ 2 : Vérifier menace de joueurs
        Player nearestThreat = findNearestThreat(player, game, visionRadius);
        
        // Menace détectée : fuir agressivement
        if (nearestThreat != null) {
            double dx = nearestThreat.getPosX() - player.getPosX();
            double dy = nearestThreat.getPosY() - player.getPosY();
            double distanceCases = Math.sqrt(dx * dx + dy * dy) / 32.0;
            
            if (distanceCases < dangerRadius) {
                // Vérifier si bloqué (seuil augmenté)
                double positionDelta = Math.sqrt(
                    Math.pow(player.getPosX() - lastPositionX, 2) + 
                    Math.pow(player.getPosY() - lastPositionY, 2)
                );
                
                if (positionDelta < 2.0 && changeDirectionCounter > 0) {
                    stuckCounter++;
                    if (stuckCounter > 20 && player.getStockBombe() > 0) {
                        player.setWantsToPutBomb(true);
                        stuckCounter = 0;
                    } else if (stuckCounter > 10) {
                        // Essayer direction opposée d'abord
                        String oppositeDir = getOppositeDirection(currentDirection);
                        player.setDirection(oppositeDir);
                        currentDirection = oppositeDir;
                        changeDirectionCounter = 3;
                        stuckCounter = 0;
                    }
                } else {
                    stuckCounter = 0;
                }
                
                // Recalculer direction toutes les 2-3 décisions
                if (changeDirectionCounter <= 0) {
                    String bestDirection = findBestEscapeDirection(player, nearestThreat, mapData, mapWidth, mapHeight, difficulty);
                    if (bestDirection != null) {
                        // Mettre à jour historique
                        secondLastDirection = lastDirection;
                        lastDirection = currentDirection;
                        
                        player.setDirection(bestDirection);
                        currentDirection = bestDirection;
                        changeDirectionCounter = 2;
                    }
                } else {
                    player.setDirection(currentDirection);
                    changeDirectionCounter--;
                }
                
                // Casser les murs pour fuir (MEDIUM et HARD)
                if (difficulty != BotDifficulty.EASY && player.getStockBombe() > 0) {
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
                case EASY -> 12;      // Exploration très lente
                case MEDIUM -> 6;     // Exploration normale
                case HARD -> 3;       // Exploration rapide et agile
            };
        } else {
            player.setDirection(currentDirection);
        }
        
        // Casser les murs pour explorer - probabilités ajustées
        if (player.getStockBombe() > 0) {
            double exploreBombProb = switch(difficulty) {
                case EASY -> 0.02;      // 2% - Très peu de bombes
                case MEDIUM -> 0.08;    // 8% - Casse les murs occasionnellement
                case HARD -> 0.18;      // 18% - Très agressif
            };
            
            if (Math.random() < exploreBombProb) {
                player.setWantsToPutBomb(true);
            }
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
     * Trouve la bombe la plus proche
     */
    private Bomb findNearestBomb(Player player, ArrayList<Bomb> bombs) {
        if (bombs == null || bombs.isEmpty()) {
            return null;
        }
        
        Bomb nearestBomb = null;
        double minDistance = Double.MAX_VALUE;
        
        for (Bomb bomb : bombs) {
            double dx = bomb.getPosX() - player.getPosX();
            double dy = bomb.getPosY() - player.getPosY();
            double distance = Math.sqrt(dx * dx + dy * dy);
            
            if (distance < minDistance) {
                minDistance = distance;
                nearestBomb = bomb;
            }
        }
        
        return nearestBomb;
    }
    
    /**
     * Vérifie si le joueur est dans une zone de danger de bombe
     * Zone de danger = rayon explosion + 1 case de marge
     */
    private boolean isInBombDangerZone(Player player, ArrayList<Bomb> bombs, ArrayList<ArrayList<Cell>> mapData) {
        if (bombs == null || bombs.isEmpty()) {
            return false;
        }
        
        int playerCellX = player.getPosX() / 32;
        int playerCellY = player.getPosY() / 32;
        
        for (Bomb bomb : bombs) {
            int bombCellX = bomb.getPosX() / 32;
            int bombCellY = bomb.getPosY() / 32;
            int bombRadius = bomb.getRadius();
            
            // Vérifier si dans la zone de danger horizontale
            if (playerCellY == bombCellY) {
                int distance = Math.abs(playerCellX - bombCellX);
                if (distance <= bombRadius + 1) {
                    return true;
                }
            }
            
            // Vérifier si dans la zone de danger verticale
            if (playerCellX == bombCellX) {
                int distance = Math.abs(playerCellY - bombCellY);
                if (distance <= bombRadius + 1) {
                    return true;
                }
            }
        }
        
        return false;
    }
    
    /**
     * Trouve la meilleure direction pour s'échapper d'une bombe
     */
    private String findBestBombEscapeDirection(Player player, Bomb bomb, 
                                               ArrayList<ArrayList<Cell>> mapData, 
                                               int mapWidth, int mapHeight,
                                               BotDifficulty difficulty) {
        double playerX = player.getPosX();
        double playerY = player.getPosY();
        double bombX = bomb.getPosX();
        double bombY = bomb.getPosY();
        
        int playerCellX = (int)(playerX / 32);
        int playerCellY = (int)(playerY / 32);
        int bombCellX = bomb.getPosX() / 32;
        int bombCellY = bomb.getPosY() / 32;
        
        // Évaluer les 4 directions
        String[] directions = {"N", "S", "E", "W"};
        double[] scores = new double[4];
        
        for (int i = 0; i < directions.length; i++) {
            String dir = directions[i];
            int dirX = 0, dirY = 0;
            
            if ("N".equals(dir)) dirY = -1;
            else if ("S".equals(dir)) dirY = 1;
            else if ("W".equals(dir)) dirX = -1;
            else if ("E".equals(dir)) dirX = 1;
            
            int newCellX = playerCellX + dirX;
            int newCellY = playerCellY + dirY;
            
            // Vérifier si hors limites
            if (newCellX < 0 || newCellX >= mapWidth || newCellY < 0 || newCellY >= mapHeight) {
                scores[i] = -1000;
                continue;
            }
            
            // Vérifier si c'est un mur
            Cell cell = mapData.get(newCellY).get(newCellX);
            if (cell.getContent() == Content.WALL) {
                scores[i] = -1000;
                continue;
            }
            
            // Calculer si cette direction nous éloigne de la ligne de feu
            boolean inDangerLine = false;
            
            // Si même ligne horizontale que la bombe
            if (newCellY == bombCellY) {
                int distance = Math.abs(newCellX - bombCellX);
                if (distance <= bomb.getRadius()) {
                    inDangerLine = true;
                }
            }
            
            // Si même ligne verticale que la bombe
            if (newCellX == bombCellX) {
                int distance = Math.abs(newCellY - bombCellY);
                if (distance <= bomb.getRadius()) {
                    inDangerLine = true;
                }
            }
            
            if (inDangerLine) {
                scores[i] = -500;  // Toujours mauvais mais mieux qu'un mur
            } else {
                // Calculer distance à la bombe
                int dx = newCellX - bombCellX;
                int dy = newCellY - bombCellY;
                double distance = Math.sqrt(dx * dx + dy * dy);
                
                // Plus on est loin, mieux c'est
                scores[i] = distance * 10;
                
                // Bonus pour cellule vide
                if (cell.getContent() == Content.EMPTY) {
                    scores[i] += 5;
                }
            }
        }
        
        // Trouver la meilleure direction
        int bestIndex = 0;
        for (int i = 1; i < 4; i++) {
            if (scores[i] > scores[bestIndex]) {
                bestIndex = i;
            }
        }
        
        return scores[bestIndex] > -1000 ? directions[bestIndex] : null;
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
            
            int tileX = (int) ((playerX + dirX * 32) / 32);
            int tileY = (int) ((playerY + dirY * 32) / 32);

            if (tileX < 0 || tileX >= mapWidth || tileY < 0 || tileY >= mapHeight) {
                scores[i] = -999;
                continue;
            }

            Cell cell = mapData.get(tileY).get(tileX);
            if (cell.getContent() == Content.WALL || cell.getContent() == Content.BOMB) {
                scores[i] = -999;
                continue;
            }

            // Bonus/pénalité selon la difficulté
            if (difficulty == BotDifficulty.HARD) {
                if (cell.getContent() == Content.EMPTY) {
                    scores[i] += 2.0;
                } else if (cell.getContent() == Content.BREAKABLE_WALL) {
                    scores[i] += 0.3;
                }
            } else if (difficulty == BotDifficulty.MEDIUM) {
                if (cell.getContent() == Content.EMPTY) {
                    scores[i] += 0.5;
                } else if (cell.getContent() == Content.BREAKABLE_WALL) {
                    scores[i] -= 0.3;
                }
            } else {
                if (cell.getContent() == Content.EMPTY) {
                    scores[i] += 0.1;
                } else if (cell.getContent() == Content.BREAKABLE_WALL) {
                    scores[i] -= 0.6;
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
