package iut.Entites;

import iut.Cell;
import iut.Map;
import iut.Content;
import iut.Cell;
import iut.PowerUpType;
import iut.BotDifficulty;


public class Player {

    private String name;
    private int posX;
    private int posY;
    private int id;

    private PlayerState state;
    private double bombTimer;
    private int health;
    private int maxHealth;
    private int stockBombe;
    private int stockBombeMax;
    private String direction;
    private Map map;
    private int speed;
    private int bombRadius;
    private boolean destroyWalls;
    private boolean wantsToPutBomb;
    private double dyingTimer;

    private boolean isBot;
    private BotDifficulty botDifficulty;
    private Strategy strategy;

    public Player(String name, int posX, int posY, PlayerState state, double bombTimer, int maxHealth, int stockBombeMax,
                  Map map, int speed, int bombRadius, boolean isBot, Strategy strategy) {
        this.name = name;
        this.posX = posX;
        this.posY = posY;
        this.state = state;
        this.bombTimer = bombTimer;
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        this.stockBombe = stockBombeMax;
        this.stockBombeMax = stockBombeMax;
        this.direction = "S";
        this.map = map;
        this.speed = speed;
        this.bombRadius = bombRadius;
        this.destroyWalls = false;
        this.wantsToPutBomb = false;
        this.dyingTimer = 0;
        this.isBot = isBot;
        this.strategy = strategy;
        this.botDifficulty = BotDifficulty.MEDIUM;
    }

    public Player(int id, String name, int posX, int posY, Map map) {
        this.id = id;
        this.name = name;
        this.posX = posX;
        this.posY = posY;
        state = PlayerState.STOPPED;
        bombTimer = 2.0;
        maxHealth = 3;
        health = 3;
        stockBombe = 1;
        stockBombeMax = 1;
        direction = "S";
        this.map = map;
        this.speed = 10;
        this.bombRadius = 1;
        destroyWalls = false;
        this.wantsToPutBomb = false;
        this.dyingTimer = 0;
        this.isBot = false;
        this.strategy = null;
        this.botDifficulty = BotDifficulty.MEDIUM;
    }

    /**
     * Constructeur avec difficulté spécifiée pour les bots.
     */
    public Player(String name, int posX, int posY, PlayerState state, double bombTimer, int maxHealth, int stockBombeMax,
                  Map map, int speed, int bombRadius, boolean isBot, Strategy strategy, BotDifficulty difficulty) {
        this(name, posX, posY, state, bombTimer, maxHealth, stockBombeMax, map, speed, bombRadius, isBot, strategy);
        this.botDifficulty = difficulty;
    }

    public void deplacer(String direction) {
        this.direction = direction;
        if (checkBlocInFront()) {
            if (direction.equals("S")) this.posY = posY - speed;
            else if (direction.equals("W")) this.posX = posX - speed;
            else if (direction.equals("E")) this.posX = posX + speed;
            else if (direction.equals("N")) this.posY = posY + speed;
        }
    }

    public boolean checkBlocInFront() {
        int x = posX;
        int y = posY;
        if (direction.equals("S")) y = y - speed;
        else if (direction.equals("W")) x = x - speed;
        else if (direction.equals("E")) x = x + speed;
        else if (direction.equals("N")) y = y + speed;
        Content frontContent = map.getCellByPixel(x, y).getContent();
        return frontContent == Content.EMPTY || frontContent == Content.FIRE || frontContent == Content.TREASURE;
    }

    public Bomb putBomb() {
        if (stockBombe <= 0) {
            System.err.println("Bot " + name + " cannot put bomb: stockBombe = " + stockBombe);
            return null;
        }

        try {
            // Toujours placer la bombe au centre de la case actuelle du joueur
            double centerX = posX + Cell.length / 2.0;
            double centerY = posY + Cell.width / 2.0;
            Cell bombCell = map.getCellByPixel(centerX, centerY);

            if (bombCell.getContent() == Content.EMPTY) {
                int[] bombCoords = map.getCoordonatesByPixel(centerX, centerY);
                int bombPixelX = bombCoords[0] * Cell.length;
                int bombPixelY = bombCoords[1] * Cell.width;

                Bomb bomb = new Bomb(
                        bombCell,
                        this.bombRadius,
                        this.bombTimer,
                        this.destroyWalls,
                        bombPixelX,
                        bombPixelY,
                        this
                );

                bombCell.setContent(Content.BOMB);
                stockBombe--;
                System.out.println("Bot " + name + " PLACED bomb at (" + bombPixelX + ", " + bombPixelY + ")");
                return bomb;
            } else {
                System.err.println("Bot " + name + " cannot put bomb: cell content is " + bombCell.getContent());
                return null;
            }
        } catch (Exception e) {
            System.err.println("Bot " + name + " exception in putBomb: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public void applyPowerUp(PowerUpType powerUpType) {
        switch (powerUpType) {
            case SPEED -> speed = Math.min(speed + 2, 20);
            case BOMB_TIMER -> bombTimer = Math.max(0.8, bombTimer - 0.25);
            case BOMB_RADIUS -> bombRadius = Math.min(bombRadius + 1, 8);
            case BOMB_COUNT -> {
                stockBombeMax = Math.min(stockBombeMax + 1, 8);
                stockBombe = Math.min(stockBombe + 1, stockBombeMax);
            }
        }
    }

    public void getPowerUp(PowerUpType powerUpType) {
        applyPowerUp(powerUpType);
    }

    public int getPosX() {
        return posX;
    }

    public void setPosX(int posX) {
        this.posX = posX;
    }

    public int getPosY() {
        return posY;
    }

    public void setPosY(int posY) {
        this.posY = posY;
    }

    public double getBombTimer() {
        return bombTimer;
    }

    public int getHealth() {
        return health;
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    public PlayerState getState() {
        return state;
    }

    public int getStockBombe() {
        return stockBombe;
    }

    public int getStockBombeMax() {
        return stockBombeMax;
    }

    public String getName() {
        return name;
    }

    public void setBombTimer(double bombTimer) {
        this.bombTimer = bombTimer;
    }

    public void setHealth(int health) {
        this.health = health;
    }

    public void setMaxHealth(int maxHealth) {
        this.maxHealth = maxHealth;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setState(PlayerState state) {
        this.state = state;
    }

    public void setStockBombe(int stockBombe) {
        this.stockBombe = stockBombe;
    }

    public void setStockBombeMax(int stockBombeMax) {
        this.stockBombeMax = stockBombeMax;
    }

    public String getDirection() {
        return direction;
    }

    public void setDirection(String direction) {
        this.direction = direction;
    }

    public Map getMap() {
        return map;
    }

    public boolean isWantsToPutBomb() {
        return wantsToPutBomb;
    }

    public void setWantsToPutBomb(boolean wantsToPutBomb) {
        this.wantsToPutBomb = wantsToPutBomb;
    }

    public double getDyingTimer() {
        return dyingTimer;
    }
    public void setDyingTimer(double dyingTimer) {
        this.dyingTimer = dyingTimer;
    }

    public BotDifficulty getBotDifficulty() {
        return botDifficulty;
    }

    public void setBotDifficulty(BotDifficulty botDifficulty) {
        this.botDifficulty = botDifficulty;
    }

    public boolean isBot() {
        return isBot;
    }

    public Strategy getStrategy() {
        return strategy;
    }

    public void setStrategy(Strategy strategy) {
        this.strategy = strategy;
    }

    public int getSpeed() {
        return speed;
    }

    public int getBombRadius() {
        return bombRadius;
    }

    public boolean isDestroyWalls() {
        return destroyWalls;
    }

    public int getId() {
        return id;
    }
}
