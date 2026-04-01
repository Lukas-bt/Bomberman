package iut;

import iut.Entites.Bomb;
import iut.Entites.Player;
import iut.Entites.PlayerState;
import iut.messages.BombExplodedMessage;
import iut.messages.GridPosition;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Classe principale du moteur de jeu.
 * Elle gère la map, les joueurs, les bombes, les explosions et la boucle de jeu.
 */
public class Game {

    private Map map;
    private ArrayList<Player> players;
    private ArrayList<Bomb> bombs;
    private boolean running;
    private ArrayList<FireCell> fires;
    private Consumer<BombExplodedMessage> onBombExploded;
    private final ArrayList<Bomb> pendingBombs = new ArrayList<>();

    private static final int FPS = 60;
    private static final double DELTA_TIME = 1.0 / FPS;
    private static final double FIRE_DURATION = 1;
    private static final double DYING_DURATION = 2.0;

    /**
     * Constructeur de la partie.
     * Initialise la map et les différentes listes utilisées dans le jeu.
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
     */
    public Map getMap() {
        return map;
    }

    /**
     * Retourne la liste des joueurs présents dans la partie.
     */
    public ArrayList<Player> getPlayers() {
        return players;
    }

    /**
     * Compte le nombre de joueurs encore actifs (en mouvement ou arrêtés).
     */
    public int numberPlayer() {
        int compteur = 0;
        for (Player player : players){
            if (player.getState() == PlayerState.WALKING || player.getState() == PlayerState.STOPPED ){
                compteur ++;
            }
        }
        return compteur;
    }

    /**
     * Retourne la liste des bombes actuellement actives.
     */
    public ArrayList<Bomb> getBombs() {
        return bombs;
    }

    /**
     * Ajoute un joueur à la partie.
     */
    public void addPlayer(Player player) {
        players.add(player);
    }

    /**
     * Ajoute une bombe à la liste des bombes actives.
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
            bombs.remove(bomb);
        }
    }

    public void setOnBombExploded(Consumer<BombExplodedMessage> callback) {
        this.onBombExploded = callback;
    }

    /**
     * Gère l'explosion d'une bombe :
     * propage le feu dans les quatre directions en respectant les obstacles.
     */
    private void explodeBomb(Bomb bomb) {
        ArrayList<GridPosition> fireCells = new ArrayList<>();
        ArrayList<GridPosition> destroyedWalls = new ArrayList<>();

        addFire(bomb.getCell());
        addUniqueGridPosition(fireCells, toGridPositionFromPixel(bomb.getPosX(), bomb.getPosY()));

        int[][] directions = {
                {0, -Cell.length},
                {0,  Cell.length},
                {-Cell.width, 0},
                { Cell.width, 0}
        };

        for (int[] dir : directions) {
            for (int step = 1; step <= bomb.getRadius(); step++) {
                int px = bomb.getPosX() + dir[0] * step;
                int py = bomb.getPosY() + dir[1] * step;

                try {
                    Cell current = map.getCellByPixel(px, py);
                    Content content = current.getContent();

                    if (content == Content.WALL) {
                        break;
                    }

                    if (content == Content.BREAKABLE_WALL) {
                        if (bomb.isDestroyWalls()) {
                            addUniqueGridPosition(destroyedWalls, toGridPosition(current));
                            addFire(current);
                            addUniqueGridPosition(fireCells, toGridPosition(current));
                        }
                        break;
                    }

                    addFire(current);
                    addUniqueGridPosition(fireCells, toGridPosition(current));

                } catch (IndexOutOfBoundsException e) {
                    break;
                }
            }
        }

        Set<String> affectedPlayers = new HashSet<>();
        Set<String> deadPlayers = new HashSet<>();

        for (Player player : players) {
            if (player.getState() == PlayerState.DEAD || player.getState() == PlayerState.DYING) {
                continue;
            }

            Cell playerCell = map.getCellByPixel(player.getPosX(), player.getPosY());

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
            GridPosition bombPosition = toGridPositionFromPixel(bomb.getPosX(), bomb.getPosY());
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

    private GridPosition toGridPositionFromPixel(int px, int py) {
        try {
            int[] coordinates = map.getCoordonatesByPixel(px, py);
            return new GridPosition(coordinates[0], coordinates[1]);
        } catch (Exception e) {
            return new GridPosition(px, py);
        }
    }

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

    private void addUniqueGridPosition(ArrayList<GridPosition> positions, GridPosition position) {
        for (GridPosition existing : positions) {
            if (existing.getX() == position.getX() && existing.getY() == position.getY()) {
                return;
            }
        }
        positions.add(position);
    }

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
            }
            stop();
        }
    }

    /**
     * Classe interne représentant une cellule en feu avec une durée restante.
     */
    private static class FireCell {
        private Cell cell;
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
                fire.getCell().setContent(Content.EMPTY);
                firesToRemove.add(fire);
            }
        }

        fires.removeAll(firesToRemove);
    }
}