package iut;

import iut.Entites.Bomb;
import iut.Entites.Player;
import iut.Entites.PlayerState;
import iut.messages.BombExplodedMessage;
import iut.messages.GridPosition;
import iut.messages.PowerUpCollectedMessage;
import iut.messages.PowerUpSpawnedMessage;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Classe principale du moteur de jeu.
 * Elle gère la map, les joueurs, les bombes, les explosions et la boucle de jeu.
 */
public class Game {

    private static final double POWER_UP_DROP_CHANCE = 0.35;
    private static final int FPS = 60;
    private static final double DELTA_TIME = 1.0 / FPS;
    private static final double FIRE_DURATION = 1;
    private static final double DYING_DURATION = 2.0;

    private final Map map;
    private final ArrayList<Player> players;
    private final ArrayList<Bomb> bombs;
    private boolean running;
    private final ArrayList<FireCell> fires;
    private Consumer<BombExplodedMessage> onBombExploded;
    private Consumer<PowerUpSpawnedMessage> onPowerUpSpawned;
    private Consumer<PowerUpCollectedMessage> onPowerUpCollected;
    private final ArrayList<Bomb> pendingBombs = new ArrayList<>();
    private Consumer<String> onGameEnded;

    /**
     * Constructeur de la partie.
     * Initialise la map et les différentes listes utilisées dans le jeu.
        * @param map La carte utilisée pour cette partie
     */
    public Game(Map map) {
        this.map = map;
        this.players = new ArrayList<>();
        this.bombs = new ArrayList<>();
        this.running = false;
        this.fires = new ArrayList<>();
    }

    /**
     * Retourne la map actuelle du jeu.
     * @return La carte active de la partie
     */
    public Map getMap() {
        return map;
    }

    /**
     * Retourne la liste des joueurs présents dans la partie.
     * @return La liste des joueurs
     */
    public ArrayList<Player> getPlayers() {
        return players;
    }

    /**
     * Compte le nombre de joueurs encore actifs (en mouvement ou arrêtés).
        * @return Le nombre de joueurs encore en vie et actifs
     */
    public int numberPlayer() {
        int compteur = 0;
        for (Player player : players) {
            if (player.getState() == PlayerState.WALKING || player.getState() == PlayerState.STOPPED) {
                compteur++;
            }
        }
        return compteur;
    }

    /**
     * Retourne la liste des bombes actuellement actives.
     * @return La liste des bombes actives
     */
    public ArrayList<Bomb> getBombs() {
        return bombs;
    }

    /**
     * Ajoute un joueur à la partie.
     * @param player Le joueur à ajouter
     */
    public void addPlayer(Player player) {
        players.add(player);
    }

    /**
     * Ajoute une bombe à la liste des bombes actives.
     * @param bomb La bombe à ajouter
     */
    public synchronized void addBomb(Bomb bomb) {
        if (bomb != null) {
            pendingBombs.add(bomb);
        }
    }

    /**
     * Lance la boucle principale du jeu.
     * Met à jour les joueurs, les bombes, les feux et vérifie la fin de partie.
     */
    public void start() {
        running = true;

        try {
            while (running) {
                long frameStart = System.currentTimeMillis();

                updatePlayers();
                updateBombs();
                updateFires();
                checkEndGame();

                long frameDuration = System.currentTimeMillis() - frameStart;
                long sleepTime = (1000 / FPS) - frameDuration;

                if (sleepTime > 0) {
                    try {
                        Thread.sleep(sleepTime);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        stop();
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("CRASH DANS LA BOUCLE DE JEU :");
            e.printStackTrace();
            stop();
        }
    }

    /**
     * Arrête la boucle de jeu.
     */
    public void stop() {
        running = false;
    }

    /**
     * Met à jour l'état des joueurs :
     * déplacement, pose de bombe et gestion des dégâts liés au feu.
     */
    private void updatePlayers() {
        for (Player player : players) {

            if (player.getState() == PlayerState.DEAD) {
                continue;
            }

            if (player.getState() == PlayerState.DYING) {
                player.setDyingTimer(player.getDyingTimer() - DELTA_TIME);

                if (player.getDyingTimer() <= 0) {
                    player.setState(PlayerState.DEAD);
                }

                continue;
            }

            if (player.getState() == PlayerState.WALKING) {
                player.deplacer(player.getDirection());
            }

            collectPowerUpIfPresent(player);

            if (player.isWantsToPutBomb()) {
                Bomb bomb = player.putBomb();
                if (bomb != null) {
                    addBomb(bomb);
                }
                player.setWantsToPutBomb(false);
            }
        }
    }

    /**
     * Met à jour les bombes :
     * décrémente leur timer et déclenche leur explosion si nécessaire.
     */
    private void updateBombs() {
        synchronized (this) {
            if (!pendingBombs.isEmpty()) {
                bombs.addAll(pendingBombs);
                pendingBombs.clear();
            }
        }

        ArrayList<Bomb> bombsToExplode = new ArrayList<>();

        for (Bomb bomb : bombs) {
            bomb.setCountdown(bomb.getCountdown() - DELTA_TIME);

            if (bomb.getCountdown() <= 0) {
                bombsToExplode.add(bomb);
            }
        }

        for (Bomb bomb : bombsToExplode) {
            explodeBomb(bomb);

            if (bomb.getOwner() != null) {
                Player owner = bomb.getOwner();
                owner.setStockBombe(Math.min(owner.getStockBombe() + 1, owner.getStockBombeMax()));
            }

            bombs.remove(bomb);
        }
    }

    /**
     * Définit le callback appelé lorsqu'une bombe explose.
     * @param callback Le callback recevant l'événement d'explosion
     */
    public void setOnBombExploded(Consumer<BombExplodedMessage> callback) {
        this.onBombExploded = callback;
    }

    /**
     * Définit le callback appelé lorsqu'un power-up apparaît.
     * @param callback Le callback recevant l'événement d'apparition
     */
    public void setOnPowerUpSpawned(Consumer<PowerUpSpawnedMessage> callback) {
        this.onPowerUpSpawned = callback;
    }

    /**
     * Définit le callback appelé lorsqu'un power-up est ramassé.
     * @param callback Le callback recevant l'événement de collecte
     */
    public void setOnPowerUpCollected(Consumer<PowerUpCollectedMessage> callback) {
        this.onPowerUpCollected = callback;
    }

    /**
     * Définit le callback appelé à la fin de la partie.
     * @param callback Le callback recevant le nom du gagnant
     */
    public void setOnGameEnded(Consumer<String> callback) {
        this.onGameEnded = callback;
    }

    /**
     * Gère l'explosion d'une bombe :
     * propage le feu dans les quatre directions en respectant les obstacles.
        * @param bomb La bombe qui explose
     */
    private void explodeBomb(Bomb bomb) {
        ArrayList<GridPosition> fireCells = new ArrayList<>();
        ArrayList<GridPosition> destroyedWalls = new ArrayList<>();

        GridPosition bombPosition = toGridPosition(bomb.getCell());
        if (bombPosition.getX() < 0 || bombPosition.getY() < 0) {
            return;
        }

        if (bomb.getCell().getContent() == Content.BOMB) {
            bomb.getCell().setContent(Content.EMPTY);
        }

        addFire(bomb.getCell());
        addUniqueGridPosition(fireCells, bombPosition);

        int[][] directions = {
                {0, -1},
                {0, 1},
                {-1, 0},
                {1, 0}
        };

        for (int[] dir : directions) {
            for (int step = 1; step <= bomb.getRadius(); step++) {
                int x = bombPosition.getX() + dir[0] * step;
                int y = bombPosition.getY() + dir[1] * step;

                if (y < 0 || y >= map.getMap().size() || x < 0 || x >= map.getMap().get(y).size()) {
                    break;
                }

                Cell current = map.getMap().get(y).get(x);
                Content content = current.getContent();

                if (content == Content.WALL) {
                    break;
                }

                if (content == Content.BREAKABLE_WALL) {
                    addUniqueGridPosition(destroyedWalls, new GridPosition(x, y));
                    maybeHidePowerUpBehindWall(current);
                    addFire(current);
                    addUniqueGridPosition(fireCells, new GridPosition(x, y));
                    break;
                }

                addFire(current);
                addUniqueGridPosition(fireCells, new GridPosition(x, y));
            }
        }

        Set<String> affectedPlayers = new HashSet<>();
        Set<String> deadPlayers = new HashSet<>();

        for (Player player : players) {
            if (player.getState() == PlayerState.DEAD || player.getState() == PlayerState.DYING) {
                continue;
            }

            double playerCenterX = player.getPosX() + Cell.length / 2.0;
            double playerCenterY = player.getPosY() + Cell.width / 2.0;
            Cell playerCell = map.getCellByPixel(playerCenterX, playerCenterY);

            if (containsCell(playerCell, fireCells)) {
                affectedPlayers.add(player.getName());

                player.setHealth(player.getHealth() - 1);

                if (player.getHealth() <= 0) {
                    player.setState(PlayerState.DYING);
                    player.setDyingTimer(DYING_DURATION);
                    deadPlayers.add(player.getName());
                }
            }
        }

        if (onBombExploded != null) {
            BombExplodedMessage explosionMessage = new BombExplodedMessage(
                    bombPosition.getX(),
                    bombPosition.getY(),
                    fireCells,
                    destroyedWalls,
                    new ArrayList<>(affectedPlayers),
                    new ArrayList<>(deadPlayers)
            );
            onBombExploded.accept(explosionMessage);
        }
    }

    /**
     * Détermine si un power-up est caché derrière un mur destructible.
     * @param cell La cellule contenant le mur détruit
     */
    private void maybeHidePowerUpBehindWall(Cell cell) {
        if (Math.random() > POWER_UP_DROP_CHANCE) {
            cell.clearPowerUp();
            return;
        }

        cell.setPowerUpType(PowerUpType.randomType());
    }

    /**
     * Applique un power-up au joueur s'il se trouve sur une case trésor.
     * @param player Le joueur à traiter
     */
    private void collectPowerUpIfPresent(Player player) {
        double playerCenterX = player.getPosX() + Cell.length / 2.0;
        double playerCenterY = player.getPosY() + Cell.width / 2.0;
        Cell playerCell = map.getCellByPixel(playerCenterX, playerCenterY);

        if (playerCell.getContent() != Content.TREASURE || !playerCell.hasPowerUp()) {
            return;
        }

        PowerUpType powerUpType = playerCell.getPowerUpType();
        int[] gridCoordinates = map.getCoordonatesByPixel(playerCenterX, playerCenterY);

        player.applyPowerUp(powerUpType);
        playerCell.clearPowerUp();
        playerCell.setContent(Content.EMPTY);

        if (onPowerUpCollected != null) {
            onPowerUpCollected.accept(new PowerUpCollectedMessage(
                    player.getName(),
                    gridCoordinates[0],
                    gridCoordinates[1],
                    powerUpType,
                    player.getSpeed(),
                    player.getBombRadius(),
                    player.getStockBombeMax(),
                    player.getBombTimer()
            ));
        }
    }

    /**
     * Convertit une cellule en coordonnées de grille.
     * @param cell La cellule à localiser
     * @return La position dans la grille, ou (-1, -1) si introuvable
     */
    private GridPosition toGridPosition(Cell cell) {
        for (int y = 0; y < map.getMap().size(); y++) {
            ArrayList<Cell> row = map.getMap().get(y);
            for (int x = 0; x < row.size(); x++) {
                if (row.get(x) == cell) {
                    return new GridPosition(x, y);
                }
            }
        }
        return new GridPosition(-1, -1);
    }

    /**
     * Ajoute une position à la liste si elle n'existe pas déjà.
     * @param positions La liste cible
     * @param position La position à ajouter
     */
    private void addUniqueGridPosition(ArrayList<GridPosition> positions, GridPosition position) {
        for (GridPosition existing : positions) {
            if (existing.getX() == position.getX() && existing.getY() == position.getY()) {
                return;
            }
        }
        positions.add(position);
    }

    /**
     * Vérifie si la cellule d'un joueur est touchée par le feu.
     * @param playerCell La cellule du joueur
     * @param fireCells Les cellules en feu
     * @return true si le joueur est sur une cellule en feu, sinon false
     */
    private boolean containsCell(Cell playerCell, ArrayList<GridPosition> fireCells) {
        GridPosition playerPosition = toGridPosition(playerCell);
        for (GridPosition fireCell : fireCells) {
            if (fireCell.getX() == playerPosition.getX() && fireCell.getY() == playerPosition.getY()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Vérifie si la partie est terminée :
     * s'il ne reste qu'un joueur, il est déclaré gagnant.
     */
    private void checkEndGame() {
        int aliveCount = 0;
        Player lastAlive = null;

        for (Player player : players) {
            if (player.getState() != PlayerState.DEAD && player.getState() != PlayerState.DYING) {
                aliveCount++;
                lastAlive = player;
            }
        }

        if (aliveCount <= 1) {
            if (lastAlive != null) {
                lastAlive.setState(PlayerState.WINNER);

                if (onGameEnded != null) {
                    onGameEnded.accept(lastAlive.getName());
                }
            } else {
                if (onGameEnded != null) {
                    onGameEnded.accept("");
                }
            }

            stop();
        }
    }

    /**
     * Classe interne représentant une cellule en feu avec une durée restante.
     */
    private static class FireCell {
        private final Cell cell;
        private double remainingTime;

        public FireCell(Cell cell, double remainingTime) {
            this.cell = cell;
            this.remainingTime = remainingTime;
        }

        public Cell getCell() {
            return cell;
        }

        public double getRemainingTime() {
            return remainingTime;
        }

        public void setRemainingTime(double remainingTime) {
            this.remainingTime = remainingTime;
        }
    }

    /**
     * Ajoute une cellule en feu ou rafraîchit sa durée si elle est déjà en feu.
     */
    private void addFire(Cell cell) {
        for (FireCell fire : fires) {
            if (fire.getCell() == cell) {
                fire.setRemainingTime(FIRE_DURATION);
                return;
            }
        }

        cell.setContent(Content.FIRE);
        fires.add(new FireCell(cell, FIRE_DURATION));
    }

    /**
     * Met à jour les cellules en feu :
     * décrémente leur durée et les remet à vide une fois terminées.
     */
    private void updateFires() {
        ArrayList<FireCell> firesToRemove = new ArrayList<>();

        for (FireCell fire : fires) {
            fire.setRemainingTime(fire.getRemainingTime() - DELTA_TIME);

            if (fire.getRemainingTime() <= 0) {
                Cell cell = fire.getCell();
                GridPosition position = toGridPosition(cell);

                if (cell.hasPowerUp()) {
                    cell.setContent(Content.TREASURE);

                    if (onPowerUpSpawned != null && position.getX() >= 0 && position.getY() >= 0) {
                        onPowerUpSpawned.accept(new PowerUpSpawnedMessage(
                                position.getX(),
                                position.getY(),
                                cell.getPowerUpType()
                        ));
                    }
                } else {
                    cell.setContent(Content.EMPTY);
                }

                firesToRemove.add(fire);
            }
        }

        fires.removeAll(firesToRemove);
    }
}
